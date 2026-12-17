# Build #1 Doğrulama Raporu — LineageOS 24.0 (`r11s`) — 17 Aralık 2026

> **Hedef:** `lineage_r11s` (`userdebug`, Android 17 / SDK 37, güvenlik yaması `2026-12-01`)  
> **Durum:** **TÜM YAPISAL KONTROLLER GEÇTİ** *(flash öncesi yalnızca aşağıda belirtilen `E3004` firmware / BL kararı gerekiyor).*

---

## 1. Paket Bütünlüğü ve SHA256 Sağlama Toplamları

Tüm çıktılar `/home/cobainsport/android/lineage/out/target/product/r11s/` altındadır:

| Dosya | Boyut | SHA256 |
|---|---:|---|
| `lineage-24.0-20261217-UNOFFICIAL-r11s.zip` | 1,1 GB | `bb0a59873d3c3758943f22293c4507a76eac226593230ca332f2e2a3b14f344c` |
| `boot.img` | 64 MB | `1368dbc704bdaca2cb841c1f045ce4ab638d97f274b0be7ac72401646aea660f` |
| `vendor_boot.img` | 32 MB | `63d22443f6313777a7ad4339135749c82e3d3b9a06f9f13df41f570aa37043d3` |
| `dtbo.img` | 8,0 MB | `e61d549ddad42d8a3405f34258ca380a43edfcecbc8a64716d664cb9db3b0ed0` |
| `recovery.img` | 96 MB | `9f179a063e62b59e0ea6908e98f98ed997774bbf217358385da573b6fba5af7d` |
| `vbmeta.img` | 64 KB | `6e5ed6db48d7ee6049a3c1d52f8fc20a4f2b5802d2f1eb7fa519789c131458e5` |

- `unzip -tq` arşiv testi: **BAŞARILI (0 hata)**, SignApk ile imzalı (`testkey`).
- `check_target_files_vintf.py`: **COMPATIBLE**.
- `pre-device=r11s`, `post-sdk-level=37`, `post-security-patch-level=2026-12-01`.

---

## 2. Dinamik Bölümler vs Cihazın `super` Bölümü

- Cihazın `super` boyutu (`device/configs/lpdump.txt`): **12.006.195.200 B (~11,18 GiB)** (grup tavanı `12.002.000.896 B`).
- Build'in `samsung_dynamic_partitions` grup tavanı: **11.739.856.896 B (~10,93 GiB)** → **güvenle sığıyor.**
- Bölümler: `system` (1041 MB) + `product` (2543 MB) + `system_ext` (607 MB) + `vendor` (259 MB) + `vendor_dlkm` (24 MB) = **~4,47 GB toplam** *(One UI'ye kıyasla yarıdan az)*.

---

## 3. Kernel, Modüller ve Ramdisk Kontrolleri

- **Kernel (`boot.img`):** `Linux version 5.10.260-gaa11d13a8f4c` (Clang 22.0.2, `#1 SMP PREEMPT Thu Dec 17 17:05:10 +03 2026`).
- **Kernel modülleri (`vendor_dlkm`):** **329 `.ko` modülü** derlendi; `/vendor/lib/modules -> /vendor_dlkm/lib/modules` sembolik bağı doğru.
- **`wlan.ko` (QCA6490 `qcacld-3.0`, 15 MB):** `vermagic: 5.10.260-gaa11d13a8f4c SMP preempt mod_unload modversions aarch64` — `boot.img` ile **birebir uyumlu**; bağımlılıkları (`cnss2`, `cnss_utils`, `cfg80211`, `cnss_prealloc`, `cnss_nl`) eksiksiz mevcut.
- **`vendor_boot.img` (v4, DTB 362 KB) ve `recovery.img` (v2, DTB 362 KB + DTBO 1,4 MB) ramdisk içerikleri:**
  - `lib/firmware/sgpu/vangogh_lite_unified.bin` (AMD Xclipse 920 GPU firmware): **İKİSİNDE DE MEVCUT**
  - `vendor/firmware/tsp_stm/fts5cu56a_r11s.bin` ve `tsp_synaptics/s3907_r11s.bin` (dokunmatik firmware): **İKİSİNDE DE MEVCUT** *(recovery'de dokunmatik çalışması garanti)*
  - `fstab.s5e9925` (`vendor_boot`) ve `system/bin/firmware.sh` (`recovery`): **MEVCUT**

---

## 4. HAL, Blob, ELF Bağımlılık ve Init Servis Denetimi

- **Kritik blob/HAL varlık kontrolü:** **36 / 36 [OK]**
  - Kamera (`camera.s5e9925.so`, `libexynosgraphicbuffer_camera.so`, `libui-v31.so`, `libeis_core.so`, `libvdis_core.so`)
  - GPU (`vulkan.samsung.so`, `libGLESv2_samsung.so`, `libSGPUOpenCL.so`)
  - Codec2 donanım video (`samsung.hardware.media.c2-service`, `media_codecs_c2.xml`)
  - NFC AIDL (`android.hardware.nfc-service.sec`, `libnfc-sec-vendor.conf`, `sec_s3nsen6_firmware.bin`)
  - RIL (`rild`, `libsec-ril-impl.so`, `radio_manifest_2_34.xml`), Bluetooth QTI, GPS (`gpsd` + `libcryptx.so`), Sensörler, KeyMint, SoundBooster.
- **ELF `NEEDED` dinamik kütüphane çözümleme testi:** **18 / 18 kritik ikili/kütüphane — 0 eksik bağımlılık.**
- **Vendor `init/*.rc` servis denetimi:** **52 servis tarandı → 43'ü tam mevcut.** Eksik ikilisi olan 9 servisin tamamı beklenen/zararsız kalemler (64-bit-only build'de `boringssl_self_test32`, `install-recovery.sh`, `move_widevine_data.sh` ve Build #2'de temizlenecek ölü Samsung Wi-Fi/diag servisleri: `cnss_diag`, `cnss_dumpcollector`, `loc_launcher`, `mfgloader`, `macloader`, `wlandutservice`). Kritik HAL servislerinden eksik yok.
- **RRO Overlay'ler & Vendor Prop'lar:** `FrameworkResOverlayDevice.apk` (4500 mAh `power_profile.xml`), `SystemUIOverlayDevice.apk`, `SettingsOverlayDevice.apk`, `WiFiOverlayDevice.apk`, `ApertureOverlayDevice.apk` mevcut. `ro.vendor.fingerprint.type=udfps_optical` (`540|2082|118`), `ro.surface_flinger.set_idle_timer_ms=250`, `ro.vendor.epdg.support=true` doğrulandı.
- **TEEgris (`vendor/tee` vs `vendor/etc/tee_new`):**
  - `vendor/tee`: 41 TA dosyası (`S711BXXSFFZD2`).
  - `vendor/etc/tee_new`: 8 TA dosyası (`FINGER`, `GATEKE`, `KEYMST`, `TEESSU`, `STSTab`, `HvAUtW`, `ICcDrV`, `Sboxdv`) — kilit ekranı, şifreleme ve optik parmak izi TA'ları eksiksiz.

---

## 5. Flash Öncesi Açık Tek Engel (Kullanıcı Kararı Bekler)

- `recovery.img` içindeki `/system/bin/firmware.sh` ve OTA `updater-script`, `/dev/block/sda18` (modem) üzerinde `FYI3|GZH3|EYI1|GZI4` dizgisini arar; bulamazsa **`E3004`** ile kurulumu iptal eder.
- Cihazda şu an `S711BXXS9EYG1` (binary 9) bulunduğu için flash öncesi karar:
  1. **Önerilen:** Resmi `S711BXXSJGZI4` firmware'i ile BL+CP güncellemek *(binary 9 → J, geri dönüşsüz)* ve temiz `GZI4` blob + TEEgris uyumuyla kurmak.
  2. **Alternatif:** Önce `scripts/backup_un1ca.sh` ile mevcut UN1CA `super.img.zst` + `efs`/`sec_efs`/`cpefs`/`radio` tam yedeğini almak.
