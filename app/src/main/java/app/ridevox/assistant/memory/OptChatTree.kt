package app.ridevox.assistant.memory

import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class OptChatNode(
    val l: Int,
    val i: Int,
    val text: String,
    val size: Int,
) {
    val count: Int get() = 1 shl l
    val firstId: Int get() = i * count
    val label: String get() = "$firstId+$count"
}

fun interface OptChatSummarizer {
    fun summarize(task: String): String?
}

/** Binary summary tree. Short sources stay verbatim; longer ones are merged to at most 512 bytes. */
class OptChatTree(private val file: File) {
    private val lock = Any()
    private val nodes = HashMap<Long, OptChatNode>()

    init {
        file.parentFile?.mkdirs()
        reload()
    }

    fun get(level: Int, index: Int): OptChatNode? = synchronized(lock) { nodes[key(level, index)] }

    fun all(): List<OptChatNode> = synchronized(lock) { nodes.values.sortedWith(compareBy({ it.l }, { it.i })) }

    fun ensureLeaf(entry: OptChatEntry, summarizer: OptChatSummarizer? = null): OptChatNode? {
        get(0, entry.i)?.let { return it }
        val source = "${entry.kind}: ${entry.text}"
        val text = fit(source, summarizer, compressTask(entry))
            ?: return null
        return store(OptChatNode(0, entry.i, text, utf8(text)))
    }

    fun ensureMerge(level: Int, index: Int, summarizer: OptChatSummarizer? = null): OptChatNode? {
        require(level >= 1)
        get(level, index)?.let { return it }
        val left = get(level - 1, index * 2) ?: return null
        val right = get(level - 1, index * 2 + 1) ?: return null
        val joined = left.text + "\n" + right.text
        val text = if (utf8(joined.replace('\n', ' ')) <= NODE_BYTES && utf8(joined) <= NODE_BYTES) {
            joined.replace('\n', ' ')
        } else {
            fit(
                joined,
                summarizer,
                mergeTask(left, right),
            ) ?: return null
        }
        return store(OptChatNode(level, index, text.replace('\n', ' '), utf8(text.replace('\n', ' '))))
    }

    /** Build every node that can be built from already-built children, without a model when the text fits. */
    fun compactAvailable(log: OptChatLog, summarizer: OptChatSummarizer? = null) {
        for (entry in log.all()) {
            ensureLeaf(entry, summarizer)
        }
        var level = 1
        while (true) {
            val width = log.size() shr level
            if (width <= 0) break
            var built = 0
            for (index in 0 until width) {
                if (ensureMerge(level, index, summarizer) != null) built++
            }
            if (built == 0) break
            level++
        }
    }

    fun wipe() = synchronized(lock) {
        nodes.clear()
        file.writeText("")
    }

    private fun fit(source: String, summarizer: OptChatSummarizer?, task: String): String? {
        val flat = source.replace('\n', ' ').trim()
        if (utf8(flat) <= NODE_BYTES) return flat
        // A long source stays unbuilt until a model writes the line. Clipping here would
        // freeze a lossy node that the tree is never allowed to rebuild.
        val summarizer = summarizer ?: return null
        val summarized = summarizer.summarize("$task\n<input>\n$source\n</input>")?.trim().orEmpty()
        if (summarized.isEmpty()) return null
        return summarized.replace('\n', ' ')
    }

    private fun store(node: OptChatNode): OptChatNode = synchronized(lock) {
        nodes[key(node.l, node.i)]?.let { return it }
        val line = JSONObject()
            .put("l", node.l)
            .put("i", node.i)
            .put("text", node.text)
            .put("size", node.size)
            .toString()
        FileOutputStream(file, true).use { out ->
            out.write((line + "\n").toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        nodes[key(node.l, node.i)] = node
        node
    }

    private fun reload() {
        nodes.clear()
        if (!file.isFile) return
        file.forEachLine { line ->
            if (line.isBlank()) return@forEachLine
            val obj = runCatching { JSONObject(line) }.getOrNull() ?: return@forEachLine
            val node = OptChatNode(obj.optInt("l"), obj.optInt("i"), obj.optString("text"), obj.optInt("size"))
            nodes[key(node.l, node.i)] = node
        }
    }

    companion object {
        const val NODE_BYTES = 512
        val RULER = "-".repeat(NODE_BYTES)

        fun utf8(text: String): Int = text.toByteArray(Charsets.UTF_8).size

        fun compressTask(entry: OptChatEntry): String =
            "Compaction: compress message ${entry.i} into one line of at most 512 bytes " +
                "(about 70 words), the length of this ruler:\n$RULER\n\n${entry.kind}: ${entry.text}"

        fun mergeTask(left: OptChatNode, right: OptChatNode): String =
            "Compaction: merge lines ${left.label} and ${right.label}, adjacent, into one line of at most " +
                "512 bytes (about 70 words), the length of this ruler:\n$RULER\n" +
                "The view may hold their messages, ${left.firstId} to ${right.firstId + right.count - 1}, " +
                "in more detail: take details of them from there too.\n\n" +
                "${left.label}|${left.text}\n${right.label}|${right.text}"

        fun clipBytes(text: String, limit: Int): String {
            val bytes = text.toByteArray(Charsets.UTF_8)
            if (bytes.size <= limit) return text
            var end = limit
            while (end > 0 && end < bytes.size && (bytes[end].toInt() and 0xC0) == 0x80) end--
            return String(bytes, 0, end, Charsets.UTF_8)
        }

        private fun key(level: Int, index: Int): Long = (level.toLong() shl 32) or (index.toLong() and 0xffffffffL)
    }
}
