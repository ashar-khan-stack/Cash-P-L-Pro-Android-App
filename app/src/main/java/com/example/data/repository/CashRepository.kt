package com.example.data.repository

import com.example.data.db.dao.TransactionDao
import com.example.data.db.entities.TransactionEntity
import com.example.data.db.entities.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

data class PeriodSummary(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netProfitLoss: Double = 0.0,
    val notes500TotalCount: Int = 0,
    val notes1000TotalCount: Int = 0,
    val notes5000TotalCount: Int = 0,
    val transactionCount: Int = 0
)

class CashRepository(private val transactionDao: TransactionDao) {

    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactionsFlow()

    suspend fun addDenominationIncome(
        notes500Count: Int,
        notes1000Count: Int,
        notes5000Count: Int,
        notes: String = "",
        timestamp: Long = System.currentTimeMillis()
    ): Long {
        val total = (notes500Count * 500.0) + (notes1000Count * 1000.0) + (notes5000Count * 5000.0)
        val transaction = TransactionEntity(
            type = TransactionType.INCOME,
            totalAmount = total,
            timestamp = timestamp,
            category = "Cash Income",
            notes = notes,
            notes500Count = notes500Count,
            notes1000Count = notes1000Count,
            notes5000Count = notes5000Count
        )
        return transactionDao.insertTransaction(transaction)
    }

    suspend fun addExpense(
        amount: Double,
        category: String,
        notes: String = "",
        timestamp: Long = System.currentTimeMillis()
    ): Long {
        val transaction = TransactionEntity(
            type = TransactionType.EXPENSE,
            totalAmount = amount,
            timestamp = timestamp,
            category = category,
            notes = notes
        )
        return transactionDao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteTransaction(id)
    }

    fun getSummaryForRange(startTimeMs: Long, endTimeMs: Long): Flow<PeriodSummary> {
        return transactionDao.getTransactionsInRangeFlow(startTimeMs, endTimeMs).map { list ->
            calculateSummary(list)
        }
    }

    suspend fun getSummaryForRangeSync(startTimeMs: Long, endTimeMs: Long): PeriodSummary {
        val list = transactionDao.getTransactionsInRange(startTimeMs, endTimeMs)
        return calculateSummary(list)
    }

    private fun calculateSummary(list: List<TransactionEntity>): PeriodSummary {
        var income = 0.0
        var expense = 0.0
        var c500 = 0
        var c1000 = 0
        var c5000 = 0

        for (tx in list) {
            if (tx.type == TransactionType.INCOME) {
                income += tx.totalAmount
                c500 += tx.notes500Count
                c1000 += tx.notes1000Count
                c5000 += tx.notes5000Count
            } else {
                expense += tx.totalAmount
            }
        }

        return PeriodSummary(
            totalIncome = income,
            totalExpense = expense,
            netProfitLoss = income - expense,
            notes500TotalCount = c500,
            notes1000TotalCount = c1000,
            notes5000TotalCount = c5000,
            transactionCount = list.size
        )
    }

    companion object {
        fun getTodayRange(): Pair<Long, Long> {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val end = cal.timeInMillis - 1
            return Pair(start, end)
        }

        fun getThisWeekRange(): Pair<Long, Long> {
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val start = cal.timeInMillis
            cal.add(Calendar.WEEK_OF_YEAR, 1)
            val end = cal.timeInMillis - 1
            return Pair(start, end)
        }

        fun getThisMonthRange(): Pair<Long, Long> {
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val start = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val end = cal.timeInMillis - 1
            return Pair(start, end)
        }

        fun getThisYearRange(): Pair<Long, Long> {
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val start = cal.timeInMillis
            cal.add(Calendar.YEAR, 1)
            val end = cal.timeInMillis - 1
            return Pair(start, end)
        }
    }
}
