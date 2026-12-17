# Bölüm imajları

`.img` dosyaları git'e girmez (toplam ~1.5 GB). Buraya şu yollardan biriyle koyun:

1. **Windows diskinden kopyalayın.** Orijinal konum:
   `C:\Users\dj_ca\.gemini\antigravity\scratch\r11s-blobs\images\`
   Sonra doğrulayın: `cd images && sha256sum -c SHA256SUMS`
2. **Telefondan yeniden çekin:** `./scripts/pull_images.sh` (root gerekir).
   Telefondaki ROM değiştiyse sağlama toplamları tutmaz. Bu normal.

| Dosya | Boyut | İçerik |
|---|---:|---|
| `vendor.img` | 1261 MB | EROFS: GPU, kamera HAL, RIL, Wi-Fi/BT, NFC, sensörler, TEE |
| `recovery.img` | 96 MB | Recovery + sgpu firmware (`vangogh_lite_unified.bin`) |
| `boot.img` | 64 MB | Stok kernel 5.10.237 (S711BXXSFFZD2) |
| `vendor_boot.img` | 32 MB | Vendor ramdisk + DTB |
| `init_boot.img` | 16 MB | Generic ramdisk (**Magisk yamalı**) |
| `dtbo.img` | 8 MB | DTBO |
| `vendor_dlkm.img` | 6.4 MB | Kernel modülleri |
| `odm.img` | 0.6 MB | ODM |
| `vbmeta.img` | 0.06 MB | AVB |

> **Uyarı:** Bu imajlar UN1CA çalışan cihazdan çekildi. UN1CA portu vendor'da değişiklik
> yapmış olabilir. Temiz blob için stok S711B firmware'ini (aynı sürüm: S711BXXSFFZD2)
> indirip oradan çıkarmak daha güvenlidir.
>
> **Yedek:** `boot.img` ve `vendor_boot.img` özel kernel denemelerinde geri dönüş yoludur. Silmeyin.
