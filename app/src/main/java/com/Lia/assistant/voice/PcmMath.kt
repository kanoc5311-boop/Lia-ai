package com.Lia.assistant.voice

import kotlin.math.sqrt

object PcmMath {
    /** RMS of little-endian PCM16, normalised to 0..1. */
    fun rms(bytes: ByteArray, length: Int = bytes.size): Float {
        val samples = length / 2
        if (samples == 0) return 0f
        var sum = 0.0
        for (i in 0 until samples) {
            val low = bytes[i * 2].toInt() and 0xFF
            val high = bytes[i * 2 + 1].toInt()
            val sample = ((high shl 8) or low).toDouble()
            sum += sample * sample
        }
        return (sqrt(sum / samples) / 32768.0).toFloat().coerceIn(0f, 1f)
    }
}
