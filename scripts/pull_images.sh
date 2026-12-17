#!/usr/bin/env bash
# Pull partition images from the phone over adb. Needs root (Magisk) on the phone.
# Usage: ./scripts/pull_images.sh [output_dir]   (default: images/)
set -euo pipefail

OUT="${1:-$(cd "$(dirname "$0")/.." && pwd)/images}"
mkdir -p "$OUT"

adb get-state >/dev/null
adb shell su -c true || { echo "Root (su) is not available on the phone."; exit 1; }

# Physical partitions
for p in boot init_boot vendor_boot dtbo recovery vbmeta; do
    echo "-> $p"
    adb exec-out "su -c 'cat /dev/block/by-name/$p'" > "$OUT/$p.img"
done

# Logical partitions inside super
for p in vendor odm vendor_dlkm; do
    echo "-> $p"
    adb exec-out "su -c 'cat /dev/block/mapper/$p'" > "$OUT/$p.img"
done

ls -la "$OUT"/*.img
echo "Compare with images/SHA256SUMS only if the phone still runs the same firmware."
