package com.samlehman.tsukimoji

import java.time.Instant
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor

/**
 * tsukiMOJi: moon phase emoji for any date.
 * 月 (tsuki, "moon") + moji, as in emoji.
 *
 * A Kotlin port of the npm, PyPI and RubyGems libraries in this repo, for the
 * Android widget. It uses the same constants and formula, and works in
 * milliseconds as doubles like the JavaScript version, so it gives the same
 * results. Only the phase and the calendar are ported; the CSV, JSON and text
 * exports aren't needed on Android.
 */
object Tsukimoji {
    const val SYNODIC_MONTH_DAYS = 29.530588853
    private const val DAY_MS = 24.0 * 60 * 60 * 1000
    private const val SYNODIC_MONTH_MS = SYNODIC_MONTH_DAYS * DAY_MS

    // New moon, first quarter, full moon and last quarter are a quarter cycle apart.
    private const val QUARTER_MS = SYNODIC_MONTH_MS / 4

    /** A known new moon reference point: 2000-01-06 18:14 UTC. */
    val KNOWN_NEW_MOON: Instant = Instant.parse("2000-01-06T18:14:00Z")
    private val KNOWN_NEW_MOON_MS = KNOWN_NEW_MOON.toEpochMilli().toDouble()

    val PHASES: List<PhaseDefinition> = listOf(
        PhaseDefinition("🌑", "New Moon"),
        PhaseDefinition("🌒", "Waxing Crescent"),
        PhaseDefinition("🌓", "First Quarter"),
        PhaseDefinition("🌔", "Waxing Gibbous"),
        PhaseDefinition("🌕", "Full Moon"),
        PhaseDefinition("🌖", "Waning Gibbous"),
        PhaseDefinition("🌗", "Last Quarter"),
        PhaseDefinition("🌘", "Waning Crescent"),
    )

    /** Optional face emoji, by phase index: 🌚 for New Moon, 🌝 for Full Moon. */
    val FACES: Map<Int, String> = mapOf(0 to "🌚", 4 to "🌝")

    /**
     * The moon phase at [at] (defaults to now). Pass [faces] for 🌚 and 🌝.
     *
     * The phase is the one for [at]'s UTC day, the same as [calendar]: new
     * and full moon only on the day they happen, first and last quarter on
     * that day and the days either side, crescent or gibbous in between.
     * `ageDays` and `illumination` are for the exact moment.
     */
    fun phase(at: Instant = Instant.now(), faces: Boolean = false): MoonPhase {
        val ms = at.toEpochMilli().toDouble()
        val cycles = (ms - KNOWN_NEW_MOON_MS) / SYNODIC_MONTH_MS
        val age = ((cycles % 1) + 1) % 1
        val (index, _) = dayPhase(floor(ms / DAY_MS) * DAY_MS)
        val illumination = (1 - cos(age * 2 * Math.PI)) / 2
        return MoonPhase(
            emoji = pick(index, faces),
            name = PHASES[index].name,
            ageDays = age * SYNODIC_MONTH_DAYS,
            illumination = illumination,
        )
    }

    /** Shortcut: just the emoji at [at] (defaults to now). */
    fun emoji(at: Instant = Instant.now(), faces: Boolean = false): String = phase(at, faces).emoji

    /** Shortcut: just the phase name at [at] (defaults to now). */
    fun name(at: Instant = Instant.now()): String = phase(at).name

    /**
     * One [CalendarDay] per UTC day from [from] to [to], inclusive.
     *
     * New moon, first quarter, full moon and last quarter are named on the day
     * they happen, with [CalendarDay.eventTime] set. First and last quarter
     * also cover the day before and the day after (without an event time).
     * Other days get the crescent or gibbous phase. `ageDays` and
     * `illumination` are at 12:00 UTC.
     */
    fun calendar(from: LocalDate, to: LocalDate = from, faces: Boolean = false): List<CalendarDay> {
        require(!to.isBefore(from)) { "to is before from" }
        val days = ArrayList<CalendarDay>()
        var date = from
        while (!date.isAfter(to)) {
            val day = date.toEpochDay() * DAY_MS
            val (index, eventMs) = dayPhase(day)
            val noon = phase(Instant.ofEpochMilli((day + DAY_MS / 2).toLong()))
            days += CalendarDay(
                date = date,
                emoji = pick(index, faces),
                name = PHASES[index].name,
                eventTime = eventMs?.let { Instant.ofEpochMilli(it.toLong()) },
                ageDays = noon.ageDays,
                illumination = noon.illumination,
            )
            date = date.plusDays(1)
        }
        return days
    }

    /** The phase of the UTC day that starts at [day] ms: phase index and event ms, or null. */
    private fun dayPhase(day: Double): Pair<Int, Double?> {
        val (index, eventMs) = principalDay(day)
        if (eventMs != null) return index to eventMs
        // First and last quarter also cover the day before and the day after.
        for (near in doubleArrayOf(day - DAY_MS, day + DAY_MS)) {
            val (i, e) = principalDay(near)
            if (e != null && i % 4 == 2) return i to null
        }
        return index to null
    }

    private fun principalDay(day: Double): Pair<Int, Double?> {
        // The last principal phase before the end of this day.
        val n = ceil((day + DAY_MS - KNOWN_NEW_MOON_MS) / QUARTER_MS).toLong() - 1
        val eventMs = KNOWN_NEW_MOON_MS + n * QUARTER_MS
        val isEvent = eventMs >= day
        return Math.floorMod(n, 4L).toInt() * 2 + (if (isEvent) 0 else 1) to (if (isEvent) eventMs else null)
    }

    private fun pick(index: Int, faces: Boolean): String =
        (if (faces) FACES[index] else null) ?: PHASES[index].emoji
}

data class PhaseDefinition(val emoji: String, val name: String)

/** Result of a phase calculation. */
data class MoonPhase(
    val emoji: String,
    val name: String,
    val ageDays: Double,
    val illumination: Double,
) {
    override fun toString(): String = emoji
}

/** One day of a phase calendar. */
data class CalendarDay(
    val date: LocalDate,
    val emoji: String,
    val name: String,
    /** Exact time of the new moon, quarter or full moon on this day, else null. */
    val eventTime: Instant?,
    /** Age at 12:00 UTC. */
    val ageDays: Double,
    /** Illumination at 12:00 UTC. */
    val illumination: Double,
)
