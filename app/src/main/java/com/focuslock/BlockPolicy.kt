package com.focuslock

/** Something being blocked. [key] identifies it in the list of temporary unlocks. */
sealed interface Target {
    val key: String

    data class App(val packageName: String) : Target {
        override val key get() = "app:$packageName"
    }

    data class Site(val domain: String) : Target {
        override val key get() = "site:$domain"
    }
}

/** An app window on screen. [packageName] is null if it can't be read; [host] is the open website, if any. */
data class VisibleWindow(val packageName: String?, val canBlock: Boolean = true, val host: String? = null)

/** Times are epoch milliseconds. [unlocks] maps a [Target.key] to when its unlock runs out. */
data class FocusRules(
    val endsAt: Long,
    val allowedApps: Set<String>,
    val blockedSites: Set<String>,
    val unlocks: Map<String, Long>,
)

object BlockPolicy {
    /** What to cover right now, or null for nothing. [current] is what is covered already. */
    fun target(
        windows: List<VisibleWindow>,
        rules: FocusRules,
        now: Long,
        locked: Boolean,
        inCall: Boolean,
        current: Target?,
    ): Target? {
        if (now >= rules.endsAt || locked || inCall) return null
        windows.firstNotNullOfOrNull { blockedIn(it, rules, now) }?.let { return it }
        val unsure = windows.isEmpty() || windows.any { it.packageName == null }
        return current.takeIf { unsure && it != null && !isUnlocked(it, rules, now) }
    }

    /** The next time the answer could change by itself, or null outside a session. */
    fun nextChange(rules: FocusRules, now: Long): Long? =
        if (now >= rules.endsAt) null else (rules.unlocks.values + rules.endsAt).filter { it > now }.min()

    private fun blockedIn(window: VisibleWindow, rules: FocusRules, now: Long): Target? {
        val packageName = window.packageName ?: return null
        if (!window.canBlock) return null
        val app = Target.App(packageName)
        if (packageName !in rules.allowedApps && !isUnlocked(app, rules, now)) return app
        val host = window.host ?: return null
        return rules.blockedSites
            .firstOrNull { host == it || host.endsWith(".$it") }
            ?.let { Target.Site(it) }
            ?.takeUnless { isUnlocked(it, rules, now) }
    }

    private fun isUnlocked(target: Target, rules: FocusRules, now: Long) =
        (rules.unlocks[target.key] ?: 0) > now
}
