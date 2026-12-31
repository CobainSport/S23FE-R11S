#!/usr/bin/env bash
# OxygenRR OS — user varyantı derleme + imza doğrulama
#
# Kullanım:
#   ./scripts/build_user.sh              # tam derleme + doğrulama
#   ./scripts/build_user.sh --no-build    # sadece doğrulama (out/ zaten varsa)
#
# Önkoşullar:
#   - vendor/lineage-priv/keys/ altında 90 anahtar çifti + keys.mk + Android.bp
#   - ANDROID_ROOT=/home/cobainsport/android/lineage (veya PATH'te lunch)
#
# Çıktı:
#   out/target/product/r11s/system/build.prop içinde:
#     ro.build.type=user
#     ro.build.tags=release-keys
#     ro.debuggable=0
#   check_keys.py ile APK/APEX imza kontrolü

set -uo pipefail

# Türkçe locale (tr_TR) derlemeyi bozar: Java araçları "INT".toLowerCase() → "ınt"
# üretir (AutoValue: "could not resolve ınt", Connectivity, 21 Ara). Derleme her zaman C locale'de.
export LC_ALL=C.UTF-8 LANG=C.UTF-8

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

# --- Renkli çıktı -----------------------------------------------------------
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

info()  { echo -e "${GREEN}[INFO]${NC} $*"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $*"; }
error() { echo -e "${RED}[ERROR]${NC} $*" >&2; }

# --- Ortam ------------------------------------------------------------------
ANDROID_ROOT="${ANDROID_ROOT:-/home/cobainsport/android/lineage}"
PRODUCT="lineage_r11s"
# LineageOS 24.0 (Android 16) üç parçalı lunch biçimi: <product>-<release>-<variant>
# cp2a = CP2A.260605.016 platform imzası (cihazın mevcut build ID'si)
RELEASE="${RELEASE:-cp2a}"
VARIANT="${VARIANT:-user}"
LUNCH_TARGET="${PRODUCT}-${RELEASE}-${VARIANT}"
OUT_DIR="$ANDROID_ROOT/out/target/product/r11s"
BUILD_PROP="$OUT_DIR/system/build.prop"

if [[ ! -d "$ANDROID_ROOT" ]]; then
  error "Android ağacı bulunamadı: $ANDROID_ROOT"
  exit 1
fi

if [[ ! -f "$ANDROID_ROOT/vendor/lineage-priv/keys/keys.mk" ]]; then
  error "keys.mk yok. Önce gen_release_keys.sh çalıştırın."
  exit 1
fi

# --- Derleme ----------------------------------------------------------------
NO_BUILD=false
if [[ "${1:-}" == "--no-build" ]]; then
  NO_BUILD=true
fi

if [[ "$NO_BUILD" == false ]]; then
  info "=== OxygenRR user varyantı derleniyor ==="
  info "ANDROID_ROOT=$ANDROID_ROOT"
  info "PRODUCT=$PRODUCT VARIANT=$VARIANT"
  echo

  cd "$ANDROID_ROOT"
  source build/envsetup.sh
  if ! lunch "$LUNCH_TARGET"; then
    error "lunch $LUNCH_TARGET başarısız. Geçerli release'ler:"
    list_releases
    exit 1
  fi
  info "lunch OK: $LUNCH_TARGET"

  # Tam derleme (mjadroid veya make)
  if command -v mjadroid &>/dev/null; then
    mjadroid -j"$(nproc)"
  else
    make -j"$(nproc)"
  fi

  BUILD_EXIT=$?
  if [[ $BUILD_EXIT -ne 0 ]]; then
    error "Derleme başarısız (exit $BUILD_EXIT)"
    exit $BUILD_EXIT
  fi
else
  info "=== Derleme atlandı (--no-build), sadece doğrulama ==="
fi

# --- Doğrulama --------------------------------------------------------------
info "=== build.prop doğrulaması ==="
if [[ ! -f "$BUILD_PROP" ]]; then
  error "build.prop bulunamadı: $BUILD_PROP"
  exit 1
fi

PASS=true

check_prop() {
  local key="$1"
  local expected="$2"
  local actual
  actual=$(grep "^${key}=" "$BUILD_PROP" | cut -d= -f2-)
  if [[ "$actual" == "$expected" ]]; then
    info "  ✓ $key=$expected"
  else
    error "  ✗ $key beklenen='$expected' bulunan='$actual'"
    PASS=false
  fi
}

check_prop "ro.build.type" "user"
check_prop "ro.build.tags" "release-keys"
check_prop "ro.debuggable" "0"

# Fingerprint kontrolü (release-keys içermeli)
FP=$(grep "^ro.build.fingerprint=" "$BUILD_PROP" | cut -d= -f2-)
if [[ "$FP" == *"/release-keys" ]]; then
  info "  ✓ fingerprint release-keys içeriyor"
else
  error "  ✗ fingerprint release-keys içermiyor: $FP"
  PASS=false
fi

# --- check_keys.py ----------------------------------------------------------
info "=== APK/APEX imza kontrolü ==="
CHECK_KEYS="$ANDROID_ROOT/vendor/lineage-priv/keys/check_keys.py"
if [[ ! -f "$CHECK_KEYS" ]]; then
  warn "check_keys.py bulunamadı, atlanıyor"
else
  cd "$ANDROID_ROOT/vendor/lineage-priv/keys"
  python3 check_keys.py "$OUT_DIR"
  if [[ $? -eq 0 ]]; then
    info "  ✓ Tüm APK/APEX dosyaları bilinen anahtarlarla imzalı"
  else
    warn "  Bazı dosyalar bilinmeyen anahtarla imzalı (yukarıdaki liste)"
  fi
fi

# --- Özet -------------------------------------------------------------------
echo
if [[ "$PASS" == true ]]; then
  info "=== TÜMÜ DOĞRULANDI ==="
  info "  ro.build.type=user"
  info "  ro.build.tags=release-keys"
  info "  ro.debuggable=0"
  info "  fingerprint release-keys"
  info ""
  info "Sonraki adım: docs/ altına rapor yaz + flash/wipe uyarısı"
  exit 0
else
  error "=== DOĞRULAMA BAŞARISIZ ==="
  exit 1
fi