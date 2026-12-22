**Söz** — yangi özbek alifbosi uçun Android klaviaturasi. **Internetga ulanmaydi** (INTERNET ruxsati yöq).

Yangilik (parollar ombori):
- Parol faqat siz qatordagi «Eslab qoliş» ni bossangiz saqlanadi. Avval har qanday yozilgan parol, xatosi ham, söralmasdan saqlanardi.
- Brauzerda parol saqlanmaydi va özi töldirilmaydi: klaviatura saytlarni ajrata olmaydi, bir saytning paroli boşqasinikini almaştirib yuborişi mumkin edi. Avval saqlanganlari paneldan qölda tanlanadi. Moodle kabi veb asosli ilovalarda parol saqlanadi.
- Ombor oçilmay qolsa, zaxiradan tiklaş endi haqiqatan işlaydi: yangi ombor oçiladi. Avval «tiklandi» deyilardi, lekin parollar öqilmasdi.
- Zaxira yozilgandan keyin tekşiriladi; ekran burilganda boş fayl qolmaydi.

**Yangilagaç:** sozlamalardan yangi zaxira nusxa oling.

Testlar CI'da yaşil ötdi. Telefonda sinalgan: Moodle ilovasida parolni söraş va saqlaş (kiçik variantda). Telefonda hali sinalmagan: buzilgan omborni zaxiradan tiklaş va şu versiyaning ovozli varianti.

| Fayl | Kimga |
|---|---|
| `Soz-ovozli-….apk` (taxminan 200 MB) | ovozli kiritiş darrov işlasin desangiz; model özi örnatiladi |
| `Soz-….apk` (kiçik) | ovozli kiritiş kerak bölmaganlar va yangilaş uçun |
| `soz-ovoz-model.zip` | kiçik variantga ovozli kiritişni keyin qöşiş uçun (zip'ni oçmang) |

Android 8.0 va undan yangi. Avvalgi Söz ustidan örnatiladi. Modelli variant örnatilgandan keyin kiçik variant bilan yangilasangiz, model telefonda qoladi.

Modelli variant telefonda jami taxminan 450 MB joy oladi (ilova içidagi nusxa va yoyilgan model).

### Model va litsenziya
[Ovoz STT v1 220M](https://huggingface.co/ali10x/ovoz-stt-v1-220m) (int8 ONNX), [OvozAI](https://ovozai.uz/en), **Apache-2.0**; asos model GigaAM Multilingual, MIT, © 2024 GigaChat Team. Model özgartirilmagan; litsenziya matnlari zip içida. Repodagi Hippocratic License va qöşimça şartlar modelga taalluqli emas.
