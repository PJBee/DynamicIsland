# نشر التطبيق مجانًا (من غير جوجل بلاي)

## 1) قبل أول نشر
1. **بياناتك:** افتح `app/src/main/java/com/mohamed/dynamicisland/DevInfo.kt` وحط روابطك (إيميل، GitHub، تيليجرام…). أي رابط هتسيبه فاضي مش هيظهر.
   الاسم موجود في `strings.xml` تحت اسم `dev_name` (بالعربي والإنجليزي). لو عايز اسمك الكامل غيّره هناك.
2. **نسخة النشر:** شغّل `make_release.bat`.
   - أول مرة بس هيسألك على اسمك وباسورد، ويعمل مفتاح توقيع `release.jks`.
   - **خد نسخة احتياطية من `release.jks` و`keystore.properties` وحطهم في مكان آمن (فلاشة / Google Drive).** لو ضاعوا، مش هتقدر تنزّل تحديثات لنفس التطبيق أبدًا.
   - الملف النهائي هيطلع في `release\DynamicIsland-1.0.0.apk`.
3. **جرّب نسخة النشر على موبايلك** قبل ما ترفعها. النسخة دي بتتصغّر بـ R8، فلازم تتأكد إن كل حاجة شغالة.
4. **صور الشاشة:** صوّر 4–6 صور للتطبيق والجزيرة شغالة، وحطهم في:
   `fastlane/metadata/android/en-US/images/phoneScreenshots/` و`fastlane/metadata/android/ar/images/phoneScreenshots/`
   بأسماء `1.png`, `2.png`, …
   (الأيقونة وصورة البانر جاهزين في نفس الفولدر.)

## 2) GitHub (القاعدة لكل الباقي)
1. اعمل حساب على github.com، واعمل repository **عام (Public)** اسمه `DynamicIsland`.
2. ارفع الكود. ملف `.gitignore` معمول بحيث المفتاح والباسورد **مش** بيترفعوا.
3. من **Releases ← Draft a new release**: اعمل tag اسمه `v1.0.0` وارفع ملف الـ APK.
4. حط رابط صفحة الـ Releases في `DevInfo.DOWNLOAD_URL` و`DevInfo.GITHUB`.

كده أي حد يقدر ينزّل التطبيق، وكمان يقدر يتابع تحديثاتك بتطبيق **Obtainium**.

## 3) IzzyOnDroid (الأسرع — بيظهر جوه تطبيقات F-Droid و Droid-ify و Neo Store)
**المطلوب** (المشروع مجهّز لكل ده):
- الكود متاح، والـ APK مرفوع في GitHub Releases.
- بيانات المتجر بصيغة Fastlane داخل الـ repo (فولدر `fastlane/`).
- حجم الـ APK في حدود 30MB تقريبًا (R8 شغال عشان كده).
- مفيش «dependency info block» في الـ APK (اتقفل في `build.gradle.kts`).

**الخطوات:** افتح **codeberg.org/IzzyOnDroid/repodata** ← Issues ← New issue ← اختار قالب **App Request**، واملاه (رابط الـ repo، الرخصة MIT، التصنيف). وعلّم إنك المطوّر.

## 4) F-Droid الرسمي (أبطأ بس أكبر جمهور مفتوح المصدر)
F-Droid بيبني التطبيق بنفسه من الكود. التطبيق كله مكتبات AndroidX مفتوحة المصدر، فمفيش مشكلة.
افتح طلب على **gitlab.com/fdroid/rfp** (Request For Packaging)، أو اعمل Merge Request على `fdroiddata`. المراجعة بتاخد وقت.

## 5) متاجر تانية
- **Samsung Galaxy Store:** مفيش رسوم، بس محتاج «Commercial seller status»، وغالبًا هيطلبوا تسجيل تجاري (رقم DUNS) حتى للأفراد. صعب كفرد.
- **Amazon Appstore:** اتقفل على موبايلات أندرويد من أغسطس 2025، فمش خيار.
- **APKPure / Uptodown / Huawei AppGallery:** فيهم رفع للمطورين. شوف شروطهم الحالية من صفحة المطورين بتاع كل واحد.

## 6) سياسة الخصوصية
موجودة في `PRIVACY.md` (عربي وإنجليزي). أي متجر يطلب رابط سياسة خصوصية، اديله رابط الملف ده على GitHub.

## ملاحظة مهمة: أندرويد 15 بس
`minSdk = 35`، يعني التطبيق شغال على أندرويد 15 وأحدث بس، وده بيقلل عدد اللي يقدروا ينزّلوه. لو عايز يوصل لأندرويد 12 وأحدث، اطلبها وأنا أعدّل الكود.

## تحديث جديد
زوّد `versionCode` (رقم صحيح +1) و`versionName` في `app/build.gradle.kts`، واكتب التغييرات في `fastlane/metadata/android/*/changelogs/<versionCode>.txt`، وبعدين شغّل `make_release.bat` وارفع Release جديد.
