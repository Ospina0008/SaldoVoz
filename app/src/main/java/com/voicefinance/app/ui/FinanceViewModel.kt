package com.voicefinance.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.voicefinance.app.data.local.CategorySummary
import com.voicefinance.app.data.local.DayActivityMarker
import com.voicefinance.app.data.local.TransactionDao
import com.voicefinance.app.data.local.TransactionEntity
import com.voicefinance.app.service.VoiceWakeWordService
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
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val availableBalance: Double = 0.0,
    val allTimeSavedMoney: Double = 0.0,
    val dedicatedSavingsFund: Double = 0.0,
    val activeDayMarkers: Map<String, DayActivityMarker> = emptyMap(),
    val selectedDayTransactions: List<TransactionEntity> = emptyList(),
    val monthlyTransactions: List<TransactionEntity> = emptyList(),
    val monthlyCategorySummaries: List<CategorySummary> = emptyList(),
    val serviceStatus: VoiceWakeWordService.ServiceStatus = VoiceWakeWordService.ServiceStatus()
)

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
        val markers: Map<String, DayActivityMarker>,
        val monthlyTransactions: List<TransactionEntity>,
        val categorySummaries: List<CategorySummary>
    )

    private data class SavingsMetrics(
        val allTimeSavedMoney: Double,
        val dedicatedSavingsFund: Double
    )

    private val monthlyMetricsFlow = selectedYearMonthFlow.flatMapLatest { ym ->
        val prefix = ym.format(monthPrefixFormatter)
        val coreTotalsFlow = combine(
            transactionDao.observeMonthlyIncome(prefix),
            transactionDao.observeMonthlyExpense(prefix),
            transactionDao.observeMonthlyAvailableBalance(prefix),
            transactionDao.observeActiveDaysInMonth(prefix)
        ) { income, expense, balance, markersList ->
            Triple(income, expense, balance) to markersList.associateBy { it.date }
        }

        combine(
            coreTotalsFlow,
            transactionDao.observeMonthlyTransactions(prefix),
            transactionDao.observeMonthlyCategorySummaries(prefix)
        ) { (totals, markers), monthlyTx, categories ->
            MonthlyMetrics(
                yearMonth = ym,
                income = totals.first,
                expense = totals.second,
                balance = totals.third,
                markers = markers,
                monthlyTransactions = monthlyTx,
                categorySummaries = categories
            )
        }
    }

    private val savingsMetricsFlow = combine(
        transactionDao.observeAllTimeSavedMoney(),
        transactionDao.observeDedicatedSavingsFund()
    ) { allTimeSaved, dedicatedFund ->
        SavingsMetrics(
            allTimeSavedMoney = allTimeSaved,
            dedicatedSavingsFund = dedicatedFund
        )
    }

    private val selectedDayTransactionsFlow = selectedDateFlow.flatMapLatest { date ->
        val isoDate = date.format(isoDateFormatter)
        transactionDao.observeTransactionsByDate(isoDate)
    }

    val uiState: StateFlow<FinanceDashboardUiState> = combine(
        monthlyMetricsFlow,
        savingsMetricsFlow,
        selectedDateFlow,
        selectedDayTransactionsFlow,
        VoiceWakeWordService.serviceStatus
    ) { monthly, savings, selectedDate, dayTransactions, serviceStatus ->
        FinanceDashboardUiState(
            selectedYearMonth = monthly.yearMonth,
            selectedDate = selectedDate,
            monthlyIncome = monthly.income,
            monthlyExpense = monthly.expense,
            availableBalance = monthly.balance,
            allTimeSavedMoney = savings.allTimeSavedMoney,
            dedicatedSavingsFund = savings.dedicatedSavingsFund,
            activeDayMarkers = monthly.markers,
            selectedDayTransactions = dayTransactions,
            monthlyTransactions = monthly.monthlyTransactions,
            monthlyCategorySummaries = monthly.categorySummaries,
            serviceStatus = serviceStatus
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

    fun addManualTransaction(
        type: String,
        amount: Double,
        category: String,
        description: String,
        date: LocalDate
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            transactionDao.insertTransaction(
                TransactionEntity(
                    type = type,
                    amount = amount,
                    category = category.trim().ifBlank { "General" },
                    description = description.trim().ifBlank { "Registro manual" },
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
