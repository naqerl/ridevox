package app.ridevox.assistant.voice

import org.json.JSONArray

/** Joins TinyASR file-pass pieces (`[[{"text":"Hello,"},…],…]`) into one transcript. */
object TinyAsrTranscript {
    fun joinPieces(raw: String): String {
        val pieces = JSONArray(raw)
        val out = StringBuilder()
        for (i in 0 until pieces.length()) {
            val words = pieces.optJSONArray(i) ?: continue
            for (j in 0 until words.length()) {
                val word = words.optJSONObject(j) ?: continue
                val text = word.optString("text")
                if (text.isEmpty()) continue
                val join = word.optBoolean("join", false)
                if (out.isNotEmpty() && !join) out.append(' ')
                out.append(text)
            }
        }
        return out.toString().trim()
    }
}
