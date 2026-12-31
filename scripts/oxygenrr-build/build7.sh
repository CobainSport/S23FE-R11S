#!/bin/bash
# OxygenRR build7: paket klasorunu temizler, ROM'u bastan paketler, yeni surum klasorune koyar. Telefona dokunmaz.
export LC_ALL=C.UTF-8 LANG=C.UTF-8
K=/home/cobainsport/android/oxygenrr-build/build7; D=/home/cobainsport/android/oxygenrr-build; H=/home/cobainsport/android/releases/OxygenRR-user-build7; mkdir -p "$K"
[ -z "$OXY_INHIBIT" ] && exec env OXY_INHIBIT=1 systemd-inhibit --what=sleep:idle --who=OxygenRR --why="ROM derleniyor" "$0" "$@"
[ -e "$H" ] && { echo "HATA: $H zaten var, uzerine yazmam"; exit 1; }
[ "$(df --output=avail -BG /home/cobainsport/android | tail -1 | tr -dc 0-9)" -ge 40 ] || { echo "HATA: diskte 40 GB'tan az yer var"; exit 1; }
cd /home/cobainsport/android/lineage || exit 1
source build/envsetup.sh >/dev/null 2>&1
lunch lineage_r11s-cp2a-user > "$K/lunch.log" 2>&1 || { echo "LUNCH HATASI"; tail -20 "$K/lunch.log"; exit 1; }
adim(){ local n=$1; shift; echo "$(date +%H:%M:%S) $n basladi"; "$@" > "$K/$n.log" 2>&1; local r=$?
  if [ $r -ne 0 ]; then echo "$(date +%H:%M:%S) $n HATALI ($r)"; grep -nE "error:|FAILED|neverallow|ERROR" "$K/$n.log" | head -30; tail -20 "$K/$n.log"; exit $r; fi
  echo "$(date +%H:%M:%S) $n tamam"; }
adim analiz m nothing
adim kucukler m Aperture OxygenCameraEngine SystemUI permissions-camera-samsung.xml
adim temizlik m installclean
adim recovery m recoveryimage
adim rom m bacon
P=out/target/product/r11s; Z=$(ls -t $P/lineage-24.0-*-UNOFFICIAL-r11s.zip | head -1)
mkdir -p "$H" && cp "$Z" "$H/" && ls -l --time-style=long-iso "$H" && "$D/kontrol7.sh" "$H"
