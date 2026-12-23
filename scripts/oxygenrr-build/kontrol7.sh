#!/bin/bash
# Surum klasorundeki ROM'u denetler: imajlari zip'in icinden cikarir, sonra out/ ile karsilastirir.
export LC_ALL=C.UTF-8 LANG=C.UTF-8
H=${1:?surum klasoru}; L=/home/cobainsport/android/lineage; P=$L/out/target/product/r11s; B=$L/out/host/linux-x86/bin
export PATH=$L/prebuilts/jdk/jdk25/linux-x86/bin:$B:$PATH
hata=0; tamam(){ echo "  TAMAM  $*"; }; kotu(){ echo "  HATA   $*"; hata=1; }
Z=$(ls "$H"/lineage-24.0-*-UNOFFICIAL-r11s.zip | head -1)
echo "== zip"; unzip -tqq "$Z" && tamam "zip saglam" || kotu "zip bozuk"
for i in boot dtbo recovery vbmeta vendor_boot; do unzip -p "$Z" $i.img > "$H/$i.img" 2>/dev/null; if [ -s "$H/$i.img" ]; then :; elif [ -s "$P/$i.img" ]; then cp "$P/$i.img" "$H/$i.img"; echo "  NOT    $i.img zip'te yok, out'tan alindi"; else rm -f "$H/$i.img"; kotu "$i.img yok"; fi; done
echo "== derleme turu"; for kv in ro.build.type=user ro.build.tags=release-keys; do grep -qx "$kv" $P/system/build.prop && tamam "$kv" || kotu "$kv degil"; done
grep -qx "ro.debuggable=1" $P/system/build.prop && kotu "ro.debuggable=1" || tamam "debuggable kapali"
echo "== guvenlik"; for k in system:"$(find $P/vendor/etc/selinux $P/odm/etc/selinux -name precompiled_sepolicy 2>/dev/null | head -1)" recovery:$P/recovery/root/sepolicy; do n=${k%%:*}; f=${k#*:}; [ -s "$f" ] || { kotu "$n ilkesi bulunamadi"; continue; }; r=$($B/sepolicy-analyze "$f" permissive 2>/dev/null | tr '\n' ' '); if [ $n = system ]; then [ -z "$r" ] && tamam "sistemde serbest alan yok" || kotu "sistemde serbest alan: $r"; else echo "  BILGI  recovery serbest: ${r:-yok}"; fi; done
echo "== imzalar"; O=$(cd $L/vendor/lineage-priv/keys && python3 check_keys.py $P 2>&1); r=$?
Y=$(printf '%s\n' "$O" | grep "signed with an unknown key" | grep -E "^$P/(system|system_ext|product|vendor|odm)/" | grep -vE "/OxygenFossify(Gallery|Messages)\.apk |com\.android\.apex\.cts\.shim|CtsShim")
if printf '%s\n' "$O" | grep -qE "Traceback|No such file"; then kotu "imza denetimi calismadi"; printf '%s\n' "$O" | tail -3; elif [ -n "$Y" ]; then kotu "beklenmeyen imza:"; echo "$Y"; else tamam "imzalar bizim (Fossify ve CTS shim haric, onlar bilinen)"; fi
echo "== kamera motoru"; J=$P/system/framework/androidx.camera.extensions.impl.jar; for c in classes.dex classes2.dex; do cmp -s <(unzip -p $J $c) <(unzip -p $L/vendor/samsung/oxygenrr-camera/sec_camerax_impl.jar $c) && tamam "$c bizim" || kotu "$c farkli"; done
[ -s $P/system/etc/public.libraries-camera.samsung.txt ] && tamam "kutuphane listesi" || kotu "kutuphane listesi yok"; [ -e $P/vendor/framework/androidx.camera.extensions.impl.jar ] && kotu "Google ornegi vendor'da" || tamam "Google ornegi yok"
echo "== renk ve kose"; for o in OxygenAccent{Blue,Green,Orange,Purple,Silver,Teal} OxygenCornersOg{Android,Launcher,Settings,SystemUI} LineageBlackTheme; do [ -n "$(find $P/product/overlay -name "$o.apk")" ] && tamam "$o" || kotu "$o yok"; done
echo "== uygulamalar"; for a in OxygenFossifyGallery OxygenFossifyMessages Aperture OxygenCameraEngine Dialer DocumentsUI Launcher3QuickStep; do [ -n "$(find $P/{system,system_ext,product} -name "$a.apk" | head -1)" ] && tamam "$a" || kotu "$a yok"; done
echo "== son eklemeler"; ayar(){ aapt2 dump resources "$P/vendor/overlay/$1" 2>/dev/null | grep -A1 "bool/$2\$" | grep -qw "$3" && tamam "$2=$3" || kotu "$2 $3 degil"; }
ayar FrameworkResOverlayCommon.apk config_dozeAlwaysOnEnabled false; ayar LineageSDKOverlayCommon.apk config_chargingControlEnabled true
[ -z "$(find $P/{system,system_ext,product} -name "Profiles.apk" -o -name "org.lineageos.profiles.xml")" ] && tamam "Profiller yok" || kotu "Profiller hala var"
nm -D $P/vendor/lib64/libaudioproxy.so | grep -q "U sincos" && tamam "ses suzgeci" || kotu "ses suzgeci yok"
grep -rqs 'android.hardware.camera.front"' $P/vendor/etc/permissions && tamam "on kamera bildirimi" || kotu "on kamera bildirimi yok"
grep -qaF GETCOUNTRYREV $P/vendor/bin/hw/wpa_supplicant && tamam "Wi-Fi surucu komutlari" || kotu "Wi-Fi surucu komutlari yok"
[ -s $P/vendor/lib64/sensors.samsung.so ] && grep -qx "/vendor/lib64/sensors.samsung.so" $P/vendor/etc/sensors/hals.conf && tamam "parmak izi sensor parcasi" || kotu "parmak izi sensor parcasi yok"
ayar FrameworkResOverlayDevice.apk config_screen_off_udfps_enabled true; ayar FrameworkResOverlayDevice.apk config_screen_off_udfps_default_on true
OD=$(ls $L/prebuilts/clang/host/linux-x86/clang-*/bin/llvm-objdump | tail -1); "$OD" -dr --disassemble-symbols=stm_ts_irq_thread $P/vendor_dlkm/lib/modules/stm_ts.ko 2>/dev/null | grep -q "sysfs_notify" && tamam "surucu parmak haberi" || kotu "surucu parmak haberi yok"
# sinif kodunda ayar adi aranir: ayni ad hem SystemUI'da hem Ayarlar'da olmali
for a in SystemUI Settings; do f=$(find $P/system_ext $P/system -name "$a.apk" -path "*priv-app*" | head -1); [ -s "$f" ] || { kotu "$a.apk yok"; continue; }; unzip -p "$f" 'classes*.dex' > "$H/.dex"; for k in oxygenrr_three_finger_screenshot oxygenrr_status_bar_brightness oxygenrr_qs_columns oxygenrr_qs_rows; do grep -qaF "$k" "$H/.dex" && tamam "$a: $k" || kotu "$a: $k yok"; done; done; rm -f "$H/.dex"
echo "== build7 duzeltmeleri"
cmp -s $P/system/lib64/libcore2nativeutil.camera.samsung.so $L/vendor/samsung/oxygenrr-camera/lib64/libcore2nativeutil.camera.samsung.so && tamam "kamera motoru kutuphanesi" || kotu "kamera motoru kutuphanesi yok ya da farkli"
M=$(find $P/{system,system_ext,product} -name OxygenCameraEngine.apk | head -1); K=$(find $L/vendor/samsung/oxygenrr-camera -name "OxygenCameraEngine*.apk" | head -1); E=/home/cobainsport/android/kamera-tasima/yedek-build6/OxygenCameraEngine.apk
dx(){ for c in $(unzip -Z1 "$1" | grep -E '^classes[0-9]*\.dex$' | sort); do unzip -p "$1" $c; done | md5sum | cut -d' ' -f1; }
[ "$(dx $M)" = "$(dx $K)" ] && [ "$(dx $M)" != "$(dx $E)" ] && tamam "yamali kamera motoru" || kotu "kamera motoru eski ya da farkli"
grep -qs 'com.samsung.permission.HRM_EXT" uid="cameraserver"' $P/system_ext/etc/permissions/permissions-camera-samsung.xml && tamam "kamera isik sensoru izni" || kotu "kamera isik sensoru izni yok"
A=$(find $P/{system,system_ext,product} -name Aperture.apk | head -1); aapt2 dump strings "$A" 2>/dev/null | grep -q "RAW fotoğraf çekimini etkinleştir" && tamam "kamera cevirileri" || kotu "kamera cevirileri yok"
for k in frameworks/base/packages/SystemUI/src/com/android/systemui/biometrics/UdfpsHelper.kt; do S=$(find $P/system_ext -name SystemUI.apk -path "*priv-app*" | head -1); [ "$S" -nt "$L/$k" ] && tamam "SystemUI parmak izi duzeltmesinden yeni" || kotu "SystemUI eski"; done
(cd "$H" && sha256sum *.zip *.img > SHA256SUMS) && tamam "SHA256SUMS yazildi"
[ $hata -eq 0 ] && echo "SONUC: TEMIZ" || echo "SONUC: HATA VAR"; exit $hata
