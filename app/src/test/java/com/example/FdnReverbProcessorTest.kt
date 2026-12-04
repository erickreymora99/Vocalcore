package com.example

import com.example.audio.FdnReverbProcessor
import com.example.model.AmbienceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class FdnReverbProcessorTest {

    @Test
    fun concertHallAndCathedralRemainBoundedWithZeroClippingEvenUnderMonoBluetoothChord() {
        val sampleRate = 48000
        val blockSize = 512
        val totalBlocks = 120 // ~1.28 seconds of dense choral input

        for (ambience in listOf(AmbienceType.ROOM, AmbienceType.CATHEDRAL, AmbienceType.STUDIO, AmbienceType.DRY)) {
            val processor = FdnReverbProcessor(sampleRate)
            val inL = FloatArray(blockSize)
            val inR = FloatArray(blockSize)
            val outL = FloatArray(blockSize)
            val outR = FloatArray(blockSize)

            var maxPeak = 0f
            var dcSumL = 0.0
            var dcSumR = 0.0
            var totalSamples = 0L

            for (b in 0 until totalBlocks) {
                for (i in 0 until blockSize) {
                    val t = (b * blockSize + i).toDouble() / sampleRate
                    // Dense 4-voice chord mono sum (worst-case L == R symmetric excitation + loud Bluetooth gain 1.14)
                    val s = (
                        sin(2.0 * PI * 130.81 * t) +
                            sin(2.0 * PI * 261.63 * t) +
                            sin(2.0 * PI * 329.63 * t) +
                            sin(2.0 * PI * 392.00 * t)
                        ).toFloat() * 0.22f
                    inL[i] = s
                    inR[i] = s
                }
                processor.processBlock(inL, inR, outL, outR, blockSize, ambience, inputGain = 1.14f)

                for (i in 0 until blockSize) {
                    val l = outL[i]
                    val r = outR[i]
                    assertFalse("NaN output in $ambience", l.isNaN() || r.isNaN())
                    assertFalse("Infinite output in $ambience", l.isInfinite() || r.isInfinite())
                    maxPeak = maxOf(maxPeak, abs(l), abs(r))
                    dcSumL += l
                    dcSumR += r
                    totalSamples++
                }
            }

            assertTrue("Ambience $ambience clipped excessively: peak=$maxPeak", maxPeak <= 0.985f)
            val meanDcL = abs(dcSumL / totalSamples)
            val meanDcR = abs(dcSumR / totalSamples)
            assertTrue("Ambience $ambience developed DC offset L=$meanDcL R=$meanDcR", meanDcL < 0.005 && meanDcR < 0.005)
        }
    }

    @Test
    fun concertHallProducesAudibleCleanDecayTailAfterImpulseWithoutRinging() {
        val sampleRate = 48000
        val blockSize = 512
        val processor = FdnReverbProcessor(sampleRate)

        val inL = FloatArray(blockSize)
        val inR = FloatArray(blockSize)
        val outL = FloatArray(blockSize)
        val outR = FloatArray(blockSize)

        // Feed a 200ms choral note (440 Hz + 220 Hz)
        for (b in 0 until 20) {
            for (i in 0 until blockSize) {
                val t = (b * blockSize + i).toDouble() / sampleRate
                val v = (sin(2.0 * PI * 220.0 * t) * 0.4 + sin(2.0 * PI * 440.0 * t) * 0.4).toFloat()
                inL[i] = v
                inR[i] = v
            }
            processor.processBlock(inL, inR, outL, outR, blockSize, AmbienceType.ROOM, inputGain = 0.90f)
        }

        // Silence input and measure decay over ~1.5 seconds
        inL.fill(0f)
        inR.fill(0f)
        val tailRms = mutableListOf<Double>()
        for (b in 0 until 140) {
            processor.processBlock(inL, inR, outL, outR, blockSize, AmbienceType.ROOM, inputGain = 0.90f)
            var sq = 0.0
            for (i in 0 until blockSize) {
                sq += outL[i] * outL[i] + outR[i] * outR[i]
            }
            tailRms.add(sqrt(sq / (2 * blockSize)))
        }

        // Tail should start clearly audible, then monotonically settle much lower by end
        assertTrue("Concert hall should have audible reverb tail right after note stop: ${tailRms.first()}", tailRms.first() > 0.02)
        assertTrue("Concert hall tail should decay smoothly without self-oscillation: start=${tailRms.first()} end=${tailRms.last()}", tailRms.last() < tailRms.first() * 0.05)
        assertEquals(140, tailRms.size)
    }
}
