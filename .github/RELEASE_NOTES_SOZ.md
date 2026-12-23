**Söz** — yangi özbek alifbosi uçun Android klaviaturasi. **Internetga ulanmaydi** (INTERNET ruxsati yöq).

Yangiliklar:
- **Parollarni boşqa menejerdan köçiriş.** Yandex Brauzer yoki Chrome'dan çiqarilgan faylni Söz özi öqiydi: parolli arxiv (zip) yoki jadval (csv). Söz sozlamalari → Parollar → «Boşqa menejerdan köçiriş». Fayl faqat telefonda öqiladi, Söz'da saqlangan parollar almaştirilmaydi. Köçirib bölgaç, eksport faylini telefondan öçiring: unda hamma parolingiz bor.
- **Saqlangan parollar röyxatida qidiruv.**
- «Boş parol» yozuvidagi imlo tuzatildi.

**Biz bilgan çeklov:** Yandex Brauzerda avtotöldiriş işlamadi. U yerda parolni klaviaturadagi 🔑 paneldan qölda tanlang. Chrome'da işlaydi.

Testlar CI'da ötdi. Telefonda sinalgan (kiçik variantda): Yandex Brauzerning parolli arxividan 465 ta parol köçirildi. Telefonda hali sinalmagan: Chrome'ning csv faylidan köçiriş, zaxiradan tiklaş va şu versiyaning ovozli varianti.

| Fayl | Kimga |
|---|---|
| `Soz-ovozli-….apk` (taxminan 200 MB) | ovozli kiritiş darrov işlasin desangiz; model özi örnatiladi |
| `Soz-….apk` (kiçik) | ovozli kiritiş kerak bölmaganlar va yangilaş uçun |
| `soz-ovoz-model.zip` | kiçik variantga ovozli kiritişni keyin qöşiş uçun (zip'ni oçmang) |

Android 8.0 va undan yangi. Avvalgi Söz ustidan örnatiladi. Modelli variant örnatilgandan keyin kiçik variant bilan yangilasangiz, model telefonda qoladi.

Modelli variant telefonda jami taxminan 450 MB joy oladi (ilova içidagi nusxa va yoyilgan model).

### Model va litsenziya
[Ovoz STT v1 220M](https://huggingface.co/ali10x/ovoz-stt-v1-220m) (int8 ONNX), [OvozAI](https://ovozai.uz/en), **Apache-2.0**; asos model GigaAM Multilingual, MIT, © 2024 GigaChat Team. Model özgartirilmagan; litsenziya matnlari zip içida. Repodagi Hippocratic License va qöşimça şartlar modelga taalluqli emas.
