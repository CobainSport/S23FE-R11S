# S23 FE (r11s) — Pil ve Performans Laboratuvarı

**Cihaz:** Galaxy S23 FE · SM-S711B · `r11s` · Exynos 2200 (s5e9925) · 8 GB RAM · 4500 mAh
**Hedef:** Cihazı olması gereken yazılım kalitesine getirmek: düşük boşta pil tüketimi, swap'sız akıcılık, düşük RAM kullanımı.

Şu anki ROM: UN1CA 3.1.0 (S22 / S901B One UI 8 tabanlı port), vendor S711BXXSFFZD2.
Claude devir notu: [CLAUDE.md](CLAUDE.md) · Başlangıç ölçümleri: [docs/baseline-2026-12-17.md](docs/baseline-2026-12-17.md) · Yol haritası: [docs/roadmap.md](docs/roadmap.md)

## Klasörler

| Yol | İçerik |
|---|---|
| `device/configs/` | Cihazdan çekilen fstab, build.prop, floating_feature, getprop (seri no. maskeli), lpdump, VINTF manifest |
| `device/extra_blobs/libui.so` | VNDK v31 `libui.so` (SHA-1 `8234cbe1…`) |
| `device/local_manifest.xml` | LineageOS 24.0 için r11s / s5e9925 ağaçları |
| `images/` | Bölüm imajları **git'te yok**, yalnızca `SHA256SUMS` var. Bkz. [images/README.md](images/README.md) |
| `scripts/` | CachyOS kurulumu, imaj çekme, blob çıkarma, pil teşhisi |
| `docs/` | Ölçümler ve plan |

## CachyOS'ta hızlı başlangıç

```bash
git clone https://github.com/CobainSport/S23FE-R11S.git ~/S23FE-R11S
cd ~/S23FE-R11S
./scripts/setup_cachyos.sh          # paketler, adb udev, ccache
# imajları Windows diskinden kopyala ya da telefondan yeniden çek:
./scripts/pull_images.sh            # root (Magisk) gerekir
sha256sum -c images/SHA256SUMS      # yalnızca aynı imajlar için geçerli
./scripts/collect_diag.sh           # pil/RAM teşhis raporu -> diag/<tarih>/
```

LineageOS derlemesi için: [docs/roadmap.md](docs/roadmap.md) → Aşama 3.
