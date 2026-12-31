package app.ridevox.assistant.memory

import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.Instant

data class OptChatEntry(
    val i: Int,
    val kind: String,
    val text: String,
    val size: Int,
    val date: String,
)

/** Append-only verbatim log. Lines are never edited; wipe is a user action that replaces the store. */
class OptChatLog(private val file: File) {
    private val lock = Any()
    private val entries = mutableListOf<OptChatEntry>()

    init {
        file.parentFile?.mkdirs()
        reload()
    }

    fun size(): Int = synchronized(lock) { entries.size }

    fun all(): List<OptChatEntry> = synchronized(lock) { entries.toList() }

    fun get(id: Int): OptChatEntry? = synchronized(lock) { entries.getOrNull(id) }

    fun append(kind: String, text: String, date: String = Instant.now().toString()): OptChatEntry = synchronized(lock) {
        val clipped = if (kind == "echo") clipEcho(text) else text
        val entry = OptChatEntry(
            i = entries.size,
            kind = kind,
            text = clipped,
            size = clipped.toByteArray(Charsets.UTF_8).size,
            date = date,
        )
        val line = JSONObject()
            .put("i", entry.i)
            .put("kind", entry.kind)
            .put("text", entry.text)
            .put("size", entry.size)
            .put("date", entry.date)
            .toString()
        FileOutputStream(file, true).use { out ->
            out.write((line + "\n").toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        entries += entry
        entry
    }

    fun search(query: String, limit: Int = 20): List<OptChatEntry> = synchronized(lock) {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        entries.asReversed().filter { it.text.contains(needle, ignoreCase = true) }.take(limit)
    }

    fun exportJson(): String = synchronized(lock) {
        val arr = org.json.JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject()
                    .put("i", entry.i)
                    .put("kind", entry.kind)
                    .put("text", entry.text)
                    .put("size", entry.size)
                    .put("date", entry.date),
            )
        }
        arr.toString(2)
    }

    fun wipe() = synchronized(lock) {
        entries.clear()
        file.writeText("")
    }

    private fun reload() {
        entries.clear()
        if (!file.isFile) return
        file.forEachLine { line ->
            if (line.isBlank()) return@forEachLine
            val obj = runCatching { JSONObject(line) }.getOrNull() ?: return@forEachLine
            entries += OptChatEntry(
                i = obj.optInt("i", entries.size),
                kind = obj.optString("kind"),
                text = obj.optString("text"),
                size = obj.optInt("size"),
                date = obj.optString("date"),
            )
        }
    }

    companion object {
        const val ECHO_LIMIT = 30_000

        fun clipEcho(text: String): String {
            if (text.length <= ECHO_LIMIT) return text
            val head = ECHO_LIMIT / 2
            val tail = ECHO_LIMIT - head
            return text.take(head) + "\n…\n" + text.takeLast(tail)
        }
    }
}
