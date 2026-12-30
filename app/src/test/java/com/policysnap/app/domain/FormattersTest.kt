package com.policysnap.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattersTest {

    @Test
    fun formatsIndianCurrencyGrouping() {
        assertEquals("₹0", Formatters.formatInr(0.0))
        assertEquals("₹950", Formatters.formatInr(950.0))
        assertEquals("₹12,500", Formatters.formatInr(12500.0))
        assertEquals("₹1,25,000", Formatters.formatInr(125000.0))
        assertEquals("₹1,25,00,000.50", Formatters.formatInr(12500000.5))
    }

    @Test
    fun parsesAmountInputsWithSymbolsAndCommas() {
        assertEquals(24850.0, Formatters.parseAmountInput("₹ 24,850.00")!!, 0.01)
        assertEquals(1500.5, Formatters.parseAmountInput("Rs. 1,500.50")!!, 0.01)
        assertEquals(9000.0, Formatters.parseAmountInput("INR 9000")!!, 0.01)
        assertNull(Formatters.parseAmountInput("abc"))
    }

    @Test
    fun computesMonogramInitialsAndEscapesCsv() {
        assertEquals("RK", Formatters.initials("Rajesh Kumar Sharma"))
        assertEquals("AN", Formatters.initials("Anita"))
        assertEquals("?", Formatters.initials("   "))
        assertEquals("\"LIC, Jeevan \"\"Anand\"\"\"", Formatters.escapeCsv("LIC, Jeevan \"Anand\""))
    }
}
