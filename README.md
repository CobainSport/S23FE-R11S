# OxygenRR OS v2.0 — Samsung Galaxy S23 FE (`r11s`)

**Cihaz:** Galaxy S23 FE · `SM-S711B` · `r11s` · Exynos 2200 (`s5e9925`) · 8 GB RAM · 4500 mAh · QCA6490 Wi-Fi  
**ROM:** **OxygenRR OS v2.0 (Build #8)** — LineageOS 24.0 (`Android 17`, `CP2A.260605.016`) tabanlı, tek katmanlı, sıfır şişkinlik odaklı Custom ROM  
**Kernel:** `5.10.260` · `TCP BBR` · `qcacld-3.0` debug/trace kapalı

> **Güncel sürüm (23 Aralık 2026):** `user` + `release-keys` build7; root, KernelSU ve keybox yok. Aşağıdaki v2.0 bölümü eski sürümü anlatır. Ayrıntı: [docs/oxygenrr-user-build7-2026-12-23.md](docs/oxygenrr-user-build7-2026-12-23.md)
>
> Devir notu: [CLAUDE.md](CLAUDE.md) · v2.0 Doğrulama: [docs/oxygenrr-v2-build8-verification-2026-12-18.md](docs/oxygenrr-v2-build8-verification-2026-12-18.md) · Başlangıç UN1CA ölçümü: [docs/baseline-2026-12-17.md](docs/baseline-2026-12-17.md)

## Öne Çıkanlar (v2.0)

- **Tek katmanlı arayüz:** İkinci launcher yok; tüm ana ekran, uygulama çekmecesi, 120 Hz gezinme, dikey son uygulamalar ve Dummy Phone modu doğrudan `Launcher3QuickStep` içinde (~130 MB tek süreç, ~4,0 GB boş RAM, 11 MB swap).
- **Saf `#000000` AMOLED × OnePlus Kırmızı (`#EB0028`):**
  - 4 sütunlu `1×1` kompakt kare Hızlı Ayarlar kutuları (`#EB0028` aktif / `#141414` + `1dp` pasif) ve ince `6dp` kırmızı parlaklık çubuğu.
  - Pil simgesi **içinde** pil yüzdesi (`%XX`).
  - `8dp` köşeli, `1dp #262626` çerçeveli bildirim kartları ve `0.25x` animasyon hızı.
  - Tüm uygulamalarda tek tip Obsidyen `#141414` + `1dp #282828` monokrom simgeler ve alt kısımda başparmak hizasında çekmece arama çubuğu.
  - Dikey Son Uygulamalar + sola/sağa kaydırarak kapatma + canlı `/proc/meminfo` RAM / Pil / Sıcaklık / Temizle kartı.
- **Pil & Donanım:**
  - Pil Tasarrufu (`LOW_POWER`) ile otomatik **Dummy Phone** arayüzü + Exynos 2200 donanımsal CPU/GPU frekans sınırları (`powerhint.json`).
  - `qcacld-3.0` (`wlan.ko`) debug/DP trace kapalı, `TCP BBR` varsayılan, VoLTE ses/bearer düzeltmeleri, OxygenRR Aperture Pro kamera (`0.6x/1x/3x`, `1080p60`).

## Klasörler

| Yol | İçerik |
|---|---|
| `patches/` | LineageOS 24.0 üstüne güncel kaynak yamaları; `scripts/gen_patches.sh` ile üretilir (`frameworks/base`, `Launcher3`, `iconloaderlib`, `lineage-sdk`, `kernel`, `device`, `Aperture`, `BlackTheme`) ve RRO overlay dosyaları |
| `device/configs/` | Cihazdan çekilen referans `fstab`, `build.prop`, `floating_feature`, `getprop` (seri no. maskeli), `lpdump`, VINTF manifest |
| `device/extra_blobs/libui.so` | VNDK v31 `libui.so` (SHA-1 `8234cbe1…`) |
| `device/local_manifest.xml` | LineageOS 24.0 için `r11s` / `s5e9925` ağaçları |
| `docs/` | UN1CA başlangıç ölçümleri, VoLTE/Kamera incelemeleri, v1.0 ve v2.0 doğrulama raporları, yol haritası |
| `scripts/` | CachyOS kurulumu, imaj/blob çıkarma, pil teşhisi (`collect_diag.sh`), AMOLED boot animasyonu üreteci (`gen_oxygenrr_bootanim.py`) |
| `images/` | Bölüm imajları **git'te yok**, yalnızca `SHA256SUMS` ve [images/README.md](images/README.md) bulunur |

## Pil & RAM Ölçümü

```bash
./scripts/collect_diag.sh --reset   # pil istatistiğini sıfırla, kabloyu çek (1 gece)
./scripts/collect_diag.sh           # sabah raporu -> diag/<tarih>/ (git-ignored)
```
