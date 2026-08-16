package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Transaction
import com.example.data.model.Expense
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Query("SELECT * FROM expenses ORDER BY timestampMillis DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    fun getExpenseById(id: Long): Flow<Expense?>

    @Query("SELECT * FROM expenses WHERE date = :date ORDER BY timestampMillis DESC")
    fun getExpensesByDate(date: String): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE timestampMillis >= :startTimestamp AND timestampMillis <= :endTimestamp ORDER BY timestampMillis DESC")
    fun getExpensesBetweenTimestamps(startTimestamp: Long, endTimestamp: Long): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR paymentMethod LIKE '%' || :query || '%' ORDER BY timestampMillis DESC")
    fun searchExpenses(query: String): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<Expense>)

    @Update
    suspend fun updateExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    @Query("SELECT * FROM expenses")
    suspend fun getAllExpensesSnapshot(): List<Expense>

    /** Merges a validated backup without reusing its local database IDs. */
    @Transaction
    suspend fun mergeBackup(expenses: List<Expense>): Int {
        val existing = getAllExpensesSnapshot().map {
            BackupFingerprint(it.amount, it.date, it.time, it.category, it.paymentMethod, it.description)
        }.toMutableSet()
        val additions = expenses.filter {
            existing.add(BackupFingerprint(it.amount, it.date, it.time, it.category, it.paymentMethod, it.description))
        }.map { it.copy(id = 0) }
        if (additions.isNotEmpty()) insertAll(additions)
        return additions.size
    }
}

private data class BackupFingerprint(
    val amount: Double,
    val date: String,
    val time: String,
    val category: String,
    val paymentMethod: String,
    val description: String
)
