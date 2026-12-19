package com.mohamed.dynamicisland

import android.app.ActivityOptions
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * "مخّ" الجزيرة: بيحدد إيه اللي يتعرض دلوقتي (أولويات) ومتى يتفتح/يتقفل.
 * كل الحالات Compose state فالواجهة بتتحدّث لوحدها. لازم يُستخدم من الـ main thread.
 *
 * الأولوية:
 * مكالمة واردة > تنبيه مؤقت (إشعار/شحن/بلوتوث...) > مكالمة جارية > ملاحة > مؤقت
 * > موسيقى شغالة > تحميل > كشاف > موسيقى واقفة > مؤشر كاميرا/مايك
 */
class IslandController(
    private val ctx: Context,
    private val scope: CoroutineScope,
) {
    var media by mutableStateOf<Island.Media?>(null)
        private set
    var call by mutableStateOf<Island.Call?>(null)
        private set
    var transient by mutableStateOf<Island?>(null)
        private set
    var expanded by mutableStateOf(false)
        private set

    /** أنشطة مستمرة: مؤقت، تحميل، ملاحة، كشاف، مؤشر الخصوصية. */
    var ongoing by mutableStateOf<Map<String, Island>>(emptyMap())
        private set

    /** الإشعار اللي المستخدم بيكتب رد عليه دلوقتي (النافذة لازم تبقى قابلة للتركيز عشان الكيبورد). */
    var replyTo by mutableStateOf<IslandAction?>(null)
        private set
    val replying: Boolean get() = replyTo != null

    /** الرسائل غير المقروءة والمكالمات الفائتة (أقل أولوية: بتظهر لما مفيش حاجة تانية). */
    var unread by mutableStateOf<Island.Unread?>(null)
        private set

    /** اللي المستخدم أخفاه من الجزيرة بس (الإشعار نفسه فاضل في الستارة). */
    private val hiddenUnread = mutableSetOf<String>()

    val shown: Island?
        get() {
            val c = call
            if (c != null && c.incoming) return c
            transient?.let { return it }
            if (c != null) return c
            val o = ongoing
            o.values.firstOrNull { it is Island.Navigation }?.let { return it }
            o.values.firstOrNull { it is Island.Timer }?.let { return it }
            media?.takeIf { it.playing }?.let { return it }
            o.values.firstOrNull { it is Island.Progress }?.let { return it }
            o.values.firstOrNull { it is Island.Torch }?.let { return it }
            media?.let { return it }
            o.values.firstOrNull { it is Island.Privacy }?.let { return it }
            return unread
        }

    private var transientJob: Job? = null
    private var mediaHideJob: Job? = null
    private var peekJob: Job? = null

    private fun collapseIfNothing() {
        val s = shown
        if (s == null || !s.expandable) expanded = false
    }

    // ---------------------------------------------------------------- media

    fun updateMedia(m: Island.Media?) {
        val old = media
        mediaHideJob?.cancel()
        media = m
        if (m == null) {
            collapseIfNothing()
            return
        }
        if (!m.playing) {
            // لو الموسيقى واقفة أكتر من 10 ثواني نخفي الجزيرة
            mediaHideJob = scope.launch {
                delay(10_000)
                media = null
                collapseIfNothing()
            }
        } else if (old != null && old.key == m.key && old.title != m.title && shown === m) {
            peek(3_500) // تغيّرت الأغنية: افتح الجزيرة لحظة
        }
    }

    fun togglePlay() {
        val m = media ?: return
        if (m.playing) m.transport?.pause() else m.transport?.play()
    }

    fun seek(m: Island.Media, fraction: Float) {
        if (m.duration <= 0L) return
        m.transport?.seekTo((fraction.coerceIn(0f, 1f) * m.duration).toLong())
    }

    private fun peek(ms: Long) {
        peekJob?.cancel()
        expanded = true
        peekJob = scope.launch {
            delay(ms)
            if (shown is Island.Media) expanded = false
        }
    }

    // --------------------------------------------------------------- unread

    fun updateUnread(u: Island.Unread?) {
        if (u == null) {
            hiddenUnread.clear()
            unread = null
            collapseIfNothing()
            return
        }
        // ننسى المخفي اللي اتشال من الستارة
        val live = u.apps.flatMap { it.ids }.toSet()
        hiddenUnread.retainAll(live)
        val visible = u.apps.filter { app -> !hiddenUnread.containsAll(app.ids) }
        unread = if (visible.isEmpty()) null else Island.Unread(visible)
        collapseIfNothing()
    }

    /** فتح التطبيق (المحادثة) من قائمة غير المقروء. */
    fun openUnread(app: UnreadApp) {
        fire(app.open)
        collapse()
    }

    /** إخفاء الكل من الجزيرة لحد ما يوصل جديد. */
    fun hideUnread() {
        unread?.apps?.forEach { hiddenUnread.addAll(it.ids) }
        unread = null
        expanded = false
    }

    // ----------------------------------------------------------------- call

    fun updateCall(c: Island.Call?) {
        val wasIncoming = call?.incoming == true
        call = c
        when {
            c == null -> if (transient == null) collapseIfNothing()
            c.incoming -> expanded = true
            wasIncoming -> expanded = false // اتردّ على المكالمة: قفّل
        }
    }

    // -------------------------------------------------------------- ongoing

    fun putOngoing(item: Island) {
        ongoing = ongoing + (item.key to item)
    }

    fun removeOngoing(key: String) {
        if (!ongoing.containsKey(key)) return
        ongoing = ongoing - key
        collapseIfNothing()
    }

    fun torchOff(t: Island.Torch) {
        runCatching { ctx.getSystemService(CameraManager::class.java).setTorchMode(t.cameraId, false) }
            .onFailure { removeOngoing(t.key) }
        expanded = false
    }

    // ------------------------------------------------------------ transient

    fun postTransient(item: Island, ms: Long, expand: Boolean) {
        if (replying) return // المستخدم بيكتب رد: متقاطعوش
        peekJob?.cancel()
        transient = item
        expanded = expand && item.expandable
        arm(ms)
    }

    private fun arm(ms: Long) {
        transientJob?.cancel()
        transientJob = scope.launch {
            delay(ms)
            transient = null
            collapseIfNothing()
        }
    }

    fun removeTransient(key: String) {
        if (replying) return
        if (transient?.key == key) {
            transientJob?.cancel()
            transient = null
            collapseIfNothing()
        }
    }

    // ---------------------------------------------------------------- reply

    fun startReply(a: IslandAction) {
        transientJob?.cancel()
        replyTo = a
        expanded = true
    }

    fun cancelReply() {
        if (replyTo == null) return
        replyTo = null
        if (transient != null) arm(4_000)
    }

    fun sendReply(text: String) {
        val a = replyTo ?: return
        runCatching {
            val inputs = a.remoteInputs.toTypedArray()
            val fill = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            val results = Bundle()
            inputs.forEach { results.putCharSequence(it.resultKey, text) }
            RemoteInput.addResultsToIntent(inputs, fill, results)
            a.intent?.send(ctx, 0, fill, null, null, null, bgOptions())
        }
        replyTo = null
        dismiss()
    }

    // ------------------------------------------------------------- gestures

    fun expand() {
        val s = shown ?: return
        if (!s.expandable) return
        expanded = true
        if (transient != null && !replying) arm(6_000)
    }

    fun collapse() {
        cancelReply()
        expanded = false
    }

    fun toggle() = if (expanded) collapse() else expand()

    /** سحب لأعلى: اقفل، ولو إشعار مؤقت شيله. */
    fun dismiss() {
        replyTo = null
        if (transient != null) {
            transientJob?.cancel()
            transient = null
        }
        expanded = false
    }

    /**
     * ضغطة:
     * - على الموسيقى وهي مصغّرة → تشغيل/إيقاف (لو مفعّل في الإعدادات)
     * - مقفولة → افتحها
     * - مفتوحة → نفّذ الـ open intent
     */
    fun onTap() {
        val s = shown ?: return
        if (!expanded) {
            if (s is Island.Media && IslandSettings.tapToggleMedia) {
                togglePlay()
                return
            }
            if (!s.expandable) {
                dismiss()
                return
            }
            expand()
            return
        }
        if (replying) return
        fire(s.open)
        if (s is Island.Notification) dismiss() else collapse()
    }

    /** ضغطة طويلة: لو مقفولة افتحها، لو مفتوحة اقفلها. */
    fun onLongPress() = toggle()

    private fun bgOptions(): Bundle? =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
        } else {
            null // قبل أندرويد 14 مفيش القيد ده
        }

    /**
     * أندرويد 14+ بيمنع PendingIntent يفتح Activity من الخلفية إلا لو المُرسِل (إحنا) وافق صراحة.
     * إحنا عندنا نافذة overlay ظاهرة فالسماح هنا شغّال.
     */
    fun fire(pi: PendingIntent?) {
        if (pi == null) return
        runCatching { pi.send(ctx, 0, null, null, null, null, bgOptions()) }
    }

    /** زر إشعار عادي (مش رد): نفّذه واقفل. */
    fun runAction(a: IslandAction) {
        if (a.isReply) {
            startReply(a)
            return
        }
        fire(a.intent)
        dismiss()
    }

    // ----------------------------------------------------------------- demo

    fun demoNotification() {
        postTransient(
            Island.Notification(
                key = "demo-notif",
                appName = ctx.getString(R.string.demo_app),
                title = ctx.getString(R.string.demo_title),
                text = ctx.getString(R.string.demo_text),
                appIcon = null,
                largeIcon = null,
                open = null,
                actions = listOf(
                    IslandAction(ctx.getString(R.string.demo_action_read), null, ActionStyle.Neutral),
                ),
            ),
            ms = IslandSettings.notifSeconds * 1000L,
            expand = true,
        )
    }

    fun demoCharging() {
        postTransient(Island.Charging(87), ms = 3_500, expand = false)
    }

    fun demoMedia() {
        updateMedia(
            Island.Media(
                key = "demo-media",
                title = ctx.getString(R.string.demo_song),
                artist = ctx.getString(R.string.demo_artist),
                art = null,
                accent = Color(0xFFB388FF),
                playing = true,
                position = 42_000,
                updateTime = SystemClock.elapsedRealtime(),
                speed = 1f,
                duration = 215_000,
                transport = null,
                open = null,
            ),
        )
        scope.launch {
            delay(15_000)
            if (media?.key == "demo-media") updateMedia(null)
        }
    }

    fun demoCall() {
        updateCall(
            Island.Call(
                key = "demo-call",
                name = ctx.getString(R.string.demo_caller),
                status = ctx.getString(R.string.demo_call_status),
                avatar = null,
                incoming = true,
                startedAt = 0L,
                actions = listOf(
                    IslandAction(ctx.getString(R.string.call_decline), null, ActionStyle.Negative),
                    IslandAction(ctx.getString(R.string.call_answer), null, ActionStyle.Positive),
                ),
                open = null,
            ),
        )
        scope.launch {
            delay(8_000)
            if (call?.key == "demo-call") updateCall(null)
        }
    }

    private fun demoOngoing(item: Island) {
        putOngoing(item)
        scope.launch {
            delay(15_000)
            if (ongoing[item.key] === item) removeOngoing(item.key)
        }
    }

    fun demoTimer() = demoOngoing(
        Island.Timer("demo-timer", ctx.getString(R.string.demo_timer), null, System.currentTimeMillis() + 5 * 60_000, true, null, null),
    )

    fun demoProgress() = demoOngoing(
        Island.Progress("demo-progress", "project-final.zip", null, 62, 100, false, null),
    )

    fun demoNav() = demoOngoing(
        Island.Navigation("demo-nav", "200 m", ctx.getString(R.string.demo_nav_text), null, null, null),
    )

    fun demoBluetooth() {
        postTransient(Island.Bluetooth("demo", "AirPods Pro", true, 87, BtKind.Headphones), 3_000, false)
    }

    fun demoSilent() {
        postTransient(Island.Ringer(RingerMode.Silent), 2_000, false)
    }
}
