#!/usr/bin/env bash
# OxygenRR: ROM'a gömülen açık kaynak uygulamaları (sürüm + SHA-256 sabit) indirir.
# Kullanım: ./scripts/fetch_prebuilt_apps.sh [ANDROID_ROOT]   (varsayılan ~/android/lineage)
#
# Hedef: device/samsung/r11s/prebuilt/apps/<Dizin>/<apk>  (Android.bp orada, APK'ler git'te değil)
# İmzalayan (ikisi de aynı): Fossify, cert SHA-256
#   affdb124d3f4720c2f98dbca9eacba0514fba4306e20a2786c861c3c0d6ff292
# Sürüm yükseltirken: URL + SHA-256'yı değiştir, Android.bp'deki apk yolunu da güncelle.
set -uo pipefail

ROOT="${1:-$HOME/android/lineage}"
DEST="$ROOT/device/samsung/r11s/prebuilt/apps"
[ -f "$DEST/Android.bp" ] || { echo "HATA: $DEST/Android.bp yok (device patch/overlays uygulanmış mı?)"; exit 1; }

# dizin | dosya | sha256 | url
APPS=(
  "FossifyGallery|gallery-52-foss-arm64-v8a-release.apk|9fd3e3ba6843825728872cc9e7ca236450fb207c69fe7423b7aeb83dca42da67|https://github.com/FossifyOrg/Gallery/releases/download/1.14.3/gallery-52-foss-arm64-v8a-release.apk"
  "FossifyMessages|messages-27-foss-release.apk|76cb0756d22fae9b8b24683d550d7391963b9b856d331dd536f74de8bf628674|https://github.com/FossifyOrg/Messages/releases/download/1.10.3/messages-27-foss-release.apk"
)

fail=0
for entry in "${APPS[@]}"; do
  IFS='|' read -r dir file sha url <<<"$entry"
  out="$DEST/$dir/$file"
  mkdir -p "$DEST/$dir"
  if [ -f "$out" ] && echo "$sha  $out" | sha256sum -c --quiet - 2>/dev/null; then
    echo "✅ $dir/$file (zaten var, SHA doğru)"; continue
  fi
  tmp="$(mktemp -d)"
  if curl -fsSL -o "$tmp/$file" "$url" && echo "$sha  $tmp/$file" | sha256sum -c --quiet -; then
    mv "$tmp/$file" "$out"; echo "✅ $dir/$file indirildi"
  else
    echo "🔴 $dir/$file: indirme ya da SHA-256 başarısız"; fail=1
  fi
  rm -rf "$tmp"
done
exit $fail
