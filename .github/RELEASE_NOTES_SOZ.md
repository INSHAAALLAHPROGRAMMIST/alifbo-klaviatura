**Söz** — yangi özbek alifbosi uçun Android klaviaturasi. **Internetga ulanmaydi** (INTERNET ruxsati yöq).

Yangiliklar (parollar):
- **Brauzerda avtotöldiriş** (Android 9 va undan yangi). Har saytning paroli alohida saqlanadi va faqat öşa saytda taklif qilinadi. Yoqiş: Söz sozlamalari → Parollar → «Brauzerdagi parollar». Chrome'ning öz sozlamalarida ham boşqa avtotöldiriş xizmatiga ruxsat beriş kerak («Autofill using another service»).
- **Saqlangan parollar sahifasi:** parolni köriş, nusxalaş va öçiriş. Har safar barmoq izi yoki PIN söraladi, ekran rasmi olinmaydi. Zaif va takrorlangan parollar belgilanadi.

**Biz bilgan çeklov:** Yandex Brauzerda avtotöldiriş işlamadi. U yerda parolni klaviaturadagi 🔑 paneldan qölda tanlang.

Testlar CI'da ötdi. Telefonda sinalgan (kiçik variantda): Chrome'da avtotöldiriş va saqlangan parollar sahifasi. Telefonda hali sinalmagan: buzilgan omborni zaxiradan tiklaş va şu versiyaning ovozli varianti.

| Fayl | Kimga |
|---|---|
| `Soz-ovozli-….apk` (taxminan 200 MB) | ovozli kiritiş darrov işlasin desangiz; model özi örnatiladi |
| `Soz-….apk` (kiçik) | ovozli kiritiş kerak bölmaganlar va yangilaş uçun |
| `soz-ovoz-model.zip` | kiçik variantga ovozli kiritişni keyin qöşiş uçun (zip'ni oçmang) |

Android 8.0 va undan yangi. Avvalgi Söz ustidan örnatiladi. Modelli variant örnatilgandan keyin kiçik variant bilan yangilasangiz, model telefonda qoladi.

Modelli variant telefonda jami taxminan 450 MB joy oladi (ilova içidagi nusxa va yoyilgan model).

### Model va litsenziya
[Ovoz STT v1 220M](https://huggingface.co/ali10x/ovoz-stt-v1-220m) (int8 ONNX), [OvozAI](https://ovozai.uz/en), **Apache-2.0**; asos model GigaAM Multilingual, MIT, © 2024 GigaChat Team. Model özgartirilmagan; litsenziya matnlari zip içida. Repodagi Hippocratic License va qöşimça şartlar modelga taalluqli emas.
