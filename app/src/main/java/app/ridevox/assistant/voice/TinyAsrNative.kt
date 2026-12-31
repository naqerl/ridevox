package app.ridevox.assistant.voice

internal object TinyAsrNative {
    @Volatile
    var available: Boolean = false
        private set

    init {
        available = runCatching {
            System.loadLibrary("tinyasr_jni")
            true
        }.getOrDefault(false)
    }

    @JvmStatic external fun nativeLoad(asrPath: String, vadPath: String): Long
    @JvmStatic external fun nativeLastError(): String
    @JvmStatic external fun nativeFree(handle: Long)
    @JvmStatic external fun nativeTranscribe(handle: Long, pcm: FloatArray, lang: String): String?
}
