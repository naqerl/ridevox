package app.ridevox.assistant.config

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class SttEngineConfigTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun defaultsToParakeetAndEnglishTinyAsrPack() {
        val cfg = RidevoxConfig()
        assertEquals("parakeet", cfg.sttEngine)
        assertEquals("en-ru-uk", cfg.tinyAsrPack)
        assertEquals("en", cfg.tinyAsrLang)
    }

    @Test
    fun tinyAsrSelectionSurvivesReload() {
        ConfigStore.save(
            app,
            RidevoxConfig(sttEngine = "tinyasr", tinyAsrPack = "fr-de", tinyAsrLang = "de", useLocalStt = true),
        )
        val loaded = ConfigStore.load(app)
        assertEquals("tinyasr", loaded.sttEngine)
        assertEquals("fr-de", loaded.tinyAsrPack)
        assertEquals("de", loaded.tinyAsrLang)
    }

    @Test
    fun legacyConfigWithoutEngineFollowsUseLocalStt() {
        val file = java.io.File(app.filesDir, "ridevox_config.json")
        file.writeText("""{"useLocalStt":false}""")
        val loaded = ConfigStore.load(app)
        assertEquals("cloud", loaded.sttEngine)
    }
}
