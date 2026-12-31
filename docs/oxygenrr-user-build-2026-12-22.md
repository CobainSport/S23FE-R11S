# OxygenRR `user` + `release-keys` — 22 Aralık 2026

## Durum

| Sürüm | İçerik | Telefonda |
|---|---|---|
| build1 | İlk `user` + `release-keys` derleme, KernelSU kapalı | **Kurulu.** MindTheGapps 17.0.0 ile, veri sıfırlanarak. Banka uygulamaları çalışıyor |
| build2 | + recovery ekran izinleri, GApps sertifikası, microG kapısı | Kurulmadı. **Basma:** recovery'si GApps'i kuramaz ve koruyamaz |
| build3 | + recovery permissive, "SS İzni" kutusu | Kurulmadı, telefonda test edilmedi |

Bankaları çalıştıran değişiklik ayrı ayrı test edilmedi: `user` derleme, `release-keys`, root'un kalkması ve temiz kurulum
aynı anda geldi. Önceki `userdebug` + KernelSU + PIF/keybox yapısında çalışmıyorlardı.

## Bulgular

1. **`user` recovery'si Samsung logosunda kalıyordu.** `permissive recovery` yalnız `userdebug_or_eng` içindeydi; `user`
   derlemede recovery `/dev/dri`'ye (`gpu_device`) erişemiyor, ekran açılamıyor. Telefondan avc kaydı alınmadı; sonuç
   kaynak ve derlenmiş politikadan.
2. **Android çalışan recovery'yi geri yazabiliyor.** `persist.vendor.recovery_update=true` ise `vendor_flash_recovery`
   açılışta `/vendor/etc/recovery.img`'yi basıyor. Kurulum sihirbazında "Update Lineage Recovery" varsayılan açık.
3. **Ekransız recovery'den çıkış (koddan, telefonda bilinçli denenmedi):** USB kablosunu çek, 2–3 dakika tuşa basma.
   Kablo takılıyken 120 sn'lik zaman aşımı işlemiyor.
4. **Enforcing recovery add-on kuramıyor:** `system_file` yazma/relabel izni yok, `relabelto` da neverallow ile yasak.
   Bu yüzden recovery yalnız kendi imajında permissive yapıldı; Android'in politikası değişmedi.

## Yamalar

- `device-lineage-sepolicy-recovery.patch`, `system-sepolicy-recovery.patch`: recovery permissive (yalnız recovery imajı).
- `device-samsung-s5e9925-common.patch`: `sepolicy/vendor/recovery.te` (DRM ve arka ışık).
- `frameworks-base-oxygenrr.patch`: microG imza kapısı `user` derlemede de açık (yalnız gerçek microG imzası); "SS İzni"
  kutusu (`OxygenScreenshotTile`). Kutu varsayılan kapalı, ekran kapanınca kapanır, kilit ekranından açılamaz. **Açıkken
  tüm uygulamalarda `FLAG_SECURE` koruması kalkar**, ekran kaydı dahil.
- `scripts/keys.mk.template`: recovery'ye MindTheGapps sertifikası. Dosya repoda yok; GApps zip'inden çıkarılır:
  `unzip -p MindTheGapps-*.zip META-INF/com/android/otacert > vendor/lineage-priv/keys/mindthegapps.x509.pem`

## Kurulum sırası

1. Menüsü çalışan bir recovery. v2.1 recovery'si heimdall ile basılıp Android açılmadan recovery'ye geçildiğinde menü geldi.
2. ROM sideload → aynı oturumda GApps sideload → anahtar ya da GApps değiştiyse veri sıfırlama → ilk açılış.
3. Sihirbazda "Update Lineage Recovery" işaretini kaldır (build3 recovery'si doğrulanana kadar).

Geri dönüş: build1 zip'inde tarih/downgrade kontrolü yok, üstüne kurulabilir.

## Açık

- build3 recovery menüsü, GApps kurulumu ve "SS İzni" telefonda doğrulanmadı.
- Gece pil ölçümü bu ROM'da henüz yapılmadı.
