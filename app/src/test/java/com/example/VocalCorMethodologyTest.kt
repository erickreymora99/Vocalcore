package com.example

import com.example.model.BreathPhase
import com.example.model.ChoralCatalog
import com.example.model.ChoralMethodology
import com.example.model.ChordQuality
import com.example.model.GuideVoiceMode
import com.example.model.RoutineShareCodec
import com.example.model.RoutineStep
import com.example.model.SweepDirection
import com.example.model.UserRole
import com.example.model.VocalExercise
import com.example.model.VocalRoutine
import com.example.model.VoiceZoneStatus
import com.example.ui.VocalCorUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VocalCorMethodologyTest {

    @Test
    fun allExercisesHaveValidSyllablesVowelsAndPositiveBeats() {
        assertTrue(ChoralCatalog.exercises.size >= 14)
        for (ex in ChoralCatalog.exercises) {
            assertTrue("Exercise ${ex.id} must have events", ex.events.isNotEmpty())
            assertTrue("Exercise ${ex.id} must have non-blank dirGoal", ex.dirGoal.isNotBlank())
            assertTrue("Exercise ${ex.id} must have non-blank dirHow", ex.dirHow.isNotBlank())
            for (ev in ex.events) {
                assertTrue("Syllable in ${ex.id} cannot be blank", ev.syllable.isNotBlank())
                assertTrue("Vowel in ${ex.id} cannot be blank", ev.vowel.isNotBlank())
                assertTrue("Beats in ${ex.id} must be > 0", ev.beats > 0f)
                assertTrue("Event in ${ex.id} must have notes", ev.notes.isNotEmpty())
            }
        }
    }

    @Test
    fun pitchSweepingRoutineStepsHaveGenuineMultiToneProgression() {
        for (routine in ChoralCatalog.routines) {
            for (step in routine.steps) {
                val ex = ChoralCatalog.exercises.getOrNull(step.exerciseIndex)
                assertTrue("Invalid exercise index ${step.exerciseIndex} in ${routine.id}", ex != null)
                if (ex != null && !ex.isGuidedOnly && step.mode == SweepDirection.UP_DOWN) {
                    assertTrue(
                        "Routine ${routine.id} step '${step.label}' should progress >= 7 tones, found ${step.steps}",
                        step.steps >= 7
                    )
                }
            }
        }
    }

    @Test
    fun satbChordQualitiesAreStrictlyAscendingOpenVoicings() {
        for (quality in ChordQuality.entries) {
            val intervals = quality.intervals
            assertEquals("Chord ${quality.name} must have 4 voices", 4, intervals.size)
            for (i in 0 until intervals.lastIndex) {
                assertTrue(
                    "Chord ${quality.name} interval[$i]=${intervals[i]} must be < interval[${i + 1}]=${intervals[i + 1]}",
                    intervals[i] < intervals[i + 1]
                )
            }
        }
    }

    @Test
    fun defaultVoicesAndPassaggioZonesArePhysiologicallyConsistent() {
        assertEquals(4, ChoralCatalog.defaultVoices.size)
        assertEquals(4, ChoralCatalog.defaultPassaggioZones.size)
        ChoralCatalog.defaultVoices.forEachIndexed { idx, voice ->
            assertTrue("Voice $idx loFull <= loComfort", voice.loFull <= voice.loComfort)
            assertTrue("Voice $idx loComfort < hiComfort", voice.loComfort < voice.hiComfort)
            assertTrue("Voice $idx hiComfort <= hiFull", voice.hiComfort <= voice.hiFull)
            val zone = ChoralCatalog.defaultPassaggioZones[idx]
            assertTrue("Voice $idx firstPassaggio < secondPassaggio", zone.firstPassaggioMidi < zone.secondPassaggioMidi)
            assertTrue("Voice $idx firstPassaggio >= loFull", zone.firstPassaggioMidi >= voice.loFull)
            assertTrue("Voice $idx secondPassaggio <= hiFull", zone.secondPassaggioMidi <= voice.hiFull)
        }
    }

    @Test
    fun directorAndBluetoothDefaultsMatchLiveSpeakerMethodology() {
        val directorState = VocalCorUiState(
            role = UserRole.DIRECTOR,
            directorStepPauseEnabled = true,
            bluetoothSpeakerMode = true,
            monoSpeakerOutput = true,
            bluetoothLatencyMs = 180
        )
        assertTrue(directorState.isDirectorView)
        assertTrue(directorState.directorStepPauseEnabled)
        assertTrue(directorState.bluetoothSpeakerMode)
        assertTrue(directorState.monoSpeakerOutput)
        assertEquals(180, directorState.bluetoothLatencyMs)
        assertFalse(directorState.routineWaitingForDirector)
    }

    @Test
    fun choristerEveryVoiceRoleCanPracticeAllExercisesIncludingExtensionOctaveWithoutBridgeLockout() {
        val voices = ChoralCatalog.defaultVoices
        val soloRoles = listOf(UserRole.BASS, UserRole.TENOR, UserRole.MEZZO, UserRole.SOPRANO)
        val satbAll = listOf(true, true, true, true)

        for (bridge in listOf(false, true)) {
            for (role in soloRoles) {
                val voice = voices[role.voiceIndex!!]
                for (ex in ChoralCatalog.exercises) {
                    val comfortRoot = ChoralMethodology.comfortRootFor(
                        voices = voices,
                        satbEnabled = satbAll,
                        isDirectorView = false,
                        role = role,
                        guideMode = GuideVoiceMode.MEN,
                        exercise = ex,
                        sweepDirection = SweepDirection.UP_DOWN,
                        bridgeEnabled = bridge
                    )
                    assertTrue(
                        "Chorister $role (bridge=$bridge) locked out of ${ex.id} at root=$comfortRoot",
                        ChoralMethodology.fitsVoicePart(voice, comfortRoot, ex, bridge)
                    )
                    if (!ex.isGuidedOnly && (ex.maxOffset - ex.minOffset) <= (voice.hiComfort - voice.loComfort)) {
                        assertEquals(
                            "Expected comfortable OK zone for $role on ${ex.id} at comfortRoot=$comfortRoot",
                            VoiceZoneStatus.OK,
                            ChoralMethodology.zoneOfVoicePart(voice, comfortRoot, ex, bridge)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun soloGeneralChoristerWomenAndMenBothFitAllExercises() {
        val voices = ChoralCatalog.defaultVoices
        val satbAll = listOf(true, true, true, true)
        for (guide in GuideVoiceMode.entries) {
            for (ex in ChoralCatalog.exercises) {
                val comfortRoot = ChoralMethodology.comfortRootFor(
                    voices = voices,
                    satbEnabled = satbAll,
                    isDirectorView = false,
                    role = UserRole.SOLO,
                    guideMode = guide,
                    exercise = ex,
                    sweepDirection = SweepDirection.UP_DOWN,
                    bridgeEnabled = false
                )
                assertTrue(
                    "SOLO ($guide) locked out of ${ex.id} at root=$comfortRoot",
                    ChoralMethodology.anyVoiceFits(
                        rootMidi = comfortRoot,
                        voices = voices,
                        satbEnabled = satbAll,
                        isDirectorView = false,
                        role = UserRole.SOLO,
                        guideMode = guide,
                        exercise = ex,
                        bridgeEnabled = false
                    )
                )
            }
        }
    }

    @Test
    fun directorSatbChoirAndSoloSectionVoicingsProduceValidAscendingChordsAndFits() {
        val voices = ChoralCatalog.defaultVoices
        val allSatb = listOf(true, true, true, true)
        for (ex in ChoralCatalog.exercises) {
            val dirRoot = ChoralMethodology.comfortRootFor(
                voices = voices,
                satbEnabled = allSatb,
                isDirectorView = true,
                role = UserRole.DIRECTOR,
                guideMode = GuideVoiceMode.MEN,
                exercise = ex,
                sweepDirection = SweepDirection.UP_DOWN,
                bridgeEnabled = false
            )
            assertTrue(
                "Director SATB should fit at least one voice for ${ex.id} at root=$dirRoot",
                ChoralMethodology.anyVoiceFits(
                    rootMidi = dirRoot,
                    voices = voices,
                    satbEnabled = allSatb,
                    isDirectorView = true,
                    role = UserRole.DIRECTOR,
                    guideMode = GuideVoiceMode.MEN,
                    exercise = ex,
                    bridgeEnabled = false
                )
            )
        }

        // Verify Major vs Minor SATB chord voicing across comfortable choir roots (including minor 3rd for unification_chord)
        for (root in 44..56) {
            val majorChord = ChoralMethodology.satbChordNotes(voices, allSatb, root, bridgeEnabled = false, minorThird = false)
            val minorChord = ChoralMethodology.satbChordNotes(voices, allSatb, root, bridgeEnabled = false, minorThird = true)
            assertEquals(4, majorChord.size)
            assertEquals(4, minorChord.size)
            for (i in 0..2) {
                assertTrue("Major SATB chord not ascending at root=$root", majorChord[i] < majorChord[i + 1])
                assertTrue("Minor SATB chord not ascending at root=$root", minorChord[i] < minorChord[i + 1])
            }
            assertEquals((root + 4) % 12, majorChord[3] % 12)
            assertEquals((root + 3) % 12, minorChord[3] % 12)
        }
    }

    @Test
    fun customizableBreathCycleStepsMatchAllBeatsUpToSixteenAndSkipZeroHold() {
        // Test 12-beat choir capacity preset (4·4·12·2 = 22 beats)
        val inhaleEnd = ChoralMethodology.computeBreathStep(3.5f, inhaleBeats = 4, holdBeats = 4, exhaleBeats = 12, restBeats = 2)
        assertEquals(BreathPhase.INHALE, inhaleEnd.phase)
        assertEquals(4, inhaleEnd.beatInPhase)
        assertEquals("INHALA", inhaleEnd.syllable)

        val exhaleBeat10 = ChoralMethodology.computeBreathStep(4f + 4f + 9.2f, inhaleBeats = 4, holdBeats = 4, exhaleBeats = 12, restBeats = 2)
        assertEquals(BreathPhase.EXHALE, exhaleBeat10.phase)
        assertEquals(10, exhaleBeat10.beatInPhase)
        assertEquals(12, exhaleBeat10.beatDotsTotal)
        assertEquals(9, exhaleBeat10.beatDotsActive)
        assertEquals("/s/", exhaleBeat10.syllable)

        val exhaleFinalBeat = ChoralMethodology.computeBreathStep(4f + 4f + 11.4f, inhaleBeats = 4, holdBeats = 4, exhaleBeats = 12, restBeats = 2)
        assertEquals(BreathPhase.EXHALE, exhaleFinalBeat.phase)
        assertEquals(12, exhaleFinalBeat.beatInPhase)
        assertEquals(12, exhaleFinalBeat.beatDotsTotal)
        assertEquals(11, exhaleFinalBeat.beatDotsActive)
        assertEquals("/ʃ/", exhaleFinalBeat.syllable)

        // Test 0 hold beats skips HOLD cleanly straight into EXHALE
        val zeroHoldExhale = ChoralMethodology.computeBreathStep(4.1f, inhaleBeats = 4, holdBeats = 0, exhaleBeats = 8, restBeats = 2)
        assertEquals(BreathPhase.EXHALE, zeroHoldExhale.phase)
        assertEquals(1, zeroHoldExhale.beatInPhase)
        assertEquals(8, zeroHoldExhale.beatDotsTotal)
        assertEquals("/s/", zeroHoldExhale.syllable)

        // Test 16-beat advanced exhale renders full 16 beat index with /ʃ/ at index 15
        val sixteenExhaleEnd = ChoralMethodology.computeBreathStep(4f + 2f + 15.6f, inhaleBeats = 4, holdBeats = 2, exhaleBeats = 16, restBeats = 2)
        assertEquals(BreathPhase.EXHALE, sixteenExhaleEnd.phase)
        assertEquals(16, sixteenExhaleEnd.beatDotsTotal)
        assertEquals(15, sixteenExhaleEnd.beatDotsActive)
        assertEquals("/ʃ/", sixteenExhaleEnd.syllable)
        assertEquals(5, BreathPhase.entries.size)
    }

    @Test
    fun coachCallResponseParksCursorDuringBreathGapThenResumesForSingTurn() {
        val beatMs = 600f
        val patBeats = 4f
        val t0 = 10_000L
        val patMs = (patBeats * beatMs).toLong() // 2400 ms
        val tSing = t0 + patMs + (2f * beatMs).toLong() // 2-beat "Respira…" gap

        val listenMid = ChoralMethodology.coachCursorBeat(t0 + 1200L, t0, tSing, patBeats, beatMs, isCallAndResponse = true)
        assertEquals(2.0f, listenMid, 0.01f)

        val duringBreathGap = ChoralMethodology.coachCursorBeat(t0 + patMs + 500L, t0, tSing, patBeats, beatMs, isCallAndResponse = true)
        assertEquals(-1f, duringBreathGap, 0.001f)

        val singMid = ChoralMethodology.coachCursorBeat(tSing + 900L, t0, tSing, patBeats, beatMs, isCallAndResponse = true)
        assertEquals(1.5f, singMid, 0.01f)
    }

    @Test
    fun allGuidedRoutineStepsHaveSensibleDurationDefaultsAndVoiceClassificationCoversAllSatbTypes() {
        for (routine in ChoralCatalog.routines) {
            for (step in routine.steps) {
                val ex = ChoralCatalog.exercises[step.exerciseIndex]
                if (ex.isGuidedOnly) {
                    val dur = step.durationSecOverride ?: ex.defaultGuidedSeconds
                    assertTrue("Guided step ${step.label} duration should be >= 20s", dur >= 20)
                }
            }
        }
        assertEquals(UserRole.BASS, ChoralCatalog.classifyVoice(42, 52, 65).role)
        assertEquals(UserRole.TENOR, ChoralCatalog.classifyVoice(48, 57, 69).role)
        assertEquals(UserRole.MEZZO, ChoralCatalog.classifyVoice(55, 64, 77).role)
        assertEquals(UserRole.SOPRANO, ChoralCatalog.classifyVoice(60, 68, 82).role)
    }

    @Test
    fun exerciseSpanComputesActualSemitoneRange() {
        for (ex: VocalExercise in ChoralCatalog.exercises) {
            assertTrue("minOffset <= 0 in ${ex.id}", ex.minOffset <= 0 || ex.isGuidedOnly)
            assertTrue("maxOffset >= minOffset in ${ex.id}", ex.maxOffset >= ex.minOffset)
        }
    }
}
