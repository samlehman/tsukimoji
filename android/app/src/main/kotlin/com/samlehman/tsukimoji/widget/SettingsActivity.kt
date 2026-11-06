package com.samlehman.tsukimoji.widget

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samlehman.tsukimoji.Tsukimoji
import kotlinx.coroutines.launch
import java.time.Instant

/** The settings page, opened from the main page's SETTINGS button. */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Always light, like the main page.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF16A34A))) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
                    SettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var faces by remember { mutableStateOf(WidgetSettings.faces(context)) }
    var language by remember { mutableStateOf(WidgetSettings.language(context)) }
    val today = Tsukimoji.phase(Instant.now(), faces)

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("tsukiMOJi", style = MaterialTheme.typography.headlineMedium)
        Text(today.emoji, fontSize = 96.sp)
        Text(language.phaseName(today.name), style = MaterialTheme.typography.titleMedium)

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Moon faces", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Show 🌚 for the new moon and 🌝 for the full moon",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Switch(
                checked = faces,
                onCheckedChange = { checked ->
                    faces = checked
                    scope.launch { WidgetSettings.setFaces(context, checked) }
                },
            )
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Language", style = MaterialTheme.typography.titleMedium)
            Text("For phase names and other widget text", style = MaterialTheme.typography.bodyMedium)
            val options = PhaseLanguage.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { i, option ->
                    SegmentedButton(
                        selected = language == option,
                        onClick = {
                            language = option
                            scope.launch { WidgetSettings.setLanguage(context, option) }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = options.size),
                    ) { Text(option.label) }
                }
            }
        }

        Text(
            "To add a widget, long-press your home screen, then choose Widgets → tsukiMOJi.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
