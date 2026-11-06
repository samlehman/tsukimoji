package com.samlehman.tsukimoji.widget

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** The language used for phase names and other widget text. */
enum class PhaseLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    JAPANESE("ja", "日本語");

    /** The phase name in this language, from the library's English [name]. */
    fun phaseName(name: String): String = when (this) {
        ENGLISH -> name
        JAPANESE -> JAPANESE_NAMES[name] ?: name
    }

    /** "87% lit" / "輝面率 87%". */
    fun lit(percent: Int): String = when (this) {
        ENGLISH -> "$percent% lit"
        JAPANESE -> "輝面率 $percent%"
    }

    /** "Su" / "日". */
    fun weekday(day: DayOfWeek): String = when (this) {
        ENGLISH -> day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(2)
        JAPANESE -> day.getDisplayName(TextStyle.NARROW, Locale.JAPANESE)
    }

    /** "Nov 24" / "11月24日". */
    fun shortDate(date: LocalDate): String = when (this) {
        ENGLISH -> ENGLISH_DATE.format(date)
        JAPANESE -> JAPANESE_DATE.format(date)
    }

    /** "November 2026" / "2026年11月". */
    fun monthTitle(month: YearMonth): String = when (this) {
        ENGLISH -> ENGLISH_MONTH.format(month)
        JAPANESE -> JAPANESE_MONTH.format(month)
    }

    companion object {
        fun fromCode(code: String?): PhaseLanguage = entries.firstOrNull { it.code == code } ?: ENGLISH

        // Traditional Japanese names, the same ones samlehman.github.io/tsukimoji uses.
        private val JAPANESE_NAMES = mapOf(
            "New Moon" to "新月",
            "Waxing Crescent" to "三日月",
            "First Quarter" to "上弦の月",
            "Waxing Gibbous" to "十三夜月",
            "Full Moon" to "満月",
            "Waning Gibbous" to "寝待月",
            "Last Quarter" to "下弦の月",
            "Waning Crescent" to "有明月",
        )

        private val ENGLISH_DATE = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
        private val JAPANESE_DATE = DateTimeFormatter.ofPattern("M月d日", Locale.JAPANESE)
        private val ENGLISH_MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
        private val JAPANESE_MONTH = DateTimeFormatter.ofPattern("yyyy年M月", Locale.JAPANESE)
    }
}
