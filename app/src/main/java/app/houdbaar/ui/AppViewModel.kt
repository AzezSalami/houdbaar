package app.houdbaar.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.houdbaar.HoudbaarApp
import app.houdbaar.R
import app.houdbaar.data.BarcodeLookup
import app.houdbaar.data.HistoryEntry
import app.houdbaar.data.Item
import app.houdbaar.data.Pantry
import app.houdbaar.data.Settings
import app.houdbaar.reminders.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val houdbaar = app as HoudbaarApp
    private val repo = houdbaar.repository
    private val settingsStore = houdbaar.settings

    val settings: StateFlow<Settings> = settingsStore.flow

    val pantries: StateFlow<List<Pantry>> = repo.pantries
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentPantry: StateFlow<Pantry?> = combine(pantries, settings) { list, s ->
        list.firstOrNull { it.id == s.currentPantryId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Products of the open stock, sorted by expiry date (soonest first). */
    val items: StateFlow<List<Item>> = settings.map { it.currentPantryId }
        .distinctUntilChanged()
        .flatMapLatest { repo.items(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val history: StateFlow<List<HistoryEntry>> = repo.history
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            val id = repo.ensureDefaultPantry(app.getString(R.string.default_pantry), settings.value.currentPantryId)
            if (id != settings.value.currentPantryId) settingsStore.update { it.copy(currentPantryId = id) }
        }
    }

    fun itemFlow(id: Long): Flow<Item?> = repo.itemFlow(id)
    suspend fun item(id: Long): Item? = repo.item(id)

    // ---- Stocks ----
    fun selectPantry(id: Long) = settingsStore.update { it.copy(currentPantryId = id) }

    fun addPantry(name: String) = viewModelScope.launch {
        val id = repo.addPantry(name.trim())
        selectPantry(id)
    }

    fun renamePantry(p: Pantry, name: String) = viewModelScope.launch { repo.renamePantry(p, name.trim()) }

    fun deletePantry(p: Pantry) = viewModelScope.launch {
        if (pantries.value.size <= 1) return@launch
        repo.deletePantry(p)
        if (settings.value.currentPantryId == p.id) {
            pantries.value.firstOrNull { it.id != p.id }?.let { selectPantry(it.id) }
        }
    }

    // ---- Products ----
    fun save(item: Item, original: Item?) = viewModelScope.launch {
        val pantryId = if (item.pantryId == 0L) currentPantry.value?.id ?: settings.value.currentPantryId else item.pantryId
        val expiryChanged = original == null || original.expiryEpochDay != item.expiryEpochDay
        repo.save(item.copy(pantryId = pantryId, notified = if (expiryChanged) false else item.notified))
    }

    fun consume(item: Item, count: Int, discarded: Boolean) = viewModelScope.launch { repo.consume(item, count, discarded) }
    fun delete(item: Item) = viewModelScope.launch { repo.delete(item) }

    suspend fun lookupBarcode(code: String): BarcodeLookup? = repo.lookupBarcode(code)

    /** Copies a picked photo into app storage so it stays available. */
    suspend fun importPhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = getApplication<Application>()
            val dir = File(ctx.filesDir, "photos").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.jpg")
            ctx.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
            Uri.fromFile(file).toString()
        }.getOrNull()
    }

    // ---- Settings ----
    fun updateSettings(change: (Settings) -> Settings) {
        val before = settings.value
        settingsStore.update(change)
        val after = settings.value
        if (before.notifyHour != after.notifyHour || before.notifyMinute != after.notifyMinute) {
            ReminderScheduler.schedule(getApplication(), after)
        }
    }

    // ---- Backup ----
    suspend fun exportTo(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val json = repo.exportJson()
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
        }.isSuccess
    }

    /** Returns the number of imported products, or null on failure. */
    suspend fun importFrom(uri: Uri): Int? = withContext(Dispatchers.IO) {
        runCatching {
            val text = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            repo.importJson(text)
        }.getOrNull()
    }
}
