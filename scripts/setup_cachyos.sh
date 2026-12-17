#!/usr/bin/env bash
# CachyOS / Arch: packages for device work and LineageOS builds.
set -euo pipefail

sudo pacman -S --needed \
    base-devel git git-lfs repo python \
    android-tools android-udev \
    ccache lz4 zstd xz cpio erofs-utils squashfs-tools \
    zip unzip rsync bc bison flex gperf libxml2 openssl perl

# adb access without root: android-udev ships the rules and the adbusers group
sudo usermod -aG adbusers "$USER"

git lfs install

# ccache for repeated LineageOS / kernel builds
if ! grep -q USE_CCACHE "$HOME/.bashrc" 2>/dev/null; then
    cat >> "$HOME/.bashrc" <<'EOF'
export USE_CCACHE=1
export CCACHE_EXEC=/usr/bin/ccache
EOF
fi
ccache -M 50G

echo
echo "Done. Log out and back in so the adbusers group applies, then run: adb devices"
echo "If a prebuilt asks for libncurses.so.5: paru -S ncurses5-compat-libs"
