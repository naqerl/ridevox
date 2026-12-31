package app.ridevox.assistant.voice

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** On-device TinyASR transcription of a finished 16-bit PCM utterance. */
class TinyAsrSpeech(private val ctx: Context) {
    private val lock = Any()
    private var handle: Long = 0L
    private var loadedPack: String? = null

    fun isReady(packId: String): Boolean = TinyAsrStore.isInstalled(ctx, packId)

    fun transcribePcm(pcm16Le: ByteArray, packId: String, language: String): Result<String> = runCatching {
        check(isReady(packId)) { "TinyASR language pack is not downloaded." }
        val samples = pcm16ToFloat(pcm16Le)
        synchronized(lock) {
            ensureLoaded(packId)
            val raw = TinyAsrNative.nativeTranscribe(handle, samples, language.ifBlank { TinyAsrPacks.DEFAULT_LANG })
                ?: error(TinyAsrNative.nativeLastError())
            TinyAsrTranscript.joinPieces(raw)
        }
    }

    fun release() {
        synchronized(lock) {
            if (handle != 0L) {
                TinyAsrNative.nativeFree(handle)
                handle = 0L
                loadedPack = null
            }
        }
    }

    private fun ensureLoaded(packId: String) {
        if (handle != 0L && loadedPack == packId) return
        if (handle != 0L) {
            TinyAsrNative.nativeFree(handle)
            handle = 0L
        }
        val pack = TinyAsrPacks.byId(packId)
        val loaded = TinyAsrNative.nativeLoad(
            TinyAsrStore.packFile(ctx, pack).absolutePath,
            TinyAsrStore.vadFile(ctx).absolutePath,
        )
        if (loaded == 0L) error(TinyAsrNative.nativeLastError())
        handle = loaded
        loadedPack = pack.id
    }

    companion object {
        internal fun pcm16ToFloat(pcm: ByteArray): FloatArray {
            val n = pcm.size / 2
            val out = FloatArray(n)
            val buf = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until n) {
                out[i] = buf.short / 32768.0f
            }
            return out
        }
    }
}
