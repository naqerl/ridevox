package app.ridevox.assistant.voice

/**
 * Pure lifecycle for a Bluetooth-headset voice session. Android SCO / HFP wiring lives in
 * [HeadsetAudioLink]; this class is what the unit tests drive.
 */
class HeadsetSession(
    private val clock: () -> Long = { System.currentTimeMillis() },
    val linkTimeoutMs: Long = 5_000L,
) {
    enum class State {
        IDLE,
        STARTING,
        LISTENING,
        PROCESSING,
        SPEAKING,
        RELEASING,
        FAILED,
    }

    enum class Event {
        HEADSET_TRIGGER,
        PERMISSION_DENIED,
        LINK_READY,
        LINK_TIMEOUT,
        LISTEN_FINISHED,
        REPLY_STARTED,
        REPLY_FINISHED,
        CANCEL,
        DISCONNECT,
        HEADSET_ENDED,
        OVERLAY_HIDDEN,
        RELEASE_DONE,
    }

    var state: State = State.IDLE
        private set

    var lastFailure: String? = null
        private set

    private var startedAtMs: Long = 0L

    val holdsVoiceLink: Boolean
        get() = state == State.STARTING || state == State.LISTENING ||
            state == State.PROCESSING || state == State.SPEAKING

    fun on(event: Event): State {
        when (state) {
            State.IDLE, State.FAILED -> when (event) {
                Event.HEADSET_TRIGGER -> {
                    lastFailure = null
                    startedAtMs = clock()
                    state = State.STARTING
                }
                else -> Unit
            }
            State.STARTING -> when (event) {
                Event.LINK_READY -> state = State.LISTENING
                Event.PERMISSION_DENIED -> fail("Bluetooth permission is required to use the headset microphone.")
                Event.LINK_TIMEOUT -> fail("The headset voice link did not open in time.")
                Event.CANCEL, Event.DISCONNECT, Event.HEADSET_ENDED, Event.OVERLAY_HIDDEN -> state = State.RELEASING
                else -> Unit
            }
            State.LISTENING -> when (event) {
                Event.LISTEN_FINISHED -> state = State.PROCESSING
                Event.CANCEL, Event.DISCONNECT, Event.HEADSET_ENDED, Event.OVERLAY_HIDDEN -> state = State.RELEASING
                else -> Unit
            }
            State.PROCESSING -> when (event) {
                Event.REPLY_STARTED -> state = State.SPEAKING
                Event.REPLY_FINISHED -> state = State.RELEASING
                Event.CANCEL, Event.DISCONNECT, Event.HEADSET_ENDED, Event.OVERLAY_HIDDEN -> state = State.RELEASING
                else -> Unit
            }
            State.SPEAKING -> when (event) {
                Event.REPLY_FINISHED -> state = State.RELEASING
                Event.CANCEL, Event.DISCONNECT, Event.HEADSET_ENDED, Event.OVERLAY_HIDDEN -> state = State.RELEASING
                else -> Unit
            }
            State.RELEASING -> when (event) {
                Event.RELEASE_DONE -> {
                    state = State.IDLE
                    startedAtMs = 0L
                }
                else -> Unit
            }
        }
        return state
    }

    fun timedOut(): Boolean =
        state == State.STARTING && clock() - startedAtMs >= linkTimeoutMs

    fun reset() {
        state = State.IDLE
        lastFailure = null
        startedAtMs = 0L
    }

    private fun fail(reason: String) {
        lastFailure = reason
        state = State.FAILED
    }
}
