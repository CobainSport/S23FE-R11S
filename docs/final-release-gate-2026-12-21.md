# OxygenRR Final — çıkış kapısı (21 Aralık 2026)

Amaç: "Bitti"nin tanımı. Bu liste **dondurulmuştur**: bundan sonra bulunan her yeni şey §4'e
(v2.2) yazılır, Final'i bekletmez. Exynos 2200 kapalı kaynak olduğu için "sıfır sorun" hedef değildir;
hedef **engelleyici yok + bilinen sorunlar yazılı**.

`user` + release-keys geçişi **data wipe** ister (`docs/release-keys-user-build-2026-12-21.md` §5).
Uygulamalar, ayarlar, KernelSU modülleri ve keybox gider. Bu yüzden Final'de olması gereken her şey
flash'tan **önce** ROM'a girer; flash sonrası kurcalama yok.

## 1. Derlemeden önce verilecek kararlar (kullanıcı)

| # | Karar | Öneri |
|---|---|---|
| K1 | Derlemeden çıkan uygulamalar | Aperture, Updater, Jelly, Twelve, Recorder, Profiles |
| K2 | Dolby varsayılanı | Kullanıcı Ayarlar → Ses → Dolby Atmos'u açıp dinlesin; beğenirse açık gelsin |
| K3 | Akıllı şarj varsayılanı | Açık, otomatik mod (alarm saatine göre %100) |
| K4 | Private DNS varsayılanı | Açık; sağlayıcıyı kullanıcı seçer (ya da kapalı) |
| K5 | GMS mi microG mi | Wipe anı geçişin tek doğal anı. Integrity iki yolda da aynı (tavan BASIC) |
| K6 | KernelSU `user` derlemede kalsın mı |
| K7 | Çağrı sonu "crash" sesi (21 Ara bulgusu) | ✅ **Karar: kaldır. Uygulandı** → `patches/packages-services-Telecomm-oxygenrr.patch` (§6) |
| K8 | Varsayılan uygulamaların daha iyileri | ✅ **Karar + uygulandı (§7):** Fossify Gallery ← Glimpse, Fossify Messages ← AOSP Messaging (varsayılan SMS). **AOSP klavye (LatinIME) kalır**: kullanıcı kararı, dokunulmaz. Dialer/Kişiler/Saat/Etar/DocumentsUI kalır |

## 6. Çağrı sonu sesi (K7)

Kaynak: `packages/services/Telecomm` → `CallAudioManager.shouldPlayDisconnectTone()` → `InCallTonePlayer`
`TONE_CALL_ENDED` → `res/raw/endcall.ogg` (0,75 s, MediaPlayer, `STREAM_VOICE_CALL`). Sen kapatsan da
karşı taraf kapatsa da **her** çağrı sonunda çalar (log: TC@18 LOCAL, TC@19 REMOTE, TC@20 LOCAL → hepsi Tone 27).

Log sırası (TC@19, 14:19:15–17): RX underrun → ImsMedia akışları kapatır → **16.069 ton başlar** →
16.206–16.257 HAL `update_call_stream`: PCM kapat/aç, `E: already unrouted`, `set Volume(0:0)` →
17.11 ton biter → 17.15 mod normal → 17.28 `communication-handset` → `media-handset` yeniden rota.
Yani ton, sökülmekte olan çağrı yolundan çalınıyor.

**21 Ara: kullanıcı (b)'yi doğruladı:** ton "patlak hoparlör gibi" çıkıyor. Olası iki neden: ton çalarken yolun
sökülmesi (PCM kapat/aç, kazanç 0) ve/veya Pixel için hazırlanmış basları dolgun tonun kulaklık hoparlöründe
çağrı kazancıyla patlaması. Düzeltme ikisinde de aynı.

- (a) Ton olduğu gibi duyuluyor (One UI'da yok, yabancı geliyor) → düzeltme: tonu kaldır ya da değiştir.
- (b) Ton bozuk çıkıyor → düzeltme yine en sağlamı tonu kaldırmak; HAL sırasını düzeltmek kapalı blob
  (`audio.primary.s5e9925`) yüzünden pahalı.
- İki durumda da düzeltme küçük bir Telecom yaması: `TONE_CALL_ENDED` → çalma.

**Uygulama (21 Ara):** `CallAudioManager.playToneForDisconnectedCall()` içinde `TONE_PROP_PROMPT` artık
`TONE_CALL_ENDED`'e eşlenmiyor; `TONE_INVALID` kalıyor → `completeDisconnectToneFuture()`. Bu, cevapsız
çağrıların zaten izlediği yol (log TC@23/24: DISCONNECTED → doğrudan `setMode(MODE_NORMAL)`). Meşgul,
yoğunluk, numara hatası tonları korunuyor. `InCallTonePlayer`'a dokunulmadı (durum makinesi TONE/HOLDING'de
"ton bitti" beklerken takılmasın diye). Telecomm yerel dalı: `oxygenrr` (commit `dbf387fb5`).
Not: `tests/.../CallAudioManagerTest.java:1193` (`disconnectCall` yardımcısı) bu tonu bekliyor; birim testi
imaja girmez, güncellenmedi.

**Doğrulama (flash sonrası, §3'e eklendi):** 2–3 çağrıyı kendin kapat, 2–3'ünü karşı taraf kapatsın. Ton
olmamalı. Bundan sonra yine "pat" sesi gelirse neden ton değil, `communication-handset → media-handset`
rota geçişidir → v2.2.

## 7. Gömülü uygulamalar (K8)

| Gömülen | Yerine geçtiği | Sürüm | Kaynak | Boyut | SHA-256 |
|---|---|---|---|---|---|
| `org.fossify.gallery` | Glimpse | 1.14.3 (vc 52, arm64-v8a) | github.com/FossifyOrg/Gallery releases | 17,5 MB | `9fd3e3ba…42da67` |
| `org.fossify.messages` | AOSP Messaging (`messaging`) | 1.10.3 (vc 27) | github.com/FossifyOrg/Messages releases | 6,8 MB | `76cb0756…628674` |

İmzalayan (ikisi de): `C=IN, O=Fossify, CN=Naveen Singh`, cert SHA-256 `affdb124…6ff292`.

Seçim gerekçesi ("fiyat/performans"): ikisi de açık kaynak (ROM'a gömülebilir), yerel Kotlin (Flutter gibi
ağır motor yok), aktif bakım, Türkçe, reklam/telemetri yok. Aves (Flutter, daha ağır) ve Google Mesajlar
(kapalı kaynak, gömülemez; bu cihazda RCS de büyük ihtimalle açılmaz) elendi. **Fossify Messages'ta RCS yok**
(SMS/MMS). Dialer değiştirilmedi: IMS/VoLTE'ye bağlı, Final öncesi telefon yoluna risk eklenmez.

Dosyalar:
- `device/samsung/r11s/prebuilt/apps/Android.bp` (`android_app_import`, `presigned`, `preprocessed`,
  `dex_preopt` kapalı, `product_specific`, ayrıcalıksız, `overrides: ["Glimpse"]` / `["messaging"]`).
  Kopyası: `patches/overlays/r11s/prebuilt/apps/`.
  **Neden `preprocessed`:** ilk derlemede Soong dex/JNI'yi sıkıştırılmamış hâle getirip APK'yi değiştirdi →
  Fossify'ın yalnız-v2 imzası bozuldu (`apksigner: DOES NOT VERIFY`), PackageManager uygulamayı reddederdi.
  `preprocessed` ile APK bayt bayt kurulur. `skip_preprocessed_apk_checks` **eklenmez**: iki APK de kontrolleri
  zaten geçiyor, Soong gereksiz bayrağı hata sayıyor.
- `device.mk` → `PRODUCT_PACKAGES += OxygenFossifyGallery OxygenFossifyMessages`
- `FrameworkResOverlayDevice` → `config_defaultSms = org.fossify.messages` (wipe sonrası ilk açılışta rol buna gider)
- APK'ler git'te değil: `scripts/fetch_prebuilt_apps.sh` (sürüm + SHA-256 sabit). **Final derlemeden önce çalıştır.**

Final derleme sonrası kontrol: `installed-files-product.txt` içinde Fossify ikilisi **var**, `Glimpse` ve
`messaging` **yok**.

**Modül derleme doğrulaması (21 Ara 21:51, userdebug, `m Telecom OxygenFossifyGallery OxygenFossifyMessages
FrameworkResOverlayDevice`): başarılı.**
- `product/app/OxygenFossify{Gallery,Messages}/*.apk`: SHA-256 kaynakla aynı (`9fd3e3ba…`, `76cb0756…`),
  `apksigner` Fossify imzasıyla doğruluyor, `oat/` yok.
- `vendor/overlay/FrameworkResOverlayDevice.apk`: `config_defaultSms = "org.fossify.messages"`.
- `system/priv-app/Telecom/Telecom.apk` yamayla yeniden derlendi.
- `overrides` etkisi (Glimpse/messaging'in imajdan düşmesi) yalnızca tam derlemede görülür, yukarıdaki kontrol.

## 8. Derleme ortamı: Türkçe locale derlemeyi bozar

`LANG=tr_TR.UTF-8` ile derleme `packages/modules/Connectivity` (networksecurity) içinde düştü:
`AutoValue_…java: error: could not resolve ınt`. Java aracı `"INT".toLowerCase()` → `"ınt"` (Türkçe noktasız ı).
Düzeltme: `scripts/build_user.sh` artık `LC_ALL=C.UTF-8 LANG=C.UTF-8` ile çalışıyor. Elle `m`/`mka`
çalıştırırken de aynı ortam değişkenleri verilmeli.


## 2. Final'e girecek kod değişiklikleri (küçük, bilinen)

- K1: `device-common.mk` / ürün mk'den paketleri çıkar.
- K2–K4: `patches/lineage-sdk-defaults.patch` (+ Dap varsayılanı) içine varsayılanlar.
- zram: `fstab.s5e9925`'te `zram_backingdev_size=512M` (flash'a geri yazma) kaldır; `vm.swappiness` 100 → 60.
  zram (%50, lz4) kalır: kapatmak uygulamaları soğuk açtırır. Gerekçe: `docs/rom-feature-catalog-2026-12-21.md` §4.
- `scripts/full_checkup.sh` repoya commit'lenir (doğrulama aracı).

## 3. Doğrulama kapısı (flash sonrası, hepsi geçmeli)

1. `./scripts/full_checkup.sh --root` → §4'teki bilinen maddeler dışında 🔴/⚠️ yok.
2. `getprop` (taklit yokken): `ro.build.type=user`, `ro.build.tags=release-keys`, `ro.debuggable=0`.
3. Elle: gelen/giden VoLTE çağrısı; çağrı sonunda ton/"pat" sesi yok mu (kendin ve karşı taraf kapatınca);
   Fossify Messages varsayılan SMS mi, SMS/MMS gidip geliyor mu; Fossify Gallery açılıyor mu;
   çağrı sırasında kamera açınca ses gidiyor mu; 3 arka + ön kamera
   (PhotonCamera); Bluetooth kulaklık; GPS fix; parmak izi; Instagram hikâyesi (kamera + video kodlama).
4. Bir gece ölçüm (`collect_diag.sh --reset` → sabah): ekran kapalı ≤ 25 mA.
5. Geçerse: git tag `oxygenrr-final`, doğrulama raporu `docs/` altına.

## 4. Bilinen sorunlar → v2.2 (Final'i bekletmez)

- 3. parti uygulamalarda ön kameraya geçiş (WhatsApp/Instagram).
- `pixel-thermal` + `exynos_msi` log kirliliği.
- `android.hardware.radio.ims` HAL kayıtsız (generic-ims'te normal olabilir).
- VoLTE ara sıra bağlanmama: gece logu (`diag/ims-overnight-*.log`) ile izleniyor; son 8/8 çağrı bağlandı.
- Bankacılık: dürüst tavan BASIC. Banka uygulamaları muhtemelen DEVICE ister → web kısayolları kalır.
