package app.houdbaar.domain

import java.time.LocalDate
import java.time.YearMonth

/** Result of understanding a spoken or typed sentence like "two avocados, keeps two more days". */
data class ParsedProduct(
    val name: String,
    val quantity: Int?,
    val expiry: LocalDate?,
)

/**
 * Understands short Dutch or English sentences that describe a product:
 *  - "twee avocado's, nog twee dagen houdbaar"
 *  - "Bananen, vier stuks, nog drie dagen houdbaar"
 *  - "3 blikken tomaten tot 12 maart 2027"
 *  - "rice, 2 packs, good until next month"
 *  - "melk tht 05-12"
 */
object VoiceParser {

    private val numberWords: Map<String, Int> = mapOf(
        // Dutch
        "een" to 1, "één" to 1, "eén" to 1, "twee" to 2, "drie" to 3, "vier" to 4, "vijf" to 5,
        "zes" to 6, "zeven" to 7, "acht" to 8, "negen" to 9, "tien" to 10, "elf" to 11,
        "twaalf" to 12, "dertien" to 13, "veertien" to 14, "vijftien" to 15, "twintig" to 20,
        "dertig" to 30, "veertig" to 40, "vijftig" to 50, "zestig" to 60,
        // English
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6,
        "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "eleven" to 11, "twelve" to 12,
        "thirteen" to 13, "fourteen" to 14, "fifteen" to 15, "twenty" to 20, "thirty" to 30,
        "forty" to 40, "fifty" to 50, "sixty" to 60,
    )

    private val months: Map<String, Int> = mapOf(
        "januari" to 1, "january" to 1, "jan" to 1,
        "februari" to 2, "february" to 2, "feb" to 2,
        "maart" to 3, "march" to 3, "mrt" to 3,
        "april" to 4, "apr" to 4,
        "mei" to 5, "may" to 5,
        "juni" to 6, "june" to 6, "jun" to 6,
        "juli" to 7, "july" to 7, "jul" to 7,
        "augustus" to 8, "august" to 8, "aug" to 8,
        "september" to 9, "sept" to 9, "sep" to 9,
        "oktober" to 10, "october" to 10, "okt" to 10, "oct" to 10,
        "november" to 11, "nov" to 11,
        "december" to 12, "dec" to 12,
    )

    // Unicode-safe word boundaries (Java's \b is ASCII-only on newer JDKs).
    private const val B = "(?<![\\p{L}\\d])"
    private const val E = "(?![\\p{L}\\d])"

    private val NUM = "(\\d+|" + numberWords.keys.sortedByDescending { it.length }.joinToString("|") + ")"
    private val MONTH = "(" + months.keys.sortedByDescending { it.length }.joinToString("|") + ")\\.?"
    private const val UNIT = "(dagen|dag|days|day|weken|week|weeks|maanden|maand|months|month|jaren|jaar|years|year)"

    private val countWords = listOf(
        "stuks", "stuk", "x", "×", "keer", "pieces", "piece", "pcs", "items", "item",
        "blikken", "blikjes", "blikje", "blik", "potten", "potjes", "potje", "pot",
        "pakken", "pakjes", "pakje", "pak", "flessen", "flesjes", "fles", "zakken", "zakjes", "zak",
        "dozen", "doos", "cans", "can", "tins", "tin", "jars", "jar", "packs", "pack",
        "packets", "packet", "bottles", "bottle", "bags", "bag", "boxes", "box",
    ).joinToString("|")

    private val fillerWords = setOf(
        "nog", "houdbaar", "houdbaarheid", "tot", "en", "goed", "geldig", "tht", "thd", "ten",
        "minste", "te", "gebruiken", "voor", "over", "datum", "is", "zijn", "het", "de", "met",
        "good", "until", "till", "til", "best", "before", "by", "keeps", "keep", "for", "another",
        "more", "expires", "expiry", "expiring", "use", "and", "the", "in", "of", "is", "are", "date",
        "stuks", "stuk", "pieces", "piece", "pcs", "items",
    )

    fun parse(input: String, today: LocalDate = LocalDate.now()): ParsedProduct {
        var text = " " + input.lowercase().trim() + " "
        var expiry: LocalDate? = null

        fun take(regex: Regex, handler: (MatchResult) -> LocalDate?): Boolean {
            val m = regex.find(text) ?: return false
            val d = handler(m) ?: return false
            expiry = d
            text = text.substring(0, m.range.first) + " " + text.substring(m.range.last + 1)
            return true
        }

        // 1. Month + year without a day, e.g. "03-2027", "maart 2027" -> last day of that month.
        take(Regex("$B(\\d{1,2})[-/](\\d{4})$E")) { m ->
            val mo = m.groupValues[1].toInt()
            if (mo in 1..12) YearMonth.of(m.groupValues[2].toInt(), mo).atEndOfMonth() else null
        } ||
            // 2. Numeric day-month(-year), European order: 12-3-2027, 12/03, 5.12.26
            take(Regex("$B(\\d{1,2})[-/.](\\d{1,2})(?:[-/.](\\d{2,4}))?$E")) { m ->
                dateOf(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3], today)
            } ||
            // 3. "12 maart (2027)"
            take(Regex("$B(\\d{1,2})(?:e|ste|de|st|nd|rd|th)?\\s+(?:of\\s+)?$MONTH(?:\\s+(\\d{4}))?$E")) { m ->
                dateOf(m.groupValues[1].toInt(), months.getValue(m.groupValues[2]), m.groupValues[3], today)
            } ||
            // 4. "march 12(th)(, 2027)"
            take(Regex("$B$MONTH\\s+(\\d{1,2})(?:st|nd|rd|th)?(?:\\s*,?\\s*(\\d{4}))?$E")) { m ->
                dateOf(m.groupValues[2].toInt(), months.getValue(m.groupValues[1]), m.groupValues[3], today)
            } ||
            // 5. "maart 2027"
            take(Regex("$B$MONTH\\s+(\\d{4})$E")) { m ->
                YearMonth.of(m.groupValues[2].toInt(), months.getValue(m.groupValues[1])).atEndOfMonth()
            } ||
            // 6. Relative: "nog twee dagen", "over 3 weken", "a month", "6 maanden"
            take(Regex("$B(?:nog\\s+|over\\s+|in\\s+|another\\s+)?(?:$NUM|a|an|een)\\s+(?:more\\s+|extra\\s+)?$UNIT$E")) { m ->
                val n = m.groupValues[1].let { if (it.isEmpty()) 1 else numberOf(it) } ?: 1
                plus(today, n, m.groupValues[2])
            } ||
            take(Regex("${B}(overmorgen|day after tomorrow)$E")) { today.plusDays(2) } ||
            take(Regex("${B}(morgen|tomorrow)$E")) { today.plusDays(1) } ||
            take(Regex("${B}(vandaag|today)$E")) { today } ||
            take(Regex("${B}(?:volgende|next)\\s+$UNIT$E")) { m -> plus(today, 1, m.groupValues[1]) } ||
            take(Regex("${B}(?:volgend)\\s+(jaar)$E")) { today.plusYears(1) }

        // Quantity
        var quantity: Int? = null
        fun takeQty(regex: Regex): Boolean {
            val m = regex.find(text) ?: return false
            val n = numberOf(m.groupValues[1]) ?: return false
            if (n !in 1..999) return false
            quantity = n
            text = text.substring(0, m.range.first) + " " + text.substring(m.range.last + 1)
            return true
        }
        takeQty(Regex("$B$NUM\\s*(?:$countWords)(?:\\s+(?:of|met|van))?(?![\\p{L}\\d])")) ||
            takeQty(Regex("^\\s*$NUM$E")) ||
            takeQty(Regex("$B$NUM$E"))

        // Name: whatever is left after removing filler words and punctuation.
        val name = text
            .replace(Regex("[,;:!?()\"]"), " ")
            .replace(Regex("\\s\\.|\\.\\s|\\.$"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in fillerWords }
            .joinToString(" ")
            .trim()
            .replaceFirstChar { it.uppercaseChar() }

        return ParsedProduct(name = name, quantity = quantity, expiry = expiry)
    }

    private fun numberOf(token: String): Int? = token.toIntOrNull() ?: numberWords[token]

    private fun plus(today: LocalDate, n: Int, unit: String): LocalDate = when {
        unit.startsWith("da") -> today.plusDays(n.toLong())
        unit.startsWith("we") -> today.plusWeeks(n.toLong())
        unit.startsWith("ma") || unit.startsWith("mo") -> today.plusMonths(n.toLong())
        else -> today.plusYears(n.toLong())
    }

    private fun dateOf(day: Int, month: Int, yearText: String, today: LocalDate): LocalDate? {
        if (month !in 1..12) return null
        val explicitYear = yearText.toIntOrNull()?.let { if (it < 100) 2000 + it else it }
        val year = explicitYear ?: today.year
        val ym = YearMonth.of(year, month)
        if (day !in 1..ym.lengthOfMonth()) return null
        val date = ym.atDay(day)
        // No year given and the date already passed this year -> next year.
        return if (explicitYear == null && date.isBefore(today)) date.plusYears(1) else date
    }
}
