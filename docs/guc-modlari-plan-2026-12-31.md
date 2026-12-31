# Dört güç modu: inceleme ve plan (31 Aralık 2026)

Yalnız okuma yapıldı; telefona hiçbir şey yazılmadı. Okunanlar: `device/samsung/s5e9925-common/configs/power/powerhint.json`,
libperfmgr `FileNode.cc`, `kernel/samsung/s5e9925` (exynos-acme, cal-if/fvmap, acpm_dvfs, ect_parser, ems, exynos-afm, s5e9925.dts),
`OxygenPowerModeController.kt` (SystemUI), `OxygenDummyPhone.kt` (Launcher3), stok bootloader `BL_S711BXXUFGZDP` içindeki ECT,
31 Ara batterystats özeti.

## 1. Bugünkü modlar gerçekte ne yapıyor

| Düğüm | Normal (varsayılan) | Performans (`FIXED_PERFORMANCE`) | Ultra (`LOW_POWER` = Pil Tasarrufu) |
|---|---|---|---|
| Küçük çekirdek (A510) tavan | 1440 MHz | 1824 (stok tavan) | 1344 |
| Orta çekirdek (A710) tavan | 1824 MHz | 2515 (stok tavan) | 1440 |
| Büyük çekirdek (X2) tavan | 1920 MHz | 2803 (stok tavan) | 960 |
| GPU tavan | 605 MHz | 1306 (stok tavan) | 404 |
| EMS zamanlayıcı modu | 4 balance (dokunuşta 6 normal) | 2 performance | 1 power-scenario |
| Başka | — | EMS seviye 2 | Android Pil Tasarrufu + launcher'da 5 uygulamalı liste |

- EMS mod numaraları DT'de doğrulandı: 0 high, 1 power-scenario, 2 performance, 3 game, 4 balance, 5 camera, 6 normal.
- CPU tavanlarının hepsi çekirdeğin frekans listesinde var (23 Ara batterystats). GPU ve MIF adımları telefonda kontrol edilmedi.
- libperfmgr kuralı (`FileNode.cc`): aynı düğümde birden çok istek varsa listede **en önde duran** değer kazanır. Sonuçları:
  - Performansta ekrana dokununca EMS seviyesi 2'den 1'e düşüyor (dokunuş isteği öne geçiyor). Küçük hata.
  - Ultra'da dokunuş yine RAM veriyolunu (MIF) 3 sn 1352 MHz'e çıkarıyor; açılışta top-app uclamp %100, derin boşta (LPM) 3 sn kapalı.
  - Ultra'da açılış GPU tabanını 500 istiyor, tavan 404. Çelişkili.
- "Performans" zaten Samsung'un fabrika tavanı.
- Ultra'nın asıl işini Android Pil Tasarrufu yapıyor. OxygenRR'nin eklediği yalnız frekans tavanı ve launcher listesi.
  Parlaklık, AOD, ağ türü, Wi-Fi, senkron ve izin listesi için kendi bir şeyi yok. Otomatik pil tasarrufu açılırsa Ultra'nın tamamı açılıyor.

### Günlük tablonun sağlamlığı
- Mantıklı: X2'yi 1920'de kesmek en pahalı çekirdeğin pahalı ucunu atıyor; A710 1824 ve GPU 605 günlük arayüze yetiyor.
- Kanıtlanamayan: adım başına enerji. Stok bootloader'daki ECT'de voltaj alanları boş (0); gerçek voltajları ACPM (güç işlemcisi
  yazılımı) çipin ASV sınıfına göre koyuyor. Çekirdek açılışta bu tabloyu loga basıyor (`fvmap.c`, "lv : [...] volt = ... uV"),
  ama elimizde o log yok. Yani "1920 doğru diz noktası" şimdilik tahmin.

## 2. OC (hız aşırtma) mümkün mü

Zincir:
1. Frekansı çekirdek değil ACPM kurar; çekirdek yalnız IPC mesajı yollar (`acpm_dvfs.c`). Voltajı ACPM, ECT + ASV + kenar payından seçer.
2. Çekirdek tavanı `min(ECT/ACPM tavanı, DT max-freq)` olarak alır (`exynos-acme.c` 1778-1806). DT bizim kaynakta derleniyor.
3. Stok ECT'de (S711BXXUFGZDP bootloader) **stok üstü adımlar duruyor**:

| Alan | Telefonda tavan (DT) | ECT'deki en üst adım |
|---|---|---|
| X2 (CPUCL2) | 2803 MHz | 2900 MHz |
| A710 (CPUCL1) | 2515 MHz | 2900 MHz |
| A510 (CPUCL0) | 1824 MHz | 2496 MHz |
| GPU (G3D) | 1306 MHz | 1402 MHz |

4. Bu adımlara voltaj verilip verilmediği bilinmiyor: bootloader kopyasında voltaj yok, karar ACPM'de.
5. Güç sınırı: AFM (PMIC ani akım uyarısında frekansı düşüren devre) DT'de etkin ve "AFM'siz tavan" 2002 MHz yazıyor.
   Termal HAL'de CPU/GPU eşikleri NaN; soğutmayı yalnız çekirdeğin sıcaklık sürücüsü yapıyor.
6. Ayrıca çekirdek var olan adımların voltajını kaydırabiliyor (`fvmap_set_raw_voltage_table`, yüzde kenar payı). Bu yeni adım eklemek
  değil, undervolt/overvolt demek. Şimdilik önerilmiyor.

Cevap: **Gerçek OC belki mümkün, ama kanıtlanmadı.** Yol: DT'de tavanı ve frekans listesini ECT'deki adıma açmak.
ACPM o adımı kabul ederse X2 ~%3,5 (2803→2900), GPU ~%7 (1306→1402) artar. A710'u 2900'e çıkarmak büyük sıçrama, ısı ve AFM yüzünden önerilmez.
Kesinleştirmek için önce telefondan açılış sonrası bir bugreport alınıp `fvmap` satırları okunur (salt okuma, yazma yok).
O satırlarda 2900 ve 1402 için voltaj varsa OC denenebilir; yoksa cevap net "hayır" ve dördüncü mod "Tam güç" olur
(stok tavan + yüksek tabanlar). Kazanç küçük, ısı ve pil bedeli büyük: Exynos 2200 bu kasada zaten hızla ısınıyor.

## 3. Ultra için tasarruf kalemleri

Ölçüm dayanağı (31 Ara): o gün ~3585 mAh'nın 3115'i ekran açıkken gitti (~610 mA, parlaklık %99, YouTube LTE).
Ekran kapalı toplam 470 mAh, gece ~43 mA. En çok uyandıran Wi-Fi PCIe (~160/saat). AOD açıkken ~%3/saat, kapalıyken ~%1,1/saat (22 Ara ölçümü).
Bu yüzden Ultra'nın büyük kazancı ekran açık yükte; çekirdek park etmek değil.

| Kalem | Beklenen etki | Dayanak |
|---|---|---|
| AOD zorla kapalı | Bekleme ~%3/saat → ~%1,1/saat (AOD açık kullanılıyorsa) | Ölçüm |
| Parlaklık tavanı (ör. %50) + saf siyah arayüz | Ekran açık akımın önemli kısmı | Tahmin |
| Arka plan ve senkron yasağı (izin listesi hariç) | Arka planda çalışan uygulamaların payı | Tahmin (batterystats mAh'ları sıralama içindir) |
| 5G kapalı, 4G/3G/2G açık | Modem uyanıklığını azaltır | Tahmin |
| Ekran kapalıyken Wi-Fi kapalı (isteğe bağlı) | Gece 43 mA'nın bir kısmı | Tahmin; Wi-Fi araması kaybolur |
| 60 Hz zorla (çıkışta eski hıza döner) | 120 Hz kullananda ekran açık akımda %5-10; zaten 60 Hz kullananda kazanç yok | Tahmin |
| Çekirdek park (EMS ECS `/sys/kernel/ems/ecs/cpus`) + dokunuş güçlendirmelerini kesmek | Hafif kullanımda küçük | Tahmin |
| Küçük launcher: Telefon, Mesajlar, Kişiler, Saat/Alarm + seçilen birkaç uygulama | Ağır uygulamayı açmayı engeller | — |

Toplam tahmin (ölçülmedi): aynı kullanımda ekran açık süre %30-50 uzayabilir; bekleme AOD açıksa yarıdan aza iner.

Hep çalışması gerekenler: arama, SMS, alarm, acil arama. Telefon, Mesajlar, Saat, telephony ve acil paketleri muafiyet listesinde
sabit. Radyo hiç kapatılmaz; 2G/3G yedeği açık kalır (yalnız LTE, VoLTE olmayan yerde aramayı düşürebilir).

Geri dönüş güvencesi:
- Ultra'nın kaynağı ayrı bir mod ayarı olur; Pil Tasarrufu onun sonucu. Otomatik pil tasarrufu Ultra'yı açmaz, şarja takınca kapanan
  tasarruf geri yüklemeyi atlatmaz.
- Girerken değiştirilen her ayarın eski değeri tek kayda yazılır; kayıt varken yeni kayıt alınmaz (yoksa yeniden başlatma sonrası
  Ultra değerleri "eski" sanılır).
- Çıkışta hepsi geri yazılır. Açılışta kayıt varsa ve mod kapalıysa geri yükleme tekrar çalışır (çökme, yeniden başlatma).
- Tek sahip, ayar sayfasının arkasındaki tek denetleyici; iki bileşen aynı ayarı yazmaz.

## 4. Önerilen dört mod

| | Ultra | Günlük | Performans | OC / Tam güç |
|---|---|---|---|---|
| CPU tavan (A510/A710/X2) | 1344 / 1440 / 960 + çekirdek park | 1440 / 1824 / 1920 (aynı) | 1824 / 2515 / 2803 | X2 2900 (ACPM izin verirse), kalanı stok |
| GPU tavan | 404 | 605 | 1306 | 1402 (ACPM izin verirse) |
| EMS | 1 power, dokunuş güçlendirmesi yok | 4 balance | 2 performance (dokunuş hatası düzelir) | 0 high |
| Tabanlar (MIF/GPU/uclamp) | yok | bugünkü gibi | bugünkü gibi | yükseltilmiş |
| Ekran | 60 Hz, AOD kapalı, parlaklık tavanı, siyah | kullanıcı ayarı | kullanıcı ayarı | kullanıcı ayarı |
| Ağ | 5G kapalı, isteğe bağlı Wi-Fi uykuda kapalı | dokunma | dokunma | dokunma |
| Arka plan | izin listesi dışı yasak | normal | normal | normal |
| Launcher | küçük liste | normal | normal | normal |
| Güvenlik | arama/SMS/alarm/acil muaf | — | — | "Güvenli OC": ek sıcaklık kısıtı yok; yalnız ECT'deki adımlar, voltaja dokunulmaz, çekirdeğin termal kısma ve AFM korumaları olduğu gibi kalır |

Taşınabilirlik (Umit, 31 Ara): başka çipe (ör. Snapdragon) geçilirse yalnız cihaz dosyası değişmeli.
- Ortak OxygenRR kodu (SystemUI/Settings/Launcher3/framework) çipe özgü hiçbir değer bilmez: mod adlarını Power HAL'a
  standart mod/ipucu olarak (ör. `LOW_POWER`, `FIXED_PERFORMANCE`, özel `OXYGEN_*` ipuçları) yollar.
- Frekanslar, çekirdek grupları, sysfs yolları ve OC adımları tek yerde: `device/samsung/s5e9925-common/configs/power/powerhint.json` (+ DT ve sepolicy).
- Yeni çip = yeni powerhint.json; mod mantığı, Ultra launcher ve ayarlar aynen kalır. Snapdragon sürümü şimdi yazılmaz.

Uygulama sırası:
1. Telefondan açılış sonrası bugreport (salt okuma) → `fvmap` frekans/voltaj tablosu. OC ve günlük tablo sorusunu birlikte kapatır.
2. powerhint.json: mod değerleri, istek önceliği düzeltmeleri, ECS düğümü + sepolicy etiketi.
3. Tek denetleyici: kayıt, geri yükleme, açılışta tutarlılık; anahtar OxygenRR ayar sayfasında (başka iş parçacığı yapıyor).
4. Ultra launcher listesini genişletmek (Kişiler, Saat, seçilebilir uygulamalar).
5. Derleme yalnız "build al" ile. Telefonda OC denemesi ayrı onay: ısı sınırı ve geri dönüş (mod kapatılınca stok tavan; açılışta
   OC hiçbir zaman kendiliğinden açılmaz) yazılı olarak.
