package com.mohamed.dynamicisland

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat

/**
 * خدمة في المقدمة (Foreground) بإشعار هادي: بتخلي النظام ميقتلش التطبيق لما تقفل التطبيقات من الـ Recents،
 * ولو اتقتل بيرجع لوحده (START_STICKY) ويطلب إعادة ربط خدمة الإشعارات.
 */
class KeepAliveService : Service() {

    companion object {
        private const val CHANNEL = "island_keepalive"
        private const val ID = 7

        fun start(ctx: Context) {
            runCatching {
                ctx.startForegroundService(Intent(ctx, KeepAliveService::class.java))
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, getString(R.string.keepalive_channel), NotificationManager.IMPORTANCE_MIN).apply {
                    setShowBadge(false)
                    description = getString(R.string.keepalive_channel)
                },
            )
        }
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(getString(R.string.keepalive_title))
            .setContentText(getString(R.string.keepalive_text))
            .setContentIntent(open)
            .setOngoing(true)
            .setShowWhen(false)
            .build()
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(ID, n)
            }
        }.onFailure { stopSelf() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // لو إذن الإشعارات مفعّل والخدمة مش متصلة (بعد ما النظام قتلها) → اطلب إعادة ربط
        val enabled = NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
        if (enabled && IslandService.instance == null) {
            runCatching { NotificationListenerService.requestRebind(ComponentName(this, IslandService::class.java)) }
        }
        return START_STICKY
    }
}

/** تشغيل تلقائي بعد إعادة تشغيل الموبايل أو تحديث التطبيق. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> KeepAliveService.start(context)
        }
    }
}
