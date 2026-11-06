package com.samlehman.tsukimoji.widget

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samlehman.tsukimoji.Tsukimoji
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * The app's main page: a native version of samlehman.github.io/tsukimoji, in
 * the logo's mecha-armour style. Opens from the app drawer and from widget taps.
 */
class MainActivity : ComponentActivity() {
    // Re-read on every resume, so changes made on the settings page show up.
    private var faces by mutableStateOf(false)
    private var language by mutableStateOf(PhaseLanguage.ENGLISH)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Always the light, white-and-green armour look, whatever the phone's theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            val palette = LightPalette
            MaterialTheme(colorScheme = lightColorScheme(primary = palette.green)) {
                CompositionLocalProvider(LocalPalette provides palette) {
                    MoonPage(
                        faces = faces,
                        language = language,
                        openSettings = { startActivity(Intent(this, SettingsActivity::class.java)) },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        faces = WidgetSettings.faces(this)
        language = WidgetSettings.language(this)
        // Cheap, and makes sure widgets pick up any change from an app update.
        lifecycleScope.launch { WidgetSettings.refreshAll(this@MainActivity) }
    }
}

// ---------------------------------------------------------------------------
// Palette: the CSS variables from samlehman.github.io/tsukimoji.
// ---------------------------------------------------------------------------

private data class Palette(
    val bg: Color, val grid: Color, val armour: Color, val armour2: Color, val panelLine: Color,
    val edge: Color, val chest: Color, val chest2: Color, val ink: Color, val muted: Color,
    val onChest: Color, val onChestMuted: Color, val green: Color, val greenHi: Color, val greenLo: Color,
    val dark: Boolean,
)

private val LightPalette = Palette(
    bg = Color(0xFFFFFFFF), grid = Color(0x0D262D33), armour = Color(0xFFFFFFFF), armour2 = Color(0xFFE7EBEE),
    panelLine = Color(0xFFC3CBD1), edge = Color(0xFF262D33), chest = Color(0xFF1C2227), chest2 = Color(0xFF262D33),
    ink = Color(0xFF1C2227), muted = Color(0xFF5B6770), onChest = Color(0xFFF4F6F7), onChestMuted = Color(0xFF8F9BA4),
    green = Color(0xFF16A34A), greenHi = Color(0xFF2FD277), greenLo = Color(0xFF0B5A2B), dark = false,
)

private val DarkPalette = LightPalette.copy(
    bg = Color(0xFF0E1215), grid = Color(0x0D2FD277), armour = Color(0xFF1F262B), armour2 = Color(0xFF182024),
    panelLine = Color(0xFF33404A), edge = Color(0xFF0A0D0F), chest = Color(0xFF12171A), chest2 = Color(0xFF1A2126),
    ink = Color(0xFFEEF2F4), muted = Color(0xFF93A0A9), green = Color(0xFF22C55E), dark = true,
)

private val LocalPalette = staticCompositionLocalOf { LightPalette }

private val Mono = FontFamily.Monospace

// ---------------------------------------------------------------------------
// The page
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoonPage(faces: Boolean, language: PhaseLanguage, openSettings: () -> Unit) {
    val c = LocalPalette.current
    var current by remember { mutableStateOf(ZonedDateTime.now()) }
    var picking by remember { mutableStateOf(false) }
    val phase = Tsukimoji.phase(current.toInstant(), faces)
    val index = Tsukimoji.PHASES.indexOfFirst { it.name == phase.name }

    Box(
        modifier = Modifier.fillMaxSize().background(c.bg).drawBehind {
            // The page's faint 32px grid.
            val step = 32.dp.toPx()
            var x = 0f
            while (x < size.width) { drawRect(c.grid, Offset(x, 0f), Size(1f, size.height)); x += step }
            var y = 0f
            while (y < size.height) { drawRect(c.grid, Offset(0f, y), Size(size.width, 1f)); y += step }
        },
    ) {
        Column(
            // Safe-area padding goes before the scroll, so content never slides under the status bar.
            modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Header(openSettings)
            ChestPlate(phase.emoji, phase.name, language)
            Stats(phase.illumination, phase.ageDays, current, faces, language)
            Controls(
                current = current,
                onPick = { picking = true },
                onShift = { days -> current = current.plusDays(days) },
                onNow = { current = ZonedDateTime.now() },
            )
            PhaseCycle(index, faces, language)
            MonthCalendar(current, faces, language, onSelect = { day -> current = current.with(day) })
            Footer()
        }
    }

    if (picking) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = current.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val day = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        current = current.with(day)
                    }
                    picking = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun Header(openSettings: () -> Unit) {
    val c = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.emblem), contentDescription = null, modifier = Modifier.size(72.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = c.ink)) { append("tsuki") }
                        withStyle(SpanStyle(color = c.green)) { append("MOJ") }
                        withStyle(SpanStyle(color = c.ink)) { append("i") }
                    },
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                )
                Box(Modifier.width(150.dp).height(2.dp).background(c.panelLine)) {
                    Box(Modifier.width(36.dp).height(2.dp).background(c.green))
                }
                Spacer(Modifier.height(4.dp))
                Text("MOON PHASE EMOJI FOR ANY DATE", fontFamily = Mono, fontSize = 9.sp, letterSpacing = 1.sp, color = c.muted)
            }
            Text(
                "⚙ SETTINGS",
                modifier = Modifier.align(Alignment.Top).clickable(onClick = openSettings)
                    .background(c.chest).drawBehind { drawRect(c.green, size = Size(4.dp.toPx(), size.height)) }
                    .padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                fontFamily = Mono,
                fontSize = 12.sp,
                color = c.onChest,
            )
        }
        Text(
            buildAnnotatedString {
                append("月 ")
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append("tsuki") }
                append(" “moon” + ")
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append("moji") }
                append(" · つきもじ")
            },
            color = c.muted,
            fontSize = 15.sp,
        )
    }
}

/** The white armour chest plate with the V-fin crest and today's moon. */
@Composable
private fun ChestPlate(emoji: String, name: String, language: PhaseLanguage) {
    val c = LocalPalette.current
    val other = if (language == PhaseLanguage.ENGLISH) PhaseLanguage.JAPANESE else PhaseLanguage.ENGLISH
    // A gunmetal edge round a white-to-armour-shade panel, like the other plates.
    Box(modifier = Modifier.fillMaxWidth().clip(CutCornerShape(28.dp)).background(c.edge).padding(2.dp)) {
        Box(
            modifier = Modifier.fillMaxWidth().clip(CutCornerShape(27.dp))
                .background(Brush.verticalGradient(listOf(c.armour, c.armour2)))
                .drawBehind {
                    // V-fin crest, centred on the top edge.
                    val w = 140.dp.toPx()
                    val h = 26.dp.toPx()
                    val left = (size.width - w) / 2
                    val fin = Path().apply {
                        moveTo(left, 0f)
                        lineTo(left + w * 0.18f, 0f)
                        lineTo(left + w * 0.5f, h * 0.7f)
                        lineTo(left + w * 0.82f, 0f)
                        lineTo(left + w, 0f)
                        lineTo(left + w * 0.5f, h)
                        close()
                    }
                    drawPath(fin, Brush.linearGradient(listOf(c.greenHi, c.green)))
                }
                .padding(top = 36.dp, bottom = 28.dp, start = 20.dp, end = 20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(emoji, fontSize = 120.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    language.phaseName(name).uppercase(),
                    style = TextStyle(
                        color = c.ink,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center,
                        shadow = Shadow(c.greenHi, Offset(4f, 4f), 0f),
                    ),
                )
                Text(other.phaseName(name), color = c.green, fontSize = 18.sp, letterSpacing = 3.sp)
            }
            Text(
                "MOON PHASE MONITOR",
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp).offset(y = 16.dp),
                fontFamily = Mono,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
                color = c.muted,
            )
        }
    }
}

/** A white armour plate: gunmetal edge, clipped corners, green trim along the top. */
@Composable
private fun Plate(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalPalette.current
    val cut = 18.dp
    Box(modifier = modifier.fillMaxWidth().clip(CutCornerShape(cut)).background(c.edge).padding(2.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(CutCornerShape(cut - 1.dp))
                .background(Brush.linearGradient(listOf(c.armour, c.armour, c.armour2)))
                .drawBehind {
                    val inset = (cut + 8.dp).toPx()
                    drawRect(c.green, Offset(inset, 6.dp.toPx()), Size(size.width - inset * 2, 3.dp.toPx()))
                }
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
            content = content,
        )
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), fontFamily = Mono, fontSize = 11.sp, letterSpacing = 1.5.sp, color = LocalPalette.current.muted)
}

@Composable
private fun BigValue(value: String, unit: String) {
    val c = LocalPalette.current
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = c.ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)) { append(value) }
            withStyle(SpanStyle(color = c.muted, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)) { append(" $unit") }
        },
    )
}

@Composable
private fun Stats(illumination: Double, ageDays: Double, current: ZonedDateTime, faces: Boolean, language: PhaseLanguage) {
    val c = LocalPalette.current
    val today = current.toLocalDate()
    Plate {
        Label("Illumination")
        BigValue("${(illumination * 100).roundToInt()}", "%")
        Spacer(Modifier.height(10.dp))
        Gauge(lit = (illumination * 20).roundToInt())
        Spacer(Modifier.height(16.dp))
        Label("Lunar age")
        BigValue(String.format(java.util.Locale.ROOT, "%.1f", ageDays), "/ 29.53 days")
        Spacer(Modifier.height(16.dp))
        Row {
            NextEvent("Next ${pick(4, faces)} full", nextEvent("Full Moon", today), language, Modifier.weight(1f))
            NextEvent("Next ${pick(0, faces)} new", nextEvent("New Moon", today), language, Modifier.weight(1f))
        }
    }
}

private fun pick(index: Int, faces: Boolean): String =
    (if (faces) Tsukimoji.FACES[index] else null) ?: Tsukimoji.PHASES[index].emoji

/** The next day the calendar marks as [phaseName], after [from]. */
private fun nextEvent(phaseName: String, from: LocalDate): LocalDate? =
    Tsukimoji.calendar(from.plusDays(1), from.plusDays(32)).firstOrNull { it.eventTime != null && it.name == phaseName }?.date

@Composable
private fun NextEvent(label: String, date: LocalDate?, language: PhaseLanguage, modifier: Modifier) {
    val c = LocalPalette.current
    Column(modifier) {
        Label(label)
        Text(
            date?.let { if (language == PhaseLanguage.ENGLISH) FULL_DATE.format(it) else language.shortDate(it) } ?: "—",
            color = c.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
        )
    }
}

private val FULL_DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH)

/** 20 skewed bars, lit from the left. */
@Composable
private fun Gauge(lit: Int) {
    val c = LocalPalette.current
    Canvas(Modifier.fillMaxWidth().height(14.dp)) {
        val gap = 3.dp.toPx()
        val skew = size.height * 0.36f
        val w = (size.width - gap * 19 - skew) / 20
        for (i in 0 until 20) {
            val x = i * (w + gap)
            val bar = Path().apply {
                moveTo(x + skew, 0f); lineTo(x + skew + w, 0f); lineTo(x + w, size.height); lineTo(x, size.height); close()
            }
            if (i < lit) drawPath(bar, Brush.verticalGradient(listOf(c.greenHi, c.green)))
            else drawPath(bar, c.panelLine)
        }
    }
}

/** A parallelogram, like the page's buttons. */
private val SlantShape = GenericShape { size, _ ->
    val s = 10f * 2.6f
    moveTo(s, 0f); lineTo(size.width, 0f); lineTo(size.width - s, size.height); lineTo(0f, size.height); close()
}

@Composable
private fun SlantButton(text: String, primary: Boolean = false, onClick: () -> Unit) {
    val c = LocalPalette.current
    Text(
        text.uppercase(),
        modifier = Modifier.clip(SlantShape).background(if (primary) c.green else c.chest2)
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
        color = if (primary) Color.White else c.onChest,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 1.sp,
    )
}

private val DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm", java.util.Locale.ROOT)

@Composable
private fun Controls(current: ZonedDateTime, onPick: () -> Unit, onShift: (Long) -> Unit, onNow: () -> Unit) {
    val c = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label("Target date")
        Text(
            DATE_TIME.format(current),
            modifier = Modifier.fillMaxWidth().background(c.armour).drawBehind {
                val stroke = 2.dp.toPx()
                drawRect(c.edge, size = Size(size.width, stroke))
                drawRect(c.edge, Offset(0f, size.height - stroke), Size(size.width, stroke))
                drawRect(c.edge, size = Size(stroke, size.height))
                drawRect(c.edge, Offset(size.width - stroke, 0f), Size(stroke, size.height))
            }.clickable(onClick = onPick).padding(horizontal = 12.dp, vertical = 10.dp),
            fontFamily = Mono,
            fontSize = 16.sp,
            color = c.ink,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SlantButton("−1 day") { onShift(-1) }
            SlantButton("+1 day") { onShift(1) }
            Spacer(Modifier.weight(1f))
            SlantButton("Now", primary = true, onClick = onNow)
        }
    }
}

@Composable
private fun PhaseCycle(current: Int, faces: Boolean, language: PhaseLanguage) {
    Plate {
        Label("Phase cycle")
        Spacer(Modifier.height(10.dp))
        for (row in 0 until 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in row * 4 until row * 4 + 4) {
                    CycleCell(pick(i, faces), language.phaseName(Tsukimoji.PHASES[i].name), i == current)
                }
            }
            if (row == 0) Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun RowScope.CycleCell(emoji: String, name: String, on: Boolean) {
    val c = LocalPalette.current
    Column(
        modifier = Modifier.weight(1f).background(if (on) c.panelLine else c.armour2).drawBehind {
            val h = 3.dp.toPx()
            drawRect(if (on) c.green else c.panelLine, Offset(0f, size.height - h), Size(size.width, h))
        }.padding(top = 10.dp, bottom = 10.dp, start = 2.dp, end = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 28.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            name,
            color = if (on) c.green else c.muted,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

/** A month of moons, Sunday first, with the month's exact principal phases listed below. */
@Composable
private fun MonthCalendar(
    current: ZonedDateTime,
    faces: Boolean,
    language: PhaseLanguage,
    onSelect: (LocalDate) -> Unit,
) {
    val c = LocalPalette.current
    val selected = current.toLocalDate()
    // Follows the target date's month, until the arrows move it.
    var month by remember(YearMonth.from(selected)) { mutableStateOf(YearMonth.from(selected)) }
    val days = Tsukimoji.calendar(month.atDay(1), month.atEndOfMonth(), faces)
    val offset = month.atDay(1).dayOfWeek.value % 7 // Sunday = 0
    val zone = ZoneId.systemDefault()

    Plate {
        Label("Moon calendar")
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SlantButton("‹") { month = month.minusMonths(1) }
            Text(
                language.monthTitle(month),
                modifier = Modifier.weight(1f),
                color = c.ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            SlantButton("›") { month = month.plusMonths(1) }
        }
        Spacer(Modifier.height(12.dp))
        Row {
            for (i in 0 until 7) {
                Text(
                    language.weekday(DayOfWeek.SUNDAY.plus(i.toLong())),
                    modifier = Modifier.weight(1f),
                    color = c.muted,
                    fontFamily = Mono,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val cells = List(offset) { null } + days
        for (week in cells.chunked(7)) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (i in 0 until 7) {
                    val day = week.getOrNull(i)
                    if (day == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val on = day.date == selected
                        val event = day.eventTime != null
                        Column(
                            modifier = Modifier.weight(1f).padding(vertical = 2.dp)
                                .background(if (on) c.panelLine else Color.Transparent)
                                .drawBehind {
                                    if (on || event) {
                                        val h = 2.dp.toPx()
                                        drawRect(c.green, Offset(0f, size.height - h), Size(size.width, h))
                                    }
                                }
                                .clickable { onSelect(day.date) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                day.date.dayOfMonth.toString(),
                                color = if (on || event) c.green else c.muted,
                                fontSize = 11.sp,
                                fontWeight = if (on || event) FontWeight.Bold else FontWeight.Normal,
                            )
                            Text(day.emoji, fontSize = 22.sp)
                        }
                    }
                }
            }
        }
        val events = days.filter { it.eventTime != null }
        if (events.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            for (day in events) {
                val time = day.eventTime!!.atZone(zone)
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(day.emoji, fontSize = 18.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(language.phaseName(day.name), modifier = Modifier.weight(1f), color = c.ink, fontSize = 15.sp)
                    Text(
                        "${language.shortDate(time.toLocalDate())} ${EVENT_TIME.format(time)}",
                        color = c.muted,
                        fontFamily = Mono,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

private val EVENT_TIME = DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.ROOT)

@Composable
private fun Footer() {
    val c = LocalPalette.current
    val uri = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Mean synodic month (29.530588853 days) from the new moon of 2000-01-06 18:14 UTC. Northern Hemisphere view.",
            color = c.muted, fontSize = 13.sp,
        )
        Text(
            "github.com/samlehman/tsukimoji · MIT",
            modifier = Modifier.clickable { uri.openUri("https://github.com/samlehman/tsukimoji") },
            color = c.green, fontSize = 13.sp, textDecoration = TextDecoration.Underline,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The badge is black on white; clip off its corners, and invert it in dark mode.
            Image(
                painterResource(R.drawable.made_in_baltimore),
                contentDescription = "Made in Baltimore",
                modifier = Modifier.size(72.dp).clip(CircleShape),
                colorFilter = if (c.dark) ColorFilter.colorMatrix(INVERT) else null,
            )
            Spacer(Modifier.width(16.dp))
            Text(
                "☕ Buy me a coffee · こーひーをおごって",
                modifier = Modifier.clickable { uri.openUri("https://paypal.me/samlehman") },
                color = c.green, fontSize = 14.sp, textDecoration = TextDecoration.Underline,
            )
        }
    }
}

private val INVERT = ColorMatrix(
    floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f,
    ),
)
