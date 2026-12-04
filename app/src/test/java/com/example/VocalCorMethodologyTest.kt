package com.example

import com.example.model.AlertLevel
import com.example.model.BreathPhase
import com.example.model.ChoralCatalog
import com.example.model.ChoralMethodology
import com.example.model.ChordQuality
import com.example.model.ExerciseCategory
import com.example.model.ExerciseEvent
import com.example.model.ExerciseStyle
import com.example.model.GuideVoiceMode
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.PassaggioZone
import com.example.model.RoutineShareCodec
import com.example.model.RoutineStep
import com.example.model.SweepDirection
import com.example.model.TuningSystem
import com.example.model.UserRole
import com.example.model.VocalExercise
import com.example.model.VocalRegister
import com.example.model.VocalRoutine
import com.example.model.VoiceZoneStatus
import com.example.model.VowelIpaPreference
import com.example.model.WarmupPhase
import com.example.ui.VocalCorUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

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

    @Test
    fun nextSweepRootPreviewAndJustBlendAndBtCalibrationWorkAccurately() {
        val voices = ChoralCatalog.defaultVoices
        val satb = listOf(true, true, true, true)
        val scaleEx = ChoralCatalog.exercises.first { !it.isGuidedOnly }

        // Ascending step within comfort range
        val previewUp = ChoralMethodology.nextSweepRootPreview(
            rootMidi = 50,
            currentDirection = 1,
            stepSemitones = 1,
            sweepDirection = SweepDirection.UP_DOWN,
            bridgeEnabled = false,
            voices = voices,
            satbEnabled = satb,
            isDirectorView = true,
            role = UserRole.DIRECTOR,
            guideMode = GuideVoiceMode.MEN,
            exercise = scaleEx,
            lockPitch = false
        )
        assertEquals(51 to 1, previewUp)

        // Locked pitch returns null
        assertEquals(
            null,
            ChoralMethodology.nextSweepRootPreview(
                rootMidi = 50,
                currentDirection = 1,
                stepSemitones = 1,
                sweepDirection = SweepDirection.UP_DOWN,
                bridgeEnabled = false,
                voices = voices,
                satbEnabled = satb,
                isDirectorView = true,
                role = UserRole.DIRECTOR,
                guideMode = GuideVoiceMode.MEN,
                exercise = scaleEx,
                lockPitch = true
            )
        )

        // Just intonation ratios: A4 = 440 -> fifth = 660 Hz, pure major 3rd = 550 Hz (-13.69 cents vs 12-TET)
        val just5th = ChoralMethodology.justFifthFrequencyHz(rootMidi = 69, a4Hz = 440)
        assertEquals(660.0, just5th, 0.001)
        val justMaj3 = ChoralMethodology.justThirdFrequencyHz(rootMidi = 69, a4Hz = 440, minor = false)
        assertEquals(550.0, justMaj3, 0.001)
        assertEquals(0f, ChoralMethodology.centsFromTargetHz(550f, justMaj3), 0.1f)
        // Octave equivalence folded cleanly
        assertEquals(0f, ChoralMethodology.centsFromTargetHz(275f, justMaj3), 0.1f)

        // Bluetooth calibration peak median snapped to 15ms steps after subtracting hardwareMicLagMs=45
        val est = ChoralMethodology.estimateBluetoothLatencyFromPeaks(
            pingSentMs = listOf(1000L, 1920L, 2840L),
            detectedPeakMs = listOf(1225L, 2145L, 3060L),
            hardwareMicLagMs = 45L
        )
        // 1225-1000-45 = 180; 2145-1920-45 = 180; 3060-2840-45 = 175 -> median 180 ms
        assertEquals(180, est)
    }

    @Test
    fun catalogPreservesOriginalFourteenAndAppendsNewPedagogicalExercises() {
        assertEquals(21, ChoralCatalog.exercises.size)
        val expectedOriginalIds = listOf(
            "body_align", "breath_flow", "sovt_lip_trill", "sovt_fricative",
            "onset_coordinated", "resonance_nu", "resonance_round", "extension_octave",
            "extension_ng", "agility_scale", "agility_staccato", "unification_vowels",
            "unification_chord", "cooldown_hum"
        )
        expectedOriginalIds.forEachIndexed { idx, expectedId ->
            assertEquals("Original exercise index $idx must preserve ID", expectedId, ChoralCatalog.exercises[idx].id)
        }
        assertEquals("sovt_siren_5th", ChoralCatalog.exercises[14].id)
        assertEquals("sovt_siren_8th", ChoralCatalog.exercises[15].id)
        assertTrue(ChoralCatalog.exercises[14].isSirenGlide)
        assertTrue(ChoralCatalog.exercises[15].isSirenGlide)
        assertEquals("mix_descent_downhill", ChoralCatalog.exercises[16].id)
        assertEquals("extension_sixth", ChoralCatalog.exercises[17].id)
        assertEquals("agility_diction", ChoralCatalog.exercises[18].id)
        assertEquals("extension_rossini", ChoralCatalog.exercises[19].id)
        assertTrue(ChoralCatalog.exercises[19].isExtensionPhase)
        assertEquals(14, ChoralCatalog.exercises[19].maxOffset)
        assertEquals("onset_messa_di_voce", ChoralCatalog.exercises[20].id)
        assertTrue(ChoralCatalog.exercises[20].forceSatbHarmony)
        assertTrue(ChoralCatalog.exercises[12].forceSatbHarmony)
        assertEquals(8f, ChoralCatalog.exercises[12].totalBeats, 0.01f)
    }

    @Test
    fun cooldownUsesLowerComfortRootEvenWhenBridgeEnabled() {
        val voices = ChoralCatalog.defaultVoices
        val satb = listOf(true, true, true, true)
        val cooldownEx = ChoralCatalog.exercises[13]
        assertEquals(WarmupPhase.COOLDOWN, cooldownEx.phase)

        val rootNoBridge = ChoralMethodology.comfortRootFor(
            voices, satb, isDirectorView = false, role = UserRole.SOPRANO,
            guideMode = GuideVoiceMode.WOMEN, exercise = cooldownEx,
            sweepDirection = SweepDirection.DOWN, bridgeEnabled = false
        )
        val rootWithBridge = ChoralMethodology.comfortRootFor(
            voices, satb, isDirectorView = false, role = UserRole.SOPRANO,
            guideMode = GuideVoiceMode.WOMEN, exercise = cooldownEx,
            sweepDirection = SweepDirection.DOWN, bridgeEnabled = true
        )
        assertEquals(rootNoBridge, rootWithBridge)
        assertTrue(ChoralMethodology.fitsVoicePart(voices[3], rootWithBridge, cooldownEx, bridgeEnabled = false))
    }

    @Test
    fun smartSatbChordNotesAvoidSemitoneClashesAcrossAllScaleDegrees() {
        val voices = ChoralCatalog.defaultVoices
        val satb = listOf(true, true, true, true)
        for (root in listOf(43, 45, 48, 52, 55)) {
            for (degOffset in listOf(0, 2, 3, 4, 5, 7, 9, 11)) {
                val chord = ChoralMethodology.smartSatbChordNotes(voices, satb, root, bridgeEnabled = false, melodyOffsetSemitones = degOffset)
                assertEquals(4, chord.size)
                for (i in 0..2) {
                    assertTrue("Chord root=$root offset=$degOffset must be ascending", chord[i] < chord[i + 1])
                }
                val melodyPc = ((degOffset % 12) + 12) % 12
                val chordPcs = chord.map { ((it - root) % 12 + 12) % 12 }
                for (cPc in chordPcs) {
                    val semitoneDiff = abs(cPc - melodyPc).let { minOf(it, 12 - it) }
                    assertTrue(
                        "Root=$root offset=$degOffset (pc=$melodyPc) clashes by semitone with chord pc=$cPc",
                        semitoneDiff != 1
                    )
                }
            }
        }
    }

    @Test
    fun classifyRegisterAndIsAbovePassaggioDetectPassaggioAndHead() {
        val tenor = ChoralCatalog.defaultVoices[1] // loComfort=47, hiComfort=64
        val zone = ChoralCatalog.defaultPassaggioZones[1] // p1=62 (D4), p2=67 (G4)
        assertEquals(VocalRegister.CHEST_LOW, ChoralMethodology.classifyRegister(50, 48, tenor, zone))
        assertEquals(VocalRegister.CHEST_MID, ChoralMethodology.classifyRegister(55, 50, tenor, zone))
        assertEquals(VocalRegister.MIXED, ChoralMethodology.classifyRegister(60, 52, tenor, zone))
        assertEquals(VocalRegister.PASSAGGIO, ChoralMethodology.classifyRegister(63, 55, tenor, zone))
        val customLowerHeadZone = com.example.model.PassaggioZone(firstPassaggioMidi = 59, secondPassaggioMidi = 63)
        assertEquals(VocalRegister.HEAD, ChoralMethodology.classifyRegister(64, 58, tenor, customLowerHeadZone))
        assertEquals(VocalRegister.OUT_OF_RANGE, ChoralMethodology.classifyRegister(tenor.hiComfort + 2, 55, tenor, zone))
        assertFalse(ChoralMethodology.isAbovePassaggio(58, tenor, zone))
        assertTrue(ChoralMethodology.isAbovePassaggio(62, tenor, zone))
    }

    @Test
    fun timeBoxedRoutineAndEffectiveRepsProduceAccurateDurationEstimates() {
        val catalog = ChoralCatalog.exercises
        for (targetMins in listOf(5, 8, 12, 15)) {
            val routine = ChoralMethodology.generateTimeBoxedRoutine(targetMins, catalog)
            assertTrue("Generated routine for $targetMins min must have >= 5 steps", routine.steps.size >= 5)
            val actualMins = routine.estimatedSeconds(catalog) / 60.0
            assertTrue(
                "Generated ${targetMins}m routine actual=${actualMins}m out of reasonable bounds",
                actualMins in (targetMins * 0.65)..(targetMins * 1.45)
            )
            routine.steps.forEach { st ->
                val ex = catalog[st.exerciseIndex]
                val eff = ChoralMethodology.effectiveRepsForStep(st, ex, 75)
                assertTrue(eff >= 1)
            }
        }
    }

    @Test
    fun breathCycleSupportsTwentyFourExhaleBeatsAndJustIntonationDiffersFromEqual() {
        val twentyFourEnd = ChoralMethodology.computeBreathStep(
            elapsedBeatsRaw = 4f + 4f + 23.5f,
            inhaleBeats = 4, holdBeats = 4, exhaleBeats = 24, restBeats = 2
        )
        assertEquals(BreathPhase.EXHALE, twentyFourEnd.phase)
        assertEquals(24, twentyFourEnd.beatDotsTotal)
        assertEquals(23, twentyFourEnd.beatDotsActive)
        assertEquals("/ʃ/", twentyFourEnd.syllable)

        val eqThirdHz = NoteHelper.frequencyHzDouble(64, 440, TuningSystem.EQUAL, tonalRootMidi = 60)
        val justThirdHz = NoteHelper.frequencyHzDouble(64, 440, TuningSystem.JUST, tonalRootMidi = 60)
        val c4Hz = NoteHelper.frequencyHzDouble(60, 440, TuningSystem.EQUAL, tonalRootMidi = 60)
        assertEquals(c4Hz * (5.0 / 4.0), justThirdHz, 0.001)
        assertTrue("Just major third must be flatter (~13.7c) than 12-TET", justThirdHz < eqThirdHz)
    }

    @Test
    fun customExerciseIdResolvesDurationAndStepDetailsWithoutCatalogCollision() {
        val customPat = VocalExercise(
            index = ChoralCatalog.exercises.size,
            id = "custom_pat_42",
            name = "Arpegio de prueba",
            category = ExerciseCategory.RESONANCE,
            style = ExerciseStyle.LEGATO,
            goal = "Objetivo",
            how = "Cómo",
            avoid = "Evita",
            dirGoal = "Dir objetivo",
            dirHow = "Dir cómo",
            dirAvoid = "Dir evita",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "ma", vowel = "a", scaleDegree = "1"),
                ExerciseEvent(listOf(4), 1f, syllable = "me", vowel = "e", scaleDegree = "3"),
                ExerciseEvent(listOf(7), 2f, syllable = "mi", vowel = "i", scaleDegree = "5")
            ),
            tailBeats = 1f,
            scalePatternLabel = "1–3–5",
            defaultBpm = 92
        )
        val routine = VocalRoutine(
            id = "custom_99",
            name = "Rutina con patrón",
            accentColor = androidx.compose.ui.graphics.Color(0xFFD97706),
            description = "Prueba",
            tags = listOf("Propia"),
            steps = listOf(
                RoutineStep(0, 92, 6, SweepDirection.UP_DOWN, customPat.name, customExerciseId = customPat.id)
            )
        )
        val sec = routine.estimatedSeconds(ChoralCatalog.exercises, customExercises = listOf(customPat))
        // 4 count-in + 6*(4 + 1) + 5*2 = 44 beats at 92 bpm -> ~28.7 s
        assertEquals(44.0 * (60.0 / 92.0), sec, 0.25)
    }

    @Test
    fun sovtDurationSecScalesEffectiveRepsAndSirenExpectedOffsetInterpolatesSmoothly() {
        val sovtEx = ChoralCatalog.exercises[2] // usesSovtTimer = true
        val step = RoutineStep(2, 92, 12, SweepDirection.UP_DOWN, "SOVT")
        val repsShort = ChoralMethodology.effectiveRepsForStep(step, sovtEx, sovtDurationSec = 30)
        val repsLong = ChoralMethodology.effectiveRepsForStep(step, sovtEx, sovtDurationSec = 150)
        assertTrue("Longer SOVT timer must produce more cycles ($repsLong > $repsShort)", repsLong > repsShort)

        val siren5 = ChoralCatalog.exercises[14] // 0 (0..1.5) -> 7 (1.5..3.5) -> 0 (3.5..5.5)
        val atStart = ChoralMethodology.expectedOffsetAtBeat(siren5, 0.5f)
        val atMidAscent = ChoralMethodology.expectedOffsetAtBeat(siren5, 2.5f)
        val atApex = ChoralMethodology.expectedOffsetAtBeat(siren5, 3.5f)
        assertEquals(0f, atStart, 0.01f)
        assertEquals(3.5f, atMidAscent, 0.05f)
        assertEquals(7f, atApex, 0.05f)
    }

    @Test
    fun pedagogicalSequenceOrdersAllBuiltInsByPhaseAndNeverWrapsCooldownIntoSovt() {
        val catalog = ChoralCatalog.exercises
        val ordered = ChoralMethodology.pedagogicalSequence(catalog)
        assertEquals(catalog.size, ordered.size)
        assertEquals("body_align", ordered.first().id)
        assertEquals("cooldown_hum", ordered.last().id)
        for (i in 0 until ordered.lastIndex) {
            assertTrue(
                "Phase order must not decrease (${ordered[i].id} -> ${ordered[i + 1].id})",
                ordered[i].phase.order <= ordered[i + 1].phase.order
            )
        }
        val cooldown = catalog.first { it.id == "cooldown_hum" }
        val body = catalog.first { it.id == "body_align" }
        assertNull(ChoralMethodology.adjacentPedagogicalExercise(body, catalog, -1))
        assertNull(ChoralMethodology.adjacentPedagogicalExercise(cooldown, catalog, +1))
        val resRound = catalog.first { it.id == "resonance_round" }
        assertEquals(
            "mix_descent_downhill",
            ChoralMethodology.adjacentPedagogicalExercise(resRound, catalog, +1)?.id
        )
    }

    @Test
    fun recommendNextExerciseFollowsVocalLogicAndAdaptsToCoachAccuracy() {
        val catalog = ChoralCatalog.exercises
        val body = catalog.first { it.id == "body_align" }
        val recFromBody = ChoralMethodology.recommendNextExercise(
            current = body,
            allExercises = catalog,
            isDirectorView = true,
            activeRegister = VocalRegister.CHEST_MID
        )
        assertEquals("breath_flow", recFromBody.targetExercise?.id)

        val mix = catalog.first { it.id == "mix_descent_downhill" }
        val recFromMix = ChoralMethodology.recommendNextExercise(
            current = mix,
            allExercises = catalog,
            isDirectorView = true,
            activeRegister = VocalRegister.MIXED,
            coachAccuracyPct = 62
        )
        assertEquals("extension_sixth", recFromMix.targetExercise?.id)
        assertTrue(recFromMix.recommendationTip.contains("62%"))

        val agil = catalog.first { it.id == "agility_scale" }
        val recHighAcc = ChoralMethodology.recommendNextExercise(
            current = agil,
            allExercises = catalog,
            isDirectorView = true,
            activeRegister = VocalRegister.CHEST_MID,
            coachAccuracyPct = 92
        )
        assertEquals("unification_chord", recHighAcc.targetExercise?.id)
        assertTrue(recHighAcc.recommendationTip.contains("92%"))

        val cooldown = catalog.first { it.id == "cooldown_hum" }
        val recCooldown = ChoralMethodology.recommendNextExercise(
            current = cooldown,
            allExercises = catalog,
            isDirectorView = true,
            activeRegister = VocalRegister.CHEST_MID
        )
        assertNull(recCooldown.targetExercise)
        assertTrue(recCooldown.headline.contains("Cierre"))
    }

    @Test
    fun forecastNextModulationDetectsUpcomingExitsEntriesBridgesAndAntiNoise() {
        val voices = ChoralCatalog.defaultVoices
        val allSatb = listOf(true, true, true, true)
        val arpeggio = ChoralCatalog.exercises.first { it.id == "resonance_round" } // 0..7 semitones

        // Find root where Bass fits now, Bass drops out on root+1, and Tenor stays active
        val bassExitRoot = (40..60).firstOrNull { r ->
            ChoralMethodology.fitsVoicePart(voices[0], r, arpeggio, false) &&
                !ChoralMethodology.fitsVoicePart(voices[0], r + 1, arpeggio, false) &&
                ChoralMethodology.fitsVoicePart(voices[1], r + 1, arpeggio, false)
        }
        assertNotNull("Expected Bass upper boundary root", bassExitRoot)
        val exitForecast = ChoralMethodology.forecastNextModulation(
            rootMidi = bassExitRoot!!,
            currentDirection = 1,
            stepSemitones = 1,
            sweepDirection = SweepDirection.UP_DOWN,
            bridgeEnabled = false,
            voices = voices,
            satbEnabled = allSatb,
            isDirectorView = true,
            role = UserRole.DIRECTOR,
            guideMode = GuideVoiceMode.BOTH,
            exercise = arpeggio,
            lockPitch = false,
            notation = NoteNotation.LATIN
        )
        assertEquals(ChoralMethodology.VoiceTransition.LEAVING_NEXT, exitForecast.perVoice[0].transition)
        assertEquals(AlertLevel.STOP, exitForecast.alertLevel)
        assertTrue("Forecast '${exitForecast.summaryText}' should announce Bass leaving", exitForecast.summaryText.contains("Salen B"))

        // Descending back into Bass range should predict ENTERING_NEXT
        val entryForecast = ChoralMethodology.forecastNextModulation(
            rootMidi = bassExitRoot + 1,
            currentDirection = -1,
            stepSemitones = 1,
            sweepDirection = SweepDirection.UP_DOWN,
            bridgeEnabled = false,
            voices = voices,
            satbEnabled = allSatb,
            isDirectorView = true,
            role = UserRole.DIRECTOR,
            guideMode = GuideVoiceMode.BOTH,
            exercise = arpeggio,
            lockPitch = false,
            notation = NoteNotation.LATIN
        )
        assertEquals(ChoralMethodology.VoiceTransition.ENTERING_NEXT, entryForecast.perVoice[0].transition)
        assertTrue("Forecast '${entryForecast.summaryText}' should announce Bass entering", entryForecast.summaryText.contains("Entran B"))

        // Steady comfort root with no transition should produce empty forecast text (anti-noise)
        val steadyForecast = ChoralMethodology.forecastNextModulation(
            rootMidi = 48,
            currentDirection = 1,
            stepSemitones = 1,
            sweepDirection = SweepDirection.UP_DOWN,
            bridgeEnabled = false,
            voices = voices,
            satbEnabled = allSatb,
            isDirectorView = true,
            role = UserRole.DIRECTOR,
            guideMode = GuideVoiceMode.BOTH,
            exercise = arpeggio,
            lockPitch = false,
            notation = NoteNotation.LATIN
        )
        assertEquals("", steadyForecast.summaryText)

        // Locked pitch suppresses next modulation forecast cleanly
        val lockedForecast = ChoralMethodology.forecastNextModulation(
            rootMidi = bassExitRoot,
            currentDirection = 1,
            stepSemitones = 1,
            sweepDirection = SweepDirection.UP_DOWN,
            bridgeEnabled = false,
            voices = voices,
            satbEnabled = allSatb,
            isDirectorView = true,
            role = UserRole.DIRECTOR,
            guideMode = GuideVoiceMode.BOTH,
            exercise = arpeggio,
            lockPitch = true,
            notation = NoteNotation.LATIN
        )
        assertNull(lockedForecast.nextRootMidi)
        assertEquals("", lockedForecast.summaryText)
    }

    @Test
    fun resolveEventPhoneticsIsConsistentAcrossOverrideAndPassaggio() {
        val zone = PassaggioZone(firstPassaggioMidi = 62, secondPassaggioMidi = 67)
        val noEvent = ExerciseEvent(
            notes = listOf(7),
            beats = 1f,
            syllable = "no",
            vowel = "o",
            ipaEs = "[n–o]",
            modVowel = "u",
            scaleDegree = "5"
        )
        val aEvent = ExerciseEvent(
            notes = listOf(12),
            beats = 1f,
            syllable = "za",
            vowel = "a",
            ipaEs = "[z–a]",
            modVowel = "o",
            scaleDegree = "8"
        )

        // Below passaggio: keeps original consonant+vowel
        val below = ChoralMethodology.resolveEventPhonetics(
            event = noEvent,
            rootMidi = 50, // 50 + 7 = 57 < 62
            shift = 0,
            allowVowelMod = true,
            passaggioZone = zone,
            activeRegister = VocalRegister.CHEST_MID,
            ipaPreference = VowelIpaPreference.PURE_ES,
            syllableOverride = null
        )
        assertEquals("no", below.syllable)
        assertEquals("o", below.vowel)
        assertFalse(below.isVowelModified)

        // Above passaggio with vowel modification ON: both syllable and vowel align (no->nu, za->zo)
        val aboveNo = ChoralMethodology.resolveEventPhonetics(
            event = noEvent,
            rootMidi = 58, // 58 + 7 = 65 >= 62
            shift = 0,
            allowVowelMod = true,
            passaggioZone = zone,
            activeRegister = VocalRegister.PASSAGGIO,
            ipaPreference = VowelIpaPreference.PURE_ES,
            syllableOverride = null
        )
        assertEquals("nu", aboveNo.syllable)
        assertEquals("u", aboveNo.vowel)
        assertTrue(aboveNo.isVowelModified)
        assertTrue(aboveNo.ipa.contains("o→u"))

        val aboveZa = ChoralMethodology.resolveEventPhonetics(
            event = aEvent,
            rootMidi = 55, // 55 + 12 = 67 >= 62
            shift = 0,
            allowVowelMod = true,
            passaggioZone = zone,
            activeRegister = VocalRegister.PASSAGGIO,
            ipaPreference = VowelIpaPreference.PURE_ES,
            syllableOverride = null
        )
        assertEquals("zo", aboveZa.syllable)
        assertEquals("o", aboveZa.vowel)
        assertTrue(aboveZa.isVowelModified)

        // With vowel modification disabled: preserves original syllable even above passaggio
        val disabledMod = ChoralMethodology.resolveEventPhonetics(
            event = aEvent,
            rootMidi = 55,
            shift = 0,
            allowVowelMod = false,
            passaggioZone = zone,
            activeRegister = VocalRegister.PASSAGGIO,
            ipaPreference = VowelIpaPreference.PURE_ES,
            syllableOverride = null
        )
        assertEquals("za", disabledMod.syllable)
        assertFalse(disabledMod.isVowelModified)

        // Explicit user override replaces any preset/modified vowel uniformly
        val overridden = ChoralMethodology.resolveEventPhonetics(
            event = aEvent,
            rootMidi = 55,
            shift = 0,
            allowVowelMod = true,
            passaggioZone = zone,
            activeRegister = VocalRegister.PASSAGGIO,
            ipaPreference = VowelIpaPreference.PURE_ES,
            syllableOverride = "u"
        )
        assertEquals("u", overridden.syllable)
        assertEquals("u", overridden.vowel)
        assertFalse(overridden.isVowelModified)
    }
}
