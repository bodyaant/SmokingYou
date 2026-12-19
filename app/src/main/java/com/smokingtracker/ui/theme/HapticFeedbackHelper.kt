package com.smokingtracker.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat

val LocalVibrationEnabled = compositionLocalOf { true }

enum class MindfulBreathPhase {
    INHALE,
    HOLD,
    EXHALE,
}

data class MindfulBreathStep(
    val phase: MindfulBreathPhase,
    val stepInPhase: Int,
)

object HapticFeedbackHelper {

    const val MINDFUL_BREATH_CYCLE_SECONDS = 15
    const val MINDFUL_BREATH_PHASE_SECONDS = 5
    const val MIN_SCRUB_TICK_INTERVAL_NS = 32_000_000L

    private data class VibratorCapabilities(
        val hasVibrator: Boolean,
        val hasAmplitudeControl: Boolean,
        val supportsClick: Boolean,
        val supportsTick: Boolean,
        val supportsDoubleClick: Boolean,
        val supportsPrimitiveClick: Boolean,
        val supportsPrimitiveTick: Boolean,
        val supportsPrimitiveQuickRise: Boolean,
        val supportsPrimitiveSlowRise: Boolean,
        val supportsPrimitiveLowTick: Boolean,
        val supportsPrimitiveThud: Boolean,
        val supportsEnvelope: Boolean,
        val envelopeMaxSize: Int,
        val envelopeMinControlPointDurationMs: Long,
        val envelopeMaxControlPointDurationMs: Long,
        val envelopeMaxDurationMs: Long,
    )

    @Volatile
    private var cachedVibrator: Vibrator? = null

    @Volatile
    private var cachedCapabilitiesVibrator: Vibrator? = null

    @Volatile
    private var cachedCapabilities: VibratorCapabilities? = null

    @Volatile
    private var cachedTouchAttributes: Any? = null

    @Volatile
    private var lastLightTickNanos: Long? = null

    internal fun shouldEmitScrubTick(
        nowNanos: Long,
        lastTickNanos: Long?,
        minIntervalNanos: Long = MIN_SCRUB_TICK_INTERVAL_NS,
    ): Boolean {
        if (lastTickNanos == null) return true
        return (nowNanos - lastTickNanos) >= minIntervalNanos
    }

    fun resolveMindfulBreathStep(elapsedSeconds: Int): MindfulBreathStep {
        val cycleSec = elapsedSeconds.coerceAtLeast(0) % MINDFUL_BREATH_CYCLE_SECONDS
        return when (cycleSec) {
            in 0 until MINDFUL_BREATH_PHASE_SECONDS ->
                MindfulBreathStep(MindfulBreathPhase.INHALE, cycleSec)
            in MINDFUL_BREATH_PHASE_SECONDS until (MINDFUL_BREATH_PHASE_SECONDS * 2) ->
                MindfulBreathStep(MindfulBreathPhase.HOLD, cycleSec - MINDFUL_BREATH_PHASE_SECONDS)
            else ->
                MindfulBreathStep(MindfulBreathPhase.EXHALE, cycleSec - (MINDFUL_BREATH_PHASE_SECONDS * 2))
        }
    }

    private fun getVibrator(context: Context): Vibrator? {
        cachedVibrator?.let { return it }
        return try {
            val appContext = context.applicationContext ?: context
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (resolved != null) {
                cachedVibrator = resolved
            }
            resolved
        } catch (_: Exception) {
            null
        }
    }

    private fun getCapabilities(vibrator: Vibrator): VibratorCapabilities {
        val existing = cachedCapabilities
        if (existing != null && cachedCapabilitiesVibrator === vibrator) {
            return existing
        }
        val computed = queryCapabilities(vibrator)
        cachedCapabilitiesVibrator = vibrator
        cachedCapabilities = computed
        return computed
    }

    private fun queryCapabilities(vibrator: Vibrator): VibratorCapabilities {
        val hasVibrator = runCatching { vibrator.hasVibrator() }.getOrDefault(false)
        if (!hasVibrator) {
            return VibratorCapabilities(
                hasVibrator = false,
                hasAmplitudeControl = false,
                supportsClick = false,
                supportsTick = false,
                supportsDoubleClick = false,
                supportsPrimitiveClick = false,
                supportsPrimitiveTick = false,
                supportsPrimitiveQuickRise = false,
                supportsPrimitiveSlowRise = false,
                supportsPrimitiveLowTick = false,
                supportsPrimitiveThud = false,
                supportsEnvelope = false,
                envelopeMaxSize = 0,
                envelopeMinControlPointDurationMs = 0L,
                envelopeMaxControlPointDurationMs = 0L,
                envelopeMaxDurationMs = 0L,
            )
        }

        val hasAmplitude = runCatching { vibrator.hasAmplitudeControl() }.getOrDefault(false)

        var supportsClick = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        var supportsTick = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        var supportsDoubleClick = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val effectSupport = queryPredefinedEffectsR(vibrator)
            supportsClick = effectSupport[0]
            supportsTick = effectSupport[1]
            supportsDoubleClick = effectSupport[2]
        }

        val rPrimitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            queryPrimitivesR(vibrator)
        } else {
            BooleanArray(4)
        }

        val sPrimitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            queryPrimitivesS(vibrator)
        } else {
            BooleanArray(2)
        }

        val envelopeSpecs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            queryEnvelopeSpecsBaklava(vibrator)
        } else {
            null
        }

        return VibratorCapabilities(
            hasVibrator = true,
            hasAmplitudeControl = hasAmplitude,
            supportsClick = supportsClick,
            supportsTick = supportsTick,
            supportsDoubleClick = supportsDoubleClick,
            supportsPrimitiveClick = rPrimitives[0],
            supportsPrimitiveTick = rPrimitives[1],
            supportsPrimitiveQuickRise = rPrimitives[2],
            supportsPrimitiveSlowRise = rPrimitives[3],
            supportsPrimitiveLowTick = sPrimitives[0],
            supportsPrimitiveThud = sPrimitives[1],
            supportsEnvelope = envelopeSpecs != null,
            envelopeMaxSize = envelopeSpecs?.maxSize ?: 0,
            envelopeMinControlPointDurationMs = envelopeSpecs?.minSegmentMs ?: 0L,
            envelopeMaxControlPointDurationMs = envelopeSpecs?.maxSegmentMs ?: 0L,
            envelopeMaxDurationMs = envelopeSpecs?.maxDurationMs ?: 0L,
        )
    }

    private data class EnvelopeSpecs(
        val maxSize: Int,
        val minSegmentMs: Long,
        val maxSegmentMs: Long,
        val maxDurationMs: Long,
    )

    @RequiresApi(Build.VERSION_CODES.R)
    private fun queryPredefinedEffectsR(vibrator: Vibrator): BooleanArray {
        return runCatching {
            val status = vibrator.areEffectsSupported(
                VibrationEffect.EFFECT_CLICK,
                VibrationEffect.EFFECT_TICK,
                VibrationEffect.EFFECT_DOUBLE_CLICK,
            )
            BooleanArray(3) { idx ->
                status.getOrElse(idx) { Vibrator.VIBRATION_EFFECT_SUPPORT_UNKNOWN } !=
                    Vibrator.VIBRATION_EFFECT_SUPPORT_NO
            }
        }.getOrElse {
            BooleanArray(3) { true }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun queryPrimitivesR(vibrator: Vibrator): BooleanArray {
        return runCatching {
            vibrator.arePrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                VibrationEffect.Composition.PRIMITIVE_SLOW_RISE,
            )
        }.getOrElse {
            BooleanArray(4) { false }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun queryPrimitivesS(vibrator: Vibrator): BooleanArray {
        return runCatching {
            vibrator.arePrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                VibrationEffect.Composition.PRIMITIVE_THUD,
            )
        }.getOrElse {
            BooleanArray(2) { false }
        }
    }

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun queryEnvelopeSpecsBaklava(vibrator: Vibrator): EnvelopeSpecs? {
        return runCatching {
            if (!vibrator.areEnvelopeEffectsSupported()) return@runCatching null
            val info = vibrator.envelopeEffectInfo
            if (info.maxSize <= 0 || info.maxDurationMillis <= 0L) return@runCatching null
            EnvelopeSpecs(
                maxSize = info.maxSize,
                minSegmentMs = info.minControlPointDurationMillis,
                maxSegmentMs = info.maxControlPointDurationMillis,
                maxDurationMs = info.maxDurationMillis,
            )
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun getTouchAttributes(): VibrationAttributes {
        val existing = cachedTouchAttributes as? VibrationAttributes
        if (existing != null) return existing
        val created = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH)
        cachedTouchAttributes = created
        return created
    }

    private fun Vibrator.vibrateTouch(effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrate(effect, getTouchAttributes())
        } else {
            @Suppress("DEPRECATION")
            vibrate(effect)
        }
    }

    private fun isSystemTouchHapticEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // VibrationAttributes.USAGE_TOUCH obeys Android's Touch Feedback setting natively.
            return true
        }
        return runCatching {
            @Suppress("DEPRECATION")
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1,
            ) != 0
        }.getOrDefault(true)
    }

    private inline fun withCapableVibrator(
        isVibrationEnabled: Boolean,
        haptic: HapticFeedback?,
        context: Context?,
        fallbackType: HapticFeedbackType?,
        block: (Vibrator, VibratorCapabilities) -> Unit,
    ) {
        if (!isVibrationEnabled) return
        try {
            if (context != null && !isSystemTouchHapticEnabled(context)) return
            val vibrator = context?.let { getVibrator(it) }
            if (vibrator != null) {
                val caps = getCapabilities(vibrator)
                if (caps.hasVibrator) {
                    block(vibrator, caps)
                    return
                }
            }
            if (fallbackType != null) {
                haptic?.performHapticFeedback(fallbackType)
            }
        } catch (_: Exception) {
            if (fallbackType != null) {
                haptic?.performHapticFeedback(fallbackType)
            }
        }
    }

    private fun canFitEnvelope(
        caps: VibratorCapabilities,
        points: Int,
        minSegMs: Long,
        maxSegMs: Long,
        totalMs: Long,
    ): Boolean {
        return caps.supportsEnvelope &&
            caps.envelopeMaxSize >= points &&
            caps.envelopeMinControlPointDurationMs <= minSegMs &&
            caps.envelopeMaxControlPointDurationMs >= maxSegMs &&
            caps.envelopeMaxDurationMs >= totalMs
    }

    fun cancel(context: Context?) {
        try {
            context?.let { getVibrator(it) }?.cancel()
        } catch (_: Exception) {
            // Ignore hardware cancellation errors
        }
    }

    // --- Layer 1: Standard UI haptics (action-oriented system constants) ---

    fun performTick(isVibrationEnabled: Boolean, haptic: HapticFeedback) {
        if (!isVibrationEnabled) return
        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    fun performLightTick(isVibrationEnabled: Boolean, haptic: HapticFeedback) {
        if (!isVibrationEnabled) return
        val nowNanos = System.nanoTime()
        if (!shouldEmitScrubTick(nowNanos, lastLightTickNanos)) return
        lastLightTickNanos = nowNanos
        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }

    fun performToggle(
        isVibrationEnabled: Boolean,
        checked: Boolean,
        haptic: HapticFeedback,
    ) {
        if (!isVibrationEnabled) return
        val type = if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
        haptic.performHapticFeedback(type)
    }

    fun performGestureThreshold(
        isVibrationEnabled: Boolean,
        activated: Boolean,
        view: View? = null,
        haptic: HapticFeedback? = null,
    ) {
        if (!isVibrationEnabled) return
        if (view != null) {
            val constant = if (activated) {
                HapticFeedbackConstantsCompat.GESTURE_THRESHOLD_ACTIVATE
            } else {
                HapticFeedbackConstantsCompat.GESTURE_THRESHOLD_DEACTIVATE
            }
            ViewCompat.performHapticFeedback(view, constant)
            return
        }
        val fallback = if (activated) {
            HapticFeedbackType.GestureThresholdActivate
        } else {
            HapticFeedbackType.GestureEnd
        }
        haptic?.performHapticFeedback(fallback)
    }

    fun performSuccess(isVibrationEnabled: Boolean, haptic: HapticFeedback? = null, context: Context? = null) {
        if (!isVibrationEnabled) return
        if (haptic != null) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            return
        }
        // Background path (widgets & notification actions where no View/HapticFeedback exists).
        withCapableVibrator(isVibrationEnabled = true, haptic = null, context = context, fallbackType = null) { vibrator, caps ->
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    caps.supportsPrimitiveLowTick &&
                    caps.supportsPrimitiveClick -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.55f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f, 50)
                        .compose()
                    vibrator.vibrateTouch(effect)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps.supportsDoubleClick -> {
                    vibrator.vibrateTouch(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
                }
                else -> {
                    val timings = longArrayOf(0L, 15L, 45L, 25L)
                    if (caps.hasAmplitudeControl) {
                        val amplitudes = intArrayOf(0, 140, 0, 230)
                        vibrator.vibrateTouch(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    } else {
                        vibrator.vibrateTouch(VibrationEffect.createWaveform(timings, -1))
                    }
                }
            }
        }
    }

    fun performError(isVibrationEnabled: Boolean, haptic: HapticFeedback? = null, context: Context? = null) {
        if (!isVibrationEnabled) return
        if (haptic != null) {
            haptic.performHapticFeedback(HapticFeedbackType.Reject)
            return
        }
        withCapableVibrator(isVibrationEnabled = true, haptic = null, context = context, fallbackType = null) { vibrator, caps ->
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    caps.supportsPrimitiveLowTick &&
                    caps.supportsPrimitiveThud -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.80f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.80f, 35)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.75f, 35)
                        .compose()
                    vibrator.vibrateTouch(effect)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && caps.supportsPrimitiveTick -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.80f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.80f, 35)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.80f, 35)
                        .compose()
                    vibrator.vibrateTouch(effect)
                }
                else -> {
                    val timings = longArrayOf(0L, 20L, 35L, 20L, 35L, 30L)
                    if (caps.hasAmplitudeControl) {
                        val amplitudes = intArrayOf(0, 180, 0, 180, 0, 220)
                        vibrator.vibrateTouch(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    } else {
                        vibrator.vibrateTouch(VibrationEffect.createWaveform(timings, -1))
                    }
                }
            }
        }
    }

    // --- Layer 2: Custom Vibrator effects (distinct semantic thud, achievements, Mindful Pause) ---

    fun performNeutralLog(isVibrationEnabled: Boolean, haptic: HapticFeedback? = null, context: Context? = null) {
        withCapableVibrator(isVibrationEnabled, haptic, context, HapticFeedbackType.ContextClick) { vibrator, caps ->
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && caps.supportsPrimitiveThud -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.65f)
                        .compose()
                    vibrator.vibrateTouch(effect)
                }
                haptic != null -> {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps.supportsClick -> {
                    vibrator.vibrateTouch(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                }
                else -> {
                    val amplitude = if (caps.hasAmplitudeControl) 150 else VibrationEffect.DEFAULT_AMPLITUDE
                    vibrator.vibrateTouch(VibrationEffect.createOneShot(18L, amplitude))
                }
            }
        }
    }

    fun performAchievementUnlock(isVibrationEnabled: Boolean, context: Context) {
        withCapableVibrator(isVibrationEnabled, null, context, null) { vibrator, caps ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
                canFitEnvelope(caps, points = 6, minSegMs = 55L, maxSegMs = 180L, totalMs = 640L)
            ) {
                val envelope = buildAchievementEnvelopeBaklava()
                if (envelope != null) {
                    vibrator.vibrateTouch(envelope)
                    return
                }
            }

            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    caps.supportsPrimitiveQuickRise &&
                    caps.supportsPrimitiveClick &&
                    caps.supportsPrimitiveThud -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.65f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f, 45)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.95f, 55)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.80f, 25)
                        .compose()
                    vibrator.vibrateTouch(effect)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    caps.supportsPrimitiveQuickRise &&
                    caps.supportsPrimitiveClick -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.70f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.90f, 50)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 50)
                        .compose()
                    vibrator.vibrateTouch(effect)
                }
                else -> {
                    val timings = longArrayOf(0L, 25L, 45L, 35L, 45L, 55L)
                    if (caps.hasAmplitudeControl) {
                        val amplitudes = intArrayOf(0, 140, 0, 200, 0, 255)
                        vibrator.vibrateTouch(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    } else {
                        vibrator.vibrateTouch(VibrationEffect.createWaveform(timings, -1))
                    }
                }
            }
        }
    }

    fun performMindfulBreathStep(
        isVibrationEnabled: Boolean,
        phase: MindfulBreathPhase,
        stepInPhase: Int,
        context: Context,
        forceResumeMidPhase: Boolean = false,
    ) {
        if (!isVibrationEnabled || !isSystemTouchHapticEnabled(context)) return
        val step = stepInPhase.coerceIn(0, MINDFUL_BREATH_PHASE_SECONDS - 1)
        try {
            val vibrator = getVibrator(context) ?: return
            val caps = getCapabilities(vibrator)
            if (!caps.hasVibrator) return

            // Path 1: Android 16+ (API 36+) smooth PWLE / BasicEnvelopeBuilder
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && caps.supportsEnvelope) {
                val handled = tryPerformBreathEnvelopeBaklava(
                    vibrator = vibrator,
                    caps = caps,
                    phase = phase,
                    step = step,
                    forceResumeMidPhase = forceResumeMidPhase,
                )
                if (handled) return
            }

            // Path 2: Android 12–15 (API 31+) LRA primitives per second
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val composition = buildBreathCompositionS(caps, phase, step)
                if (composition != null) {
                    vibrator.vibrateTouch(composition)
                    return
                }
            }

            // Path 3: Basic amplitude-scaled or tick fallback (API 26–30)
            if (caps.hasAmplitudeControl) {
                val (durationMs, amplitude) = when (phase) {
                    MindfulBreathPhase.INHALE -> 14L to (50 + step * 25).coerceIn(1, 255)
                    MindfulBreathPhase.HOLD -> 10L to 65
                    MindfulBreathPhase.EXHALE -> 14L to (135 - step * 25).coerceIn(35, 255)
                }
                vibrator.vibrateTouch(VibrationEffect.createOneShot(durationMs, amplitude))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps.supportsTick) {
                vibrator.vibrateTouch(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                vibrator.vibrateTouch(VibrationEffect.createOneShot(8L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
            // Ignore hardware vibration failures during breathing timer
        }
    }

    fun performMindfulComplete(isVibrationEnabled: Boolean, haptic: HapticFeedback? = null, context: Context? = null) {
        withCapableVibrator(isVibrationEnabled, haptic, context, HapticFeedbackType.Confirm) { vibrator, caps ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
                canFitEnvelope(caps, points = 4, minSegMs = 60L, maxSegMs = 180L, totalMs = 470L)
            ) {
                val envelope = buildMindfulCompleteEnvelopeBaklava()
                if (envelope != null) {
                    vibrator.vibrateTouch(envelope)
                    return
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                caps.supportsPrimitiveQuickRise &&
                caps.supportsPrimitiveClick &&
                caps.supportsPrimitiveThud
            ) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.75f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f, 30)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.75f, 65)
                    .compose()
                vibrator.vibrateTouch(effect)
                return
            }

            performSuccess(isVibrationEnabled = true, haptic = haptic, context = context)
        }
    }

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun buildAchievementEnvelopeBaklava(): VibrationEffect? {
        return runCatching {
            VibrationEffect.BasicEnvelopeBuilder()
                .setInitialSharpness(0.25f)
                .addControlPoint(0.55f, 0.50f, 110L)
                .addControlPoint(0.15f, 0.30f, 55L)
                .addControlPoint(0.80f, 0.72f, 110L)
                .addControlPoint(0.20f, 0.40f, 55L)
                .addControlPoint(1.0f, 0.90f, 130L)
                .addControlPoint(0.0f, 0.35f, 180L)
                .build()
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun buildMindfulCompleteEnvelopeBaklava(): VibrationEffect? {
        return runCatching {
            VibrationEffect.BasicEnvelopeBuilder()
                .setInitialSharpness(0.30f)
                .addControlPoint(0.72f, 0.62f, 110L)
                .addControlPoint(0.15f, 0.35f, 60L)
                .addControlPoint(0.95f, 0.85f, 120L)
                .addControlPoint(0.0f, 0.30f, 180L)
                .build()
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun tryPerformBreathEnvelopeBaklava(
        vibrator: Vibrator,
        caps: VibratorCapabilities,
        phase: MindfulBreathPhase,
        step: Int,
        forceResumeMidPhase: Boolean,
    ): Boolean {
        return when (phase) {
            MindfulBreathPhase.INHALE -> {
                if (step > 0 && !forceResumeMidPhase) {
                    // Wait for the ongoing 4.85s envelope without restarting mid-inhale.
                    return true
                }
                val effect = if (step == 0) {
                    if (!canFitEnvelope(caps, points = 6, minSegMs = 450L, maxSegMs = 900L, totalMs = 4850L)) {
                        null
                    } else {
                        runCatching {
                            VibrationEffect.BasicEnvelopeBuilder()
                                .setInitialSharpness(0.10f)
                                .addControlPoint(0.16f, 0.18f, 900L)
                                .addControlPoint(0.32f, 0.28f, 900L)
                                .addControlPoint(0.48f, 0.38f, 900L)
                                .addControlPoint(0.62f, 0.46f, 900L)
                                .addControlPoint(0.66f, 0.50f, 800L)
                                .addControlPoint(0.0f, 0.22f, 450L)
                                .build()
                        }.getOrNull()
                    }
                } else {
                    buildResumedInhaleEnvelopeBaklava(caps, step)
                }
                if (effect != null) {
                    vibrator.vibrateTouch(effect)
                    true
                } else {
                    false
                }
            }
            MindfulBreathPhase.HOLD -> {
                if (!canFitEnvelope(caps, points = 4, minSegMs = 70L, maxSegMs = 120L, totalMs = 340L)) {
                    return false
                }
                val effect = runCatching {
                    VibrationEffect.BasicEnvelopeBuilder()
                        .setInitialSharpness(0.12f)
                        .addControlPoint(0.30f, 0.18f, 70L)
                        .addControlPoint(0.05f, 0.12f, 80L)
                        .addControlPoint(0.20f, 0.14f, 70L)
                        .addControlPoint(0.0f, 0.10f, 120L)
                        .build()
                }.getOrNull()
                if (effect != null) {
                    vibrator.vibrateTouch(effect)
                    true
                } else {
                    false
                }
            }
            MindfulBreathPhase.EXHALE -> {
                if (step > 0 && !forceResumeMidPhase) {
                    // Wait for the ongoing 4.70s exhale envelope without restarting mid-exhale.
                    return true
                }
                val effect = if (step == 0) {
                    if (!canFitEnvelope(caps, points = 6, minSegMs = 250L, maxSegMs = 900L, totalMs = 4700L)) {
                        null
                    } else {
                        runCatching {
                            VibrationEffect.BasicEnvelopeBuilder()
                                .setInitialSharpness(0.32f)
                                .addControlPoint(0.56f, 0.36f, 250L)
                                .addControlPoint(0.44f, 0.28f, 900L)
                                .addControlPoint(0.30f, 0.20f, 900L)
                                .addControlPoint(0.18f, 0.14f, 900L)
                                .addControlPoint(0.08f, 0.10f, 900L)
                                .addControlPoint(0.0f, 0.06f, 850L)
                                .build()
                        }.getOrNull()
                    }
                } else {
                    buildResumedExhaleEnvelopeBaklava(caps, step)
                }
                if (effect != null) {
                    vibrator.vibrateTouch(effect)
                    true
                } else {
                    false
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun buildResumedInhaleEnvelopeBaklava(
        caps: VibratorCapabilities,
        step: Int,
    ): VibrationEffect? {
        val remainingSeconds = (MINDFUL_BREATH_PHASE_SECONDS - step).coerceAtLeast(1)
        val startIntensity = (0.16f + step * 0.11f).coerceIn(0.16f, 0.60f)
        val startSharpness = (0.18f + step * 0.06f).coerceIn(0.18f, 0.44f)
        val targetIntensity = 0.66f
        val targetSharpness = 0.50f

        if (remainingSeconds == 1) {
            if (!canFitEnvelope(caps, points = 2, minSegMs = 350L, maxSegMs = 550L, totalMs = 900L)) {
                return null
            }
            return runCatching {
                VibrationEffect.BasicEnvelopeBuilder()
                    .setInitialSharpness(startSharpness)
                    .addControlPoint(targetIntensity, targetSharpness, 550L)
                    .addControlPoint(0.0f, 0.22f, 350L)
                    .build()
            }.getOrNull()
        }

        val riseSegments = remainingSeconds - 1
        val points = 2 + riseSegments
        val totalMs = 450L + riseSegments * 850L + 350L
        if (!canFitEnvelope(caps, points = points, minSegMs = 350L, maxSegMs = 850L, totalMs = totalMs)) {
            return null
        }

        return runCatching {
            val builder = VibrationEffect.BasicEnvelopeBuilder()
                .setInitialSharpness(0.12f)
                .addControlPoint(startIntensity, startSharpness, 450L)
            for (k in 1..riseSegments) {
                val fraction = k.toFloat() / riseSegments.toFloat()
                val intensity = startIntensity + (targetIntensity - startIntensity) * fraction
                val sharpness = startSharpness + (targetSharpness - startSharpness) * fraction
                builder.addControlPoint(intensity, sharpness, 850L)
            }
            builder.addControlPoint(0.0f, 0.22f, 350L)
            builder.build()
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun buildResumedExhaleEnvelopeBaklava(
        caps: VibratorCapabilities,
        step: Int,
    ): VibrationEffect? {
        val remainingSeconds = (MINDFUL_BREATH_PHASE_SECONDS - step).coerceAtLeast(1)
        val startIntensity = (0.52f - step * 0.10f).coerceIn(0.12f, 0.52f)
        val startSharpness = (0.32f - step * 0.06f).coerceIn(0.10f, 0.32f)

        val fallSegments = remainingSeconds - 1
        val points = 2 + fallSegments
        val maxSegMs = if (fallSegments > 0) 850L else 700L
        val totalMs = 150L + fallSegments * 850L + 700L
        if (!canFitEnvelope(caps, points = points, minSegMs = 150L, maxSegMs = maxSegMs, totalMs = totalMs)) {
            return null
        }

        return runCatching {
            val builder = VibrationEffect.BasicEnvelopeBuilder()
                .setInitialSharpness(startSharpness)
                .addControlPoint(startIntensity, startSharpness, 150L)
            for (k in 1..fallSegments) {
                val fraction = k.toFloat() / fallSegments.toFloat()
                val intensity = startIntensity + (0.08f - startIntensity) * fraction
                val sharpness = startSharpness + (0.10f - startSharpness) * fraction
                builder.addControlPoint(intensity, sharpness, 850L)
            }
            builder.addControlPoint(0.0f, 0.06f, 700L)
            builder.build()
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun buildBreathCompositionS(
        caps: VibratorCapabilities,
        phase: MindfulBreathPhase,
        step: Int,
    ): VibrationEffect? {
        return when (phase) {
            MindfulBreathPhase.INHALE -> {
                val scale = (0.24f + step * 0.12f).coerceIn(0.24f, 0.72f)
                when {
                    caps.supportsPrimitiveSlowRise -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, scale)
                            .compose()
                    }
                    caps.supportsPrimitiveLowTick -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (scale * 0.8f).coerceIn(0.15f, 1f))
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, scale, 80)
                            .compose()
                    }
                    caps.supportsPrimitiveTick -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, scale)
                            .compose()
                    }
                    else -> null
                }
            }
            MindfulBreathPhase.HOLD -> {
                when {
                    caps.supportsPrimitiveLowTick -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.36f)
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.20f, 110)
                            .compose()
                    }
                    caps.supportsPrimitiveTick -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.30f)
                            .compose()
                    }
                    else -> null
                }
            }
            MindfulBreathPhase.EXHALE -> {
                val scale = (0.62f - step * 0.12f).coerceIn(0.14f, 0.62f)
                when {
                    caps.supportsPrimitiveLowTick -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, scale)
                            .compose()
                    }
                    caps.supportsPrimitiveTick -> {
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, scale)
                            .compose()
                    }
                    else -> null
                }
            }
        }
    }
}
