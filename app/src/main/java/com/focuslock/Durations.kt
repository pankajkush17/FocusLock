package com.focuslock

import kotlin.math.roundToInt

object Durations {
    const val STEP = 5
    const val MAX = 240

    fun format(minutes: Int): String {
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            hours == 0 -> "$rest min"
            rest == 0 -> "$hours h"
            else -> "$hours h $rest min"
        }
    }

    fun minutesLeft(endsAt: Long, now: Long): Int = ((endsAt - now).coerceAtLeast(0) + 59_999).div(60_000).toInt()

    fun clamp(minutes: Int) = minutes.coerceIn(STEP, MAX)

    /** Converts a tank level from 0 (empty) to 1 (full) into minutes. */
    fun fromLevel(level: Float) = clamp((level * MAX / STEP).roundToInt() * STEP)
}
