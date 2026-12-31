#!/bin/bash
# LineageOS ağacındaki değişiklikleri patches/ altına yazar. Kaynağa dokunmaz (geçici indeks kullanır).
# İkili dosyalar, Samsung dosyaları, imza anahtarları ve KernelSU kalıntısı alınmaz.
# Kullanım: scripts/gen_patches.sh [lineage dizini]
set -euo pipefail
L=${1:-$HOME/android/lineage}; R=$(cd "$(dirname "$0")/.." && pwd); T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
yama(){ # <ağaçtaki yol> <yama adı> [alınmayacak yollar...]
  local d=$L/$1 o=$R/patches/$2.patch; shift 2; local b; b=$(git -C "$d" merge-base HEAD refs/remotes/m/lineage-24.0)
  cp "$(git -C "$d" rev-parse --path-format=absolute --git-path index)" "$T/index"
  local h=(':(exclude)*.png' ':(exclude)*.jpg' ':(exclude)*.webp' ':(exclude)*.zip' ':(exclude)*.apk' ':(exclude)*.so' ':(exclude)*.jar' "$@")
  GIT_INDEX_FILE=$T/index git -C "$d" add -N -- . "${h[@]}"
  GIT_INDEX_FILE=$T/index git -C "$d" diff --no-color --no-ext-diff "$b" -- . "${h[@]}" > "$o"
  printf '%-52s %4s dosya\n' "$(basename "$o")" "$(grep -c '^diff --git' "$o" || true)"; }
yama build/make                       build-make-oxygenrr
yama device/lineage/sepolicy          device-lineage-sepolicy-recovery
yama device/samsung/r11s              device-samsung-r11s
yama device/samsung/s5e9925-common    device-samsung-s5e9925-common
yama frameworks/base                  frameworks-base-oxygenrr
yama frameworks/libs/systemui         frameworks-libs-systemui-iconloaderlib
yama hardware/google/pixel            hardware-google-pixel-oxygenrr
yama hardware/samsung                 hardware-samsung-camera-hal-r11s
yama hardware/samsung_slsi-linaro/exynos hardware-samsung-slsi-exynos-audio
yama kernel/samsung/s5e9925           kernel-samsung-s5e9925 ':(exclude)KernelSU' ':(exclude)drivers/kernelsu' ':(exclude)drivers/Kconfig' ':(exclude)drivers/Makefile'
yama lineage-sdk                      lineage-sdk-defaults
yama packages/apps/Aperture           packages-apps-Aperture-oxygenrr
yama packages/apps/Backgrounds        packages-apps-Backgrounds-oxygenrr
yama packages/apps/Dialer             packages-apps-Dialer-oxygenrr
yama packages/apps/DocumentsUI        packages-apps-DocumentsUI-oxygenrr
yama packages/apps/Launcher3          packages-apps-Launcher3-oxygenrr
yama packages/apps/LineageParts       packages-apps-LineageParts-oxygenrr
yama packages/apps/Settings           packages-apps-Settings-oxygenrr
yama packages/apps/ThemePicker        packages-apps-ThemePicker-oxygenrr
yama packages/apps/Twelve             packages-apps-Twelve-oxygenrr
yama packages/modules/Bluetooth       packages-modules-Bluetooth-oxygenrr
yama packages/modules/Wifi            packages-modules-Wifi-oxygenrr
yama packages/overlays/Lineage        packages-overlays-Lineage-blacktheme
yama packages/services/Telecomm       packages-services-Telecomm-oxygenrr
yama system/sepolicy                  system-sepolicy-recovery
yama vendor/lineage                   vendor-lineage-oxygenrr ':(exclude)*.ogg'  # sesler src/ altında
yama vendor/samsung/s5e9925-common    vendor-samsung-s5e9925-common  # yalnız .mk paket listesi, Samsung dosyası değil
