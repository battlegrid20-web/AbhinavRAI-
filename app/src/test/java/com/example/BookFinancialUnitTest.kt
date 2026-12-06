package com.example

import com.example.localization.EnglishStrings
import com.example.localization.HindiStrings
import com.example.localization.stringsForLanguage
import com.example.util.CurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookFinancialUnitTest {

    @Test
    fun parseRupeesToPaise_exactDecimalPrecision() {
        assertEquals(12550L, CurrencyUtils.parseRupeesToPaise("125.50"))
        assertEquals(10000L, CurrencyUtils.parseRupeesToPaise("₹1,00.00"))
        assertEquals(0L, CurrencyUtils.parseRupeesToPaise("0"))
        assertNull(CurrencyUtils.parseRupeesToPaise("-50"))
        assertNull(CurrencyUtils.parseRupeesToPaise("abc"))
    }

    @Test
    fun formatPaise_indianNumberingSystem() {
        assertEquals("₹1,25,000", CurrencyUtils.formatPaise(12500000L))
        assertEquals("₹500.50", CurrencyUtils.formatPaise(50050L))
        assertEquals("-₹250", CurrencyUtils.formatPaise(-25000L))
    }

    @Test
    fun computeTaxPaise_gstRoundingHalfUp() {
        // 18% of ₹100.00 (10000 paise) = 1800 paise (₹18.00)
        assertEquals(1800L, CurrencyUtils.computeTaxPaise(10000L, 18L))
        // 5% of ₹55.50 (5550 paise) = 277.5 -> 278 paise
        assertEquals(278L, CurrencyUtils.computeTaxPaise(5550L, 5L))
        assertEquals(0L, CurrencyUtils.computeTaxPaise(10000L, 0L))
    }

    @Test
    fun bilingualLocalization_returnsEnglishAndHindi() {
        val en = stringsForLanguage("en")
        val hi = stringsForLanguage("hi")
        assertEquals(EnglishStrings.appBrandName, en.appBrandName)
        assertEquals(HindiStrings.appBrandName, hi.appBrandName)
        assertTrue(en.defaultReminderMessage("500").contains("BOOK DIGITAL WORK"))
        assertTrue(hi.defaultReminderMessage("500").contains("BOOK DIGITAL WORK"))
    }
}
