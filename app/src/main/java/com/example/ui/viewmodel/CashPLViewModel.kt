package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.dao.TransactionDao
import com.example.data.db.entities.TransactionEntity
import com.example.data.db.entities.TransactionType
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

data class TransactionSummary(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netProfitLoss: Double = 0.0,
    val notes500TotalCount: Int = 0,
    val notes1000TotalCount: Int = 0,
    val notes5000TotalCount: Int = 0,
    val transactionCount: Int = 0
)

enum class ReportPeriod {
    TODAY,
    THIS_WEEK,
    THIS_MONTH,
    THIS_YEAR,
    WEEK,
    MONTH,
    YEAR
}

class CashPLViewModel(private val transactionDao: TransactionDao) : ViewModel() {
    val allTransactions: StateFlow<List<TransactionEntity>> = transactionDao.getAllTransactionsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.TODAY)

    private val _selectedDayOfWeek = MutableStateFlow(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    val selectedDayOfWeek = _selectedDayOfWeek.asStateFlow()

    private val _selectedMonthDate = MutableStateFlow(System.currentTimeMillis())
    val selectedMonthDate = _selectedMonthDate.asStateFlow()

    private val _selectedYearMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH))
    val selectedYearMonth = _selectedYearMonth.asStateFlow()

    fun setSelectedDayOfWeek(day: Int) { _selectedDayOfWeek.value = day }
    fun setSelectedMonthDate(timestamp: Long) { _selectedMonthDate.value = timestamp }
    fun setSelectedYearMonth(month: Int) { _selectedYearMonth.value = month }


    val selectedReportPeriod: StateFlow<ReportPeriod> = _selectedReportPeriod.asStateFlow()

    fun setReportPeriod(period: ReportPeriod) {
        _selectedReportPeriod.value = period
    }

    val todaySummary: StateFlow<TransactionSummary> = allTransactions.map { list ->
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        val filtered = list.filter { it.timestamp >= startOfDay }
        calculateSummary(filtered)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionSummary())

    val weekSummary: StateFlow<TransactionSummary> = combine(allTransactions, _selectedDayOfWeek) { list, selectedDay ->
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, selectedDay)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.clear(Calendar.MINUTE)
        cal.clear(Calendar.SECOND)
        cal.clear(Calendar.MILLISECOND)
        val startOfDay = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val endOfDay = cal.timeInMillis
        val filtered = list.filter { it.timestamp in startOfDay until endOfDay }
        calculateSummary(filtered)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionSummary())

    val monthSummary: StateFlow<TransactionSummary> = combine(allTransactions, _selectedMonthDate) { list, selectedTimestamp ->
        val cal = Calendar.getInstance()
        cal.timeInMillis = selectedTimestamp
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.clear(Calendar.MINUTE)
        cal.clear(Calendar.SECOND)
        cal.clear(Calendar.MILLISECOND)
        val startOfDay = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val endOfDay = cal.timeInMillis
        val filtered = list.filter { it.timestamp in startOfDay until endOfDay }
        calculateSummary(filtered)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionSummary())

    val yearSummary: StateFlow<TransactionSummary> = combine(allTransactions, _selectedYearMonth) { list, selectedMonth ->
        val cal = Calendar.getInstance()
        cal.set(Calendar.MONTH, selectedMonth)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.clear(Calendar.MINUTE)
        cal.clear(Calendar.SECOND)
        cal.clear(Calendar.MILLISECOND)
        val startOfMonth = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val endOfMonth = cal.timeInMillis
        val filtered = list.filter { it.timestamp in startOfMonth until endOfMonth }
        calculateSummary(filtered)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionSummary())

    fun addExpense(
        amount: Double,
        category: String,
        notes: String,
        paymentMethod: String = "Cash",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val entity = TransactionEntity(
                type = TransactionType.EXPENSE,
                totalAmount = amount,
                timestamp = System.currentTimeMillis(),
                category = category,
                notes = notes
            )
            transactionDao.insertTransaction(entity)
            onSuccess()
        }
    }

    fun addDenominationIncome(
        amount: Double,
        category: String,
        notes: String,
        notes500Count: Int,
        notes1000Count: Int,
        notes5000Count: Int,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val entity = TransactionEntity(
                type = TransactionType.INCOME,
                totalAmount = amount,
                timestamp = System.currentTimeMillis(),
                category = category,
                notes = notes,
                notes500Count = notes500Count,
                notes1000Count = notes1000Count,
                notes5000Count = notes5000Count
            )
            transactionDao.insertTransaction(entity)
            onSuccess()
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            transactionDao.deleteTransaction(id)
        }
    }

    private fun calculateSummary(list: List<TransactionEntity>): TransactionSummary {
        var income = 0.0
        var expense = 0.0
        var n500 = 0
        var n1000 = 0
        var n5000 = 0

        for (tx in list) {
            if (tx.type == TransactionType.INCOME) {
                income += tx.totalAmount
                n500 += tx.notes500Count
                n1000 += tx.notes1000Count
                n5000 += tx.notes5000Count
            } else {
                expense += tx.totalAmount
            }
        }

        return TransactionSummary(
            totalIncome = income,
            totalExpense = expense,
            netProfitLoss = income - expense,
            notes500TotalCount = n500,
            notes1000TotalCount = n1000,
            notes5000TotalCount = n5000,
            transactionCount = list.size
        )
    }
}

class CashPLViewModelFactory(private val dao: TransactionDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CashPLViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CashPLViewModel(dao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
