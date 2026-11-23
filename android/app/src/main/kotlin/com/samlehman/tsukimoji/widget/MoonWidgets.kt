package com.samlehman.tsukimoji.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.samlehman.tsukimoji.Tsukimoji
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.min
import kotlin.math.roundToInt

// Size breakpoints for 1x1, 2x2 and 3x3. Launchers vary, so these are
// "at least this big" thresholds rather than exact cell sizes.
private val SMALL = DpSize(40.dp, 40.dp)
private val MEDIUM = DpSize(110.dp, 110.dp)
private val LARGE = DpSize(180.dp, 180.dp)

private fun DpSize.fits(size: DpSize) = width >= size.width && height >= size.height

/**
 * The logo's green-and-white armour palette, matching the app and
 * samlehman.github.io/tsukimoji. The plates stay white in dark mode too.
 */
private object Armour {
    private fun fixed(color: Long): ColorProvider = ColorProvider(day = Color(color), night = Color(color))

    val edge = fixed(0xFF262D33)
    val plate = fixed(0xFFFFFFFF)
    val panelLine = fixed(0xFFC3CBD1)
    val ink = fixed(0xFF1C2227)
    val muted = fixed(0xFF5B6770)
    val green = fixed(0xFF16A34A)
    val greenHi = fixed(0xFF2FD277)
    val greenTint = fixed(0xFFDCF5E5)
    val clear = fixed(0x00000000)
}

/** The face-emoji setting: this widget's own copy, or the saved one for new widgets. */
@Composable
private fun facesSetting(): Boolean =
    currentState(WidgetSettings.FACES_KEY) ?: WidgetSettings.faces(LocalContext.current)

/** The language setting: this widget's own copy, or the saved one for new widgets. */
@Composable
private fun languageSetting(): PhaseLanguage =
    currentState(WidgetSettings.LANGUAGE_KEY)?.let { PhaseLanguage.fromCode(it) }
        ?: WidgetSettings.language(LocalContext.current)

/** Emoji size that fills [fraction] of the widget's shorter side. */
@Composable
private fun emojiSize(fraction: Float) = LocalSize.current.let { (min(it.width.value, it.height.value) * fraction).sp }

private val openApp = GlanceModifier.clickable(actionStartActivity<MainActivity>())

/** A solid bar, for trim lines and gauge segments. */
@Composable
private fun Bar(color: ColorProvider, modifier: GlanceModifier = GlanceModifier, height: Int = 3) {
    Box(modifier = modifier.fillMaxWidth().height(height.dp).background(color)) {}
}

/**
 * An armour plate: a gunmetal edge round a white panel (dark armour at night),
 * with a green trim bar along the top. Widgets can't cut corners like the
 * app's plates, so they get small rounded ones.
 */
@Composable
private fun Plate(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = openApp.fillMaxSize().appWidgetBackground()
            .background(Armour.edge).cornerRadius(12.dp).padding(2.dp),
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize().background(Armour.plate).cornerRadius(10.dp)
                .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Bar(Armour.green, GlanceModifier.padding(horizontal = 12.dp))
            Column(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

@Composable
private fun Label(
    text: String,
    size: Int = 14,
    bold: Boolean = false,
    color: ColorProvider = Armour.ink,
    mono: Boolean = false,
) {
    Text(
        text,
        style = TextStyle(
            color = color,
            fontSize = size.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontFamily = if (mono) FontFamily.Monospace else null,
            textAlign = TextAlign.Center,
        ),
    )
}

@Composable
private fun Emoji(emoji: String, size: androidx.compose.ui.unit.TextUnit) {
    Text(emoji, style = TextStyle(fontSize = size, textAlign = TextAlign.Center))
}

// ---------------------------------------------------------------------------
// Moon: just today's emoji, as big as the widget allows. (Socket and VFin are
// shared with the other widgets.)
// ---------------------------------------------------------------------------

/** The emblem's octagonal gunmetal socket with [emoji] in it, [size] across. */
@Composable
private fun Socket(emoji: String, size: Float) {
    Box(modifier = GlanceModifier.size(size.dp), contentAlignment = Alignment.Center) {
        Image(
            ImageProvider(R.drawable.widget_socket),
            contentDescription = null,
            modifier = GlanceModifier.size(size.dp),
            contentScale = ContentScale.FillBounds,
        )
        Emoji(emoji, (size * 0.56f).sp)
    }
}

/** The V-fin crest, centred along the top of a plate. */
@Composable
private fun VFin(width: Float) {
    Image(
        ImageProvider(R.drawable.widget_vfin),
        contentDescription = null,
        modifier = GlanceModifier.size(width.dp, (width * 26 / 140).dp),
        contentScale = ContentScale.FillBounds,
    )
}

class MoonWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    // Just the emoji, with no background, filling the space.
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            Box(modifier = openApp.fillMaxSize(), contentAlignment = Alignment.Center) {
                Emoji(localPhase(faces = facesSetting()).emoji, emojiSize(0.7f))
            }
        }
    }
}

class MoonWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MoonWidget()
}

// ---------------------------------------------------------------------------
// Moon details: 1x1 emoji; 2x2 adds the name; 3x3 adds an illumination gauge
// and the next full and new moons.
// ---------------------------------------------------------------------------

class MoonDetailsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { MoonDetails() }
    }
}

class MoonDetailsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MoonDetailsWidget()
}

/** Date of the next day the calendar marks as [phaseName], from today on. */
private fun nextEvent(phaseName: String, today: LocalDate): LocalDate? =
    Tsukimoji.calendar(today, today.plusDays(31)).firstOrNull { it.eventTime != null && it.name == phaseName }?.date

/** 10 segments, lit green from the left, like the app's 20-bar gauge. */
@Composable
private fun Gauge(illumination: Double) {
    val lit = (illumination * 10).roundToInt()
    Row(modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        for (i in 0 until 10) {
            Bar(if (i < lit) Armour.green else Armour.panelLine, GlanceModifier.defaultWeight().padding(horizontal = 1.dp), height = 6)
        }
    }
}

@Composable
private fun MoonDetails() {
    val faces = facesSetting()
    val language = languageSetting()
    val phase = localPhase(faces = faces)
    val name = language.phaseName(phase.name).uppercase()
    val size = LocalSize.current
    Plate {
        when {
            size.fits(LARGE) -> {
                Socket(phase.emoji, min(size.width.value, size.height.value) * 0.3f)
                Label(name, size = 14, bold = true)
                Spacer(GlanceModifier.height(4.dp))
                Gauge(phase.illumination)
                Label(language.lit((phase.illumination * 100).roundToInt()), size = 11, color = Armour.muted, mono = true)
                Spacer(GlanceModifier.height(4.dp))
                val today = LocalDate.now()
                val full = if (faces) Tsukimoji.FACES.getValue(4) else Tsukimoji.PHASES[4].emoji
                val new = if (faces) Tsukimoji.FACES.getValue(0) else Tsukimoji.PHASES[0].emoji
                nextEvent("Full Moon", today)?.let { Label("$full ${language.shortDate(it)}", size = 13, bold = true) }
                nextEvent("New Moon", today)?.let { Label("$new ${language.shortDate(it)}", size = 13, bold = true) }
            }
            size.fits(MEDIUM) -> {
                Socket(phase.emoji, min(size.width.value, size.height.value) * 0.5f)
                Label(name, size = 12, bold = true)
            }
            else -> Emoji(phase.emoji, emojiSize(0.55f))
        }
    }
}

// ---------------------------------------------------------------------------
// Moon calendar: like Moon details at 1x1 and 2x2; 3x3 shows the whole month.
// ---------------------------------------------------------------------------

class MoonCalendarWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { MoonCalendar() }
    }
}

class MoonCalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MoonCalendarWidget()
}

@Composable
private fun MoonCalendar() {
    val faces = facesSetting()
    val language = languageSetting()
    val phase = localPhase(faces = faces)
    val size = LocalSize.current
    if (!size.fits(LARGE)) {
        MoonDetails()
        return
    }
    // The whole month, Sunday first like the text calendar. Glance allows at
    // most 10 children per row or column, so it's built as one row per week.
    val today = LocalDate.now()
    val month = YearMonth.from(today)
    val days = Tsukimoji.calendar(month.atDay(1), month.atEndOfMonth(), faces)
    val offset = month.atDay(1).dayOfWeek.value % 7 // Sunday = 0
    val weeks = (List(offset) { null } + days).chunked(7)
    // Fit 7 columns across, and the title, header and up to 6 weeks down.
    val cell = min((size.width.value - 20) / 7, (size.height.value - 56) / weeks.size)
    val emojiSp = (cell * 0.6f).sp
    Plate {
        Label("${phase.emoji} ${language.monthTitle(month)}", size = 13, bold = true)
        Spacer(GlanceModifier.height(2.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                Column(modifier = GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(language.weekday(DayOfWeek.SUNDAY.plus(i.toLong())).uppercase(), size = 8, color = Armour.muted, mono = true)
                }
            }
        }
        // Each week takes an equal share of the height, so the month fills the widget.
        for (week in weeks) {
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until 7) {
                    val day = week.getOrNull(i)
                    // Today gets a light grey armour panel. New, full and
                    // quarter moon days get a pale green one and a green underline.
                    val event = day?.eventTime != null
                    val cellModifier = GlanceModifier.defaultWeight().let {
                        when {
                            day?.date == today -> it.background(Armour.panelLine).cornerRadius(5.dp)
                            event -> it.background(Armour.greenTint).cornerRadius(5.dp)
                            else -> it
                        }
                    }
                    Column(
                        modifier = cellModifier.padding(top = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Emoji(day?.emoji ?: "", emojiSp)
                        // Every cell keeps the underline's space so the moons line up.
                        Bar(if (event) Armour.green else Armour.clear, GlanceModifier.padding(horizontal = 4.dp), height = 2)
                    }
                }
            }
        }
    }
}
