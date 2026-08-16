package com.example.util

import com.example.data.model.Expense
import org.json.JSONArray
import org.json.JSONObject

/** Versioned, portable backup format. Raw SQLite files are intentionally unsupported. */
object BackupUtils {
    const val SCHEMA_VERSION = 1

    data class ParsedBackup(val expenses: List<Expense>)

    fun createJsonBackup(expenses: List<Expense>): String {
        val transactions = JSONArray()
        expenses.forEach { expense ->
            transactions.put(JSONObject().apply {
                put("amount", expense.amount)
                put("category", expense.category)
                put("paymentMethod", expense.paymentMethod)
                put("description", expense.description)
                put("date", expense.date)
                put("time", expense.time)
                put("timestampMillis", expense.timestampMillis)
                put("createdAt", expense.createdAt)
                put("updatedAt", expense.updatedAt)
            })
        }
        return JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("transactions", transactions)
        }.toString(2)
    }

    fun parseJsonBackup(jsonString: String): Result<ParsedBackup> = runCatching {
        val root = JSONObject(jsonString)
        require(root.optInt("schemaVersion", -1) == SCHEMA_VERSION) {
            "Unsupported backup format or schema version."
        }
        val items = root.optJSONArray("transactions")
            ?: throw IllegalArgumentException("Backup is missing transactions.")
        val expenses = (0 until items.length()).map { index ->
            val item = items.getJSONObject(index)
            val amount = item.getDouble("amount")
            val category = item.getString("category").trim()
            val paymentMethod = item.getString("paymentMethod").trim()
            val description = item.getString("description").trim()
            val date = item.getString("date")
            val time = item.getString("time")
            require(amount > 0 && category.isNotEmpty() && paymentMethod.isNotEmpty() && description.isNotEmpty()) {
                "Transaction ${index + 1} has invalid required fields."
            }
            require(Regex("\\d{4}-\\d{2}-\\d{2}").matches(date) && Regex("\\d{2}:\\d{2}").matches(time)) {
                "Transaction ${index + 1} has an invalid date or time."
            }
            Expense(
                amount = amount,
                category = category,
                paymentMethod = paymentMethod,
                description = description,
                date = date,
                time = time,
                timestampMillis = item.optLong("timestampMillis", FormatUtils.parseDateToMillis(date, time)),
                createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = item.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        require(expenses.isNotEmpty()) { "Backup contains no transactions." }
        ParsedBackup(expenses)
    }
}
