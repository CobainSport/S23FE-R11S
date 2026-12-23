# S23 FE (`r11s`) LineageOS 24.0 — VoLTE Çağrı & Ses Teşhis Raporu (2026-12-17)

## Ortam
- **ROM:** LineageOS 24.0 Build #2 (`24.0-20261217-UNOFFICIAL-r11s`, Android 17)
- **Baseband:** `S711BXXS9EYG1` (binary 9)
- **Operatör:** Türkiye, VoLTE açık bir şebeke
- **IMS Yığını:** LineageOS `generic-ims` (`ImsStack` + `ImsMedia` + `CarrierSettings`) + stok `libsec-ril` + `audiohal_comv1`

## 1. Çağrı Kopmaları (Logcat Kanıtlı)

### A) Çağrı 3 — `CODE_LOCAL_CALL_RESOURCE_RESERVATION_FAILED (145)` (Çalarken 8 sn sonra kopma)
- **Kök neden:** IMS PDN (`rmnet1`) bir kez kopup yeni IPv6 ile tekrar kurulduğunda `libsec-ril`, önceki çağrıya ait eski QoS akışını (`bearerId 7`, `flowId 26368`, eski uzak IP/port) temizleyemiyor (`[sqos]Qos entry with flow ID 0x0 is not found`) ve yeni çağrıda da aynı bayat TFT filtresini gönderiyor.
- Framework (`QOSCT`) bayat filtreyi yeni çağrıyla eşleştiremiyor; `imsvoice.dedicated_bearer_wait_timer_millis_int = 8000` dolunca `MtcPreconditionManager` çağrıyı `145` ile düşürüyor.
- **Çözüm (Y1):** `CarrierSettingsOverlayCommon` RRO üzerinden `imsvoice.dedicated_bearer_wait_timer_millis_int = -1` (ImsStack 500 ms sonra `FORCE_AVAILABLE` ile devam eder; gerçek QCI-1 bearer'ı modem kurar).

### B) Çağrı 1 — `CODE_NETWORK_DETACH (1513)` (Zayıf 4G'de LTE → 3G geçişi)
- **Kök neden:** Canlı `service list` ile doğrulandı: `libsec-ril` standart Android `IRadioIms` arayüzünü sunmuyor (yalnızca Samsung `ISehRadioChannel/imsd` ve `ISehRadioBridge` mevcut). `startImsTraffic` / `updateImsCallStatus` / `updateImsRegistrationInfo` çağrıları `service IMS is not available` ile düşüyor.
- Modem aktif VoLTE çağrısından habersiz olduğu için zayıf LTE'de (`RSRP -108 dBm`, `RSRQ -17`) 3G/UMTS'ye düşünce SRVCC (PS→CS) yapılmıyor ve IMS PDN düşünce çağrı kopuyor.
- **Durum:** Minimal yama yok (ayrı bir `IRadioIms → ISehRadio` köprüsü gerektirir). Normal 4G çekiminde veya 3G CS çağrısında (Çağrı 2, 25 sn sorunsuz) çağrı düşmüyor.

## 2. Ses Teşhisi (Canlı Testle Doğrulandı — `9333` Ahize + Hoparlör)

### Canlı Test Sonuçları (`diag/volte_{earpiece,speaker}_{af,tinymix}.txt`, `diag/volte_live_call_logcat.txt`)
1. **AP çağrı yolu zaten çalışıyor (Y4 gerekmiyor):**
   - Dialer çağrısı `PROPERTY_VOIP_AUDIO_MODE` ile açıldığı için `audio_hw_primary` ilk 0.7 sn içinde `in_call` → `in_comm` moduna geçiyor, CP çağrısını kapatıyor (`*** Stopped CP Voice Call ***`) ve `communication-handset` (`SPK Profile: voip_rcv`) / `communication-speaker` (`SPK Profile: call_spk`, `ABOX VDSP0: bdmixer-apcall-rxse-callrec`) yollarını açıyor.
   - `mixer_paths.xml` stok `mixer_paths.xml + mixer_gains.xml` ile 1658 yol bazında yapısal olarak birebir aynı.
   - `libimsmedia` RTP akışı sıfır paket kayıplı (`RXRtp 50/50`, `TXRtp 50/50`).
2. **Hafif robotik / düşük kalite hissinin gerçek kaynakları:**
   - **Dar bant kodek (`8000 Hz` AMR-NB):** `9333` IVR hattı 8 kHz AMR-NB ile bağlandı (HD Voice / AMR-WB `16 kHz` değil). Mobil-mobil HD aramada AMR-WB `16 kHz` (`23.85 kbps`) çalışıyor (Çağrı 4).
   - **Hoparlör geçişinde `AudioFlinger` underrun:** Ahizede `Underruns = 0`, hoparlöre geçiş sonrası `Underruns = 2064` (43 ms); `AAudio` `EXCLUSIVE + LOW_LATENCY` (MMAP) `openMmapStream` / `dmabuf` SELinux reddi nedeniyle legacy `AudioTrack` (`primary_out`, `112–181 ms` gecikme) yoluna düşüyor.
   - **Mikrofon tarafında çift ön-işleme:** `audio_effects.xml` `voice_communication` üzerinde AOSP yazılım **`agc + aec + ns`** üçlüsünü ABOX donanım DSP'sinin (`apcall-seriallif-multimic-txse-callrec`) üstüne bindiriyor (stok yalnızca `aec` kullanıyor).
3. **SELinux redleri:**
   - `audioserver` → `kernel:fd use` (`/dmabuf:`) — hoparlörde `mmap_no_irq_out` dmabuf paylaşımını engelliyor.
   - `hal_audio_default` → `android.system.suspend.ISystemSuspend/default` (`find`).

## 3. Build #3 Yama Planı
- **Y1:** `device/samsung/s5e9925-common/rro_overlays/CarrierSettingsOverlayCommon/` (`imsvoice.dedicated_bearer_wait_timer_millis_int = -1`)
- **Y2:** `device/samsung/s5e9925-common/sepolicy/vendor/audioserver.te` (`allow audioserver kernel:fd use;`) ve `hal_audio_default.te` (`wakelock_use(hal_audio_default)`)
- **Y3:** `device/samsung/s5e9925-common/configs/audio/audio_effects.xml` (`voice_communication` için `agc` ve `ns` kaldırılacak, yalnızca `aec` kalacak)
