package app.ridevox.assistant.control

/**
 * Deny-by-default allowlist for anything that reads, launches, or acts inside another app.
 *
 * Direct media-key control is the one riding exception: pause/next/previous never inspect another
 * app's UI. Launching music, podcasts, or maps still requires that target package to be allowed.
 *
 * The assistant's own package, the allowlist editor, and Android Settings used to change Ridevox
 * itself are never operable by the model.
 */
object AppAllowlist {
    val SYSTEM_CHROME_PACKAGES: Set<String> = setOf(
        "com.android.systemui",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.intentresolver",
    )

    val SETTINGS_PACKAGES: Set<String> = setOf(
        "com.android.settings",
        "com.android.settings.intelligence",
        "com.google.android.settings.intelligence",
    )

    data class Environment(
        val selfPackage: String,
        val allowedPackages: Set<String>,
        val launcherPackages: Set<String> = emptySet(),
        val imePackages: Set<String> = emptySet(),
        val locked: Boolean = false,
        /** When true, every installed package is treated as allowlisted. Self and Settings stay closed. */
        val allowAllApps: Boolean = false,
    )

    enum class Verdict {
        ALLOW,
        DENY_EMPTY,
        DENY_NOT_LISTED,
        DENY_SELF,
        DENY_SETTINGS,
        DENY_LOCKED,
        DENY_LAUNCHER,
        DENY_UNKNOWN,
    }

    data class Decision(val verdict: Verdict, val reason: String) {
        val allowed: Boolean get() = verdict == Verdict.ALLOW
    }

    fun normalize(packages: Collection<String>): Set<String> =
        packages.map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun isSystemChrome(packageName: String?): Boolean =
        packageName != null && packageName in SYSTEM_CHROME_PACKAGES

    fun isIme(packageName: String?, env: Environment): Boolean =
        packageName != null && packageName in env.imePackages

    fun isLauncher(packageName: String?, env: Environment): Boolean =
        packageName != null && packageName in env.launcherPackages

    fun isSettings(packageName: String?): Boolean =
        packageName != null && (packageName in SETTINGS_PACKAGES || packageName.contains("settings"))

    /**
     * Resolve the package whose UI is actually being operated. A keyboard sitting on top of an
     * allowed app does not become the target; the app underneath does.
     */
    fun effectivePackage(foreground: String?, underlying: String?, env: Environment): String? {
        val fg = foreground?.trim()?.takeIf { it.isNotEmpty() }
        if (fg != null && isIme(fg, env)) {
            return underlying?.trim()?.takeIf { it.isNotEmpty() } ?: fg
        }
        return fg
    }

    fun canReadScreen(packageName: String?, env: Environment): Decision {
        if (env.locked) {
            return Decision(Verdict.DENY_LOCKED, "Screen reading stays off while the phone is locked.")
        }
        return observe(packageName, env, allowLauncher = false)
    }

    fun canLaunch(packageName: String?, env: Environment): Decision {
        val pkg = packageName?.trim()?.takeIf { it.isNotEmpty() }
            ?: return Decision(Verdict.DENY_UNKNOWN, "Could not tell which app would open.")
        if (pkg == env.selfPackage) {
            return Decision(Verdict.DENY_SELF, "Ridevox will not open or operate its own screens from a voice command.")
        }
        if (isSettings(pkg)) {
            return Decision(Verdict.DENY_SETTINGS, "Ridevox will not open system Settings from a voice command.")
        }
        if (!isAllowed(pkg, env)) {
            if (!env.allowAllApps && env.allowedPackages.isEmpty()) {
                return Decision(Verdict.DENY_EMPTY, "No apps are allowed yet. Open Ridevox Settings and pick the apps this assistant may use.")
            }
            return Decision(Verdict.DENY_NOT_LISTED, "That app is not on the allowlist. Add it in Ridevox Settings first.")
        }
        return Decision(Verdict.ALLOW, "allowed")
    }

    fun isAllowed(packageName: String?, env: Environment): Boolean {
        val pkg = packageName?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        if (pkg == env.selfPackage || isSettings(pkg)) return false
        return env.allowAllApps || pkg in env.allowedPackages
    }

    fun canAutomate(packageName: String?, env: Environment): Decision {
        if (env.locked) {
            return Decision(
                Verdict.DENY_LOCKED,
                "Unlock the phone first. Screen control stays unavailable while locked.",
            )
        }
        return observe(packageName, env, allowLauncher = false)
    }

    fun canUseDirectMediaKeys(): Decision = Decision(Verdict.ALLOW, "media keys")

    private fun observe(packageName: String?, env: Environment, allowLauncher: Boolean): Decision {
        val pkg = packageName?.trim()?.takeIf { it.isNotEmpty() }
            ?: return Decision(Verdict.DENY_UNKNOWN, "Could not tell which app is on screen.")
        if (pkg == env.selfPackage) {
            return Decision(Verdict.DENY_SELF, "Ridevox will not read or operate its own screens.")
        }
        if (isSettings(pkg)) {
            return Decision(Verdict.DENY_SETTINGS, "Ridevox will not read or operate system Settings.")
        }
        if (isSystemChrome(pkg) || isIme(pkg, env)) {
            return Decision(Verdict.ALLOW, "system chrome")
        }
        if (isLauncher(pkg, env) && !allowLauncher && !isAllowed(pkg, env)) {
            return Decision(Verdict.DENY_LAUNCHER, "The launcher is not on the allowlist, so its screen stays hidden.")
        }
        if (!isAllowed(pkg, env)) {
            if (!env.allowAllApps && env.allowedPackages.isEmpty()) {
                return Decision(Verdict.DENY_EMPTY, "No apps are allowed yet. Open Ridevox Settings and pick the apps this assistant may use.")
            }
            return Decision(Verdict.DENY_NOT_LISTED, "The app on screen is not on the allowlist.")
        }
        return Decision(Verdict.ALLOW, "allowed")
    }
}
