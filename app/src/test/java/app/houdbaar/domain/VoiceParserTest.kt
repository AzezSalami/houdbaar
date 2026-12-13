package app.houdbaar.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class VoiceParserTest {
    private val today = LocalDate.of(2026, 10, 21)

    private fun check(input: String, name: String, qty: Int?, expiry: LocalDate?) {
        val p = VoiceParser.parse(input, today)
        assertEquals("name for '$input'", name, p.name)
        assertEquals("quantity for '$input'", qty, p.quantity)
        assertEquals("expiry for '$input'", expiry, p.expiry)
    }

    @Test fun dutchRelative() = check("twee avocado's, nog twee dagen houdbaar", "Avocado's", 2, today.plusDays(2))
    @Test fun dutchStuks() = check("Bananen, vier stuks, nog drie dagen houdbaar", "Bananen", 4, today.plusDays(3))
    @Test fun dutchCansMonth() = check("3 blikken tomaten tot 12 maart 2027", "Tomaten", 3, LocalDate.of(2027, 3, 12))
    @Test fun dutchNumericNoYear() = check("melk tht 05-12", "Melk", null, LocalDate.of(2026, 12, 5))
    @Test fun dutchPastDateRollsOver() = check("rijst houdbaar tot 1 januari", "Rijst", null, LocalDate.of(2027, 1, 1))
    @Test fun dutchMonthYear() = check("een pak pasta tot maart 2028", "Pasta", 1, LocalDate.of(2028, 3, 31))
    @Test fun dutchTomorrow() = check("kipfilet morgen", "Kipfilet", null, today.plusDays(1))
    @Test fun dutchOvermorgen() = check("2 yoghurt overmorgen", "Yoghurt", 2, today.plusDays(2))
    @Test fun dutchWeeks() = check("kaas nog 3 weken goed", "Kaas", null, today.plusWeeks(3))
    @Test fun numericMonthYear() = check("bonen 03-2027", "Bonen", null, LocalDate.of(2027, 3, 31))

    @Test fun englishRelative() = check("two avocados, two more days", "Avocados", 2, today.plusDays(2))
    @Test fun englishPacks() = check("rice, 2 packs, good until next month", "Rice", 2, today.plusMonths(1))
    @Test fun englishMonthDay() = check("4 cans of tuna best before march 12th 2028", "Tuna", 4, LocalDate.of(2028, 3, 12))
    @Test fun englishAWeek() = check("milk keeps a week", "Milk", null, today.plusWeeks(1))
    @Test fun nameOnly() = check("Passata", "Passata", null, null)

    @Test fun amounts() {
        assertEquals(0.5, Amounts.parse("500 g")!!, 1e-9)
        assertEquals(1.5, Amounts.parse("1,5 l")!!, 1e-9)
        assertEquals(0.4, Amounts.parse("400ml")!!, 1e-9)
        assertEquals(0.5, Amounts.parse("2 x 250 g")!!, 1e-9)
        assertEquals(0.33, Amounts.parse("33 cl")!!, 1e-9)
        assertEquals(null, Amounts.parse("6 stuks"))
    }

    @Test fun emergency() {
        val stock = listOf(
            StockContribution("WATER", 4, 10.0),
            StockContribution("VEG_LEGUMES", 10, 0.4),
            StockContribution(null, 3, 1.0),
        )
        val r = EmergencyCalculator.compute(stock, people = 2, days = 8)
        val water = r.first { it.group == EmergencyGroup.WATER }
        assertEquals(40.0, water.have, 1e-9)
        assertEquals(48.0, water.need, 1e-9)
        assertEquals(false, water.atTarget)
        assertEquals(6.4, r.first { it.group == EmergencyGroup.VEG_LEGUMES }.need, 1e-9)
    }
}
