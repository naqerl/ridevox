package app.ridevox.assistant.control

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import app.ridevox.assistant.config.ConfigStore

/**
 * Reads the current UI and performs taps, typing, scrolling, back and home.
 * Every call re-checks the allowlist against the live foreground package.
 */
class RidevoxAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString()
        if (!pkg.isNullOrBlank()) lastPackage = pkg
    }

    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun snapshot(env: AppAllowlist.Environment): Result<Pair<String?, List<UiNodeSnapshot>>> {
        val root = rootInActiveWindow ?: return Result.failure(IllegalStateException("No window is available to read."))
        val pkg = root.packageName?.toString() ?: lastPackage
        val decision = AppAllowlist.canReadScreen(pkg, env)
        if (!decision.allowed) {
            root.recycleQuietly()
            return Result.failure(SecurityException(decision.reason))
        }
        val nodes = ArrayList<UiNodeSnapshot>()
        walk(root, nodes)
        root.recycleQuietly()
        return Result.success(pkg to nodes)
    }

    fun tap(index: Int, env: AppAllowlist.Environment): Result<String> {
        val found = find(index, env) ?: return Result.failure(IllegalStateException("No control #$index is on screen."))
        val (node, snap) = found
        val label = snap.label()
        val clicked = node.performAction(AccessibilityNodeInfo.ACTION_CLICK) || clickParent(node) || tapBounds(node)
        node.recycleQuietly()
        return if (clicked) Result.success("Tapped ${label.ifBlank { "#$index" }}.")
        else Result.failure(IllegalStateException("Could not tap #$index."))
    }

    fun typeText(text: String, env: AppAllowlist.Environment): Result<String> {
        val root = rootInActiveWindow ?: return Result.failure(IllegalStateException("No window is available."))
        val pkg = root.packageName?.toString() ?: lastPackage
        val decision = AppAllowlist.canAutomate(pkg, env)
        if (!decision.allowed) {
            root.recycleQuietly()
            return Result.failure(SecurityException(decision.reason))
        }
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: findEditable(root)
        root.recycleQuietly()
        if (focused == null) return Result.failure(IllegalStateException("No text field is focused."))
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val ok = focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        focused.recycleQuietly()
        return if (ok) Result.success("Typed into the focused field.")
        else Result.failure(IllegalStateException("The focused field did not accept text."))
    }

    fun scroll(forward: Boolean, env: AppAllowlist.Environment): Result<String> {
        val root = rootInActiveWindow ?: return Result.failure(IllegalStateException("No window is available."))
        val pkg = root.packageName?.toString() ?: lastPackage
        val decision = AppAllowlist.canAutomate(pkg, env)
        if (!decision.allowed) {
            root.recycleQuietly()
            return Result.failure(SecurityException(decision.reason))
        }
        val target = findScrollable(root) ?: root
        val action = if (forward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        val ok = target.performAction(action) || swipe(forward)
        if (target !== root) target.recycleQuietly()
        root.recycleQuietly()
        return if (ok) Result.success(if (forward) "Scrolled down." else "Scrolled up.")
        else Result.failure(IllegalStateException("Could not scroll this screen."))
    }

    fun global(action: Int, env: AppAllowlist.Environment): Result<String> {
        if (env.locked) {
            return Result.failure(SecurityException("Unlock the phone first. Screen control stays unavailable while locked."))
        }
        val ok = performGlobalAction(action)
        return if (ok) Result.success("Done.") else Result.failure(IllegalStateException("Android refused that navigation action."))
    }

    fun currentPackage(): String? = rootInActiveWindow?.packageName?.toString() ?: lastPackage

    fun nodeLabel(index: Int, env: AppAllowlist.Environment): String? = find(index, env)?.second?.label()

    private fun find(index: Int, env: AppAllowlist.Environment): Pair<AccessibilityNodeInfo, UiNodeSnapshot>? {
        val root = rootInActiveWindow ?: return null
        val pkg = root.packageName?.toString() ?: lastPackage
        val decision = AppAllowlist.canAutomate(pkg, env)
        if (!decision.allowed) {
            root.recycleQuietly()
            return null
        }
        val snaps = ArrayList<UiNodeSnapshot>()
        val nodes = ArrayList<AccessibilityNodeInfo>()
        walkCollect(root, snaps, nodes)
        root.recycleQuietly()
        val i = snaps.indexOfFirst { it.index == index }
        if (i < 0) {
            nodes.forEach { it.recycleQuietly() }
            return null
        }
        nodes.forEachIndexed { idx, n -> if (idx != i) n.recycleQuietly() }
        return nodes[i] to snaps[i]
    }

    private fun walk(node: AccessibilityNodeInfo, out: MutableList<UiNodeSnapshot>) {
        if (out.size >= UiTree.MAX_NODES) return
        snapshotOf(node, out.size)?.let { out += it }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            walk(child, out)
            child.recycleQuietly()
        }
    }

    private fun walkCollect(
        node: AccessibilityNodeInfo,
        snaps: MutableList<UiNodeSnapshot>,
        nodes: MutableList<AccessibilityNodeInfo>,
    ) {
        if (snaps.size >= UiTree.MAX_NODES) return
        snapshotOf(node, snaps.size)?.let {
            snaps += it
            nodes += AccessibilityNodeInfo.obtain(node)
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            walkCollect(child, snaps, nodes)
            child.recycleQuietly()
        }
    }

    private fun snapshotOf(node: AccessibilityNodeInfo, index: Int): UiNodeSnapshot? {
        val password = node.isPassword
        val text = UiTree.maskPassword(password, node.text?.toString())
        val desc = UiTree.maskPassword(password, node.contentDescription?.toString())
        val interesting = text.isNotBlank() || desc.isNotBlank() || node.isClickable || node.isEditable || node.isScrollable
        if (!interesting) return null
        val rect = Rect()
        node.getBoundsInScreen(rect)
        return UiNodeSnapshot(
            index = index,
            text = text,
            contentDescription = desc,
            className = node.className?.toString().orEmpty(),
            viewId = node.viewIdResourceName.orEmpty(),
            clickable = node.isClickable,
            editable = node.isEditable,
            scrollable = node.isScrollable,
            password = password,
            bounds = "${rect.left},${rect.top}-${rect.right},${rect.bottom}",
        )
    }

    private fun clickParent(node: AccessibilityNodeInfo): Boolean {
        var current = node.parent
        var hops = 0
        while (current != null && hops < 6) {
            if (current.isClickable && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                current.recycleQuietly()
                return true
            }
            val next = current.parent
            current.recycleQuietly()
            current = next
            hops++
        }
        current?.recycleQuietly()
        return false
    }

    private fun tapBounds(node: AccessibilityNodeInfo): Boolean {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (rect.isEmpty) return false
        val path = Path().apply { moveTo(rect.exactCenterX(), rect.exactCenterY()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun swipe(forward: Boolean): Boolean {
        val dm = resources.displayMetrics
        val x = dm.widthPixels / 2f
        val startY = if (forward) dm.heightPixels * 0.72f else dm.heightPixels * 0.28f
        val endY = if (forward) dm.heightPixels * 0.28f else dm.heightPixels * 0.72f
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 280))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun findEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable) return AccessibilityNodeInfo.obtain(node)
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findEditable(child)
            child.recycleQuietly()
            if (found != null) return found
        }
        return null
    }

    private fun findScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable) return AccessibilityNodeInfo.obtain(node)
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findScrollable(child)
            child.recycleQuietly()
            if (found != null) return found
        }
        return null
    }

    private fun AccessibilityNodeInfo.recycleQuietly() {
        runCatching { recycle() }
    }

    companion object {
        @Volatile
        var instance: RidevoxAccessibilityService? = null

        @Volatile
        var lastPackage: String? = null

        fun isEnabled(ctx: Context): Boolean {
            if (instance != null) return true
            val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            return enabled.contains(ctx.packageName) && enabled.contains(RidevoxAccessibilityService::class.java.simpleName)
        }

        fun environment(ctx: Context, locked: Boolean): AppAllowlist.Environment {
            val cfg = ConfigStore.load(ctx)
            val pm = ctx.packageManager
            val launchers = pm.queryIntentActivities(
                android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME),
                0,
            ).mapNotNull { it.activityInfo?.packageName }.toSet()
            val imes = runCatching {
                android.view.inputmethod.InputMethodManager::class.java
                ctx.getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                    ?.enabledInputMethodList
                    ?.map { it.packageName }
                    ?.toSet()
                    .orEmpty()
            }.getOrDefault(emptySet())
            return AppAllowlist.Environment(
                selfPackage = ctx.packageName,
                allowedPackages = AppAllowlist.normalize(cfg.allowedPackages),
                launcherPackages = launchers,
                imePackages = imes,
                locked = locked,
                allowAllApps = cfg.allowAllApps,
            )
        }
    }
}
