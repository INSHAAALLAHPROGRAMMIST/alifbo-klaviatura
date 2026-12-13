# STT sinovi

Ovozli kiritişni klaviaturaga qöşişdan oldin telefonda **tezlik va xotirani ölçaydigan** vaqtinçalik
ilova. Mikrofondan yozadi va matnni telefonning özida çiqaradi; internet ruxsati yöq.

## Uçinçi tomon qismlari

Bu qismlar öz litsenziyasida; repodagi Hippocratic License va qö'şimça şartlar ularga taalluqli emas.

- **Ovoz STT v1 220M** ([ali10x/ovoz-stt-v1-220m](https://huggingface.co/ali10x/ovoz-stt-v1-220m)),
  [OvozAI](https://ovozai.uz/en), Apache-2.0. Asos model: GigaAM Multilingual, MIT, © 2024 GigaChat Team.
  Model özgartirilmagan. Litsenziya matnlari APK içida `assets/model/` da.
- **ONNX Runtime**, MIT, © Microsoft Corporation.

## Yig'ish

`stt-sinov` branchiga push qilinganda GitHub Actions modelni yuklaydi, emulyatorda sinaydi va
`stt-sinov-apk` artefaktini çiqaradi (faqat arm64).
