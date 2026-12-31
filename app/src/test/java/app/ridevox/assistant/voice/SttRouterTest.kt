package app.ridevox.assistant.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SttRouterTest {
    @Test
    fun tinyAsrIsUsedWhenThePackIsReady() {
        val plan = SttRouter.plan("tinyasr", useLocalStt = true, tinyReady = true, parakeetReady = true, cloudConfigured = true)
        assertEquals(SttRouter.TINYASR, plan.engine)
        assertTrue(plan.canStart)
        assertNull(plan.fallbackNote)
    }

    @Test
    fun missingTinyAsrPackFallsBackWithAStatusMessage() {
        val plan = SttRouter.plan("tinyasr", useLocalStt = true, tinyReady = false, parakeetReady = true, cloudConfigured = false)
        assertEquals(SttRouter.PARAKEET, plan.engine)
        assertTrue(plan.canStart)
        assertTrue(plan.fallbackNote!!.contains("TinyASR"))
    }

    @Test
    fun missingTinyAsrPackFallsBackToCloudWhenParakeetIsAbsent() {
        val plan = SttRouter.plan("tinyasr", useLocalStt = false, tinyReady = false, parakeetReady = false, cloudConfigured = true)
        assertEquals(SttRouter.CLOUD, plan.engine)
        assertTrue(plan.canStart)
        assertTrue(plan.fallbackNote!!.contains("not downloaded"))
    }

    @Test
    fun tinyAsrWithoutAnyFallbackCannotStart() {
        val plan = SttRouter.plan("tinyasr", useLocalStt = false, tinyReady = false, parakeetReady = false, cloudConfigured = false)
        assertFalse(plan.canStart)
        assertTrue(plan.blockReason!!.contains("TinyASR"))
    }

    @Test
    fun blankEngineFollowsTheLegacyParakeetToggle() {
        assertEquals(SttRouter.PARAKEET, SttRouter.normalize("", useLocalStt = true))
        assertEquals(SttRouter.CLOUD, SttRouter.normalize("", useLocalStt = false))
    }

    @Test
    fun defaultEnglishPackIsEnRuUk() {
        val pack = TinyAsrPacks.byId(TinyAsrPacks.DEFAULT_PACK_ID)
        assertEquals("en-ru-uk", pack.id)
        assertEquals("en", pack.defaultLanguage)
        assertEquals(38, TinyAsrPacks.all.size)
        assertTrue(pack.languages.contains("en"))
    }

    @Test
    fun joinsTinyAsrWordPieces() {
        val raw = """[[{"text":"Hello,","start":0.1,"end":0.4},{"text":"Ridevox","start":0.4,"end":0.9}],[{"text":"ready","start":1.0,"end":1.2}]]"""
        assertEquals("Hello, Ridevox ready", TinyAsrTranscript.joinPieces(raw))
    }

    @Test
    fun joinFlagOmitsTheSpace() {
        val raw = """[[{"text":"你","join":true},{"text":"好","join":true}]]"""
        assertEquals("你好", TinyAsrTranscript.joinPieces(raw))
    }
}
