package com.example.waterpipe.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * Cheerful background music, synthesized locally by [Synth] and looped without gaps.
 * Plays only while sound is on and the app is visible; no network or bundled audio.
 */
class Music {
    private var enabled = false
    private var foreground = false
    private var track: AudioTrack? = null
    private var building = false

    @Synchronized
    fun setEnabled(on: Boolean) {
        enabled = on
        updatePlayback()
    }

    @Synchronized
    fun setForeground(on: Boolean) {
        foreground = on
        updatePlayback()
    }

    @Synchronized
    private fun updatePlayback() {
        if (!enabled || !foreground) {
            try { track?.pause() } catch (_: RuntimeException) { }
            return
        }
        val current = track
        if (current != null) {
            try { current.play() } catch (_: RuntimeException) { release() }
        } else if (!building) {
            building = true
            Thread {
                val built = try { createTrack() } catch (_: Throwable) { null }
                synchronized(this) {
                    building = false
                    track = built
                    updatePlayback()
                }
            }.start()
        }
    }

    private fun createTrack(): AudioTrack {
        val samples = Synth.musicLoop()
        val audio = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(Synth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        if (audio.state != AudioTrack.STATE_INITIALIZED || audio.write(samples, 0, samples.size) != samples.size ||
            audio.setLoopPoints(0, samples.size, -1) != AudioTrack.SUCCESS
        ) {
            audio.release()
            throw IllegalStateException("Unable to initialize background music")
        }
        audio.setVolume(0.9f)
        return audio
    }

    @Synchronized
    fun release() {
        try { track?.release() } catch (_: RuntimeException) { }
        track = null
    }
}
