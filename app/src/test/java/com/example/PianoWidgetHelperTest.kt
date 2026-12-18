package com.example

import com.example.audio.PlaybackBridge
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.widget.PianoWidgetHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PianoWidgetHelperTest {

    @After
    fun tearDown() {
        PlaybackBridge.activeSource = null
        PlaybackBridge.onStopRequested = null
        PlaybackBridge.onWidgetStopRequested = null
    }

    @Test
    fun `octave clamping stays within C2 to B5`() {
        assertEquals(2, PianoWidgetHelper.clampOctave(0))
        assertEquals(2, PianoWidgetHelper.clampOctave(1))
        assertEquals(4, PianoWidgetHelper.clampOctave(4))
        assertEquals(5, PianoWidgetHelper.clampOctave(6))
        assertEquals(5, PianoWidgetHelper.clampOctave(9))
    }

    @Test
    fun `midi mapping stays inside NoteHelper range for all 12 semitones`() {
        assertEquals(NoteHelper.MIN_MIDI, PianoWidgetHelper.midiForKey(2, 0))
        assertEquals(60, PianoWidgetHelper.midiForKey(4, 0))
        assertEquals(69, PianoWidgetHelper.midiForKey(4, 9))
        assertEquals(83, PianoWidgetHelper.midiForKey(5, 11))
        assertEquals(60, PianoWidgetHelper.midiForKey(4, -3))
        assertEquals(71, PianoWidgetHelper.midiForKey(4, 15))
    }

    @Test
    fun `key labels format properly in latin and anglo notation`() {
        assertEquals("Do4", PianoWidgetHelper.whiteKeyLabel(4, 0, NoteNotation.LATIN))
        assertEquals("Sol", PianoWidgetHelper.whiteKeyLabel(4, 7, NoteNotation.LATIN))
        assertEquals("Do♯", PianoWidgetHelper.blackKeyLabel(4, 1, NoteNotation.LATIN))
        assertEquals("C3", PianoWidgetHelper.whiteKeyLabel(3, 0, NoteNotation.ANGLO))
        assertEquals("G", PianoWidgetHelper.whiteKeyLabel(3, 7, NoteNotation.ANGLO))
        assertEquals("F♯", PianoWidgetHelper.blackKeyLabel(3, 6, NoteNotation.ANGLO))
    }

    @Test
    fun `frequency formatting trims zero decimal and preserves tenths`() {
        assertEquals("440", PianoWidgetHelper.formatFrequency(69, 440))
        assertEquals("432", PianoWidgetHelper.formatFrequency(69, 432))
        assertEquals("261.6", PianoWidgetHelper.formatFrequency(60, 440))
    }

    @Test
    fun `playback bridge requests stop on both app and widget callbacks`() {
        var appStopped = false
        var widgetStopped = false
        PlaybackBridge.onStopRequested = { appStopped = true }
        PlaybackBridge.onWidgetStopRequested = { widgetStopped = true }

        PlaybackBridge.requestStopAll()

        assertTrue(appStopped)
        assertTrue(widgetStopped)
    }
}
