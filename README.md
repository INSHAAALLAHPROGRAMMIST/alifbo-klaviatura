# Söz — yangi özbek alifbosi uçun aqlli Android klaviatura

Tizim klaviaturasi (`InputMethodService`): Telegram'da, brauzerda, SMS'da — har qanday ilovada işlaydi.
Ilova nomi «Söz»; içki identifikator (`uz.alifbo.klaviatura`) va repo nomi özgarmagan, şuning uçun
yangi versiyalar avvalgisining ustidan örnatilaveradi.
Loyiha [UzNewAlphabet](https://github.com/Yagafarov/UzNewAlphabet) dasturidan ilhomlangan ([pastga qarang](#ilhom-manbasi)).

Sahifasi va yuklab oliş: [asqotar.uz/ilova/soz](https://asqotar.uz/ilova/soz/)

<img src="docs/ekran-klaviatura.png" width="420" alt="Ekran rasmi"> <img src="docs/ekran-bufer.png" width="420" alt="Ekran rasmi">

**Qisqaça**

- Yangi özbek alifbosi (`Ö Ğ Ş Ç`, tutuq belgisi), QWERTY'dan taşqari özbekça tezkor va bir qöllik maketlar
- Oflayn söz tahmini, tuzatiş, tinişdan keyin probel va katta harf
- Nusxalar tarixi (bufer), emoji, töliq ekran muharriri
- Oflayn yozuv almaştiriş (kirill / yangi alifbo / eski imlo) va tarjima ilovasiga uzatiş
- Şifrlangan parollar ombori
- **INTERNET ruxsati yöq**: klaviatura tarmoqqa umuman ulanmaydi

**Mundariça:** [Alifbo](#alifbo) · [Maketlar](#maketlar) · [Söz tahmini](#söz-tahmini-va-oflayn-modellar) · [Tuzatiş](#tuzatiş) · [Tiniş va probel](#tiniş-probel-va-katta-harf) · [Bufer](#bufer-nusxalar-tarixi) · [Yozuv almaştiriş va tarjima](#yozuv-almaştiriş-va-tarjima) · [Muharrir va öçiriş](#töliq-ekran-muharriri-va-hammasini-öçiriş) · [Parollar](#parollar-ombori) · [Emoji](#emoji) · [Maxfiylik](#maxfiylik-va-xavfsizlik) · [Qurişi](#qurişi) · [Ilhom manbasi](#ilhom-manbasi) · [Bosqiçlar](#bosqiçlar)

## Alifbo

Maket 2026-yil 21-oktyabrda imzolangan **O'RQ-1184-son** qonundagi alifboga asoslangan:
28 harf + tutuq belgisi. `Oʻ Gʻ Sh Ch` → `Ö Ğ Ş Ç`; `ng` mustaqil harf emas (n + g).

```
A B D E F G Ğ H I J K L M N O Ö P Q R S Ş Ç T U V X Y Z   +  ʼ (tutuq belgisi, U+02BC)
```

QWERTY joylaşuvi töliq saqlangan (10 / 9 / 7 tugma): `w` örnida tutuq belgisi `ʼ`, `c` örnida `ç`;
`ş`, `ğ`, `ö` esa `s`, `g`, `o` tugmalari içida — burçakda kiçik harf bölib körinadi, tugmani
yuqoriga surib yoki uzoq bosib yoziladi.
Katta harf `Locale.ROOT` bilan: `i → I` (turkça `İ` emas).

## Maketlar

| Til | Qatorlar |
|---|---|
| Özbek (yangi alifbo) | `q ʼ e r t y u i o p` / `a s d f g h j k l` / `z x ç v b n m` (+ `ş ğ ö` içida) |
| English (US) | QWERTY, uzoq bosganda aksentlar |
| Русский | ЙЦУКЕН (`ё` — `е` ustida, `ъ` — `ь` ustida) |
| Ўзбек (кирилл) | ЙЦУКЕН; `ў қ ғ ҳ` — `у к г х` içida, `ъ` alohida tugma |

Sozlamadagi «Maxsus harflar alohida tugmada» yoqilsa, `ö ş ğ` (lotinda) va `ў қ ғ ҳ` (kirillda)
alohida tugmaga çiqadi.

Hamma tillarda: yuqori qatordagi harfni uzoq bosiş — raqam; `?123` va `=\<` sahifalarida
`! " # $ % & ' ( ) * + , - . / : ; < = > ? @ [ \ ] ^ _ ` { | } ~` va `« » “ ” – — € £ ¥ ₽ ₸ № °`.

### Tezkor maket (özbek tiliga optimallaştirilgan)

Sozlamalarda QWERTY örniga tanlanadi. `tools/optimize-layout.mjs` hisoblagan: harf va harf
juftlari çastotasi 113 mln sözli özbekça modeldan, yoziş vaqti ikki baş barmoqli Fitts modelidan
(bitta barmoq ketma-ket bossa masofaga qarab sekinroq, navbatlaşsa tez), keyin millionlab
joylaşuv içidan eng tezi topildi (bir neça boşlanğiç nuqtadan bir xil natija):

```
ʼ x p f e │ z m q v h
 j o u ç  │ y d l s k
   a g i  │ b n r t
```

Unlilar çap, undoşlar öng baş barmoqda: barmoq navbatlaşuvi 80% (QWERTY'da 50%), model böyiça
bir harfga 172 ms (QWERTY'da 259 ms), ya'ni ~34% tez. Bu nazariy baho; amalda könikiş uçun
bir neça hafta kerak.

```
node tools/optimize-layout.mjs app/src/main/assets/lm_uz.bin --iters 600000 --restarts 8 --seed 7
```

### Bir qöl maketi (faqat öng baş barmoq)

Xuddi şu usul, lekin hamma bosiş bitta barmoqda: navbatlaşuv yöq, har söz oxirida probelga borib
qaytiladi, öng baş barmoq uçun çap va yuqori çetlar noqulayroq (`--mode one`):

```
ʼ f v e g d t y p x
 j ç u r a l o q z
  h k m n i s b
```

Tez-tez keladigan harflar markazda yonma-yon: ketma-ket ikki harf orasidagi örtaça masofa 3,8 dan
2,2 tugmaga tuşadi, model böyiça bir bosişga 352 ms (QWERTY'da 425 ms), ya'ni ~17% tez.
Tezkor maket bir qölda faqat ~4% yaxşi bölgani uçun alohida maket qilindi.

```
node tools/optimize-layout.mjs app/src/main/assets/lm_uz.bin --mode one --iters 1000000 --restarts 8 --seed 99
```

Har qanday tugmani yuqoriga suriş — uning birinçi qöşimça belgisi (yaşirin harf yoki raqam).
Probelni yonga suriş yoki globusni bosiş — tilni almaştiradi; globus içida emoji ham bor:
globusni yuqoriga suriş — emoji paneli, uzoq bosiş — emoji va til tanlagiç.
Şu oynaning oxiridagi ⚙ bandi klaviaturaning öz sozlamalarini oçadi.

## Söz tahmini va oflayn modellar

Klaviatura tepasidagi qatorda 3 ta taklif: eng yaxşisi örtada. Yozilayotgan sözni tugatadi,
söz tugagaç keyingisini taklif qiladi. Hammasi oflayn:

- `app/src/main/assets/lm_<til>.bin` — tayyor model (ALM2): luğat, çastota, keyingi söz jadvali
  va 2–4 oldingi sözli kontekst jadvallari (uzunroq mos kelgan ibora ustun turadi; quyi tartib bilan
  bir xil natija beradigan kontekstlar saqlanmaydi).
  `tools/build-model.mjs` matn korpusidan yasaydi, `tools/query-model.mjs` mustaqil tekşiradi.
- Özbek (lotin va kirill) modellari Raqamli texnologiyalar vazirligining
  [Özbek tili korpusi](https://huggingface.co/datasets/Digitaluz/uzbek-language-corpus) dan
  (ODC-By 1.0; 5,6 mln hujjat, ~6 mlrd söz) yasalgan. Bitta server buni 6 soatda ulgurmaydi, şuning uçun
  `.github/workflows/corpus.yml` 136 faylni 34 serverda parallel sanaydi (`tools/count-shard.mjs`),
  `tools/merge-model.mjs` esa sanoqlarni birlaştirib model yozadi. Kirill modeli korpusning haqiqiy
  kirill hujjatlaridan quriladi (quyidagi sözlaşuv bölagi esa unga lotindan transliteratsiya qilinadi).
- Korpus rasmiy matnga oğir (kutubxona, arxiv, qonunlar; Telegram atigi ~1,6%), şuning uçun
  `.github/workflows/corpus-mix.yml` unga sözlaşuv manbalarini qöşadi:
  [UzCrawl](https://huggingface.co/datasets/tahrirchi/uz-crawl) Telegram bloglari (Apache-2.0) va
  [UzBooks](https://huggingface.co/datasets/tahrirchi/uz-books) badiiy kitoblari (Apache-2.0; `lat` ning
  birinçi 4 fayli, `--fiction` filtri). Bu bölak ×32 oğirlik oladi (8, 16, 32 sinalgan;
  "xayrli tong", "tuğilgan kun" kabi iboralar 32 da eng yaxşi). Sanoqlar yozişdan oldin ~1e8 sözli
  korpus şkalasiga keltiriladi (`--norm`): ilovadagi ball qoidalari şunga sozlangan.
  Özbekça harflarsiz yozilgan xato şakllar luğatdan çiqariladi (`--confusion-ratio 22`): kirill
  klaviaturasidan (`булган`, `kup`, `xozir`) va apostrofsiz lotindan (`bolgan`, `togri`). Aks holda ilova
  ularni ma'lum söz deb tuzatmasdi yoki "bulgan" ni "bölgan" emas, "bulğan" qilardi.
- Inglizça va rusça modellar — [Tatoeba](https://tatoeba.org) (CC BY 2.0 FR),
  `.github/workflows/models.yml`. Hamma modellar artefakt bölib çiqadi, tekşirilgaç
  `app/src/main/assets/` ga qöşiladi. `tools/seed/` — kiçik boşlanğiç matnlar.
- Eski yozuvdan yordam (sozlamada öçiriladi): yangi alifboga könikkunça `s` yozilsa `ş` bilan
  boşlanadigan sözlar ham taklif qilinadi (`o → ö`, `g → ğ`), eski odatdagi `sh`, `oʼ`, `gʼ` esa
  `ş`, `ö`, `ğ` deb tuşuniladi. Almaştirilgan har harf uçun kiçik jarima bor.
- Şaxsiy örganiş: siz yozgan sözlar `files/personal_<til>.txt` da, faqat telefonda.
  Parol, email, havola va "taklifsiz" maydonlarda tahmin ham, örganiş ham öçiq.

```
node tools/build-model.mjs --lang uz  --in tools/seed/uz.txt --out app/src/main/assets/lm_uz.bin
node tools/build-model.mjs --lang uzc --in tools/seed/uz.txt --out app/src/main/assets/lm_uzc.bin
node tools/query-model.mjs app/src/main/assets/lm_uz.bin --check --next men --prefix yax
```

## Tuzatiş

Yozilgan söz luğatda bölmasa, tuzatilgan şakli tahmin qatorining örtasida çiqadi. Yangi alifbo
harflariga oid xatolar (`sh → ş`, `oʼ/o'/o\` → ö`, `gʼ → ğ`, `s → ş`, `o → ö`, `g → ğ`) eng yuqori
ustunlikda, keyin oddiy xatolar (bitta harf tuşgan, ortiqça, almaşgan yoki örni almaşgan).
Avtomatik tuzatiş yoniq bölsa, probel yoki tiniş belgisi bosilganda söz almaştiriladi
(tuzatiş urğu rangida körsatiladi); darhol orqaga öçiriş — asl söz qaytadi va endi tuzatilmaydi.

## Tiniş, probel va katta harf

- Söz ortidan `. , ! ? ; : …` qöyilsa, probel özi qöyiladi; ortidan yana probel bosilsa, ikkinçisi
  qöşilmaydi. Raqamlarda (`3.14`, `1,5`, `10:30`), email va havolalarda, `h.k.` kabi qisqartmalarda
  probel qöyilmaydi.
- Tinişdan keyin yana tiniş yoki yopuvçi belgi bosilsa, probel uning ortiga ötadi: `Nima?!`, `Hmm...`,
  `«Salom.»`. Söz ortidan probel bosilib, darhol `. , ! ?` bosilsa, belgi probel oldiga köçadi
  (`söz ,` → `söz, `); taklif tanlangaçdagi probel ham şunday.
- Probel tez ikki marta bosilsa — nuqta va probel. Enter bosilsa, oxirdagi avtomatik probel olinadi.
- Gap tugagaç (`. ! ?` va probel), yangi qatorda va maydon boşida birinçi harf katta. Ilova bu bayroqni
  (`CAP_SENTENCES`) unutgan köp qatorli maydonlarda ham; bir qatorli bayroqsiz maydonlarda (login, qidiruv) kiçik.
- Belgilar sahifasida (`?123`) belgi yozilib, probel yoki Enter bosilsa — harflarga qaytiladi.
- Inglizçada yolğiz `i` (va `i'm`, `i'll`, `i've`, `i'd`) avtomatik tuzatişda `I` bölib qöyiladi.
- Hammasi sozlamalarning «Yoziş» bölimida öçiriladi. Mantiq `Spacing.kt` da, testlari `SpacingTest.kt` da.

## Bufer (nusxalar tarixi)

Nusxa olingan har bir matn telefonda saqlanadi (`files/clipboard.txt`): eng yangisi tepada,
eskilari qadar turadi (qadalmaganlardan oxirgi 100 tasi, qadalganlari çeksiz). Tahmin qatoridagi 📋
tugmasi panelni oçadi: bosiş — yoziladi, ☆ — qadab qöyiş, ✕ — öçiriş, «Tozalaş» — qadalmaganlarni
öçiriş. Yangi nusxa 15 daqiqa davomida maydonga yozişdan oldin qatorda taklif qilinadi.

Maxfiylik qoidalari:

- Qadalmagan nusxalar muddatdan keyin o'zi öçadi: sozlamalarning «Bufer» bölimida 1, 6, 12 yoki 24 soat
  (standart — 24 soat). Qadalganlarga muddat qö'llanmaydi. Eskilari bufer oçilganda, yangi nusxada va
  fayl öqilganda süpiriladi.
- Parol menejerlari `IS_SENSITIVE` deb belgilagan nusxalar saqlanmaydi.
- Yolg'iz turgan 4–8 xonali kod («482913», «482 913») va Luhn tekşiruvidan ötgan 13–19 xonali karta
  raqami buferga umuman qö'şilmaydi; fayldagi eskilari ham süpiriladi. Matn içidagi kod («Kod: 482913»)
  ushlanmaydi. Mantiq `ClipGuard.kt` da, testlari `ClipboardPrivacyTest.kt` da.
- Parol va PIN (raqamli parol) maydonlarida bufer taklif qilinmaydi (`FieldKind.isPasswordType`).

## Yozuv almaştiriş va tarjima

Klaviaturaning özi internetga ulanmaydi (INTERNET ruxsati yöq). Tahmin qatoridagi «A文» tugmasi klaviatura
içida bir qator oçadi: tugmalar ilovaga emas, şu qatorga yozadi; 📋 buferdagi matnni kursor joyiga qöyadi;
➤ bosilsa natija darhol yozilayotgan maydonga yoziladi (belgilangan matn bölsa — uning örniga), «qaytariş»
xabari bosilsa olib taşlanadi. Maqsad [UZ ⇄ …] bosib tanlanadi:

- **Özbek / Ўзбек — oflayn yozuv almaştiriş.** Kirill → yangi alifbo, eski imlo (`oʼ gʼ sh ch`) → yangi
  alifbo, yangi alifbo yoki eski imlo → kirill. Lotin matnda `ö ğ ş ç` bölmasa, u eski imlo deb olinadi.
  Hammasi telefonning özida (`UzScript.kt`).
- **Tarjimon ↗ — haqiqiy tarjima.** Matn Android'ning `PROCESS_TEXT` yöli bilan telefondagi tarjima
  ilovasiga (avvalo Google Tarjimon, keyin Yandex, DeepL) uzatiladi; ilova tarjimani qaytarsa, öşa
  maydonga qöyiladi. Qaytarmasa, tarjimani nusxalaş kifoya — bufer uni ilib oladi va qatorda taklif qiladi.

Parol maydonlarida bu qator öçiq; maxfiy deb belgilangan nusxa unga qöyilmaydi.

## Töliq ekran muharriri va hammasini öçiriş

- Yozilayotgan matn uzun bölsa (ilova maydonida 60 belgidan yoki bir neça qator), asboblar qatorida ⤢
  tugmasi çiqadi: butun matn katta oynada, kursor bilan tahrirlanadi. «✓ Tayyor» saqlaydi (maydonda faqat
  özgargan qism almaştiriladi), «Bekor» özgartirmaydi. Maydon orada özgargan bölsa ustidan yozilmaydi,
  matn buferga nusxalanadi. Parol maydonlarida öçiq.
- Öçiriş tugmasi bosib turilsa, tepasida dumaloq ⓧ çiqadi: barmoqni şunga surib qöyib yuborilsa butun matn
  öçadi; tugmaning özida qöyib yuborilsa heç narsa öçmaydi.

## Parollar ombori

Ilovada parol yozilganda qatorda 🔑 «Eslab qoliş» çiqadi: bosilsa, maydondan çiqilganda login (email / telefon /
foydalanuvçi nomi) va parol şifrlab saqlanadi, bosilmasa saqlanmaydi. Keyingi safar qatordagi 🔑 telefon qulfi
bilan tasdiqlab töldiradi. Zaif parol yozilsa yoki yangi parol maydonida kuçli parol taklif qilinadi; taklif
qilingani bosilsa, u ham saqlanadi. Boş parol bilan şifrlangan zaxira nusxa olinadi.

**Brauzerda** (va Telegram, Instagram kabi ilovalar içida oçilgan saytda) parol saqlanmaydi va özi töldirilmaydi:
Android klaviaturaga sayt manzilini aytmaydi, hamma sayt bitta ilova bölib körinadi. Avval saqlangan parolni paneldan
qölda tanlaş mumkin. Moodle kabi veb asosli ilovalarda parol odatdagidek saqlanadi.

**Avtotöldiriş xizmati** (sinov) şu çegarani yeçadi: sozlamalarda Söz tanlansa, Android unga brauzerdagi sayt manzilini
beradi. Har sayt paroli alohida saqlanadi va faqat aynan öşa saytda taklif qilinadi; `https` paroli `http` sahifada
çiqmaydi. Manzil faqat taniş, telefon bilan kelgan yoki dökondan örnatilgan brauzerdan qabul qilinadi. Android 9 dan işlaydi.
Chrome'da sinalgan; Yandex Brauzerda işlamadi.

**Saqlangan parollar** sahifasi (sozlamalar → Parollar) har safar telefon qulfi bilan oçiladi. Unda parolni köriş
(30 soniyadan keyin özi yaşirinadi), nusxalaş (bufer tarixiga yozilmaydi) va öçiriş mumkin; zaif va bir neça joyda
takrorlangan parollar belgilanadi. Sahifadan ekran rasmi olinmaydi.

**Boşqa menejerdan köçiriş** (sozlamalar → Parollar): Yandex Brauzer yoki Chrome'dan çiqarilgan parolli arxiv (zip) yoki
jadval (csv) öqiladi. Arxiv telefonning xotirasida oçiladi, oçiq nusxasi diskka yozilmaydi. Söz'da özingiz saqlagan parol
fayldagisi bilan almaştirilmaydi. Köçirgaç eksport faylini öçiring.

Ombor oçilmay qolsa (masalan, ekran qulfi olib taşlangan bölsa), «Zaxiradan tiklaş» yangi ombor oçib, zaxiradagi
parollarni tiklaydi; eski fayl çetga olib qöyiladi.

Ombor: AndroidKeyStore'dagi RSA-2048 (maxfiy kalit faqat telefon qulfi tasdiqlangandan keyin 5 daqiqa
işlaydi) + AES-256-GCM. Qulfli paytda yangi parol oçiq kalit bilan şifrlab qöyiladi. «Bu ilovada parol
bormi» körsatkiçi ham HMAC bilan: ilova nomi ham, parol ham oçiq yozilmaydi. Ekran öçganda yoki
15 daqiqadan keyin ombor yana qulflanadi; ombor oçiq paytda klaviatura oynasi ekran rasmidan yaşiriladi.

## Emoji

`androidx.emoji2:emoji2-emojipicker` (rasmiy, Apache 2.0): toifalar, sönggilar, teri ranglari.
Rasmlar telefonning özidagi emoji şrifti bilan çiziladi. Emoji Unicode belgisi sifatida kiritiladi,
şuning uçun Telegram'da çatda körinişi Telegram'ning özi tanlagan emoji töplamiga boğliq.

## Ovozli kiritiş

Release'da ikki APK bor: `Soz-ovozli-….apk` (model içida, özi örnatiladi) va kiçik `Soz-….apk`.
Kiçik variantda sozlamalardagi «Ovozli kiritiş» bölimida `soz-ovoz-model.zip` faylini bir marta tanlang; qatorda
mikrofon tugmasi paydo böladi. Bosib gapiring, yana bosing: matn yangi alifboda (kirill klaviaturasida
kirillda) yoziladi. Ovoz telefonning özida matnga aylantiriladi va saqlanmaydi. Model faqat kerak
payti xotiraga yuklanadi va bir daqiqa işlatilmasa böşatiladi.

Uçinçi tomon qismlari öz litsenziyasida; repodagi Hippocratic License va qöşimça şartlar ularga
taalluqli emas:

- **Ovoz STT v1 220M** ([ali10x/ovoz-stt-v1-220m](https://huggingface.co/ali10x/ovoz-stt-v1-220m)),
  [OvozAI](https://ovozai.uz/en), Apache-2.0. Asos model: GigaAM Multilingual, MIT, © 2024 GigaChat Team.
  Model özgartirilmagan; `Soz-ovozli` APK'si içida keladi.
- **ONNX Runtime**, MIT, © Microsoft Corporation.

## Maxfiylik va xavfsizlik

- `AndroidManifest.xml`'da **INTERNET ruxsati yöq**. Ruxsatlar: `USE_BIOMETRIC` (parollar omborini
  barmoq izi yoki PIN bilan oçiş; foydalanuvçidan söralmaydi) va `RECORD_AUDIO` (faqat ovozli kiritiş;
  birinçi işlatişda söraladi). Tayyor APK'da yana androidx qöşadigan içki
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` çiqadi: u ilovaning özi uçun va tarmoqqa aloqasi yöq.
  CI har yiğişda `aapt2 dump permissions` bilan tekşiradi va boşqa ruxsat çiqsa töxtaydi; manbada tarmoq
  API'si (`java.net`, `HttpURLConnection`, `WebView` va h.k.) paydo bölsa ham töxtaydi.
- `allowBackup=false`; sozlamalar faqat ilovaning özida (SharedPreferences).

## Qurişi

Kompyuterga heç nima örnatilmaydi: GitHub Actions (`.github/workflows/build.yml`) testlarni işlatadi,
imzolangan APK yiğadi va artefakt sifatida beradi. Imzo kaliti repoda emas, GitHub sirlarida
(`KEYSTORE_B64`, `KEYSTORE_PASSWORD`); nusxasi kompyuterda `klaviatura-kalit` papkasida.

## Ilhom manbasi

Söz [UzNewAlphabet (UzAlphabet)](https://github.com/Yagafarov/UzNewAlphabet) loyihasidan ilhomlangan: bu Windows uçun kiçik dastur bölib, `o'`, `g'`, `sh`, `ch` ni `ö`, `ğ`, `ş`, `ç` ga almaştiradi. Muallif uni biroz amalda qöllab körgaç, yangi alifboni Android'da ham şunday qulay yozişni istadi va özining klaviaturasini işlab çiqdi. Söz Android uçun alohida yozilgan, tizim klaviaturasi bölgan dastur.

## Bosqiçlar

1. Asos: 4 maket, belgilar, emoji, tema, sozlamalar ✔ (şu versiya)
2. Tahmin: oflayn luğat, keyingi söz, shaxsiy örganiş (faqat qurilmada)
3. Sayqal: söz tuzatiş ✔, qöş probel → nuqta ✔, tinişdan keyin probel ✔, vaqtinçalik buferlar ✔

## Litsenziya

Bu loyiha **Hippocratic License 3.0** (Copyleft va Military Activities modullari) hamda muallifning qöşimça şartlari ostida beriladi: [`LICENSE`](LICENSE) (huquqiy kuçi inglizça matnda), özbekça tuşuntirma: [`LICENSE-uz.md`](LICENSE-uz.md).

Qisqaça: kod bepul va oçiq, lekin **qurol va mudofaa sanoatida, insonlar hayotiga xavf soluvçi tizimlarda, harom oziq-ovqat (spirtli içimlik, çöçqa, it, muşuk, eşak göşti va boşqalar) sanoatida hamda inson axloqi, ta'limi va tarbiyasiga ziyon yetkazuvçi sohalarda işlatilmaydi.** Bu litsenziya işlatiş sohasini çeklagani uçun «oçiq manba» (OSI) litsenziyasi emas.
