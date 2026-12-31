// SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
// SPDX-License-Identifier: GPL-2.0-only
// Replaces upstream jamesdsp.c: runs in the audio HAL, so every size is checked; see README.

#define LOG_TAG "OxygenSoundFx"

#include <errno.h>
#include <math.h>
#include <stdlib.h>
#include <string.h>

#include <hardware/audio_effect.h>
#include <log/log.h>

#include "jdsp/jdsp_header.h"
#include "jdsp/Effects/eel2/numericSys/libsamplerate/samplerate.h"

/* Parameter ids follow upstream JamesDSP. */
enum {
    P_REVERB_PRESET = 128,
    P_STEREO_WIDTH = 137,
    P_CROSSFEED_MODE = 188,
    P_TUBE_DRIVE = 150,
    P_BASS_MAX_GAIN = 112,
    P_COMPRESSOR_ON = 1200,
    P_BASS_ON = 1201,
    P_EQ_ON = 1202,
    P_REVERB_ON = 1203,
    P_WIDTH_ON = 1204,
    P_CONVOLVER_ON = 1205,
    P_TUBE_ON = 1206,
    P_CROSSFEED_ON = 1208,
    P_GRAPHIC_EQ_ON = 1210,
    P_DDC_ON = 1212,
    P_LIMITER = 1500,
    P_COMPRESSOR = 115,
    P_EQ = 116,
    P_STRING_BEGIN = 8888,
    P_STRING_CHUNK = 12001,
    P_GRAPHIC_EQ_COMMIT = 10006,
    P_DDC_COMMIT = 10009,
    P_IR_BEGIN = 9999,
    P_IR_CHUNK = 12000,
    P_IR_COMMIT = 10004,
};

#define STRING_CHUNK 256
#define STRING_MAX (64 * 1024)
#define IR_CHUNK 4096
/* 4 channels x 12 s at 48 kHz: far more than any headphone correction needs. */
#define IR_MAX_SAMPLES (4 * 48000 * 12)

typedef struct {
    const struct effect_interface_s *itfe;
    JamesDSPLib jdsp;
    int enabled;
    int format; /* 0 s16, 1 float, 2 s32, 3 packed 24, 4 8.24 */
    float fs;

    char *str;
    size_t strCap;
    size_t strChunks;
    size_t strNext;

    float *ir; /* upload in progress */
    int irChannels;
    int irRate;
    size_t irFrames;
    size_t irChunks;
    size_t irNext;

    /* The committed IR at its own rate, kept so a rate change can resample it again. */
    float *irKept;
    int irKeptChannels;
    int irKeptRate;
    size_t irKeptFrames;
} OxygenFx;

static const effect_descriptor_t kDescriptor = {
    {0x6f78796e, 0x7272, 0x4e67, 0x8a3d, {0x6f, 0x78, 0x73, 0x6e, 0x64, 0x31}},
    {0x6f78796e, 0x7272, 0x4e67, 0x8a3d, {0x6f, 0x78, 0x73, 0x6e, 0x64, 0x32}},
    EFFECT_CONTROL_API_VERSION,
    EFFECT_FLAG_TYPE_INSERT | EFFECT_FLAG_INSERT_FIRST,
    10,
    1,
    "OxygenRR Sound (JamesDSP core)",
    "OxygenRR / James Fung",
};

static void free_string(OxygenFx *fx) {
    free(fx->str);
    fx->str = NULL;
    fx->strCap = fx->strChunks = fx->strNext = 0;
}

static void free_ir(OxygenFx *fx) {
    free(fx->ir);
    fx->ir = NULL;
    fx->irChannels = 0;
    fx->irFrames = fx->irChunks = fx->irNext = 0;
}

static void free_kept_ir(OxygenFx *fx) {
    free(fx->irKept);
    fx->irKept = NULL;
    fx->irKeptChannels = fx->irKeptRate = 0;
    fx->irKeptFrames = 0;
}

/* The core runs at 44.1 or 48 kHz (jdsp.fs) and does not resample an IR itself. */
static int load_kept_ir(OxygenFx *fx) {
    if (!fx->irKept) return -EINVAL;
    int ch = fx->irKeptChannels;
    double fs = fx->jdsp.fs;
    if (fs == (double)fx->irKeptRate)
        return Convolver1DLoadImpulseResponse(&fx->jdsp, fx->irKept, ch, fx->irKeptFrames, 1) == 1
                ? 0 : -EINVAL;
    double ratio = fs / fx->irKeptRate;
    /* Pad with zeros so the sinc kernel's left/right tails do not truncate energy near frame 0. */
    size_t pad = (size_t)ceil(32.0 / (ratio < 1.0 ? ratio : 1.0));
    size_t inFrames = fx->irKeptFrames + 2 * pad;
    size_t frames = (size_t)ceil(inFrames * ratio);
    if (frames == 0 || frames * ch > IR_MAX_SAMPLES) return -EINVAL;
    float *padded = calloc(inFrames * ch, sizeof(float));
    float *out = calloc(frames * ch, sizeof(float));
    if (!padded || !out) {
        free(padded);
        free(out);
        return -ENOMEM;
    }
    memcpy(padded + pad * ch, fx->irKept, fx->irKeptFrames * ch * sizeof(float));
    SRC_DATA d = {
        .data_in = padded, .data_out = out,
        .input_frames = (long)inFrames, .output_frames = (long)frames,
        .end_of_input = 1, .src_ratio = ratio,
    };
    int r = src_simple(&d, SRC_SINC_FASTEST, ch) ? -EINVAL : 0;
    free(padded);
    /* An IR's gain is the sum of its samples; keep it when the sample count changes. */
    for (long i = 0; !r && i < d.output_frames_gen * ch; i++) out[i] = (float)(out[i] / ratio);
    if (!r && d.output_frames_gen > 0)
        r = Convolver1DLoadImpulseResponse(&fx->jdsp, out, ch, (size_t)d.output_frames_gen, 1) == 1
                ? 0 : -EINVAL;
    else r = -EINVAL;
    free(out);
    return r;
}

/* The core's forceRefresh path calls these under its own non-recursive lock and deadlocks,
 * so the same refresh runs here, after JamesDSPSetSampleRate has returned. */
static void refresh_for_rate(OxygenFx *fx) {
    JamesDSPLib *j = &fx->jdsp;
    BassBoostSetParam(j, j->dbb.maxGain);
    j->ddcForceRefresh = 1;
    DDCEnable(j, j->ddcEnabled);
    j->crossfeedForceRefresh = 1;
    CrossfeedEnable(j, j->crossfeedEnabled);
    j->arbMagForceRefresh = 1;
    ArbitraryResponseEqualizerEnable(j, j->arbitraryMagEnabled);
    j->equalizerForceRefresh = 1;
    MultimodalEqualizerEnable(j, j->equalizerEnabled);
    j->compForceRefresh = 1;
    CompressorEnable(j, j->compEnabled);
    StereoEnhancementRefresh(j);
    if (fx->irKept && load_kept_ir(fx)) Convolver1DDisable(j);
}

static int format_of(audio_format_t f, int *out) {
    switch (f) {
        case AUDIO_FORMAT_PCM_16_BIT: *out = 0; return 0;
        case AUDIO_FORMAT_PCM_FLOAT: *out = 1; return 0;
        case AUDIO_FORMAT_PCM_32_BIT: *out = 2; return 0;
        case AUDIO_FORMAT_PCM_24_BIT_PACKED: *out = 3; return 0;
        case AUDIO_FORMAT_PCM_8_24_BIT: *out = 4; return 0;
        default: return -EINVAL;
    }
}

static int configure(OxygenFx *fx, const effect_config_t *cfg) {
    const buffer_config_t *in = &cfg->inputCfg;
    const buffer_config_t *out = &cfg->outputCfg;
    if ((in->mask & EFFECT_CONFIG_SMP_RATE) && (out->mask & EFFECT_CONFIG_SMP_RATE)) {
        if (in->samplingRate != out->samplingRate || in->samplingRate == 0) return -EINVAL;
        fx->fs = (float)in->samplingRate;
    }
    if ((in->mask & EFFECT_CONFIG_CHANNELS) && in->channels != AUDIO_CHANNEL_OUT_STEREO)
        return -EINVAL;
    if ((out->mask & EFFECT_CONFIG_CHANNELS) && out->channels != AUDIO_CHANNEL_OUT_STEREO)
        return -EINVAL;
    int fin = fx->format, fout = fx->format;
    if ((in->mask & EFFECT_CONFIG_FORMAT) && format_of(in->format, &fin)) return -EINVAL;
    if ((out->mask & EFFECT_CONFIG_FORMAT) && format_of(out->format, &fout)) return -EINVAL;
    if (fin != fout) return -EINVAL;
    fx->format = fin;
    double before = fx->jdsp.fs;
    JamesDSPSetSampleRate(&fx->jdsp, fx->fs, 0);
    if (fx->jdsp.fs != before) refresh_for_rate(fx);
    return 0;
}

static int set_toggle_or_value(OxygenFx *fx, int32_t cmd, int16_t v) {
    switch (cmd) {
        case P_REVERB_PRESET:
            if (v < 0 || v > 17) return -EINVAL;
            Reverb_SetParam(&fx->jdsp, v);
            return 0;
        case P_STEREO_WIDTH:
            if (v < 0 || v > 100) return -EINVAL;
            StereoEnhancementSetParam(&fx->jdsp, v / 100.0f);
            return 0;
        case P_CROSSFEED_MODE:
            if (v < 0 || v > 5) return -EINVAL;
            CrossfeedChangeMode(&fx->jdsp, v);
            /* A mode change clears the bs2b state; re-arming rebuilds it. */
            if (fx->jdsp.crossfeedEnabled) CrossfeedEnable(&fx->jdsp, 1);
            return 0;
        case P_TUBE_DRIVE:
            if (v < 0 || v > 12000) return -EINVAL;
            VacuumTubeSetGain(&fx->jdsp, v / 1000.0f);
            return 0;
        case P_BASS_MAX_GAIN:
            if (v < 0 || v > 15) return -EINVAL;
            BassBoostSetParam(&fx->jdsp, (float)v);
            return 0;
        case P_COMPRESSOR_ON:
            if (v) CompressorEnable(&fx->jdsp, 1); else CompressorDisable(&fx->jdsp);
            return 0;
        case P_BASS_ON:
            if (v) BassBoostEnable(&fx->jdsp); else BassBoostDisable(&fx->jdsp);
            return 0;
        case P_EQ_ON:
            if (v) MultimodalEqualizerEnable(&fx->jdsp, 1); else MultimodalEqualizerDisable(&fx->jdsp);
            return 0;
        case P_REVERB_ON:
            if (v) ReverbEnable(&fx->jdsp); else ReverbDisable(&fx->jdsp);
            return 0;
        case P_WIDTH_ON:
            if (v) StereoEnhancementEnable(&fx->jdsp); else StereoEnhancementDisable(&fx->jdsp);
            return 0;
        case P_CONVOLVER_ON:
            if (v) Convolver1DEnable(&fx->jdsp); else Convolver1DDisable(&fx->jdsp);
            return 0;
        case P_TUBE_ON:
            if (v) VacuumTubeEnable(&fx->jdsp); else VacuumTubeDisable(&fx->jdsp);
            return 0;
        case P_CROSSFEED_ON:
            if (v) CrossfeedEnable(&fx->jdsp, 1); else CrossfeedDisable(&fx->jdsp);
            return 0;
        case P_GRAPHIC_EQ_ON:
            if (v) ArbitraryResponseEqualizerEnable(&fx->jdsp, 1);
            else ArbitraryResponseEqualizerDisable(&fx->jdsp);
            return 0;
        case P_DDC_ON:
            if (v) return DDCEnable(&fx->jdsp, 1) == 1 ? 0 : -EINVAL;
            DDCDisable(&fx->jdsp);
            return 0;
        case P_GRAPHIC_EQ_COMMIT:
        case P_DDC_COMMIT: {
            if (!fx->str || fx->strNext != fx->strChunks) { free_string(fx); return -EINVAL; }
            fx->str[fx->strCap - 1] = '\0';
            int r = 0;
            if (cmd == P_GRAPHIC_EQ_COMMIT) ArbitraryResponseEqualizerStringParser(&fx->jdsp, fx->str);
            else if (DDCStringParser(&fx->jdsp, fx->str) < 0) r = -EINVAL;
            free_string(fx);
            return r;
        }
        case P_IR_COMMIT: {
            if (!fx->ir || fx->irNext != fx->irChunks) { free_ir(fx); return -EINVAL; }
            free_kept_ir(fx);
            fx->irKept = fx->ir;
            fx->irKeptChannels = fx->irChannels;
            fx->irKeptRate = fx->irRate;
            fx->irKeptFrames = fx->irFrames;
            fx->ir = NULL;
            free_ir(fx);
            int r = load_kept_ir(fx);
            if (r) free_kept_ir(fx);
            return r;
        }
        default:
            return -EINVAL;
    }
}

/* -Ofast assumes float values are finite, so test exponent bits from raw bytes instead. */
static int finite_u32(uint32_t u) {
    return (u & 0x7f800000u) != 0x7f800000u;
}

static int all_finite_bytes(const uint8_t *bytes, int n) {
    for (int i = 0; i < n; i++) {
        uint32_t u;
        memcpy(&u, bytes + (size_t)i * sizeof(u), sizeof(u));
        if (!finite_u32(u)) return 0;
    }
    return 1;
}

static int set_param(OxygenFx *fx, const effect_param_t *p) {
    if (p->psize != sizeof(int32_t)) return -EINVAL;
    int32_t cmd;
    memcpy(&cmd, p->data, sizeof(cmd));
    const uint8_t *val = (const uint8_t *)p->data + sizeof(int32_t);

    if (p->vsize == sizeof(int16_t)) {
        int16_t v;
        memcpy(&v, val, sizeof(v));
        return set_toggle_or_value(fx, cmd, v);
    }

    if (p->vsize == 3 * sizeof(float) && cmd == P_LIMITER) {
        if (!all_finite_bytes(val, 3)) return -EINVAL;
        float f[3];
        memcpy(f, val, sizeof(f));
        double thr = fmin(fmax(f[0], -60.0), -0.09);
        double rel = fmin(fmax(f[1], 0.15), 1000.0);
        double post = fmin(fmax(f[2], -15.0), 15.0);
        JLimiterSetCoefficients(&fx->jdsp, thr, rel);
        JamesDSPSetPostGain(&fx->jdsp, post);
        return 0;
    }

    if (p->vsize == 17 * sizeof(float) && cmd == P_COMPRESSOR) {
        if (!all_finite_bytes(val, 17)) return -EINVAL;
        float f[17];
        double param[14];
        memcpy(f, val, sizeof(f));
        int gran = (int)roundf(f[1]), tfres = (int)roundf(f[2]);
        if (f[0] <= 0.0f || f[0] > 10.0f || gran < 0 || gran > 4 || tfres < 0 || tfres > 4)
            return -EINVAL;
        for (int i = 0; i < 7; i++) {
            param[i] = f[3 + i];
            param[i + 7] = f[10 + i];
            if (param[i] < 10.0 || param[i] > 24000.0) return -EINVAL;
            if (param[i + 7] < -24.0 || param[i + 7] > 24.0) return -EINVAL;
        }
        CompressorSetParam(&fx->jdsp, f[0], gran, tfres, 0);
        CompressorSetGain(&fx->jdsp, param, param + 7, 1);
        return 0;
    }

    if (p->vsize == 32 * sizeof(float) && cmd == P_EQ) {
        if (!all_finite_bytes(val, 32)) return -EINVAL;
        float f[32];
        double param[30];
        memcpy(f, val, sizeof(f));
        int type = (int)roundf(f[0]);
        if (type < 0 || type > 5) return -EINVAL;
        for (int i = 0; i < 15; i++) {
            param[i] = f[2 + i];
            param[i + 15] = f[17 + i];
            if (param[i] < 10.0 || param[i] > 24000.0) return -EINVAL;
            if (param[i + 15] < -24.0 || param[i + 15] > 24.0) return -EINVAL;
        }
        MultimodalEqualizerAxisInterpolation(&fx->jdsp, f[1] < 0.0f ? 0 : 1, type, param, param + 15);
        return 0;
    }

    if (p->vsize == 2 * sizeof(int32_t) && cmd == P_STRING_BEGIN) {
        int32_t v[2];
        memcpy(v, val, sizeof(v));
        if (v[0] <= 0 || v[1] != STRING_CHUNK || (size_t)v[0] * STRING_CHUNK > STRING_MAX)
            return -EINVAL;
        free_string(fx);
        fx->str = calloc((size_t)v[0], STRING_CHUNK);
        if (!fx->str) return -ENOMEM;
        fx->strCap = (size_t)v[0] * STRING_CHUNK;
        fx->strChunks = (size_t)v[0];
        return 0;
    }

    if (p->vsize == STRING_CHUNK && cmd == P_STRING_CHUNK) {
        if (!fx->str || fx->strNext >= fx->strChunks) return -EINVAL;
        memcpy(fx->str + fx->strNext * STRING_CHUNK, val, STRING_CHUNK);
        fx->strNext++;
        return 0;
    }

    if (p->vsize == 4 * sizeof(int32_t) && cmd == P_IR_BEGIN) {
        int32_t v[4];
        memcpy(v, val, sizeof(v));
        int32_t total = v[0], ch = v[1], rate = v[2], chunks = v[3];
        if (ch != 1 && ch != 2 && ch != 4) return -EINVAL;
        if (rate < 8000 || rate > 384000) return -EINVAL;
        if (total <= 0 || total > IR_MAX_SAMPLES || total % ch) return -EINVAL;
        if (chunks <= 0 || (size_t)chunks * IR_CHUNK < (size_t)total ||
            (size_t)chunks * IR_CHUNK > (size_t)IR_MAX_SAMPLES + IR_CHUNK) return -EINVAL;
        free_ir(fx);
        fx->ir = calloc((size_t)chunks * IR_CHUNK, sizeof(float));
        if (!fx->ir) return -ENOMEM;
        fx->irChannels = ch;
        fx->irRate = rate;
        fx->irFrames = (size_t)(total / ch);
        fx->irChunks = (size_t)chunks;
        return 0;
    }

    if (p->vsize == IR_CHUNK * sizeof(float) && cmd == P_IR_CHUNK) {
        if (!fx->ir || fx->irNext >= fx->irChunks) return -EINVAL;
        uint8_t *dst = (uint8_t *)(fx->ir + fx->irNext * IR_CHUNK);
        for (int i = 0; i < IR_CHUNK; i++) {
            uint32_t u;
            memcpy(&u, val + (size_t)i * sizeof(u), sizeof(u));
            if (!finite_u32(u)) u = 0;
            memcpy(dst + (size_t)i * sizeof(u), &u, sizeof(u));
        }
        fx->irNext++;
        return 0;
    }

    return -EINVAL;
}

static int reply_ok(uint32_t *replySize, void *pReplyData) {
    return pReplyData && replySize && *replySize >= sizeof(int32_t);
}

static int32_t fx_command(effect_handle_t self, uint32_t cmdCode, uint32_t cmdSize,
                          void *pCmdData, uint32_t *replySize, void *pReplyData) {
    OxygenFx *fx = (OxygenFx *)self;
    if (!fx) return -EINVAL;

    switch (cmdCode) {
        case EFFECT_CMD_INIT:
            if (!reply_ok(replySize, pReplyData)) return -EINVAL;
            *(int32_t *)pReplyData = 0;
            return 0;
        case EFFECT_CMD_RESET:
            return 0;
        case EFFECT_CMD_SET_CONFIG:
            if (!pCmdData || cmdSize < sizeof(effect_config_t) || !reply_ok(replySize, pReplyData))
                return -EINVAL;
            *(int32_t *)pReplyData = configure(fx, (const effect_config_t *)pCmdData);
            return 0;
        case EFFECT_CMD_ENABLE:
        case EFFECT_CMD_DISABLE:
            if (!reply_ok(replySize, pReplyData)) return -EINVAL;
            fx->enabled = cmdCode == EFFECT_CMD_ENABLE;
            *(int32_t *)pReplyData = 0;
            return 0;
        case EFFECT_CMD_SET_PARAM: {
            if (!pCmdData || cmdSize < sizeof(effect_param_t) || !reply_ok(replySize, pReplyData))
                return -EINVAL;
            const effect_param_t *p = (const effect_param_t *)pCmdData;
            if (p->psize > 64 || p->vsize > IR_CHUNK * sizeof(float) ||
                cmdSize < sizeof(effect_param_t) + p->psize + p->vsize) {
                *(int32_t *)pReplyData = -EINVAL;
                return 0;
            }
            *(int32_t *)pReplyData = set_param(fx, p);
            return 0;
        }
        case EFFECT_CMD_GET_PARAM: {
            if (!pReplyData || !replySize || *replySize < sizeof(effect_param_t)) return -EINVAL;
            effect_param_t *rep = (effect_param_t *)pReplyData;
            rep->status = -EINVAL;
            rep->psize = 0;
            rep->vsize = 0;
            *replySize = sizeof(effect_param_t);
            return 0;
        }
        case EFFECT_CMD_SET_PARAM_DEFERRED:
        case EFFECT_CMD_SET_PARAM_COMMIT:
        case EFFECT_CMD_SET_DEVICE:
        case EFFECT_CMD_SET_VOLUME:
        case EFFECT_CMD_SET_AUDIO_MODE:
            if (reply_ok(replySize, pReplyData)) *(int32_t *)pReplyData = 0;
            return 0;
        default:
            return -EINVAL;
    }
}

static int32_t fx_process(effect_handle_t self, audio_buffer_t *in, audio_buffer_t *out) {
    OxygenFx *fx = (OxygenFx *)self;
    if (!fx || !in || !out || !in->raw || !out->raw || in->frameCount != out->frameCount)
        return -EINVAL;
    size_t n = in->frameCount;
    switch (fx->format) {
        case 0: fx->jdsp.processInt16Multiplexd(&fx->jdsp, in->s16, out->s16, n); break;
        case 1: fx->jdsp.processFloatMultiplexd(&fx->jdsp, in->f32, out->f32, n); break;
        case 2: fx->jdsp.processInt32Multiplexd(&fx->jdsp, in->s32, out->s32, n); break;
        case 3: fx->jdsp.processInt24PackedMultiplexd(&fx->jdsp, (uint8_t *)in->raw, (uint8_t *)out->raw, n); break;
        case 4: fx->jdsp.processInt8_24Multiplexd(&fx->jdsp, in->s32, out->s32, n); break;
    }
    return fx->enabled ? 0 : -ENODATA;
}

static int32_t fx_get_descriptor(effect_handle_t self, effect_descriptor_t *d) {
    if (!self || !d) return -EINVAL;
    *d = kDescriptor;
    return 0;
}

static const struct effect_interface_s kInterface = {
    fx_process, fx_command, fx_get_descriptor, NULL,
};

static int32_t fx_create(const effect_uuid_t *uuid, int32_t sessionId, int32_t ioId,
                         effect_handle_t *pHandle) {
    (void)ioId;
    if (!uuid || !pHandle || memcmp(uuid, &kDescriptor.uuid, sizeof(*uuid))) return -EINVAL;
    if (sessionId != AUDIO_SESSION_OUTPUT_MIX) {
        ALOGW("refusing session %d: the engine runs once, on the output mix", sessionId);
        return -EINVAL;
    }
    OxygenFx *fx = calloc(1, sizeof(OxygenFx));
    if (!fx) return -ENOMEM;
    fx->itfe = &kInterface;
    fx->fs = 48000.0f;
    fx->format = 1;
    JamesDSPInit(&fx->jdsp, 128, fx->fs);
    *pHandle = (effect_handle_t)fx;
    return 0;
}

static int32_t fx_release(effect_handle_t handle) {
    OxygenFx *fx = (OxygenFx *)handle;
    if (!fx) return -EINVAL;
    JamesDSPFree(&fx->jdsp);
    free_string(fx);
    free_ir(fx);
    free_kept_ir(fx);
    free(fx);
    return 0;
}

static int32_t fx_lib_get_descriptor(const effect_uuid_t *uuid, effect_descriptor_t *d) {
    if (!uuid || !d || memcmp(uuid, &kDescriptor.uuid, sizeof(*uuid))) return -EINVAL;
    *d = kDescriptor;
    return 0;
}

__attribute__((constructor)) static void lib_init(void) { JamesDSPGlobalMemoryAllocation(); }
__attribute__((destructor)) static void lib_fini(void) { JamesDSPGlobalMemoryDeallocation(); }

__attribute__((visibility("default"))) audio_effect_library_t AUDIO_EFFECT_LIBRARY_INFO_SYM = {
    .tag = AUDIO_EFFECT_LIBRARY_TAG,
    .version = EFFECT_LIBRARY_API_VERSION,
    .name = "OxygenRR Sound",
    .implementor = "OxygenRR / James Fung",
    .create_effect = fx_create,
    .release_effect = fx_release,
    .get_descriptor = fx_lib_get_descriptor,
};
