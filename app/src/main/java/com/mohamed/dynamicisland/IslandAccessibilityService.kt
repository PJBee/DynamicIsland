package com.mohamed.dynamicisland

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.view.accessibility.AccessibilityEvent

/**
 * الخدمة دي موجودة لسبب واحد: نافذة TYPE_ACCESSIBILITY_OVERLAY بتترسم فوق شريط الحالة
 * ولوحة الإشعارات (زي dynamicSpot). مش بنقرا أي محتوى من الشاشة.
 */
class IslandAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        IslandHub.attachFromA11y(this)
        KeepAliveService.start(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // تغيّر الشاشة (فيديو بملء الشاشة مثلًا) → نعيد فحص ظهور شريط الحالة
        IslandHub.onWindowsChanged()
    }

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        IslandHub.configChanged()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        IslandHub.detachFromA11y()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        IslandHub.detachFromA11y()
        super.onDestroy()
    }
}
