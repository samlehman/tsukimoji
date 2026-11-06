package com.samlehman.tsukimoji

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

// The same checks as npm/test.js, python/tests and ruby/spec, so the widget
// always agrees with the published libraries.
class TsukimojiTest {
    private val synodicMs = Tsukimoji.SYNODIC_MONTH_DAYS * 24 * 60 * 60 * 1000
    private val hourMs = 60 * 60 * 1000L

    /** Moment at a given number of cycles (whole or fractional) from the reference. */
    private fun atCycle(cycles: Double, offsetMs: Long = 0): Instant =
        Instant.ofEpochMilli((Tsukimoji.KNOWN_NEW_MOON.toEpochMilli() + cycles * synodicMs + offsetMs).toLong())

    @Test
    fun newMoonInstant() {
        val phase = Tsukimoji.phase(Tsukimoji.KNOWN_NEW_MOON)
        assertEquals("🌑", phase.emoji)
        assertEquals("New Moon", phase.name)
        assertTrue(phase.illumination < 0.01)
    }

    @Test
    fun fullMoonHalfCycleLater() {
        val phase = Tsukimoji.phase(atCycle(0.5))
        assertEquals("🌕", phase.emoji)
        assertTrue(phase.illumination > 0.99)
    }

    @Test
    fun shortcutsMatch() {
        val at = Instant.parse("2026-06-15T00:00:00Z")
        assertEquals(Tsukimoji.phase(at).emoji, Tsukimoji.emoji(at))
        assertEquals(Tsukimoji.phase(at).name, Tsukimoji.name(at))
    }

    @Test
    fun everyPhaseAtItsExactPoint() {
        // In this cycle, before 2000, and well after.
        for (cycle in listOf(0, -3, 120)) {
            Tsukimoji.PHASES.forEachIndexed { k, expected ->
                val phase = Tsukimoji.phase(atCycle(cycle + k / 8.0))
                assertEquals(expected.emoji, phase.emoji, "cycle $cycle, ${expected.name}")
                assertEquals(expected.name, phase.name)
            }
        }
    }

    @Test
    fun phaseBoundaries() {
        // Each phase changes halfway between exact points, at (2k + 1)/16.
        // The last boundary (15/16) wraps back round to New Moon.
        Tsukimoji.PHASES.forEachIndexed { k, before ->
            val after = Tsukimoji.PHASES[(k + 1) % 8]
            val boundary = (2 * k + 1) / 16.0
            assertEquals(before.name, Tsukimoji.phase(atCycle(boundary, -hourMs)).name)
            assertEquals(after.name, Tsukimoji.phase(atCycle(boundary, hourMs)).name)
        }
    }

    @Test
    fun quartersHalfLit() {
        assertTrue(abs(Tsukimoji.phase(atCycle(2 / 8.0)).illumination - 0.5) < 0.001)
        assertTrue(abs(Tsukimoji.phase(atCycle(6 / 8.0)).illumination - 0.5) < 0.001)
    }

    @Test
    fun faces() {
        assertEquals("🌚", Tsukimoji.emoji(Tsukimoji.KNOWN_NEW_MOON, faces = true))
        assertEquals("🌝", Tsukimoji.emoji(atCycle(0.5), faces = true))
        assertEquals("Full Moon", Tsukimoji.phase(atCycle(0.5), faces = true).name)
        assertEquals("🌑", Tsukimoji.emoji(Tsukimoji.KNOWN_NEW_MOON))
        Tsukimoji.PHASES.forEachIndexed { k, expected ->
            val want = Tsukimoji.FACES[k] ?: expected.emoji
            assertEquals(want, Tsukimoji.emoji(atCycle(k / 8.0), faces = true))
        }
    }

    @Test
    fun calendarOctober2026() {
        val october = Tsukimoji.calendar(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))
        assertEquals(31, october.size)
        assertEquals(
            listOf(
                "2026-10-04 Last Quarter",
                "2026-10-11 New Moon",
                "2026-10-18 First Quarter",
                "2026-10-26 Full Moon",
            ),
            october.filter { it.eventTime != null }.map { "${it.date} ${it.name}" },
        )
        assertEquals("Waxing Gibbous", october[24].name)
        assertNull(october[24].eventTime)
    }

    @Test
    fun calendarFacesAndBadRange() {
        val october = Tsukimoji.calendar(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), faces = true)
        assertEquals("🌚", october[10].emoji)
        assertEquals("🌝", october[25].emoji)
        assertEquals("🌔", october[24].emoji)
        assertThrows<IllegalArgumentException> {
            Tsukimoji.calendar(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 1, 1))
        }
    }

    @Test
    fun calendarMatchesJavaScriptLibrary() {
        // calendar-2020-2031.csv is calendarCSV("2020", "2031") from npm/index.js.
        val expected = javaClass.getResource("/calendar-2020-2031.csv")!!
            .readText(Charsets.UTF_8).trimEnd('\n').split("\n").drop(1)
        val minute = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm'Z'").withZone(ZoneOffset.UTC)
        val actual = Tsukimoji.calendar(LocalDate.of(2020, 1, 1), LocalDate.of(2031, 12, 31)).map { d ->
            listOf(
                d.date.toString(),
                d.emoji,
                d.name,
                d.eventTime?.let { minute.format(it.truncatedTo(ChronoUnit.MINUTES)) } ?: "",
                String.format(Locale.ROOT, "%.2f", d.ageDays),
                String.format(Locale.ROOT, "%.3f", d.illumination),
            ).joinToString(",")
        }
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (want, got) -> assertEquals(want, got) }
    }
}
