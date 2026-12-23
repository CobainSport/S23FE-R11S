# OxygenRR `user` build4 – build7 (22–23 Aralık 2026)

LineageOS 24.0 tabanı, `user` + `release-keys`, SELinux `Enforcing`, root yok. Telefonda **build6** kurulu; **build7** derlendi ve
denetimden geçti, telefona henüz kurulmadı. ROM dosyaları bu depoda yok (Samsung sürücüleri içerir).

## Durum

| Konu | Sürüm | Telefonda |
|---|---|---|
| Yeni tasarım: 28/20/12 köşe, ana kırmızı `#FF0030`, altı ek vurgu rengi | build4 | Kurulu |
| Pil sayacı (2,5 kat fazla yazıyordu) | build5 | Doğru |
| Hep açık ekran varsayılan kapalı (açıkken işlemci hiç uyumuyordu) | build4 | Kapalı |
| Dahili mikrofon süzgeci (uğultu, çınlama) | build4 | Denenmedi |
| OxygenRR Ayarları: üç parmakla ekran görüntüsü, durum çubuğundan parlaklık, hızlı ayar sütun/satır | build6 | Denenmedi |
| Karanlık ekranda parmak izi | build6 | Çoğunlukla tanımıyor: sensör ışığı yanmıyordu |
| Kamera: Samsung CameraX motoru bağlantısı | build6 | Donuyor ve çöküyor |

## build7 düzeltmeleri (derlendi, telefonda denenmedi)

1. **Karanlıkta parmak izi:** ekran kapalıyken basınca panelin parlak sensör ışığı açılır. `frameworks/base`, `UdfpsHelper.kt`.
2. **Parlaklık çubuğu "Üstte" konumu** hızlı ayar kartlarının altına yerleşir. `PaginatedGridLayout.kt`, `QSFragmentCompose.kt`.
3. **Kamera donması ve çökmesi:** motor, çalışırken adıyla açtığı bir kütüphane pakette olmadığı için kareyi okuyamıyordu; hata da uygulamaya
   ulaşmıyordu. Kütüphane eklendi, hata artık uygulamaya iletiliyor (işlenmemiş kare kaydedilir), ön/arka geçişteki çökme giderildi.
4. **Kameranın arka ışık sensörü:** sensör `com.samsung.permission.HRM_EXT` izni istiyor, bu izin kamera sürecine verilmemişti
   (`Tried enabling a sensor (STK3A8X Rear ALS) without holding …`). `configs/permissions/permissions-camera-samsung.xml` eklendi.
   Lamba titremesi için kullanıldığı sürücü adından çıkarıldı, ölçülmedi.
5. **Kamera arayüzü:** ipucu kutusu sistem renklerine uydu, İngilizce kalan altı ayar satırı çevrildi.

## Kamera karşılaştırma yöntemi

`scripts/kamera-test/`: `kart.py` sabit test kartlarını üretir, `cek.py` kartı monitörde açıp USB'den çeker, `olc.py` ölçer.
build6 "Efekt yok" sonucu: netlik iyi (2 piksellik çizgi %85 kontrast), açık tonlar sıkışık (kartta 178–255 aralığı fotoğrafta 217–240).
Monitör renk referansı değildir; sonuç yalnız aynı ayarla çekilen kareler arasında karşılaştırma içindir.

## Yeniden üretme

- Yamalar: `scripts/gen_patches.sh` (LineageOS ağacından `patches/` üretir; 19 yama temiz tabana uygulanıyor).
- Derleme ve denetim: `scripts/oxygenrr-build/build7.sh`, `kontrol7.sh`. Yollar bu makineye göredir.
- Kamera motorunun Samsung dosyaları depoda yoktur; `patches/overlays/oxygenrr-camera/` yalnız derleme tanımlarını içerir.
