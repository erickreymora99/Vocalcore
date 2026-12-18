package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.model.NoteHelper
import com.example.model.NoteNotation

/**
 * Resizable 1-octave (C–B) reference piano home-screen widget styled in VocalCor's
 * Paper & Ink palette with light/dark theme sync and instant octave/sustain controls.
 */
class PianoWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_PLAY_KEY = "com.example.widget.action.PLAY_KEY"
        const val ACTION_REPLAY_LAST = "com.example.widget.action.REPLAY_LAST"
        const val ACTION_OCTAVE_DOWN = "com.example.widget.action.OCTAVE_DOWN"
        const val ACTION_OCTAVE_UP = "com.example.widget.action.OCTAVE_UP"
        const val ACTION_TOGGLE_HOLD = "com.example.widget.action.TOGGLE_HOLD"
        const val ACTION_STOP = "com.example.widget.action.STOP"
        const val EXTRA_SEMITONE = "extra_semitone"

        private const val REQ_KEY_BASE = 7100
        private const val REQ_REPLAY = 7120
        private const val REQ_OCT_DOWN = 7121
        private const val REQ_OCT_UP = 7122
        private const val REQ_TOGGLE_HOLD = 7123
        private const val REQ_STOP = 7124
        private const val REQ_OPEN_APP = 7125

        private const val EXPANDED_HEIGHT_DP = 220
        private const val WIDE_COMPACT_WIDTH_DP = 315
        private const val WIDE_EXPANDED_WIDTH_DP = 340

        private val KEY_VIEW_IDS = intArrayOf(
            R.id.key_0,
            R.id.key_1,
            R.id.key_2,
            R.id.key_3,
            R.id.key_4,
            R.id.key_5,
            R.id.key_6,
            R.id.key_7,
            R.id.key_8,
            R.id.key_9,
            R.id.key_10,
            R.id.key_11
        )

        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val component = ComponentName(appContext, PianoWidgetProvider::class.java)
            val ids = runCatching { manager.getAppWidgetIds(component) }.getOrNull() ?: return
            if (ids.isEmpty()) return
            val snapshot = PianoWidgetStateStore.read(appContext)
            for (id in ids) {
                updateSingleWidget(appContext, manager, id, snapshot)
            }
        }

        internal fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: PianoWidgetSnapshot
        ) {
            val options = manager.getAppWidgetOptions(appWidgetId)
            val views = buildResponsiveRemoteViews(context, options, snapshot)
            manager.updateAppWidget(appWidgetId, views)
        }

        internal fun buildResponsiveRemoteViews(
            context: Context,
            options: Bundle?,
            snapshot: PianoWidgetSnapshot
        ): RemoteViews {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val compactNarrow = buildSingleRemoteViews(context, snapshot, isExpanded = false, isWide = false)
                val compactWide = buildSingleRemoteViews(context, snapshot, isExpanded = false, isWide = true)
                val expandedNarrow = buildSingleRemoteViews(context, snapshot, isExpanded = true, isWide = false)
                val expandedWide = buildSingleRemoteViews(context, snapshot, isExpanded = true, isWide = true)
                return RemoteViews(
                    mapOf(
                        SizeF(250f, 110f) to compactNarrow,
                        SizeF(WIDE_COMPACT_WIDTH_DP.toFloat(), 110f) to compactWide,
                        SizeF(250f, EXPANDED_HEIGHT_DP.toFloat()) to expandedNarrow,
                        SizeF(WIDE_EXPANDED_WIDTH_DP.toFloat(), EXPANDED_HEIGHT_DP.toFloat()) to expandedWide
                    )
                )
            }
            val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320) ?: 320
            val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120) ?: 120
            val isExpanded = minHeight >= EXPANDED_HEIGHT_DP
            val isWide = minWidth >= if (isExpanded) WIDE_EXPANDED_WIDTH_DP else WIDE_COMPACT_WIDTH_DP
            return buildSingleRemoteViews(context, snapshot, isExpanded = isExpanded, isWide = isWide)
        }

        internal fun buildSingleRemoteViews(
            context: Context,
            snapshot: PianoWidgetSnapshot,
            isExpanded: Boolean,
            isWide: Boolean
        ): RemoteViews {
            val layoutId = if (isExpanded) R.layout.widget_piano_expanded else R.layout.widget_piano_compact
            val views = RemoteViews(context.packageName, layoutId)
            val settings = snapshot.settings
            val isDark = PianoWidgetHelper.resolveIsDark(context, settings.themeMode)

            val inkColor = if (isDark) 0xFFF2ECE2.toInt() else 0xFF1D1A16.toInt()
            val inkSecondary = if (isDark) 0xFFB5ACA0.toInt() else 0xFF5E564B.toInt()
            val accentColor = if (isDark) 0xFFE09F67.toInt() else 0xFFB3532B.toInt()
            val onAccentColor = if (isDark) 0xFF1F1208.toInt() else 0xFFFFFFFF.toInt()
            val onStopColor = if (isDark) 0xFF1F1208.toInt() else 0xFFFFFFFF.toInt()
            val feltColor = if (isDark) 0xFF632424.toInt() else 0xFF7D2E2E.toInt()
            val ivoryInk = 0xFF1D1A16.toInt()
            val ivorySecondary = 0xFF5E564B.toInt()
            val ivoryActiveText = if (isDark) 0xFF7A3214.toInt() else 0xFF8F3B18.toInt()
            val ebonyText = 0xFFEAE2D6.toInt()
            val ebonyActiveText = if (isDark) 0xFF1F1208.toInt() else 0xFFFFFFFF.toInt()

            val bgRes = if (isDark) R.drawable.widget_piano_bg_dark else R.drawable.widget_piano_bg_light
            val capsuleRes = if (isDark) R.drawable.widget_capsule_dark else R.drawable.widget_capsule_light
            val pillRes = if (isDark) R.drawable.widget_pill_dark else R.drawable.widget_pill_light
            val pillActiveRes = if (isDark) R.drawable.widget_pill_active_dark else R.drawable.widget_pill_active_light
            val pillStopRes = if (isDark) R.drawable.widget_pill_stop_dark else R.drawable.widget_pill_stop_light
            val rippleRes = if (isDark) R.drawable.widget_ripple_dark else R.drawable.widget_ripple_light
            val keybedRes = if (isDark) R.drawable.widget_keybed_bg_dark else R.drawable.widget_keybed_bg_light
            val whiteActiveRes = if (isDark) R.drawable.widget_key_white_active_dark else R.drawable.widget_key_white_active_light
            val blackActiveRes = if (isDark) R.drawable.widget_key_black_active_dark else R.drawable.widget_key_black_active_light

            views.setInt(android.R.id.background, "setBackgroundResource", bgRes)
            views.setInt(R.id.note_badge, "setBackgroundResource", capsuleRes)
            views.setInt(R.id.octave_stepper, "setBackgroundResource", capsuleRes)
            views.setInt(R.id.btn_oct_down, "setBackgroundResource", rippleRes)
            views.setInt(R.id.btn_oct_up, "setBackgroundResource", rippleRes)
            views.setInt(R.id.keybed_container, "setBackgroundResource", keybedRes)
            views.setInt(R.id.felt_rail, "setBackgroundColor", feltColor)

            // Note badge readout
            val lastMidi = snapshot.lastMidi
            val brandColor = if (snapshot.isSustaining || snapshot.activeHighlightMidi != null) accentColor else inkSecondary
            views.setInt(R.id.iv_brand, "setColorFilter", brandColor)
            views.setTextColor(R.id.tv_note, if (lastMidi != null) inkColor else inkSecondary)
            views.setTextColor(R.id.tv_subtitle, if (snapshot.isSustaining) accentColor else inkSecondary)

            if (lastMidi != null) {
                val noteLabel = NoteHelper.noteName(lastMidi, settings.notation)
                val freqStr = PianoWidgetHelper.formatFrequency(lastMidi, settings.a4Hz)
                val freqText = context.getString(R.string.widget_piano_freq_fmt, freqStr)
                views.setTextViewText(R.id.tv_note, noteLabel)
                views.setContentDescription(
                    R.id.note_badge,
                    context.getString(R.string.widget_piano_replay_cd, noteLabel)
                )
                if (isExpanded) {
                    val sub = if (snapshot.isSustaining) {
                        "${context.getString(R.string.widget_piano_sustaining)} · $freqText"
                    } else {
                        freqText
                    }
                    views.setTextViewText(R.id.tv_subtitle, sub)
                    views.setViewVisibility(R.id.tv_subtitle, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.tv_subtitle, View.GONE)
                }
            } else {
                val defaultLabel = NoteHelper.noteName(PianoWidgetHelper.CONCERT_A4_MIDI, settings.notation)
                views.setTextViewText(
                    R.id.tv_note,
                    if (isExpanded) context.getString(R.string.widget_piano_ready) else "—"
                )
                views.setContentDescription(
                    R.id.note_badge,
                    context.getString(R.string.widget_piano_replay_cd, defaultLabel)
                )
                if (isExpanded) {
                    views.setTextViewText(
                        R.id.tv_subtitle,
                        context.getString(R.string.widget_piano_a4_fmt, settings.a4Hz)
                    )
                    views.setViewVisibility(R.id.tv_subtitle, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.tv_subtitle, View.GONE)
                }
            }
            views.setOnClickPendingIntent(
                R.id.note_badge,
                broadcastPendingIntent(context, REQ_REPLAY, ACTION_REPLAY_LAST)
            )

            // Octave stepper
            val canStepDown = snapshot.octave > PianoWidgetHelper.MIN_OCTAVE
            val canStepUp = snapshot.octave < PianoWidgetHelper.MAX_OCTAVE
            val octText = if (isExpanded || isWide) {
                context.getString(R.string.widget_piano_octave_short, snapshot.octave)
            } else {
                snapshot.octave.toString()
            }
            views.setTextViewText(R.id.tv_octave, octText)
            views.setTextColor(R.id.tv_octave, inkColor)
            views.setContentDescription(
                R.id.tv_octave,
                context.getString(R.string.widget_piano_octave_cd, snapshot.octave)
            )
            views.setInt(R.id.btn_oct_down, "setColorFilter", inkColor)
            views.setInt(R.id.btn_oct_up, "setColorFilter", inkColor)
            views.setInt(R.id.btn_oct_down, "setImageAlpha", if (canStepDown) 255 else 78)
            views.setInt(R.id.btn_oct_up, "setImageAlpha", if (canStepUp) 255 else 78)
            views.setOnClickPendingIntent(
                R.id.btn_oct_down,
                broadcastPendingIntent(context, REQ_OCT_DOWN, ACTION_OCTAVE_DOWN)
            )
            views.setOnClickPendingIntent(
                R.id.btn_oct_up,
                broadcastPendingIntent(context, REQ_OCT_UP, ACTION_OCTAVE_UP)
            )

            // Short / sustain mode toggle
            val holdFg = if (snapshot.holdEnabled) onAccentColor else inkSecondary
            val holdIcon = if (snapshot.holdEnabled) R.drawable.ic_widget_sustain else R.drawable.ic_widget_note_short
            val holdLabel = when {
                !snapshot.holdEnabled -> context.getString(R.string.widget_piano_short)
                isExpanded -> context.getString(R.string.widget_piano_hold)
                else -> context.getString(R.string.widget_piano_hold_short)
            }
            val showHoldLabel = if (isExpanded) {
                isWide || !snapshot.isSustaining
            } else {
                isWide && !snapshot.isSustaining
            }
            views.setInt(R.id.btn_hold, "setBackgroundResource", if (snapshot.holdEnabled) pillActiveRes else pillRes)
            views.setImageViewResource(R.id.iv_hold, holdIcon)
            views.setInt(R.id.iv_hold, "setColorFilter", holdFg)
            views.setTextViewText(R.id.tv_hold, holdLabel)
            views.setTextColor(R.id.tv_hold, if (snapshot.holdEnabled) onAccentColor else inkColor)
            views.setViewVisibility(R.id.tv_hold, if (showHoldLabel) View.VISIBLE else View.GONE)
            views.setContentDescription(
                R.id.btn_hold,
                context.getString(
                    if (snapshot.holdEnabled) R.string.widget_piano_hold_on_cd else R.string.widget_piano_hold_cd
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_hold,
                broadcastPendingIntent(context, REQ_TOGGLE_HOLD, ACTION_TOGGLE_HOLD)
            )

            // Stop button (visible while sustaining)
            views.setInt(R.id.btn_stop, "setBackgroundResource", pillStopRes)
            views.setInt(R.id.iv_stop, "setColorFilter", onStopColor)
            views.setViewVisibility(R.id.btn_stop, if (snapshot.isSustaining) View.VISIBLE else View.GONE)
            if (isExpanded) {
                views.setTextColor(R.id.tv_stop, onStopColor)
                views.setViewVisibility(R.id.tv_stop, if (isWide) View.VISIBLE else View.GONE)
            }
            views.setOnClickPendingIntent(
                R.id.btn_stop,
                broadcastPendingIntent(context, REQ_STOP, ACTION_STOP)
            )

            // Open full piano shortcut (yields space on ultra-narrow compact only while Stop is active)
            val showOpen = isExpanded || isWide || !snapshot.isSustaining
            views.setViewVisibility(R.id.btn_open, if (showOpen) View.VISIBLE else View.GONE)
            views.setInt(R.id.btn_open, "setBackgroundResource", pillRes)
            views.setInt(R.id.iv_open, "setColorFilter", inkSecondary)
            views.setOnClickPendingIntent(R.id.btn_open, openPianoPendingIntent(context))

            // 12 piano keys (1 octave)
            val blackTextSizeSp = if (settings.notation == NoteNotation.ANGLO) 10f else 8.5f
            for (semitone in 0 until 12) {
                val viewId = KEY_VIEW_IDS[semitone]
                val midi = PianoWidgetHelper.midiForKey(snapshot.octave, semitone)
                val isActive = snapshot.activeHighlightMidi == midi
                val fullName = NoteHelper.noteName(midi, settings.notation)
                val isBlack = NoteHelper.isBlackKey(midi)

                if (isBlack) {
                    views.setInt(
                        viewId,
                        "setBackgroundResource",
                        if (isActive) blackActiveRes else R.drawable.widget_key_black
                    )
                    if (isExpanded) {
                        views.setTextViewText(
                            viewId,
                            PianoWidgetHelper.blackKeyLabel(snapshot.octave, semitone, settings.notation)
                        )
                        views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, blackTextSizeSp)
                        views.setTextColor(viewId, if (isActive) ebonyActiveText else ebonyText)
                    } else {
                        views.setTextViewText(viewId, "")
                    }
                } else {
                    views.setInt(
                        viewId,
                        "setBackgroundResource",
                        if (isActive) whiteActiveRes else R.drawable.widget_key_white
                    )
                    views.setTextViewText(
                        viewId,
                        PianoWidgetHelper.whiteKeyLabel(snapshot.octave, semitone, settings.notation)
                    )
                    val labelColor = when {
                        isActive -> ivoryActiveText
                        semitone == 0 -> ivoryInk
                        else -> ivorySecondary
                    }
                    views.setTextColor(viewId, labelColor)
                }

                views.setContentDescription(
                    viewId,
                    context.getString(R.string.widget_piano_play_key_cd, fullName)
                )
                views.setOnClickPendingIntent(
                    viewId,
                    broadcastPendingIntent(context, REQ_KEY_BASE + semitone, ACTION_PLAY_KEY, semitone)
                )
            }

            return views
        }

        private fun broadcastPendingIntent(
            context: Context,
            requestCode: Int,
            action: String,
            semitone: Int? = null
        ): PendingIntent {
            val intent = Intent(context, PianoWidgetProvider::class.java).apply {
                this.action = action
                if (semitone != null) putExtra(EXTRA_SEMITONE, semitone)
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun openPianoPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_PIANO
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                REQ_OPEN_APP,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        // Render immediately with cached settings so the home screen never waits on DataStore
        val cached = PianoWidgetStateStore.read(context)
        for (id in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, id, cached)
        }
        // Sync persisted DataStore settings once if not cached yet
        if (!PianoWidgetStateStore.isSettingsSynced(context)) {
            val pending = goAsync()
            PianoWidgetAudioController.runBroadcastAsync(pending) {
                val before = cached.settings
                val after = PianoWidgetStateStore.ensureSettingsLoaded(context)
                if (after != before) {
                    refreshAll(context)
                }
                false
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val snapshot = PianoWidgetStateStore.read(context)
        val views = buildResponsiveRemoteViews(context, newOptions, snapshot)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        PianoWidgetAudioController.shutdown(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == null) {
            super.onReceive(context, intent)
            return
        }
        when (action) {
            ACTION_PLAY_KEY -> {
                val semitone = intent.getIntExtra(EXTRA_SEMITONE, -1)
                if (semitone !in 0..11) return
                val pending = goAsync()
                PianoWidgetAudioController.runBroadcastAsync(pending) {
                    PianoWidgetAudioController.playSemitone(context, semitone) {
                        refreshAll(context)
                    }
                }
            }
            ACTION_REPLAY_LAST -> {
                val pending = goAsync()
                PianoWidgetAudioController.runBroadcastAsync(pending) {
                    PianoWidgetAudioController.replayLast(context) {
                        refreshAll(context)
                    }
                }
            }
            ACTION_OCTAVE_DOWN -> {
                val pending = goAsync()
                PianoWidgetAudioController.runBroadcastAsync(pending) {
                    PianoWidgetAudioController.stepOctave(context, -1) {
                        refreshAll(context)
                    }
                }
            }
            ACTION_OCTAVE_UP -> {
                val pending = goAsync()
                PianoWidgetAudioController.runBroadcastAsync(pending) {
                    PianoWidgetAudioController.stepOctave(context, 1) {
                        refreshAll(context)
                    }
                }
            }
            ACTION_TOGGLE_HOLD -> {
                val pending = goAsync()
                PianoWidgetAudioController.runBroadcastAsync(pending) {
                    PianoWidgetAudioController.toggleHold(context) {
                        refreshAll(context)
                    }
                }
            }
            ACTION_STOP -> {
                val pending = goAsync()
                PianoWidgetAudioController.runBroadcastAsync(pending) {
                    PianoWidgetAudioController.stop(context) {
                        refreshAll(context)
                    }
                    false
                }
            }
            else -> super.onReceive(context, intent)
        }
    }
}
