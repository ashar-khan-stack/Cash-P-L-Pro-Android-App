package com.example.ui.screens.compare

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.entities.TransactionEntity
import com.example.data.db.entities.TransactionType
import com.example.ui.theme.*
import com.example.ui.viewmodel.CashPLViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.max

enum class CompareMode(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

data class PeriodSummary(
    val label: String,
    val dateRangeLabel: String,
    val income: Double,
    val expense: Double,
    val net: Double,
    val count: Int
)

enum class MetricTrend {
    IMPROVED,
    DECLINED,
    NEUTRAL,
    NEW
}

data class ChangeMetric(
    val percentageText: String,
    val trend: MetricTrend,
    val rawPercentage: Double?
)

data class MonthComparisonItem(
    val monthName: String,
    val monthIndex: Int,
    val currentIncome: Double,
    val currentExpense: Double,
    val previousIncome: Double,
    val previousExpense: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    viewModel: CashPLViewModel,
    modifier: Modifier = Modifier
) {
    val allTransactions by viewModel.allTransactions.collectAsState()

    var selectedMode by remember { mutableStateOf(CompareMode.DAY) }

    // Selected dates for each mode
    var selectedDayCalendar by remember {
        mutableStateOf(Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        })
    }

    var selectedWeekCalendar by remember {
        mutableStateOf(Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        })
    }

    var selectedMonthYear by remember {
        mutableStateOf(Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        })
    }

    var selectedYear by remember {
        mutableStateOf(Calendar.getInstance().get(Calendar.YEAR))
    }

    // Dialog state controllers
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showMonthPickerDialog by remember { mutableStateOf(false) }
    var showYearDropdown by remember { mutableStateOf(false) }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val dayDateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    val monthYearFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }

    // Compute period comparisons dynamically based on selectedMode
    val (currentSummary, previousSummary, monthlyBreakdown) = remember(
        allTransactions,
        selectedMode,
        selectedDayCalendar.timeInMillis,
        selectedWeekCalendar.timeInMillis,
        selectedMonthYear.timeInMillis,
        selectedYear
    ) {
        calculateComparisonData(
            transactions = allTransactions,
            mode = selectedMode,
            dayCal = selectedDayCalendar,
            weekCal = selectedWeekCalendar,
            monthCal = selectedMonthYear,
            year = selectedYear
        )
    }

    // Metric changes
    val incomeChange = remember(currentSummary.income, previousSummary.income) {
        computeChangeMetric(current = currentSummary.income, previous = previousSummary.income, isExpense = false)
    }
    val expenseChange = remember(currentSummary.expense, previousSummary.expense) {
        computeChangeMetric(current = currentSummary.expense, previous = previousSummary.expense, isExpense = true)
    }
    val netChange = remember(currentSummary.net, previousSummary.net) {
        computeChangeMetric(current = currentSummary.net, previous = previousSummary.net, isExpense = false)
    }

    val isDatabaseEmpty = allTransactions.isEmpty()

    Scaffold(
        topBar = {
            Surface(
                color = EmeraldPrimary,
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CompareArrows,
                                contentDescription = "Compare",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Financial Comparison",
                                fontSize = 22.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = selectedMode.label.uppercase(),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Real-time performance analytics vs previous period",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Serif,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        },
        containerColor = LightBackground
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .testTag("compare_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Mode Selector Tabs [ Day | Week | Month | Year ]
            item(key = "mode_selector") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompareMode.values().forEach { mode ->
                            val isSelected = selectedMode == mode
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) EmeraldPrimary else Color(0xFFF1F5F9),
                                animationSpec = tween(180)
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (isSelected) Color.White else Color(0xFF475569),
                                animationSpec = tween(180)
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bgColor)
                                    .clickable { selectedMode = mode }
                                    .testTag("compare_mode_${mode.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }

            // 2. Period Navigation & Date Picker Controller
            item(key = "period_selector") {
                PeriodSelectorCard(
                    mode = selectedMode,
                    dayCal = selectedDayCalendar,
                    weekCal = selectedWeekCalendar,
                    monthCal = selectedMonthYear,
                    year = selectedYear,
                    dayFormatter = dayDateFormatter,
                    monthFormatter = monthYearFormatter,
                    onPrevious = {
                        when (selectedMode) {
                            CompareMode.DAY -> {
                                selectedDayCalendar = (selectedDayCalendar.clone() as Calendar).apply {
                                    add(Calendar.DAY_OF_YEAR, -1)
                                }
                            }
                            CompareMode.WEEK -> {
                                selectedWeekCalendar = (selectedWeekCalendar.clone() as Calendar).apply {
                                    add(Calendar.WEEK_OF_YEAR, -1)
                                }
                            }
                            CompareMode.MONTH -> {
                                selectedMonthYear = (selectedMonthYear.clone() as Calendar).apply {
                                    add(Calendar.MONTH, -1)
                                }
                            }
                            CompareMode.YEAR -> {
                                selectedYear -= 1
                            }
                        }
                    },
                    onNext = {
                        when (selectedMode) {
                            CompareMode.DAY -> {
                                selectedDayCalendar = (selectedDayCalendar.clone() as Calendar).apply {
                                    add(Calendar.DAY_OF_YEAR, 1)
                                }
                            }
                            CompareMode.WEEK -> {
                                selectedWeekCalendar = (selectedWeekCalendar.clone() as Calendar).apply {
                                    add(Calendar.WEEK_OF_YEAR, 1)
                                }
                            }
                            CompareMode.MONTH -> {
                                selectedMonthYear = (selectedMonthYear.clone() as Calendar).apply {
                                    add(Calendar.MONTH, 1)
                                }
                            }
                            CompareMode.YEAR -> {
                                selectedYear += 1
                            }
                        }
                    },
                    onOpenPicker = {
                        when (selectedMode) {
                            CompareMode.DAY, CompareMode.WEEK -> showDatePickerDialog = true
                            CompareMode.MONTH -> showMonthPickerDialog = true
                            CompareMode.YEAR -> showYearDropdown = true
                        }
                    }
                )
            }

            if (isDatabaseEmpty) {
                // Empty database notice
                item(key = "empty_database_notice") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No Financial Data Available",
                                fontSize = 18.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "No financial data available for comparison. Record transactions in Income or Expense to view performance analytics.",
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Serif,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                if (currentSummary.count == 0 && previousSummary.count == 0) {
                    item(key = "empty_period_notice") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFBEB),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE68A))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ℹ️",
                                    fontSize = 18.sp,
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                                Text(
                                    text = "No transactions found for this period or the comparison period.",
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Serif,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }
                }

                // 3. Performance Summary Card (Top Highlight)
                item(key = "performance_summary_card") {
                    PerformanceSummaryCard(
                        current = currentSummary,
                        previous = previousSummary,
                        netChange = netChange,
                        incomeChange = incomeChange,
                        expenseChange = expenseChange,
                        numberFormat = numberFormat
                    )
                }

                // 4. Comparison Cards (Current Period vs Previous Period)
                item(key = "period_breakdown_cards") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Period Breakdown",
                            fontSize = 16.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            modifier = Modifier.padding(start = 4.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PeriodDetailCard(
                                modifier = Modifier.weight(1f),
                                title = currentSummary.label,
                                subtitle = currentSummary.dateRangeLabel,
                                summary = currentSummary,
                                isCurrent = true,
                                numberFormat = numberFormat
                            )

                            PeriodDetailCard(
                                modifier = Modifier.weight(1f),
                                title = previousSummary.label,
                                subtitle = previousSummary.dateRangeLabel,
                                summary = previousSummary,
                                isCurrent = false,
                                numberFormat = numberFormat
                            )
                        }
                    }
                }

                // 5. Comparison Financial Chart
                item(key = "comparison_chart") {
                    ComparisonBarChart(
                        current = currentSummary,
                        previous = previousSummary,
                        numberFormat = numberFormat
                    )
                }

                // 6. Year Mode: 12-Month Breakdown Chart
                if (selectedMode == CompareMode.YEAR && monthlyBreakdown.isNotEmpty()) {
                    item(key = "yearly_monthly_breakdown") {
                        YearlyMonthlyComparisonChart(
                            currentYear = selectedYear,
                            previousYear = selectedYear - 1,
                            monthlyData = monthlyBreakdown,
                            numberFormat = numberFormat
                        )
                    }
                }
            }
        }
    }

    // Material 3 Date Picker Dialog for Day / Week
    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (selectedMode == CompareMode.DAY) {
                selectedDayCalendar.timeInMillis
            } else {
                selectedWeekCalendar.timeInMillis
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            if (selectedMode == CompareMode.DAY) {
                                selectedDayCalendar = Calendar.getInstance().apply {
                                    timeInMillis = millis
                                    set(Calendar.HOUR_OF_DAY, 0)
                                    set(Calendar.MINUTE, 0)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                            } else {
                                selectedWeekCalendar = Calendar.getInstance().apply {
                                    timeInMillis = millis
                                    firstDayOfWeek = Calendar.MONDAY
                                    set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                                    set(Calendar.HOUR_OF_DAY, 0)
                                    set(Calendar.MINUTE, 0)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                            }
                        }
                        showDatePickerDialog = false
                    }
                ) {
                    Text("Select", color = EmeraldPrimary, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("Cancel", color = Color(0xFF64748B), fontFamily = FontFamily.Serif)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Month & Year Picker Dialog
    if (showMonthPickerDialog) {
        MonthYearPickerDialog(
            initialCalendar = selectedMonthYear,
            onDismiss = { showMonthPickerDialog = false },
            onConfirm = { newCal ->
                selectedMonthYear = newCal
                showMonthPickerDialog = false
            }
        )
    }

    // Year Dropdown Dialog / Bottom Sheet
    if (showYearDropdown) {
        YearSelectionDialog(
            currentYear = selectedYear,
            onDismiss = { showYearDropdown = false },
            onSelectYear = { year ->
                selectedYear = year
                showYearDropdown = false
            }
        )
    }
}

// ---------------------------------------------------------------------------------
// Sub-Components
// ---------------------------------------------------------------------------------

@Composable
fun PeriodSelectorCard(
    mode: CompareMode,
    dayCal: Calendar,
    weekCal: Calendar,
    monthCal: Calendar,
    year: Int,
    dayFormatter: SimpleDateFormat,
    monthFormatter: SimpleDateFormat,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit
) {
    val displayLabel = remember(mode, dayCal.timeInMillis, weekCal.timeInMillis, monthCal.timeInMillis, year) {
        when (mode) {
            CompareMode.DAY -> {
                val now = Calendar.getInstance()
                if (isSameDay(now, dayCal)) {
                    "Today (${dayFormatter.format(dayCal.time)})"
                } else {
                    dayFormatter.format(dayCal.time)
                }
            }
            CompareMode.WEEK -> {
                val endCal = (weekCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 6)
                }
                val startFmt = SimpleDateFormat("MMM dd", Locale.getDefault()).format(weekCal.time)
                val endFmt = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(endCal.time)
                "$startFmt - $endFmt"
            }
            CompareMode.MONTH -> monthFormatter.format(monthCal.time)
            CompareMode.YEAR -> "Year $year"
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("period_prev_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Previous Period",
                    tint = EmeraldPrimary
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF8FAFC),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .clickable { onOpenPicker() }
                    .testTag("period_picker_trigger")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (mode) {
                            CompareMode.DAY -> Icons.Default.CalendarToday
                            CompareMode.WEEK -> Icons.Default.DateRange
                            CompareMode.MONTH -> Icons.Default.CalendarMonth
                            CompareMode.YEAR -> Icons.Default.CalendarMonth
                        },
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = displayLabel,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("period_next_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Next Period",
                    tint = EmeraldPrimary
                )
            }
        }
    }
}

@Composable
fun PerformanceSummaryCard(
    current: PeriodSummary,
    previous: PeriodSummary,
    netChange: ChangeMetric,
    incomeChange: ChangeMetric,
    expenseChange: ChangeMetric,
    numberFormat: NumberFormat
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("performance_summary_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PERFORMANCE SUMMARY",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B),
                    letterSpacing = 0.5.sp
                )

                TrendBadge(change = netChange)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Net Profit",
                fontSize = 13.sp,
                fontFamily = FontFamily.Serif,
                color = Color(0xFF64748B)
            )

            Text(
                text = "Rs. ${numberFormat.format(current.net)}",
                fontSize = 28.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = if (current.net >= 0) Color(0xFF0F523B) else ExpenseRed
            )

            Text(
                text = "vs ${previous.label}: Rs. ${numberFormat.format(previous.net)}",
                fontSize = 12.sp,
                fontFamily = FontFamily.Serif,
                color = Color(0xFF94A3B8)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = Color(0xFFF1F5F9), thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Income summary column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Income",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF475569)
                        )
                        TrendBadge(change = incomeChange, compact = true)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Rs. ${numberFormat.format(current.income)}",
                        fontSize = 16.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen
                    )
                    Text(
                        text = "Prev: Rs. ${numberFormat.format(previous.income)}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Serif,
                        color = Color(0xFF94A3B8)
                    )
                }

                // Expense summary column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Expense",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF475569)
                        )
                        TrendBadge(change = expenseChange, compact = true)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Rs. ${numberFormat.format(current.expense)}",
                        fontSize = 16.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRed
                    )
                    Text(
                        text = "Prev: Rs. ${numberFormat.format(previous.expense)}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Serif,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }
    }
}

@Composable
fun TrendBadge(
    change: ChangeMetric,
    compact: Boolean = false
) {
    val (bgColor, contentColor, icon) = when (change.trend) {
        MetricTrend.IMPROVED -> Triple(IncomeGreenBg, IncomeGreen, Icons.Default.TrendingUp)
        MetricTrend.DECLINED -> Triple(ExpenseRedBg, ExpenseRed, Icons.Default.TrendingDown)
        MetricTrend.NEUTRAL -> Triple(Color(0xFFF1F5F9), Color(0xFF64748B), Icons.Default.TrendingFlat)
        MetricTrend.NEW -> Triple(EmeraldContainer, EmeraldPrimary, Icons.Default.TrendingUp)
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp)
            )
            Text(
                text = change.percentageText,
                fontSize = if (compact) 11.sp else 12.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
fun PeriodDetailCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    summary: PeriodSummary,
    isCurrent: Boolean,
    numberFormat: NumberFormat
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) Color(0xFFF0FDF4) else Color.White
        ),
        border = if (isCurrent) androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF86EFAC)) else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = title.uppercase(),
                fontSize = 12.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) EmeraldPrimary else Color(0xFF64748B)
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                fontFamily = FontFamily.Serif,
                color = Color(0xFF94A3B8),
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Income
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Income:", fontSize = 12.sp, fontFamily = FontFamily.Serif, color = Color(0xFF64748B))
                Text("Rs. ${numberFormat.format(summary.income)}", fontSize = 12.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, color = IncomeGreen)
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Expense
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Expense:", fontSize = 12.sp, fontFamily = FontFamily.Serif, color = Color(0xFF64748B))
                Text("Rs. ${numberFormat.format(summary.expense)}", fontSize = 12.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, color = ExpenseRed)
            }

            Spacer(modifier = Modifier.height(6.dp))
            Divider(color = Color(0xFFE2E8F0).copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(6.dp))

            // Net
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Net:", fontSize = 13.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                Text(
                    text = "Rs. ${numberFormat.format(summary.net)}",
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = if (summary.net >= 0) IncomeGreen else ExpenseRed
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Transaction Count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Entries:", fontSize = 11.sp, fontFamily = FontFamily.Serif, color = Color(0xFF94A3B8))
                Text("${summary.count}", fontSize = 11.sp, fontFamily = FontFamily.Serif, color = Color(0xFF475569))
            }
        }
    }
}

@Composable
fun ComparisonBarChart(
    current: PeriodSummary,
    previous: PeriodSummary,
    numberFormat: NumberFormat
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comparison_bar_chart"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Financial Comparison Chart",
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )

                // Legend
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendItem(color = IncomeGreen, label = "Income")
                    LegendItem(color = ExpenseRed, label = "Expense")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val maxVal = max(
                max(current.income, current.expense),
                max(previous.income, previous.expense)
            ).coerceAtLeast(100.0)

            // Custom Canvas Chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                val canvasWidth = size.width
                val canvasHeight = size.height
                val bottomLabelHeight = 30.dp.toPx()
                val chartHeight = canvasHeight - bottomLabelHeight

                // Draw horizontal guide lines
                val steps = 3
                for (i in 0..steps) {
                    val y = chartHeight * (1f - (i.toFloat() / steps))
                    drawLine(
                        color = Color(0xFFF1F5F9),
                        start = Offset(0f, y),
                        end = Offset(canvasWidth, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Two groups: Group 0 = Previous, Group 1 = Current
                val groupWidth = canvasWidth / 2f
                val barWidth = 32.dp.toPx()
                val barGap = 6.dp.toPx()

                // Draw Group 0 (Previous)
                val group0CenterX = groupWidth * 0.5f
                val prevIncomeH = ((previous.income / maxVal) * chartHeight).toFloat().coerceAtLeast(2f)
                val prevExpenseH = ((previous.expense / maxVal) * chartHeight).toFloat().coerceAtLeast(2f)

                // Previous Income Bar (with soft tint)
                drawRoundRect(
                    color = IncomeGreen.copy(alpha = 0.65f),
                    topLeft = Offset(group0CenterX - barWidth - (barGap / 2f), chartHeight - prevIncomeH),
                    size = Size(barWidth, prevIncomeH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Previous Expense Bar (with soft tint)
                drawRoundRect(
                    color = ExpenseRed.copy(alpha = 0.65f),
                    topLeft = Offset(group0CenterX + (barGap / 2f), chartHeight - prevExpenseH),
                    size = Size(barWidth, prevExpenseH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Draw Group 1 (Current)
                val group1CenterX = groupWidth * 1.5f
                val currIncomeH = ((current.income / maxVal) * chartHeight).toFloat().coerceAtLeast(2f)
                val currExpenseH = ((current.expense / maxVal) * chartHeight).toFloat().coerceAtLeast(2f)

                // Current Income Bar (solid)
                drawRoundRect(
                    color = IncomeGreen,
                    topLeft = Offset(group1CenterX - barWidth - (barGap / 2f), chartHeight - currIncomeH),
                    size = Size(barWidth, currIncomeH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Current Expense Bar (solid)
                drawRoundRect(
                    color = ExpenseRed,
                    topLeft = Offset(group1CenterX + (barGap / 2f), chartHeight - currExpenseH),
                    size = Size(barWidth, currExpenseH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // X-Axis Labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = previous.label,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = "(Previous)",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Serif,
                        color = Color(0xFF94A3B8)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = current.label,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                    Text(
                        text = "(Selected)",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Serif,
                        color = EmeraldPrimary.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
fun YearlyMonthlyComparisonChart(
    currentYear: Int,
    previousYear: Int,
    monthlyData: List<MonthComparisonItem>,
    numberFormat: NumberFormat
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("yearly_monthly_breakdown_chart"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "12-Month Breakdown ($currentYear)",
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Monthly income and expense performance",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Serif,
                        color = Color(0xFF64748B)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendItem(color = IncomeGreen, label = "Inc")
                    LegendItem(color = ExpenseRed, label = "Exp")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Find highest monthly value
            val maxMonthlyVal = monthlyData.maxOfOrNull {
                max(it.currentIncome, it.currentExpense)
            }?.coerceAtLeast(100.0) ?: 100.0

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                val canvasWidth = size.width
                val canvasHeight = size.height
                val bottomLabelHeight = 24.dp.toPx()
                val chartHeight = canvasHeight - bottomLabelHeight

                // Draw background grid lines
                for (i in 0..2) {
                    val y = chartHeight * (1f - (i.toFloat() / 2f))
                    drawLine(
                        color = Color(0xFFF1F5F9),
                        start = Offset(0f, y),
                        end = Offset(canvasWidth, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val monthSlotWidth = canvasWidth / 12f
                val barWidth = (monthSlotWidth * 0.35f).coerceAtMost(10.dp.toPx())
                val barGap = 2.dp.toPx()

                monthlyData.forEachIndexed { index, item ->
                    val centerX = (index * monthSlotWidth) + (monthSlotWidth / 2f)

                    val incH = ((item.currentIncome / maxMonthlyVal) * chartHeight).toFloat().coerceAtLeast(1f)
                    val expH = ((item.currentExpense / maxMonthlyVal) * chartHeight).toFloat().coerceAtLeast(1f)

                    // Income bar
                    drawRoundRect(
                        color = IncomeGreen,
                        topLeft = Offset(centerX - barWidth - (barGap / 2f), chartHeight - incH),
                        size = Size(barWidth, incH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )

                    // Expense bar
                    drawRoundRect(
                        color = ExpenseRed,
                        topLeft = Offset(centerX + (barGap / 2f), chartHeight - expH),
                        size = Size(barWidth, expH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Month Labels (Jan - Dec)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val shortMonths = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
                shortMonths.forEach { m ->
                    Text(
                        text = m,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontFamily = FontFamily.Serif,
            color = Color(0xFF64748B),
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------------
// Dialogs: Month/Year & Year Selection
// ---------------------------------------------------------------------------------

@Composable
fun MonthYearPickerDialog(
    initialCalendar: Calendar,
    onDismiss: () -> Unit,
    onConfirm: (Calendar) -> Unit
) {
    var selectedMonth by remember { mutableStateOf(initialCalendar.get(Calendar.MONTH)) }
    var selectedYear by remember { mutableStateOf(initialCalendar.get(Calendar.YEAR)) }

    val monthNames = remember {
        listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Month & Year",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Year Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedYear -= 1 }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Prev Year", tint = EmeraldPrimary)
                    }
                    Text(
                        text = "$selectedYear",
                        fontSize = 18.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    IconButton(onClick = { selectedYear += 1 }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next Year", tint = EmeraldPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3x4 Month Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0..3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0..2) {
                                val monthIndex = row * 3 + col
                                val isSelected = selectedMonth == monthIndex
                                val bgColor = if (isSelected) EmeraldPrimary else Color(0xFFF1F5F9)
                                val textColor = if (isSelected) Color.White else Color(0xFF334155)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bgColor)
                                        .clickable { selectedMonth = monthIndex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = monthNames[monthIndex],
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, selectedYear)
                        set(Calendar.MONTH, selectedMonth)
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onConfirm(cal)
                }
            ) {
                Text("Select", color = EmeraldPrimary, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF64748B), fontFamily = FontFamily.Serif)
            }
        }
    )
}

@Composable
fun YearSelectionDialog(
    currentYear: Int,
    onDismiss: () -> Unit,
    onSelectYear: (Int) -> Unit
) {
    val startYear = Calendar.getInstance().get(Calendar.YEAR)
    val yearList = remember { (startYear - 5..startYear + 5).toList().reversed() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Comparison Year",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                yearList.forEach { y ->
                    val isSelected = y == currentYear
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectYear(y) },
                        color = if (isSelected) EmeraldContainer else Color(0xFFF8FAFC)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$y",
                                fontSize = 16.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) EmeraldPrimary else Color(0xFF1E293B)
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = EmeraldPrimary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color(0xFF64748B), fontFamily = FontFamily.Serif)
            }
        }
    )
}

// ---------------------------------------------------------------------------------
// Pure Computation Helpers
// ---------------------------------------------------------------------------------

private fun calculateComparisonData(
    transactions: List<TransactionEntity>,
    mode: CompareMode,
    dayCal: Calendar,
    weekCal: Calendar,
    monthCal: Calendar,
    year: Int
): Triple<PeriodSummary, PeriodSummary, List<MonthComparisonItem>> {
    val dayFmt = SimpleDateFormat("MMM dd", Locale.getDefault())
    val monthYearFmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    when (mode) {
        CompareMode.DAY -> {
            // Selected Day range
            val curStart = (dayCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val curEnd = (dayCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            // Previous Day range
            val prevCal = (dayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            val prevStart = (prevCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val prevEnd = (prevCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val curList = transactions.filter { it.timestamp in curStart..curEnd }
            val prevList = transactions.filter { it.timestamp in prevStart..prevEnd }

            val now = Calendar.getInstance()
            val curLabel = if (isSameDay(now, dayCal)) "Today" else dayFmt.format(dayCal.time)
            val prevLabel = if (isSameDay(now, prevCal)) "Today" else if (isYesterday(now, prevCal)) "Yesterday" else dayFmt.format(prevCal.time)

            val curSummary = createSummary(curLabel, dayFmt.format(dayCal.time), curList)
            val prevSummary = createSummary(prevLabel, dayFmt.format(prevCal.time), prevList)

            return Triple(curSummary, prevSummary, emptyList())
        }

        CompareMode.WEEK -> {
            val curStartCal = (weekCal.clone() as Calendar).apply {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val curEndCal = (curStartCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 6)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }

            val prevStartCal = (curStartCal.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, -1)
            }
            val prevEndCal = (prevStartCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 6)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }

            val curList = transactions.filter { it.timestamp in curStartCal.timeInMillis..curEndCal.timeInMillis }
            val prevList = transactions.filter { it.timestamp in prevStartCal.timeInMillis..prevEndCal.timeInMillis }

            val curRangeStr = "${dayFmt.format(curStartCal.time)} - ${dayFmt.format(curEndCal.time)}"
            val prevRangeStr = "${dayFmt.format(prevStartCal.time)} - ${dayFmt.format(prevEndCal.time)}"

            val curSummary = createSummary("This Week", curRangeStr, curList)
            val prevSummary = createSummary("Last Week", prevRangeStr, prevList)

            return Triple(curSummary, prevSummary, emptyList())
        }

        CompareMode.MONTH -> {
            val curStartCal = (monthCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val curEndCal = (curStartCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }

            val prevStartCal = (curStartCal.clone() as Calendar).apply {
                add(Calendar.MONTH, -1)
            }
            val prevEndCal = (prevStartCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }

            val curList = transactions.filter { it.timestamp in curStartCal.timeInMillis..curEndCal.timeInMillis }
            val prevList = transactions.filter { it.timestamp in prevStartCal.timeInMillis..prevEndCal.timeInMillis }

            val curSummary = createSummary(monthYearFmt.format(curStartCal.time), "Selected Month", curList)
            val prevSummary = createSummary(monthYearFmt.format(prevStartCal.time), "Previous Month", prevList)

            return Triple(curSummary, prevSummary, emptyList())
        }

        CompareMode.YEAR -> {
            val curStartCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, Calendar.JANUARY)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val curEndCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, Calendar.DECEMBER)
                set(Calendar.DAY_OF_MONTH, 31)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }

            val prevStartCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year - 1)
                set(Calendar.MONTH, Calendar.JANUARY)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val prevEndCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year - 1)
                set(Calendar.MONTH, Calendar.DECEMBER)
                set(Calendar.DAY_OF_MONTH, 31)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }

            val curList = transactions.filter { it.timestamp in curStartCal.timeInMillis..curEndCal.timeInMillis }
            val prevList = transactions.filter { it.timestamp in prevStartCal.timeInMillis..prevEndCal.timeInMillis }

            val curSummary = createSummary("Year $year", "Selected Year", curList)
            val prevSummary = createSummary("Year ${year - 1}", "Previous Year", prevList)

            // Calculate 12-month breakdown
            val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            val breakdown = (0..11).map { monthIdx ->
                val mCurStart = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, monthIdx)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val mCurEnd = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, monthIdx)
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis

                val mPrevStart = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year - 1)
                    set(Calendar.MONTH, monthIdx)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val mPrevEnd = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year - 1)
                    set(Calendar.MONTH, monthIdx)
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis

                val mCurList = transactions.filter { it.timestamp in mCurStart..mCurEnd }
                val mPrevList = transactions.filter { it.timestamp in mPrevStart..mPrevEnd }

                var curInc = 0.0
                var curExp = 0.0
                mCurList.forEach { if (it.type == TransactionType.INCOME) curInc += it.totalAmount else curExp += it.totalAmount }

                var prevInc = 0.0
                var prevExp = 0.0
                mPrevList.forEach { if (it.type == TransactionType.INCOME) prevInc += it.totalAmount else prevExp += it.totalAmount }

                MonthComparisonItem(
                    monthName = monthNames[monthIdx],
                    monthIndex = monthIdx,
                    currentIncome = curInc,
                    currentExpense = curExp,
                    previousIncome = prevInc,
                    previousExpense = prevExp
                )
            }

            return Triple(curSummary, prevSummary, breakdown)
        }
    }
}

private fun createSummary(label: String, dateRangeLabel: String, list: List<TransactionEntity>): PeriodSummary {
    var inc = 0.0
    var exp = 0.0
    for (tx in list) {
        if (tx.type == TransactionType.INCOME) {
            inc += tx.totalAmount
        } else {
            exp += tx.totalAmount
        }
    }
    return PeriodSummary(
        label = label,
        dateRangeLabel = dateRangeLabel,
        income = inc,
        expense = exp,
        net = inc - exp,
        count = list.size
    )
}

private fun computeChangeMetric(current: Double, previous: Double, isExpense: Boolean): ChangeMetric {
    if (previous == 0.0 && current == 0.0) {
        return ChangeMetric(percentageText = "— No Change", trend = MetricTrend.NEUTRAL, rawPercentage = 0.0)
    }
    if (previous == 0.0) {
        return ChangeMetric(percentageText = "New", trend = MetricTrend.NEW, rawPercentage = null)
    }

    val pct = ((current - previous) / abs(previous)) * 100.0
    val rounded = Math.round(pct).toInt()

    if (abs(pct) < 0.1) {
        return ChangeMetric(percentageText = "— 0%", trend = MetricTrend.NEUTRAL, rawPercentage = 0.0)
    }

    val isPositiveNumber = pct > 0
    val prefix = if (isPositiveNumber) "↑ +" else "↓ "
    val text = "$prefix$rounded%"

    val trend = if (isExpense) {
        // For expense, lower expense is IMPROVED, higher expense is DECLINED
        if (pct < 0) MetricTrend.IMPROVED else MetricTrend.DECLINED
    } else {
        // For income / net, higher is IMPROVED, lower is DECLINED
        if (pct > 0) MetricTrend.IMPROVED else MetricTrend.DECLINED
    }

    return ChangeMetric(percentageText = text, trend = trend, rawPercentage = pct)
}

private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

private fun isYesterday(todayCal: Calendar, testCal: Calendar): Boolean {
    val yesterday = (todayCal.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, -1)
    }
    return isSameDay(yesterday, testCal)
}
