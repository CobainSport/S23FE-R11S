# VoLTE giden çağrı teşhisi — AÇIK/DEVAM EDİYOR (21 Aralık 2026)

OxygenRR v2.1 (userdebug) üzerinde `adb root` ile canlı çağrı teşhisi. Şebeke: LTE.
**DİKKAT: Bu bir ara rapor. Kök neden HENÜZ KESİNLEŞMEDİ. Önceki "IRadioIms kök neden" iddiası geri çekildi (aşağıda).**

## Semptom (kullanıcı beyanı — doğrulanacak)
- "Giden çağrı düşüyor, direkt kapanıyor."
- "Çağrı sırasında video/kayıt açınca çağrının sesi gidiyor."
- "50 dk gelen çağrıyla konuştum ama ses VoLTE/HD değildi."

## Trace'in GERÇEKTE gösterdiği (radio buffer, 13:49–13:53, iki test çağrısı)
- Çağrılar **ACTIVE'e ulaştı** (`state=ACTIVE cause=0` ×4), **LTE** üzerinde (networkType=13), codec **AMR-WB** (audioQuality=2; EVS/19 sadece local offer'dı).
- CallAnalytics: **`[Normal Call, Success, CODE_USER_TERMINATED, LTE]`** ve `CODE_USER_TERMINATED_BY_REMOTE`.
- Yani test çağrıları **bağlandı ve normal kapandı** (cause 3=kullanıcı, 2=karşı taraf). **Trace'te kendiliğinden DÜŞME yok.**
- Çağrı sonrası: `onImsMmTelDisconnected {121: CODE_LOCAL_NETWORK_NO_SERVICE}` — IMS deregister (açık clue, sebebi belirsiz).

## Geri çekilen iddia
- `android.hardware.radio.ims.IRadioIms` HAL'i servicemanager'a kayıtlı DEĞİL (service list'te 9 radio HAL'den tek eksik olan). Manifest'te boş/override placeholder.
- `startImsTraffic ... IMS is not available` logları VAR (ama "26 kez" = tüm buffer `grep -c`, per-call değil).
- **AMA:** generic-ims tasarımında (aşağıda) modem IMS HAL'i zaten kullanılmıyor olabilir → bu bir **kırmızı ringa** olabilir. Çağrılar ACTIVE olup Success kapandığına göre IRadioIms eksikliği çağrıyı tek başına engellemiyor. **Kök neden olarak SUNULAMAZ.**

## Mimari (doğrulanmış)
- OxygenRR LineageOS 24.0 **generic-ims** (yazılım IMS) kullanıyor: `device-common.mk:139` → `hardware/lineage/generic-ims/ims.mk` (ImsStack + ImsMedia + Iwlan + QualifiedNetworksService).
- `config_use_voip_mode_for_ims=true` **ZATEN ayarlı** (`hardware/lineage/generic-ims/overlays/FrameworkResOverlayIms`). Yani S21 Exynos'taki ana VoIP-ses-modu fix'i sende mevcut.
- Ses config: `device/samsung/r11s/configs/audio/mixer_paths.xml` (communication/voip gain path'leri var), `audio_policy_configuration.xml`.

## Üç olası arıza sınıfı (danışman çerçevesi) — hangisi olduğu BELİRSİZ
- **A) Setup tamamlanmıyor** (SIP 200 OK gelmiyor / 4xx-5xx): ImsStack/carrier config. → Test çağrısında ACTIVE olduğuna göre bu DEĞİL gibi.
- **B) ACTIVE oluyor sonra RAT değişiminde/radyo link failure'da düşüyor:** modem çağrıdan haberdar değil. Burada IRadioIms eksikliği ANLAMLI olabilir (S21 workaround: IMS voice sırasında 2G'yi blokla).
- **C) ACTIVE ve ayakta ama ses yok / tek yönlü ses:** ImsMedia capture stream ya da mixer path. "Kayıt açınca ses gidiyor" semptomu buraya işaret edebilir ama KANITSIZ.

## Yapılacak (ayrıştırıcı testler — fix YOK henüz)
1. ImsStack SIP loglarını al (pid 15952/15918, tag `ImsStack`, main buffer): INVITE/180/183/200/4xx/BYE/UPDATE. Capture'ı grep'siz `-b all` dosyaya al, sonra filtrele (iki filtreli capture 0 satır döndü).
2. **Kullanıcıya sor:** her denemede karşı telefon çaldı mı, açtı mı, konuşabildiniz mi (ses var mıydı), neden kapandı (düştü mü / sessizdi de sen mi kapattın / normal mi)?
3. Referans (S21 Exynos, LOS 23.2): VoIP ses modu (sende var), `krazey/ImsMedia` "MODE_IN_COMMUNICATION'da capture stream reopen" (PR#1), mic routing (txse firmware/mixer). Ama 24.0'a birebir uymuyor.

## İkinci semptom (çağrıda kayıt→ses gidiyor): KANITSIZ
- `abox` (Exynos ses DSP) logları 13:53'te, iki çağrıdan SONRA. Çağrı-ses bağlantısı kurulmadı. **Test edilmedi, açık.**

Bkz [[hardware-checkup-2026-12-21]].
