package com.voicefinance.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.voicefinance.app.data.local.CategorySummary
import com.voicefinance.app.data.local.DayActivityMarker
import com.voicefinance.app.data.local.TransactionDao
import com.voicefinance.app.data.local.TransactionEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

data class FinanceDashboardUiState(
    val selectedYearMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    // Totales acumulados de TODO el historial (Valor Total real)
    val allTimeIncome: Double = 0.0,
    val allTimeExpense: Double = 0.0,
    val allTimeBalanceSaved: Double = 0.0,
    val independentSavingsTotal: Double = 0.0,
    // Métricas específicas del mes seleccionado en el calendario/resumen
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val availableBalance: Double = 0.0,
    val monthlyIndependentSavings: Double = 0.0,
    val activeDayMarkers: Map<String, DayActivityMarker> = emptyMap(),
    val selectedDayTransactions: List<TransactionEntity> = emptyList(),
    val monthlyTransactions: List<TransactionEntity> = emptyList(),
    val monthlyCategorySummaries: List<CategorySummary> = emptyList(),
    val allIndependentSavingsList: List<TransactionEntity> = emptyList()
) {
    /**
     * Valor Total real que tiene el usuario (todos los ingresos - todos los gastos + todo el ahorro previo).
     */
    val grandTotalMoney: Double
        get() = independentSavingsTotal + allTimeBalanceSaved

    /** Alias semántico para el apartado de ahorros. */
    val grandTotalSaved: Double
        get() = grandTotalMoney
}

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModel(
    private val transactionDao: TransactionDao
) : ViewModel() {

    private val selectedYearMonthFlow = MutableStateFlow(YearMonth.now())
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())

    private val monthPrefixFormatter = DateTimeFormatter.ofPattern("yyyy-MM")
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private data class MonthlyMetrics(
        val yearMonth: YearMonth,
        val income: Double,
        val expense: Double,
        val balance: Double,
        val monthlyIndependentSavings: Double,
        val markers: Map<String, DayActivityMarker>,
        val monthlyTransactions: List<TransactionEntity>,
        val categorySummaries: List<CategorySummary>
    )

    private data class AllTimeMetrics(
        val totalIncome: Double,
        val totalExpense: Double,
        val allTimeBalanceSaved: Double,
        val independentSavingsTotal: Double,
        val independentSavingsList: List<TransactionEntity>
    )

    private val monthlyMetricsFlow = selectedYearMonthFlow.flatMapLatest { ym ->
        val prefix = ym.format(monthPrefixFormatter)

        val totalsFlow = combine(
            transactionDao.observeMonthlyIncome(prefix),
            transactionDao.observeMonthlyExpense(prefix),
            transactionDao.observeMonthlyAvailableBalance(prefix),
            transactionDao.observeMonthlyIndependentSavings(prefix)
        ) { income, expense, balance, monthlyIndepSavings ->
            listOf(income, expense, balance, monthlyIndepSavings)
        }

        combine(
            totalsFlow,
            transactionDao.observeActiveDaysInMonth(prefix),
            transactionDao.observeMonthlyTransactions(prefix),
            transactionDao.observeMonthlyCategorySummaries(prefix)
        ) { totals, markersList, monthlyTx, categories ->
            MonthlyMetrics(
                yearMonth = ym,
                income = totals[0],
                expense = totals[1],
                balance = totals[2],
                monthlyIndependentSavings = totals[3],
                markers = markersList.associateBy { it.date },
                monthlyTransactions = monthlyTx,
                categorySummaries = categories
            )
        }
    }

    private val allTimeMetricsFlow = combine(
        transactionDao.observeAllTimeIncome(),
        transactionDao.observeAllTimeExpense(),
        transactionDao.observeAllTimeBalanceSaved(),
        transactionDao.observeIndependentSavingsTotal(),
        transactionDao.observeAllIndependentSavings()
    ) { totalIncome, totalExpense, allTimeBalance, indepTotal, indepList ->
        AllTimeMetrics(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            allTimeBalanceSaved = allTimeBalance,
            independentSavingsTotal = indepTotal,
            independentSavingsList = indepList
        )
    }

    private val selectedDayTransactionsFlow = selectedDateFlow.flatMapLatest { date ->
        val isoDate = date.format(isoDateFormatter)
        transactionDao.observeTransactionsByDate(isoDate)
    }

    val uiState: StateFlow<FinanceDashboardUiState> = combine(
        monthlyMetricsFlow,
        allTimeMetricsFlow,
        selectedDateFlow,
        selectedDayTransactionsFlow
    ) { monthly, allTime, selectedDate, dayTransactions ->
        FinanceDashboardUiState(
            selectedYearMonth = monthly.yearMonth,
            selectedDate = selectedDate,
            allTimeIncome = allTime.totalIncome,
            allTimeExpense = allTime.totalExpense,
            allTimeBalanceSaved = allTime.allTimeBalanceSaved,
            independentSavingsTotal = allTime.independentSavingsTotal,
            monthlyIncome = monthly.income,
            monthlyExpense = monthly.expense,
            availableBalance = monthly.balance,
            monthlyIndependentSavings = monthly.monthlyIndependentSavings,
            activeDayMarkers = monthly.markers,
            selectedDayTransactions = dayTransactions,
            monthlyTransactions = monthly.monthlyTransactions,
            monthlyCategorySummaries = monthly.categorySummaries,
            allIndependentSavingsList = allTime.independentSavingsList
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinanceDashboardUiState()
    )

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
        val targetMonth = YearMonth.from(date)
        if (targetMonth != selectedYearMonthFlow.value) {
            selectedYearMonthFlow.value = targetMonth
        }
    }

    fun navigateToPreviousMonth() {
        val prevMonth = selectedYearMonthFlow.value.minusMonths(1)
        selectedYearMonthFlow.value = prevMonth
        selectedDateFlow.value = prevMonth.atDay(1)
    }

    fun navigateToNextMonth() {
        val nextMonth = selectedYearMonthFlow.value.plusMonths(1)
        selectedYearMonthFlow.value = nextMonth
        val today = LocalDate.now()
        selectedDateFlow.value = if (YearMonth.from(today) == nextMonth) {
            today
        } else {
            nextMonth.atDay(1)
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            transactionDao.deleteTransaction(transaction)
        }
    }

    fun addTransaction(
        type: String,
        amount: Double,
        category: String,
        description: String,
        date: LocalDate
    ) {
        if (amount <= 0.0) return
        val defaultCategory = when (type) {
            TransactionEntity.TYPE_SAVING -> "Ahorro previo"
            TransactionEntity.TYPE_INCOME -> "Salario"
            else -> "General"
        }
        val defaultDesc = when (type) {
            TransactionEntity.TYPE_SAVING -> "Ahorro guardado"
            TransactionEntity.TYPE_INCOME -> "Ingreso registrado"
            else -> "Gasto registrado"
        }
        viewModelScope.launch {
            transactionDao.insertTransaction(
                TransactionEntity(
                    type = type,
                    amount = amount,
                    category = category.trim().ifBlank { defaultCategory },
                    description = description.trim().ifBlank { defaultDesc },
                    date = date.format(isoDateFormatter)
                )
            )
        }
    }

    fun updateTransaction(
        existing: TransactionEntity,
        type: String,
        amount: Double,
        category: String,
        description: String,
        date: LocalDate
    ) {
        if (amount <= 0.0) return
        val defaultCategory = when (type) {
            TransactionEntity.TYPE_SAVING -> "Ahorro previo"
            TransactionEntity.TYPE_INCOME -> "Salario"
            else -> "General"
        }
        val defaultDesc = when (type) {
            TransactionEntity.TYPE_SAVING -> "Ahorro guardado"
            TransactionEntity.TYPE_INCOME -> "Ingreso registrado"
            else -> "Gasto registrado"
        }
        viewModelScope.launch {
            transactionDao.updateTransaction(
                existing.copy(
                    type = type,
                    amount = amount,
                    category = category.trim().ifBlank { defaultCategory },
                    description = description.trim().ifBlank { defaultDesc },
                    date = date.format(isoDateFormatter)
                )
            )
        }
    }

    class Factory(private val transactionDao: TransactionDao) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FinanceViewModel(transactionDao) as T
        }
    }
}
