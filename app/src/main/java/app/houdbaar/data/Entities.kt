package app.houdbaar.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/** A separate stock, e.g. "Home", "Work" or "Holiday home". */
@Entity(tableName = "pantries")
data class Pantry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(tableName = "items", indices = [Index("pantryId"), Index("expiryEpochDay")])
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pantryId: Long,
    val name: String,
    val barcode: String? = null,
    /** Free text such as "500 g" or "1 L". */
    val content: String = "",
    val quantity: Int = 1,
    val location: String = "",
    val expiryEpochDay: Long,
    /** http(s) URL from Open Food Facts, or a file:// URI of the user's own photo. */
    val imageUri: String? = null,
    val emoji: String = "🥫",
    /** Name of an [app.houdbaar.domain.EmergencyGroup], or null if it doesn't count. */
    val emergencyGroup: String? = null,
    /** Amount per piece in kg or liters (depending on the group), used by the emergency calculator. */
    val amountPerUnit: Double = 0.0,
    val notified: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
) {
    val expiry: LocalDate get() = LocalDate.ofEpochDay(expiryEpochDay)
    fun daysLeft(today: LocalDate): Long = expiryEpochDay - today.toEpochDay()
}

/** What was used up or thrown away, so you can see how much you waste. */
@Entity(tableName = "history")
data class HistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pantryId: Long,
    val name: String,
    val emoji: String,
    val quantity: Int,
    /** "used" or "discarded" */
    val action: String,
    val atMillis: Long = System.currentTimeMillis(),
)

/** What the user entered for a barcode, so the next scan fills in their own name. */
@Entity(tableName = "barcodes")
data class BarcodeMemory(
    @PrimaryKey val barcode: String,
    val name: String,
    val content: String,
    val emoji: String,
    val imageUri: String?,
    val emergencyGroup: String?,
    val amountPerUnit: Double,
    val location: String,
)
