package app.ridevox.assistant.control

/**
 * Flattened accessibility node used by the agent. Password fields never carry their real text.
 */
data class UiNodeSnapshot(
    val index: Int,
    val text: String,
    val contentDescription: String,
    val className: String,
    val viewId: String,
    val clickable: Boolean,
    val editable: Boolean,
    val scrollable: Boolean,
    val password: Boolean,
    val bounds: String,
) {
    fun label(): String = when {
        password -> "[password]"
        text.isNotBlank() -> text
        contentDescription.isNotBlank() -> contentDescription
        else -> ""
    }
}

object UiTree {
    const val MAX_NODES = 250

    fun maskPassword(password: Boolean, raw: String?): String {
        if (password) return "[password]"
        return raw?.trim().orEmpty()
    }

    fun render(packageName: String?, nodes: List<UiNodeSnapshot>): String {
        val body = nodes.joinToString("\n") { n ->
            buildString {
                append("#${n.index}")
                append(" ${n.className.substringAfterLast('.')}")
                if (n.clickable) append(" clickable")
                if (n.editable) append(" editable")
                if (n.scrollable) append(" scrollable")
                if (n.password) append(" password")
                val label = n.label()
                if (label.isNotBlank()) append(" \"$label\"")
                if (n.viewId.isNotBlank()) append(" id=${n.viewId}")
                if (n.bounds.isNotBlank()) append(" ${n.bounds}")
            }
        }
        return "package=${packageName ?: "?"}\n$body"
    }

    private val RISKY = Regex(
        """\b(send|pay|purchase|buy|delete|remove|transfer|confirm payment|place order|checkout)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun isRiskyAction(label: String?): Boolean {
        val text = label?.trim().orEmpty()
        if (text.isEmpty()) return false
        return RISKY.containsMatchIn(text)
    }
}
