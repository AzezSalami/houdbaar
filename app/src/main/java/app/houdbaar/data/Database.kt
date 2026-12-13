package app.houdbaar.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HoudbaarDao {
    @Query("SELECT * FROM pantries ORDER BY id")
    fun pantries(): Flow<List<Pantry>>

    @Query("SELECT * FROM pantries ORDER BY id")
    suspend fun pantriesNow(): List<Pantry>

    @Insert
    suspend fun insertPantry(p: Pantry): Long

    @Update
    suspend fun updatePantry(p: Pantry)

    @Query("DELETE FROM pantries WHERE id = :id")
    suspend fun deletePantryRow(id: Long)

    @Query("DELETE FROM items WHERE pantryId = :id")
    suspend fun deleteItemsOfPantry(id: Long)

    @Query("SELECT * FROM items WHERE pantryId = :pantryId ORDER BY expiryEpochDay, name")
    fun items(pantryId: Long): Flow<List<Item>>

    @Query("SELECT * FROM items ORDER BY expiryEpochDay, name")
    suspend fun allItemsNow(): List<Item>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun item(id: Long): Item?

    @Query("SELECT * FROM items WHERE id = :id")
    fun itemFlow(id: Long): Flow<Item?>

    @Insert
    suspend fun insertItem(i: Item): Long

    @Update
    suspend fun updateItem(i: Item)

    @Delete
    suspend fun deleteItem(i: Item)

    @Query(
        "SELECT * FROM items WHERE notified = 0 AND expiryEpochDay >= :todayEpochDay " +
            "AND expiryEpochDay <= :lastEpochDay ORDER BY expiryEpochDay, name"
    )
    suspend fun dueForReminder(todayEpochDay: Long, lastEpochDay: Long): List<Item>

    @Query("UPDATE items SET notified = 1 WHERE id IN (:ids)")
    suspend fun markNotified(ids: List<Long>)

    @Insert
    suspend fun insertHistory(h: HistoryEntry)

    @Query("SELECT * FROM history ORDER BY atMillis DESC")
    fun history(): Flow<List<HistoryEntry>>

    @Query("SELECT * FROM history ORDER BY atMillis DESC")
    suspend fun historyNow(): List<HistoryEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun rememberBarcode(b: BarcodeMemory)

    @Query("SELECT * FROM barcodes WHERE barcode = :code")
    suspend fun barcode(code: String): BarcodeMemory?
}

@Database(
    entities = [Pantry::class, Item::class, HistoryEntry::class, BarcodeMemory::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): HoudbaarDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "houdbaar.db")
                .build()
                .also { instance = it }
        }
    }
}
