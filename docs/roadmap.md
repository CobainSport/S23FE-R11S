# Yol haritası

Her aşamadan sonra aynı ölçüm yapılır: tam şarj, `collect_diag.sh --reset`, bir gece ekran kapalı,
ertesi sabah `collect_diag.sh`. Karşılaştırılan değer **ekran kapalı ortalama mA**.

| Aşama | İş | Beklenen ekran kapalı akım (tahmin) |
|---|---|---|
| 0 | Başlangıç (UN1CA 3.1.0) | ~96 mA (ölçüldü) |
| 1 | Mevcut ROM'da canlı ayarlar | ~40–50 mA |
| 2 | Ölçüm + ayar uygulaması (kernel manager) | Aşama 1'in sistematik hali |
| 3 | LineageOS 24.0 derlemesi | ~15–25 mA |
| 4 | Özel kernel | 3'ün üzerine ek kazanç |

## Aşama 1 — Canlı ayarlar (geri alınabilir)

- `cnss_diag` durdur: `adb shell su -c 'setprop ctl.stop vendor.cnss_diag'` (yeniden başlatınca geri gelir)
- RAM Plus kapat: Ayarlar → Cihaz bakımı → Bellek → RAM Plus → Kapalı (yeniden başlatma gerekir)
- Gerekirse 5G → LTE

## Aşama 2 — Ölçüm + ayar uygulaması

Root ile `/sys` ve `/proc` ayarları: CPU min/max ve governor, sgpu frekans sınırı, zram boyutu ve
algoritması, swappiness, LMK, servis durdurma. Asıl değer: A/B profil uygulayıp ekran kapalıyken
`/sys/class/power_supply/battery/current_now` örneklemek ve uyandırma nedenlerini saymak.
Kazanan ayarlar Aşama 3/4'e kalıcı olarak taşınır.

## Aşama 3 — LineageOS 24.0

Gereksinim: ~350 GB boş disk, 32 GB+ RAM (48 GB var), `scripts/setup_cachyos.sh`.

```bash
mkdir -p ~/android/lineage && cd ~/android/lineage
repo init -u https://github.com/LineageOS/android.git -b lineage-24.0 --git-lfs --no-clone-bundle
mkdir -p .repo/local_manifests
cp ~/S23FE-R11S/device/local_manifest.xml .repo/local_manifests/r11s.xml
repo sync -c -j"$(nproc)" --force-sync --no-tags --optimized-fetch --prune
~/S23FE-R11S/scripts/extract_blobs.sh ~/android/lineage
source build/envsetup.sh && breakfast r11s && mka bacon
```

Ağaçlar (Aralık 2026 itibarıyla aktif):
- `ExtremeXT/android_device_samsung_r11s` (lineage-24.0, resmi değil)
- `LineageOS/android_device_samsung_s5e9925-common` (lineage-24.0)
- `LineageOS/android_kernel_samsung_s5e9925` (lineage-24.0)

Bilinen ödünler: Samsung kamera işlemesi yok (GCam ile kısmen telafi), VoLTE/IMS durumu derlemede doğrulanmalı.

## Aşama 4 — Özel kernel

Kaynak: `LineageOS/android_kernel_samsung_s5e9925` veya Samsung açık kaynak (SM-S711B).
Fikirler: Samsung debug/log seçeneklerini kapatma, Wi-Fi/cnss uyku sorunları, zram zstd, BBR.
Geri dönüş: `images/boot.img` + `images/vendor_boot.img` yedekleri.
Undervolt/overclock önerilmez: Exynos 2200 voltaj tabloları ECT'de, risk yüksek, kazanç düşük.
