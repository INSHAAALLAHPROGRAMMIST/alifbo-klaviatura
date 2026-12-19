**Söz** — yangi özbek alifbosi uçun Android klaviaturasi. **Internetga ulanmaydi** (INTERNET ruxsati yöq).

Yangilik (bufer maxfiyligi):
- PIN (raqamli parol) maydonida bufer taklif qilinmaydi.
- Qadalmagan nusxalar muddatdan keyin o'zi öçadi: sozlamalarda 1, 6, 12 yoki 24 soat, standart 24 soat. Qadalganlar qoladi.
- 4–8 xonali kodlar (SMS tasdiq kodi) va bank karta raqamlari buferga umuman qö'şilmaydi.

Testlar CI'da yaşil ötdi; bu özgarişlar telefonda hali sinalmagan. Ovoz modeli içiga qöşilgan variant ham telefonda hali sinalmagan.

| Fayl | Kimga |
|---|---|
| `Soz-ovozli-….apk` (taxminan 200 MB) | ovozli kiritiş darrov işlasin desangiz; model özi örnatiladi |
| `Soz-….apk` (kiçik) | ovozli kiritiş kerak bölmaganlar va yangilaş uçun |
| `soz-ovoz-model.zip` | kiçik variantga ovozli kiritişni keyin qöşiş uçun (zip'ni oçmang) |

Android 8.0 va undan yangi. Avvalgi Söz ustidan örnatiladi. Modelli variant örnatilgandan keyin kiçik variant bilan yangilasangiz, model telefonda qoladi.

Modelli variant telefonda jami taxminan 450 MB joy oladi (ilova içidagi nusxa va yoyilgan model).

### Model va litsenziya
[Ovoz STT v1 220M](https://huggingface.co/ali10x/ovoz-stt-v1-220m) (int8 ONNX), [OvozAI](https://ovozai.uz/en), **Apache-2.0**; asos model GigaAM Multilingual, MIT, © 2024 GigaChat Team. Model özgartirilmagan; litsenziya matnlari zip içida. Repodagi Hippocratic License va qöşimça şartlar modelga taalluqli emas.
