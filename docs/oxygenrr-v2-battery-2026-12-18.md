# Pil Ölçümü — OxygenRR OS v2.0 (Build #8) — 18 Aralık 2026

**ROM:** OxygenRR OS v2.0 (Build #8, LineageOS 24.0 / Android 17, `CP2A.260605.016`)  
**Kernel:** `5.10.260` + KernelSU `v3.3.2` + `TCP BBR` + `qcacld-3.0` (`qdf_dp_trace=0`)  
**Ölçüm penceresi:** `05:42:38` → `12:33:19` (**6 sa 50 dk**, `6 sa 47 dk` ekran kapalı + `3 dk` ekran açık, Wi-Fi bağlı, mobil şebeke açık)  
**Kaynak:** `./scripts/collect_diag.sh` (`diag/20261218-123319/`, git-ignored)

---

## 1. Özet Tablo (UN1CA 3.1.0 vs OxygenRR OS v2.0)

| Ölçüm | UN1CA 3.1.0 (17 Ara) | OxygenRR OS v2.0 (18 Ara) | Yorum |
|---|---|---|---|
| **Gerçek pil yüzdesi düşüşü** | ~`%1,5–2,0 / saat` | **`%100 → %95` (6 sa 50 dk) · Ekran kapalı `%4` (`%0,59 / saat`)** | **8 saat gecede ~`%4,7`!** |
| **Gerçek ekran kapalı akım (`%4 × 3832 mAh / 6,78 sa`)** | — | **`~22,6 mA`** *(4500 mAh ile ~26,5 mA)* | Hedef `15–25 mA` içinde |
| **`batterystats` ölçekli ekran kapalı akım** | `~96 mA` | **`58 mA`** *(bkz. fuelgauge 2,5× notu)* | Aynı sayaçta **%40 düşüş** |
| **Derin uyku (Deep Doze) oranı** | `%38` (`7,9 / 20,8 sa`) | **`%99,3`** (`6 sa 47 dk`, en uzun kesintisiz **3 sa 46 dk**) | Neredeyse kesintisiz uyku |
| **Ekran kapalı uyanık kalma** | `%18,4` (`3 sa 49 dk`) | **`%10,8`** (`44 dk`) | Belirgin azalma |
| **Wi-Fi donanım uykusu** | Uykuya geçemiyor | **`%94,6` uykuda** (`6 sa 27 dk`, Wi-Fi tahmini `1,13 mAh`) | Çok temiz |
| **`vendor.cnss_diag` debug logger** | Aktif (`16 dk` CPU) | **Yok (`0 dk`)** | Tamamen giderildi |
| **Wi-Fi multicast wakelock** | `4 sa 54 dk` | **`0 ms`** | Tamamen giderildi |
| **`NetworkLocationLocator` wakelock** | `9 sa 30 dk` | **`0 ms`** | Tamamen giderildi |
| **Kullanılan Swap (zram)** | **`3,5 GB`** (`kswapd0` 16 dk) | **`1,5 GB`** (`kswapd0` ~0) | `%57` daha az swap |

> **Fuelgauge `charge_counter` 2,5× ölçekleme bulgusu:**  
> `dumpsys battery` çıktısında `level: 95`, `Maximum capacity: 3832000` iken `Charge counter: 9148900` (`9148,9 mAh`) görünmektedir. Pil geçmişinde `%1` değişim başına `charge` sayacı tam `96 mAh` (`2,50 × 38,3 mAh`) hareket etmektedir. Bu nedenle `batterystats` tarafından yazılan `393 mAh` (`58 mA`), gerçek fiziksel **`~157 mAh` (`~23 mA`)** değerinin `2,5×` ölçeklenmiş hâlidir.

---

## 2. Kalan En Büyük 3 Uyandırma Kaynağı (6,8 saatte)

1. **QCA6490 Wi-Fi PCIe uyandırmaları:**
   - `wlan_pci_wake_irq`: `1677` kez (`36 dk 15 sn` — saatte ~247 uyandırma)
   - `qcom_rx_wakelock`: `2475` kez (`2 dk 36 sn`)
   - `Device 0000:01:00.0 failed to suspend: error -11`: `79` kez (`1 dk 59 sn`)
   - Ekran kapalıyken `32,24 MB` / `33.577` Wi-Fi paketi alınmış (LAN broadcast/mDNS + arka plan trafiği).
   - **Potansiyel iyileştirme:** `WCNSS_qcom_cfg.ini` içinde `gEnablePacketFilter` / `McastBcastFilter` / `gEnableModulatedDTIM` ince ayarı.
2. **WhatsApp arka plan senkronizasyonu (`com.whatsapp`):**
   - `#XmppLifecycleWorker`: **`17 dk 21 sn`** partial wakelock (toplam `27 dk` partial wakelock'un `%64`'ü!).
   - Çoğu zaman tam `qcom_rx_wakelock` suspend iptaliyle çakışıyor.
3. **Modem & IMS rutin periyodik yoklama:**
   - `umts_ipc0`: `1812` kez (`9 dk 45 sn`), `umts_ipc1`: `1743` kez (`9 dk 12 sn`), `RILJ_ACK_WL`: `1768` kez (`5 dk 56 sn`), `com.android.imsstack`: `53 sn` (`1042` paket).
   - Hücresel radyo `%87,5` uykuda (`5 sa 58 dk`), sinyal `%81,3` orta (`-118` / `-108 dBm`). Normal LTE/VoLTE bekleme davranışı.

---

## 3. Spigen 60W Şarj Hızı Gözlemi (Pil Geçmişinden)

`05:07:39` (`%72`, `charge=6878`) → `05:10:53` (`%76`, `charge=7299`):
- `%72 → %76` aralığında (normalde taper bölgesinde) `3 dk 14 sn`'de `+4%` (`~168` gerçek `mAh` → **`~3,1 A @ 4,3V ≈ 13,5–15 W`**) hızla doldu. Hızlı şarj sağlıklı çalışıyor.
