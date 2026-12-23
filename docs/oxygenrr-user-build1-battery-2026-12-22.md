# Build1 ekran kapalı pil ölçümü (22 Aralık 2026)

ROM: OxygenRR `user` build1 + MindTheGapps. Hep açık ekran kapalı, mobil veri ve Bluetooth kapalı, Wi-Fi açık.
Pil sayacı build1'de 2,5 kat fazla yazıyor; aşağıdaki mAh değerleri 2,5'e bölündü.

| Ölçü | Değer |
|---|---|
| Kablosuz süre | 5 sa 43 dk, %43 → %34 |
| Bu sürede ekran açık | 14 dk |
| Kararlı bölüm (4 sa 48 dk, ekran hep kapalı) | 196 mAh, ortalama **41 mA**, saatte **~%1,1** |
| Ekran kapalıyken uykuda geçen oran | ~%84 |

- Yaklaşık 2 saat Wi-Fi yoktu. Wi-Fi'li ve Wi-Fi'siz bölümler benzer: ~35 mA ve ~42 mA.
- Uyanık tutanlar: bir mesajlaşma uygulamasının arka plan işi 26 dk, modem mesajları ~5 dk. Wi-Fi çipi işlemciyi 1318 kez uyandırdı.
- Hedef (15–25 mA) henüz tutmadı. 17 Aralık'taki 96 mA (ekran kapalı ortalama) farklı kullanım koşulunda ölçüldü, birebir kıyas değildir.
- Sıradaki ROM aynı koşulda, kesintisiz bir gece ölçülecek.
