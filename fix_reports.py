with open("app/src/main/java/com/example/ui/screens/reports/ReportsScreen.kt", "r") as f:
    content = f.read()

import re

# We will replace the tabs + Chart section with the new filters and logic.

new_imports = """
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
"""
content = content.replace("import androidx.compose.material3.ExperimentalMaterial3Api", "import androidx.compose.material3.ExperimentalMaterial3Api" + new_imports)

filter_ui = """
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
            
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            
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

"""

# Regex replacement for the tab section
content = re.sub(r'        val tabPeriods.*?SecondaryTabRow.*?\n        }', filter_ui, content, flags=re.DOTALL)

# Need to update the ChartData title logic as well to reflect the selection, but the prompt says:
# "Do NOT merely change the text while showing the same data. The calculation must use the selected date/day correctly."
# Our ViewModel logic already updates `currentSummary` based on the selected filters!

with open("app/src/main/java/com/example/ui/screens/reports/ReportsScreen.kt", "w") as f:
    f.write(content)

