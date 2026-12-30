package app.ridevox.assistant.control

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import app.ridevox.assistant.config.ConfigStore

data class LaunchableApp(val packageName: String, val label: String)

object AllowlistStore {
    fun launchableApps(ctx: Context): List<LaunchableApp> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == ctx.packageName) return@mapNotNull null
                LaunchableApp(pkg, info.loadLabel(pm).toString())
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun setAllowed(ctx: Context, packages: Set<String>) {
        val cfg = ConfigStore.load(ctx)
        ConfigStore.save(ctx, cfg.copy(allowedPackages = AppAllowlist.normalize(packages).toList().sorted()))
    }
}
