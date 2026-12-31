# OxygenRR ses motoru (JamesDSP çekirdeği)

- Kaynak: https://github.com/ThePBone/JamesDSPManager, dal `extensions`,
  commit `1b9f89dbd4b332a07724beb41d58bc2ffcb05395` (24 Kasım 2023), klasör `Main/libjamesdsp/jni/jamesdsp/`.
  Bu dal RootlessJamesDSP'nin kullandığı çekirdektir; asıl yazar James Fung (james34602).
- Lisans: GPL-2.0 (`LICENSE`, upstream `Main/LICENSE`). Bu klasördeki her değişiklik aynı lisansla yayımlanır.
- `jdsp/` ve `cpthread.*` upstream ile aynıdır (aşağıdaki dört derleme düzeltmesi dışında). Asıl değişiklik efekt sarmalayıcısıdır:
  upstream `jamesdsp.c` → `jamesdsp.c.upstream` (yalnız karşılaştırma için, derlenmez), yerine `oxygen_effect.c`.

## Sarmalayıcı neden yeniden yazıldı
- Efekt ses HAL'inin içinde çalışır; `MODIFY_AUDIO_SETTINGS` izni olan her uygulama parametre yollayabilir.
  Upstream sarmalayıcı boyutları denetlemiyordu (dürtü yanıtı ve metin parçaları sınırsız yazılıyordu). Şimdi her komut boyut ve aralık denetler.
- Yalnız küresel çıkış karışımı (oturum 0) kabul edilir: tek motor, uygulama başına ikinci kopya yok.
- LiveProg (EEL betik derleyicisi) erişilemez: HAL içinde betik derleyicisi çalıştırılmaz.
- `JAMESDSP_REFERENCE_IMPL` tanımsız: kitaplık yüklendikten 30 sn sonra çalışan işlemci kıyaslaması yok.
- Efekt türü ve kimliği OxygenRR'a özgüdür (`6f78796e-7272-4e67-8a3d-6f78736e6431/32`), başka JamesDSP kurulumlarıyla çakışmaz.

## Çekirdekte yapılan derleme düzeltmeleri (davranış değişmez)
AOSP derleyicisi bu hataları `-Werror` ile durdurduğu için dört küçük düzeltme yapıldı:
- `jdsp/Effects/eel2/nseel-compiler.c`: `register i, j, l, m;` → `register int ...` (örtük int).
- `jdsp/Effects/liveprogWrapper.c`: `#include <math.h>` (isinf/isnan).
- `jdsp/jdspController.c`: `#include <unistd.h>` (usleep).
- `jdsp/Effects/eel2/numericSys/FilterDesign/polyphaseFilterbank.c`: ulaşılmayan dala `return 0.0;`.
Ayrıca `Android.bp` C standardını `gnu11` yapar; kaynak C99 dönemine ait.
