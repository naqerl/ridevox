package app.ridevox.assistant.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeadsetSessionTest {
    @Test
    fun headsetTriggerOpensListeningThenReleasesAfterReply() {
        val session = HeadsetSession()
        assertEquals(HeadsetSession.State.STARTING, session.on(HeadsetSession.Event.HEADSET_TRIGGER))
        assertTrue(session.holdsVoiceLink)
        assertEquals(HeadsetSession.State.LISTENING, session.on(HeadsetSession.Event.LINK_READY))
        assertEquals(HeadsetSession.State.PROCESSING, session.on(HeadsetSession.Event.LISTEN_FINISHED))
        assertEquals(HeadsetSession.State.SPEAKING, session.on(HeadsetSession.Event.REPLY_STARTED))
        assertEquals(HeadsetSession.State.RELEASING, session.on(HeadsetSession.Event.REPLY_FINISHED))
        assertEquals(HeadsetSession.State.IDLE, session.on(HeadsetSession.Event.RELEASE_DONE))
        assertFalse(session.holdsVoiceLink)
    }

    @Test
    fun permissionTimeoutCancelDisconnectAndHeadsetEndAllRelease() {
        val denied = HeadsetSession()
        denied.on(HeadsetSession.Event.HEADSET_TRIGGER)
        assertEquals(HeadsetSession.State.FAILED, denied.on(HeadsetSession.Event.PERMISSION_DENIED))
        denied.reset()
        assertEquals(HeadsetSession.State.IDLE, denied.state)

        var now = 0L
        val timeout = HeadsetSession(clock = { now }, linkTimeoutMs = 5_000L)
        timeout.on(HeadsetSession.Event.HEADSET_TRIGGER)
        now = 5_000L
        assertTrue(timeout.timedOut())
        assertEquals(HeadsetSession.State.FAILED, timeout.on(HeadsetSession.Event.LINK_TIMEOUT))

        val cancel = HeadsetSession()
        cancel.on(HeadsetSession.Event.HEADSET_TRIGGER)
        cancel.on(HeadsetSession.Event.LINK_READY)
        assertEquals(HeadsetSession.State.RELEASING, cancel.on(HeadsetSession.Event.CANCEL))
        assertEquals(HeadsetSession.State.IDLE, cancel.on(HeadsetSession.Event.RELEASE_DONE))

        val disconnect = HeadsetSession()
        disconnect.on(HeadsetSession.Event.HEADSET_TRIGGER)
        disconnect.on(HeadsetSession.Event.LINK_READY)
        assertEquals(HeadsetSession.State.RELEASING, disconnect.on(HeadsetSession.Event.DISCONNECT))

        val ended = HeadsetSession()
        ended.on(HeadsetSession.Event.HEADSET_TRIGGER)
        ended.on(HeadsetSession.Event.LINK_READY)
        ended.on(HeadsetSession.Event.LISTEN_FINISHED)
        ended.on(HeadsetSession.Event.REPLY_STARTED)
        assertEquals(HeadsetSession.State.RELEASING, ended.on(HeadsetSession.Event.HEADSET_ENDED))
        assertEquals(HeadsetSession.State.RELEASING, ended.on(HeadsetSession.Event.OVERLAY_HIDDEN))
        assertEquals(HeadsetSession.State.IDLE, ended.on(HeadsetSession.Event.RELEASE_DONE))
    }
}
