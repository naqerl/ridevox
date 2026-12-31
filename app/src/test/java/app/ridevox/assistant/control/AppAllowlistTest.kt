package app.ridevox.assistant.control

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppAllowlistTest {
    private val self = "app.ridevox.assistant"

    private fun env(
        allowed: Set<String> = emptySet(),
        locked: Boolean = false,
        launchers: Set<String> = setOf("com.android.launcher"),
        imes: Set<String> = setOf("com.android.inputmethod"),
    ) = AppAllowlist.Environment(
        selfPackage = self,
        allowedPackages = allowed,
        launcherPackages = launchers,
        imePackages = imes,
        locked = locked,
    )

    @Test
    fun emptyAllowlistDeniesLaunchReadAndAutomation() {
        val e = env()
        assertEquals(AppAllowlist.Verdict.DENY_EMPTY, AppAllowlist.canLaunch("com.google.android.apps.maps", e).verdict)
        assertEquals(AppAllowlist.Verdict.DENY_EMPTY, AppAllowlist.canReadScreen("com.google.android.apps.maps", e).verdict)
        assertEquals(AppAllowlist.Verdict.DENY_EMPTY, AppAllowlist.canAutomate("com.google.android.apps.maps", e).verdict)
    }

    @Test
    fun listedAppIsAllowedWhenUnlocked() {
        val e = env(allowed = setOf("com.google.android.apps.maps"))
        assertTrue(AppAllowlist.canLaunch("com.google.android.apps.maps", e).allowed)
        assertTrue(AppAllowlist.canReadScreen("com.google.android.apps.maps", e).allowed)
        assertTrue(AppAllowlist.canAutomate("com.google.android.apps.maps", e).allowed)
        assertFalse(AppAllowlist.canLaunch("com.spotify.music", e).allowed)
    }

    @Test
    fun lockScreenBlocksReadingAndAutomation() {
        val e = env(allowed = setOf("com.google.android.apps.maps"), locked = true)
        assertEquals(AppAllowlist.Verdict.DENY_LOCKED, AppAllowlist.canReadScreen("com.google.android.apps.maps", e).verdict)
        assertEquals(AppAllowlist.Verdict.DENY_LOCKED, AppAllowlist.canAutomate("com.google.android.apps.maps", e).verdict)
        assertTrue(AppAllowlist.canLaunch("com.google.android.apps.maps", e).allowed)
    }

    @Test
    fun selfSettingsAndUnlistedLauncherStayClosed() {
        val e = env(allowed = setOf("com.google.android.apps.maps"))
        assertEquals(AppAllowlist.Verdict.DENY_SELF, AppAllowlist.canReadScreen(self, e).verdict)
        assertEquals(AppAllowlist.Verdict.DENY_SETTINGS, AppAllowlist.canLaunch("com.android.settings", e).verdict)
        assertEquals(AppAllowlist.Verdict.DENY_LAUNCHER, AppAllowlist.canReadScreen("com.android.launcher", e).verdict)
    }

    @Test
    fun keyboardDoesNotReplaceTheUnderlyingAllowedApp() {
        val e = env(allowed = setOf("com.google.android.apps.maps"))
        val effective = AppAllowlist.effectivePackage("com.android.inputmethod", "com.google.android.apps.maps", e)
        assertEquals("com.google.android.apps.maps", effective)
        assertTrue(AppAllowlist.canAutomate("com.android.inputmethod", e).allowed)
        assertTrue(AppAllowlist.canReadScreen("com.android.systemui", e).allowed)
    }

    @Test
    fun mediaKeysStayAvailableWithoutAnAllowlist() {
        assertTrue(AppAllowlist.canUseDirectMediaKeys().allowed)
    }

    @Test
    fun passwordFieldsStayMasked() {
        assertEquals("[password]", UiTree.maskPassword(true, "hunter2"))
        assertEquals("Search", UiTree.maskPassword(false, "Search"))
    }

    @Test
    fun allowAllAppsOpensInstalledPackagesButNotRidevoxOrSettings() {
        val e = env(allowed = emptySet()).copy(allowAllApps = true)
        assertTrue(AppAllowlist.canLaunch("com.spotify.music", e).allowed)
        assertTrue(AppAllowlist.canReadScreen("com.x8bit.bitwarden", e).allowed)
        assertTrue(AppAllowlist.canAutomate("com.google.android.apps.maps", e).allowed)
        assertEquals(AppAllowlist.Verdict.DENY_SELF, AppAllowlist.canReadScreen(self, e).verdict)
        assertEquals(AppAllowlist.Verdict.DENY_SETTINGS, AppAllowlist.canLaunch("com.android.settings", e).verdict)
    }
}
