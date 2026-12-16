package com.mohamed.dynamicisland

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * نقطة الربط بين الخدمتين:
 *  - IslandService (الإشعارات): مصدر البيانات + نافذة احتياطية تحت شريط الحالة
 *  - IslandAccessibilityService: لو مفعّلة، هي اللي بتستضيف النافذة فوق كل حاجة
 * الـ controller واحد ومشترك، فالجزيرة مش بتفقد حالتها لما النافذة تنتقل من خدمة للتانية.
 */
object IslandHub {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var _controller: IslandController? = null
    val controller: IslandController
        get() = _controller ?: error("IslandHub.init() not called")
    val controllerOrNull: IslandController? get() = _controller

    private var listener: IslandService? = null
    private var listenerWindowCtx: Context? = null
    private var listenerWindow: IslandWindow? = null
    private var a11yWindow: IslandWindow? = null

    /** هل الجزيرة شغالة فوق شريط الحالة (عن طريق خدمة إمكانية الوصول)؟ */
    var aboveStatusBar by mutableStateOf(false)
        private set

    fun init(ctx: Context) {
        IslandSettings.init(ctx)
        if (_controller == null) _controller = IslandController(ctx.applicationContext, scope)
    }

    // ------------------------------------------------- notification listener

    fun attachFromListener(s: IslandService, windowCtx: Context) {
        listener = s
        listenerWindowCtx = windowCtx
        if (a11yWindow?.attached == true) return
        if (!Settings.canDrawOverlays(s)) return
        val w = listenerWindow
            ?: IslandWindow(windowCtx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, controller)
                .also { listenerWindow = it }
        w.attach()
    }

    fun detachFromListener() {
        listenerWindow?.detach()
        listenerWindow = null
        listener = null
        listenerWindowCtx = null
    }

    // ------------------------------------------------- accessibility service

    fun attachFromA11y(s: AccessibilityService) {
        init(s)
        listenerWindow?.detach()
        listenerWindow = null
        a11yWindow?.detach()
        val w = IslandWindow(s, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, controller)
        w.attach()
        a11yWindow = w
        aboveStatusBar = w.attached
    }

    fun detachFromA11y() {
        a11yWindow?.detach()
        a11yWindow = null
        aboveStatusBar = false
        // رجّع النافذة الاحتياطية
        val l = listener
        val c = listenerWindowCtx
        if (l != null && c != null) attachFromListener(l, c)
    }

    // ---------------------------------------------------------------- common

    fun configChanged() {
        listenerWindow?.updateGeometry()
        a11yWindow?.updateGeometry()
    }

    fun onWindowsChanged() {
        a11yWindow?.pokeInsets()
        listenerWindow?.pokeInsets()
    }
}
