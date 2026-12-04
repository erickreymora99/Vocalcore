package com.example.audio

import com.example.model.AmbienceType
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Pure 8-channel Householder FDN Stereo Reverb with orthogonal zero-sum input excitation,
 * alternating decorrelated L/R tap signs (safe under mono Bluetooth speaker collapse),
 * and an internal 125 Hz high-pass / DC-blocker per tank line so "Sala de conciertos" and
 * "Catedral" stay spacious and transparent without muddy saturation or metallic ringing.
 */
class FdnReverbProcessor(private val sampleRate: Int = 48000) {

    private companion object {
        val FDN_DELAYS_MS = doubleArrayOf(24.7, 31.3, 38.9, 46.1, 55.7, 64.3, 76.9, 89.3)
        // Orthogonal polarity pattern whose sum is 0 so mono inputs (L == R) never trigger
        // Householder all-ones polarity-flipping comb resonance.
        val INPUT_SIGN = floatArrayOf(1f, 1f, -1f, -1f, 1f, -1f, -1f, 1f)
        const val INPUT_FEED_GAIN = 0.22f
    }

    private val fdnSizes = IntArray(8) {
        ((sampleRate * FDN_DELAYS_MS[it]) / 1000.0).toInt().coerceAtLeast(128)
    }
    private val fdnBuffers = Array(8) { i -> FloatArray(fdnSizes[i]) }
    private val fdnCursors = IntArray(8)
    private val fdnLpState = FloatArray(8)
    private val fdnHpState = FloatArray(8)
    private val fdnOut = FloatArray(8)
    private val hpAlpha = (125.0 * 2.0 * Math.PI / sampleRate.toDouble()).toFloat().coerceIn(0.005f, 0.06f)

    @Volatile
    private var lastWasDry = false

    fun reset() {
        for (i in 0 until 8) {
            fdnBuffers[i].fill(0f)
            fdnCursors[i] = 0
            fdnLpState[i] = 0f
            fdnHpState[i] = 0f
            fdnOut[i] = 0f
        }
    }

    data class ReverbParams(
        val dryScale: Float,
        val wetReturn: Float,
        val feedbackGain: Float,
        val dampKeep: Float
    )

    fun paramsFor(ambience: AmbienceType): ReverbParams = when (ambience) {
        AmbienceType.DRY -> ReverbParams(dryScale = 1.0f, wetReturn = 0.0f, feedbackGain = 0.0f, dampKeep = 0.50f)
        AmbienceType.STUDIO -> ReverbParams(dryScale = 0.96f, wetReturn = 0.48f, feedbackGain = 0.36f, dampKeep = 0.38f)
        AmbienceType.ROOM -> ReverbParams(dryScale = 0.92f, wetReturn = 0.72f, feedbackGain = 0.52f, dampKeep = 0.46f)
        AmbienceType.CATHEDRAL -> ReverbParams(dryScale = 0.88f, wetReturn = 0.92f, feedbackGain = 0.66f, dampKeep = 0.56f)
    }

    fun processBlock(
        inL: FloatArray,
        inR: FloatArray,
        outL: FloatArray,
        outR: FloatArray,
        frameCount: Int,
        ambience: AmbienceType,
        inputGain: Float
    ) {
        if (ambience == AmbienceType.DRY) {
            if (!lastWasDry) {
                reset()
                lastWasDry = true
            }
            for (i in 0 until frameCount) {
                outL[i] = softLimit(inL[i] * inputGain)
                outR[i] = softLimit(inR[i] * inputGain)
            }
            return
        }
        lastWasDry = false

        val p = paramsFor(ambience)
        val dampKeep = p.dampKeep
        val dampNew = 1f - dampKeep
        val fbGain = p.feedbackGain

        for (i in 0 until frameCount) {
            val dryL = inL[i] * inputGain
            val dryR = inR[i] * inputGain

            var sum = 0f
            for (ch in 0 until 8) {
                val c = fdnCursors[ch]
                val delayed = fdnBuffers[ch][c]
                // 1-pole air-absorption LP followed by 125 Hz sub-bass/DC blocker
                val lp = fdnLpState[ch] * dampKeep + delayed * dampNew
                fdnLpState[ch] = lp
                val hp = fdnHpState[ch] + hpAlpha * (lp - fdnHpState[ch])
                fdnHpState[ch] = hp
                val tankSample = lp - hp
                fdnOut[ch] = tankSample
                sum += tankSample
            }

            // Unity-scaled decorrelated stereo taps (+ - + - on even/odd channels)
            val wetL = (fdnOut[0] - fdnOut[2] + fdnOut[4] - fdnOut[6]) * 0.50f
            val wetR = (fdnOut[1] - fdnOut[3] + fdnOut[5] - fdnOut[7]) * 0.50f

            // Householder feedback matrix H_8 = I - (2/8) * 1 * 1^T
            val householderScale = sum * 0.25f
            for (ch in 0 until 8) {
                val src = if ((ch and 1) == 0) dryL else dryR
                val fed = src * (INPUT_FEED_GAIN * INPUT_SIGN[ch])
                val fb = (fdnOut[ch] - householderScale) * fbGain
                val c = fdnCursors[ch]
                fdnBuffers[ch][c] = (fed + fb).coerceIn(-1.5f, 1.5f)
                var nc = c + 1
                if (nc >= fdnSizes[ch]) nc = 0
                fdnCursors[ch] = nc
            }

            outL[i] = softLimit(dryL * p.dryScale + wetL * p.wetReturn)
            outR[i] = softLimit(dryR * p.dryScale + wetR * p.wetReturn)
        }
    }

    fun softLimit(x: Float): Float {
        val a = abs(x)
        if (a <= 0.86f) return x
        val excess = (a - 0.86f) / 0.12f
        val limited = 0.86f + 0.12f * tanh(excess.toDouble()).toFloat()
        return if (x >= 0f) limited else -limited
    }
}
