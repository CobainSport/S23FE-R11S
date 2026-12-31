# Devir notu — bu oturum Windows'taki bir sohbetin devamıdır

Bu repo, Windows'ta Claude Code ile yapılan bir sohbetin Linux'a (CachyOS) devri için açıldı.
Aşağıdakiler o sohbette öğrenilen, ölçülen ve kararlaştırılan her şeydir. Baştan araştırma.

## Güncel durum (31 Aralık 2026) — aşağıdaki eski notlarla çelişirse bu bölüm geçerlidir

- **Telefonda: build11** (27 Ara 2026 00:53, Güncelleyici ile, veri silmeden; `user` + `release-keys`, MindTheGapps 17.0.0 kaldı).
  KernelSU, keybox, PIF ve `userdebug` yok ve önerilmez. Ses modülü denemesi için Magisk geçici olarak kurulu; deneme bitince kalkacak.
- **31 Ara işleri (kaynakta, build12 derlenmedi):** kamera elle ayar paneli ve belge tarama, Telefon'da çevrimdışı numara türü ve kurum
  numaraları, arama sesi düzeltmesi (asama47), ses modülü (JamesDSP, `src/`), Bluetooth bit hızı, FLAC offload, dört güç modu ve OC,
  yedi parçanın çıkarılması, OxygenRR ayar sayfası, Ayarlar görünümü, açık tema, üç kilit ekranı saati, üç simge şekli, OxygenRR ses seti
  (`src/vendor/lineage/...`). Hangisinin telefonda olduğu:
  `docs/oxygenrr-2026-12-31.md`. Kısaca: kamera ve Telefon'un numara türü uygulama güncellemesiyle, arama sesi düzeltmesi ve ses modülü
  Magisk deneme modülüyle telefonda; kurum numaraları, arayan etiketleri ve gerisi telefonda değil.
- **Geri dönüş:** build10, build9, build8, build7, build6, build5, sonra build4; bankalar bozulursa build1. Düzeltmeler kaynakta birikir, tam derleme yalnız kullanıcı "build al" deyince
  başlar. Kurulum ayrı onaydır.
- **build7'de doğrulanan:** karanlıkta parmak izi, "Üstte" parlaklık çubuğu, "Otomatik" ile çekim ve ön/arka kamera geçişi (donma yok), video sesi (süzgeç, temiz). Ayrıntı:
  `docs/oxygenrr-user-build7-2026-12-23.md`.
- **build8-9'da doğrulanan:** kamera sürücüsü motoru tanıyor, arka ışık sensörü açılıyor, "Otomatik"te çoklu kare çalışıyor (arka 3, ön 4 kare).
- **build10'da doğrulanan:** şifre ekranında parmak izi, launcher'da çoklu kaldırma, "Otomatik" çekim süresi (flaşsız 0,77 sn, flaşlı ~1,15 sn).
- **build11'de doğrulanan (27 Ara):** arka flaş düzeldi (asama44; test 12/12, Aperture 5/5), Yapı Kredi açılıyor.
- **build11'de kurulu, denenmedi:** 3x6 düzenine geçiş (asama41), aramayı cevaplayınca "Bağlanıyor…" (asama42),
  arama ses yolu bilgisi ve gürültü bastırma komutu (asama43), WhatsApp kamerasında flaş.
- **Açık:** aramada karşı taraf sesi bozuk duyuyor (asama47 Magisk ile denemede). Ön ölçümsüz çekimde flaş yok (Samsung HAL davranışı).
  Flaşlı karelerde renk bazen yeşile ya da mora kaçıyor. Ön kamerada karanlıkta köşeler gri parlıyor.
- **Güncelleme:** ROM zip'i telefona kopyalanır, Güncelleyici > "Install local update" ile kurulur; 23 Ara'da çalıştı, GApps ve veriler kaldı.
- **Yamalar:** `scripts/gen_patches.sh` ile `patches/` güncellenir. Git deposu olmayan yeni kaynaklar (`vendor/oxygenrr/jamesdsp`,
  `packages/apps/OxygenSound`) `src/` altında ağaçtaki yollarıyla durur.
- **Sonraki işe:** stok yazılımla madde madde karşılaştırma.
- **Dokunma:** AOSP klavyesi (LatinIME), Updater, Jelly, NTFS (Windows) diskleri.
- Bu depo herkese açık: seri numarası, operatör, imza anahtarı, imaj, APK ve Samsung dosyası girmez.

## Kullanıcı

- **Türkçe konuşur, Türkçe cevap ver.** Doğrudan ve teknik konuşmayı sever.
- Hedefi: S23 FE'yi "olması gereken yazılım kalitesine" getirmek, yani **en sağlam ve en hızlı** ROM.
- En büyük şikâyeti: **pilin çok hızlı bitmesi** ("su gibi batarya içiyor"). İkincisi: One UI'nin 4–5 GB RAM tüketmesi.
- **Kullanım profili:** hafif günlük kullanım; ağır iş (video sıkıştırma, oyun) yok. Tek ağır an Instagram'da
  hikâye paylaşmak (kamera + video kodlama). Ayarları buna göre yap: tepe performans değil, verim ve serinlik.
- Teknik yolu Claude'a bırakıyor ("sen nasıl öngörürsen"): hedef verimli, hızlı, sağlam cihaz. Yol önerip
  gerekçesiyle ilerle; cihaza yazma öncesi onay kuralı yine geçerli.
- Root'u (Magisk) yalnızca One UI sistem paketlerini düzeltebilmek için kullanıyordu. OxygenRR'de kaynak kendisinde:
  kalıcı değişiklik ROM'a derlenir; Magisk gerekmez. `user` derlemede `adb root` çalışmaz.
- **Knox umurunda değil**: eFuse (warranty bit) zaten atmış. Samsung Pay/Knox kaybı karar kriteri değil.
- Bu repoyu kendisi istedi; Linux'ta klasörü açınca sohbeti buradan devralabilmek için.

## Cihaz

- Galaxy S23 FE, SM-S711B, kod adı `r11s`, Exynos 2200 (`s5e9925`), 8 GB RAM, 4500 mAh, Wi-Fi çipi QCA6490 (PCIe).
- **Şu anki ROM: OxygenRR `user` + `release-keys`** (LineageOS 24.0, `lineage-24.0-20261222`, 22 Ara 2026, kernel `5.10.260`,
  SELinux `Enforcing`) + MindTheGapps 17.0.0. **Root yok** (KernelSU/Magisk yok), keybox/PIF yok; banka uygulamaları bu yapıda
  çalışıyor. `userdebug`'a dönme, root ya da keybox önerme. Ayrıntı: `docs/oxygenrr-user-build-2026-12-22.md`.
- **Tek katmanlı başlatıcı (`Launcher3QuickStep` v2.0):** İkinci Compose başlatıcı (`packages/OxygenLauncher`) derlemeden ve repodan kaldırıldı. Hareketli gezinme, dikey son uygulamalar, canlı RAM/pil/sıcaklık telemetrisi, alt arama çubuğu, Obsidyen `1dp` simgeler ve Pil Tasarrufu Dummy Phone modu tek süreçte (`~130 MB`) çalışır.
- Önceki ROM (başlangıç ölçümü bunda): UN1CA 3.1.0, S22 (S901B) One UI 8 portu, stok r11s vendor `S711BXXSFFZD2`,
  kernel 5.10.237. Bootloader `S711BXXS9EYG1`. Pil sağlığı (ASOC) %91.
- **r11s, UN1CA'nın resmi hedefi değil** (`sixteen` dalında yok). Kullanılan port (21 Ara'da bulundu):
  **TomekczPL/UN1CA, dal `r11s-support`** (`target/r11s/`, 69 dosya; kaynak ESSI = SM-S901B, hedef SM-S711B/EUX;
  vendor TEEgris/RIL `S711BXXS9EYG1`'e indirilir). Cihazdaki eski zip: `UN1CA_3.1.0+-93b52273_20260728_r11s-sign.zip`.
  Dal upstream `sixteen`'in 133 commit gerisinde. UN1CA, PIF/keybox modlarını kendi içinde getirir (RCS/bankanın o ROM'da
  çalışıp çalışmadığına dair kayıt yok; keybox dosyası eklenmeyecek). Ayrıntı: Claude hafızası `un1ca-r11s-port-facts`.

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

## OxygenRR Launcher v2.0 (18 Aralık 2026 — Tamamlandı, Build #8)

Karar: tek launcher. İkinci `packages/OxygenLauncher` tamamen kaldırıldı; tüm OxygenRR arayüzü `Launcher3QuickStep` içinde tek katman olarak derlendi.
Tasarım: Gemini'nin panosu `~/.gemini/antigravity/brain/95f1c537-.../oxygenrr_design_board.md` (+ jpg).
Kaynak: `~/android/lineage/packages/apps/Launcher3` (yerel `oxygenrr` dalı) + `frameworks/libs/systemui/iconloaderlib`; repoda `patches/packages-apps-Launcher3-oxygenrr.patch` ve `patches/frameworks-libs-systemui-iconloaderlib.patch`.
Doğrulama: `docs/oxygenrr-v2-build8-verification-2026-12-18.md`.

1. **Tamamlandı:** Saf siyah AMOLED tema, Obsidyen `#141414` + `1dp #282828` çerçeveli tek renkli simgeler (ana ekran + çekmece), kırmızı `1` saat (`OxygenClockView`), alt kısımda başparmak hizasında çekmece arama çubuğu.
2. **Tamamlandı:** Pil Tasarrufu (`LOW_POWER=1`) tetiklemeli yerleşik Dummy Phone modu (`OxygenDummyPhone.kt`) + Exynos 2200 `powerhint.json` frekans sınırları.
3. **Tamamlandı:** Dikey Son Uygulamalar (`VerticalListPagedViewHandler.kt`, sola/sağa kaydırarak kapatma) + canlı `/proc/meminfo` RAM/pil/sıcaklık + Temizle kartı (`OxygenOverviewTelemetryCard.kt`).

## İstenen ROM özellikleri

- **Kilit ekranı PPS / 25W şarj göstergesi (18 Ara):** Sonraki tek Final derlemede `SystemUI` kilit ekranı şarj
  satırında (`KeyguardIndicationController`) kablo/adaptör teşhisi için gerçek şarj protokolü ve canlı güç gösterilsin
  (ör. `PPS · 23,1W (8,9V / 2,6A)` vs `PD · 14,2W` vs `Standart · 4,8W` — `sec_battery` `direct_charging_status` /
  `hv_charger_status` + `voltage_now` × `current_now`, yalnızca kilit ekranı görünürken güncellenir).
- **3 Kademeli OxygenRR Güç Modu — Tek QS Kutusu (`Güç Modu`, 18 Ara):** `SystemUI` içinde tek `1×1` QS kutusu
  bastıkça **`Normal` → `Performans` → `Ultra`** döngüsü (`powerhint.json` `pixel-libperfmgr` üzerinden, sıfır arka plan servisi):
  - **Normal (Varsayılan · `DefaultIndex` · SD845+ verim):** `policy0 1440 MHz`, `policy4 1824 MHz`, `policy7 1920 MHz`, `GPU 605 MHz`, `EMS=4 (Balance)`, `120 Hz`.
  - **Performans (`FIXED_PERFORMANCE`):** `policy0 1824 MHz`, `policy4 2515 MHz`, `policy7 2803 MHz`, `GPU 1306 MHz`, `EMS=2 + Level=2 (Performance)`, `120 Hz`.
  - **Ultra (`LOW_POWER` + Dummy Phone):** `policy0 1344 MHz`, `policy4 1440 MHz`, `policy7 960 MHz`, `GPU 404 MHz`, `EMS=1 (Power)`, `60 Hz` + otomatik `OxygenDummyPhone`.

