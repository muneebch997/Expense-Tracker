package com.example.repository

import com.example.data.local.ExpenseDao
import com.example.data.model.Expense
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val expenseDao: ExpenseDao) {

    val allExpenses: Flow<List<Expense>> = expenseDao.getAllExpenses()

    fun getExpensesByDate(date: String): Flow<List<Expense>> =
        expenseDao.getExpensesByDate(date)

    fun getExpensesBetweenTimestamps(startTimestamp: Long, endTimestamp: Long): Flow<List<Expense>> =
        expenseDao.getExpensesBetweenTimestamps(startTimestamp, endTimestamp)

    fun searchExpenses(query: String): Flow<List<Expense>> =
        expenseDao.searchExpenses(query)

    suspend fun insert(expense: Expense): Long =
        expenseDao.insertExpense(expense)

    suspend fun insertAll(expenses: List<Expense>) =
        expenseDao.insertAll(expenses)

    suspend fun update(expense: Expense) =
        expenseDao.updateExpense(expense)

    suspend fun delete(expense: Expense) =
        expenseDao.deleteExpense(expense)

    suspend fun deleteAll() =
        expenseDao.deleteAllExpenses()

    suspend fun mergeBackup(expenses: List<Expense>): Int =
        expenseDao.mergeBackup(expenses)
}
