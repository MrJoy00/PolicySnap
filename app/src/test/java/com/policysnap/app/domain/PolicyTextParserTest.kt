package com.policysnap.app.domain

import com.policysnap.app.data.local.PaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PolicyTextParserTest {

    @Test
    fun parsesStandardLicReceipt() {
        val sample = """
            LIC OF INDIA
            Renewal Premium Payment Receipt
            Customer Name: Rajesh Kumar Sharma
            Policy No: 845219037
            Plan Name: Jeevan Anand (915)
            Mobile: +91 9820412345
            Receipt Date: 30 Dec 2026
            Next Due Date: 30 Dec 2027
            Total Premium: Rs. 24,850.00
            Status: Payment Successful
        """.trimIndent()

        val result = PolicyTextParser.parse(sample)

        assertEquals("Rajesh Kumar Sharma", result.customerName.value)
        assertEquals(FieldConfidence.HIGH, result.customerName.confidence)
        assertEquals("845219037", result.policyNumber.value)
        assertEquals(FieldConfidence.HIGH, result.policyNumber.confidence)
        assertNotNull(result.premiumAmount.value)
        assertEquals(24850.0, result.premiumAmount.value!!, 0.01)
        assertEquals(FieldConfidence.HIGH, result.premiumAmount.confidence)
        assertEquals("9820412345", result.phoneNumber.value)
        assertEquals("30 Dec 2026", result.dueDate.value)
        assertTrue(result.insurerOrPlan.value.contains("LIC of India"))
        assertEquals(PaymentStatus.PAID, result.inferredStatus)
    }

    @Test
    fun parsesMultiLineLabelsAndAllCapsName() {
        val sample = """
            HDFC Life Insurance
            Policyholder Name:
            PRIYA VENKATESH
            Policy Number
            23456789
            Renewal Premium Payable
            ₹ 1,25,400
            Due Date
            15/03/2027
            Renewal Notice
        """.trimIndent()

        val result = PolicyTextParser.parse(sample)

        assertEquals("Priya Venkatesh", result.customerName.value)
        assertEquals("23456789", result.policyNumber.value)
        assertEquals(125400.0, result.premiumAmount.value!!, 0.01)
        assertEquals("15/03/2027", result.dueDate.value)
        assertEquals("HDFC Life", result.insurerOrPlan.value)
        assertEquals(PaymentStatus.DUE, result.inferredStatus)
    }

    @Test
    fun parsesAlphanumericMotorPolicyWithoutCorruptingPrefix() {
        val sample = """
            Bajaj Allianz General Insurance
            Name of Insured: Mr. Amit Patel
            Policy No: OG-24-1901-1801-00012345
            Sum Assured: ₹ 5,00,000
            Net Premium Payable: INR 14,230.50
            Valid Till: 20-11-2027
            Mobile: 9876543210
        """.trimIndent()

        val result = PolicyTextParser.parse(sample)

        assertEquals("Amit Patel", result.customerName.value)
        assertEquals("OG-24-1901-1801-00012345", result.policyNumber.value)
        assertEquals(14230.50, result.premiumAmount.value!!, 0.01)
        assertEquals("20-11-2027", result.dueDate.value)
        assertEquals("Bajaj Allianz", result.insurerOrPlan.value)
        assertEquals("9876543210", result.phoneNumber.value)
    }

    @Test
    fun repairsNumericOcrMisreadInPolicyNumber() {
        val sample = """
            Received with thanks from Smt. Sunita Devi
            Pol. No.: 84O219I37
            Amount Paid: ₹ 8,500
        """.trimIndent()

        val result = PolicyTextParser.parse(sample)

        assertEquals("Sunita Devi", result.customerName.value)
        assertEquals("840219137", result.policyNumber.value)
        assertEquals(8500.0, result.premiumAmount.value!!, 0.01)
    }
}
