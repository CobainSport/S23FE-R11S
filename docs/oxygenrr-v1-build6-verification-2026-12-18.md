# OxygenRR OS v1.0 (LineageOS 24.0 Build #6) — Live Verification Report

- **Date:** 2026-12-18
- **Device:** Samsung Galaxy S23 FE (`SM-S711B`, `r11s`, Exynos 2200 `s5e9925`, 8 GB RAM)
- **Build:** `lineage-24.0-20261217-UNOFFICIAL-r11s.zip` (`CP2A.260605.016`, `userdebug`, `test-keys`, VINTF `COMPATIBLE`)
- **OTA SHA-256:** `2e72d0f0f71f8005e7f9da35c4f4429c0686b943e5c4dfc3f51d427fada402f5`
- **Kernel:** `Linux 5.10.260-gaa11d13a8f4c-dirty #2 SMP PREEMPT Fri Dec 18 00:06:20 +03 2026`

## 1. Security, Trust & SELinux Status (No Attestation Spoofing)

| Check | Result | Notes |
|---|---|---|
| SELinux mode | **`Enforcing`** | Live `getenforce` |
| SELinux AVC denials (`dmesg`) | **0 denials** | Boot + `hal_power_default` + `audioserver` + `hal_audio_default` + `hal_camera_default` + `wlan.ko` |
| `ro.debuggable` / `ro.build.type` / `tags` | `0` / `userdebug` / `test-keys` | Planned future milestone: standard `user` + private `release-keys` build |
| Verified Boot (`ro.boot.verifiedbootstate`) | `orange` | Expected on unlocked bootloader |
| KeyMint HAL | **Online** | `IKeyMintDevice/default` + `IRemotelyProvisionedComponent/default` |
| DRM | **Online** | `drm.service.enabled=true`, `IDrmFactory/clearkey` |

## 2. Kernel, Network & Hardware Dummy Phone (`LOW_POWER`) Verification

| Feature | Baseline (`LOW_POWER=0`) | Ultra Stamina (`LOW_POWER=1`) | Restored (`LOW_POWER=0`) | Status |
|---|---|---|---|---|
| Exynos 2200 Little (`policy0`, A510) | `1728 MHz` | **`1344 MHz`** | `1728 MHz` | PASS |
| Exynos 2200 Mid (`policy4`, A710) | `2515 MHz` | **`1440 MHz`** | `2515 MHz` | PASS |
| Exynos 2200 Prime (`policy7`, X2) | `2803 MHz` | **`960 MHz`** | `2803 MHz` | PASS |
| Xclipse 920 GPU (`gpu_max_clock`) | `1306 MHz` | **`404 MHz`** | `1306 MHz` | PASS |
| `OxygenLauncher` Dummy Mode UI | Normal OxygenRR Home | **Auto Pitch-Black `ULTRA PİL MODU` (6 text apps, Red `1` clock)** | Normal OxygenRR Home | PASS |
| TCP Congestion Control | **`bbr`** (`reno bbr cubic`) | — | — | PASS |
| QCA6490 `wlan.ko` debug-off | Loaded (`7.8 MB` RAM, `qdf_dp_trace: 0`), Wi-Fi IP active | — | — | PASS |
| Swap / RAM pressure | **`11 MB` / `3.5 GB` swap used** | — | — | PASS |

## 3. Telephony, HALs & UI Visual QA

- **VoLTE / IMS:** Turk Telekom LTE Band 3 `IN_SERVICE`, `mVopsSupport=2`, `imsvoice.dedicated_bearer_wait_timer_millis_int = -1` active via `CarrierSettingsOverlayCommon`.
- **HALs Verified Online:** Camera2 (`ICameraProvider/internal/0`, 7 devices), Fingerprint (`IFingerprint/default`), Bluetooth Audio (`IBluetoothAudioProviderFactory/default`), NFC (`INfc/default`), Audio (`IAudioFlingerService`), Sensors (`28/28` running).
- **OxygenLauncher (`/product/app/OxygenLauncher/OxygenLauncher.apk`):** R8-shrunk `4.8 MB` (`versionCode=2`), universal Android 17 `AdaptiveIconDrawable.monochrome` silhouette engine + 28 bespoke Obsidian × OnePlus Red vector icons, `NestedScrollConnection` swipe-down drawer dismiss verified, auto + manual Dummy Phone Mode verified.
- **Stealth OxygenRR Settings (`SettingsOverlayCommon`):** Pure `#000000` background, `#F2F2F2` pure white icons in `#141414` obsidian badges (`Battery` / `System` in `#EB0028`), sharp `8–10dp` cards & search bar.
- **OxygenRR Aperture Pro (`Aperture` + `ApertureOverlayDevice`):** Locked Pitch Black `#000000` × OnePlus Red `#EB0028` shutter/mode UI (`CameraActivity` excluded from Monet override), `0.6x / 1x / 3x` logical zoom stops, `1080p60` exposed on back/front, cropped duplicate front `ID 3` hidden.
- **Boot Animation:** Upgraded to `840×840` 60fps (`2.0 MB`, `ZIP_STORED`), visually confirmed on boot.

## 4. Next Measurement Milestone

- Run `./scripts/collect_diag.sh --reset`, unplug overnight on Wi-Fi, then capture `./scripts/collect_diag.sh` to measure screen-off / Deep Doze current (`mA`) against UN1CA baseline (`96 mA` screen-off / `47 mA` deep doze).
