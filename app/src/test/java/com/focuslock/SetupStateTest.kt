package com.focuslock

import com.focuslock.ui.SetupState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupStateTest {
    private val complete = SetupState(hasPermission = true, running = true, canPauseNotifications = true)

    @Test fun `can start only when it can both block apps and pause notifications`() {
        assertTrue(complete.canStart)
        assertFalse(complete.copy(running = false).canStart)
        assertFalse(complete.copy(canPauseNotifications = false).canStart)
    }
}
