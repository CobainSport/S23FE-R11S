# OxygenRR OS v2.0 (Build #8) — Doğrulama Raporu

**Tarih:** 18 Aralık 2026  
**Cihaz:** Samsung Galaxy S23 FE (`SM-S711B`, kod adı `r11s`, Exynos 2200 `s5e9925`, 8 GB RAM)  
**Taban:** LineageOS 24.0 (`Android 17`, `CP2A.260605.016`, `userdebug`)  
**OTA Paketi:** `lineage-24.0-20261218-UNOFFICIAL-r11s.zip` (`1,1 GB`, VINTF `COMPATIBLE`)  
**SHA-256:** `572001c59b6193687d324a9cfc238fd4e1d489990e23b73299fcdd37687c2d0f`  
**Kernel:** `5.10.260` — **KernelSU `v3.3.2` (`32767`)** dahili (`CONFIG_KSU=y`), `TCP BBR`, `qcacld-3.0` debug/trace kapalı (`qdf_dp_trace=0`), SELinux `Enforcing`

---

## 1. Tek Katmanlı Mimari (CachyOS Felsefesi)

Önceki sürümlerdeki ikinci başlatıcı (`packages/OxygenLauncher`) derlemeden ve repodan tamamen kaldırıldı. Ana ekran, uygulama çekmecesi, hareketli gezinme (`TouchInteractionService`), son uygulamalar (`RecentsView`) ve Pil Tasarrufu Dummy Phone modu artık **tek sistem başlatıcısı (`Launcher3QuickStep`)** içinde çalışır.

| Bileşen | v1.0 (Build #6–#7) | v2.0 (Build #8 — Canlı) |
|---|---|---|
| Başlatıcı mimarisi | Çift katman (`OxygenLauncher` + arka planda `Launcher3`) | **Tek katman (`Launcher3QuickStep` v2.0)** |
| Başlatıcı RAM ayak izi | ~240 MB (iki ayrı süreç) | **~130 MB (tek süreç)** |
| Sistem boş / kullanılabilir RAM | — | **4,07 GB boş / 7,13 GB toplam** (`11 MB` swap) |
| Son uygulamalar | Standart yatay kartlar | **Dikey (yukarıdan aşağı) akış + sola/sağa kaydırarak kapatma** |
| Sistem telemetrisi | Çekmece içinde | **Son Uygulamalar sekmesinde canlı RAM / Pil % / Sıcaklık °C + Temizle kartı** |
| Çekmece arama çubuğu | Üst kısımda | **Alt kısımda (başparmak erişimi, IME klavye animasyonlu)** |
| Çekmece simgeleri | Karışık renkli | **Tüm uygulamalar tek kalıp Obsidyen `#141414` + `1dp #282828` çerçeve + beyaz** |
| Dummy Phone modu | Ayrı launcher içinde | **Doğrudan `Launcher3` içinde (`LOW_POWER=1` tetiklemeli)** |
| Pil yüzdesi | Simge yanında / yok | **Pil simgesinin içinde (`%XX`)** |
| Hızlı Ayarlar (QS) | Standart Android 17 kapsül | **Saf `#000000` zemin, 4 sütun `1×1` kare kutu (`#EB0028` aktif / `#141414` + `1dp` pasif)** |
| Parlaklık çubuğu | Kalın `40dp` kapsül | **İnce `6dp` `#EB0028` çizgi + `18dp` kırmızı başlık** |
| Bildirim kartları | Standart yuvarlak | **Saf `#000000` gölge + `8dp` köşe + `1dp #262626` çerçeve** |

---

## 2. Uygulanan Yamalar (`patches/`)

1. **`patches/frameworks-base-oxygenrr.patch`**
   - `SystemUI`: saf `#000000` bildirim/QS zemini (`shade_panel_fallback`, `notification_scrim_fallback`), boş `quick_settings_large_tiles_default_split` (4 sütun `1×1` kare), `10dp` kare köşe yarıçapı, `8dp` + `1dp #262626` çerçeveli bildirim kartları (`notification_material_bg.xml`), `#EB0028` / `#141414` + `1dp` kilitli Compose QS kutuları (`Tile.kt`), ince `6dp` `#EB0028` + `18dp` başlıklı parlaklık çubuğu (`BrightnessSlider.kt`), OnePlus kırmızı `1` kilit ekranı saati (`DigitalClockTextView.kt`).
2. **`patches/lineage-sdk-defaults.patch`**
   - Varsayılan dikey pil simgesi (`def_battery_style=0`) ve pil içi yüzde (`def_battery_percent=1`).
3. **`patches/frameworks-libs-systemui-iconloaderlib.patch`**
   - Tüm monokrom (temalı) simgelere `1dp #282828` Obsidyen dış çerçeve ve `#141414` arka plan (`MonoThemedBitmap.kt`, `ThemedIconDelegate.kt`).
4. **`patches/packages-apps-Launcher3-oxygenrr.patch`**
   - Dikey Son Uygulamalar (`VerticalListPagedViewHandler.kt` + `PortraitPagedViewHandler.kt` + `RecentsView.java` + `TaskViewDismissTouchController.kt` + `RecentsDismissUtils.kt` — çift yönlü sola/sağa kapatma ve 120 Hz gezinme korunarak).
   - Canlı `/proc/meminfo` + pil/sıcaklık + "Temizle" telemetri kartı (`OxygenOverviewTelemetryCard.kt`, `OxygenTelemetrySampler.kt`, `OverviewActionsView.java`).
   - Alt kısımda başparmak hizasında uygulama arama çubuğu (`ActivityAllAppsContainerView.java`, `LauncherAllAppsContainerView.java`, `AppsSearchContainerLayout.java`).
   - Yerleşik Pil Tasarrufu Dummy Phone modu (`OxygenDummyPhone.kt`, `Launcher.java`).
   - `ALLAPPS_THEMED_ICONS=true` varsayılanı ve `OxygenClockView.kt` tarih/pil/sıcaklık başlığı.
5. **`patches/kernel-samsung-s5e9925-bbr-wlan.patch`**
   - `CONFIG_KSU=y` (KernelSU `v3.3.2` / `32767`), `CONFIG_DEFAULT_TCP_CONG="bbr"`, `qcacld-3.0` (`wlan.ko`) debug/trace kapalı (`CONFIG_DP_TRACE=n`, `qdf_dp_trace=0`).
6. **`patches/device-samsung-r11s.patch` & `patches/device-samsung-s5e9925-common.patch`**
   - `0.25x` animasyon varsayılanları, `840×840` 60fps AMOLED boot animasyonu, Exynos 2200 `LOW_POWER` CPU/GPU frekans sınırları (`powerhint.json`), VoLTE `dedicated_bearer_wait_timer=-1` ve sıfır ses SELinux ihlali, `ApertureOverlayDevice` `0.6x/1x/3x` + `1080p60`.
7. **`patches/packages-apps-Aperture-oxygenrr.patch` & `patches/packages-overlays-Lineage-blacktheme.patch`**
   - OxygenRR Aperture Pro `#000000` × `#EB0028` kamera teması ve saf AMOLED siyah sistem teması.

---

## 3. Canlı Doğrulama Sonuçları (18 Aralık 2026)

- **Boot & SELinux:** Temiz açılış, SELinux `Enforcing`, `KernelSU Manager` → `Çalışıyor — Sürüm: 32767-7 (GKI)`.
- **Bellek (`dumpsys meminfo`):** Toplam `7,13 GB`, kullanılabilir/boş `4,07 GB`, kullanılan `3,0 GB`, swap `11 MB` (UN1CA'da `2,5–3,5 GB` swap vardı).
- **Görsel doğrulama:**
  - Ana ekran: `OxygenRR_AMOLED` (`1080×2340`) duvar kağıdı + `OxygenClockView` + `1dp` Obsidyen simgeler + pil içi `%XX⚡`.
  - Uygulama çekmecesi: tüm uygulamalar tek tip Obsidyen `#141414` + `1dp` çerçeve + alt kısımda `🔍 Uygulamalarda ara`.
  - Hızlı Ayarlar: saf `#000000`, 4 sütun `1×1` kare kutular, ince `6dp` `#EB0028` parlaklık çubuğu.
  - Bildirim gölgesi: saf `#000000`, `8dp` + `1dp #262626` çerçeveli bildirim kartları.
  - Son Uygulamalar: dikey kart akışı + canlı `RAM / Pil / Sıcaklık` barı + `Temizle` düğmesi.
  - Dummy Phone: Pil Tasarrufu (`LOW_POWER=1`) tetiklendiğinde otomatik geçiş + Exynos 2200 `powerhint` frekans kısma aktif.

---

## 4. Sonraki Tek Final Derleme İçin Bekleyen Cilalar

UFS aşınmasını azaltmak için yeni derleme yapılmadı; sonraki tek temiz kurulum (`clean flash`) derlemesine bırakıldı:
1. Parlaklık çubuğunu QS karelerinin altına alma (`QSFragmentCompose.kt`).
2. Çekmece alt arama çubuğu arkasına opak `#000000` maske ekleme (`Launcher3`).
3. `OxygenRR_AMOLED_1080x2340.png` duvar kağıdını `DEVICE_PACKAGE_OVERLAYS` içine gömme (temiz kurulumda varsayılan gelmesi için).
4. Kilit ekranı şarj göstergesinde gerçek **PPS / 25W** ve canlı `W (V / A)` durumunu gösterme (`KeyguardIndicationController`).
5. Tek `1×1` **Güç Modu** QS kutusu (`Normal` → `Performans` → `Ultra`) + `powerhint.json` 3 kademeli Exynos 2200 profili:
   - `Normal` (varsayılan): `1440 / 1824 / 1920 MHz`, GPU `605 MHz`, `EMS=Balance`
   - `Performans` (`FIXED_PERFORMANCE`): `1824 / 2515 / 2803 MHz`, GPU `1306 MHz`, `EMS=Performance`
   - `Ultra` (`LOW_POWER` + Dummy Phone): `1344 / 1440 / 960 MHz`, GPU `404 MHz`, `EMS=Power`
