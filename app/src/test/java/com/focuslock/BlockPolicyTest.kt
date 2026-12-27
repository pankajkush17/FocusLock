package com.focuslock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlockPolicyTest {
    private val now = 1_000_000L
    private val instagram = VisibleWindow("com.instagram.android")
    private val messages = VisibleWindow("com.messages")
    private val launcher = VisibleWindow("com.miui.home", canBlock = false)
    private val unreadable = VisibleWindow(null)
    private val blockedInstagram = Target.App("com.instagram.android")
    private val rules = FocusRules(
        endsAt = now + 60_000,
        allowedApps = setOf("com.messages", "com.android.chrome"),
        blockSites = true,
        blockedSites = setOf("youtube.com"),
        unlocks = emptyMap(),
    )

    private fun chrome(host: String?) = VisibleWindow("com.android.chrome", host = host)

    private fun target(
        vararg windows: VisibleWindow,
        rules: FocusRules = this.rules,
        locked: Boolean = false,
        inCall: Boolean = false,
        current: Target? = null,
    ) = BlockPolicy.target(windows.toList(), rules, now, locked, inCall, current)

    @Test fun `blocks an app that is not allowed`() = assertEquals(blockedInstagram, target(instagram))

    @Test fun `leaves allowed apps alone`() = assertNull(target(messages))

    @Test fun `never blocks the home screen or other essentials`() =
        assertNull(target(launcher, current = blockedInstagram))

    @Test fun `blocks nothing without a session`() =
        assertNull(target(instagram, rules = rules.copy(endsAt = 0)))

    @Test fun `stops blocking at the moment the session ends`() =
        assertNull(target(instagram, rules = rules.copy(endsAt = now), current = blockedInstagram))

    @Test fun `blocks split screen when either app is blocked`() =
        assertEquals(blockedInstagram, target(messages, instagram))

    @Test fun `never covers the lock screen`() =
        assertNull(target(instagram, locked = true, current = blockedInstagram))

    @Test fun `never covers a call`() =
        assertNull(target(instagram, inCall = true, current = blockedInstagram))

    @Test fun `keeps the current state when windows cannot be read`() {
        assertEquals(blockedInstagram, target(current = blockedInstagram))
        assertEquals(blockedInstagram, target(unreadable, current = blockedInstagram))
        assertNull(target(unreadable))
    }

    @Test fun `an unlock opens only that app and only until it runs out`() {
        val open = rules.copy(unlocks = mapOf(blockedInstagram.key to now + 1))
        assertNull(target(instagram, rules = open))
        assertNull(target(unreadable, rules = open, current = blockedInstagram))
        assertEquals(Target.App("com.reddit"), target(VisibleWindow("com.reddit"), rules = open))
        val expired = rules.copy(unlocks = mapOf(blockedInstagram.key to now))
        assertEquals(blockedInstagram, target(instagram, rules = expired))
    }

    @Test fun `blocks a listed site and its subdomains in an allowed browser`() {
        assertEquals(Target.Site("youtube.com"), target(chrome("youtube.com")))
        assertEquals(Target.Site("youtube.com"), target(chrome("m.youtube.com")))
    }

    @Test fun `leaves other sites alone, including lookalike names`() {
        assertNull(target(chrome("google.com")))
        assertNull(target(chrome("notyoutube.com")))
        assertNull(target(chrome(null), current = Target.Site("youtube.com")))
    }

    @Test fun `unlocking a site opens that site`() =
        assertNull(target(chrome("youtube.com"), rules = rules.copy(unlocks = mapOf("site:youtube.com" to now + 1))))

    @Test fun `site blocking works without a focus session and leaves apps alone`() {
        val noSession = rules.copy(endsAt = 0)
        assertEquals(Target.Site("youtube.com"), target(chrome("youtube.com"), rules = noSession))
        assertNull(target(instagram, rules = noSession))
    }

    @Test fun `switching site blocking off opens sites even during a session, but not apps`() {
        val sitesOff = rules.copy(blockSites = false)
        assertNull(target(chrome("youtube.com"), rules = sitesOff))
        assertEquals(blockedInstagram, target(instagram, rules = sitesOff))
    }

    @Test fun `a cover goes away once its own feature is off, even if windows cannot be read`() {
        val site = Target.Site("youtube.com")
        assertNull(target(unreadable, rules = rules.copy(blockSites = false), current = site))
        assertNull(target(unreadable, rules = rules.copy(blockedSites = emptySet()), current = site))
        assertNull(target(unreadable, rules = rules.copy(endsAt = 0), current = blockedInstagram))
        assertEquals(site, target(unreadable, rules = rules.copy(endsAt = 0), current = site))
    }

    @Test fun `a site unlock still runs out when there is no session`() {
        val unlocked = rules.copy(endsAt = 0, unlocks = mapOf("site:youtube.com" to now + 10))
        assertEquals(now + 10, BlockPolicy.nextChange(unlocked, now))
        assertNull(BlockPolicy.nextChange(unlocked.copy(blockSites = false), now))
    }

    @Test fun `next change is the earliest unlock or session end still ahead`() {
        assertEquals(now + 60_000, BlockPolicy.nextChange(rules, now))
        val unlocked = rules.copy(unlocks = mapOf("a" to now - 5, "b" to now + 10))
        assertEquals(now + 10, BlockPolicy.nextChange(unlocked, now))
        assertNull(BlockPolicy.nextChange(rules.copy(endsAt = 0), now))
    }
}
