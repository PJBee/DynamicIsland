# Privacy Policy — Dynamic Island

_Last updated: December 17, 2026_

**Developer:** Mohamed (Egypt)

## Summary
Dynamic Island does **not** collect, store, share or sell any personal data. The app has **no internet permission**, so it is technically unable to send data anywhere. There are no ads, analytics or trackers.

## What the app accesses, and why
| Permission | Why | Leaves the device? |
|---|---|---|
| Notification access | Reads music sessions, calls, timers, downloads, navigation and notifications **only to display them in the island**. | No |
| Accessibility service | Used **only** to draw the island window above the status bar and notification shade (`TYPE_ACCESSIBILITY_OVERLAY`). It does **not** read screen content or keystrokes (`canRetrieveWindowContent=false`). | No |
| Display over other apps | Fallback drawing of the island when Accessibility is off. | No |
| Bluetooth (connect) | Shows the name and battery level of connected headphones/watches. | No |
| Foreground service / Run at startup | Keeps the island running in the background and after reboot. | No |
| Query installed apps | Shows the icon and name of the app that posted a notification, and lists your apps for the "Excluded apps" screen. | No |
| Audio / microphone (optional, off by default) | Only if you enable "Bars move with the real sound": reads the loudness of the sound the phone is **playing** (Android `Visualizer`) to move the music bars. Android requires the microphone permission for this, but the app does **not** record from the microphone and does not save any audio. | No |

## Data storage
Only your app settings (sizes, colors, toggles) are saved locally on your device. Uninstalling the app deletes them.

## Children
The app does not knowingly collect any data from anyone, including children.

## Contact
For questions, contact the developer via the link in the app's "About" screen.

---

# سياسة الخصوصية — الجزيرة الديناميكية

**المطوّر:** محمد (مصر)

التطبيق **مش بيجمع ولا بيخزّن ولا بيشارك** أي بيانات شخصية. التطبيق **مالوش إذن إنترنت** أصلًا، فمستحيل يبعت أي بيانات لأي مكان. مفيش إعلانات ولا تحليلات ولا تتبّع.

- **الوصول للإشعارات:** بيقرا الموسيقى والمكالمات والإشعارات عشان يعرضها في الجزيرة بس.
- **إمكانية الوصول:** بيستخدمها عشان يرسم الجزيرة فوق شريط الحالة بس، ومش بيقرا محتوى الشاشة ولا اللي بتكتبه.
- **العرض فوق التطبيقات:** طريقة رسم احتياطية لو إمكانية الوصول مقفولة.
- **البلوتوث:** لعرض اسم السماعة ونسبة بطاريتها.
- **الصوت/المايك (اختياري ومقفول افتراضيًا):** بس لو فعّلت «الأعمدة تتحرك مع الصوت الحقيقي»، بيقرا قوة الصوت اللي الموبايل **بيشغّله** عشان يحرّك أعمدة الموسيقى. أندرويد بيطلب إذن المايك للخاصية دي، لكن التطبيق **مش بيسجّل** من المايك ومش بيحفظ أي صوت.

الإعدادات بس هي اللي بتتحفظ على موبايلك، وبتتمسح لما تمسح التطبيق.
