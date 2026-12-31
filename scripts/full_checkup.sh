#!/usr/bin/env bash
# OxygenRR full device checkup — tek komutla tüm donanım/yazılım sağlık kontrolü.
#   ./scripts/full_checkup.sh            dashboard yazdır + ham dökümleri diag/checkup-<ts>/ altına kaydet
#   ./scripts/full_checkup.sh --root     önce 'adb root' dene (daha derin loglar: radio buffer, IMS, denial)
#
# Hepsi OKUMA — cihazda hiçbir kalıcı değişiklik yapmaz.
# Ham dökümlerde uygulama listesi/kişisel veri olabilir: diag/ git-ignored.
#
# NOT: Bu script HAL/servis/kayıt VARLIĞINI test eder (otomatikleştirilebilen kısım).
# "Çağrıda ses geliyor mu", "ön kamera WhatsApp'ta dönüyor mu" gibi GERÇEK işlevsel
# davranış insan testi ister — onlar dashboard'da 🧪 MANUEL olarak işaretlenir.
set -uo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
adb get-state >/dev/null 2>&1 || { echo "Cihaz bağlı değil (adb get-state). USB + hata ayıklama?"; exit 1; }

[[ "${1:-}" == "--root" ]] && { adb root >/dev/null 2>&1; sleep 2; }
IS_ROOT=$([[ "$(adb shell id -u 2>/dev/null | tr -d '\r')" == "0" ]] && echo 1 || echo 0)

OUT="$REPO/diag/checkup-$(date +%Y%m%d-%H%M%S)"; mkdir -p "$OUT"

# ---- renk/sayac ----
G=$'\e[32m'; Y=$'\e[33m'; R=$'\e[31m'; B=$'\e[36m'; N=$'\e[0m'
ok=0; warn=0; bad=0; man=0
P(){ printf '%s\n' "$*"; }
OKK(){  P "  ${G}✅${N} $*"; ok=$((ok+1)); }
WARN(){ P "  ${Y}⚠️ ${N} $*"; warn=$((warn+1)); }
BAD(){  P "  ${R}🔴${N} $*"; bad=$((bad+1)); }
MAN(){  P "  ${B}🧪${N} $*  ${B}(manuel test)${N}"; man=$((man+1)); }
HDR(){ P ""; P "${B}== $* ==${N}"; }
sh(){ adb shell "$@" 2>/dev/null | tr -d '\r'; }

P "${B}╔══════════════════════════════════════════════╗${N}"
P "${B}║   OxygenRR Full Checkup                       ║${N}"
P "${B}╚══════════════════════════════════════════════╝${N}"
P "Tarih: $(date '+%Y-%m-%d %H:%M:%S')   Root: $([[ $IS_ROOT == 1 ]] && echo EVET || echo hayır)   Çıktı: ${OUT#$REPO/}"

# ================= CİHAZ / BUILD =================
HDR "Cihaz / Build"
sh getprop > "$OUT/getprop.txt"
MODEL=$(grep -m1 ro.product.model "$OUT/getprop.txt" | cut -d'[' -f3 | tr -d ']')
BUILD=$(grep -m1 ro.build.display.id "$OUT/getprop.txt" | cut -d'[' -f3 | tr -d ']')
BTYPE=$(grep -m1 'ro.build.type\]' "$OUT/getprop.txt" | cut -d'[' -f3 | tr -d ']')
BTAGS=$(grep -m1 'ro.build.tags\]' "$OUT/getprop.txt" | cut -d'[' -f3 | tr -d ']')
KREL=$(sh uname -r)
SELINUX=$(sh getenforce)
P "  Model: ${MODEL:-?}  |  Build: ${BUILD:-?}  |  ${BTYPE:-?}/${BTAGS:-?}  |  kernel ${KREL:-?}"
[[ "$SELINUX" == "Enforcing" ]] && OKK "SELinux: Enforcing" || WARN "SELinux: ${SELINUX:-?} (Enforcing bekleniyor)"

# ================= TELEFON / VoLTE / IMS =================
HDR "Telefon / VoLTE / IMS"
sh dumpsys activity service com.android.phone > "$OUT/phone.txt"
sh dumpsys telephony.registry > "$OUT/telephony.txt"
sh service list > "$OUT/services.txt"

MMTEL=$(grep -m1 "mMmTelCapabilities" "$OUT/phone.txt")
if echo "$MMTEL" | grep -q "Voice: true"; then OKK "VoLTE/IMS kayıtlı (MmTel Voice: true)"
else BAD "VoLTE/IMS kayıtsız (MmTel Voice: false) — SIM takılı+VoLTE açık mı?"; fi

VRAT=$(grep -o "getRilVoiceRadioTechnology=[0-9]*([A-Z+]*)" "$OUT/telephony.txt" | head -1)
case "$VRAT" in
  *14\(LTE\)*|*20\(NR\)*) OKK "Ses ağı: ${VRAT#*=} (VoLTE/VoNR uygun)";;
  *"") WARN "Ses ağı tespit edilemedi";;
  *) WARN "Ses ağı: ${VRAT#*=} (3G/2G — VoLTE devrede değil)";;
esac

VOPS=$(grep -o "mVopsSupport = [0-9]" "$OUT/telephony.txt" | head -1 | grep -o '[0-9]')
[[ "$VOPS" == "2" ]] && OKK "VoPS=2 (hücre VoLTE destekliyor)" || WARN "VoPS=${VOPS:-?} (hücre VoLTE desteği belirsiz)"

# Radio HAL tamlığı
for i in config data messaging modem network sim voice ims; do
  if grep -q "android.hardware.radio.$i" "$OUT/services.txt"; then
    [[ "$i" == "ims" ]] && OKK "radio.ims HAL kayıtlı" || true
  else
    if [[ "$i" == "ims" ]]; then WARN "radio.ims HAL kayıtlı DEĞİL (generic-ims'te normal olabilir — bkz docs/volte-iradioims-missing)"
    else BAD "radio.$i HAL eksik!"; fi
  fi
done
MAN "Gerçek çağrı: ara → ses geliyor mu, düşüyor mu? (otomatik test edilemez)"
MAN "Çağrıda kamera/kayıt aç → ses kesiliyor mu? (bilinen şüpheli)"

# ================= KAMERA =================
HDR "Kamera"
sh dumpsys media.camera > "$OUT/camera.txt"
NCAM=$(grep -m1 "Number of camera devices:" "$OUT/camera.txt" | grep -o '[0-9]*')
NPUB=$(grep -m1 "public camera devices" "$OUT/camera.txt" | grep -oE '[0-9]+$')
[[ "${NCAM:-0}" -ge 1 ]] && OKK "Kamera HAL çalışıyor — $NCAM fiziksel / ${NPUB:-?} public kamera" || BAD "Kamera HAL yanıt vermiyor"
MAN "Ön kamera 3rd-party (WhatsApp/Instagram) geçişi — bilinen bozuk"

# ================= SENSÖRLER =================
HDR "Sensörler"
sh dumpsys sensorservice > "$OUT/sensors.txt"
NSENS=$(grep -cE "^0x[0-9a-f]+\)" "$OUT/sensors.txt")
[[ "${NSENS:-0}" -ge 1 ]] && OKK "Sensör servisi: $NSENS sensör kayıtlı" || WARN "Sensör listesi okunamadı"

# ================= SES =================
HDR "Ses"
sh dumpsys audio > "$OUT/audio.txt"
AUD=$(sh getprop init.svc.audioserver)
AHAL=$(sh getprop init.svc.vendor.audio-hal)
[[ "$AUD" == "running" ]] && OKK "audioserver çalışıyor (vendor audio-hal: ${AHAL:-?})" || WARN "audioserver durumu: ${AUD:-?}"

# ================= WIFI (+ pil katili cnss_diag) =================
HDR "Wi-Fi"
WSTATE=$(sh dumpsys wifi | grep -m1 "Wi-Fi is" )
echo "${WSTATE:-?}" | grep -q "enabled" && OKK "Wi-Fi: ${WSTATE}" || P "  Wi-Fi: ${WSTATE:-kapalı}"
if sh ps -A | grep -qi "cnss_diag"; then BAD "cnss_diag ÇALIŞIYOR — pil katili debug logger aktif (kapatılmalı)"
else OKK "cnss_diag çalışmıyor (pil katili yok)"; fi

# ================= BLUETOOTH =================
HDR "Bluetooth"
if sh ps -A | grep -qi "android.hardware.bluetooth"; then OKK "Bluetooth HAL çalışıyor"; else WARN "Bluetooth HAL görünmüyor (BT tamamen kapalıysa olabilir)"; fi

# ================= GPS / KONUM =================
HDR "GPS / Konum"
sh dumpsys location > "$OUT/location.txt"
if grep -qiE "gps provider|fused" "$OUT/location.txt"; then OKK "Konum sağlayıcılar mevcut (gps/fused)"; else WARN "Konum sağlayıcı okunamadı"; fi
MAN "Gerçek GPS fix (açık alan) — hız/doğruluk manuel"

# ================= PARMAK İZİ =================
HDR "Parmak İzi"
sh dumpsys fingerprint > "$OUT/fingerprint.txt"
FPD=$(grep -o "HAL Deaths: [0-9]*" "$OUT/fingerprint.txt" | head -1 | grep -o '[0-9]*')
if grep -qi "fingerprint" "$OUT/fingerprint.txt"; then
  [[ "${FPD:-0}" == "0" ]] && OKK "Parmak izi HAL sağlam (HAL Deaths: ${FPD:-0})" || WARN "Parmak izi HAL ${FPD} kez ölmüş"
else WARN "Parmak izi servisi okunamadı"; fi

# ================= NFC =================
HDR "NFC"
NFC=$(sh dumpsys nfc | grep -m1 -iE "mState=")
echo "${NFC:-}" | grep -qi "on" && OKK "NFC açık (${NFC})" || P "  NFC: ${NFC:-kapalı/okunamadı}"

# ================= TERMAL / CPU =================
HDR "Termal / CPU"
TZ=$(sh "for z in /sys/class/thermal/thermal_zone*/temp; do cat \$z 2>/dev/null; done" | sort -n | tail -1)
if [[ -n "${TZ:-}" ]]; then
  TC=$((TZ/1000)); [[ $TZ -lt 1000 ]] && TC=$TZ
  [[ "$TC" -lt 50 ]] && OKK "En yüksek termal zone: ${TC}°C (serin)" || WARN "En yüksek termal zone: ${TC}°C"
else WARN "Termal zone okunamadı"; fi
GOV=$(sh cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor)
P "  CPU governor (cpu0): ${GOV:-?}"
PTH=$(adb logcat -d -t 3000 2>/dev/null | grep -c "pixel-thermal")
[[ "${PTH:-0}" -gt 50 ]] && WARN "pixel-thermal log spam: $PTH satır (termal config uyumsuz olabilir)" || true

# ================= PİL =================
HDR "Pil"
sh dumpsys battery > "$OUT/battery.txt"
BLVL=$(grep -m1 "level:" "$OUT/battery.txt" | grep -o '[0-9]*')
BTMP=$(grep -m1 "temperature:" "$OUT/battery.txt" | grep -o '[0-9]*')
BHLT=$(grep -m1 "health:" "$OUT/battery.txt" | grep -o '[0-9]*')
BTC=$(( ${BTMP:-0} / 10 ))
case "${BHLT:-0}" in 2) HS="GOOD";; 3) HS="OVERHEAT";; 5) HS="OVER_VOLTAGE";; *) HS="kod ${BHLT:-?}";; esac
[[ "$HS" == "GOOD" ]] && OKK "Pil: %${BLVL:-?}, ${BTC}°C, sağlık $HS" || WARN "Pil: %${BLVL:-?}, ${BTC}°C, sağlık $HS"

# ================= RAM =================
HDR "RAM"
MT=$(sh cat /proc/meminfo | grep -m1 MemTotal | grep -o '[0-9]*')
MA=$(sh cat /proc/meminfo | grep -m1 MemAvailable | grep -o '[0-9]*')
SW=$(sh cat /proc/meminfo | grep -m1 SwapTotal | grep -o '[0-9]*')
P "  RAM: $(( ${MA:-0}/1024 )) MB boş / $(( ${MT:-0}/1024 )) MB toplam  |  Swap: $(( ${SW:-0}/1024 )) MB"
[[ $(( ${SW:-0}/1024 )) -gt 100 ]] && WARN "Swap aktif ($(( ${SW:-0}/1024 )) MB) — RAM Plus/zram açık olabilir (snappiness için kapalı istenir)" || OKK "Swap kapalı/minimal"

# ================= EKRAN =================
HDR "Ekran"
FPS=$(sh dumpsys display | grep -oE "fps=[0-9]+" | grep -oE "[0-9]+" | sort -un | tr '\n' '/' | sed 's,/$,,')
P "  Desteklenen tazeleme: ${FPS:-?} Hz (60/120 kullanıcı tercihine bağlı)"

# ================= DEPOLAMA =================
HDR "Depolama"
DF=$(sh df -h /data | awk 'NR==2{print $4" boş / "$2" ("$5" dolu)"}')
P "  /data: ${DF:-okunamadı}"

# ================= KARARLILIK =================
HDR "Kararlılık"
NTOMB=$(sh ls /data/tombstones 2>/dev/null | grep -c tombstone)
[[ "${NTOMB:-0}" == "0" ]] && OKK "Tombstone yok" || WARN "${NTOMB} tombstone (native crash)"
if [[ $IS_ROOT == 1 ]]; then
  NDEN=$(adb logcat -d -b all -t 5000 2>/dev/null | grep -c "avc: denied")
  [[ "${NDEN:-0}" == "0" ]] && OKK "SELinux denial yok (son 5000 satır)" || WARN "${NDEN} SELinux denial"
else P "  (SELinux denial taraması için --root)"; fi
NANR=$(sh ls /data/anr 2>/dev/null | grep -c .)
[[ "${NANR:-0}" == "0" ]] && OKK "Bekleyen ANR yok" || P "  ${NANR} ANR dosyası (/data/anr)"

# ================= GMS / BLOAT =================
HDR "GMS / Bloat"
GMSN=$(sh ps -A | grep -c "com.google.android.gms")
[[ "${GMSN:-0}" -gt 0 ]] && P "  GMS süreçleri: ${GMSN} (microG ile düşürülebilir — de-Google)" || OKK "GMS süreci yok (microG/de-Googled)"

# ================= ÖZET =================
P ""
P "${B}────────────── ÖZET ──────────────${N}"
P "  ${G}✅ $ok sağlam${N}   ${Y}⚠️  $warn uyarı${N}   ${R}🔴 $bad sorun${N}   ${B}🧪 $man manuel${N}"
P "  Ham dökümler: ${OUT#$REPO/}/"
[[ $bad -gt 0 ]] && P "  ${R}→ 🔴 işaretli maddelere bak.${N}"
P ""
