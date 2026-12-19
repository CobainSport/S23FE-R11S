# OxygenRR OS v2.0 — 6-Hour Real-World Outdoor / Mobile Data Battery Run (2026-12-18)

**Device:** Samsung Galaxy S23 FE (`SM-S711B` / `r11s`, Exynos 2200 `s5e9925`)  
**Build:** OxygenRR OS v2.0 (Build #8, LineageOS 24.0 / Android 17 `CP2A.260605.016`) + KernelSU v3.3.2 + 29-pkg CachyOS debloat  
**Window:** `2026-12-18 16:38` → `22:39` (`5h 59m 37s` on battery, mostly outdoor LTE + Bluetooth Apple Music)  
**Source dump:** `diag/20261218-223913/` (local diagnostic directory, gitignored)

## Summary Metrics

| Metric | Value | Notes |
| --- | --- | --- |
| Total time on battery | **5h 59m 37s** | Uptime `2h 56m 53s` |
| Screen-on time (SOT) | **1h 29m 06s** (51x) | Real discharge **22%** (~14.7%/h → ~6.5h SOT pace under LTE+BT+video) |
| Screen-off time | **4h 30m 30s** | Real discharge **15%** (includes 17.5m flashlight, BT music, LTE, BLE scan) |
| Total real battery drop | **35–37%** | Ended at **58%** (`3901 mV`, cool **23.5 °C**) |
| Samsung `charge_counter` | `3468 mAh` scaled | **~1387 mAh real** (`÷ 2.5` Samsung `max77705` scale: ~588 mA on / ~114 mA off) |
| RAM (`meminfo`) | **4.21 GB free** / 2.96 GB used | Total `7.13 GB`, zero leak |
| ZRAM | **256 MB physical** (`656 MB` swap) | Down ~80% vs UN1CA's `3.5 GB` swap |

## Subsystem & Top App Breakdown

- **Mobile Radio (LTE):** `349 mAh` (`407 MB` Rx + `36 MB` Tx, `3h 57m` kernel active, `2h 14m` Rx) — primary expected outdoor drain.
- **Instagram (`com.instagram.android`):** `165 mAh` (`26m` fg, **`59m 39s` bg / `43.3 mAh`** — unrestricted during this run).
- **Chrome (`com.android.chrome`):** `68.1 mAh` (`16m` fg, `49m` bg).
- **Flashlight (`SystemUI`):** `48.5 mAh` (`20m 54s` total, `17m 27s` screen-off).
- **Apple Music (`com.apple.android.music`):** `42.4 mAh` (`53m 33s` audio playback over Bluetooth).
- **VoLTE / Calls (`com.android.imsstack` + `phone`):** `39.0 mAh` + `71.7 mAh`.
- **Google Play Services (`com.google.android.gms`):** `33.1 mAh` — **caught background leak:**
  - `Bluetooth Scan`: **`1h 29m 38s`** total (**`45m 33s` continuously running in background**, `1436` scan results / `815` background) + `CollectionLib-SigCollector` (`5m 02s`).
- **WhatsApp (`com.whatsapp`):** `32.1 mAh` (`#XmppLifecycleWorker` `35m 20s` wakelock across LTE transitions).
- **OxygenRR `Launcher3`:** only **`9.36 mAh`** across the entire 6-hour session.

## Live Mitigations Applied After This Run

1. Disabled always-on background Bluetooth & Wi-Fi scanning:
   - `settings put global ble_scan_always_enabled 0`
   - `settings put global wifi_scan_always_enabled 0`
2. Restricted Instagram background execution:
   - `cmd appops set com.instagram.android RUN_ANY_IN_BACKGROUND ignore`
   - `am set-standby-bucket com.instagram.android restricted`
