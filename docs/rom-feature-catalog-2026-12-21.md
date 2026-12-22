# OxygenRR — sisteme ne gömülür, ne çıkarılır (21 Aralık 2026)

Soru: "Madem AOSP sürüyorum, varı yoğu içine ver." Cevap ilkelere göre süzüldü (CLAUDE.md):
aynı işi yapan iki bileşen yok, kullanılmayan paket derlemeye girmez, ekran kapalıyken sıfır uyanma,
varsayılanlar doğru gelir. Her madde için bedel ve karar verildi. Bu belge **öneri**dir; derlemeye ya da
cihaza hiçbir şey uygulanmadı.

Kaynak: `~/android/lineage` ağacı + cihazdan salt-okunur `adb` sorguları (21 Ara 14:30–15:00).

## 0. Düzeltme: Samsung ses katmanı zaten ROM'da

Önceki konuşmada "SoundAlive/Dolby One UI'a gömülü, sökülüp takılamaz, onun yerine JamesDSP" dendi.
**Bu yanlıştı.** LineageOS `hardware/samsung` bu işi zaten yapmış:

- `device-common.mk:50-52` → `libsamsungSoundbooster_plus`, `SamsungDAP`, `SoundBoosterStage`
- `configs/audio/audio_effects.xml` → `libswdap.so` (Dolby), `libaudiosaplus_sec.so` (SoundAlive),
  `libsamsungSoundbooster_plus.so`, `libswspatializer.so` (uzamsal ses)
- `hardware/samsung/packages/Dap` → `org.lineageos.dap` (Dolby ayar ekranı + QS kutusu), cihazda kurulu
- `dumpsys media.audio_flinger` → `implementor: Dolby Laboratories` ve `SoundBooster Plus` yüklü
- `TARGET_EXCLUDES_AUDIOFX := true` → Lineage'in kendi EQ'su bu yüzden bilerek çıkarılmış

**Durum:** Dolby **kapalı** (`dolby_enable=false`, profil otomatik). Ayarlar → Ses → Dolby Atmos'tan açılır.
**Karar:** JamesDSP/ViPER **eklenmez**: Dolby'nin üstüne ikinci bir efekt zinciri, "aynı işi yapan iki bileşen"
kuralını bozar. Kullanıcı Dolby'yi dinleyip beğenirse "fabrikadan açık" gelmesi için `Dap` varsayılanı değiştirilir.
Açık doğrulama: Dolby açıkken müzik çalıp `dumpsys media.audio_flinger` içinde efektin zincire girdiğini görmek.

## 1. Zaten derlemede olanlar (tekrar önerme)

| Özellik | Nerede | Not |
|---|---|---|
| Dolby + SoundAlive + SoundBooster + spatializer | `device-common.mk`, `audio_effects.xml` | Yukarıda |
| Şarj kontrolü (sınır/zamanlama + **bypass**) | `device-common.mk:128-135` (lineage_health) | Bypass: şarjda oyun/kamerada pil ısınmaz |
| Hızlı şarj aç/kapa | `fast_charge_node=/sys/class/sec/switch/afc_disable` | |
| Dokunmatik HAL | `vendor.lineage.touch-service.samsung` | Çift dokun uyandır vb. |
| SamsungDoze | `device-common.mk` | Ekran kapalıyken bildirim gösterimi |
| WireGuard | kernel `CONFIG_WIREGUARD=y` | VPN uygulaması kernel modunu kullanır |
| Exynos donanım codec'leri (AV1/HEVC/VP9…) | `libExynosC2*` | Baseline'daki yazılım çözme sorunu bunlarla kapandı |
| microG imza taklidi altyapısı | `frameworks/base/.../MicrogUtils.java` | **Bkz. Karar 1: user derlemede kapanıyor** |
| OxygenRR: Güç Modu kutusu, PPS kilit ekranı, tek launcher, Ayarlar merkezi | `patches/*oxygenrr*` | |

## 2. Gömülmeye değer (ekle)

| # | Özellik | Nasıl (fabrika gibi) | Bedel | Karar |
|---|---|---|---|---|
| A | **Akıllı şarj varsayılan açık** | `lineage-sdk-defaults.patch`'e şarj kontrolü modu = otomatik (alarm saatine göre %100'e tamamla) | 0 RAM, 0 uyanma (health HAL zaten çalışıyor) | **Öner.** Pil sağlığı %91; gece %100'de beklemek yıpratır. Sabit %80 sınırı **önerilmez**: kullanıcının asıl derdi günlük süre |
| B | **Reklam engelleme: Private DNS varsayılanı** | SettingsProvider varsayılanı `private_dns_mode=hostname` + bir DoT sağlayıcı | 0 RAM, 0 uyanma, sistem çapında | **Öner, sağlayıcıyı kullanıcı seçsin** (DNS sorguları o sağlayıcıya gider). hosts dosyası yöntemi **önerilmez**: bionic her sorguda dosyayı satır satır tarar, 100k satır = her DNS'te gecikme |
| C | **zram ayarı** | `fstab.s5e9925` zram satırı + `vm.swappiness` | Ölçülerek | Bkz. §4 — önce ölç |
| D | **Dolby varsayılan açık** | `hardware/samsung/packages/Dap` varsayılanı | Yalnızca ses çalarken DSP | Kullanıcı dinleyip karar verince |

## 3. Çıkarılmaya aday (derlemeden at)

Cihazdaki kullanım kaydı (`dumpsys usagestats`, ROM 18 Ara'dan beri kurulu). Uyarı: usagestats yalnızca
ön plana gelen aktiviteleri sayar; klavye gibi servisler ve başka uygulamanın içinden açılan ekranlar
"kayıt yok" görünebilir. Bu yüzden her satır ayrıca kontrol edildi:

| Paket | Kullanım | Öneri | Gerekçe |
|---|---|---|---|
| `org.lineageos.aperture` (Aperture kamera) | **hiç** | **Çıkar** (karar kullanıcının) | Cihazda 3 kamera uygulaması var: Aperture + PhotonCamera (`com.particlesdevs.photoncamera.app`) + GCam (`com.google.android.apps.googlecamera.fishfood`). Aperture'a `packages-apps-Aperture-oxygenrr.patch` emeği verilmiş; ama kullanılmıyor |
| `org.lineageos.updater` | yok (OTA sunucusu yok, `UNOFFICIAL`) | **Çıkar** | Sunucusuz güncelleme denetimi boşa iş zamanlar |
| `org.lineageos.jelly` (tarayıcı) | hiç | Çıkar | Telefonda Chrome kurulu ve kullanılıyor |
| `org.lineageos.twelve` (müzik) | hiç | Çıkar | Apple Music kurulu |
| `org.lineageos.recorder` | hiç | Çıkar | Ses kaydı gerekirse geri eklenir |
| `com.android.calculator2` | hiç | Tut | Küçük, beklenen temel uygulama |
| `org.lineageos.glimpse` (galeri) | kayıt yok | ~~Tut~~ **Fossify Gallery ile değiştirildi (21 Ara, K8)** | Bkz. `final-release-gate-2026-12-21.md` §7. AOSP Messaging de Fossify Messages ile değiştirildi |
| `org.lineageos.profiles` | hiç | Çıkar | |
| `com.android.inputmethod.latin` (AOSP klavye) | **varsayılan klavye** | **Tut** | `default_input_method` = LatinIME. Klavyeler usagestats'te görünmez; "kayıt yok" yanıltıcı |
| `com.stevesoltys.seedvault` (yedekleme) | kurulumda 1 kez | Tut | Yedek yolu |
| `org.lineageos.etar` (takvim) | kullanılıyor | Tut | |

Dürüst not: kullanılmayan sistem uygulamaları açılmadıkça RAM yemez. Kazanç asıl olarak **temizlik +
depolama + açılışta dexopt süresi + Updater gibi zamanlanmış işlerin yokluğu**; pil üzerinde büyük
etki beklenmez.

## 4. zram — ölçmeden dokunma

Cihazdaki gerçek ayar (`/vendor/etc/fstab.s5e9925`):
`zramsize=50%` (≈3,8 GB), `zram_backingdev_size=512M` (**flash'a geri yazma**), algoritma `lz4`,
`vm.swappiness=100`. Checkup'ta swap ≈3,6 GB dolu.

Hafızadaki tercih "swap kapalı" diyor ama ayrım önemli:
- One UI'daki **RAM Plus** flash tabanlı swap'tı → jank + pil. Buradaki karşılığı `zram_backingdev`
  (512 MB flash geri yazma).
- **zram** sıkıştırılmış RAM'dir. 8 GB'ta tamamen kapatmak LMK'nın uygulama öldürmesini artırır →
  WhatsApp/Instagram soğuk açılır: kullanıcının "hep sıcak" isteğine **ters**.

Öneri (A/B ölçümle): geri yazmayı kapat (`zram_backingdev_size` kaldır), `lz4` kalsın, swappiness 100 → 60,
zram %50 → %35. Önce/sonra: soğuk açılma sayısı (`dumpsys activity` / `am_proc_start`), kswapd CPU'su,
ekran kapalı mA.

## 5. Gömülmeyecekler

| Ne | Neden |
|---|---|
| ViPER4Android / JamesDSP | Dolby + SoundAlive zaten var; ikinci efekt zinciri |
| GApps'i `/system`'e gömmek | Şu an GMS kullanıcı kurulumu (`/data/app`), `vendor/gapps` yok. Gömmek = ~1 GB sistem şişmesi + microG yolu kapanır |
| hosts tabanlı reklam engelleme | DNS gecikmesi (yukarıda) |
| Samsung One UI kamera işleme | Framework'e bağlı, lisanslı; PhotonCamera/GCam zaten var |
| Undervolt/overclock | ECT voltaj tabloları, yüksek risk (roadmap kararı) |

## Kullanıcıdan beklenen kararlar

1. **microG mi, user derleme mi?** `MicrogUtils.isMicrogSigned()` yalnızca `ANDROID_DEBUGGABLE` ile
   derlenmişse çalışır (`frameworks/base/core/jni/com_android_internal_content_MicrogUtils.cpp`).
   TASK_BOARD'daki `user` + release-keys derlemesine geçilince **microG imza taklidi sessizce kapanır**.
   Seçenekler: (a) `frameworks-base-oxygenrr.patch`'te bu kapıyı user derlemede de aç (taklit yine yalnızca
   microG'nin gerçek imzasıyla imzalı pakete verilir); (b) userdebug'da kal; (c) microG'den vazgeç, GMS'le devam.

   **Güncelleme (21 Ara):** microG ile user derleme **çakışmıyor**. Tek engel yukarıdaki derleme zamanı
   kapısı; `isDebuggable()` şartı yamayla kaldırılırsa ikisi birlikte olur (taklit yine yalnızca microG'nin
   gerçek imzalı paketine). Integrity iki yolda da ayırt edici değil (kullanıcının tespiti): kararı Google
   sunucusu cihaz durumuna göre verir; bootloader açık + eFuse atmış → STRONG imkânsız, DEVICE geçerli keybox
   ister (sızdırılmış keybox kullanılmaz) → tavan BASIC. "microG integrity'yi düşürür" iddiası kanıtsızdı,
   geri çekildi. Açık soru yalnızca: kullanıcı GMS yerine microG istiyor mu (gizlilik / GMS'in RAM'i)?
2. **Hangi uygulamalar derlemeden çıksın?** Öneri: Aperture, Updater, Jelly, Twelve, Recorder, Profiles.
   LatinIME (kullanıcı kararı: dokunulmaz), Etar, Seedvault, Hesap Makinesi kalır. Glimpse → Fossify Gallery
   (21 Ara, uygulandı).
