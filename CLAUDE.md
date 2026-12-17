# Devir notu — bu oturum Windows'taki bir sohbetin devamıdır

Bu repo, Windows'ta Claude Code ile yapılan bir sohbetin Linux'a (CachyOS) devri için açıldı.
Aşağıdakiler o sohbette öğrenilen, ölçülen ve kararlaştırılan her şeydir. Baştan araştırma.

## Kullanıcı

- **Türkçe konuşur, Türkçe cevap ver.** Doğrudan ve teknik konuşmayı sever.
- Hedefi: S23 FE'yi "olması gereken yazılım kalitesine" getirmek, yani **en sağlam ve en hızlı** ROM.
- En büyük şikâyeti: **pilin çok hızlı bitmesi** ("su gibi batarya içiyor"). İkincisi: One UI'nin 4–5 GB RAM tüketmesi.
- **Kullanım profili:** hafif günlük kullanım; ağır iş (video sıkıştırma, oyun) yok. Tek ağır an Instagram'da
  hikâye paylaşmak (kamera + video kodlama). Ayarları buna göre yap: tepe performans değil, verim ve serinlik.
- Teknik yolu Claude'a bırakıyor ("sen nasıl öngörürsen"): hedef verimli, hızlı, sağlam cihaz. Yol önerip
  gerekçesiyle ilerle; cihaza yazma öncesi onay kuralı yine geçerli.
- Root'u (Magisk) yalnızca One UI sistem paketlerini düzeltebilmek için kullanıyordu. OxygenRR'de kaynak kendisinde:
  kalıcı değişiklik ROM'a derlenir, deneme ayarları userdebug `adb root` ile yapılır; Magisk gerekmez.
- **Knox umurunda değil**: eFuse (warranty bit) zaten atmış. Samsung Pay/Knox kaybı karar kriteri değil.
- Bu repoyu kendisi istedi; Linux'ta klasörü açınca sohbeti buradan devralabilmek için.

## Cihaz

- Galaxy S23 FE, SM-S711B, kod adı `r11s`, Exynos 2200 (`s5e9925`), 8 GB RAM, 4500 mAh, Wi-Fi çipi QCA6490 (PCIe).
- **Şu anki ROM: OxygenRR OS v1.0** (LineageOS 24.0, `CP2A.260605.016`, userdebug). Magisk yok, `su` çalışmaz;
  `adb root` çalışıyor (18 Ara doğrulandı; `ro.debuggable=0` görünmesine rağmen). adb seri no.: `adb devices` ile görülür.
- Launcher3 (`com.android.launcher3`, `/system_ext/priv-app/Launcher3QuickStep`) SİLİNMEMELİ: hareketli gezinme
  (TouchInteractionService) ve son uygulamalar (`RecentsActivity`) onun içinde. Build #6'da ana ekran ayrı bir Compose
  uygulamasıydı (OxygenLauncher, ~76 MB) ve Launcher3 arkada ~112 MB ile yalnızca gezinme için çalışıyordu.
- Önceki ROM (başlangıç ölçümü bunda): UN1CA 3.1.0, S22 (S901B) One UI 8 portu, stok r11s vendor `S711BXXSFFZD2`,
  kernel 5.10.237. Bootloader `S711BXXS9EYG1`. Pil sağlığı (ASOC) %91.
- **r11s, UN1CA'nın resmi hedefi değil** (`sixteen` dalında yok). Kullanıcının r11s UN1CA derleme ağacının nerede olduğu
  bilinmiyor; UN1CA yoluna dönülürse kullanıcıya sor.

## Ölçülen durum (17 Aralık 2026) — ayrıntı: `docs/baseline-2026-12-17.md`

- 26,4 saatte 5282 mAh deşarj, 5 sa 37 dk ekran süresiyle.
- **Ekran kapalı ortalama ~96 mA** (hedef 15–25), **derin uyku ~47 mA** (hedef 5–10).
- Ana nedenler: (1) Wi-Fi QCA6490 uykuya geçemiyor + `vendor.cnss_diag` debug logger sürekli çalışıyor,
  (2) surfaceflinger/system_server arka plan CPU'su yüksek, `NetworkLocationLocator` (uid 1000) 9,5 sa wakelock,
  (3) RAM Plus yüzünden 3,5 GB swap, kswapd yükü, (4) `media.swcodec` ile yazılım video çözme, (5) modem uyandırmaları.
- Load average ~16 yanıltıcı: TEE `tz_worker` thread'leri D-state'te sayılıyor, CPU aslında %92 boşta.
- Tahmin edilen mAh'lar S22 güç profiline dayanır; yalnızca sıralama için kullan. Güvenilir olan pil sayacı değerleri.

## Verilen öneriler ve kararlar

- Önerilen ROM yolu: **LineageOS 24.0** (Knox önemsiz olduğu için). Bedeli: Samsung kamera işlemesi yok, VoLTE doğrulanmalı.
  **Karar verildi (18 Aralık 2026):** UN1CA tamamen bırakıldı; gerekçe One UI'nin şişkinliği ve cihaza bindirdiği ek yük.
  Kullanıcı LineageOS 24.0 tabanlı kendi ROM'unu yaptı: **OxygenRR OS** (v1.0 = Build #6, userdebug/test-keys,
  kernel 5.10.260, Magisk/su yok). Ayrıntı: `docs/oxygenrr-v1-build6-verification-2026-12-18.md`. UN1CA'ya dönüş önerme.
- Gerçekçi beklenti (tahmin, ölçülerek doğrulanacak): ekran kapalı 96 → 15–25 mA, günlük tüketim %120 → %75–85,
  tek şarjla ekran süresi ~4,5 → 6–7 saat. Exynos 2200'ün aktif tüketimi ve modem yazılımla tam düzelmez.
- Undervolt/overclock önerilmedi (ECT voltaj tabloları, yüksek risk).
- **Aşama 1 canlı ayarlar önerildi ama UYGULANMADI** (cnss_diag'ı durdurma, RAM Plus'ı kapatma). Kullanıcı soruyu yanıtlamadan
  konuyu değiştirdi; uygulamadan önce tekrar sor.
- Kullanıcı "kernel uygulaması yazıp derlesek" diye sordu. Önerilen: root'lu, **ölçüm odaklı** bir ayar uygulaması
  (A/B profil + ekran kapalı `current_now` örnekleme + wakeup sayımı), sonra özel kernel. Henüz başlanmadı.
- Plan: `docs/roadmap.md` (Aşama 0–4).

## Ortam notları

- Windows makinesinde WSL yoktu; derleme için kullanıcı CachyOS'a geçti. Windows makinesi: 48 GB RAM, 12 thread,
  G: diskinde ~492 GB boş. CachyOS'un aynı makine mi olduğu bilinmiyor; disk/RAM'i kontrol et.
- İlk iş: `./scripts/setup_cachyos.sh`, sonra imajları getir (`images/README.md`), sonra `adb devices`.
- Bölüm imajları git'te değil. Orijinal konum Windows'ta: `C:\Users\dj_ca\.gemini\antigravity\scratch\r11s-blobs\images\`.
  Bu imajlar UN1CA çalışan cihazdan çekildi; temiz blob için stok S711BXXSFFZD2 firmware'i daha güvenli.
- `images/boot.img` ve `images/vendor_boot.img` stok kernel yedekleri: özel kernel denemelerinde geri dönüş yolu.
- `diag/` git-ignored: ham dökümlerde uygulama listesi ve kişisel veri var, commit'leme.

## Kurallar

- Telefona flash, kalıcı ayar değişikliği, bölüm yazma: **her seferinde önce kullanıcıdan onay al.**
- Her ROM/kernel/ayar değişikliğinden sonra aynı yöntemle ölç (`scripts/collect_diag.sh --reset`, bir gece, tekrar çalıştır)
  ve sonucu `docs/` altına tarihli bir dosya olarak ekle.
- Commit'ler: kullanıcı adı CobainSport, noreply e-posta (repo config'de ayarlı değilse ayarla).

## OxygenRR ilkeleri ("fabrikadan böyle çıkmış" gibi)

Kullanıcının isteği (18 Ara): minimum kaynak, 2026 tasarımı, sonradan yamanmış değil fabrika çıkışı gibi bütünlüklü.
- Her özellik sistemin parçası olarak yazılır (launcher içinde, SystemUI içinde, overlay ile); yan uygulama, Magisk
  modülü, boot betiği hilesi yok. Aynı işi yapan iki bileşen bulunmaz.
- Arka planda iş yalnızca ekran görünürken (receiver/handler görünürlüğe bağlı); ekran kapalıyken sıfır uyanma.
- Kullanılmayan paket derlemeye girmez; her ekleme RAM/PSS ve uyanma etkisiyle ölçülür.
- Varsayılanlar doğru gelir: ilk açılışta ayar yapmaya gerek kalmaz.
- Son hal: `user` + release-keys derleme, debug yok.

## OxygenRR Launcher (18 Aralık 2026'da başlandı)

Karar: tek launcher. Kullanıcı ek arayüz katmanı istemiyor. Launcher3 (Trebuchet) OxygenRR Launcher'a dönüştürülüyor;
Compose OxygenLauncher derlemeden çıkarıldı (kaynağı `packages/OxygenLauncher`, taşıma için referans).
Tasarım: Gemini'nin panosu `~/.gemini/antigravity/brain/95f1c537-.../oxygenrr_design_board.md` (+ jpg).
Kaynak: `~/android/lineage/packages/apps/Launcher3`, yerel `oxygenrr` dalı; repoda `patches/packages-apps-Launcher3-oxygenrr.patch`.
Kod `src/com/android/launcher3/oxygenrr/` altında.

1. Kilometre taşı 1: siyah tema, tek renkli ikonlar varsayılan (#F2F2F2 / #141414), kırmızı "1" saat (Launcher3
   `CustomWidget`, `<oxygenclock>` düzen etiketi), çekmece RAM/pil kartı (`FloatingHeaderRow`), ad "OxygenRR Launcher".
2. Kilometre taşı 2: Dummy Phone modu (Pil Tasarrufu açıkken), A–Z şeridi, 28 özel ikon.
3. Kilometre taşı 3: dikey son uygulamalar. Önce prototip; akıcı değilse yatay kalır.
   Yol: `PagedOrientationHandler`'ın Y ekseni sürümü, küçük ve üst üste binen kartlar.

## İstenen ROM özellikleri

- **Güvenli pencerelerde ekran görüntüsü (kullanıcının en çok istediği, 18 Ara):** bankacılık uygulaması içinden SS alıp
  arkadaşlara gönderebilmek. Tasarım: yalnızca kullanıcının kendi başlattığı ekran görüntüsü (güç+ses kısma, SystemUI
  screenshot) FLAG_SECURE katmanlarını yakalar; ekran kaydı, MediaProjection, yayınlama ve diğer uygulamalar için
  FLAG_SECURE aynen korunur. Ayarlar'da aç/kapa. Bankacılık uygulamaları: Garanti BBVA (`com.garanti.cepsubesi`).

