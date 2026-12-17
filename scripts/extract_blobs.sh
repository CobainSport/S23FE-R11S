#!/usr/bin/env bash
# Build a dump tree from images/ and run LineageOS extract-files.py for r11s.
# Usage: ./scripts/extract_blobs.sh /path/to/lineage-source
set -euo pipefail

LOS_DIR="${1:-}"
REPO="$(cd "$(dirname "$0")/.." && pwd)"
IMG_DIR="$REPO/images"
DUMP_DIR="$REPO/work/dump_root"
TMP="$REPO/work/ramdisk_tmp"

if [[ -z "$LOS_DIR" || ! -d "$LOS_DIR/device/samsung/r11s" ]]; then
    echo "Usage: $0 /path/to/lineage-source  (device/samsung/r11s must exist after repo sync)"
    exit 1
fi
for f in vendor odm vendor_dlkm; do
    [[ -f "$IMG_DIR/$f.img" ]] || { echo "Missing $IMG_DIR/$f.img (see images/README.md)"; exit 1; }
done

rm -rf "$DUMP_DIR" "$TMP"
mkdir -p "$DUMP_DIR" "$TMP"

echo "[1/4] Extracting EROFS images (no mount, no sudo)..."
for p in vendor odm vendor_dlkm; do
    fsck.erofs --extract="$DUMP_DIR/$p" "$IMG_DIR/$p.img"
done

echo "[2/4] Staging libui (VNDK v31)..."
for p in \
    "$DUMP_DIR/system_ext/apex/com.android.vndk.v31/lib64" \
    "$DUMP_DIR/system/system_ext/apex/com.android.vndk.v31/lib64" \
    "$DUMP_DIR/system/system/system_ext/apex/com.android.vndk.v31/lib64"; do
    mkdir -p "$p"
    cp -f "$REPO/device/extra_blobs/libui.so" "$p/libui.so"
done

echo "[3/4] Looking for sgpu firmware (vangogh_lite_unified.bin)..."
UNPACK="$LOS_DIR/system/tools/mkbootimg/unpack_bootimg.py"
mkdir -p "$DUMP_DIR/recovery/lib/firmware/sgpu"
found=""
for img in "$IMG_DIR/recovery.img" "$IMG_DIR/vendor_boot.img"; do
    [[ -f "$img" && -f "$UNPACK" ]] || continue
    rm -rf "$TMP/out" "$TMP/fs"; mkdir -p "$TMP/out" "$TMP/fs"
    python3 "$UNPACK" --boot_img "$img" --out "$TMP/out" >/dev/null
    for rd in "$TMP/out"/*ramdisk*; do
        [[ -f "$rd" ]] || continue
        (cd "$TMP/fs" && { lz4 -dc "$rd" 2>/dev/null || gzip -dc "$rd" 2>/dev/null || cat "$rd"; } \
            | cpio -idmu --quiet 2>/dev/null) || true
    done
    fw="$(find "$TMP/fs" -name vangogh_lite_unified.bin -print -quit)"
    if [[ -n "$fw" ]]; then
        cp -f "$fw" "$DUMP_DIR/recovery/lib/firmware/sgpu/"
        found="$(basename "$img")"; break
    fi
done
echo "  sgpu firmware: ${found:-NOT FOUND}"

echo "[4/4] Running extract-files.py..."
cd "$LOS_DIR/device/samsung/r11s"
if [[ -d "$LOS_DIR/vendor/samsung/s5e9925-common/.git" ]]; then
    ./extract-files.py --only-target -k "$DUMP_DIR"
else
    ./extract-files.py -k "$DUMP_DIR"
fi

echo "Done: $LOS_DIR/vendor/samsung/{r11s,s5e9925-common}"
