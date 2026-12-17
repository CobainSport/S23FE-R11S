# OxygenRR Camera & GCam Engineering Matrix — Galaxy S23 FE (`r11s`)

*Prepared with Claude Opus 5.5 (`r11s-camera-design`) from live `diag/media_camera_r11s.txt` and LineageOS 24.0 `packages/apps/Aperture`.*

## 1. S23 FE (`r11s`) 7-Camera Hardware Matrix

| ID | Role | App-Visible | Sensor | Level / Capabilities | CFA | Active Array | RAW | Black / White | 35mm Equiv / Aperture | ISO (Analog Max) | Exposure (Std API) |
|---|---|---|---|---|---|---|---|---|---|---|---|
| **0** | Back Logical (`phys: 5, 6, 2`) | Yes | S5KGN3 (primary) | `FULL`, `RAW`, `MANUAL_SENSOR`, `BURST`, `LOGICAL_MULTI` | **GBRG** | `4080×3060` | `RAW_SENSOR` @30 | `0 / 1023` | `23.5 mm` `f/1.8` | `50–3200` (`640`) | `85 µs – 100 ms` |
| **1** | Front Wide | Yes | S5K3J1 | `LIMITED`, `RAW`, `MANUAL_SENSOR`, `BURST` | **GRBG** | `3648×2736` | `RAW_SENSOR` @30 | `0 / 1023` | `25 mm` `f/2.4` | `50–3200` (`800`) | `92 µs – 80 ms` |
| 2 | Back Ultrawide (physical) | Hidden | S5K3L6 | `LIMITED`, `RAW`, `PRIV_REPROC` | GRBG | `4000×3000` | `4000×3000` @30 | `0 / 1023` | `13.4 mm` `f/2.2` | `50–3200` (`640`) | `85 µs – 100 ms` |
| 3 | Front Cropped | Yes (ignore) | S5K3J1 | `LIMITED` (**no RAW**) | GRBG | `3280×2268` | — | `0 / 1023` | `29 mm` `f/2.4` | `50–3200` (`800`) | `92 µs – 80 ms` |
| 4 | Front Secure | Hidden | S5K3J1 | `SECURE_IMAGE_DATA` | GRBG | `3648×2736` | — | — | — | — | — |
| 5 | Back Main (physical) | Hidden | S5KGN3 (50MP 4-in-1) | `FULL`, `RAW`, `PRIV_REPROC` | GBRG | `4080×3060` | `4080×3060` @30 | `0 / 1023` | `23.5 mm` `f/1.8` | `50–3200` (`640`) | `85 µs – 100 ms` |
| 6 | Back 3x Tele (physical) | Hidden | HI847 | `FULL`, `RAW` | GRBG | `3264×2448` | `3264×2448` @30 | `0 / 1023` | `75.5 mm` `f/2.4` | `50–3200` (`640`) | `85 µs – 66 ms` |

## 2. Key HAL Facts Verified from `media_camera_r11s.txt`

- **4K60:** Standard Camera2 exposes `3840×2160` up to 30 fps; 4K60 requires Samsung's vendor session tag `samsung.android.control.recordingMaxFps` (`0x8000003E`), not standard `CONTROL_AE_TARGET_FPS_RANGE`.
- **1080p60 (`fhd|60`):** `1920×1080` stream reports `16.6 ms` min frame duration on ID 0 and ID 1 — candidate for `config_additionalVideoConfigurations` (verify real frame count via `ffprobe -count_frames`).
- **ZSL:** Not exposed on logical ID 0 or front ID 1 (`maxNumInputStreams=0`, no `PRIVATE_REPROCESSING`).
- **Lens Shading:** RAW frames arrive pre-corrected (`lensShadingApplied=TRUE`) — disable extra lens shading in GCam to avoid double-correction.

## 3. OxygenRR Aperture Pro Patch (Pitch Black `#000000` × OnePlus Red `#EB0028`)

1. `packages/apps/Aperture/app/src/main/java/org/lineageos/aperture/ApertureApplication.kt`: Exclude `CameraActivity` from Monet `DynamicColors` so camera UI keeps locked `#000000` × `#EB0028` while Settings follows system theme.
2. `packages/apps/Aperture/app/src/main/res/values/colors.xml`: `rec_red = #FFEB0028`, `oxygen_black = #FF000000`, `oxygen_red = #FFEB0028`.
3. `packages/apps/Aperture/app/src/main/res/values/themes.xml`: `Theme.Aperture.Camera` sets `colorPrimary`, `colorSecondaryContainer` → `oxygen_red`, `colorOnSecondaryContainer` → `white`, `colorSurface` & `android:colorBackground` → `oxygen_black` (keep `colorOnPrimary` untouched for `SecondaryBarButton`).
4. `packages/apps/Aperture/app/src/main/res/drawable/ic_shutter_base.xml`: `backplate` fill → `@color/oxygen_black`.
5. `device/samsung/r11s/rro_overlays/ApertureOverlayDevice/res/values/config.xml`:
   - `config_enableAuxCameras = false`
   - `config_ignoredAuxCameraIds = 2, 3, 4, 5, 6`
   - `config_logicalZoomRatios = (0, 0.6, 0.60000002), (0, 3, 3)`
   - `config_additionalVideoConfigurations = (0, fhd, 60), (1, fhd, 60)`

## 4. GCam (`AGC 9.2` / `BSG 9.2`) Settings for `r11s`

- **Active Camera IDs:** Back = `0` (logical multi-cam; aux buttons OFF because IDs 2/5/6 are hidden from 3rd-party packages), Front = `1` (ignore `3` and `4`).
- **RAW Format:** `RAW_SENSOR` (10-bit in 16-bit container; `4080×3060` back, `3648×2736` front).
- **Noise Model:** Start with HAL's per-frame `NoiseProfile` (or off) rather than copying another sensor's model.
- **Black Level:** Start at `0` (HAL-reported `0 / 1023`); if dark-frame check measures ~`64`, set `64`.
- **Lens Shading:** OFF (`lensShadingApplied=TRUE` already in RAW).
- **Color Filter Arrangement:** `GBRG` on ID 0, `GRBG` on ID 1.
- **Night Sight / Exposure:** Standard API caps shutter at `100 ms` (`66 ms` tele), analog ISO up to `640` back / `800` front.
