package app.ridevox.assistant.memory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OptChatMemoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun logAppendIsPermanentAndReloadable() {
        val file = tmp.newFile("main.jsonl")
        val log = OptChatLog(file)
        log.append("user", "Remember the gate code is 4412", "2026-12-31T00:00:00Z")
        log.append("assistant", "Saved.", "2026-12-31T00:00:01Z")
        val reloaded = OptChatLog(file)
        assertEquals(2, reloaded.size())
        assertEquals("Remember the gate code is 4412", reloaded.get(0)?.text)
        assertEquals(1, reloaded.get(1)?.i)
    }

    @Test
    fun shortLinesMergeWithoutAModel() {
        val dir = tmp.newFolder()
        val log = OptChatLog(java.io.File(dir, "main.jsonl"))
        val tree = OptChatTree(java.io.File(dir, "tree.jsonl"))
        log.append("user", "Call Alex")
        log.append("assistant", "Calling Alex")
        tree.compactAvailable(log)
        val merged = tree.get(1, 0)
        assertTrue(merged != null)
        assertTrue(merged!!.text.contains("Call Alex"))
        assertTrue(merged.text.contains("Calling Alex"))
        assertTrue(merged.size <= OptChatTree.NODE_BYTES)
    }

    @Test
    fun viewStaysWithinBudgetAndKeepsOlderLinesCoarser() {
        val dir = tmp.newFolder()
        val log = OptChatLog(java.io.File(dir, "main.jsonl"))
        val tree = OptChatTree(java.io.File(dir, "tree.jsonl"))
        val view = OptChatView(java.io.File(dir, "view.json"), highBytes = 1_200, lowBytes = 600)
        repeat(40) { i ->
            log.append("user", "n$i " + "x".repeat(16))
            tree.compactAvailable(log)
            view.sync(log, tree)
        }
        assertTrue(view.renderedBytes(tree) <= 1_200)
        val lines = view.snapshot()
        assertTrue(lines.isNotEmpty())
        assertEquals(0, lines.first().firstId)
        assertEquals(40, lines.last().lastId + 1)
        assertTrue(lines.first().count >= lines.last().count)
        assertTrue(lines.first().count > 1)
        val rendered = view.render(tree)
        assertTrue(rendered.startsWith("<chat>"))
        assertFalse(rendered.contains("not summarized yet") && lines.size == 40)
    }

    @Test
    fun zoomSearchAndDateReadTheVerbatimLog() {
        val dir = tmp.newFolder()
        val log = OptChatLog(java.io.File(dir, "main.jsonl"))
        val tree = OptChatTree(java.io.File(dir, "tree.jsonl"))
        log.append("user", "My name is Andrey", "2026-12-30T10:00:00Z")
        log.append("assistant", "Hello Andrey", "2026-12-30T10:00:01Z")
        tree.compactAvailable(log)
        val memory = OptChatMemory(dir)
        assertTrue(memory.zoom(0, 1).contains("My name is Andrey"))
        assertTrue(memory.zoom(0, 2).contains("0+1|"))
        assertTrue(memory.search("andrey").contains("My name is Andrey"))
        assertEquals("2026-12-30T10:00:00Z", memory.date(0))
        assertEquals("No message 9.", memory.date(9))
    }

    @Test
    fun longMessageStaysUnsummarizedUntilAModelWritesIt() {
        val dir = tmp.newFolder()
        val log = OptChatLog(java.io.File(dir, "main.jsonl"))
        val tree = OptChatTree(java.io.File(dir, "tree.jsonl"))
        log.append("user", "detail ".repeat(200))
        tree.compactAvailable(log, summarizer = null)
        assertEquals(null, tree.get(0, 0))
        tree.compactAvailable(log) { "user: kept the long note" }
        assertEquals("user: kept the long note", tree.get(0, 0)?.text)
    }

    @Test
    fun savedViewIsReloadedInsteadOfRebuilt() {
        val dir = tmp.newFolder()
        val log = OptChatLog(java.io.File(dir, "main.jsonl"))
        val tree = OptChatTree(java.io.File(dir, "tree.jsonl"))
        val viewFile = java.io.File(dir, "view.json")
        val view = OptChatView(viewFile, highBytes = 1_200, lowBytes = 600)
        repeat(40) { i ->
            log.append("user", "n$i " + "x".repeat(16))
            tree.compactAvailable(log)
            view.sync(log, tree)
        }
        val before = view.snapshot()
        val reloaded = OptChatView(viewFile, highBytes = 1_200, lowBytes = 600)
        assertEquals(before, reloaded.snapshot())
        reloaded.sync(log, tree)
        assertEquals(before, reloaded.snapshot())
    }
}
