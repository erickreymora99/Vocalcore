package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.StoredSettings
import com.example.model.NoteNotation
import com.example.model.ThemeMode
import com.example.model.TimbreType
import com.example.widget.PianoWidgetProvider
import com.example.widget.PianoWidgetSettings
import com.example.widget.PianoWidgetSnapshot
import com.example.widget.PianoWidgetStateStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PianoWidgetTest {

    @After
    fun tearDown() {
        PianoWidgetStateStore.setTransientPlayback(sustaining = false, highlightMidi = null)
    }

    @Test
    fun `state store persists fields and syncs only relevant settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initial = PianoWidgetStateStore.read(context)
        assertEquals(4, initial.octave)
        assertNull(initial.lastMidi)
        assertFalse(initial.holdEnabled)

        assertEquals(3, PianoWidgetStateStore.saveOctave(context, 3).octave)
        assertTrue(PianoWidgetStateStore.saveHoldEnabled(context, true).holdEnabled)
        assertEquals(69, PianoWidgetStateStore.saveLastMidi(context, 69).lastMidi)

        val base = StoredSettings()
        assertTrue(PianoWidgetStateStore.syncFromStoredSettings(context, base))
        assertFalse(PianoWidgetStateStore.syncFromStoredSettings(context, base.copy(bpm = 124)))
        assertTrue(
            PianoWidgetStateStore.syncFromStoredSettings(
                context,
                base.copy(
                    a4Hz = 442,
                    noteNotation = NoteNotation.ANGLO,
                    themeMode = ThemeMode.DARK,
                    timbre = TimbreType.ORGAN
                )
            )
        )
        val cached = PianoWidgetStateStore.readSettings(context)
        assertEquals(442, cached.a4Hz)
        assertEquals(NoteNotation.ANGLO, cached.notation)
        assertEquals(ThemeMode.DARK, cached.themeMode)
        assertEquals(TimbreType.ORGAN, cached.timbre)
    }

    @Test
    fun `compact and expanded remote views apply cleanly in dark and light themes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snapshot = PianoWidgetSnapshot(
            octave = 4,
            lastMidi = 69,
            holdEnabled = true,
            isSustaining = true,
            activeHighlightMidi = 69,
            settings = PianoWidgetSettings(themeMode = ThemeMode.DARK, a4Hz = 440, notation = NoteNotation.LATIN)
        )

        val compactView = PianoWidgetProvider
            .buildSingleRemoteViews(context, snapshot, isExpanded = false, isWide = true)
            .apply(context, FrameLayout(context))
        assertEquals("La4", compactView.findViewById<TextView>(R.id.tv_note).text.toString())
        assertEquals(View.VISIBLE, compactView.findViewById<View>(R.id.btn_stop).visibility)
        assertEquals(View.GONE, compactView.findViewById<View>(R.id.tv_hold).visibility)
        assertEquals("", compactView.findViewById<TextView>(R.id.key_1).text.toString())

        val compactShortView = PianoWidgetProvider
            .buildSingleRemoteViews(
                context,
                snapshot.copy(holdEnabled = false, isSustaining = false),
                isExpanded = false,
                isWide = true
            )
            .apply(context, FrameLayout(context))
        assertEquals("Corto", compactShortView.findViewById<TextView>(R.id.tv_hold).text.toString())

        val expandedView = PianoWidgetProvider
            .buildSingleRemoteViews(
                context,
                snapshot.copy(
                    isSustaining = false,
                    settings = snapshot.settings.copy(themeMode = ThemeMode.LIGHT)
                ),
                isExpanded = true,
                isWide = true
            )
            .apply(context, FrameLayout(context))
        assertEquals("La4", expandedView.findViewById<TextView>(R.id.tv_note).text.toString())
        assertEquals(View.GONE, expandedView.findViewById<View>(R.id.btn_stop).visibility)
        assertEquals("Do♯", expandedView.findViewById<TextView>(R.id.key_1).text.toString())
        assertEquals("Sostener", expandedView.findViewById<TextView>(R.id.tv_hold).text.toString())
        assertNotNull(expandedView.findViewById<View>(R.id.tv_hold))
    }

    @Test
    fun `responsive remote views build and provider handles lifecycle safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AppWidgetManager.getInstance(context)
        val provider = PianoWidgetProvider()

        PianoWidgetStateStore.syncFromStoredSettings(context, StoredSettings())
        val rv = PianoWidgetProvider.buildResponsiveRemoteViews(context, null, PianoWidgetStateStore.read(context))
        assertNotNull(rv)

        provider.onUpdate(context, manager, intArrayOf(101))
        provider.onAppWidgetOptionsChanged(context, manager, 101, Bundle())
        provider.onReceive(
            context,
            Intent(PianoWidgetProvider.ACTION_PLAY_KEY).putExtra(PianoWidgetProvider.EXTRA_SEMITONE, 99)
        )
        provider.onDisabled(context)
    }
}
