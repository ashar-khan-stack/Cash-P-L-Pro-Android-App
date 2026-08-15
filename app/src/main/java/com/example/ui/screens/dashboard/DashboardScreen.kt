package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.entities.TransactionEntity
import com.example.data.db.entities.TransactionType
import com.example.ui.components.ChartBarData
import com.example.ui.components.FinancialBarChart
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.CashPLViewModel
import com.example.ui.viewmodel.TransactionSummary
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: CashPLViewModel,
    authViewModel: AuthViewModel,
    onNavigateToIncome: () -> Unit,
    onNavigateToExpense: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    unreadNotificationCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val todaySummary by viewModel.todaySummary.collectAsState()
    val monthSummary by viewModel.monthSummary.collectAsState()
    val weekSummary by viewModel.weekSummary.collectAsState()
    val yearSummary by viewModel.yearSummary.collectAsState()
    val recentTransactions by viewModel.allTransactions.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()

    val calendar = Calendar.getInstance()
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour in 5..11 -> "Good Morning"
        hour in 12..17 -> "Good Afternoon"
        else -> "Good Evening"
    }
    val rawName = authUiState.currentUser?.fullName ?: ""
    val userName = if (rawName.isNotBlank()) {
        rawName.trim().split(" ").firstOrNull() ?: rawName
    } else {
        "User"
    }

    val totalSummary = remember(recentTransactions) {
        var income = 0.0
        var expense = 0.0
        var notes500 = 0
        var notes1000 = 0
        var notes5000 = 0
        for (tx in recentTransactions) {
            if (tx.type == TransactionType.INCOME) {
                income += tx.totalAmount
                notes500 += tx.notes500Count
                notes1000 += tx.notes1000Count
                notes5000 += tx.notes5000Count
            } else {
                expense += tx.totalAmount
            }
        }
        TransactionSummary(
            totalIncome = income,
            totalExpense = expense,
            netProfitLoss = income - expense,
            notes500TotalCount = notes500,
            notes1000TotalCount = notes1000,
            notes5000TotalCount = notes5000,
            transactionCount = recentTransactions.size
        )
    }

    var chartPeriod by remember { mutableStateOf("Week") }
    var isPeriodDropdownExpanded by remember { mutableStateOf(false) }
    var transactionToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    if (transactionToDelete != null) {
        val tx = transactionToDelete!!
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            title = {
                Text(
                    text = "Delete Transaction",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this ${if (tx.type == TransactionType.INCOME) "income" else "expense"} entry of Rs. ${String.format(Locale.US, "%,.0f", tx.totalAmount)}?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTransaction(tx.id)
                        transactionToDelete = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = Color(0xFFEF4444),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { transactionToDelete = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    val chartData = remember(recentTransactions, chartPeriod) {
        val cal = Calendar.getInstance()
        when (chartPeriod) {
            "Today" -> {
                val hourFormat = SimpleDateFormat("ha", Locale.US)
                val hours = listOf(8, 11, 14, 17, 20, 23)
                hours.map { targetHour ->
                    val income = recentTransactions.filter {
                        val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        c.get(Calendar.HOUR_OF_DAY) in (targetHour - 3)..targetHour && it.type == TransactionType.INCOME
                    }.sumOf { it.totalAmount }
                    val expense = recentTransactions.filter {
                        val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        c.get(Calendar.HOUR_OF_DAY) in (targetHour - 3)..targetHour && it.type == TransactionType.EXPENSE
                    }.sumOf { it.totalAmount }
                    cal.set(Calendar.HOUR_OF_DAY, targetHour)
                    ChartBarData(hourFormat.format(cal.time), income, expense)
                }
            }
            "Month" -> {
                val weeks = listOf("W1", "W2", "W3", "W4")
                val nowMonth = cal.get(Calendar.MONTH)
                val nowYear = cal.get(Calendar.YEAR)
                weeks.mapIndexed { idx, label ->
                    val startDay = idx * 7 + 1
                    val endDay = if (idx == 3) 31 else (idx + 1) * 7
                    val income = recentTransactions.filter {
                        val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        c.get(Calendar.MONTH) == nowMonth && c.get(Calendar.YEAR) == nowYear &&
                                c.get(Calendar.DAY_OF_MONTH) in startDay..endDay && it.type == TransactionType.INCOME
                    }.sumOf { it.totalAmount }
                    val expense = recentTransactions.filter {
                        val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        c.get(Calendar.MONTH) == nowMonth && c.get(Calendar.YEAR) == nowYear &&
                                c.get(Calendar.DAY_OF_MONTH) in startDay..endDay && it.type == TransactionType.EXPENSE
                    }.sumOf { it.totalAmount }
                    ChartBarData(label, income, expense)
                }
            }
            "Year" -> {
                val months = listOf("Jan", "Mar", "May", "Jul", "Sep", "Nov")
                val monthIndices = listOf(Calendar.JANUARY, Calendar.MARCH, Calendar.MAY, Calendar.JULY, Calendar.SEPTEMBER, Calendar.NOVEMBER)
                val nowYear = cal.get(Calendar.YEAR)
                months.mapIndexed { idx, label ->
                    val mIdx = monthIndices[idx]
                    val income = recentTransactions.filter {
                        val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        c.get(Calendar.YEAR) == nowYear && (c.get(Calendar.MONTH) == mIdx || c.get(Calendar.MONTH) == mIdx + 1) && it.type == TransactionType.INCOME
                    }.sumOf { it.totalAmount }
                    val expense = recentTransactions.filter {
                        val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        c.get(Calendar.YEAR) == nowYear && (c.get(Calendar.MONTH) == mIdx || c.get(Calendar.MONTH) == mIdx + 1) && it.type == TransactionType.EXPENSE
                    }.sumOf { it.totalAmount }
                    ChartBarData(label, income, expense)
                }
            }
            else -> { // "Week" default
                val dayFormat = SimpleDateFormat("EEE", Locale.US)
                val days = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY)
                days.map { dayOfWeek ->
                    cal.set(Calendar.DAY_OF_WEEK, dayOfWeek)
                    val label = dayFormat.format(cal.time)
                    val income = recentTransactions.filter {
                        val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        c.get(Calendar.DAY_OF_WEEK) == dayOfWeek && it.type == TransactionType.INCOME
                    }.sumOf { it.totalAmount }
                    val expense = recentTransactions.filter {
                        val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        c.get(Calendar.DAY_OF_WEEK) == dayOfWeek && it.type == TransactionType.EXPENSE
                    }.sumOf { it.totalAmount }
                    ChartBarData(label, income, expense)
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            // 1. TOP APP BAR / GREETING
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = greeting,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF64748B)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = userName,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onNavigateToNotifications,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .testTag("notification_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge(containerColor = Color(0xFFEF4444)) {
                                            Text(unreadNotificationCount.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color(0xFF334155),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. HERO TOTAL PROFIT / BALANCE CARD
            item {
                val isProfit = todaySummary.netProfitLoss >= 0
                val primaryGradient = Brush.linearGradient(
                    colors = if (isProfit) {
                        listOf(Color(0xFF0F5132), Color(0xFF198754), Color(0xFF10B981))
                    } else {
                        listOf(Color(0xFF842029), Color(0xFFDC3545), Color(0xFFEF4444))
                    }
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 4.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(primaryGradient)
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Today's Net Cash Flow",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = if (isProfit) "PROFIT" else "DEFICIT",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Rs. ${String.format(Locale.US, "%,.0f", todaySummary.netProfitLoss)}",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            // Sub-row: Today Income & Today Expense
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(Color(0xFF34D399), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Today Income",
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Rs. ${String.format(Locale.US, "%,.0f", todaySummary.totalIncome)}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(32.dp)
                                        .background(Color.White.copy(alpha = 0.25f))
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(Color(0xFFF87171), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Today Expense",
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Rs. ${String.format(Locale.US, "%,.0f", todaySummary.totalExpense)}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. QUICK ACTION BUTTONS (ADD INCOME / ADD EXPENSE)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onNavigateToIncome,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("add_income_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Income",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Button(
                        onClick = onNavigateToExpense,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("add_expense_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RemoveCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Expense",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // 4. PERIOD SUMMARY CARDS (TODAY / WEEK / MONTH / ALL-TIME)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Summary Overview",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            TextButton(onClick = onNavigateToReports) {
                                Text(
                                    text = "Full Report >",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryStatBox(
                                modifier = Modifier.weight(1f),
                                label = "This Week",
                                amount = weekSummary.netProfitLoss,
                                isPositive = weekSummary.netProfitLoss >= 0
                            )
                            SummaryStatBox(
                                modifier = Modifier.weight(1f),
                                label = "This Month",
                                amount = monthSummary.netProfitLoss,
                                isPositive = monthSummary.netProfitLoss >= 0
                            )
                            SummaryStatBox(
                                modifier = Modifier.weight(1f),
                                label = "This Year",
                                amount = yearSummary.netProfitLoss,
                                isPositive = yearSummary.netProfitLoss >= 0
                            )
                        }
                    }
                }
            }

            // 5. DENOMINATION BREAKDOWN (Rs. 500, 1000, 5000)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cash Denominations In-Hand",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DenominationStatChip(
                                modifier = Modifier.weight(1f),
                                noteValue = "500",
                                count = totalSummary.notes500TotalCount,
                                color = Color(0xFF0284C7)
                            )
                            DenominationStatChip(
                                modifier = Modifier.weight(1f),
                                noteValue = "1,000",
                                count = totalSummary.notes1000TotalCount,
                                color = Color(0xFF8B5CF6)
                            )
                            DenominationStatChip(
                                modifier = Modifier.weight(1f),
                                noteValue = "5,000",
                                count = totalSummary.notes5000TotalCount,
                                color = Color(0xFFD97706)
                            )
                        }
                    }
                }
            }

            // 6. FINANCIAL BAR CHART SECTION
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Financial Analytics",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )

                        Box {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.clickable { isPeriodDropdownExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = chartPeriod,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF334155)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Select period",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = isPeriodDropdownExpanded,
                                onDismissRequest = { isPeriodDropdownExpanded = false }
                            ) {
                                listOf("Today", "Week", "Month", "Year").forEach { period ->
                                    DropdownMenuItem(
                                        text = { Text(period) },
                                        onClick = {
                                            chartPeriod = period
                                            isPeriodDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FinancialBarChart(
                        title = "$chartPeriod Income vs Expense",
                        dataList = chartData
                    )
                }
            }

            // 7. RECENT TRANSACTIONS HEADER
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Transactions",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "${recentTransactions.size} Total",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                }
            }

            // 8. RECENT TRANSACTIONS ITEMS
            if (recentTransactions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No Transactions Recorded",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF334155)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap 'Add Income' or 'Add Expense' to get started",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(recentTransactions.take(8), key = { it.id }) { transaction ->
                    TransactionItemCard(
                        transaction = transaction,
                        onClick = onNavigateToReports,
                        onDelete = { transactionToDelete = transaction }
                    )
                }
            }
        }
    }
}

@Composable
fun SummaryStatBox(
    modifier: Modifier = Modifier,
    label: String,
    amount: Double,
    isPositive: Boolean
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color(0xFF64748B),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Rs. ${String.format(Locale.US, "%,.0f", amount)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isPositive) Color(0xFF10B981) else Color(0xFFEF4444),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DenominationStatChip(
    modifier: Modifier = Modifier,
    noteValue: String,
    count: Int,
    color: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Rs. $noteValue",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$count Notes",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
        }
    }
}

@Composable
fun TransactionItemCard(
    transaction: TransactionEntity,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val isIncome = transaction.type == TransactionType.INCOME
    val accentColor = if (isIncome) Color(0xFF10B981) else Color(0xFFEF4444)
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    val formattedDate = remember(transaction.timestamp) { dateFormat.format(Date(transaction.timestamp)) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 0.5.dp,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.category,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDate,
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )
                if (isIncome && (transaction.notes500Count > 0 || transaction.notes1000Count > 0 || transaction.notes5000Count > 0)) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "500x${transaction.notes500Count} | 1000x${transaction.notes1000Count} | 5000x${transaction.notes5000Count}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isIncome) "+" else "-"}Rs. ${String.format(Locale.US, "%,.0f", transaction.totalAmount)}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                if (transaction.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = transaction.notes,
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onDelete != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_transaction_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete Transaction",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
