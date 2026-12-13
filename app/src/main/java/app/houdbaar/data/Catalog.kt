package app.houdbaar.data

import app.houdbaar.domain.EmergencyGroup
import app.houdbaar.domain.EmergencyGroup.DAIRY
import app.houdbaar.domain.EmergencyGroup.FATS
import app.houdbaar.domain.EmergencyGroup.FRUIT_NUTS
import app.houdbaar.domain.EmergencyGroup.GRAINS
import app.houdbaar.domain.EmergencyGroup.PROTEIN
import app.houdbaar.domain.EmergencyGroup.VEG_LEGUMES
import app.houdbaar.domain.EmergencyGroup.WATER
import java.util.Locale

data class CatalogEntry(
    val nl: String,
    val en: String,
    val emoji: String,
    /** Typical shelf life in days, used as a suggestion for the expiry date. */
    val shelfDays: Int,
    val content: String = "",
    val group: EmergencyGroup? = null,
    /** Amount per piece in kg / L for the emergency calculator. */
    val amount: Double = 0.0,
) {
    fun name(locale: Locale = Locale.getDefault()) = if (locale.language == "nl") nl else en
}

/** A small built-in list of common products, used for suggestions while typing and for picking an emoji. */
object Catalog {
    val entries = listOf(
        CatalogEntry("Kraanwater (jerrycan)", "Tap water (jerrycan)", "💧", 182, "10 L", WATER, 10.0),
        CatalogEntry("Flessen water", "Bottled water", "💧", 365, "1,5 L", WATER, 1.5),
        CatalogEntry("Rijst", "Rice", "🍚", 540, "1 kg", GRAINS, 1.0),
        CatalogEntry("Pasta", "Pasta", "🍝", 540, "500 g", GRAINS, 0.5),
        CatalogEntry("Beschuit", "Rusks", "🍞", 180, "125 g", GRAINS, 0.125),
        CatalogEntry("Knäckebröd", "Crispbread", "🍞", 270, "250 g", GRAINS, 0.25),
        CatalogEntry("Crackers", "Crackers", "🍘", 180, "250 g", GRAINS, 0.25),
        CatalogEntry("Havermout", "Oats", "🥣", 365, "500 g", GRAINS, 0.5),
        CatalogEntry("Couscous", "Couscous", "🍚", 365, "500 g", GRAINS, 0.5),
        CatalogEntry("Brood", "Bread", "🍞", 4, "800 g"),
        CatalogEntry("Kidneybonen", "Kidney beans", "🫘", 730, "400 g", VEG_LEGUMES, 0.4),
        CatalogEntry("Kikkererwten", "Chickpeas", "🫘", 730, "400 g", VEG_LEGUMES, 0.4),
        CatalogEntry("Linzen", "Lentils", "🫘", 730, "400 g", VEG_LEGUMES, 0.4),
        CatalogEntry("Bruine bonen", "Brown beans", "🫘", 730, "400 g", VEG_LEGUMES, 0.4),
        CatalogEntry("Mais", "Sweetcorn", "🌽", 730, "300 g", VEG_LEGUMES, 0.3),
        CatalogEntry("Doperwten", "Peas", "🫛", 730, "400 g", VEG_LEGUMES, 0.4),
        CatalogEntry("Tomatenblokjes", "Chopped tomatoes", "🍅", 540, "400 g", VEG_LEGUMES, 0.4),
        CatalogEntry("Passata", "Passata", "🍅", 365, "500 g", VEG_LEGUMES, 0.5),
        CatalogEntry("Rode kool met appel", "Red cabbage with apple", "🥬", 540, "350 g", VEG_LEGUMES, 0.35),
        CatalogEntry("Augurken", "Gherkins", "🥒", 540, "350 g", VEG_LEGUMES, 0.35),
        CatalogEntry("Soep", "Soup", "🥣", 540, "570 ml", VEG_LEGUMES, 0.57),
        CatalogEntry("Ananas op sap", "Pineapple in juice", "🍍", 540, "340 g", FRUIT_NUTS, 0.34),
        CatalogEntry("Perziken op sap", "Peaches in juice", "🍑", 540, "410 g", FRUIT_NUTS, 0.41),
        CatalogEntry("Appelmoes", "Apple sauce", "🍎", 365, "350 g", FRUIT_NUTS, 0.35),
        CatalogEntry("Rozijnen", "Raisins", "🍇", 365, "250 g", FRUIT_NUTS, 0.25),
        CatalogEntry("Noten", "Nuts", "🥜", 270, "200 g", FRUIT_NUTS, 0.2),
        CatalogEntry("Pindakaas", "Peanut butter", "🥜", 365, "350 g", FRUIT_NUTS, 0.35),
        CatalogEntry("Aardbeienjam", "Strawberry jam", "🍓", 365, "450 g"),
        CatalogEntry("Houdbare melk", "Long-life milk", "🥛", 180, "1 L", DAIRY, 1.0),
        CatalogEntry("Melk", "Milk", "🥛", 7, "1 L"),
        CatalogEntry("Yoghurt", "Yoghurt", "🥛", 10, "1 L"),
        CatalogEntry("Kaas", "Cheese", "🧀", 30, "500 g"),
        CatalogEntry("Boter", "Butter", "🧈", 60, "250 g"),
        CatalogEntry("Eieren", "Eggs", "🥚", 28, "10 stuks"),
        CatalogEntry("Tonijn", "Tuna", "🐟", 1095, "160 g", PROTEIN, 0.16),
        CatalogEntry("Sardines", "Sardines", "🐟", 1095, "120 g", PROTEIN, 0.12),
        CatalogEntry("Makreel", "Mackerel", "🐟", 1095, "125 g", PROTEIN, 0.125),
        CatalogEntry("Knakworst", "Frankfurters", "🌭", 540, "400 g", PROTEIN, 0.4),
        CatalogEntry("Kipfilet", "Chicken breast", "🍗", 3, "500 g"),
        CatalogEntry("Gehakt", "Minced meat", "🥩", 2, "500 g"),
        CatalogEntry("Zonnebloemolie", "Sunflower oil", "🫒", 540, "1 L", FATS, 1.0),
        CatalogEntry("Olijfolie", "Olive oil", "🫒", 540, "500 ml", FATS, 0.5),
        CatalogEntry("Sinaasappelsap", "Orange juice", "🧃", 180, "1 L"),
        CatalogEntry("Bananen", "Bananas", "🍌", 5),
        CatalogEntry("Appels", "Apples", "🍎", 21),
        CatalogEntry("Avocado's", "Avocados", "🥑", 4),
        CatalogEntry("Tomaten", "Tomatoes", "🍅", 7),
        CatalogEntry("Komkommer", "Cucumber", "🥒", 7),
        CatalogEntry("Sla", "Lettuce", "🥬", 5),
        CatalogEntry("Wortels", "Carrots", "🥕", 21),
        CatalogEntry("Aardappelen", "Potatoes", "🥔", 30, "2 kg"),
        CatalogEntry("Uien", "Onions", "🧅", 30),
        CatalogEntry("Chocolade", "Chocolate", "🍫", 365, "200 g"),
        CatalogEntry("Koffie", "Coffee", "☕", 365, "250 g"),
        CatalogEntry("Thee", "Tea", "🍵", 730, "20 zakjes"),
        CatalogEntry("Suiker", "Sugar", "🍬", 1095, "1 kg"),
        CatalogEntry("Bloem", "Flour", "🌾", 365, "1 kg"),
        CatalogEntry("Diepvriesgroente", "Frozen vegetables", "🥦", 270, "750 g"),
        CatalogEntry("Pizza", "Pizza", "🍕", 180, ""),
    )

    fun search(query: String, limit: Int = 8): List<CatalogEntry> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        return entries
            .filter { it.nl.lowercase().contains(q) || it.en.lowercase().contains(q) }
            .sortedBy { e -> if (e.nl.lowercase().startsWith(q) || e.en.lowercase().startsWith(q)) 0 else 1 }
            .take(limit)
    }

    fun exact(name: String): CatalogEntry? {
        val n = name.trim().lowercase()
        return entries.firstOrNull { it.nl.lowercase() == n || it.en.lowercase() == n }
    }

    private val emojiKeywords: List<Pair<List<String>, String>> = listOf(
        listOf("water") to "💧",
        listOf("melk", "milk", "yoghurt", "yogurt", "kwark", "vla") to "🥛",
        listOf("kaas", "cheese") to "🧀",
        listOf("boter", "butter") to "🧈",
        listOf("ei", "eieren", "egg") to "🥚",
        listOf("tonijn", "tuna", "vis", "fish", "zalm", "salmon", "sardine", "makreel", "mackerel", "haring") to "🐟",
        listOf("kip", "chicken") to "🍗",
        listOf("worst", "sausage", "knak") to "🌭",
        listOf("vlees", "meat", "gehakt", "biefstuk", "steak", "ham", "spek", "bacon") to "🥩",
        listOf("rijst", "rice", "couscous") to "🍚",
        listOf("pasta", "spaghetti", "macaroni", "penne", "noedel", "noodle") to "🍝",
        listOf("brood", "bread", "beschuit", "toast", "crackers") to "🍞",
        listOf("bonen", "beans", "linzen", "lentil", "kikkererwt", "chickpea") to "🫘",
        listOf("mais", "corn") to "🌽",
        listOf("tomaat", "tomaten", "tomato", "passata") to "🍅",
        listOf("augurk", "komkommer", "cucumber", "gherkin", "pickle") to "🥒",
        listOf("wortel", "carrot") to "🥕",
        listOf("aardappel", "potato", "friet", "fries") to "🥔",
        listOf("ui", "uien", "onion") to "🧅",
        listOf("kool", "sla", "lettuce", "cabbage", "spinazie", "spinach") to "🥬",
        listOf("broccoli", "groente", "vegetable") to "🥦",
        listOf("soep", "soup") to "🥣",
        listOf("appel", "apple") to "🍎",
        listOf("banaan", "banan", "banana") to "🍌",
        listOf("avocado") to "🥑",
        listOf("ananas", "pineapple") to "🍍",
        listOf("perzik", "peach") to "🍑",
        listOf("aardbei", "strawberr", "jam") to "🍓",
        listOf("druif", "druiven", "grape", "rozijn", "raisin") to "🍇",
        listOf("sinaasappel", "orange", "mandarijn") to "🍊",
        listOf("citroen", "lemon") to "🍋",
        listOf("sap", "juice") to "🧃",
        listOf("noot", "noten", "nut", "pinda", "peanut") to "🥜",
        listOf("olie", "oil") to "🫒",
        listOf("chocola", "chocolate") to "🍫",
        listOf("koek", "cookie", "biscuit") to "🍪",
        listOf("koffie", "coffee") to "☕",
        listOf("thee", "tea") to "🍵",
        listOf("bier", "beer") to "🍺",
        listOf("wijn", "wine") to "🍷",
        listOf("pizza") to "🍕",
        listOf("ijs", "ice cream") to "🍨",
    )

    fun guessEmoji(name: String): String {
        exact(name)?.let { return it.emoji }
        val words = name.lowercase()
        return emojiKeywords.firstOrNull { (keys, _) -> keys.any { k -> Regex("(?<![\\p{L}])${Regex.escape(k)}").containsMatchIn(words) } }
            ?.second ?: "🥫"
    }

    /** Guess an emergency group from Open Food Facts category tags (only shelf-stable categories). */
    fun groupFromCategories(tags: List<String>): EmergencyGroup? {
        fun has(vararg keys: String) = tags.any { t -> keys.any { t.contains(it) } }
        return when {
            has("en:waters", "en:spring-waters", "en:mineral-waters") -> WATER
            has("en:pastas", "en:rices", "en:crackers", "en:rusks", "en:breakfast-cereals", "en:flakes") -> GRAINS
            has("en:canned-vegetables", "en:legumes", "en:canned-legumes", "en:soups", "en:tomato-sauces", "en:pickles") -> VEG_LEGUMES
            has("en:canned-fruits", "en:dried-fruits", "en:nuts", "en:peanut-butters", "en:compotes") -> FRUIT_NUTS
            has("en:uht-milks", "en:long-life-milks", "en:sterilized-milks", "en:powdered-milks") -> DAIRY
            has("en:canned-fishes", "en:canned-meats", "en:canned-tunas", "en:sardines") -> PROTEIN
            has("en:vegetable-oils", "en:olive-oils", "en:sunflower-oils") -> FATS
            else -> null
        }
    }
}
