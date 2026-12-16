# Dynamic Island for Android

**⬇️ Download:** https://github.com/mohamedsenna-dev/DynamicIsland/releases/latest

> If Google Play Protect blocks the install (it blocks sideloaded apps that use notification access/accessibility), install it through **Obtainium** or **Droid-ify / F-Droid (IzzyOnDroid repo)**, or temporarily turn off *Play Store → Play Protect → Scan apps with Play Protect*, install, then turn it back on. The app has **no internet permission** — see [PRIVACY.md](PRIVACY.md).

> **للنشر:** شوف `STORES.md` (خطوات النشر المجاني) و`make_release.bat` (نسخة نشر موقّعة بضغطة).
> **المطوّر:** محمد — مصر 🇪🇬 · رخصة MIT · `PRIVACY.md`

# الجزيرة الديناميكية (Dynamic Island) لأندرويد 15

كبسولة سوداء فوق فتحة الكاميرا بتتمدد وتتصغر بأنيميشن زنبركي (زي iPhone)، وبتعرض:

| النشاط | الكبسولة المصغّرة | المفتوحة |
|---|---|---|
| **إشعار** | أيقونة التطبيق + نقطة | أيقونة، اسم التطبيق، العنوان، النص (سطرين). ضغطة = يفتح الإشعار |
| **موسيقى** | غلاف الأغنية + موجات متحركة | العنوان، الفنان، شريط تقدّم، سابق/تشغيل/إيقاف/تالي |
| **مكالمة** | أيقونة تليفون + مؤقت المكالمة | الاسم + أزرار رد/رفض (أو إنهاء) من أزرار إشعار المكالمة نفسه |
| **شحن** | ⚡ + نسبة البطارية | (مصغّرة فقط، 3.5 ثانية) |

**الإيماءات:** ضغطة = فتح، ضغطة وهي مفتوحة = تنفيذ الإجراء، ضغطة مطوّلة = فتح/قفل، سحب لأعلى = إخفاء الإشعار، سحب لأسفل = فتح.

## التشغيل

1. افتح مجلد المشروع في **Android Studio** (Ladybug أو أحدث) واستنى الـ Gradle sync.
   - من سطر الأوامر: `./gradlew assembleDebug` (الـ wrapper جاهز، Gradle 8.9).
2. ثبّت على الجهاز وافتح التطبيق، وفعّل إذنين:
   - **العرض فوق التطبيقات**
   - **الوصول للإشعارات**
3. **مهم على أندرويد 13+ لو ثبّته كملف APK (مش من المتجر):** لو خيار الوصول للإشعارات رمادي → معلومات التطبيق ← ⋮ ← «السماح بالإعدادات المقيّدة»، وبعدها فعّل الإذن. وظبط البطارية على «بدون قيود» عشان النظام ميقتلش الخدمة.
4. جرّب من أزرار «تجربة» في آخر الشاشة (إشعار / موسيقى / مكالمة / شحن).

الموضع بيتحدد **تلقائيًا من فتحة الكاميرا** (`DisplayCutout`). لو جهازك مفيهوش فتحة أو الموضع مش مظبوط، أوقف «الاكتشاف التلقائي» وظبط الإزاحة/الحجم بالسلايدرز (بيتطبّق لايف).

## البنية

```
app/src/main/java/com/mohamed/dynamicisland/
├── IslandService.kt          NotificationListenerService: يستضيف الـ overlay، يقرا الإشعارات/المكالمات،
│                             يراقب MediaSession، مستقبل الشحن، يحسب الموضع من فتحة الكاميرا
├── IslandController.kt       المخّ: أولويات (مكالمة > إشعار/شحن > ميديا)، المؤقتات، الإيماءات
├── IslandModel.kt            Island.Notification / Call / Media / Charging
├── IslandUI.kt               واجهة Compose: الأنيميشن، المحتوى المصغّر والمفتوح، الأيقونات
├── OverlayLifecycleOwner.kt  LifecycleOwner يدوي عشان Compose يشتغل داخل Service
├── IslandSettings.kt         الإعدادات (Compose state + SharedPreferences)
└── MainActivity.kt           شاشة الإعداد: الأذونات، المزايا، الموضع، التجربة
```

## ملاحظات أندرويد 15 (API 35)

- `targetSdk = 35` و `minSdk = 35`. لو عايز تدعم إصدارات أقدم (لحد 31 كحد أدنى): خفّض `minSdk` واحمِ كام استدعاء بـ `Build.VERSION.SDK_INT`: `setPendingIntentBackgroundActivityStartMode` (34)، و`getParcelable(key, Class)` و`registerReceiver(..., flags)` (33).
- **فتح التطبيقات من الإشعار:** أندرويد 14+ بيمنع `PendingIntent` يفتح Activity من الخلفية إلا لو المُرسِل وافق، فـ `IslandController.fire()` بتستخدم `MODE_BACKGROUND_ACTIVITY_START_ALLOWED`.
- **إشعارات الـ OTP:** أندرويد 15 بيخفي محتوى إشعارات أكواد التحقق عن تطبيقات الاستماع للإشعارات، فهتظهر في الجزيرة بدون الكود.
- النافذة = حجم الجزيرة بالظبط (بتتغير مع الأنيميشن)، فاللمس برّاها بيوصل للتطبيق اللي تحتها.
- الجزيرة بتختفي في الوضع الأفقي، ومبتظهرش فوق شاشة القفل (قيد من نظام `TYPE_APPLICATION_OVERLAY`).
- `QUERY_ALL_PACKAGES` مستخدمة عشان أيقونة/اسم التطبيق صاحب الإشعار — ده كويس لتطبيق شخصي بس مرفوض في Google Play.

## أفكار للتطوير

- قائمة تطبيقات مستثناة (blocklist) من الإشعارات.
- تأثير توهّج (glow) بلون غلاف الأغنية، وإيماءة سحب للتنقل بين نشاطين في نفس الوقت (زي iPhone).
- مؤقت / ستوب ووتش / توجيه خرائط كأنشطة إضافية (live activities) من خلال نوع `Island` جديد.
