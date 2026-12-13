package app.houdbaar.data

import android.content.Context
import app.houdbaar.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Settings(
    /** How many days before the expiry date you get a reminder (0 = on the day itself). */
    val leadDays: Int = 3,
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0,
    val people: Int = 2,
    val emergencyDays: Int = 3,
    val currentPantryId: Long = 0,
    val locations: List<String> = emptyList(),
    val showEmergency: Boolean = true,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val defaultLocations = context.resources.getStringArray(R.array.default_locations).toList()

    private val state = MutableStateFlow(load())
    val flow: StateFlow<Settings> = state.asStateFlow()
    val current: Settings get() = state.value

    private fun load() = Settings(
        leadDays = prefs.getInt("leadDays", 3),
        notifyHour = prefs.getInt("notifyHour", 9),
        notifyMinute = prefs.getInt("notifyMinute", 0),
        people = prefs.getInt("people", 2),
        emergencyDays = prefs.getInt("emergencyDays", 3),
        currentPantryId = prefs.getLong("currentPantryId", 0),
        locations = prefs.getString("locations", null)
            ?.split('\n')?.filter { it.isNotBlank() }
            ?: defaultLocations,
        showEmergency = prefs.getBoolean("showEmergency", true),
    )

    @Synchronized
    fun update(change: (Settings) -> Settings) {
        val s = change(state.value)
        prefs.edit()
            .putInt("leadDays", s.leadDays)
            .putInt("notifyHour", s.notifyHour)
            .putInt("notifyMinute", s.notifyMinute)
            .putInt("people", s.people)
            .putInt("emergencyDays", s.emergencyDays)
            .putLong("currentPantryId", s.currentPantryId)
            .putString("locations", s.locations.joinToString("\n"))
            .putBoolean("showEmergency", s.showEmergency)
            .apply()
        state.value = s
    }
}
