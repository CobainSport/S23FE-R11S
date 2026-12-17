#!/usr/bin/env bash
# Full rollback backup of the current phone state (UN1CA + stock/Magisk boot + EFS/IMEI).
# Read-only on the phone; writes compressed super + critical partitions to /home/cobainsport/android/backup-un1ca-<date>/.
set -euo pipefail

OUT="${1:-/home/cobainsport/android/backup-un1ca-$(date +%Y%m%d)}"
mkdir -p "${OUT}"

echo "[1/4] Checking ADB and Magisk root..."
adb get-state >/dev/null
adb shell su -c true || { echo "ERROR: Root (su) is not available over ADB." >&2; exit 1; }

echo "[2/4] Backing up vital EFS / modem / boot / vbmeta partitions to ${OUT}..."
for p in efs sec_efs cpefs radio boot init_boot vendor_boot dtbo recovery vbmeta vbmeta_system; do
    if adb shell "su -c 'test -e /dev/block/by-name/${p}'"; then
        echo "  -> ${p}.img"
        adb exec-out "su -c 'cat /dev/block/by-name/${p}'" > "${OUT}/${p}.img"
    else
        echo "  -> ${p} (not present, skipped)"
    fi
done

echo "[3/4] Backing up full super partition (streaming zstd compression)..."
echo "      This is ~11 GB raw -> ~3-4 GB compressed; please keep USB connected."
adb exec-out "su -c 'cat /dev/block/by-name/super'" | zstd -T0 -3 -o "${OUT}/super.img.zst"

echo "[4/4] Generating SHA256SUMS..."
(cd "${OUT}" && sha256sum *.img *.img.zst > SHA256SUMS)

echo
echo "=== Backup complete! ==="
ls -lh "${OUT}"
echo "Checksums saved to: ${OUT}/SHA256SUMS"
