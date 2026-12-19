package com.mohamed.dynamicisland

import android.app.PendingIntent
import android.app.RemoteInput
import android.media.session.MediaController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

enum class ActionStyle { Positive, Negative, Neutral }

class IslandAction(
    val label: String,
    val intent: PendingIntent?,
    val style: ActionStyle,
    /** لو الزر ده "رد" (RemoteInput) بنفتح خانة كتابة جوه الجزيرة. */
    val remoteInputs: List<RemoteInput> = emptyList(),
) {
    val isReply: Boolean get() = remoteInputs.isNotEmpty()
}

enum class RingerMode { Normal, Vibrate, Silent }

/** تطبيق عنده حاجات مش مقروءة. */
class UnreadApp(
    val pkg: String,
    val appName: String,
    val icon: ImageBitmap?,
    val count: Int,
    val missedCall: Boolean,
    /** آخر رسالة: "الاسم: النص". */
    val preview: String,
    val open: PendingIntent?,
    /** بصمة كل إشعار (key@postTime) عشان «إخفاء» ميخفيش الرسائل الجديدة اللي بتيجي بعدها. */
    val ids: Set<String>,
)
enum class BtKind { Headphones, Watch, Other }

/** كل "نشاط" ممكن يظهر في الجزيرة. */
sealed interface Island {
    val key: String

    /** الـ PendingIntent اللي يتنفّذ لما تضغط على الجزيرة وهي مفتوحة. */
    val open: PendingIntent?

    /** هل ليه شكل مفتوح (expanded)؟ التنبيهات السريعة (شحن/بلوتوث/صامت...) مصغّرة بس. */
    val expandable: Boolean get() = true

    class Notification(
        override val key: String,
        val appName: String,
        val title: String,
        val text: String,
        val appIcon: ImageBitmap?,
        val largeIcon: ImageBitmap?,
        override val open: PendingIntent?,
        val actions: List<IslandAction> = emptyList(),
    ) : Island

    class Call(
        override val key: String,
        val name: String,
        val status: String,
        val avatar: ImageBitmap?,
        val incoming: Boolean,
        /** وقت بداية المكالمة (System.currentTimeMillis) أو 0 لو غير معروف. */
        val startedAt: Long,
        val actions: List<IslandAction>,
        override val open: PendingIntent?,
    ) : Island

    class Media(
        override val key: String,
        val title: String,
        val artist: String,
        val art: ImageBitmap?,
        /** لون مستخرج من غلاف الأغنية. */
        val accent: Color,
        val playing: Boolean,
        val position: Long,
        /** SystemClock.elapsedRealtime وقت آخر تحديث للـ position. */
        val updateTime: Long,
        val speed: Float,
        val duration: Long,
        val transport: MediaController.TransportControls?,
        override val open: PendingIntent?,
    ) : Island

    class Timer(
        override val key: String,
        val title: String,
        val appIcon: ImageBitmap?,
        /** قيمة `when` بتاعة الإشعار (System.currentTimeMillis). */
        val base: Long,
        val countDown: Boolean,
        /** نص ثابت لما المؤقت يكون واقف مؤقتًا. */
        val staticText: String?,
        override val open: PendingIntent?,
    ) : Island

    class Progress(
        override val key: String,
        val title: String,
        val appIcon: ImageBitmap?,
        val progress: Int,
        val max: Int,
        val indeterminate: Boolean,
        override val open: PendingIntent?,
    ) : Island {
        val fraction: Float get() = if (max > 0) (progress.toFloat() / max).coerceIn(0f, 1f) else 0f
    }

    class Navigation(
        override val key: String,
        val title: String,
        val text: String,
        val icon: ImageBitmap?,
        val appIcon: ImageBitmap?,
        override val open: PendingIntent?,
    ) : Island

    class Torch(val cameraId: String) : Island {
        override val key: String = "torch"
        override val open: PendingIntent? = null
    }

    class Privacy(val camera: Boolean, val mic: Boolean) : Island {
        override val key: String = "privacy"
        override val open: PendingIntent? = null
        override val expandable: Boolean get() = false
    }

    /** شحن: توصيل / فصل / اكتمال. */
    class Charging(val level: Int, val plugged: Boolean = true, val full: Boolean = false) : Island {
        override val key: String = "charging"
        override val open: PendingIntent? = null
        override val expandable: Boolean get() = false
    }

    class LowBattery(val level: Int) : Island {
        override val key: String = "low-battery"
        override val open: PendingIntent? = null
        override val expandable: Boolean get() = false
    }

    class Bluetooth(
        val address: String,
        val name: String,
        val connected: Boolean,
        val battery: Int?,
        val kind: BtKind,
    ) : Island {
        override val key: String = "bt-$address"
        override val open: PendingIntent? = null
        override val expandable: Boolean get() = false
    }

    class Ringer(val mode: RingerMode) : Island {
        override val key: String = "ringer"
        override val open: PendingIntent? = null
        override val expandable: Boolean get() = false
    }

    /** إشعارات مش مقروءة (رسائل/إيميل) ومكالمات فائتة — بتفضل ظاهرة لحد ما تتقرا. */
    class Unread(val apps: List<UnreadApp>) : Island {
        override val key: String = "unread"
        override val open: PendingIntent? = null
        val total: Int get() = apps.sumOf { it.count }
        val missedCalls: Int get() = apps.filter { it.missedCall }.sumOf { it.count }
    }

    class Unlock : Island {
        override val key: String = "unlock"
        override val open: PendingIntent? = null
        override val expandable: Boolean get() = false
    }
}
