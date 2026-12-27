package com.focuslock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReasonRulesTest {
    private val ten = "I need to reply to my sister about dinner tonight"

    @Test fun `needs ten words`() {
        assertTrue(ReasonRules.isEnough(ten))
        assertFalse(ReasonRules.isEnough(ten.substringBeforeLast(' ')))
    }

    @Test fun `counts words in any language but not stray symbols`() {
        assertEquals(2, ReasonRules.wordCount("  मुझे   काम "))
        assertEquals(1, ReasonRules.wordCount(". . - 1 ok"))
    }

    @Test fun `accepts typing, swiping and corrections`() {
        assertFalse(ReasonRules.looksPasted("I nee", "I need"))
        assertFalse(ReasonRules.looksPasted("I", "I need"))
        assertFalse(ReasonRules.looksPasted("I ned to go", "I need to go"))
        assertFalse(ReasonRules.looksPasted(ten, ""))
    }

    @Test fun `spots several words arriving at once`() = assertTrue(ReasonRules.looksPasted("", ten))
}
