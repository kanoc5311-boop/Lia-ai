package com.Lia.assistant.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AudioEffect
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.SystemClock
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread

/** Mic capture and speaker playback. No logging anywhere in the audio path. */
class LiveAudioIO(context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)

    private var record: AudioRecord? = null
    private val effects = mutableListOf<AudioEffect>()
    private var micThread: Thread? = null
    @Volatile private var recording = false

    private val queue = LinkedBlockingQueue<ByteArray>()
    private val trackLock = Any()
    private var track: AudioTrack? = null
    private var writer: Thread? = null
    private var volume = 1f
    @Volatile private var released = false
    @Volatile private var generation = 0
    private val clock = PlaybackClock(OUTPUT_RATE) { SystemClock.elapsedRealtime() }

    /** Returns false if the microphone cannot be opened. */
    @SuppressLint("MissingPermission")
    @Synchronized
    fun startMic(onMicChunk: (ByteArray) -> Unit, onMicAmplitude: (Float) -> Unit): Boolean {
        if (released) return false
        if (recording) return true
        val recorder = try {
            val minimum = AudioRecord.getMinBufferSize(
                INPUT_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            )
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                INPUT_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minimum, 4096),
            )
        } catch (e: SecurityException) {
            return false
        } catch (e: IllegalArgumentException) {
            return false
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return false
        }
        attachEffects(recorder.audioSessionId)
        try {
            recorder.startRecording()
        } catch (e: IllegalStateException) {
            recorder.release()
            return false
        }
        record = recorder
        recording = true
        micThread = thread(name = "lia-mic") {
            val buffer = ByteArray(CHUNK_BYTES)
            while (recording) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read < 0) break
                if (read == 0) continue
                onMicChunk(buffer.copyOf(read))
                onMicAmplitude(PcmMath.rms(buffer, read))
            }
        }
        return true
    }

    private fun attachEffects(session: Int) {
        try {
            if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(session)?.let(::enable)
        } catch (_: RuntimeException) {
        }
        try {
            if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(session)?.let(::enable)
        } catch (_: RuntimeException) {
        }
        try {
            if (AutomaticGainControl.isAvailable()) AutomaticGainControl.create(session)?.let(::enable)
        } catch (_: RuntimeException) {
        }
    }

    private fun enable(effect: AudioEffect) {
        effect.enabled = true
        effects += effect
    }

    /** True for wired or USB headphones, where the mic cannot hear the assistant. */
    fun isHeadsetOutput(): Boolean = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET
    }

    /**
     * Queues a chunk and returns its RMS. Writing happens on a separate thread so a full AudioTrack
     * never blocks the socket reader, which has to receive "interrupted" promptly.
     */
    fun playChunk(bytes: ByteArray): Float {
        if (released) return 0f
        ensureWriter()
        clock.queued(bytes.size)
        queue.offer(bytes)
        return PcmMath.rms(bytes)
    }

    fun pendingPlaybackMs(): Long = clock.pendingMs()

    fun flushPlayback() {
        generation++
        queue.clear()
        clock.reset()
        synchronized(trackLock) {
            track?.run {
                pause()
                flush()
                play()
            }
        }
    }

    fun setVolume(value: Float) {
        synchronized(trackLock) {
            volume = value.coerceIn(0f, 1f)
            track?.setVolume(volume)
        }
    }

    @Synchronized
    private fun ensureWriter() {
        if (writer != null || released) return
        writer = thread(name = "lia-speaker") {
            try {
                while (!released) {
                    val chunk = queue.take()
                    write(chunk, generation)
                }
            } catch (_: InterruptedException) {
            }
        }
    }

    /** Writes in small non-blocking slices so a flush takes effect immediately. */
    private fun write(chunk: ByteArray, startedIn: Int) {
        var offset = 0
        while (offset < chunk.size && !released && startedIn == generation) {
            val written = synchronized(trackLock) {
                if (released || startedIn != generation) return
                val out = track ?: createTrack().also { track = it }
                out.write(chunk, offset, chunk.size - offset, AudioTrack.WRITE_NON_BLOCKING)
            }
            if (written < 0) return
            offset += written
            if (written == 0) Thread.sleep(5)
        }
    }

    private fun createTrack(): AudioTrack {
        val minimum = AudioTrack.getMinBufferSize(
            OUTPUT_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
        )
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(OUTPUT_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minimum * 4)
            .build()
            .apply {
                setVolume(volume)
                play()
            }
    }

    @Synchronized
    fun release() {
        released = true
        recording = false
        // stop() unblocks a pending read before we join the thread.
        runCatching { record?.stop() }
        micThread?.join(500)
        record?.release()
        record = null
        effects.forEach { it.release() }
        effects.clear()
        queue.clear()
        writer?.interrupt()
        writer?.join(500)
        writer = null
        synchronized(trackLock) {
            track?.release()
            track = null
        }
    }

    private companion object {
        const val INPUT_RATE = 16_000
        const val OUTPUT_RATE = 24_000
        const val CHUNK_BYTES = 2048
    }
}
