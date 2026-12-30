package app.ridevox.assistant.control

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgentLoopGuardTest {
    @Test
    fun stopsAtStepLimit() {
        val guard = AgentLoopGuard(maxSteps = 3, maxDurationMs = 90_000L)
        guard.start()
        assertNull(guard.beginStep())
        assertNull(guard.beginStep())
        assertNull(guard.beginStep())
        assertEquals(AgentLoopGuard.Limit.STEPS, guard.beginStep())
    }

    @Test
    fun stopsAtTimeLimit() {
        var now = 1_000L
        val guard = AgentLoopGuard(maxSteps = 12, maxDurationMs = 90_000L, clock = { now })
        guard.start()
        now = 91_000L
        assertEquals(AgentLoopGuard.Limit.TIME, guard.check())
        assertEquals(AgentLoopGuard.Limit.TIME, guard.beginStep())
    }

    @Test
    fun stopIsAlwaysAvailable() {
        val guard = AgentLoopGuard()
        guard.start()
        guard.requestStop()
        assertEquals(AgentLoopGuard.Limit.STOPPED, guard.check())
        assertEquals(AgentLoopGuard.Limit.STOPPED, guard.beginStep())
    }
}
