package com.example.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.R
import com.example.audio.ChoralSynthEngine
import com.example.audio.PlaybackBridge
import com.example.audio.PlaybackForegroundService
import com.example.model.AmbienceType
import com.example.model.NoteHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * Self-contained, battery-conscious audio controller for the home-screen piano widget.
 * Lazily starts a ChoralSynthEngine on first tap, releases it automatically after idle
 * inactivity, and delegates only active sustained notes to PlaybackForegroundService.
 */
object PianoWidgetAudioController {
    private const val BRIEF_DURATION_SEC = 0.48f
    private const val BRIEF_DURATION_MS = 480L
    private const val BRIEF_VOLUME = 0.28f
    private const val BRIEF_RELEASE_SEC = 0.11f
    private const val RECEIVER_KEEP_ALIVE_MS = 950L
    private const val HOLD_SAFETY_TIMEOUT_MS = 120_000L
    private const val IDLE_SHUTDOWN_MS = 22_000L
    private const val HOLD_KEY_ID = "widget_piano_hold"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val stateLock = Any()

    private var synth: ChoralSynthEngine? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var appContextRef: WeakReference<Context>? = null

    private var briefClearJob: Job? = null
    private var holdTimeoutJob: Job? = null
    private var idleShutdownJob: Job? = null
    private var receiverTimeoutJob: Job? = null
    private var activePendingResult: BroadcastReceiver.PendingResult? = null

    @Volatile
    private var hasActiveAudio = false

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                val ctx = appContextRef?.get() ?: return@OnAudioFocusChangeListener
                stop(ctx) { PianoWidgetProvider.refreshAll(ctx) }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                synchronized(stateLock) { synth?.setAudioFocusDuck(true) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                synchronized(stateLock) { synth?.setAudioFocusDuck(false) }
            }
        }
    }

    /**
     * Runs a widget broadcast action off the main thread while safely tracking and
     * finishing any PendingResult so rapid taps never leak or exceed the 10 s limit.
     */
    fun runBroadcastAsync(
        pendingResult: BroadcastReceiver.PendingResult?,
        action: suspend () -> Boolean
    ) {
        if (pendingResult != null) {
            synchronized(stateLock) {
                receiverTimeoutJob?.cancel()
                receiverTimeoutJob = null
                finishPendingLocked(activePendingResult)
                activePendingResult = pendingResult
            }
        }
        scope.launch {
            val startedBrief = runCatching { action() }.getOrDefault(false)
            if (pendingResult == null) return@launch
            val keepAliveForBrief = startedBrief || (hasActiveAudio && !PianoWidgetStateStore.isCurrentlySustaining())
            if (keepAliveForBrief) {
                synchronized(stateLock) {
                    if (activePendingResult === pendingResult) {
                        receiverTimeoutJob?.cancel()
                        receiverTimeoutJob = scope.launch {
                            delay(RECEIVER_KEEP_ALIVE_MS)
                            synchronized(stateLock) {
                                if (activePendingResult === pendingResult) {
                                    finishPendingLocked(pendingResult)
                                    activePendingResult = null
                                }
                            }
                        }
                    } else {
                        finishPendingLocked(pendingResult)
                    }
                }
            } else {
                synchronized(stateLock) {
                    if (activePendingResult === pendingResult) {
                        activePendingResult = null
                    }
                    finishPendingLocked(pendingResult)
                }
            }
        }
    }

    suspend fun playSemitone(context: Context, semitone: Int, onRefresh: () -> Unit): Boolean {
        val appContext = context.applicationContext
        PianoWidgetStateStore.ensureSettingsLoaded(appContext)
        val snapshot = PianoWidgetStateStore.read(appContext)
        val midi = PianoWidgetHelper.midiForKey(snapshot.octave, semitone)
        return playMidiInternal(appContext, snapshot, midi, onRefresh)
    }

    suspend fun replayLast(context: Context, onRefresh: () -> Unit): Boolean {
        val appContext = context.applicationContext
        PianoWidgetStateStore.ensureSettingsLoaded(appContext)
        val snapshot = PianoWidgetStateStore.read(appContext)
        val targetMidi = snapshot.lastMidi ?: PianoWidgetHelper.CONCERT_A4_MIDI
        if (snapshot.isSustaining && snapshot.activeHighlightMidi == targetMidi) {
            stop(appContext, onRefresh)
            return false
        }
        return playMidiInternal(appContext, snapshot, targetMidi, onRefresh)
    }

    suspend fun toggleHold(context: Context, onRefresh: () -> Unit): Boolean {
        val appContext = context.applicationContext
        PianoWidgetStateStore.ensureSettingsLoaded(appContext)
        val current = PianoWidgetStateStore.read(appContext)
        val nextHold = !current.holdEnabled
        if (current.settings.hapticEnabled) triggerHaptic(appContext)
        PianoWidgetStateStore.saveHoldEnabled(appContext, nextHold)
        if (!nextHold && current.isSustaining) {
            stop(appContext, onRefresh)
        } else {
            onRefresh()
        }
        return false
    }

    suspend fun stepOctave(context: Context, delta: Int, onRefresh: () -> Unit): Boolean {
        val appContext = context.applicationContext
        PianoWidgetStateStore.ensureSettingsLoaded(appContext)
        val current = PianoWidgetStateStore.read(appContext)
        val target = PianoWidgetHelper.clampOctave(current.octave + delta)
        if (target != current.octave) {
            if (current.settings.hapticEnabled) triggerHaptic(appContext)
            PianoWidgetStateStore.saveOctave(appContext, target)
            onRefresh()
        }
        return false
    }

    fun stopIfActive(context: Context) {
        if (!hasActiveAudio && !PianoWidgetStateStore.isCurrentlySustaining()) return
        val appContext = context.applicationContext
        stop(appContext) { PianoWidgetProvider.refreshAll(appContext) }
    }

    fun stop(context: Context, onRefresh: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        val wasSustaining = PianoWidgetStateStore.isCurrentlySustaining()
        val hadHighlight = PianoWidgetStateStore.currentHighlightMidi() != null
        hasActiveAudio = false
        PianoWidgetStateStore.setTransientPlayback(sustaining = false, highlightMidi = null)

        synchronized(stateLock) {
            briefClearJob?.cancel()
            briefClearJob = null
            holdTimeoutJob?.cancel()
            holdTimeoutJob = null
            receiverTimeoutJob?.cancel()
            receiverTimeoutJob = null
            finishPendingLocked(activePendingResult)
            activePendingResult = null
            runCatching {
                synth?.setAmbience(AmbienceType.DRY)
                synth?.noteOff(HOLD_KEY_ID)
                synth?.releaseAll()
            }
            abandonAudioFocusLocked()
            scheduleIdleShutdownLocked()
        }

        if (wasSustaining) {
            PlaybackForegroundService.stop(appContext, PlaybackBridge.SOURCE_WIDGET)
        }
        if (wasSustaining || hadHighlight) {
            onRefresh?.invoke()
        }
    }

    fun shutdown(context: Context? = null) {
        hasActiveAudio = false
        val wasSustaining = PianoWidgetStateStore.isCurrentlySustaining()
        PianoWidgetStateStore.setTransientPlayback(sustaining = false, highlightMidi = null)
        PlaybackBridge.onWidgetStopRequested = null

        val ctx = context?.applicationContext ?: appContextRef?.get()
        synchronized(stateLock) {
            briefClearJob?.cancel()
            briefClearJob = null
            holdTimeoutJob?.cancel()
            holdTimeoutJob = null
            idleShutdownJob?.cancel()
            idleShutdownJob = null
            receiverTimeoutJob?.cancel()
            receiverTimeoutJob = null
            finishPendingLocked(activePendingResult)
            activePendingResult = null
            runCatching { synth?.shutdown() }
            synth = null
            abandonAudioFocusLocked()
        }
        if (wasSustaining && ctx != null) {
            PlaybackForegroundService.stop(ctx, PlaybackBridge.SOURCE_WIDGET)
        }
    }

    private fun playMidiInternal(
        appContext: Context,
        snapshot: PianoWidgetSnapshot,
        midi: Int,
        onRefresh: () -> Unit
    ): Boolean {
        appContextRef = WeakReference(appContext)
        val settings = snapshot.settings
        if (settings.hapticEnabled) triggerHaptic(appContext)

        PlaybackBridge.onWidgetStopRequested = {
            stop(appContext) { PianoWidgetProvider.refreshAll(appContext) }
        }

        if (snapshot.holdEnabled) {
            if (snapshot.isSustaining && snapshot.activeHighlightMidi == midi) {
                stop(appContext, onRefresh)
                return false
            }
            // Avoid colliding with an ongoing background rehearsal when taking sustained focus
            PlaybackBridge.onStopRequested?.invoke()

            PianoWidgetStateStore.saveLastMidi(appContext, midi)
            PianoWidgetStateStore.setTransientPlayback(sustaining = true, highlightMidi = midi)
            hasActiveAudio = true
            onRefresh()

            synchronized(stateLock) {
                briefClearJob?.cancel()
                briefClearJob = null
                idleShutdownJob?.cancel()
                idleShutdownJob = null
                holdTimeoutJob?.cancel()
                requestAudioFocusLocked(appContext, AudioManager.AUDIOFOCUS_GAIN)
                runCatching {
                    val engine = getOrCreateSynthLocked()
                    engine.setAmbience(settings.ambience)
                    engine.setMonoSpeakerMode(settings.monoSpeakerOutput)
                    engine.setAudioFocusDuck(false)
                    engine.releaseAll()
                    engine.noteOn(HOLD_KEY_ID, listOf(midi), settings.a4Hz, settings.timbre, "AA")
                }
                holdTimeoutJob = scope.launch {
                    delay(HOLD_SAFETY_TIMEOUT_MS)
                    stop(appContext) { PianoWidgetProvider.refreshAll(appContext) }
                }
            }

            val noteLabel = NoteHelper.noteName(midi, settings.notation)
            PlaybackForegroundService.startOrUpdate(
                context = appContext,
                title = appContext.getString(R.string.widget_piano_notification_title, noteLabel),
                subtitle = appContext.getString(R.string.widget_piano_notification_subtitle),
                source = PlaybackBridge.SOURCE_WIDGET
            )
            return false
        }

        // Brief reference note mode
        if (snapshot.isSustaining) {
            synchronized(stateLock) {
                holdTimeoutJob?.cancel()
                holdTimeoutJob = null
                runCatching { synth?.noteOff(HOLD_KEY_ID) }
            }
            PlaybackForegroundService.stop(appContext, PlaybackBridge.SOURCE_WIDGET)
        }

        PianoWidgetStateStore.saveLastMidi(appContext, midi)
        PianoWidgetStateStore.setTransientPlayback(sustaining = false, highlightMidi = midi)
        hasActiveAudio = true
        onRefresh()

        synchronized(stateLock) {
            briefClearJob?.cancel()
            idleShutdownJob?.cancel()
            idleShutdownJob = null
            requestAudioFocusLocked(appContext, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            runCatching {
                val engine = getOrCreateSynthLocked()
                // Crisp dry single-note reference so taps never pile up or ring out too long
                engine.setAmbience(AmbienceType.DRY)
                engine.setMonoSpeakerMode(settings.monoSpeakerOutput)
                engine.setAudioFocusDuck(false)
                engine.releaseAll()
                engine.playScheduledTone(
                    midi = midi,
                    delaySec = 0f,
                    durationSec = BRIEF_DURATION_SEC,
                    volume = BRIEF_VOLUME,
                    a4Hz = settings.a4Hz,
                    timbre = settings.timbre,
                    releaseSec = BRIEF_RELEASE_SEC
                )
            }
            briefClearJob = scope.launch {
                delay(BRIEF_DURATION_MS)
                val shouldClear = PianoWidgetStateStore.currentHighlightMidi() == midi &&
                    !PianoWidgetStateStore.isCurrentlySustaining()
                if (shouldClear) {
                    hasActiveAudio = false
                    PianoWidgetStateStore.setTransientPlayback(sustaining = false, highlightMidi = null)
                    synchronized(stateLock) {
                        abandonAudioFocusLocked()
                        scheduleIdleShutdownLocked()
                    }
                    onRefresh()
                }
            }
        }
        return true
    }

    private fun getOrCreateSynthLocked(): ChoralSynthEngine {
        return synth ?: ChoralSynthEngine().also { synth = it }
    }

    private fun scheduleIdleShutdownLocked() {
        idleShutdownJob?.cancel()
        if (synth == null) return
        idleShutdownJob = scope.launch {
            delay(IDLE_SHUTDOWN_MS)
            synchronized(stateLock) {
                if (!hasActiveAudio && !PianoWidgetStateStore.isCurrentlySustaining()) {
                    runCatching { synth?.shutdown() }
                    synth = null
                    abandonAudioFocusLocked()
                }
            }
        }
    }

    private fun requestAudioFocusLocked(context: Context, gainType: Int) {
        runCatching {
            val mgr = audioManager ?: (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
                ?.also { audioManager = it } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { mgr.abandonAudioFocusRequest(it) }
                val req = AudioFocusRequest.Builder(gainType)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                focusRequest = req
                hasAudioFocus = mgr.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                val res = mgr.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, gainType)
                hasAudioFocus = res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }
    }

    private fun abandonAudioFocusLocked() {
        if (!hasAudioFocus) return
        runCatching {
            val mgr = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { mgr.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                mgr.abandonAudioFocus(focusListener)
            }
        }
        hasAudioFocus = false
    }

    private fun finishPendingLocked(result: BroadcastReceiver.PendingResult?) {
        if (result == null) return
        runCatching { result.finish() }
    }

    private fun triggerHaptic(context: Context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(10L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(10L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(10L)
                }
            }
        }
    }
}
