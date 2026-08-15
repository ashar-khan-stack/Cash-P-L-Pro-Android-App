package com.example.ui.screens.reports
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ChartBarData
import com.example.ui.components.FinancialBarChart
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedBg
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenBg
import com.example.ui.viewmodel.CashPLViewModel
import com.example.ui.viewmodel.ReportPeriod
import java.util.Locale

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: CashPLViewModel,
    modifier: Modifier = Modifier
) {
    val selectedPeriod by viewModel.selectedReportPeriod.collectAsState()
    val todaySummary by viewModel.todaySummary.collectAsState()
    val weekSummary by viewModel.weekSummary.collectAsState()
    val monthSummary by viewModel.monthSummary.collectAsState()
    val yearSummary by viewModel.yearSummary.collectAsState()

    val currentSummary = when (selectedPeriod) {
        ReportPeriod.TODAY -> todaySummary
        ReportPeriod.THIS_WEEK, ReportPeriod.WEEK -> weekSummary
        ReportPeriod.THIS_MONTH, ReportPeriod.MONTH -> monthSummary
        ReportPeriod.THIS_YEAR, ReportPeriod.YEAR -> yearSummary
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Profit & Loss Reports",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )


        val tabPeriods = listOf(ReportPeriod.TODAY, ReportPeriod.THIS_WEEK, ReportPeriod.THIS_MONTH, ReportPeriod.THIS_YEAR)
        val selectedIndex = tabPeriods.indexOf(selectedPeriod).let { if (it >= 0) it else 0 }

        SecondaryTabRow(
            selectedTabIndex = selectedIndex,
            modifier = Modifier.fillMaxWidth().testTag("report_period_tabs")
        ) {
            tabPeriods.forEach { period ->
                val label = when (period) {
                    ReportPeriod.TODAY -> "Today"
                    ReportPeriod.THIS_WEEK -> "Week"
                    ReportPeriod.THIS_MONTH -> "Month"
                    ReportPeriod.THIS_YEAR -> "Year"
                    else -> ""
                }
                Tab(
                    selected = selectedPeriod == period,
                    onClick = { viewModel.setReportPeriod(period) },
                    text = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        // Filters based on selected tab
        if (selectedPeriod == ReportPeriod.THIS_WEEK || selectedPeriod == ReportPeriod.WEEK) {
            val selectedDayOfWeek by viewModel.selectedDayOfWeek.collectAsState()
            var expanded by remember { mutableStateOf(false) }
            val days = listOf(
                Calendar.MONDAY to "Monday",
                Calendar.TUESDAY to "Tuesday",
                Calendar.WEDNESDAY to "Wednesday",
                Calendar.THURSDAY to "Thursday",
                Calendar.FRIDAY to "Friday",
                Calendar.SATURDAY to "Saturday",
                Calendar.SUNDAY to "Sunday"
            )
            val currentLabel = days.find { it.first == selectedDayOfWeek }?.second ?: "Monday"
            
            Box {
                Button(onClick = { expanded = true }) {
                    Text("Selected Day: $currentLabel")
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Select Day")
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    days.forEach { (dayInt, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                viewModel.setSelectedDayOfWeek(dayInt)
                                expanded = false
                            }
                        )
                    }
                }
            }
        } else if (selectedPeriod == ReportPeriod.THIS_MONTH || selectedPeriod == ReportPeriod.MONTH) {
            val selectedMonthDate by viewModel.selectedMonthDate.collectAsState()
            var showDatePicker by remember { mutableStateOf(false) }
            val dateState = rememberDatePickerState(initialSelectedDateMillis = selectedMonthDate)
            
            val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
            
            Button(onClick = { showDatePicker = true }) {
                Text("Selected Date: ${dateFormat.format(Date(selectedMonthDate))}")
            }
            
            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            dateState.selectedDateMillis?.let { viewModel.setSelectedMonthDate(it) }
                            showDatePicker = false
                        }) {
                            Text("OK")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("CANCEL")
                        }
                    }
                ) {
                    DatePicker(state = dateState)
                }
            }
        } else if (selectedPeriod == ReportPeriod.THIS_YEAR || selectedPeriod == ReportPeriod.YEAR) {
            val selectedYearMonth by viewModel.selectedYearMonth.collectAsState()
            var expanded by remember { mutableStateOf(false) }
            val months = listOf(
                Calendar.JANUARY to "January", Calendar.FEBRUARY to "February", Calendar.MARCH to "March",
                Calendar.APRIL to "April", Calendar.MAY to "May", Calendar.JUNE to "June",
                Calendar.JULY to "July", Calendar.AUGUST to "August", Calendar.SEPTEMBER to "September",
                Calendar.OCTOBER to "October", Calendar.NOVEMBER to "November", Calendar.DECEMBER to "December"
            )
            val currentLabel = months.find { it.first == selectedYearMonth }?.second ?: "January"
            
            Box {
                Button(onClick = { expanded = true }) {
                    Text("Selected Month: $currentLabel")
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Select Month")
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    months.forEach { (monthInt, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                viewModel.setSelectedYearMonth(monthInt)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }



        // Summary Net Profit/Loss Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (currentSummary.netProfitLoss >= 0) IncomeGreen else ExpenseRed
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "NET PROFIT / LOSS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.8f),
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Rs. ${String.format(Locale.US, "%,.0f", currentSummary.netProfitLoss)}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (currentSummary.netProfitLoss >= 0) "Net Profit" else "Net Loss",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        // Income vs Expenses Details Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReportSummaryBox(
                title = "Total Income",
                amount = currentSummary.totalIncome,
                color = IncomeGreen,
                bgColor = IncomeGreenBg,
                modifier = Modifier.weight(1f)
            )

            ReportSummaryBox(
                title = "Total Expense",
                amount = currentSummary.totalExpense,
                color = ExpenseRed,
                bgColor = ExpenseRedBg,
                modifier = Modifier.weight(1f)
            )
        }

        // Chart Visualizer
        val chartData = when (selectedPeriod) {
            ReportPeriod.TODAY -> listOf(
                ChartBarData("Today", todaySummary.totalIncome, todaySummary.totalExpense)
            )
            ReportPeriod.THIS_WEEK, ReportPeriod.WEEK -> listOf(
                ChartBarData("Week", weekSummary.totalIncome, weekSummary.totalExpense)
            )
            ReportPeriod.THIS_MONTH, ReportPeriod.MONTH -> listOf(
                ChartBarData("Today", todaySummary.totalIncome, todaySummary.totalExpense),
                ChartBarData("Month", monthSummary.totalIncome, monthSummary.totalExpense)
            )
            ReportPeriod.THIS_YEAR, ReportPeriod.YEAR -> listOf(
                ChartBarData("Month", monthSummary.totalIncome, monthSummary.totalExpense),
                ChartBarData("Year", yearSummary.totalIncome, yearSummary.totalExpense)
            )
        }

        FinancialBarChart(
            title = "Comparative Performance (PKR)",
            dataList = chartData,
            showLegendBelowTitle = true
        )

        // Pakistani Note Denomination Breakdown for Selected Period
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Denomination Income Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                DenominationReportRow("Rs. 500 Notes", currentSummary.notes500TotalCount, currentSummary.notes500TotalCount * 500.0)
                DenominationReportRow("Rs. 1,000 Notes", currentSummary.notes1000TotalCount, currentSummary.notes1000TotalCount * 1000.0)
                DenominationReportRow("Rs. 5,000 Notes", currentSummary.notes5000TotalCount, currentSummary.notes5000TotalCount * 5000.0)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun ReportSummaryBox(
    title: String,
    amount: Double,
    color: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(title, fontSize = 12.sp, color = color, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Rs. ${String.format(Locale.US, "%,.0f", amount)}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
fun DenominationReportRow(label: String, count: Int, total: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("$count notes collected", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = "Rs. ${String.format(Locale.US, "%,.0f", total)}",
            fontWeight = FontWeight.Bold,
            color = EmeraldPrimary,
            fontSize = 14.sp
        )
    }
}
