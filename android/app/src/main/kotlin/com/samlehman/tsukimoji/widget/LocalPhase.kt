package com.samlehman.tsukimoji.widget

import com.samlehman.tsukimoji.MoonPhase
import com.samlehman.tsukimoji.Tsukimoji
import java.time.ZonedDateTime

/**
 * The moon phase at [at], named for the phone's local date rather than the UTC
 * day, so the page and widgets always agree with the calendars next to them.
 * Age and illumination stay exact for [at].
 */
fun localPhase(at: ZonedDateTime = ZonedDateTime.now(), faces: Boolean = false): MoonPhase {
    val day = Tsukimoji.calendar(at.toLocalDate(), faces = faces).single()
    return Tsukimoji.phase(at.toInstant(), faces).copy(emoji = day.emoji, name = day.name)
}
