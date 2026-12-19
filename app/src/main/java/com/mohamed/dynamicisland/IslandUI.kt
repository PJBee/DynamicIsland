package com.mohamed.dynamicisland

import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

/** أبعاد ومكان الجزيرة (محسوبة في IslandWindow من فتحة الكاميرا أو من الإعدادات اليدوية). */
@Immutable
data class Geometry(
    val idleW: Dp = 120.dp,
    val idleH: Dp = 34.dp,
    /** عرض الجناح يمين وشمال الكاميرا في الوضع المصغّر. */
    val wing: Dp = 42.dp,
    val maxExpandedW: Dp = 360.dp,
    val topPx: Int = 0,
    val offsetXpx: Int = 0,
    val hidden: Boolean = false,
)

private val Green = Color(0xFF30D158)
private val Red = Color(0xFFFF453A)
private val Blue = Color(0xFF0A84FF)
private val Orange = Color(0xFFFF9F0A)
private val Yellow = Color(0xFFFFD60A)
private val Gray = Color(0xFF8E8E93)
private val Panel = Color(0xFF2C2C2E)

// زنبرك بارتداد خفيف = إحساس الـ Dynamic Island
private val SizeSpring = spring<Dp>(dampingRatio = 0.68f, stiffness = 360f)

// ------------------------------------------------------------------ sizing

private fun isWideAlert(item: Island) = item is Island.Charging || item is Island.LowBattery ||
    item is Island.Bluetooth || item is Island.Ringer

private fun compactWidth(item: Island, g: Geometry): Dp {
    val w = when {
        isWideAlert(item) -> g.idleW + g.wing * 2 + 40.dp
        item is Island.Unlock -> g.idleW + g.wing
        else -> g.idleW + g.wing * 2
    }
    return minOf(w, g.maxExpandedW)
}

private fun contentHeight(item: Island, replying: Boolean): Dp = when (item) {
    is Island.Notification -> 72.dp + when {
        replying -> 56.dp
        item.actions.isNotEmpty() -> 50.dp
        else -> 0.dp
    }
    is Island.Call -> if (item.actions.isNotEmpty()) 112.dp else 64.dp
    is Island.Media -> 156.dp
    is Island.Timer -> 78.dp
    is Island.Progress -> 78.dp
    is Island.Navigation -> 82.dp
    is Island.Torch -> 66.dp
    is Island.Unread -> 34.dp + 52.dp * minOf(item.apps.size, 4) + 6.dp
    else -> 0.dp
}

private fun expandedHeight(item: Island, g: Geometry, replying: Boolean): Dp =
    g.idleH - 4.dp + contentHeight(item, replying)

private fun targetSize(item: Island?, expanded: Boolean, replying: Boolean, g: Geometry): DpSize {
    if (item == null) {
        return if (IslandSettings.idleVisible && !g.hidden) DpSize(g.idleW, g.idleH) else DpSize.Zero
    }
    return if (expanded) {
        DpSize(g.maxExpandedW, expandedHeight(item, g, replying))
    } else {
        DpSize(compactWidth(item, g), g.idleH)
    }
}

// -------------------------------------------------------------------- root

@Composable
fun IslandRoot(ctl: IslandController, geo: Geometry, onTarget: (Int, Int) -> Unit) {
    // الجزيرة دايمًا LTR عشان ترتيب الأيقونات والأزرار ثابت حتى لو الجهاز عربي
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val current = ctl.shown
        // في ملء الشاشة/الوضع الأفقي بنخفي كل حاجة ما عدا المكالمة الواردة
        val urgent = current is Island.Call && current.incoming
        val item = if (geo.hidden && !urgent) null else current
        val expanded = ctl.expanded && item != null && item.expandable
        val replying = ctl.replying
        val density = LocalDensity.current

        val target = targetSize(item, expanded, replying, geo)
        val w by animateDpAsState(target.width, SizeSpring, label = "w")
        val h by animateDpAsState(target.height, SizeSpring, label = "h")
        val wDp = w.coerceAtLeast(0.dp)
        val hDp = h.coerceAtLeast(0.dp)
        val corner = minOf(hDp / 2, IslandSettings.expandedRadius.dp)
        val islandBg = Color(IslandSettings.islandBg)
        // حد رفيع بلون الأغنية (أو أبيض خفيف) لو مفعّل
        val glowColor by animateColorAsState(
            when {
                !IslandSettings.islandGlow || item == null -> Color.Transparent
                item is Island.Media -> item.accent.copy(alpha = 0.75f)
                else -> Color.White.copy(alpha = 0.18f)
            },
            tween(400),
            label = "glow",
        )

        val expandedAlpha by animateFloatAsState(
            targetValue = if (expanded) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (expanded) 220 else 90,
                delayMillis = if (expanded) 110 else 0,
            ),
            label = "expandedAlpha",
        )

        // نبلّغ النافذة بالحجم المستهدف عشان تظبط حجمها (النافذة = حجم الجزيرة بالظبط
        // فاللمس برّاها بيعدّي للتطبيق اللي تحتها)
        LaunchedEffect(target) {
            onTarget(
                with(density) { target.width.roundToPx() },
                with(density) { target.height.roundToPx() },
            )
        }

        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(
                Modifier
                    .size(wDp, hDp)
                    .clip(RoundedCornerShape(corner))
                    .background(islandBg)
                    .border(1.dp, glowColor, RoundedCornerShape(corner))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { ctl.onTap() },
                            onLongPress = { ctl.onLongPress() },
                        )
                    }
                    .pointerInput(Unit) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                val t = 28.dp.toPx()
                                if (total < -t) ctl.dismiss() else if (total > t) ctl.expand()
                            },
                            onVerticalDrag = { _, dy -> total += dy },
                        )
                    },
            ) {
                if (item != null) {
                    key(item.key) {
                        CompactContent(
                            item = item,
                            geo = geo,
                            modifier = Modifier
                                .wrapContentSize(Alignment.TopCenter, unbounded = true)
                                .size(compactWidth(item, geo), geo.idleH)
                                .alpha(1f - expandedAlpha),
                        )
                        if (expandedAlpha > 0.01f && item.expandable) {
                            ExpandedContent(
                                item = item,
                                ctl = ctl,
                                geo = geo,
                                modifier = Modifier
                                    .wrapContentSize(Alignment.TopCenter, unbounded = true)
                                    .size(geo.maxExpandedW, expandedHeight(item, geo, replying))
                                    .alpha(expandedAlpha),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- compact

@Composable
private fun CompactContent(item: Island, geo: Geometry, modifier: Modifier) {
    if (item is Island.Unread) {
        UnreadCompact(item, geo, modifier)
        return
    }
    val rightMax = if (isWideAlert(item)) geo.wing + 28.dp else geo.wing
    Row(
        modifier.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            when (item) {
                is Island.Notification -> RoundedImage(item.appIcon, 22.dp, 6.dp)
                is Island.Media -> RoundedImage(item.art, 22.dp, 6.dp)
                is Island.Call -> SmallIcon(Icons.Filled.Call, Green)
                is Island.Charging -> BoltIcon(if (item.plugged) Green else Color.White, Modifier.size(16.dp))
                is Island.LowBattery -> SmallIcon(Icons.Filled.BatteryAlert, Red)
                is Island.Timer -> SmallIcon(Icons.Filled.Timer, Orange)
                is Island.Progress -> RoundedImage(item.appIcon, 20.dp, 10.dp)
                is Island.Navigation ->
                    if (item.icon != null) RoundedImage(item.icon, 22.dp, 4.dp)
                    else SmallIcon(Icons.Filled.Navigation, Blue)
                is Island.Torch -> SmallIcon(Icons.Filled.FlashlightOn, Yellow)
                is Island.Privacy ->
                    if (item.camera) SmallIcon(Icons.Filled.Videocam, Green) else SmallIcon(Icons.Filled.Mic, Orange)
                is Island.Bluetooth -> SmallIcon(btIcon(item), if (item.connected) Blue else Gray)
                is Island.Ringer -> {
                    val (icon, color) = ringerLook(item.mode)
                    SmallIcon(icon, color)
                }
                is Island.Unlock -> UnlockIcon()
                is Island.Unread -> Unit
            }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.widthIn(max = rightMax), contentAlignment = Alignment.CenterEnd) {
            when (item) {
                is Island.Notification -> Box(Modifier.size(8.dp).clip(CircleShape).background(Blue))
                is Island.Media -> EqualizerBars(item.playing, item.accent)
                is Island.Call -> if (item.incoming || item.startedAt <= 0L) {
                    PulsingDot(Green)
                } else {
                    CallTimer(item.startedAt, 12.sp)
                }
                is Island.Charging -> Row(verticalAlignment = Alignment.CenterVertically) {
                    val c = if (item.plugged) Green else Color.White
                    Text("${item.level}%", color = c, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.width(5.dp))
                    BatteryGlyph(item.level, c)
                }
                is Island.LowBattery -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${item.level}%", color = Red, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.width(5.dp))
                    BatteryGlyph(item.level, Red)
                }
                is Island.Timer -> TimerText(item, Orange, 13.sp)
                is Island.Progress -> ProgressRing(item, Modifier.size(18.dp))
                is Island.Navigation -> Text(
                    item.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                is Island.Torch -> Box(Modifier.size(8.dp).clip(CircleShape).background(Yellow))
                is Island.Privacy -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (item.camera) Box(Modifier.size(7.dp).clip(CircleShape).background(Green))
                    if (item.mic) Box(Modifier.size(7.dp).clip(CircleShape).background(Orange))
                }
                is Island.Bluetooth -> BluetoothRight(item)
                is Island.Ringer -> {
                    val (_, color) = ringerLook(item.mode)
                    Text(ringerLabel(item.mode), color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                is Island.Unlock -> Unit
                is Island.Unread -> Unit
            }
        }
    }
}

@Composable
private fun SmallIcon(icon: ImageVector, tint: Color) {
    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
}

private fun btIcon(b: Island.Bluetooth): ImageVector = when {
    !b.connected -> Icons.Filled.BluetoothDisabled
    b.kind == BtKind.Headphones -> Icons.Filled.Headphones
    b.kind == BtKind.Watch -> Icons.Filled.Watch
    else -> Icons.Filled.Bluetooth
}

@Composable
private fun BluetoothRight(b: Island.Bluetooth) {
    val battery = b.battery
    when {
        !b.connected -> Text(b.name, color = Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        battery != null -> Row(verticalAlignment = Alignment.CenterVertically) {
            val c = if (battery <= 20) Red else Green
            Text("$battery%", color = c, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.width(5.dp))
            BatteryGlyph(battery, c)
        }
        else -> Text(b.name, color = Blue, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun ringerLook(m: RingerMode): Pair<ImageVector, Color> = when (m) {
    RingerMode.Silent -> Icons.Filled.NotificationsOff to Red
    RingerMode.Vibrate -> Icons.Filled.Vibration to Orange
    RingerMode.Normal -> Icons.Filled.NotificationsActive to Color.White
}

@Composable
private fun ringerLabel(m: RingerMode): String = when (m) {
    RingerMode.Silent -> stringResource(R.string.ringer_silent)
    RingerMode.Vibrate -> stringResource(R.string.ringer_vibrate)
    RingerMode.Normal -> stringResource(R.string.ringer_normal)
}

@Composable
private fun UnlockIcon() {
    var unlocked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(260)
        unlocked = true
    }
    Crossfade(unlocked, label = "lock") { o ->
        Icon(if (o) Icons.Filled.LockOpen else Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(17.dp))
    }
}

// ---------------------------------------------------------------- expanded

@Composable
private fun ExpandedContent(item: Island, ctl: IslandController, geo: Geometry, modifier: Modifier) {
    val topPad = geo.idleH - 4.dp
    when (item) {
        is Island.Notification -> NotificationExpanded(item, ctl, modifier, topPad)
        is Island.Call -> CallExpanded(item, ctl, modifier, topPad)
        is Island.Media -> MediaExpanded(item, ctl, modifier, topPad)
        is Island.Timer -> TimerExpanded(item, modifier, topPad)
        is Island.Progress -> ProgressExpanded(item, modifier, topPad)
        is Island.Navigation -> NavExpanded(item, modifier, topPad)
        is Island.Torch -> TorchExpanded(item, ctl, modifier, topPad)
        is Island.Unread -> UnreadExpanded(item, ctl, modifier, topPad)
        else -> Unit
    }
}

@Composable
private fun NotificationExpanded(n: Island.Notification, ctl: IslandController, modifier: Modifier, topPad: Dp) {
    Column(modifier.padding(start = 18.dp, end = 18.dp, top = topPad, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(60.dp)) {
            RoundedImage(n.appIcon, 44.dp, 11.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(n.appName, color = Gray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    n.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    n.text,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (n.largeIcon != null) {
                Spacer(Modifier.width(10.dp))
                RoundedImage(n.largeIcon, 40.dp, 20.dp)
            }
        }
        val replyTo = ctl.replyTo
        if (replyTo != null) {
            Spacer(Modifier.height(10.dp))
            ReplyField(ctl)
        } else if (n.actions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                n.actions.forEach { a ->
                    ActionPill(a, Modifier.weight(1f), height = 36.dp) { ctl.runAction(a) }
                }
            }
        }
    }
}

@Composable
private fun ReplyField(ctl: IslandController) {
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(250) // نستنى النافذة تبقى قابلة للتركيز
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Panel)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Blue),
            modifier = Modifier.weight(1f).focusRequester(focus),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) Text(stringResource(R.string.reply_hint), color = Gray, fontSize = 15.sp)
                    inner()
                }
            },
        )
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (text.isBlank()) Panel else Blue)
                .tap {
                    if (text.isNotBlank()) {
                        keyboard?.hide()
                        ctl.sendReply(text.trim())
                    }
                },
            contentAlignment = Alignment.Center,
        ) { SendIcon(Modifier.size(16.dp)) }
    }
}

@Composable
private fun CallExpanded(c: Island.Call, ctl: IslandController, modifier: Modifier, topPad: Dp) {
    Column(modifier.padding(start = 18.dp, end = 18.dp, top = topPad, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundedImage(c.avatar, 40.dp, 20.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    c.name,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!c.incoming && c.startedAt > 0L) {
                    CallTimer(c.startedAt, 13.sp)
                } else {
                    Text(c.status, color = Gray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (c.actions.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                c.actions.take(3).forEach { a ->
                    ActionPill(a, Modifier.weight(1f)) { ctl.fire(a.intent) }
                }
            }
        }
    }
}

@Composable
private fun MediaExpanded(m: Island.Media, ctl: IslandController, modifier: Modifier, topPad: Dp) {
    val accent by animateColorAsState(m.accent, tween(500), label = "accent")
    Column(modifier.padding(start = 18.dp, end = 18.dp, top = topPad, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundedImage(m.art, 52.dp, 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    m.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(m.artist, color = Gray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            EqualizerBars(m.playing, accent)
        }
        Spacer(Modifier.height(10.dp))
        MediaProgress(m, accent) { f -> ctl.seek(m, f) }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ControlButton({ m.transport?.skipToPrevious() }) { SkipIcon(forward = false, Modifier.size(20.dp)) }
            ControlButton({ if (m.playing) m.transport?.pause() else m.transport?.play() }) {
                PlayPauseIcon(m.playing, Modifier.size(24.dp))
            }
            ControlButton({ m.transport?.skipToNext() }) { SkipIcon(forward = true, Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun MediaProgress(m: Island.Media, accent: Color, onSeek: (Float) -> Unit) {
    if (m.duration <= 0L) {
        Spacer(Modifier.height(18.dp))
        return
    }
    val tick by rememberTicker(500, elapsed = true)
    val pos = if (m.playing) {
        (m.position + ((tick - m.updateTime) * m.speed).toLong()).coerceIn(0L, m.duration)
    } else {
        m.position.coerceIn(0L, m.duration)
    }
    val frac = (pos.toFloat() / m.duration).coerceIn(0f, 1f)
    val seek by rememberUpdatedState(onSeek)
    Column {
        // اضغط في أي مكان على الشريط عشان تقدّم/ترجّع
        Box(
            Modifier
                .fillMaxWidth()
                .height(14.dp)
                .pointerInput(m.duration) {
                    detectTapGestures { o -> seek(o.x / size.width) }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0x40FFFFFF)),
            ) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(accent))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmt(pos), color = Gray, fontSize = 10.sp)
            Text("-" + fmt(m.duration - pos), color = Gray, fontSize = 10.sp)
        }
    }
}

@Composable
private fun TimerExpanded(t: Island.Timer, modifier: Modifier, topPad: Dp) {
    Row(
        modifier.padding(start = 18.dp, end = 18.dp, top = topPad, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(Orange.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Timer, null, tint = Orange, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(t.title, color = Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            TimerText(t, Orange, 30.sp, FontWeight.Light)
        }
    }
}

@Composable
private fun ProgressExpanded(p: Island.Progress, modifier: Modifier, topPad: Dp) {
    Row(
        modifier.padding(start = 18.dp, end = 18.dp, top = topPad, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundedImage(p.appIcon, 42.dp, 21.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    p.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                if (!p.indeterminate) {
                    Text("${(p.fraction * 100).toInt()}%", color = Green, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0x33FFFFFF)),
            ) {
                if (p.indeterminate) {
                    val t = rememberInfiniteTransition(label = "indet")
                    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "x")
                    Canvas(Modifier.fillMaxSize()) {
                        val segW = size.width * 0.3f
                        drawRect(Green, Offset((size.width + segW) * x - segW, 0f), Size(segW, size.height))
                    }
                } else {
                    Box(Modifier.fillMaxWidth(p.fraction).fillMaxHeight().background(Green))
                }
            }
        }
    }
}

@Composable
private fun NavExpanded(n: Island.Navigation, modifier: Modifier, topPad: Dp) {
    Row(
        modifier.padding(start = 18.dp, end = 18.dp, top = topPad, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (n.icon != null) {
            RoundedImage(n.icon, 50.dp, 10.dp)
        } else {
            Icon(Icons.Filled.Navigation, null, tint = Blue, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(n.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (n.text.isNotEmpty()) {
                Text(n.text, color = Gray, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (n.appIcon != null) {
            Spacer(Modifier.width(8.dp))
            RoundedImage(n.appIcon, 22.dp, 11.dp)
        }
    }
}

@Composable
private fun TorchExpanded(t: Island.Torch, ctl: IslandController, modifier: Modifier, topPad: Dp) {
    Row(
        modifier.padding(start = 18.dp, end = 18.dp, top = topPad, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Yellow.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.FlashlightOn, null, tint = Yellow, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(R.string.torch_on), color = Color.White, fontSize = 15.sp,
            fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(Yellow)
                .tap { ctl.torchOff(t) }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.torch_off), color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
    }
}

// ----------------------------------------------------------------- widgets

@Composable
private fun ControlButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.size(44.dp).tap(onClick), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun ActionPill(a: IslandAction, modifier: Modifier, height: Dp = 40.dp, onClick: () -> Unit) {
    val bg = when (a.style) {
        ActionStyle.Positive -> Green
        ActionStyle.Negative -> Red
        ActionStyle.Neutral -> Panel
    }
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(bg)
            .tap(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            a.label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun RoundedImage(img: ImageBitmap?, size: Dp, radius: Dp) {
    val m = Modifier.size(size).clip(RoundedCornerShape(radius))
    if (img != null) {
        Image(bitmap = img, contentDescription = null, modifier = m, contentScale = ContentScale.Crop)
    } else {
        Box(m.background(Panel))
    }
}

@Composable
private fun EqualizerBars(playing: Boolean, color: Color) {
    val real = playing && AudioVisualizer.active
    val targets: List<Float> = if (real) {
        // صوت حقيقي: كل عمود = نطاق ترددات (باص ← حاد)
        val lv = AudioVisualizer.levels
        List(AudioVisualizer.BANDS) { i -> 0.12f + 0.88f * lv.getOrElse(i) { 0f } }
    } else if (playing) {
        // بدون إذن الصوت: حركة عشوائية ناعمة بدل الحركة المتكررة الثابتة
        var tick by remember { mutableStateOf(0) }
        LaunchedEffect(Unit) {
            while (true) {
                kotlinx.coroutines.delay(150)
                tick++
            }
        }
        remember(tick) { List(4) { 0.3f + 0.7f * kotlin.random.Random.nextFloat() } }
    } else {
        listOf(0.22f, 0.22f, 0.22f, 0.22f)
    }
    val spec = if (real) spring<Float>(dampingRatio = 0.75f, stiffness = 1400f) else spring(dampingRatio = 0.55f, stiffness = 260f)
    val hs = targets.mapIndexed { i, t ->
        val v by animateFloatAsState(t, spec, label = "bar$i")
        v
    }
    Row(
        Modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        hs.forEach { f ->
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight(f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun PulsingDot(color: Color) {
    val t = rememberInfiniteTransition(label = "pulse")
    val a by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pa")
    Box(Modifier.size(9.dp).alpha(a).clip(CircleShape).background(color))
}

@Composable
private fun ProgressRing(p: Island.Progress, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "ring")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "spin")
    Canvas(modifier) {
        val stroke = 2.5.dp.toPx()
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(Color(0x33FFFFFF), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
        if (p.indeterminate) {
            drawArc(Green, spin, 90f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        } else {
            drawArc(Green, -90f, 360f * p.fraction, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun BatteryGlyph(level: Int, color: Color) {
    Canvas(Modifier.size(24.dp, 12.dp)) {
        val stroke = 1.2.dp.toPx()
        val capW = size.width * 0.08f
        val bodyW = size.width - capW - 1.dp.toPx()
        val r = size.height * 0.3f
        drawRoundRect(color.copy(alpha = 0.45f), Offset(stroke / 2, stroke / 2), Size(bodyW - stroke, size.height - stroke), CornerRadius(r), style = Stroke(stroke))
        val inset = stroke * 1.9f
        val fillW = (bodyW - inset * 2) * (level.coerceIn(0, 100) / 100f)
        drawRoundRect(color, Offset(inset, inset), Size(fillW.coerceAtLeast(1f), size.height - inset * 2), CornerRadius(r * 0.6f))
        drawRoundRect(color.copy(alpha = 0.45f), Offset(bodyW + 1.dp.toPx(), size.height * 0.32f), Size(capW, size.height * 0.36f), CornerRadius(capW / 2))
    }
}

@Composable
private fun TimerText(t: Island.Timer, color: Color, size: TextUnit, weight: FontWeight = FontWeight.SemiBold) {
    val now by rememberTicker(250, elapsed = false)
    val txt = t.staticText ?: fmt(if (t.countDown) t.base - now else now - t.base)
    Text(txt, color = color, fontSize = size, fontWeight = weight, maxLines = 1)
}

@Composable
private fun CallTimer(startedAt: Long, size: TextUnit) {
    val now by rememberTicker(1000, elapsed = false)
    Text(fmt(now - startedAt), color = Green, fontSize = size, fontWeight = FontWeight.Medium, maxLines = 1)
}

@Composable
private fun rememberTicker(intervalMs: Long, elapsed: Boolean): State<Long> {
    fun clock() = if (elapsed) SystemClock.elapsedRealtime() else System.currentTimeMillis()
    val state = remember { mutableLongStateOf(clock()) }
    LaunchedEffect(intervalMs, elapsed) {
        while (true) {
            state.longValue = clock()
            delay(intervalMs)
        }
    }
    return state
}

private fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
    else String.format(Locale.US, "%02d:%02d", m, sec)
}

// ------------------------------------------------------------------- icons

@Composable
private fun BoltIcon(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.62f, 0f)
            lineTo(w * 0.15f, h * 0.56f)
            lineTo(w * 0.47f, h * 0.56f)
            lineTo(w * 0.38f, h)
            lineTo(w * 0.85f, h * 0.40f)
            lineTo(w * 0.53f, h * 0.40f)
            close()
        }
        drawPath(p, color)
    }
}

@Composable
private fun SendIcon(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, h / 2f)
            lineTo(0f, h)
            lineTo(w * 0.18f, h / 2f)
            close()
        }
        drawPath(p, Color.White)
    }
}

@Composable
private fun PlayPauseIcon(playing: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (playing) {
            val bar = Size(w * 0.28f, h)
            val r = CornerRadius(2.dp.toPx())
            drawRoundRect(Color.White, Offset(w * 0.14f, 0f), bar, r)
            drawRoundRect(Color.White, Offset(w * 0.58f, 0f), bar, r)
        } else {
            val p = Path().apply {
                moveTo(w * 0.15f, 0f)
                lineTo(w, h / 2f)
                lineTo(w * 0.15f, h)
                close()
            }
            drawPath(p, Color.White)
        }
    }
}

@Composable
private fun SkipIcon(forward: Boolean, modifier: Modifier) {
    Canvas(modifier) { drawSkip(forward, Color.White) }
}

private fun DrawScope.drawSkip(forward: Boolean, color: Color) {
    val w = size.width
    val h = size.height
    val r = CornerRadius(1.5.dp.toPx())
    val p = Path()
    if (forward) {
        p.moveTo(0f, 0f); p.lineTo(w * 0.78f, h / 2f); p.lineTo(0f, h); p.close()
        drawPath(p, color)
        drawRoundRect(color, Offset(w * 0.82f, 0f), Size(w * 0.16f, h), r)
    } else {
        p.moveTo(w, 0f); p.lineTo(w * 0.22f, h / 2f); p.lineTo(w, h); p.close()
        drawPath(p, color)
        drawRoundRect(color, Offset(w * 0.02f, 0f), Size(w * 0.16f, h), r)
    }
}

// ضغطة بدون ripple
@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return this.clickable(interactionSource = source, indication = null, onClick = onClick)
}

// ----------------------------------------------------------------- unread

/** أيقونات التطبيقات فوق بعض (زي iOS) + عدد الرسائل. */
@Composable
private fun UnreadCompact(u: Island.Unread, geo: Geometry, modifier: Modifier) {
    val icons = u.apps.take(3)
    val iconSize = 18.dp
    val step = 10.dp
    Row(modifier.padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(iconSize + step * (icons.size - 1)).height(iconSize)) {
            // الأحدث فوق
            icons.asReversed().forEachIndexed { revIdx, app ->
                val i = icons.size - 1 - revIdx
                Box(
                    Modifier
                        .padding(start = step * i)
                        .size(iconSize)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(1.5.dp, Color.Black, CircleShape),
                ) {
                    if (app.icon != null) {
                        Image(app.icon, null, Modifier.fillMaxSize().clip(CircleShape))
                    } else {
                        Box(Modifier.fillMaxSize().background(Panel))
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        UnreadBadge(u.total, u.missedCalls > 0)
    }
}

/** شارة العدد: حمرا بأيقونة سماعة لو فيه مكالمة فائتة. */
@Composable
private fun UnreadBadge(count: Int, missed: Boolean, big: Boolean = false) {
    val h = if (big) 22.dp else 18.dp
    Row(
        Modifier
            .height(h)
            .widthIn(min = h)
            .clip(RoundedCornerShape(50))
            .background(Red)
            .padding(horizontal = if (big) 7.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (missed) {
            Icon(Icons.Filled.Call, null, tint = Color.White, modifier = Modifier.size(if (big) 12.dp else 10.dp))
            Spacer(Modifier.width(2.dp))
        }
        Text(
            if (count > 99) "99+" else count.toString(),
            color = Color.White,
            fontSize = if (big) 12.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun UnreadExpanded(u: Island.Unread, ctl: IslandController, modifier: Modifier, topPad: Dp) {
    Column(modifier.padding(start = 14.dp, end = 14.dp, top = topPad, bottom = 6.dp)) {
        Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.unread_title),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.unread_hide),
                color = Gray,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { ctl.hideUnread() }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        u.apps.take(4).forEach { app ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { ctl.openUnread(app) }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundedImage(app.icon, 36.dp, 10.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        app.appName,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (app.missedCall && app.preview.isBlank()) stringResource(R.string.unread_missed_call) else app.preview,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                UnreadBadge(app.count, app.missedCall, big = true)
            }
        }
    }
}
