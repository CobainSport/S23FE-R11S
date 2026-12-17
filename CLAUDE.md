# Devir notu — bu oturum Windows'taki bir sohbetin devamıdır

Bu repo, Windows'ta Claude Code ile yapılan bir sohbetin Linux'a (CachyOS) devri için açıldı.
Aşağıdakiler o sohbette öğrenilen, ölçülen ve kararlaştırılan her şeydir. Baştan araştırma.

## Kullanıcı

- **Türkçe konuşur, Türkçe cevap ver.** Doğrudan ve teknik konuşmayı sever.
- Hedefi: S23 FE'yi "olması gereken yazılım kalitesine" getirmek, yani **en sağlam ve en hızlı** ROM.
- En büyük şikâyeti: **pilin çok hızlı bitmesi** ("su gibi batarya içiyor"). İkincisi: One UI'nin 4–5 GB RAM tüketmesi.
- **Knox umurunda değil**: eFuse (warranty bit) zaten atmış. Samsung Pay/Knox kaybı karar kriteri değil.
- Bu repoyu kendisi istedi; Linux'ta klasörü açınca sohbeti buradan devralabilmek için.

## Cihaz

- Galaxy S23 FE, SM-S711B, kod adı `r11s`, Exynos 2200 (`s5e9925`), 8 GB RAM, 4500 mAh, Wi-Fi çipi QCA6490 (PCIe).
- **Root var (Magisk).** `adb shell su -c ...` çalışıyor. adb seri no.: `getprop` dosyasında maskeli; `adb devices` ile görülür.
- Şu anki ROM: **UN1CA 3.1.0** (`ro.unica.version=3.1.0+-e3b05747`), S22 (S901B) One UI 8 / Android 16 tabanlı port.
  Vendor ve kernel stok r11s: `S711BXXSFFZD2`, kernel 5.10.237. Bootloader `S711BXXS9EYG1`. Pil sağlığı (ASOC) %91.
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
  Alternatif: UN1CA'yı r11s için düzeltmek (codec, güç profili, Wi-Fi uyku, DVFS). Kullanıcı henüz kesin seçim yapmadı.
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
