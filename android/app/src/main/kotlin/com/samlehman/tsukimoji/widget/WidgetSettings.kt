package com.samlehman.tsukimoji.widget

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll

/** Settings shared by the settings page and every widget. */
object WidgetSettings {
    private const val PREFS = "tsukimoji"
    private const val FACES = "faces"
    private const val LANGUAGE = "language"

    // Each widget keeps its own copy of the settings in its Glance state.
    val FACES_KEY = booleanPreferencesKey(FACES)
    val LANGUAGE_KEY = stringPreferencesKey(LANGUAGE)

    private val widgets: List<GlanceAppWidget>
        get() = listOf(MoonWidget(), MoonDetailsWidget(), MoonCalendarWidget())

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Whether to use 🌚 and 🌝 for new and full moons. Off by default. */
    fun faces(context: Context): Boolean = prefs(context).getBoolean(FACES, false)

    /** The language for phase names and widget text. English by default. */
    fun language(context: Context): PhaseLanguage = PhaseLanguage.fromCode(prefs(context).getString(LANGUAGE, null))

    suspend fun setFaces(context: Context, faces: Boolean) {
        prefs(context).edit().putBoolean(FACES, faces).apply()
        refreshWidgets(context) { it[FACES_KEY] = faces }
    }

    suspend fun setLanguage(context: Context, language: PhaseLanguage) {
        prefs(context).edit().putString(LANGUAGE, language.code).apply()
        refreshWidgets(context) { it[LANGUAGE_KEY] = language.code }
    }

    /** Redraws every tsukiMOJi widget, e.g. after an app update changed what they do. */
    suspend fun refreshAll(context: Context) {
        for (widget in widgets) widget.updateAll(context)
    }

    /** Copies a changed setting into every tsukiMOJi widget and redraws it. */
    private suspend fun refreshWidgets(context: Context, change: (MutablePreferences) -> Unit) {
        val manager = GlanceAppWidgetManager(context)
        for (widget in widgets) {
            for (id in manager.getGlanceIds(widget.javaClass)) {
                updateAppWidgetState(context, id) { change(it) }
                widget.update(context, id)
            }
        }
    }
}
