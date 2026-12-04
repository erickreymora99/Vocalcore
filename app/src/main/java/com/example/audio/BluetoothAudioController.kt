package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * Manages Android AudioFocus, Bluetooth A2DP/BLE speaker output detection,
 * and ACTION_AUDIO_BECOMING_NOISY auto-pause so rehearsal audio never blasts
 * unexpectedly from the phone speaker if the Bluetooth speaker disconnects.
 */
class BluetoothAudioController(
    private val context: Context,
    private val onNoisyDisconnect: () -> Unit,
    private val onAudioFocusLoss: (transient: Boolean) -> Unit,
    private val onBluetoothRouteChanged: (Boolean) -> Unit,
    private val onAudioFocusDuck: ((ducked: Boolean) -> Unit)? = null
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var focusListener: AudioManager.OnAudioFocusChangeListener? = null
    private var noisyReceiverRegistered = false
    private var deviceCallbackRegistered = false

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                onNoisyDisconnect()
            }
        }
    }

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            onBluetoothRouteChanged(isBluetoothOutputConnected())
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            onBluetoothRouteChanged(isBluetoothOutputConnected())
        }
    }

    fun register() {
        if (!noisyReceiverRegistered) {
            try {
                val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                ContextCompat.registerReceiver(
                    context,
                    noisyReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                noisyReceiverRegistered = true
            } catch (_: Throwable) {
            }
        }
        if (!deviceCallbackRegistered && audioManager != null) {
            try {
                audioManager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
                deviceCallbackRegistered = true
            } catch (_: Throwable) {
            }
        }
        onBluetoothRouteChanged(isBluetoothOutputConnected())
    }

    fun unregister() {
        if (noisyReceiverRegistered) {
            try {
                context.unregisterReceiver(noisyReceiver)
            } catch (_: Throwable) {
            }
            noisyReceiverRegistered = false
        }
        if (deviceCallbackRegistered && audioManager != null) {
            try {
                audioManager.unregisterAudioDeviceCallback(deviceCallback)
            } catch (_: Throwable) {
            }
            deviceCallbackRegistered = false
        }
        abandonFocus()
    }

    fun isBluetoothOutputConnected(): Boolean {
        val mgr = audioManager ?: return false
        return try {
            val outs = mgr.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            outs.any { dev ->
                when (dev.type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
                    else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                            dev.type == AudioDeviceInfo.TYPE_BLE_BROADCAST)
                }
            }
        } catch (_: Throwable) {
            @Suppress("DEPRECATION")
            mgr.isBluetoothA2dpOn
        }
    }

    fun requestFocus(): Boolean {
        val mgr = audioManager ?: return true
        val listener = focusListener ?: AudioManager.OnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_LOSS -> onAudioFocusLoss(false)
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> onAudioFocusLoss(true)
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                    if (onAudioFocusDuck != null) onAudioFocusDuck.invoke(true) else onAudioFocusLoss(true)
                }
                AudioManager.AUDIOFOCUS_GAIN -> onAudioFocusDuck?.invoke(false)
            }
        }.also { focusListener = it }

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener(listener)
                    .build()
                    .also { focusRequest = it }
                mgr.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                mgr.requestAudioFocus(
                    listener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } catch (_: Throwable) {
            true
        }
    }

    fun abandonFocus() {
        val mgr = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { mgr.abandonAudioFocusRequest(it) }
            } else {
                focusListener?.let {
                    @Suppress("DEPRECATION")
                    mgr.abandonAudioFocus(it)
                }
            }
        } catch (_: Throwable) {
        }
    }
}
