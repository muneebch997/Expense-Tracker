package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ExpenseDatabase
import com.example.data.model.Expense
import com.example.data.preferences.SettingsRepository
import com.example.repository.ExpenseRepository
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class SortOrder {
    NEWEST, OLDEST, HIGHEST_AMOUNT, LOWEST_AMOUNT
}

enum class ReportType {
    DAILY, WEEKLY, MONTHLY, YEARLY
}

data class CategorySummary(
    val category: String,
    val totalAmount: Double,
    val percentage: Float
)

data class PaymentSummary(
    val paymentMethod: String,
    val totalAmount: Double,
    val percentage: Float
)

data class PeriodSummary(
    val label: String,
    val amount: Double
)

private data class FilterState(
    val query: String,
    val catFilter: String?,
    val payFilter: String?,
    val dateFilter: String?,
    val sort: SortOrder
)

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ExpenseRepository
    private val settingsRepository: SettingsRepository

    init {
        val database = ExpenseDatabase.getDatabase(application)
        repository = ExpenseRepository(database.expenseDao())
        settingsRepository = SettingsRepository(application)

    }

    val allExpenses: StateFlow<List<Expense>> = repository.allExpenses
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val currency: StateFlow<String> = settingsRepository.currencyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "Rs."
        )

    val themeMode: StateFlow<String> = settingsRepository.themeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "SYSTEM"
        )

    // History Filter & Search states
    val searchQuery = MutableStateFlow("")
    val selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedPaymentFilter = MutableStateFlow<String?>(null)
    val selectedDateFilter = MutableStateFlow<String?>(null)
    val sortOrder = MutableStateFlow(SortOrder.NEWEST)

    private val filterStateFlow = combine(
        searchQuery,
        selectedCategoryFilter,
        selectedPaymentFilter,
        selectedDateFilter,
        sortOrder
    ) { query, cat, pay, date, sort ->
        FilterState(query, cat, pay, date, sort)
    }

    val filteredExpenses: StateFlow<List<Expense>> = combine(
        allExpenses,
        filterStateFlow
    ) { expenses, state ->
        var result = expenses

        if (state.query.isNotBlank()) {
            val q = state.query.trim().lowercase()
            result = result.filter {
                it.description.lowercase().contains(q) ||
                        it.category.lowercase().contains(q) ||
                        it.paymentMethod.lowercase().contains(q) ||
                        it.amount.toString().contains(q)
            }
        }

        if (state.catFilter != null && state.catFilter != "All") {
            result = result.filter { it.category.equals(state.catFilter, ignoreCase = true) }
        }

        if (state.payFilter != null && state.payFilter != "All") {
            result = result.filter { it.paymentMethod.equals(state.payFilter, ignoreCase = true) }
        }

        if (!state.dateFilter.isNullOrBlank()) {
            result = result.filter { it.date == state.dateFilter }
        }

        when (state.sort) {
            SortOrder.NEWEST -> result.sortedByDescending { it.timestampMillis }
            SortOrder.OLDEST -> result.sortedBy { it.timestampMillis }
            SortOrder.HIGHEST_AMOUNT -> result.sortedByDescending { it.amount }
            SortOrder.LOWEST_AMOUNT -> result.sortedBy { it.amount }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Calendar state
    val calendarMonth = MutableStateFlow(Calendar.getInstance())
    val selectedCalendarDate = MutableStateFlow(FormatUtils.getTodayDateString())

    // Reports state
    val activeReportType = MutableStateFlow(ReportType.MONTHLY)

    // Dashboard calculations
    val todayTotal: StateFlow<Double> = allExpenses.map { expenses ->
        val start = FormatUtils.getStartOfDay()
        val end = FormatUtils.getEndOfDay()
        expenses.filter { it.timestampMillis in start..end }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val thisWeekTotal: StateFlow<Double> = allExpenses.map { expenses ->
        val start = FormatUtils.getStartOfWeek()
        val end = FormatUtils.getEndOfWeek()
        expenses.filter { it.timestampMillis in start..end }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val thisMonthTotal: StateFlow<Double> = allExpenses.map { expenses ->
        val start = FormatUtils.getStartOfMonth()
        val end = FormatUtils.getEndOfMonth()
        expenses.filter { it.timestampMillis in start..end }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val thisYearTotal: StateFlow<Double> = allExpenses.map { expenses ->
        val start = FormatUtils.getStartOfYear()
        val end = FormatUtils.getEndOfYear()
        expenses.filter { it.timestampMillis in start..end }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val recentTransactions: StateFlow<List<Expense>> = allExpenses.map { expenses ->
        expenses.sortedByDescending { it.timestampMillis }.take(5)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // CRUD Actions
    fun addExpense(
        amount: Double,
        category: String,
        paymentMethod: String,
        description: String,
        date: String,
        time: String
    ) {
        viewModelScope.launch {
            val timestamp = FormatUtils.parseDateToMillis(date, time)
            val expense = Expense(
                amount = amount,
                category = category,
                paymentMethod = paymentMethod,
                description = description,
                date = date,
                time = time,
                timestampMillis = timestamp
            )
            repository.insert(expense)
        }
    }

    fun updateExpense(
        original: Expense,
        amount: Double,
        category: String,
        paymentMethod: String,
        description: String,
        date: String,
        time: String
    ) {
        viewModelScope.launch {
            val timestamp = FormatUtils.parseDateToMillis(date, time)
            val expense = Expense(
                id = original.id,
                amount = amount,
                category = category,
                paymentMethod = paymentMethod,
                description = description,
                date = date,
                time = time,
                timestampMillis = timestamp,
                createdAt = original.createdAt,
                updatedAt = System.currentTimeMillis()
            )
            repository.update(expense)
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.delete(expense)
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAll()
        }
    }

    suspend fun mergeBackup(expenses: List<Expense>): Int = repository.mergeBackup(expenses)

    fun setCurrency(symbol: String) {
        viewModelScope.launch {
            settingsRepository.setCurrency(symbol)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

}
