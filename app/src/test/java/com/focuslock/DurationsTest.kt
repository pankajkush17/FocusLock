package com.focuslock

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationsTest {
    @Test fun `writes durations plainly`() {
        assertEquals("25 min", Durations.format(25))
        assertEquals("1 h", Durations.format(60))
        assertEquals("1 h 30 min", Durations.format(90))
    }

    @Test fun `rounds time left up so it never says zero early`() {
        assertEquals(1, Durations.minutesLeft(endsAt = 1_000, now = 0))
        assertEquals(2, Durations.minutesLeft(endsAt = 60_001, now = 0))
        assertEquals(0, Durations.minutesLeft(endsAt = 0, now = 5))
    }

    @Test fun `snaps the tank to five minute steps within limits`() {
        assertEquals(5, Durations.fromLevel(0f))
        assertEquals(240, Durations.fromLevel(1f))
        assertEquals(120, Durations.fromLevel(0.501f))
        assertEquals(240, Durations.fromLevel(3f))
    }
}
