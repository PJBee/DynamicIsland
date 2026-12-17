package com.mohamed.dynamicisland

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper

/**
 * أحداث النظام: الشحن والبطارية، البلوتوث، الصامت/الاهتزاز، الكشاف، الكاميرا/المايك، فتح القفل.
 */
@SuppressLint("MissingPermission")
class SystemWatchers(private val ctx: Context, private val ctl: IslandController) {

    private val handler = Handler(Looper.getMainLooper())
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private val camera = ctx.getSystemService(CameraManager::class.java)
    private val keyguard = ctx.getSystemService(KeyguardManager::class.java)

    private var lastPlugged: Boolean? = null
    private var lastLevel = -1
    private val btBattery = HashMap<String, Int>()
    private val camerasInUse = HashSet<String>()
    private var torchOn = false
    private var micInUse = false
    private var started = false

    private companion object {
        const val ACTION_BT_BATTERY = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val EXTRA_BT_BATTERY = "android.bluetooth.device.extra.BATTERY_LEVEL"
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            runCatching {
                when (i.action) {
                    Intent.ACTION_BATTERY_CHANGED -> onBattery(i)
                    AudioManager.RINGER_MODE_CHANGED_ACTION -> if (!isInitialStickyBroadcast) onRinger(i)
                    BluetoothDevice.ACTION_ACL_CONNECTED -> onBt(i, true)
                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> onBt(i, false)
                    ACTION_BT_BATTERY -> onBtBattery(i)
                    Intent.ACTION_USER_PRESENT ->
                        if (IslandSettings.showUnlock) ctl.postTransient(Island.Unlock(), 1_300, false)
                }
            }
        }
    }

    private val availability = object : CameraManager.AvailabilityCallback() {
        override fun onCameraAvailable(cameraId: String) {
            camerasInUse.remove(cameraId)
            pushPrivacy()
        }

        override fun onCameraUnavailable(cameraId: String) {
            camerasInUse.add(cameraId)
            pushPrivacy()
        }
    }

    private val torch = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            torchOn = enabled
            if (enabled && IslandSettings.showTorch) ctl.putOngoing(Island.Torch(cameraId))
            else if (!enabled) ctl.removeOngoing("torch")
            pushPrivacy()
        }
    }

    private val recording = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
            micInUse = !configs.isNullOrEmpty()
            pushPrivacy()
        }
    }

    fun start() {
        if (started) return
        started = true
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(ACTION_BT_BATTERY)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        // بث النظام بيوصل لأي receiver؛ EXPORTED عشان بث البلوتوث (من عملية البلوتوث)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.registerReceiver(receiver, f, Context.RECEIVER_EXPORTED)
        } else {
            ctx.registerReceiver(receiver, f)
        }
        runCatching { camera.registerAvailabilityCallback(availability, handler) }
        runCatching { camera.registerTorchCallback(torch, handler) }
        runCatching {
            audio.registerAudioRecordingCallback(recording, handler)
            micInUse = audio.activeRecordingConfigurations.isNotEmpty()
        }
        pushPrivacy()
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { ctx.unregisterReceiver(receiver) }
        runCatching { camera.unregisterAvailabilityCallback(availability) }
        runCatching { camera.unregisterTorchCallback(torch) }
        runCatching { audio.unregisterAudioRecordingCallback(recording) }
        handler.removeCallbacksAndMessages(null)
        ctl.removeOngoing("torch")
        ctl.removeOngoing("privacy")
    }

    /** بيتنادى لما الإعدادات تتغير. */
    fun refresh() = pushPrivacy()

    private fun pushPrivacy() {
        // الكشاف بيحجز الكاميرا في أجهزة كتير فبنتجاهلها وهو شغال
        val cam = camerasInUse.isNotEmpty() && !torchOn
        if (IslandSettings.showPrivacy && (cam || micInUse)) {
            ctl.putOngoing(Island.Privacy(cam, micInUse))
        } else {
            ctl.removeOngoing("privacy")
        }
    }

    private fun onBattery(i: Intent) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level < 0 || scale <= 0) return
        val pct = level * 100 / scale
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val prevPlugged = lastPlugged
        val prevLevel = lastLevel
        lastPlugged = plugged
        lastLevel = pct
        if (prevPlugged == null) return // أول قراءة (sticky)

        if (plugged != prevPlugged) {
            if (IslandSettings.showCharging) ctl.postTransient(Island.Charging(pct, plugged), 3_500, false)
            return
        }
        if (plugged && pct == 100 && prevLevel in 0..99 && IslandSettings.showCharging) {
            ctl.postTransient(Island.Charging(100, plugged = true, full = true), 3_500, false)
        }
        if (!plugged && pct < prevLevel && pct in setOf(20, 10, 5) && IslandSettings.showLowBattery) {
            ctl.postTransient(Island.LowBattery(pct), 3_500, false)
        }
    }

    private fun onRinger(i: Intent) {
        if (!IslandSettings.showRinger) return
        val mode = when (i.getIntExtra(AudioManager.EXTRA_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL)) {
            AudioManager.RINGER_MODE_SILENT -> RingerMode.Silent
            AudioManager.RINGER_MODE_VIBRATE -> RingerMode.Vibrate
            else -> RingerMode.Normal
        }
        ctl.postTransient(Island.Ringer(mode), 2_000, false)
    }

    /** قبل أندرويد 12 إذن البلوتوث القديم بيتمنح لوحده. */
    private fun hasBtPerm() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private fun deviceOf(i: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION") i.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
        }

    private fun onBt(i: Intent, connected: Boolean) {
        if (!IslandSettings.showBluetooth) return
        val d = deviceOf(i) ?: return
        val perm = hasBtPerm()
        val kind = if (!perm) BtKind.Other else when (runCatching { d.bluetoothClass?.majorDeviceClass }.getOrNull()) {
            BluetoothClass.Device.Major.AUDIO_VIDEO -> BtKind.Headphones
            BluetoothClass.Device.Major.WEARABLE -> BtKind.Watch
            else -> BtKind.Other
        }
        // نعرض السماعات والساعات بس (مش العربية ولا الكمبيوتر)
        if (perm && kind == BtKind.Other) return
        val name = if (!perm) null else runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) d.alias ?: d.name else d.name
        }.getOrNull()
        val address = d.address
        if (!connected) btBattery.remove(address)
        // ثانية ونص عشان نلحق نسبة البطارية لو السماعة بتبعتها
        handler.postDelayed({
            ctl.postTransient(
                Island.Bluetooth(address, name ?: ctx.getString(R.string.bt_device), connected, btBattery[address], kind),
                3_000,
                false,
            )
        }, if (connected) 1_500 else 0)
    }

    private fun onBtBattery(i: Intent) {
        val d = deviceOf(i) ?: return
        val level = i.getIntExtra(EXTRA_BT_BATTERY, -1)
        if (level >= 0) btBattery[d.address] = level
    }

    @Suppress("unused")
    private fun isLocked(): Boolean = keyguard.isKeyguardLocked
}
