# LineageOS 24.0 (`r11s`) Ağaç Denetimi — 17 Aralık 2026

> **Kaynak:** Claude Opus 5.5 (`--effort high`, salt-okunur plan modu) denetimi.  
> **Kapsam:** `/home/cobainsport/android/lineage/` altındaki `device/samsung/r11s`, `device/samsung/s5e9925-common`, `vendor/samsung/r11s`, `kernel/samsung/s5e9925`.

**Kritik ön uyarı:** Mevcut bootloader/modem (`S711BXXS9EYG1`, binary 9) ile bu build'in recovery kurulumu **`E3004` firmware kontrolü** nedeniyle duracaktır. Ayrıntı Bölüm 3, Risk #1'de.

---

## 1. LineageOS 24.0'da Zaten Düzelmiş Olanlar

| # | Konu | Kanıt |
|---|---|---|
| 1 | **`cnss_diag` (HELIUM debug logger) çalışmıyor.** Servis tanımı rc dosyasında dursa da ikilisi paketlenmemiş; `vold.decrypt=trigger_restart_framework` tetikleyicisi de FBE'de oluşmuyor. `cnss_dumpcollector` ve `loc_launcher`/lowi de aynı durumda. | `vendor/samsung/r11s/proprietary/vendor/etc/init/wifi_qcom_ap_exynos.rc:83,85,98`; `device/samsung/r11s/proprietary-files.txt:213-230` |
| 2 | **RAM Plus yok.** Yalnızca %50 `zram` (`lz4` + 512 MB flash writeback). Baseline'daki 3,5 GB swap / `kswapd0` yükünün ana kaynağı kalkıyor. | `device/samsung/s5e9925-common/configs/init/fstab.s5e9925:30`; `kernel/samsung/s5e9925/drivers/block/zram/zram_drv.c:62` |
| 3 | **`NetworkLocationLocator` (uid 1000) yok.** Samsung framework kaynaklı 9,5 saatlik wakelock kalkıyor. | AOSP framework |
| 4 | **Codec2 HAL kaynaktan derleniyor** (`samsung.hardware.media.c2-service` + `libExynosC2*`). H.264, HEVC, VP8, VP9, AV1 donanım çözücüler doğru limitlerle tanımlı, OMX kapalı. | `device-common.mk:66-80`; `configs/media/media_codecs_c2.xml:22-159`; `configs/props/vendor.prop:41,44` |
| 5 | **Wi-Fi sürücüsü `r11s`'e özel `qcacld-3.0` ağacından derleniyor.** Runtime PM + bus auto-suspend açık, QRTR wakeup 0; `qcom_cfg.ini`'de `gRuntimePM=1`, `gRuntimePMDelay=2500`, `gEnableModulatedDTIM=5`, `enable_mod_dtim_on_system_suspend=1`, `gEnablePacketLog=0`. | `drivers/net/wireless/Makefile:40-41`; `arch/arm64/configs/r11s.config:29-48`; `qcom_cfg.ini:68-70,79-80,200` |
| 6 | **Güç profili `r11s`'e ait (4500 mAh).** `batterystats` ölçümleri bu sefer anlamlı. | `device/samsung/r11s/rro_overlays/FrameworkResOverlayDevice/res/xml/power_profile.xml:165` |
| 7 | **Güç HAL varsayılanda tasarruflu modda (`EMS mode 1 = power-scenario`).** Dokunmada normal (6), uygulama açılışında boost. Governor `energy_aware`, cpuidle `teo`. | `configs/power/powerhint.json:57`; `s5e9925.dts:14204+`; `init.s5e9925.rc:33-38` |
| 8 | **Kernel debug yükü büyük ölçüde GKI ile aynı.** `KASAN_HW_TAGS`, `UBSAN_TRAP`, `KFENCE`, `PAGE_OWNER`, `SCHEDSTATS` çalışma anında kapalı/ucuz. | `arch/arm64/configs/s5e9925_defconfig:8207-8297` |

---

## 2. Build #2 İçin Yüksek Etkili ve Güvenli Optimizasyonlar (Öncelik Sırasıyla)

1. **`qcom_cfg.ini` içinde Wi-Fi firmware log ve per-packet trace kapatma *(Etki: yüksek, Risk: düşük)***
   - `gEnablefwlog` varsayılanı `1` (`hdd_config.h:500-506`) ve `enable_dp_trace` varsayılanı `true` (`wlan_dp_cfg.h:1041`). `cnss_diag` olmasa bile firmware log gönderip her pakette iz tutuyor.
   - **Değişiklik:** `qcom_cfg.ini`'yi ağaca (`device/samsung/r11s/configs/wifi/qcom_cfg.ini`) alıp `gEnablefwlog=0`, `enable_dp_trace=0`, `wake_lock_in_user_scan=0` ekle.
2. **Eksik ikililere ait ölü Wi-Fi init servislerini temizle *(Etki: düşük, temizlik)***
   - `cnss_diag`, `cnss_dumpcollector`, `loc_launcher`, `macloader` bloklarını `wifi_qcom_ap_exynos.rc:85-101` ve `wifi.rc:49,63`'ten çıkar.
3. **`qcacld-3.0`'ı debug/diag olmadan derle *(Etki: orta, Risk: düşük)***
   - `drivers/net/wireless/qualcomm/r11s/qcacld-3.0/configs/default_defconfig:800-803,825-831,1141,1158,1222,1276`'da `BUILD_DEBUG_VERSION=y`, `BUILD_DIAG_VERSION=y`, tüm log seviyeleri, `DP_TRACE`, `MTRACE`, WMI logging açık.
   - **Değişiklik:** `BUILD_DEBUG_VERSION=n`, `CONFIG_WLAN_LOG_DEBUG/ENTER/EXIT/INFO=n`, `DP_TRACE` kapalı. *(Önce madde 1'i tek başına ölç, sonra bunu ekle.)*
4. **`zram`'ı `lz4`'te bırak; `zstd`'yi sadece A/B testi olarak dene.**
   - 8 GB RAM + RAM Plus olmadan `lz4` pil ve gecikme açısından daha verimli (`CRYPTO_ZSTD=y` zaten var).
5. **TCP BBR ekle *(Etki: düşük-orta, mobil ağ verimi)***
   - `r11s.config`'e `CONFIG_TCP_CONG_ADVANCED=y`, `CONFIG_TCP_CONG_BBR=y` (`CONFIG_NET_SCH_FQ=y` zaten açık).
6. **GKI debug/snapshot seçeneklerine (`KASAN`, `UBSAN`, `DEBUG_SNAPSHOT`) dokunma** — vendor modül ABI'sini kırar. Tek düşük riskli aday: `sec_debug_test.ko` (`r11s.load:249`).
7. **`powerhint.json` `LOW_POWER` düzeltmesi:** Şu an `LOW_POWER` EMS mode 1 yazıyor ama mod 1 zaten varsayılan (`powerhint.json:57,212`). Pil tasarrufu moduna `GPUMaxFreq` ve `MemFreq` tavanı eklenebilir.
8. **(Opsiyonel)** `tcp_rmem` minimumunu (`init.s5e9925.rc:265`, 2 MB/soket) `4096 87380 8388608` olarak küçült.

---

## 3. Cihazda Doğrulanması Gereken Kritik Riskler

1. **Firmware kontrolü (`E3004`) — KRİTİK:**
   - Recovery, modem bölümünde (`sda18`) `FYI3|GZH3|EYI1|GZI4` arıyor (`firmware.sh.in:7`, `releasetools.py:31-34`).
   - `r11s` için geçerli olanlar: `S711BXXSAEYI1` (eski TEE) veya `S711BXXSJGZI4` (yeni TEE — `s5e9925-common` blob tabanı).
   - Mevcut cihazın bootloader/modemi **`S711BXXS9EYG1`** (binary 9), listede yok → kurulum `E3004` ile durur.
   - `S711BXXSJGZI4`'e çıkmak bootloader binary'yi **9 → J** yükseltir (**geri dönüşü olmaz**, flash öncesi kesin kullanıcı onayı gerekir).
2. **TEEgris uyumu:**
   - `tee.sh.in:6` modemde `FYI3|EYI1` bulamazsa `/vendor/etc/tee_new` (yeni TEEgris) bind-mount eder.
   - EYG1 (eski TEE) üzerinde yanlış yol seçilirse KeyMint/Gatekeeper/parmak izi bozulabilir veya bootloop olabilir. `S711BXXSJGZI4` güncellemesi bunu da çözer.
3. **VoLTE / VoWiFi (Türkiye operatörleri):**
   - Samsung IMS yerine Lineage `generic-ims` + S926B (S24+) RIL blob'ları kullanılıyor. Turkcell/Vodafone/TT üzerinde VoLTE, VoWiFi, SMS-over-IMS ve acil arama tek tek test edilmeli.
4. **Wi-Fi MAC adresi:** `macloader` olmadığı için `ip link show wlan0` ile kontrol edilmeli.
5. **PCIe suspend (`wlan_pci_wake_irq` / `cnss-qca6490 abort`):** Baseline ile aynı `collect_diag.sh` yöntemiyle gece boyu ölçülmeli.
6. **KASAN runtime kontrolü:** `dmesg | grep -i kasan` ile gerçekten kapalı mı kontrol et; açıksa cmdline'a `kasan=off` ekle.
7. **Donanım video çözme:** Instagram/YouTube oynatırken `dumpsys media.codec` içinde `c2.exynos.*` aktif mi ve `media.swcodec` CPU süresi düştü mü doğrula.

---

## Ölçüm Planı

1. Build #1 (temiz taban) kurulup 1 gece `collect_diag.sh` ile ölçülür.
2. Build #2'de sadece `qcom_cfg.ini` (`gEnablefwlog=0`, `enable_dp_trace=0`, `wake_lock_in_user_scan=0`) uygulanıp tekrar ölçülür.
3. Ardından `qcacld` debug-off + `powerhint` + BBR eklenip son ölçüm alınır.
