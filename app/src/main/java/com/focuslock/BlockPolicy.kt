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

/**
 * Apps are blocked until [endsAt]. Sites are blocked whenever [blockSites] is on, with or without a session.
 * Times are epoch milliseconds. [unlocks] maps a [Target.key] to when its unlock runs out.
 */
data class FocusRules(
    val endsAt: Long,
    val allowedApps: Set<String>,
    val blockSites: Boolean,
    val blockedSites: Set<String>,
    val unlocks: Map<String, Long>,
) {
    fun isActive(now: Long) = now < endsAt || blockSites
}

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
        if (locked || inCall) return null
        windows.firstNotNullOfOrNull { blockedIn(it, rules, now) }?.let { return it }
        val unsure = windows.isEmpty() || windows.any { it.packageName == null }
        return current.takeIf { unsure && it != null && isBlocked(it, rules, now) }
    }

    /** The next time the answer could change by itself, or null if it can't. */
    fun nextChange(rules: FocusRules, now: Long): Long? =
        if (rules.isActive(now)) (rules.unlocks.values + rules.endsAt).filter { it > now }.minOrNull() else null

    private fun blockedIn(window: VisibleWindow, rules: FocusRules, now: Long): Target? {
        val packageName = window.packageName ?: return null
        if (!window.canBlock) return null
        val app = Target.App(packageName)
        if (isBlocked(app, rules, now)) return app
        val host = window.host ?: return null
        return rules.blockedSites
            .firstOrNull { host == it || host.endsWith(".$it") }
            ?.let { Target.Site(it) }
            ?.takeIf { isBlocked(it, rules, now) }
    }

    private fun isBlocked(target: Target, rules: FocusRules, now: Long): Boolean {
        if ((rules.unlocks[target.key] ?: 0) > now) return false
        return when (target) {
            is Target.App -> now < rules.endsAt && target.packageName !in rules.allowedApps
            is Target.Site -> rules.blockSites && target.domain in rules.blockedSites
        }
    }
}
