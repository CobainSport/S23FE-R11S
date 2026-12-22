# OxygenRR OS — Release Keys + User Derleme Raporu

**Tarih:** 21 Aralık 2026  
**Cihaz:** Samsung Galaxy S23 FE (SM-S711B, r11s, Exynos 2200)  
**ROM:** OxygenRR OS v2.0 (LineageOS 24.0 tabanlı)  
**Amaç:** Banka uygulamaları ve e-Devlet için `release-keys` + `user` derleme

---

## 1. Sorun

OxygenRR v2.0 (Build #8) şu anda `userdebug` + `test-keys` ile derleniyor:
- `ro.build.type=userdebug`
- `ro.build.tags=test-keys`
- `ro.debuggable=1`

Banka uygulamaları ve e-Devlet bu üç özelliği görüp çalışmayı reddediyor.

---

## 2. Çözüm: İki Değişiklik

### 2.1 Private Release Key Seti (`vendor/lineage-priv/keys`)

LineageOS'un `lineage-priv-template` mantığı kullanıldı:
- 90 platform anahtarı (2048 bit) + 80 APEX anahtarı (4096 bit)
- `keys.mk` → `PRODUCT_DEFAULT_DEV_CERTIFICATE := vendor/lineage-priv/keys/testkey`
- `Android.bp` → 80 `android_app_certificate` modülü
- `avb.pk8` + `avb_custom_key.bin` → AVB özel anahtarı

**Kritik nokta:** `build/soong/android/config.go:1528` `BuildKeys()` fonksiyonu:
```go
if strings.HasPrefix(defaultCert, "vendor/lineage-priv/") {
    return "release-keys"
}
```
Yani `PRODUCT_DEFAULT_DEV_CERTIFICATE` **mutlaka** `vendor/lineage-priv/` altında olmalı.

### 2.2 User Derleme Varyantı

`lunch lineage_r11s-user` ile derleme:
- `ro.build.type=user`
- `ro.build.tags=release-keys`
- `ro.debuggable=0`

---

## 3. Scriptler

### 3.1 `scripts/gen_release_keys.sh`

Ana anahtar üretici. Şu dosyaları üretir:
- `vendor/lineage-priv/keys/keys.mk`
- `vendor/lineage-priv/keys/Android.bp`
- `vendor/lineage-priv/keys/make_key.sh`
- `vendor/lineage-priv/keys/check_keys.py`
- 90 platform anahtarı (2048 bit)
- 80 APEX anahtarı (4096 bit)
- `avb.pk8` + `avb_custom_key.bin`

**Kullanım:**
```bash
ANDROID_ROOT=/home/cobainsport/android/lineage \
KEY_SUBJECT='/C=TR/ST=Istanbul/L=Istanbul/O=OxygenRR/OU=OxygenRR/CN=OxygenRR/emailAddress=oxygenrr@localhost' \
bash scripts/gen_release_keys.sh
```

### 3.2 `scripts/build_user.sh`

User varyantı derleme + doğrulama:
```bash
# Tam derleme + doğrulama
./scripts/build_user.sh

# Sadece doğrulama (out/ zaten varsa)
./scripts/build_user.sh --no-build
```

Doğrulama:
- `ro.build.type=user`
- `ro.build.tags=release-keys`
- `ro.debuggable=0`
- Fingerprint `release-keys` içeriyor
- `check_keys.py` ile APK/APEX imza kontrolü

---

## 4. Doğrulama

Derleme sonrası `out/target/product/r11s/system/build.prop` içinde:
```
ro.build.type=user
ro.build.tags=release-keys
ro.debuggable=0
ro.build.fingerprint=.../user/release-keys
```

`check_keys.py` tüm APK/APEX dosyalarının bilinen anahtarlarla imzalandığını doğrular.

---

## 5–7. Kurulum ve sonuç

Bu bölümlerin ilk hali (fastboot, KernelSU ile root gizleme, keybox) geçersizdi ve kaldırıldı: Samsung'da
bootloader fastboot'u yok, `user` derlemede root yok, sızdırılmış keybox kullanılmıyor. İmza anahtarları
değiştiği için veri sıfırlama gerekir. Güncel kurulum ve sonuç: `docs/oxygenrr-user-build-2026-12-22.md`.

---

## 8. Dosyalar

- `scripts/gen_release_keys.sh` — Anahtar üretici
- `scripts/build_user.sh` — User derleme + doğrulama
- `scripts/make_key.sh` — Tek anahtar üretici
- `scripts/check_keys.py` — APK/APEX imza doğrulayıcı
- `scripts/keys.mk.template` — keys.mk şablonu
- `vendor/lineage-priv/keys/` — Üretilen anahtarlar + keys.mk + Android.bp

---

## 9. Referanslar

- LineageOS `lineage-priv-template`: https://github.com/LineageOS/lineage-priv-template
- `build/soong/android/config.go:1524` `BuildKeys()`
- `build/make/core/config.mk:1426` `BUILD_KEYS`
- `vendor/lineage/config/common.mk:305` `-include vendor/lineage-priv/keys/keys.mk`
