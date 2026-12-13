package app.houdbaar.data

import androidx.room.withTransaction
import app.houdbaar.domain.Amounts
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Result of looking up a scanned barcode. */
data class BarcodeLookup(
    val barcode: String,
    val name: String,
    val content: String,
    val emoji: String,
    val imageUri: String?,
    val emergencyGroup: String?,
    val amountPerUnit: Double,
    val location: String?,
    val fromMemory: Boolean,
)

class Repository(private val db: AppDatabase) {
    private val dao = db.dao()

    val pantries: Flow<List<Pantry>> = dao.pantries()
    val history: Flow<List<HistoryEntry>> = dao.history()

    fun items(pantryId: Long): Flow<List<Item>> = dao.items(pantryId)
    fun itemFlow(id: Long): Flow<Item?> = dao.itemFlow(id)
    suspend fun item(id: Long): Item? = dao.item(id)

    /** Makes sure at least one stock exists; returns the id that should be selected. */
    suspend fun ensureDefaultPantry(defaultName: String, preferredId: Long): Long {
        val all = dao.pantriesNow()
        if (all.isEmpty()) return dao.insertPantry(Pantry(name = defaultName))
        return all.firstOrNull { it.id == preferredId }?.id ?: all.first().id
    }

    suspend fun addPantry(name: String): Long = dao.insertPantry(Pantry(name = name))
    suspend fun renamePantry(p: Pantry, name: String) = dao.updatePantry(p.copy(name = name))
    suspend fun deletePantry(p: Pantry) = db.withTransaction {
        dao.deleteItemsOfPantry(p.id)
        dao.deletePantryRow(p.id)
    }

    suspend fun save(item: Item): Long {
        val id = if (item.id == 0L) dao.insertItem(item) else item.id.also { dao.updateItem(item) }
        item.barcode?.takeIf { it.isNotBlank() }?.let { code ->
            dao.rememberBarcode(
                BarcodeMemory(code, item.name, item.content, item.emoji, item.imageUri, item.emergencyGroup, item.amountPerUnit, item.location)
            )
        }
        return id
    }

    suspend fun delete(item: Item) = dao.deleteItem(item)

    /** Books off [count] pieces as used or thrown away. Removes the product when none are left. */
    suspend fun consume(item: Item, count: Int, discarded: Boolean) {
        val n = count.coerceIn(1, item.quantity)
        dao.insertHistory(
            HistoryEntry(
                pantryId = item.pantryId, name = item.name, emoji = item.emoji, quantity = n,
                action = if (discarded) "discarded" else "used",
            )
        )
        if (n >= item.quantity) dao.deleteItem(item) else dao.updateItem(item.copy(quantity = item.quantity - n))
    }

    suspend fun lookupBarcode(code: String): BarcodeLookup? {
        dao.barcode(code)?.let { m ->
            return BarcodeLookup(code, m.name, m.content, m.emoji, m.imageUri, m.emergencyGroup, m.amountPerUnit, m.location, fromMemory = true)
        }
        val p = OpenFoodFacts.lookup(code) ?: return null
        val group = Catalog.groupFromCategories(p.categories)
        return BarcodeLookup(
            barcode = code,
            name = p.name,
            content = p.content,
            emoji = Catalog.guessEmoji(p.name),
            imageUri = p.imageUrl,
            emergencyGroup = group?.name,
            amountPerUnit = if (group != null) Amounts.parse(p.content) ?: 0.0 else 0.0,
            location = null,
            fromMemory = false,
        )
    }

    suspend fun dueForReminder(today: LocalDate, leadDays: Int): List<Item> =
        dao.dueForReminder(today.toEpochDay(), today.toEpochDay() + leadDays)

    suspend fun markNotified(ids: List<Long>) = dao.markNotified(ids)
    suspend fun pantriesNow() = dao.pantriesNow()

    // ---- Backup as JSON -------------------------------------------------------------------

    suspend fun exportJson(): String {
        val root = JSONObject()
        root.put("app", "houdbaar")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("pantries", JSONArray().apply {
            dao.pantriesNow().forEach { put(JSONObject().put("id", it.id).put("name", it.name)) }
        })
        root.put("items", JSONArray().apply {
            dao.allItemsNow().forEach { i ->
                put(
                    JSONObject()
                        .put("pantryId", i.pantryId)
                        .put("name", i.name)
                        .put("barcode", i.barcode ?: JSONObject.NULL)
                        .put("content", i.content)
                        .put("quantity", i.quantity)
                        .put("location", i.location)
                        .put("expiry", i.expiry.toString())
                        .put("imageUri", i.imageUri?.takeIf { it.startsWith("http") } ?: JSONObject.NULL)
                        .put("emoji", i.emoji)
                        .put("emergencyGroup", i.emergencyGroup ?: JSONObject.NULL)
                        .put("amountPerUnit", i.amountPerUnit)
                )
            }
        })
        root.put("history", JSONArray().apply {
            dao.historyNow().forEach { h ->
                put(
                    JSONObject().put("pantryId", h.pantryId).put("name", h.name).put("emoji", h.emoji)
                        .put("quantity", h.quantity).put("action", h.action).put("atMillis", h.atMillis)
                )
            }
        })
        return root.toString(2)
    }

    /** Adds everything from a backup next to the existing data. Returns the number of products imported. */
    suspend fun importJson(text: String): Int {
        val root = JSONObject(text)
        require(root.optString("app") == "houdbaar") { "Not a Houdbaar backup" }
        val idMap = mutableMapOf<Long, Long>()
        val existing = dao.pantriesNow()
        val pantries = root.optJSONArray("pantries") ?: JSONArray()
        for (k in 0 until pantries.length()) {
            val p = pantries.getJSONObject(k)
            val name = p.getString("name")
            val target = existing.firstOrNull { it.name == name }?.id ?: dao.insertPantry(Pantry(name = name))
            idMap[p.getLong("id")] = target
        }
        val fallback = existing.firstOrNull()?.id ?: idMap.values.firstOrNull() ?: dao.insertPantry(Pantry(name = "Home"))
        fun JSONObject.optStringOrNull(key: String) = if (isNull(key)) null else optString(key).ifBlank { null }

        val items = root.optJSONArray("items") ?: JSONArray()
        for (k in 0 until items.length()) {
            val o = items.getJSONObject(k)
            dao.insertItem(
                Item(
                    pantryId = idMap[o.optLong("pantryId")] ?: fallback,
                    name = o.getString("name"),
                    barcode = o.optStringOrNull("barcode"),
                    content = o.optString("content"),
                    quantity = o.optInt("quantity", 1),
                    location = o.optString("location"),
                    expiryEpochDay = LocalDate.parse(o.getString("expiry")).toEpochDay(),
                    imageUri = o.optStringOrNull("imageUri"),
                    emoji = o.optString("emoji", "🥫"),
                    emergencyGroup = o.optStringOrNull("emergencyGroup"),
                    amountPerUnit = o.optDouble("amountPerUnit", 0.0),
                )
            )
        }
        val history = root.optJSONArray("history") ?: JSONArray()
        for (k in 0 until history.length()) {
            val h = history.getJSONObject(k)
            dao.insertHistory(
                HistoryEntry(
                    pantryId = idMap[h.optLong("pantryId")] ?: fallback,
                    name = h.getString("name"), emoji = h.optString("emoji", "🥫"),
                    quantity = h.optInt("quantity", 1), action = h.optString("action", "used"),
                    atMillis = h.optLong("atMillis", System.currentTimeMillis()),
                )
            )
        }
        return items.length()
    }
}
