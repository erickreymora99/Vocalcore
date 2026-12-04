package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

data class PitchReading(
    val frequencyHz: Float?,
    val rmsLevel: Float,
    val confidence: Float = 0f
)

/**
 * Real-time microphone pitch detector using AudioRecord + YIN (CMNDF) + optional hardware
 * AcousticEchoCanceler, plus a bounded RAM-only circular/phrase capture buffer for "Escúchate".
 */
class PitchDetectorEngine {

    private companion object {
        const val SAMPLE_RATE = 44100
        const val WINDOW_SIZE = 2048
        const val ANALYZE_N = 1024
        const val YIN_THRESHOLD = 0.16f
        const val MAX_CAPTURE_SAMPLES = SAMPLE_RATE * 12 // 12s max in RAM (~1 MB)
    }

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null

    private val captureLock = Any()
    private val captureBuf = ShortArray(MAX_CAPTURE_SAMPLES)
    private var captureWriteLen = 0
    @Volatile
    private var phraseCaptureEnabled = false

    fun setPhraseCaptureEnabled(enabled: Boolean, resetBuffer: Boolean = false) {
        synchronized(captureLock) {
            if (resetBuffer) {
                captureWriteLen = 0
            }
            phraseCaptureEnabled = enabled
        }
    }

    fun hasCapturedAudio(): Boolean = synchronized(captureLock) {
        captureWriteLen > SAMPLE_RATE / 4
    }

    fun snapshotCapturedAudio(): Pair<ShortArray, Int>? = synchronized(captureLock) {
        if (captureWriteLen <= SAMPLE_RATE / 4) return@synchronized null
        captureBuf.copyOf(captureWriteLen) to SAMPLE_RATE
    }

    fun clearCapturedAudio() {
        synchronized(captureLock) {
            phraseCaptureEnabled = false
            captureWriteLen = 0
        }
    }

    @SuppressLint("MissingPermission")
    fun start(
        scope: CoroutineScope,
        onReading: (PitchReading) -> Unit,
        onError: (String) -> Unit,
        avoidTelephonySco: Boolean = true,
        disableAec: Boolean = false
    ) {
        stop()
        recordJob = scope.launch(Dispatchers.IO) {
            var recorder: AudioRecord? = null
            var aec: AcousticEchoCanceler? = null
            try {
                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(WINDOW_SIZE * 2)

                // Avoid VOICE_COMMUNICATION when connected to a Bluetooth speaker so Android
                // does not switch A2DP audio output into low-bandwidth 8/16 kHz HFP/SCO call mode.
                val preferredSource = if (!avoidTelephonySco && AcousticEchoCanceler.isAvailable()) {
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION
                } else {
                    MediaRecorder.AudioSource.VOICE_RECOGNITION
                }

                recorder = AudioRecord(
                    preferredSource,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )

                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recorder.release()
                    recorder = AudioRecord(
                        MediaRecorder.AudioSource.VOICE_RECOGNITION,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        minBuf * 2
                    )
                }

                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recorder.release()
                    recorder = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        minBuf * 2
                    )
                }

                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recorder.release()
                    onError("No se pudo inicializar el micrófono del dispositivo.")
                    return@launch
                }

                if (!disableAec && AcousticEchoCanceler.isAvailable()) {
                    try {
                        aec = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply {
                            enabled = true
                        }
                        echoCanceler = aec
                    } catch (_: Throwable) {
                    }
                }

                audioRecord = recorder
                recorder.startRecording()

                val ring = FloatArray(WINDOW_SIZE)
                val readBuf = ShortArray(1024)
                val cmndfBuf = FloatArray((SAMPLE_RATE / 65) + 4)
                val medianHist = ArrayDeque<Float>(5)
                val medianScratch = FloatArray(5)
                var lastStableFreq: Float? = null
                var octaveCandidateCount = 0

                while (isActive) {
                    val readCount = recorder.read(readBuf, 0, readBuf.size)
                    if (readCount <= 0) continue

                    if (phraseCaptureEnabled) {
                        synchronized(captureLock) {
                            if (phraseCaptureEnabled && captureWriteLen < MAX_CAPTURE_SAMPLES) {
                                val space = MAX_CAPTURE_SAMPLES - captureWriteLen
                                val copyCount = min(readCount, space)
                                System.arraycopy(readBuf, 0, captureBuf, captureWriteLen, copyCount)
                                captureWriteLen += copyCount
                            }
                        }
                    }

                    val shift = min(readCount, WINDOW_SIZE)
                    if (shift < WINDOW_SIZE) {
                        System.arraycopy(ring, shift, ring, 0, WINDOW_SIZE - shift)
                    }
                    val startDst = WINDOW_SIZE - shift
                    val srcOffset = readCount - shift
                    for (i in 0 until shift) {
                        ring[startDst + i] = readBuf[srcOffset + i] / 32768f
                    }

                    val reading = detectPitchYin(ring, SAMPLE_RATE, cmndfBuf)
                    val rawFreq = reading.frequencyHz
                    if (rawFreq != null) {
                        // Guard against transient single-frame octave flips
                        val prev = lastStableFreq
                        val acceptFreq = if (prev != null && (abs(rawFreq / prev - 2f) < 0.08f || abs(prev / rawFreq - 2f) < 0.08f)) {
                            octaveCandidateCount++
                            if (octaveCandidateCount >= 2) {
                                octaveCandidateCount = 0
                                true
                            } else {
                                false
                            }
                        } else {
                            octaveCandidateCount = 0
                            true
                        }

                        if (acceptFreq) {
                            if (medianHist.size >= 5) medianHist.removeFirst()
                            medianHist.addLast(rawFreq)
                            val mSize = medianHist.size
                            for (i in 0 until mSize) {
                                val v = medianHist[i]
                                var j = i - 1
                                while (j >= 0 && medianScratch[j] > v) {
                                    medianScratch[j + 1] = medianScratch[j]
                                    j--
                                }
                                medianScratch[j + 1] = v
                            }
                            val medianFreq = medianScratch[mSize / 2]
                            lastStableFreq = medianFreq
                            onReading(PitchReading(medianFreq, reading.rmsLevel, reading.confidence))
                        } else if (prev != null) {
                            onReading(PitchReading(prev, reading.rmsLevel, reading.confidence * 0.8f))
                        }
                    } else {
                        octaveCandidateCount = 0
                        if (medianHist.isNotEmpty()) medianHist.removeFirst()
                        if (medianHist.isEmpty()) lastStableFreq = null
                        onReading(PitchReading(null, reading.rmsLevel, 0f))
                    }
                }
            } catch (_: SecurityException) {
                onError("Permiso de micrófono requerido para analizar tu voz.")
            } catch (_: Throwable) {
                onError("El micrófono no está disponible en este momento.")
            } finally {
                phraseCaptureEnabled = false
                try {
                    aec?.release()
                } catch (_: Throwable) {
                }
                if (echoCanceler === aec) echoCanceler = null
                try {
                    recorder?.stop()
                } catch (_: Throwable) {
                }
                try {
                    recorder?.release()
                } catch (_: Throwable) {
                }
                if (audioRecord === recorder) audioRecord = null
            }
        }
    }

    fun stop() {
        phraseCaptureEnabled = false
        recordJob?.cancel()
        recordJob = null
        try {
            echoCanceler?.release()
        } catch (_: Throwable) {
        }
        echoCanceler = null
        try {
            audioRecord?.stop()
        } catch (_: Throwable) {
        }
        try {
            audioRecord?.release()
        } catch (_: Throwable) {
        }
        audioRecord = null
    }

    /**
     * YIN (Cumulative Mean Normalized Difference Function) with parabolic interpolation.
     */
    private fun detectPitchYin(buffer: FloatArray, sampleRate: Int, cmndf: FloatArray): PitchReading {
        var energy = 0.0
        for (i in 0 until ANALYZE_N) {
            val s = buffer[i].toDouble()
            energy += s * s
        }
        val rms = sqrt(energy / ANALYZE_N).toFloat()
        if (rms < 0.0055f) {
            return PitchReading(null, rms, 0f)
        }

        val loLag = floor(sampleRate / 1080.0).toInt().coerceAtLeast(16)
        val hiLag = min(
            floor(sampleRate / 65.0).toInt(),
            min(buffer.size - ANALYZE_N - 2, cmndf.size - 2)
        )
        if (hiLag <= loLag + 2) return PitchReading(null, rms, 0f)

        var runningSum = 0.0

        // Prime running sum for lags 1 until loLag and populate cmndf[loLag - 1] for parabolic interpolation
        for (tau in 1 until loLag) {
            var d = 0.0
            for (j in 0 until ANALYZE_N) {
                val diff = buffer[j] - buffer[j + tau]
                d += diff * diff
            }
            runningSum += d
            if (tau >= loLag - 1) {
                cmndf[tau] = if (runningSum > 1e-9) ((d * tau) / runningSum).toFloat() else 1f
            }
        }

        var globalMinTau = -1
        var globalMinVal = Float.MAX_VALUE
        var thresholdTau = -1

        for (tau in loLag..hiLag + 1) {
            var d = 0.0
            for (j in 0 until ANALYZE_N) {
                val diff = buffer[j] - buffer[j + tau]
                d += diff * diff
            }
            runningSum += d
            val valNorm = if (runningSum > 1e-9) ((d * tau) / runningSum).toFloat() else 1f
            cmndf[tau] = valNorm

            if (tau <= hiLag && valNorm < globalMinVal) {
                globalMinVal = valNorm
                globalMinTau = tau
            }
        }

        // Step 4: absolute threshold - pick the FIRST local minimum below YIN_THRESHOLD
        for (tau in loLag..hiLag) {
            val v = cmndf[tau]
            if (v < YIN_THRESHOLD && v <= cmndf[tau - 1] && v <= cmndf[tau + 1]) {
                thresholdTau = tau
                break
            }
        }

        val bestTau = when {
            thresholdTau >= 0 -> thresholdTau
            globalMinTau in loLag..hiLag && globalMinVal < 0.28f && rms > 0.012f -> globalMinTau
            else -> return PitchReading(null, rms, 0f)
        }

        // Step 5: parabolic interpolation around bestTau
        val y1 = cmndf[bestTau - 1]
        val y2 = cmndf[bestTau]
        val y3 = cmndf[bestTau + 1]
        val denom = y1 - 2f * y2 + y3
        val shift = if (abs(denom) > 1e-6f) (0.5f * (y1 - y3) / denom).coerceIn(-0.5f, 0.5f) else 0f
        val freq = sampleRate.toFloat() / (bestTau + shift)
        val confidence = (1f - y2).coerceIn(0f, 1f)
        return PitchReading(freq, rms, confidence)
    }
}
