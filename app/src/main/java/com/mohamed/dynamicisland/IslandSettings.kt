package com.mohamed.dynamicisland

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * إعدادات التطبيق. كلها Compose state، والـ Activity والـ Services في نفس الـ process،
 * فأي تعديل من شاشة الإعدادات ينعكس فورًا على الجزيرة (live preview).
 */
object IslandSettings {
    private var sp: SharedPreferences? = null

    // ---- المزايا
    var showNotifs by mutableStateOf(true)
    var showMedia by mutableStateOf(true)
    var showCalls by mutableStateOf(true)
    var showCharging by mutableStateOf(true)
    var showLowBattery by mutableStateOf(true)
    var showTimers by mutableStateOf(true)
    var showProgress by mutableStateOf(true)
    var showNav by mutableStateOf(true)
    var showBluetooth by mutableStateOf(true)
    var showRinger by mutableStateOf(true)
    var showTorch by mutableStateOf(true)
    var showPrivacy by mutableStateOf(true)
    var showUnlock by mutableStateOf(false)
    var showActions by mutableStateOf(true)

    // ---- السلوك
    var autoExpand by mutableStateOf(true)
    var idleVisible by mutableStateOf(false)
    var tapToggleMedia by mutableStateOf(true)
    var accentFromArt by mutableStateOf(true)
    var hideFullscreen by mutableStateOf(true)
    var notifSeconds by mutableIntStateOf(5)

    // ---- الموسيقى
    /** الأعمدة بتتحرك مع الصوت الحقيقي (محتاج إذن الصوت). */
    var realVisualizer by mutableStateOf(false)

    // ---- الإشعارات
    const val NOTIF_SMART = 0
    const val NOTIF_ISLAND = 1
    /** 0 = ذكي (بدون تكرار مع النوافذ المنبثقة)، 1 = كل الإشعارات في الجزيرة. */
    var notifMode by mutableIntStateOf(NOTIF_SMART)

    /** علامات الرسائل غير المقروءة والمكالمات الفائتة جنب الكاميرا. */
    var showUnread by mutableStateOf(true)

    /** تطبيقات مستثناة: مش بتظهر في الجزيرة خالص. */
    var excludedApps by mutableStateOf<Set<String>>(emptySet())

    fun isExcluded(pkg: String): Boolean = pkg in excludedApps

    fun setExcluded(pkg: String, excluded: Boolean) {
        excludedApps = if (excluded) excludedApps + pkg else excludedApps - pkg
        save()
    }

    // ---- الموضع والحجم
    var autoDetect by mutableStateOf(true)
    var offsetX by mutableFloatStateOf(0f)
    var offsetY by mutableFloatStateOf(0f)
    var pillW by mutableFloatStateOf(120f)
    var pillH by mutableFloatStateOf(34f)
    /** في الوضع التلقائي: زيادة (أو نقص) حول فتحة الكاميرا من كل جنب. */
    var padW by mutableFloatStateOf(0f)
    var padH by mutableFloatStateOf(0f)
    /** عرض "الجناح" يمين وشمال الكاميرا في الوضع المصغّر. */
    var wing by mutableFloatStateOf(42f)

    // ---- شكل الجزيرة
    /** لون خلفية الجزيرة (ARGB). */
    var islandBg by mutableLongStateOf(0xFF000000)
    /** حد رفيع بلون الأغنية حوالين الجزيرة. */
    var islandGlow by mutableStateOf(false)
    /** استدارة الأركان في الوضع المفتوح (dp). */
    var expandedRadius by mutableFloatStateOf(42f)

    // ---- ثيم التطبيق
    /** 0 = حسب النظام، 1 = فاتح، 2 = غامق، 3 = أسود AMOLED */
    var themeMode by mutableIntStateOf(0)
    /** ألوان Material You من الخلفية. */
    var dynamicColor by mutableStateOf(true)
    /** لون التطبيق لو Material You مقفول. */
    var appAccent by mutableLongStateOf(0xFF0A84FF)

    fun init(context: Context) {
        if (sp != null) return
        val p = context.applicationContext.getSharedPreferences("island", Context.MODE_PRIVATE)
        sp = p
        showNotifs = p.getBoolean("showNotifs", true)
        showMedia = p.getBoolean("showMedia", true)
        showCalls = p.getBoolean("showCalls", true)
        showCharging = p.getBoolean("showCharging", true)
        showLowBattery = p.getBoolean("showLowBattery", true)
        showTimers = p.getBoolean("showTimers", true)
        showProgress = p.getBoolean("showProgress", true)
        showNav = p.getBoolean("showNav", true)
        showBluetooth = p.getBoolean("showBluetooth", true)
        showRinger = p.getBoolean("showRinger", true)
        showTorch = p.getBoolean("showTorch", true)
        showPrivacy = p.getBoolean("showPrivacy", true)
        showUnlock = p.getBoolean("showUnlock", false)
        showActions = p.getBoolean("showActions", true)
        autoExpand = p.getBoolean("autoExpand", true)
        idleVisible = p.getBoolean("idleVisible", false)
        tapToggleMedia = p.getBoolean("tapToggleMedia", true)
        accentFromArt = p.getBoolean("accentFromArt", true)
        hideFullscreen = p.getBoolean("hideFullscreen", true)
        notifSeconds = p.getInt("notifSeconds", 5)
        realVisualizer = p.getBoolean("realVisualizer", false)
        showUnread = p.getBoolean("showUnread", true)
        notifMode = p.getInt("notifMode", NOTIF_SMART)
        excludedApps = p.getStringSet("excludedApps", emptySet())?.toSet() ?: emptySet()
        autoDetect = p.getBoolean("autoDetect", true)
        offsetX = p.getFloat("offsetX", 0f)
        offsetY = p.getFloat("offsetY", 0f)
        pillW = p.getFloat("pillW", 120f)
        pillH = p.getFloat("pillH", 34f)
        padW = p.getFloat("padW", 0f)
        padH = p.getFloat("padH", 0f)
        wing = p.getFloat("wing", 42f)
        islandBg = p.getLong("islandBg", 0xFF000000)
        islandGlow = p.getBoolean("islandGlow", false)
        expandedRadius = p.getFloat("expandedRadius", 42f)
        themeMode = p.getInt("themeMode", 0)
        dynamicColor = p.getBoolean("dynamicColor", true)
        appAccent = p.getLong("appAccent", 0xFF0A84FF)
    }

    fun save() {
        sp?.edit()
            ?.putBoolean("showNotifs", showNotifs)
            ?.putBoolean("showMedia", showMedia)
            ?.putBoolean("showCalls", showCalls)
            ?.putBoolean("showCharging", showCharging)
            ?.putBoolean("showLowBattery", showLowBattery)
            ?.putBoolean("showTimers", showTimers)
            ?.putBoolean("showProgress", showProgress)
            ?.putBoolean("showNav", showNav)
            ?.putBoolean("showBluetooth", showBluetooth)
            ?.putBoolean("showRinger", showRinger)
            ?.putBoolean("showTorch", showTorch)
            ?.putBoolean("showPrivacy", showPrivacy)
            ?.putBoolean("showUnlock", showUnlock)
            ?.putBoolean("showActions", showActions)
            ?.putBoolean("autoExpand", autoExpand)
            ?.putBoolean("idleVisible", idleVisible)
            ?.putBoolean("tapToggleMedia", tapToggleMedia)
            ?.putBoolean("accentFromArt", accentFromArt)
            ?.putBoolean("hideFullscreen", hideFullscreen)
            ?.putInt("notifSeconds", notifSeconds)
            ?.putBoolean("realVisualizer", realVisualizer)
            ?.putBoolean("showUnread", showUnread)
            ?.putInt("notifMode", notifMode)
            ?.putStringSet("excludedApps", HashSet(excludedApps))
            ?.putBoolean("autoDetect", autoDetect)
            ?.putFloat("offsetX", offsetX)
            ?.putFloat("offsetY", offsetY)
            ?.putFloat("pillW", pillW)
            ?.putFloat("pillH", pillH)
            ?.putFloat("padW", padW)
            ?.putFloat("padH", padH)
            ?.putFloat("wing", wing)
            ?.putLong("islandBg", islandBg)
            ?.putBoolean("islandGlow", islandGlow)
            ?.putFloat("expandedRadius", expandedRadius)
            ?.putInt("themeMode", themeMode)
            ?.putBoolean("dynamicColor", dynamicColor)
            ?.putLong("appAccent", appAccent)
            ?.apply()
    }
}
