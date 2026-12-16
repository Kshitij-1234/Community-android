package com.community.android.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Provides synthesized crisp pop/chime SFX + tactile haptics without external audio assets. */
class UiFeedbackController(
    private val context: Context,
    private val haptic: HapticFeedback,
    var sfxEnabled: Boolean = true
) {
    private val audioScope = CoroutineScope(Dispatchers.Default)

    fun click() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (sfxEnabled) playAsync(clickPcm)
    }

    fun success() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (sfxEnabled) playAsync(successPcm)
    }

    private fun playAsync(pcm: ShortArray) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return

        audioScope.launch {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((pcm.size * 1000L / SAMPLE_RATE) + 30L)
                track.stop()
                track.release()
            }
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22050

        /** 22ms soft pitch-swept pop for buttons, chips, and tabs. */
        private val clickPcm: ShortArray by lazy {
            val count = (SAMPLE_RATE * 0.022).toInt()
            ShortArray(count) { i ->
                val t = i / SAMPLE_RATE.toDouble()
                val freq = 520.0 + 380.0 * (i / count.toDouble())
                val env = exp(-t * 140.0) * sin(PI * i / count)
                (sin(2.0 * PI * freq * t) * env * 6000.0).toInt().toShort()
            }
        }

        /** Pleasant 160ms two-note ascending chime (C5 -> G5) for reservations & check-ins. */
        private val successPcm: ShortArray by lazy {
            val half = (SAMPLE_RATE * 0.075).toInt()
            val total = half * 2
            ShortArray(total) { i ->
                val isSecond = i >= half
                val localIdx = if (isSecond) i - half else i
                val t = localIdx / SAMPLE_RATE.toDouble()
                val freq = if (isSecond) 783.99 else 523.25
                val env = exp(-t * 24.0) * (1.0 - exp(-t * 250.0))
                (sin(2.0 * PI * freq * t) * env * 7500.0).toInt().toShort()
            }
        }
    }
}

val LocalUiFeedback = compositionLocalOf<UiFeedbackController?> { null }

@Composable
fun rememberUiFeedbackController(sfxEnabled: Boolean): UiFeedbackController {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    return remember(context, haptic) {
        UiFeedbackController(context, haptic, sfxEnabled)
    }.also {
        it.sfxEnabled = sfxEnabled
    }
}
