package app.ridevox.assistant.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class Ridevox012ConfigTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun newControlsDefaultOffExceptMemoryAndDuck() {
        val cfg = RidevoxConfig()
        assertFalse(cfg.allowAllApps)
        assertEquals("duck", cfg.musicFocusMode)
        assertEquals(100, cfg.assistantVolumePercent)
        assertFalse(cfg.raiseMediaVolumeDuringSpeech)
        assertTrue(cfg.optChatEnabled)
        assertEquals("", cfg.optChatSummaryModel)
        assertEquals(128_000, cfg.optChatViewBudgetBytes)
    }

    @Test
    fun audioAllowAllAndMemorySettingsSurviveReload() {
        ConfigStore.save(
            app,
            RidevoxConfig(
                allowAllApps = true,
                musicFocusMode = "pause",
                assistantVolumePercent = 160,
                raiseMediaVolumeDuringSpeech = true,
                optChatEnabled = false,
                optChatSummaryModel = "cheap-summary",
                optChatViewBudgetBytes = 64_000,
            ),
        )
        val loaded = ConfigStore.load(app)
        assertTrue(loaded.allowAllApps)
        assertEquals("pause", loaded.musicFocusMode)
        assertEquals(160, loaded.assistantVolumePercent)
        assertTrue(loaded.raiseMediaVolumeDuringSpeech)
        assertFalse(loaded.optChatEnabled)
        assertEquals("cheap-summary", loaded.optChatSummaryModel)
        assertEquals(64_000, loaded.optChatViewBudgetBytes)
    }
}
