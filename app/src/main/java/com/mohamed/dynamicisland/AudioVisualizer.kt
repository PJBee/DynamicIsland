package com.mohamed.dynamicisland

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow

/**
 * أعمدة الموسيقى الحقيقية: بنقرا طيف الصوت الخارج من الموبايل (output mix، session 0)
 * ونقسّمه لـ 4 نطاقات (باص / وسط منخفض / وسط عالي / حاد).
 *
 * محتاج إذن RECORD_AUDIO لأن أندرويد بيشترطه لأي Visualizer، لكن مفيش أي تسجيل من المايك
 * ولا حفظ لأي صوت — بس أرقام قوة كل نطاق بتتحسب لحظيًا وتتنسي.
 */
object AudioVisualizer {

    const val BANDS = 4

    /** مستوى كل عمود من 0 لـ 1. */
    var levels by mutableStateOf(FloatArray(BANDS))
        private set

    /** true لما بيانات حقيقية بتوصل فعلًا (غير كده الواجهة بتستخدم الأنيميشن العادي). */
    var active by mutableStateOf(false)
        private set

    private var viz: Visualizer? = null
    private val main = Handler(Looper.getMainLooper())

    // حدود النطاقات بالهرتز
    private val edges = floatArrayOf(40f, 160f, 600f, 2400f, 9000f)

    private val smooth = FloatArray(BANDS)
    private val peak = FloatArray(BANDS) { 1f }
    /** متوسط الصوت القريب لكل نطاق — الضربة = اللي فوق المتوسط. */
    private val avg = FloatArray(BANDS)
    private var lastData = 0L

    fun hasPermission(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** يشتغل لو الإعداد مفعّل والإذن ممنوح، ويقف غير كده. آمن تناديه كتير. */
    fun sync(ctx: Context, shouldRun: Boolean) {
        if (shouldRun && IslandSettings.realVisualizer && hasPermission(ctx)) start() else stop()
    }

    private fun start() {
        if (viz != null) return
        val v = runCatching { Visualizer(0) }.getOrNull() ?: return
        runCatching {
            v.enabled = false
            v.captureSize = Visualizer.getCaptureSizeRange()[1]
            v.scalingMode = Visualizer.SCALING_MODE_NORMALIZED
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(vz: Visualizer?, waveform: ByteArray?, samplingRate: Int) = Unit
                    override fun onFftDataCapture(vz: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                        if (fft != null) process(fft, samplingRate)
                    }
                },
                Visualizer.getMaxCaptureRate(),
                false,
                true,
            )
            v.enabled = true
            viz = v
            // لو مفيش بيانات خلال ثانية (جهاز بيمنع الـ Visualizer) نرجع للأنيميشن العادي
            main.postDelayed(watchdog, 1200)
        }.onFailure {
            runCatching { v.release() }
        }
    }

    fun stop() {
        main.removeCallbacks(watchdog)
        viz?.let { v -> runCatching { v.enabled = false }; runCatching { v.release() } }
        viz = null
        smooth.fill(0f)
        peak.fill(1f)
        avg.fill(0f)
        active = false
        levels = FloatArray(BANDS)
    }

    private val watchdog = object : Runnable {
        override fun run() {
            if (viz == null) return
            if (System.currentTimeMillis() - lastData > 1500) active = false
            main.postDelayed(this, 1200)
        }
    }

    /** بيتنادى من thread النظام. بنحسب ونرفع النتيجة للـ main thread. */
    private fun process(fft: ByteArray, samplingRateMilliHz: Int) {
        val n = fft.size
        if (n < 8) return
        val sr = samplingRateMilliHz / 1000f
        val binHz = sr / n
        val out = FloatArray(BANDS)
        var total = 0f

        for (b in 0 until BANDS) {
            val from = max(1, (edges[b] / binHz).toInt())
            val to = minOf(n / 2 - 1, (edges[b + 1] / binHz).toInt())
            var sum = 0f
            var cnt = 0
            var k = from
            while (k <= to) {
                val re = fft[2 * k].toFloat()
                val im = fft[2 * k + 1].toFloat()
                sum += hypot(re, im)
                cnt++
                k++
            }
            val mag = if (cnt > 0) sum / cnt else 0f
            out[b] = mag
            total += mag
        }

        // صمت تقريبًا (الموسيقى واقفة أو الصوت صفر)
        val silent = total < 0.6f

        for (b in 0 until BANDS) {
            val m = out[b]
            // أعلى قيمة بتنسى ببطء (≈ 7 ثواني) = تحكم تلقائي في الكسب
            peak[b] = max(peak[b] * 0.995f, max(m, 1f))
            // المتوسط القريب (≈ نص ثانية)
            avg[b] = avg[b] * 0.88f + m * 0.12f

            val target = if (silent) 0f else {
                // الضربة: قد إيه الصوت دلوقتي أعلى من المتوسط
                val base = avg[b] * 0.85f
                val onset = ((m - base) / (peak[b] - base + 1e-3f)).coerceIn(0f, 1f)
                // مستوى الصوت نفسه، بمنحنى بيخلّي الصوت الهادي واطي
                val level = (m / peak[b]).coerceIn(0f, 1f).pow(2f)
                (0.7f * onset + 0.3f * level).pow(1.3f).coerceIn(0f, 1f)
            }
            // طلعة سريعة جدًا مع الضربة، ونزول أسرع من الأول عشان يلحق الضربة الجاية
            val k = if (target > smooth[b]) 0.8f else 0.35f
            smooth[b] += (target - smooth[b]) * k
        }

        lastData = System.currentTimeMillis()
        val snapshot = smooth.copyOf()
        main.post {
            if (viz == null) return@post
            levels = snapshot
            active = true
        }
    }
}
