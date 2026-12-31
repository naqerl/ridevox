package app.ridevox.assistant.memory

import org.json.JSONArray
import java.io.File

data class OptChatViewLine(val level: Int, val index: Int) {
    val count: Int get() = 1 shl level
    val firstId: Int get() = index * count
    val lastId: Int get() = firstId + count - 1
}

/**
 * Constant-size memory view. New messages append at the end. When the rendered view passes
 * [highBytes], the most-due built pairs merge until it is at most [lowBytes].
 * Due-ness is measured from the pair's last message: (T - last) / 2^level.
 */
class OptChatView(
    private val file: File,
    var highBytes: Int = 128_000,
    var lowBytes: Int = 64_000,
) {
    private val lock = Any()
    private val lines = mutableListOf<OptChatViewLine>()

    init {
        load()
    }

    fun snapshot(): List<OptChatViewLine> = synchronized(lock) { lines.toList() }

    fun sync(log: OptChatLog, tree: OptChatTree) = synchronized(lock) {
        if (lines.isEmpty() && log.size() > 0 && !file.isFile) {
            rebuild(log)
        }
        while (covered() < log.size()) {
            val id = covered()
            lines += OptChatViewLine(0, id)
        }
        shrink(log, tree)
        save()
    }

    fun render(tree: OptChatTree): String = synchronized(lock) {
        val body = lines.joinToString("\n") { line ->
            val node = tree.get(line.level, line.index)
            val text = node?.text ?: "(not summarized yet: zoom it)"
            "${line.firstId}+${line.count}|${text.replace('\n', ' ')}"
        }
        return "<chat>\n$body\n</chat>"
    }

    fun renderedBytes(tree: OptChatTree): Int = render(tree).toByteArray(Charsets.UTF_8).size

    fun wipe() = synchronized(lock) {
        lines.clear()
        file.writeText("[]")
    }

    private fun covered(): Int = lines.lastOrNull()?.let { it.lastId + 1 } ?: 0

    private fun rebuild(log: OptChatLog) {
        lines.clear()
        for (id in 0 until log.size()) lines += OptChatViewLine(0, id)
    }

    private fun shrink(log: OptChatLog, tree: OptChatTree) {
        val total = log.size()
        if (renderedBytes(tree) <= highBytes) return
        while (renderedBytes(tree) > lowBytes) {
            val mergeAt = mostDueMerge(total, tree) ?: break
            val left = lines[mergeAt]
            lines[mergeAt] = OptChatViewLine(left.level + 1, left.index / 2)
            lines.removeAt(mergeAt + 1)
        }
    }

    private fun mostDueMerge(total: Int, tree: OptChatTree): Int? {
        var bestIndex: Int? = null
        var bestDue = Double.NEGATIVE_INFINITY
        var bestFirst = Int.MAX_VALUE
        for (i in 0 until lines.size - 1) {
            val left = lines[i]
            val right = lines[i + 1]
            if (left.level != right.level || right.index != left.index + 1 || left.index % 2 != 0) continue
            if (tree.get(left.level + 1, left.index / 2) == null) continue
            val due = (total - left.lastId).toDouble() / left.count.toDouble()
            if (due > bestDue || (due == bestDue && left.firstId < bestFirst)) {
                bestDue = due
                bestFirst = left.firstId
                bestIndex = i
            }
        }
        return bestIndex
    }

    private fun load() {
        lines.clear()
        if (!file.isFile) return
        val arr = runCatching { JSONArray(file.readText()) }.getOrNull() ?: return
        for (i in 0 until arr.length()) {
            val pair = arr.optJSONArray(i) ?: continue
            lines += OptChatViewLine(pair.optInt(0), pair.optInt(1))
        }
    }

    private fun save() {
        file.parentFile?.mkdirs()
        val arr = JSONArray()
        lines.forEach { line ->
            arr.put(JSONArray().put(line.level).put(line.index))
        }
        file.writeText(arr.toString())
    }
}
