package com.example

import com.example.data.model.Expense
import com.example.util.BackupUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupUtilsTest {
    private val expense = Expense(
        amount = 125.50,
        category = "Food",
        paymentMethod = "Cash",
        description = "Lunch",
        date = "2026-08-16",
        time = "12:30",
        timestampMillis = 1_000L,
        createdAt = 900L,
        updatedAt = 950L
    )

    @Test fun `backup round trip preserves transaction fields`() {
        val result = BackupUtils.parseJsonBackup(BackupUtils.createJsonBackup(listOf(expense)))
        assertTrue(result.isSuccess)
        assertEquals(listOf(expense.copy(id = 0)), result.getOrThrow().expenses)
    }

    @Test fun `backup rejects unknown schema`() {
        assertTrue(BackupUtils.parseJsonBackup("{\"schemaVersion\":99,\"transactions\":[]}").isFailure)
    }

    @Test fun `backup rejects incomplete transaction without accepting partial data`() {
        val json = """{"schemaVersion":1,"transactions":[{"amount":5,"category":"Food"}]}"""
        assertFalse(BackupUtils.parseJsonBackup(json).isSuccess)
    }
}
