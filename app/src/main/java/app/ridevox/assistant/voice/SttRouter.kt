package app.ridevox.assistant.voice

/**
 * Chooses the speech-to-text path. TinyASR is used only when its pack is present;
 * otherwise the existing Parakeet / cloud path runs and [Plan.fallbackNote] explains why.
 */
object SttRouter {
    const val PARAKEET = "parakeet"
    const val TINYASR = "tinyasr"
    const val CLOUD = "cloud"

    data class Plan(
        val engine: String,
        val fallbackNote: String?,
        val canStart: Boolean,
        val blockReason: String?,
    )

    fun normalize(engine: String, useLocalStt: Boolean): String = when (engine.trim().lowercase()) {
        TINYASR -> TINYASR
        CLOUD -> CLOUD
        PARAKEET -> PARAKEET
        else -> if (useLocalStt) PARAKEET else CLOUD
    }

    fun plan(
        engine: String,
        useLocalStt: Boolean,
        tinyReady: Boolean,
        parakeetReady: Boolean,
        cloudConfigured: Boolean,
    ): Plan {
        val chosen = normalize(engine, useLocalStt)
        if (chosen == TINYASR && tinyReady) {
            return Plan(TINYASR, null, true, null)
        }
        val note = if (chosen == TINYASR) {
            "TinyASR language pack is not downloaded. Using the existing speech-to-text path."
        } else {
            null
        }
        val preferParakeet = chosen != CLOUD && (chosen == PARAKEET || useLocalStt)
        if (preferParakeet && parakeetReady) {
            return Plan(PARAKEET, note, true, null)
        }
        if (cloudConfigured) {
            return Plan(CLOUD, note, true, null)
        }
        val reason = if (chosen == TINYASR) {
            "Download the TinyASR language pack in Settings, download Parakeet, or set an OpenAI-compatible STT base URL."
        } else {
            "Set an OpenAI-compatible STT base URL in Settings, or download the on-device speech model."
        }
        return Plan(CLOUD, note, false, reason)
    }
}
