package com.mohamed.dynamicisland

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.hardware.display.DisplayManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.Display
import android.view.WindowManager
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * مصدر البيانات. NotificationListenerService بيعيش طول ما الإذن مفعّل (النظام بيعيد ربطه لو اتقتل):
 *  1) قراءة الإشعارات والمكالمات والمؤقتات والتحميلات والملاحة
 *  2) مراقبة جلسات الميديا (MediaSession) — تتطلب إن الخدمة نفسها تكون Notification Listener
 *  3) أحداث النظام (SystemWatchers)
 *  4) نافذة احتياطية (تحت شريط الحالة) لو خدمة إمكانية الوصول مش مفعّلة
 */
class IslandService : NotificationListenerService() {

    companion object {
        @Volatile
        var instance: IslandService? = null

        private val NAV_APPS = setOf(
            "com.google.android.apps.maps",
            "com.google.android.apps.mapslite",
            "com.waze",
            "com.here.app.maps",
            "com.sygic.aura",
            "net.osmand",
            "net.osmand.plus",
            "app.organicmaps",
            "ru.yandex.yandexnavi",
        )
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val controller: IslandController get() = IslandHub.controller
    private lateinit var windowCtx: Context
    private lateinit var watchers: SystemWatchers

    private var connected = false
    private var watching = false
    private var settingsJob: Job? = null
    private val lastText = HashMap<String, String>()

    private var sessions: List<MediaController> = emptyList()
    private val sessionCallbacks = ArrayList<Pair<MediaController, MediaController.Callback>>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastArtSrc: Bitmap? = null
    private var lastArt: ImageBitmap? = null
    private var lastAccent: Color = Color.White

    /** غلاف الأغنية من إشعار المشغّل نفسه (احتياطي لتطبيقات مش بتحط الصورة في الـ MediaSession). */
    private val notifArt = HashMap<String, Bitmap>()
    /** صور اتحمّلت من روابط (ART_URI) — بنحمّلها في الخلفية مرة واحدة. */
    private val uriArt = HashMap<String, Bitmap>()
    private val uriLoading = HashSet<String>()

    // ------------------------------------------------------------ lifecycle

    override fun onCreate() {
        super.onCreate()
        instance = this
        IslandHub.init(this)
        watchers = SystemWatchers(this, controller)

        // نافذة overlay لازم Context من نوع Window عشان قياسات الشاشة وفتحة الكاميرا تطلع صح
        val display = getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        val dc = createDisplayContext(display)
        windowCtx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            dc.createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        } else {
            dc
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = true
        ensureAttached()
        startWatching()
        runCatching { activeNotifications }.getOrNull()?.forEach { sbn ->
            runCatching {
                if (sbn.notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
                    sbn.notification.getLargeIcon()?.loadDrawable(this)?.toBitmap(256, 256)
                        ?.let { notifArt[sbn.packageName] = it }
                } else {
                    handleOngoing(sbn)
                }
            }
        }
        refreshMedia()
        scheduleUnread()
        KeepAliveService.start(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        connected = false
        stopWatching()
        IslandHub.detachFromListener()
    }

    override fun onDestroy() {
        stopWatching()
        IslandHub.detachFromListener()
        instance = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        IslandHub.configChanged()
    }

    /** بتتنادى من الـ Activity بعد ما تمنح إذن العرض فوق التطبيقات. */
    fun ensureAttached() {
        if (!connected) return
        IslandHub.attachFromListener(this, windowCtx)
    }

    // ------------------------------------------------------------- watchers

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { list -> bindSessions(list.orEmpty()) }

    private fun startWatching() {
        if (watching) return
        watching = true

        watchers.start()

        runCatching {
            val msm = getSystemService(MediaSessionManager::class.java)
            val cn = ComponentName(this, IslandService::class.java)
            msm.addOnActiveSessionsChangedListener(sessionsListener, cn)
            bindSessions(msm.getActiveSessions(cn))
        }

        // تفعيل/إيقاف ميزة يتطبّق فورًا
        settingsJob = scope.launch {
            snapshotFlow {
                listOf(
                    IslandSettings.showMedia,
                    IslandSettings.accentFromArt,
                    IslandSettings.showPrivacy,
                    IslandSettings.realVisualizer,
                    IslandSettings.excludedApps,
                    IslandSettings.showUnread,
                )
            }.collect {
                refreshMedia()
                watchers.refresh()
                scheduleUnread()
            }
        }
    }

    private fun stopWatching() {
        if (!watching) return
        watching = false
        watchers.stop()
        runCatching {
            getSystemService(MediaSessionManager::class.java)
                .removeOnActiveSessionsChangedListener(sessionsListener)
        }
        sessionCallbacks.forEach { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
        sessionCallbacks.clear()
        sessions = emptyList()
        settingsJob?.cancel()
        controller.updateMedia(null)
        controller.updateUnread(null)
        AudioVisualizer.stop()
    }

    // ---------------------------------------------------------------- media

    private fun bindSessions(list: List<MediaController>) {
        sessionCallbacks.forEach { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
        sessionCallbacks.clear()
        sessions = list
        list.forEach { c ->
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) = refreshMedia()
                override fun onMetadataChanged(metadata: MediaMetadata?) = refreshMedia()
                override fun onSessionDestroyed() = refreshMedia()
            }
            c.registerCallback(cb, mainHandler)
            sessionCallbacks += c to cb
        }
        refreshMedia()
    }

    private fun refreshMedia() {
        if (!IslandSettings.showMedia) {
            controller.updateMedia(null)
            AudioVisualizer.stop()
            return
        }
        val allowed = sessions.filter { !IslandSettings.isExcluded(it.packageName) }
        val c = allowed.firstOrNull { isPlaying(it.playbackState) && it.metadata != null }
            ?: allowed.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED && it.metadata != null }
        AudioVisualizer.sync(this, c != null && isPlaying(c.playbackState))
        if (c == null) {
            controller.updateMedia(null)
            return
        }
        val md = c.metadata
        val ps = c.playbackState
        if (md == null) {
            controller.updateMedia(null)
            return
        }
        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        if (title.isNullOrBlank()) {
            controller.updateMedia(null)
            return
        }
        val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""

        val bmp = resolveArt(c, md)
        if (bmp !== lastArtSrc) {
            lastArtSrc = bmp
            val scaled = bmp?.let { runCatching { Bitmap.createScaledBitmap(it, 160, 160, true) }.getOrNull() }
            lastArt = scaled?.asImageBitmap()
            lastAccent = scaled?.let { accentOf(it) } ?: Color.White
        }

        controller.updateMedia(
            Island.Media(
                key = c.packageName,
                title = title,
                artist = artist,
                art = lastArt,
                accent = if (IslandSettings.accentFromArt) lastAccent else Color(0xFF30D158),
                playing = isPlaying(ps),
                position = (ps?.position ?: 0L).coerceAtLeast(0L),
                updateTime = ps?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
                speed = ps?.playbackSpeed ?: 1f,
                duration = md.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L),
                transport = c.transportControls,
                open = c.sessionActivity,
            ),
        )
    }

    private fun isPlaying(ps: PlaybackState?): Boolean {
        val st = ps?.state ?: return false
        return st == PlaybackState.STATE_PLAYING ||
            st == PlaybackState.STATE_BUFFERING ||
            st == PlaybackState.STATE_CONNECTING
    }

    /**
     * غلاف الأغنية بالترتيب:
     * 1) صورة جوه الـ MediaSession  2) رابط صورة (content/file)  3) الصورة الكبيرة في إشعار المشغّل
     */
    private fun resolveArt(c: MediaController, md: MediaMetadata): Bitmap? {
        md.getBitmap(MediaMetadata.METADATA_KEY_ART)?.let { return it }
        md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)?.let { return it }
        md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)?.let { return it }
        val uri = md.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
        if (!uri.isNullOrBlank()) {
            uriArt[uri]?.let { return it }
            loadUriArt(uri)
        }
        return notifArt[c.packageName]
    }

    private fun loadUriArt(uri: String) {
        val u = runCatching { Uri.parse(uri) }.getOrNull() ?: return
        if (u.scheme !in setOf("content", "file", "android.resource")) return
        if (!uriLoading.add(uri)) return
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, u)) { d, info, _ ->
                        val side = maxOf(info.size.width, info.size.height)
                        if (side > 512) {
                            val f = 512f / side
                            d.setTargetSize((info.size.width * f).toInt().coerceAtLeast(1), (info.size.height * f).toInt().coerceAtLeast(1))
                        }
                        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                }.getOrNull()
            }
            uriLoading.remove(uri)
            if (bmp != null) {
                if (uriArt.size > 20) uriArt.clear()
                uriArt[uri] = bmp
                refreshMedia()
            }
        }
    }

    /** لون حيوي من الغلاف، ولو غامق أوي نفتّحه عشان يبان على الأسود. */
    private fun accentOf(bmp: Bitmap): Color = runCatching {
        val p = Palette.from(bmp).maximumColorCount(16).generate()
        var c = p.vibrantSwatch?.rgb
            ?: p.lightVibrantSwatch?.rgb
            ?: p.dominantSwatch?.rgb
            ?: android.graphics.Color.WHITE
        if (ColorUtils.calculateLuminance(c) < 0.25) c = ColorUtils.blendARGB(c, android.graphics.Color.WHITE, 0.45f)
        Color(c)
    }.getOrDefault(Color.White)

    // -------------------------------------------------------- notifications

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        runCatching { handlePosted(sbn) }
        scheduleUnread()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        scheduleUnread()
        lastText.remove(sbn.key)
        if (controller.call?.key == sbn.key) controller.updateCall(null)
        controller.removeOngoing(sbn.key)
        controller.removeTransient(sbn.key)
    }

    /** مؤقت / تحميل / ملاحة. بيرجّع true لو الإشعار اتعرض كنشاط مستمر. */
    private fun handleOngoing(sbn: StatusBarNotification): Boolean {
        if (sbn.packageName == packageName) return false
        if (IslandSettings.isExcluded(sbn.packageName)) {
            controller.removeOngoing(sbn.key)
            return false
        }
        val n = sbn.notification
        val ex = n.extras
        if (n.category == Notification.CATEGORY_CALL) return false
        if (ex.containsKey(Notification.EXTRA_MEDIA_SESSION)) return false

        val pkg = sbn.packageName
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        // ملاحة
        if (n.category == Notification.CATEGORY_NAVIGATION || (pkg in NAV_APPS && sbn.isOngoing)) {
            if (!IslandSettings.showNav) return false
            controller.putOngoing(
                Island.Navigation(sbn.key, title, text, largeIcon(n), appIcon(pkg), n.contentIntent),
            )
            return true
        }

        // مؤقت / ساعة إيقاف
        val chrono = ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)
        if (sbn.isOngoing && (chrono || n.category == "stopwatch")) {
            if (!IslandSettings.showTimers) return false
            controller.putOngoing(
                Island.Timer(
                    key = sbn.key,
                    title = title.ifBlank { appLabel(pkg) },
                    appIcon = appIcon(pkg),
                    base = n.`when`,
                    countDown = ex.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN),
                    staticText = if (chrono) null else text.ifBlank { title },
                    open = n.contentIntent,
                ),
            )
            return true
        }

        // تحميل / شريط تقدّم
        val max = ex.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val indeterminate = ex.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)
        if (sbn.isOngoing && (max > 0 || indeterminate)) {
            if (!IslandSettings.showProgress) return false
            controller.putOngoing(
                Island.Progress(
                    key = sbn.key,
                    title = title.ifBlank { appLabel(pkg) },
                    appIcon = appIcon(pkg),
                    progress = ex.getInt(Notification.EXTRA_PROGRESS, 0),
                    max = max,
                    indeterminate = indeterminate,
                    open = n.contentIntent,
                ),
            )
            return true
        }
        // كان نشاط مستمر واتحوّل لإشعار عادي (مثلًا التحميل خلص)
        controller.removeOngoing(sbn.key)
        return false
    }

    private fun handlePosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        if (IslandSettings.isExcluded(sbn.packageName)) return
        val n = sbn.notification

        // إشعار مشغّل موسيقى: خد منه الغلاف (أغلب التطبيقات بتحطه هنا حتى لو مش في الـ MediaSession)
        if (n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
            val art = runCatching { n.getLargeIcon()?.loadDrawable(this)?.toBitmap(256, 256) }.getOrNull()
            if (art != null) notifArt[sbn.packageName] = art
            refreshMedia()
            return
        }

        if (n.category == Notification.CATEGORY_CALL) {
            handleCall(sbn)
            return
        }
        if (handleOngoing(sbn)) return

        if (!IslandSettings.showNotifs) return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (sbn.isOngoing) return
        when (n.category) {
            Notification.CATEGORY_TRANSPORT,
            Notification.CATEGORY_PROGRESS,
            Notification.CATEGORY_SERVICE,
            Notification.CATEGORY_STATUS -> return
        }
        // إشعار مشغّل الميديا بنعرضه من الـ MediaSession مش كإشعار
        if (n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return

        val rank = NotificationListenerService.Ranking()
        if (currentRanking.getRanking(sbn.key, rank)) {
            if (rank.importance < NotificationManager.IMPORTANCE_DEFAULT || !rank.matchesInterruptionFilter()) return
            // الوضع الذكي: الإشعارات المهمة النظام بيعرضها كنافذة منبثقة فوق الشاشة —
            // منعرضهاش في الجزيرة كمان عشان متظهرش مرتين
            if (IslandSettings.notifMode == IslandSettings.NOTIF_SMART &&
                rank.importance >= NotificationManager.IMPORTANCE_HIGH
            ) return
        }

        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        // نفس الإشعار اتحدّث بنفس المحتوى؟ متعرضوش تاني
        val sig = "$title|$text"
        if (lastText[sbn.key] == sig) return
        lastText[sbn.key] = sig

        // أزرار الإشعار (رد سريع / تعليم كمقروء / ...)
        val actions = if (!IslandSettings.showActions) emptyList() else n.actions.orEmpty()
            .filter { it.actionIntent != null && !it.title.isNullOrBlank() }
            .take(3)
            .map { a ->
                IslandAction(
                    label = a.title.toString(),
                    intent = a.actionIntent,
                    style = ActionStyle.Neutral,
                    remoteInputs = a.remoteInputs.orEmpty().filter { it.allowFreeFormInput },
                )
            }

        controller.postTransient(
            Island.Notification(
                key = sbn.key,
                appName = appLabel(sbn.packageName),
                title = title.ifBlank { appLabel(sbn.packageName) },
                text = text,
                appIcon = appIcon(sbn.packageName),
                largeIcon = largeIcon(n),
                open = n.contentIntent,
                actions = actions,
            ),
            ms = IslandSettings.notifSeconds * 1000L,
            expand = IslandSettings.autoExpand,
        )
    }

    private fun handleCall(sbn: StatusBarNotification) {
        if (!IslandSettings.showCalls) return
        val n = sbn.notification
        val ex = n.extras

        // CallStyle موجود من أندرويد 12؛ قبل كده المكالمة الواردة بتيجي بـ fullScreenIntent
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ex.getInt(Notification.EXTRA_CALL_TYPE, 0) else 0
        val incoming = type == 2 /* CALL_TYPE_INCOMING */ ||
            (type == 0 && n.fullScreenIntent != null)

        val person: android.app.Person? = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                ex.getParcelable(Notification.EXTRA_CALL_PERSON, android.app.Person::class.java)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                @Suppress("DEPRECATION") ex.getParcelable<android.app.Person>(Notification.EXTRA_CALL_PERSON)
            else -> null
        }
        val name = person?.name?.toString()?.takeIf { it.isNotBlank() }
            ?: ex.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.takeIf { it.isNotBlank() }
            ?: appLabel(sbn.packageName)
        val status = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val avatar = runCatching { person?.icon?.loadDrawable(this)?.toBitmap(128, 128)?.asImageBitmap() }.getOrNull()
            ?: largeIcon(n)
            ?: appIcon(sbn.packageName)
        val startedAt = if (ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)) n.`when` else 0L

        // CallStyle: أول زر = رفض/إنهاء، آخر زر = رد (في المكالمة الواردة)
        val acts = n.actions.orEmpty()
        val actions = acts.mapIndexed { i, a ->
            IslandAction(
                label = a.title?.toString().orEmpty(),
                intent = a.actionIntent,
                style = when {
                    incoming && i == acts.lastIndex && acts.size > 1 -> ActionStyle.Positive
                    i == 0 -> ActionStyle.Negative
                    else -> ActionStyle.Neutral
                },
            )
        }

        controller.updateCall(
            Island.Call(
                key = sbn.key,
                name = name,
                status = status,
                avatar = avatar,
                incoming = incoming,
                startedAt = startedAt,
                actions = actions,
                open = n.contentIntent,
            ),
        )
    }

    // --------------------------------------------------------------- unread

    private val unreadTask = Runnable { runCatching { rebuildUnread() } }
    private val iconCache = HashMap<String, ImageBitmap?>()

    /** تجميع (debounce): التطبيقات بتنزّل كذا إشعار ورا بعض. */
    private fun scheduleUnread() {
        mainHandler.removeCallbacks(unreadTask)
        mainHandler.postDelayed(unreadTask, 350)
    }

    private fun isMissedCall(n: Notification): Boolean {
        val ongoing = n.flags and Notification.FLAG_ONGOING_EVENT != 0
        return n.category == "missed_call" || (n.category == Notification.CATEGORY_CALL && !ongoing)
    }

    /** رسالة/إيميل/مكالمة فائتة لسه في الستارة = مش مقروءة. */
    private fun isUnread(sbn: StatusBarNotification): Boolean {
        if (sbn.packageName == packageName) return false
        if (IslandSettings.isExcluded(sbn.packageName)) return false
        if (!sbn.isClearable) return false
        val n = sbn.notification
        if (n.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) != 0) {
            return false
        }
        if (n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return false
        if (isMissedCall(n)) return true
        return n.category == Notification.CATEGORY_MESSAGE ||
            n.category == Notification.CATEGORY_EMAIL ||
            n.category == Notification.CATEGORY_SOCIAL ||
            n.extras.containsKey(Notification.EXTRA_MESSAGES)
    }

    private fun messageCount(n: Notification): Int {
        val msgs = runCatching {
            @Suppress("DEPRECATION")
            n.extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.size ?: 0
        }.getOrDefault(0)
        return maxOf(1, msgs, n.number)
    }

    private fun rebuildUnread() {
        if (!IslandSettings.showUnread || !connected) {
            controller.updateUnread(null)
            return
        }
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
            .filter { isUnread(it) }
            .sortedByDescending { it.postTime }

        val byPkg = LinkedHashMap<String, MutableList<StatusBarNotification>>()
        active.forEach { byPkg.getOrPut(it.packageName) { mutableListOf() }.add(it) }

        val apps = byPkg.map { (pkg, list) ->
            // واتساب وغيره بينزّلوا إشعار ملخّص + إشعار لكل محادثة: نعدّ المحادثات بس
            val real = list.filter { it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }
                .ifEmpty { list }
            val latest = real.first().notification
            val ex = latest.extras
            val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))
                ?.toString().orEmpty()
            val missed = real.any { isMissedCall(it.notification) }
            UnreadApp(
                pkg = pkg,
                appName = appLabel(pkg),
                icon = iconCache.getOrPut(pkg) { appIcon(pkg) },
                count = real.sumOf { messageCount(it.notification) },
                missedCall = missed,
                preview = listOf(title, text).filter { it.isNotBlank() }.joinToString(": "),
                open = latest.contentIntent,
                ids = list.map { "${it.key}@${it.postTime}" }.toSet(),
            )
        }
        controller.updateUnread(if (apps.isEmpty()) null else Island.Unread(apps))
    }

    // -------------------------------------------------------------- helpers

    private fun appLabel(pkg: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    private fun appIcon(pkg: String): ImageBitmap? = runCatching {
        packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
    }.getOrNull()

    private fun largeIcon(n: Notification): ImageBitmap? = runCatching {
        n.getLargeIcon()?.loadDrawable(this)?.toBitmap(128, 128)?.asImageBitmap()
    }.getOrNull()
}
