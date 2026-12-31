package com.tertiaryinfotech.sgmrt.ride

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import com.tertiaryinfotech.sgmrt.R

/** The ringing itself. It plays as an alarm, so it is heard with the phone on silent, and goes on until stopped. */
class AlarmSound(private val context: Context) {
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val audio = context.getSystemService(AudioManager::class.java)

    @Suppress("DEPRECATION") // VibratorManager needs Android 12.
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes)
        .build()
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null

    fun start() {
        if (player != null) return
        // Music pauses while the alarm rings.
        audio.requestAudioFocus(focus)
        player = MediaPlayer.create(context, R.raw.arrival_alarm, attributes, audio.generateAudioSessionId())?.apply {
            isLooping = true
            start()
        }
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 700, 500), 0)
        if (Build.VERSION.SDK_INT >= 33) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, attributes)
        }
        handler.postDelayed(::stop, MAX_RINGING_MILLIS)
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        vibrator.cancel()
        player?.release()
        player = null
        audio.abandonAudioFocusRequest(focus)
    }

    private companion object {
        const val MAX_RINGING_MILLIS = 180_000L
    }
}
