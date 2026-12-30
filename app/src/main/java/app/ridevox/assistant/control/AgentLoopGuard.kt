package app.ridevox.assistant.control

/**
 * Hard bounds for the UI-automation agent loop. The model cannot raise these limits.
 */
class AgentLoopGuard(
    val maxSteps: Int = DEFAULT_MAX_STEPS,
    val maxDurationMs: Long = DEFAULT_MAX_DURATION_MS,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    @Volatile
    var stopped: Boolean = false
        private set

    var stepsTaken: Int = 0
        private set

    private var startedAtMs: Long = 0L

    fun start() {
        stopped = false
        stepsTaken = 0
        startedAtMs = clock()
    }

    fun requestStop() {
        stopped = true
    }

    fun elapsedMs(): Long = if (startedAtMs == 0L) 0L else (clock() - startedAtMs).coerceAtLeast(0L)

    fun check(): Limit? {
        if (stopped) return Limit.STOPPED
        if (startedAtMs != 0L && elapsedMs() >= maxDurationMs) return Limit.TIME
        if (stepsTaken >= maxSteps) return Limit.STEPS
        return null
    }

    /** Records one attempted UI step. Returns the limit that blocked it, or null if the step may run. */
    fun beginStep(): Limit? {
        check()?.let { return it }
        stepsTaken += 1
        return null
    }

    enum class Limit { STEPS, TIME, STOPPED }

    companion object {
        const val DEFAULT_MAX_STEPS = 12
        const val DEFAULT_MAX_DURATION_MS = 90_000L
    }
}
