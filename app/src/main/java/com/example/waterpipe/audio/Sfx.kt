package com.example.waterpipe.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log

/** Short sound effects synthesized locally by [Synth]; no audio assets, safe to call when sound is off. */
class Sfx {
    @Volatile var enabled: Boolean = true
    private val tracks = HashMap<SfxKind, AudioTrack?>()

    init {
        // build in the background so the first touch never stutters
        Thread { SfxKind.entries.forEach { trackFor(it) } }.start()
    }

    @Synchronized
    private fun trackFor(kind: SfxKind): AudioTrack? = tracks.getOrPut(kind) {
        try {
            val samples = Synth.sfx(kind)
            val t = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(Synth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            if (t.state != AudioTrack.STATE_INITIALIZED || t.write(samples, 0, samples.size) != samples.size) { t.release(); null } else t
        } catch (error: Exception) {
            Log.e("GodLineSfx", "Unable to prepare effect $kind", error)
            null
        }
    }

    @Synchronized
    fun play(kind: SfxKind, volume: Float = 1f) {
        if (!enabled) return
        try {
            val t = trackFor(kind) ?: return
            if (t.playState != AudioTrack.PLAYSTATE_STOPPED) t.stop()
            if (t.reloadStaticData() != AudioTrack.SUCCESS) {
                Log.e("GodLineSfx", "Unable to rewind effect $kind")
                return
            }
            t.setVolume(volume.coerceIn(0f, 1f))
            t.play()
        } catch (error: Exception) { Log.e("GodLineSfx", "Unable to play effect $kind", error) }
    }

    @Synchronized
    fun stopAll() {
        tracks.values.forEach { try { it?.stop() } catch (_: Throwable) { } }
    }

    @Synchronized
    fun release() {
        tracks.values.forEach { try { it?.release() } catch (_: Throwable) { } }
        tracks.clear()
    }
}
