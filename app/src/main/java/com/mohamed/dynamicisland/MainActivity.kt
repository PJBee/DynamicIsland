@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.mohamed.dynamicisland

import android.Manifest
import android.app.LocaleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat

class MainActivity : ComponentActivity() {

    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        IslandHub.init(this)
        setContent {
            AppTheme { AppScreen(resumeTick) }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        // التطبيق ظاهر دلوقتي فمسموح نبدأ خدمة المقدمة اللي بتخلّي الجزيرة شغالة في الخلفية
        KeepAliveService.start(this)
        if (isListenerEnabled(this)) {
            val s = IslandService.instance
            if (s == null) {
                // الإذن مفعّل لكن الخدمة مش متصلة (بعد تحديث/كراش): اطلب إعادة ربط
                NotificationListenerService.requestRebind(ComponentName(this, IslandService::class.java))
            } else {
                // ممكن يكون إذن العرض فوق التطبيقات اتمنح لسه
                s.ensureAttached()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        IslandSettings.save()
    }
}

// ================================================================ checks

private fun isListenerEnabled(ctx: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

private fun isA11yEnabled(ctx: Context): Boolean {
    val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        ?: return false
    val me = ComponentName(ctx, IslandAccessibilityService::class.java)
    return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
}

private fun batteryUnrestricted(ctx: Context): Boolean =
    ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

/** قبل أندرويد 12: إذن البلوتوث القديم بيتمنح لوحده. */
private fun hasBtPerm(ctx: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
    ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

/** قبل أندرويد 13: إذن الإشعارات مش موجود (ممنوح تلقائيًا). */
private fun hasPostNotif(ctx: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
    ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** اختيار لغة التطبيق من جوه موجود من أندرويد 13. */
private val supportsAppLanguage: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

private val isXiaomi: Boolean
    get() = Build.MANUFACTURER.lowercase() in setOf("xiaomi", "redmi", "poco")

/** شاشة «التشغيل التلقائي» في شاومي/ريدمي/بوكو (ولو مش موجودة: معلومات التطبيق). */
private fun openXiaomiAutostart(ctx: Context) {
    val tries = listOf(
        Intent().setClassName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        Intent().setClassName("com.miui.securitycenter", "com.miui.powercenter.PowerSettings"),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
    )
    for (i in tries) {
        if (runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    }
}

private fun appVersion(ctx: Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0"

private fun openUrl(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

/** اللغات المدعومة (بأسمائها الأصلية). "" = لغة الجهاز. */
private val Languages = listOf(
    "" to null,
    "en" to "English",
    "ar" to "العربية",
    "fr" to "Français",
    "es" to "Español",
    "de" to "Deutsch",
    "pt" to "Português",
    "it" to "Italiano",
    "ru" to "Русский",
    "tr" to "Türkçe",
    "id" to "Bahasa Indonesia",
    "hi" to "हिन्दी",
    "zh-CN" to "简体中文",
    "ja" to "日本語",
)

private fun currentLanguage(ctx: Context): String {
    if (!supportsAppLanguage) return ""
    val list = ctx.getSystemService(LocaleManager::class.java).applicationLocales
    if (list.isEmpty) return ""
    val tag = list.get(0).toLanguageTag()
    return Languages.firstOrNull { it.first.isNotEmpty() && (tag == it.first || tag.startsWith(it.first.substringBefore('-') + "-") || tag == it.first.substringBefore('-')) }?.first ?: ""
}

/** تغيير لغة التطبيق بس (Android 13+). الشاشة بتتعمل من جديد لوحدها باللغة الجديدة. */
private fun setLanguage(ctx: Context, tag: String) {
    if (!supportsAppLanguage) return
    ctx.getSystemService(LocaleManager::class.java).applicationLocales =
        if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
}

// ================================================================ screen

private enum class Tab(val icon: ImageVector, val label: Int) {
    Home(Icons.Filled.Home, R.string.tab_home),
    Features(Icons.Filled.AutoAwesome, R.string.tab_features),
    Style(Icons.Filled.Palette, R.string.tab_style),
    About(Icons.Filled.Info, R.string.tab_about),
}

@Composable
private fun AppScreen(tick: Int) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppLogo(28.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, null) },
                        label = { Text(stringResource(t.label)) },
                    )
                }
            }
        },
    ) { pad ->
        key(tab) {
            Column(
                Modifier
                    .padding(pad)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (Tab.entries[tab]) {
                    Tab.Home -> HomeTab(tick)
                    Tab.Features -> FeaturesTab()
                    Tab.Style -> StyleTab()
                    Tab.About -> AboutTab()
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

// ================================================================ home

@Composable
private fun HomeTab(tick: Int) {
    val ctx = LocalContext.current
    val overlayOk = remember(tick) { Settings.canDrawOverlays(ctx) }
    val listenerOk = remember(tick) { isListenerEnabled(ctx) }
    val a11yOk = remember(tick) { isA11yEnabled(ctx) }
    val batteryOk = remember(tick) { batteryUnrestricted(ctx) }
    var btOk by remember(tick) { mutableStateOf(hasBtPerm(ctx)) }
    val btLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { btOk = it }
    var postOk by remember(tick) { mutableStateOf(hasPostNotif(ctx)) }
    var postAskedByUser by remember { mutableStateOf(false) }
    val postLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        postOk = granted
        if (granted) {
            // الإشعار الهادي لازم يبان عشان شاومي وغيرها ميقتلوش الجزيرة
            KeepAliveService.start(ctx)
        } else if (postAskedByUser) {
            // اترفض قبل كده: افتح إعدادات إشعارات التطبيق
            runCatching {
                ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
            }
        }
    }
    // أول ما التطبيق يتفتح: اطلب إذن الإشعارات لو مش متاح
    LaunchedEffect(Unit) {
        if (!hasPostNotif(ctx)) postLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    var showA11yDialog by remember { mutableStateOf(false) }

    val ready = listenerOk && (a11yOk || overlayOk)
    StatusHero(ready = ready, above = a11yOk)

    SectionTitle(stringResource(R.string.section_permissions))
    PermRow(Icons.Filled.Notifications, stringResource(R.string.perm_notif), stringResource(R.string.perm_notif_desc), listenerOk) {
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(ctx, IslandService::class.java).flattenToString(),
                ),
            )
        }.onFailure { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }
    PermRow(Icons.Filled.Accessibility, stringResource(R.string.perm_a11y), stringResource(R.string.perm_a11y_desc), a11yOk) {
        showA11yDialog = true
    }
    PermRow(Icons.Filled.Layers, stringResource(R.string.perm_overlay), stringResource(R.string.perm_overlay_desc), overlayOk) {
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        PermRow(Icons.Filled.NotificationsActive, stringResource(R.string.perm_post_notif), stringResource(R.string.perm_post_notif_desc), postOk) {
            postAskedByUser = true
            postLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    PermRow(Icons.Filled.BatteryChargingFull, stringResource(R.string.perm_battery), stringResource(R.string.perm_battery_desc), batteryOk) {
        runCatching {
            ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
        }.onFailure { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        PermRow(Icons.Filled.Bluetooth, stringResource(R.string.perm_bt), stringResource(R.string.perm_bt_desc), btOk) {
            btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    if (isXiaomi) {
        ActionCard(
            Icons.Filled.RocketLaunch,
            stringResource(R.string.perm_autostart),
            stringResource(R.string.perm_autostart_desc),
            stringResource(R.string.open_btn),
        ) { openXiaomiAutostart(ctx) }
    }

    // «الإعدادات المقيّدة» موجودة من أندرويد 13 بس
    if ((!listenerOk || !a11yOk) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        HintCard(Icons.Filled.Warning, stringResource(R.string.restricted_hint)) {
            TextButton(onClick = {
                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
            }) { Text(stringResource(R.string.open_app_info)) }
        }
    }
    HintCard(Icons.Filled.Info, stringResource(R.string.oem_hint))

    SectionTitle(stringResource(R.string.section_demo))
    val noService = stringResource(R.string.no_service)
    fun demo(block: IslandController.() -> Unit) {
        val c = IslandHub.controllerOrNull
        val live = IslandService.instance != null || IslandHub.aboveStatusBar
        if (c == null || !live) Toast.makeText(ctx, noService, Toast.LENGTH_SHORT).show() else c.block()
    }
    SectionCard {
        FlowRow(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            DemoButton(R.string.demo_notif) { demo { demoNotification() } }
            DemoButton(R.string.demo_media) { demo { demoMedia() } }
            DemoButton(R.string.demo_call) { demo { demoCall() } }
            DemoButton(R.string.demo_charging) { demo { demoCharging() } }
            DemoButton(R.string.demo_timer_btn) { demo { demoTimer() } }
            DemoButton(R.string.demo_progress) { demo { demoProgress() } }
            DemoButton(R.string.demo_nav) { demo { demoNav() } }
            DemoButton(R.string.demo_bt) { demo { demoBluetooth() } }
            DemoButton(R.string.demo_silent) { demo { demoSilent() } }
        }
    }

    if (showA11yDialog) {
        // إفصاح واضح قبل تفعيل إمكانية الوصول (مطلوب في أغلب المتاجر)
        AlertDialog(
            onDismissRequest = { showA11yDialog = false },
            icon = { Icon(Icons.Filled.Shield, null) },
            title = { Text(stringResource(R.string.a11y_dialog_title)) },
            text = { Text(stringResource(R.string.a11y_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showA11yDialog = false
                    ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }) { Text(stringResource(R.string.a11y_dialog_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showA11yDialog = false }) { Text(stringResource(R.string.a11y_dialog_cancel)) }
            },
        )
    }
}

@Composable
private fun StatusHero(ready: Boolean, above: Boolean) {
    val c1 = if (ready) Color(0xFF1E8E3E) else Color(0xFFB3261E)
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(c1, Color(0xFF15151C))))
                .padding(20.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                // كبسولة صغيرة كمعاينة
                Box(
                    Modifier
                        .width(120.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Color(IslandSettings.islandBg))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(17.dp)),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        Modifier
                            .padding(end = 12.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (ready) Color(0xFF30D158) else Color(0xFFFF453A)),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(if (ready) R.string.status_ready else R.string.status_setup),
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                )
                if (ready) {
                    Text(
                        stringResource(if (above) R.string.mode_above else R.string.mode_below),
                        color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoButton(label: Int, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick) { Text(stringResource(label)) }
}

// ================================================================ features

@Composable
private fun FeaturesTab() {
    SectionTitle(stringResource(R.string.section_features))
    SectionCard {
        ToggleRow(Icons.Filled.Notifications, stringResource(R.string.f_notifs), IslandSettings.showNotifs) { IslandSettings.showNotifs = it }
        ToggleRow(Icons.AutoMirrored.Filled.Reply, stringResource(R.string.f_actions), IslandSettings.showActions) { IslandSettings.showActions = it }
        ToggleRow(Icons.Filled.MusicNote, stringResource(R.string.f_media), IslandSettings.showMedia) { IslandSettings.showMedia = it }
        ToggleRow(Icons.Filled.Call, stringResource(R.string.f_calls), IslandSettings.showCalls) { IslandSettings.showCalls = it }
        ToggleRow(Icons.Filled.Timer, stringResource(R.string.f_timers), IslandSettings.showTimers) { IslandSettings.showTimers = it }
        ToggleRow(Icons.Filled.Download, stringResource(R.string.f_progress), IslandSettings.showProgress) { IslandSettings.showProgress = it }
        ToggleRow(Icons.Filled.Navigation, stringResource(R.string.f_nav), IslandSettings.showNav) { IslandSettings.showNav = it }
    }

    // ---- الموسيقى: أعمدة متناغمة مع الصوت الحقيقي
    val ctx = LocalContext.current
    val audioPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        IslandSettings.realVisualizer = ok
        IslandSettings.save()
        if (!ok) Toast.makeText(ctx, ctx.getString(R.string.eq_perm_denied), Toast.LENGTH_LONG).show()
    }
    SectionCard {
        ToggleDescRow(
            Icons.Filled.Equalizer,
            stringResource(R.string.f_real_eq),
            stringResource(R.string.f_real_eq_desc),
            IslandSettings.realVisualizer,
        ) { on ->
            if (on && !AudioVisualizer.hasPermission(ctx)) {
                audioPerm.launch(Manifest.permission.RECORD_AUDIO)
            } else {
                IslandSettings.realVisualizer = on
                IslandSettings.save()
            }
        }
    }

    // ---- الإشعارات: منع التكرار + التطبيقات المستثناة
    SectionTitle(stringResource(R.string.section_notif_mode))
    SectionCard {
        ToggleDescRow(
            Icons.Filled.MarkChatUnread,
            stringResource(R.string.f_unread),
            stringResource(R.string.f_unread_desc),
            IslandSettings.showUnread,
        ) { IslandSettings.showUnread = it; IslandSettings.save() }
    }
    SectionCard {
        ModeRow(
            stringResource(R.string.nm_smart),
            stringResource(R.string.nm_smart_desc),
            IslandSettings.notifMode == IslandSettings.NOTIF_SMART,
        ) { IslandSettings.notifMode = IslandSettings.NOTIF_SMART; IslandSettings.save() }
        ModeRow(
            stringResource(R.string.nm_island),
            stringResource(R.string.nm_island_desc),
            IslandSettings.notifMode == IslandSettings.NOTIF_ISLAND,
        ) { IslandSettings.notifMode = IslandSettings.NOTIF_ISLAND; IslandSettings.save() }
        if (IslandSettings.notifMode == IslandSettings.NOTIF_ISLAND) {
            OutlinedButton(
                onClick = { openPopupSettings(ctx) },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            ) {
                Icon(Icons.Filled.PictureInPicture, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.open_popup_settings))
            }
        }
    }
    var showExcluded by remember { mutableStateOf(false) }
    SectionCard {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { showExcluded = true }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBubble(Icons.Filled.Block)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.excluded_apps), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    if (IslandSettings.excludedApps.isEmpty()) stringResource(R.string.excluded_apps_desc)
                    else stringResource(R.string.excluded_count, IslandSettings.excludedApps.size),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showExcluded) ExcludedAppsDialog { showExcluded = false }

    SectionTitle(stringResource(R.string.section_system))
    SectionCard {
        ToggleRow(Icons.Filled.BatteryChargingFull, stringResource(R.string.f_charging), IslandSettings.showCharging) { IslandSettings.showCharging = it }
        ToggleRow(Icons.Filled.BatteryAlert, stringResource(R.string.f_lowbattery), IslandSettings.showLowBattery) { IslandSettings.showLowBattery = it }
        ToggleRow(Icons.Filled.Headphones, stringResource(R.string.f_bluetooth), IslandSettings.showBluetooth) { IslandSettings.showBluetooth = it }
        ToggleRow(Icons.Filled.NotificationsOff, stringResource(R.string.f_ringer), IslandSettings.showRinger) { IslandSettings.showRinger = it }
        ToggleRow(Icons.Filled.FlashlightOn, stringResource(R.string.f_torch), IslandSettings.showTorch) { IslandSettings.showTorch = it }
        ToggleRow(Icons.Filled.Videocam, stringResource(R.string.f_privacy), IslandSettings.showPrivacy) { IslandSettings.showPrivacy = it }
        ToggleRow(Icons.Filled.LockOpen, stringResource(R.string.f_unlock), IslandSettings.showUnlock) { IslandSettings.showUnlock = it }
    }
    SectionTitle(stringResource(R.string.section_behavior))
    SectionCard {
        ToggleRow(null, stringResource(R.string.f_tap_media), IslandSettings.tapToggleMedia) { IslandSettings.tapToggleMedia = it }
        ToggleRow(null, stringResource(R.string.f_autoexpand), IslandSettings.autoExpand) { IslandSettings.autoExpand = it }
        ToggleRow(null, stringResource(R.string.f_fullscreen), IslandSettings.hideFullscreen) { IslandSettings.hideFullscreen = it }
        ToggleRow(null, stringResource(R.string.f_idle), IslandSettings.idleVisible) { IslandSettings.idleVisible = it }
        SliderRow(stringResource(R.string.notif_seconds), IslandSettings.notifSeconds.toFloat(), 2f..10f) {
            IslandSettings.notifSeconds = it.toInt()
        }
    }
}

// ================================================================ style

@Composable
private fun StyleTab() {
    // ---- شكل الجزيرة
    SectionTitle(stringResource(R.string.section_island_style))
    SectionCard {
        LabelRow(stringResource(R.string.island_bg))
        ColorRow(IslandBackgrounds, IslandSettings.islandBg) {
            IslandSettings.islandBg = it
            IslandSettings.save()
        }
        ToggleRow(null, stringResource(R.string.f_accent), IslandSettings.accentFromArt) { IslandSettings.accentFromArt = it }
        ToggleRow(null, stringResource(R.string.island_glow), IslandSettings.islandGlow) { IslandSettings.islandGlow = it }
        SliderRow(stringResource(R.string.expanded_radius), IslandSettings.expandedRadius, 20f..48f) { IslandSettings.expandedRadius = it }
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { IslandHub.controllerOrNull?.demoMedia() }) { Text(stringResource(R.string.preview_size)) }
        }
    }

    // ---- المقاس والمكان
    SectionTitle(stringResource(R.string.section_position))
    SectionCard {
        Text(
            stringResource(R.string.size_hint), fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
        )
        ToggleRow(null, stringResource(R.string.auto_detect), IslandSettings.autoDetect) { IslandSettings.autoDetect = it }
        if (IslandSettings.autoDetect) {
            SliderRow(stringResource(R.string.pad_w), IslandSettings.padW, -10f..60f) { IslandSettings.padW = it }
            SliderRow(stringResource(R.string.pad_h), IslandSettings.padH, -6f..20f) { IslandSettings.padH = it }
        } else {
            SliderRow(stringResource(R.string.pill_w), IslandSettings.pillW, 40f..240f) { IslandSettings.pillW = it }
            SliderRow(stringResource(R.string.pill_h), IslandSettings.pillH, 16f..60f) { IslandSettings.pillH = it }
        }
        SliderRow(stringResource(R.string.wing), IslandSettings.wing, 28f..90f) { IslandSettings.wing = it }
        SliderRow(stringResource(R.string.offset_x), IslandSettings.offsetX, -150f..150f) { IslandSettings.offsetX = it }
        SliderRow(stringResource(R.string.offset_y), IslandSettings.offsetY, -30f..80f) { IslandSettings.offsetY = it }
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                IslandSettings.padW = 0f
                IslandSettings.padH = 0f
                IslandSettings.wing = 42f
                IslandSettings.offsetX = 0f
                IslandSettings.offsetY = 0f
                IslandSettings.save()
            }) { Text(stringResource(R.string.reset_size)) }
            Button(onClick = { IslandHub.controllerOrNull?.demoMedia() }) { Text(stringResource(R.string.preview_size)) }
        }
    }

    // ---- ثيم التطبيق
    SectionTitle(stringResource(R.string.section_app_theme))
    SectionCard {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                ThemeMode.SYSTEM to R.string.theme_system,
                ThemeMode.LIGHT to R.string.theme_light,
                ThemeMode.DARK to R.string.theme_dark,
                ThemeMode.AMOLED to R.string.theme_amoled,
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = IslandSettings.themeMode == mode,
                    onClick = {
                        IslandSettings.themeMode = mode
                        IslandSettings.save()
                    },
                    label = { Text(stringResource(label)) },
                )
            }
        }
        if (supportsDynamicColor) {
            ToggleRow(null, stringResource(R.string.dynamic_color), IslandSettings.dynamicColor) { IslandSettings.dynamicColor = it }
        }
        if (!supportsDynamicColor || !IslandSettings.dynamicColor) {
            LabelRow(stringResource(R.string.app_accent))
            ColorRow(AppAccents, IslandSettings.appAccent) {
                IslandSettings.appAccent = it
                IslandSettings.save()
            }
        }
    }

    // ---- اللغة (أندرويد 13+؛ قبل كده التطبيق بيمشي على لغة الموبايل)
    if (supportsAppLanguage) LanguageSection()
}

@Composable
private fun LanguageSection() {
    val ctx = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }
    val current = remember { currentLanguage(ctx) }
    val systemLabel = stringResource(R.string.lang_system)
    val currentLabel = Languages.firstOrNull { it.first == current }?.second ?: systemLabel

    SectionTitle(stringResource(R.string.section_language))
    SectionCard {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { showPicker = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBubble(Icons.Filled.Translate)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_language), fontSize = 14.sp)
                Text(currentLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            }
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            icon = { Icon(Icons.Filled.Translate, null) },
            title = { Text(stringResource(R.string.app_language)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Languages.forEach { (tag, name) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showPicker = false
                                    IslandSettings.save()
                                    setLanguage(ctx, tag)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = tag == current, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(name ?: systemLabel, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.a11y_dialog_cancel)) }
            },
        )
    }
}

// ================================================================ about

@Composable
private fun AboutTab() {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AppLogo(96.dp)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.app_name), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.about_version, appVersion(ctx)),
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp, textAlign = TextAlign.Center,
        )
    }

    SectionTitle(stringResource(R.string.about_dev))
    SectionCard {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFFBF5AF2)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.dev_name).take(1), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.dev_name), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.dev_role), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Text(stringResource(R.string.dev_country), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        }
        if (DevInfo.EMAIL.isNotBlank()) {
            LinkRow(Icons.Filled.Email, stringResource(R.string.about_email), DevInfo.EMAIL) { openUrl(ctx, "mailto:${DevInfo.EMAIL}") }
        }
        if (DevInfo.GITHUB.isNotBlank()) {
            LinkRow(Icons.Filled.Code, stringResource(R.string.about_github), DevInfo.GITHUB) { openUrl(ctx, DevInfo.GITHUB) }
        }
        if (DevInfo.TELEGRAM.isNotBlank()) {
            LinkRow(Icons.AutoMirrored.Filled.Send, stringResource(R.string.about_telegram), DevInfo.TELEGRAM) { openUrl(ctx, DevInfo.TELEGRAM) }
        }
        if (DevInfo.WEBSITE.isNotBlank()) {
            LinkRow(Icons.Filled.Language, stringResource(R.string.about_website), DevInfo.WEBSITE) { openUrl(ctx, DevInfo.WEBSITE) }
        }
    }

    val shareText = stringResource(R.string.share_text, DevInfo.DOWNLOAD_URL)
    val shareTitle = stringResource(R.string.about_share)
    Button(
        onClick = {
            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText.trim())
            runCatching { ctx.startActivity(Intent.createChooser(i, shareTitle)) }
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Filled.Share, null)
        Spacer(Modifier.width(8.dp))
        Text(shareTitle)
    }

    SectionTitle(stringResource(R.string.about_privacy_title))
    HintCard(Icons.Filled.Shield, stringResource(R.string.about_privacy))
    Text(
        stringResource(R.string.about_license),
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
    )
    Text(
        stringResource(R.string.about_made_with),
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
    )
}

// ================================================================ widgets

/** شعار التطبيق: كبسولة سوداء على خلفية متدرجة (نفس أيقونة اللانشر). */
@Composable
fun AppLogo(size: Dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        drawRoundRect(
            Brush.linearGradient(listOf(Color(0xFF2B2D6E), Color(0xFF6A2B8C)), Offset.Zero, Offset(s, s)),
            cornerRadius = CornerRadius(s * 0.28f),
        )
        val pw = s * 0.62f
        val ph = s * 0.22f
        val left = (s - pw) / 2
        val top = (s - ph) / 2
        drawRoundRect(Color.Black, Offset(left, top), Size(pw, ph), CornerRadius(ph / 2))
        drawCircle(Color(0xFF30D158), radius = ph * 0.16f, center = Offset(left + pw - ph * 0.55f, top + ph / 2))
        val bw = ph * 0.11f
        listOf(0.45f, 0.8f, 0.55f).forEachIndexed { i, f ->
            val bh = ph * 0.6f * f
            drawRoundRect(
                Color(0xFF0A84FF),
                Offset(left + ph * 0.45f + i * bw * 1.8f, top + (ph - bh) / 2),
                Size(bw, bh),
                CornerRadius(bw / 2),
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) { content() }
    }
}

@Composable
private fun HintCard(icon: ImageVector, text: String, action: (@Composable () -> Unit)? = null) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            action?.invoke()
        }
    }
}

@Composable
private fun PermRow(icon: ImageVector, title: String, desc: String, granted: Boolean, onGrant: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBubble(icon)
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(desc, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            if (granted) {
                Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF30D158))
            } else {
                Button(onClick = onGrant) { Text(stringResource(R.string.status_grant)) }
            }
        }
    }
}

@Composable
private fun ActionCard(icon: ImageVector, title: String, desc: String, button: String, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBubble(icon)
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(desc, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            OutlinedButton(onClick = onClick) { Text(button) }
        }
    }
}

@Composable
private fun IconBubble(icon: ImageVector) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun ToggleRow(icon: ImageVector?, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                onChange(!checked)
                IslandSettings.save()
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBubble(icon)
            Spacer(Modifier.width(12.dp))
        }
        Text(label, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = {
            onChange(it)
            IslandSettings.save()
        })
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 14.sp)
            Text(value.toInt().toString(), color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(range),
            onValueChange = onChange,
            onValueChangeFinished = { IslandSettings.save() },
            valueRange = range,
        )
    }
}

@Composable
private fun LabelRow(text: String) {
    Text(text, fontSize = 14.sp, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp))
}

@Composable
private fun ColorRow(colors: List<Long>, selected: Long, onPick: (Long) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        colors.forEach { c ->
            val isSel = c == selected
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(
                        width = if (isSel) 3.dp else 1.dp,
                        color = if (isSel) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                        shape = CircleShape,
                    )
                    .clickable { onPick(c) },
            )
        }
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBubble(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(value, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

// ================================================================ new in 1.1

private fun openPopupSettings(ctx: Context) {
    val tries = listOf(
        Intent("android.settings.NOTIFICATION_SETTINGS"),
        Intent(Settings.ACTION_SETTINGS),
    )
    for (i in tries) {
        if (runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    }
}

@Composable
private fun ToggleDescRow(icon: ImageVector, label: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBubble(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp)
            Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ModeRow(title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private class AppEntry(val pkg: String, val label: String, val icon: ImageBitmap?)

@Composable
private fun ExcludedAppsDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val apps by produceState<List<AppEntry>?>(null) {
        value = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.packageName }
                .distinct()
                .filter { it != ctx.packageName }
                .mapNotNull { pkg ->
                    runCatching {
                        val ai = pm.getApplicationInfo(pkg, 0)
                        AppEntry(
                            pkg,
                            pm.getApplicationLabel(ai).toString(),
                            runCatching { pm.getApplicationIcon(ai).toBitmap(72, 72).asImageBitmap() }.getOrNull(),
                        )
                    }.getOrNull()
                }
                .sortedBy { it.label.lowercase() }
        }
    }
    var query by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().padding(top = 24.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.excluded_apps),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
                }
                Text(
                    stringResource(R.string.excluded_apps_desc),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(stringResource(R.string.search_apps)) },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                )
                val list = apps
                if (list == null) {
                    Text(
                        stringResource(R.string.loading),
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val q = query.trim().lowercase()
                    // المستثناة فوق، والباقي بالترتيب الأبجدي
                    val shown = list
                        .filter { q.isEmpty() || it.label.lowercase().contains(q) || it.pkg.contains(q) }
                        .sortedByDescending { IslandSettings.isExcluded(it.pkg) }
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(shown, key = { it.pkg }) { app ->
                            val checked = IslandSettings.isExcluded(app.pkg)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { IslandSettings.setExcluded(app.pkg, !checked) }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (app.icon != null) {
                                    Image(app.icon, null, Modifier.size(36.dp))
                                } else {
                                    Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(app.label, fontSize = 15.sp, maxLines = 1)
                                    Text(app.pkg, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                Checkbox(checked = checked, onCheckedChange = { IslandSettings.setExcluded(app.pkg, it) })
                            }
                        }
                    }
                }
            }
        }
    }
}
