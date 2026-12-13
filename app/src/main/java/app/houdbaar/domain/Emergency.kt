package app.houdbaar.domain

import java.util.Locale

enum class AmountUnit(val symbol: String) { KG("kg"), LITER("L") }

/**
 * Food groups for an emergency stock. The per-person-per-day amounts are rough guidelines
 * (water: 3 L per person per day, as Dutch government advice says). Adjust them here if you
 * want other targets.
 */
enum class EmergencyGroup(val emoji: String, val unit: AmountUnit, val perPersonPerDay: Double) {
    WATER("💧", AmountUnit.LITER, 3.0),
    GRAINS("🍝", AmountUnit.KG, 0.25),
    VEG_LEGUMES("🥫", AmountUnit.KG, 0.4),
    FRUIT_NUTS("🥜", AmountUnit.KG, 0.15),
    DAIRY("🥛", AmountUnit.LITER, 0.3),
    PROTEIN("🐟", AmountUnit.KG, 0.1),
    FATS("🫒", AmountUnit.KG, 0.03);

    companion object {
        fun fromKey(key: String?): EmergencyGroup? = entries.firstOrNull { it.name == key }
    }
}

data class GroupStatus(val group: EmergencyGroup, val have: Double, val need: Double) {
    val atTarget: Boolean get() = have + 1e-9 >= need
    val fraction: Float get() = if (need <= 0) 1f else (have / need).coerceIn(0.0, 1.0).toFloat()
}

/** One contribution to the emergency stock: group key, number of pieces and amount per piece. */
data class StockContribution(val groupKey: String?, val quantity: Int, val amountPerUnit: Double)

object EmergencyCalculator {
    fun compute(stock: List<StockContribution>, people: Int, days: Int): List<GroupStatus> =
        EmergencyGroup.entries.map { g ->
            val have = stock.filter { it.groupKey == g.name }.sumOf { it.quantity * it.amountPerUnit }
            GroupStatus(g, have, g.perPersonPerDay * people * days)
        }
}

object Amounts {
    /**
     * Reads the amount from a content label such as "500 g", "1,5 l", "400ml", "2 x 250 g",
     * and returns it in kg (for weights) or liters (for volumes).
     */
    fun parse(content: String): Double? {
        val t = content.lowercase(Locale.ROOT).replace(',', '.')
        val m = Regex("(?:(\\d+)\\s*[x×]\\s*)?(\\d+(?:\\.\\d+)?)\\s*(kg|kilo|g|gr|gram|l|liter|litre|ltr|cl|ml)(?![a-z])").find(t)
            ?: return null
        val times = m.groupValues[1].toIntOrNull() ?: 1
        val value = m.groupValues[2].toDoubleOrNull() ?: return null
        val factor = when (m.groupValues[3]) {
            "kg", "kilo", "l", "liter", "litre", "ltr" -> 1.0
            "cl" -> 0.01
            else -> 0.001 // g, gr, gram, ml
        }
        return times * value * factor
    }

    fun format(value: Double): String {
        val rounded = Math.round(value * 10) / 10.0
        return if (rounded == Math.floor(rounded)) rounded.toLong().toString()
        else String.format(Locale.getDefault(), "%.1f", rounded)
    }
}
