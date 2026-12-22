# UN1CA silinecek uygulama listesi — 21 Aralık 2026 

Kaynak: S901BXXSPGZK3 sistem imajı (419 uygulama). UN1CA zaten 70 uygulama / 1904 MB siliyor; kalan 349 uygulamanın 162'si açılışta başlıyor veya sürekli çalışıyor.
Boyut = APK boyutu, RAM kullanımı DEĞİL. RAM etkisi ancak cihazda ölçülür.

**Karar (21 Ara):** Bixby/yapay zekâ, temalar, AR Emoji kullanıcı onayıyla siliniyor. Google uygulaması KALIYOR (Gemini onun üstünde çalışır), hotword paketleri de. Samsung hesabı ve Quick Share cevaplanmadı → ilk sürümde kalıyor. `globalpostprocmgr` ve `dofviewer` kamera parçası olduğu için listeden çıkarıldı.

Dokunulmayanlar: kamera, telefon/IMS, SystemUI, Ayarlar, NFC, Galeri, One UI Home, duvar kağıdı/stil (dressroom), vexfwk ve OCR (kamera işlemesi), honeyboard (AOSP klavye denenene kadar).

## Bixby ve yapay zekâ

| Paket | MB | Açılışta/sürekli |
|---|---:|---|
| `com.samsung.android.bixby.agent` | 70 | evet |
| `com.samsung.android.bixby.wakeup` | 49 | sürekli |
| `com.samsung.android.bixbyvision.framework` | 10 | evet |
| `com.samsung.android.app.interpreter` | 24 | evet |
| `com.samsung.android.intellivoiceservice` | 62 | evet |
| `com.samsung.android.smartsuggestions` | 101 | evet |
| `com.samsung.android.callassistant` | 17 | — |
| `com.google.android.apps.aiwallpapers` | 22 | — |

## Kişiselleştirme, reklam, bildirim itme

| Paket | MB | Açılışta/sürekli |
|---|---:|---|
| `com.samsung.android.rubin.app` | 19 | evet |
| `com.samsung.android.dynamiclock` | 18 | evet |
| `com.samsung.mfcontents` | 0 | evet |
| `com.samsung.android.themestore` | 24 | evet |

## Avatar, çıkartma, süs

| Paket | MB | Açılışta/sürekli |
|---|---:|---|
| `com.samsung.android.aremoji` | 69 | — |
| `com.samsung.android.app.camera.sticker.facearavatar.preload` | 30 | — |
| `com.samsung.android.stickercenter` | 18 | — |
| `com.sec.android.autodoodle.service` | 15 | — |
| `com.samsung.android.liveeffectservice` | 48 | — |
| `com.samsung.android.widget.pictureframe` | 8 | evet |

## Başka Samsung cihazlarıyla bağlantı

| Paket | MB | Açılışta/sürekli |
|---|---:|---|
| `com.samsung.android.mdx` | 7 | sürekli |
| `com.samsung.android.mdx.kit` | 1 | evet |
| `com.samsung.android.mdecservice` | 22 | evet |
| `com.samsung.android.inputshare` | 7 | evet |
| `com.samsung.android.beaconmanager` | 1 | evet |
| `com.samsung.android.easysetup` | 14 | — |
| `com.samsung.accessory.budsunitemgr` | 6 | evet |
| `com.sec.android.easyMover` | 0 | evet |
| `com.sec.android.easyMover.Agent` | 5 | evet |

## Knox ve kurumsal

| Paket | MB | Açılışta/sürekli |
|---|---:|---|
| `com.samsung.knox.securefolder` | 16 | evet |
| `com.samsung.android.knox.knnr` | 18 | evet |
| `com.samsung.android.knox.zt.framework` | 21 | — |
| `com.samsung.android.knox.kfbp` | 12 | — |
| `com.samsung.android.coldwalletservice` | 25 | — |
| `com.sec.enterprise.knox.cloudmdm.smdms` | 9 | evet |
| `com.samsung.klmsagent` | 1 | evet |
| `com.samsung.android.hdmapp` | 0 | evet |

## Ebeveyn, dijital denge, log

| Paket | MB | Açılışta/sürekli |
|---|---:|---|
| `com.samsung.android.app.parentalcare` | 15 | evet |
| `com.samsung.android.forest` | 18 | evet |
| `com.sec.imslogger` | 4 | evet |
| `com.samsung.android.networkdiagnostic` | 9 | evet |
| `com.samsung.android.fast` | 12 | evet |

## İLK SÜRÜMDE KALIYOR: Samsung hesabı

| Paket | MB | Açılışta/sürekli |
|---|---:|---|
| `com.osp.app.signin` | 63 | evet |
| `com.samsung.android.scloud` | 47 | evet |
| `com.sec.android.app.samsungapps` | 78 | evet |
| `com.sec.android.app.billing` | 15 | evet |
| `com.samsung.android.fmm` | 14 | evet |
| `com.sec.spp.push` | 3 | evet |
| `com.samsung.android.mobileservice` | 18 | evet |

## İLK SÜRÜMDE KALIYOR: Quick Share

| Paket | MB | Açılışta/sürekli |
|---|---:|---|
| `com.samsung.android.app.sharelive` | 28 | evet |

## KALIYOR: Google uygulaması

| Paket | MB | Açılışta/sürekli |
|---|---:|---|
| `com.google.android.googlequicksearchbox` | 320 | evet |
