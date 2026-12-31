package app.ridevox.assistant.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantAudioTest {
    @Test
    fun defaultFocusModeIsDuck() {
        assertEquals(AssistantAudio.DUCK, AssistantAudio.normalizeMode(""))
        assertEquals(AssistantAudio.PAUSE, AssistantAudio.normalizeMode("pause"))
        assertEquals(AssistantAudio.NONE, AssistantAudio.normalizeMode("none"))
    }

    @Test
    fun gainIsClampedAndLimited() {
        assertEquals(0, AssistantAudio.clampGain(-10))
        assertEquals(200, AssistantAudio.clampGain(250))
        assertEquals(1f, AssistantAudio.playerVolume(200), 0.001f)
        val scaled = AssistantAudio.scalePcm(floatArrayOf(0.8f, -0.8f), 200)
        assertEquals(1f, scaled[0], 0.001f)
        assertEquals(-1f, scaled[1], 0.001f)
        assertTrue(AssistantAudio.scalePcm(floatArrayOf(0.5f), 100)[0] == 0.5f)
    }
}
