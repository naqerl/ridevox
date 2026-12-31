package app.ridevox.assistant.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import app.ridevox.assistant.config.ConfigStore
import app.ridevox.assistant.config.RidevoxConfig
import kotlin.math.roundToInt

/**
 * Assistant playback and listening share one audio-focus session so music ducks or pauses,
 * then returns when Ridevox is done speaking or listening.
 */
internal object AssistantAudio {
    const val DUCK = "duck"
    const val PAUSE = "pause"
    const val NONE = "none"

    @Volatile
    var gainPercent: Int = 100
        private set

    private val lock = Any()
    private var holders = 0
    private var focusRequest: AudioFocusRequest? = null
    private var savedMusicVolume: Int? = null

    fun speechAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

    fun cueAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    fun normalizeMode(mode: String): String = when (mode.trim().lowercase()) {
        PAUSE -> PAUSE
        NONE -> NONE
        else -> DUCK
    }

    fun clampGain(percent: Int): Int = percent.coerceIn(0, 200)

    fun playerVolume(percent: Int): Float = (clampGain(percent).coerceAtMost(100) / 100f)

    fun begin(ctx: Context, cfg: RidevoxConfig = ConfigStore.load(ctx)) {
        synchronized(lock) {
            holders++
            gainPercent = clampGain(cfg.assistantVolumePercent)
            if (holders > 1) return
            val am = ctx.getSystemService(AudioManager::class.java) ?: return
            val mode = normalizeMode(cfg.musicFocusMode)
            if (mode != NONE) {
                val gain = if (mode == PAUSE) {
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                } else {
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                }
                val request = AudioFocusRequest.Builder(gain)
                    .setAudioAttributes(speechAttributes())
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener { }
                    .build()
                runCatching { am.requestAudioFocus(request) }
                focusRequest = request
            }
            if (cfg.raiseMediaVolumeDuringSpeech) {
                val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                savedMusicVolume = current
                if (current < max) {
                    runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, max, 0) }
                }
            }
        }
    }

    fun end(ctx: Context) {
        synchronized(lock) {
            if (holders == 0) return
            holders--
            if (holders > 0) return
            val am = ctx.getSystemService(AudioManager::class.java)
            focusRequest?.let { request ->
                runCatching { am?.abandonAudioFocusRequest(request) }
            }
            focusRequest = null
            savedMusicVolume?.let { previous ->
                runCatching { am?.setStreamVolume(AudioManager.STREAM_MUSIC, previous, 0) }
            }
            savedMusicVolume = null
            gainPercent = 100
        }
    }

    fun applyPlayerGain(player: MediaPlayer) {
        val percent = gainPercent
        runCatching { player.setVolume(playerVolume(percent), playerVolume(percent)) }
        if (percent > 100) {
            runCatching {
                LoudnessEnhancer(player.audioSessionId).apply {
                    setTargetGain(((percent - 100) * 10).coerceAtMost(1000))
                    enabled = true
                }
            }
        }
    }

    fun scalePcm(samples: FloatArray, percent: Int = gainPercent): FloatArray {
        val gain = clampGain(percent) / 100f
        if (gain == 1f) return samples
        val out = FloatArray(samples.size)
        for (i in samples.indices) {
            out[i] = (samples[i] * gain).coerceIn(-1f, 1f)
        }
        return out
    }
}
