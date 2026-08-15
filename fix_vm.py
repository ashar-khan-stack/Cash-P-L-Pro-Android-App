import re

with open("app/src/main/java/com/example/ui/viewmodel/CashPLViewModel.kt", "r") as f:
    content = f.read()

# We will add MutableStateFlows for these selections
new_state_flows = """
    private val _selectedDayOfWeek = MutableStateFlow(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    val selectedDayOfWeek = _selectedDayOfWeek.asStateFlow()

    private val _selectedMonthDate = MutableStateFlow(System.currentTimeMillis())
    val selectedMonthDate = _selectedMonthDate.asStateFlow()

    private val _selectedYearMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH))
    val selectedYearMonth = _selectedYearMonth.asStateFlow()

    fun setSelectedDayOfWeek(day: Int) { _selectedDayOfWeek.value = day }
    fun setSelectedMonthDate(timestamp: Long) { _selectedMonthDate.value = timestamp }
    fun setSelectedYearMonth(month: Int) { _selectedYearMonth.value = month }

"""

content = content.replace("    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.TODAY)", "    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.TODAY)\n" + new_state_flows)

# Now we need to modify weekSummary, monthSummary, yearSummary to depend on these state flows.
# Since `allTransactions` is a flow, we can use combine().

week_summary_new = """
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
"""

month_summary_new = """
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
"""

year_summary_new = """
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
"""

content = re.sub(r'    val weekSummary.*?\.stateIn.*?TransactionSummary\(\)\)', week_summary_new.strip('\n'), content, flags=re.DOTALL)
content = re.sub(r'    val monthSummary.*?\.stateIn.*?TransactionSummary\(\)\)', month_summary_new.strip('\n'), content, flags=re.DOTALL)
content = re.sub(r'    val yearSummary.*?\.stateIn.*?TransactionSummary\(\)\)', year_summary_new.strip('\n'), content, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/viewmodel/CashPLViewModel.kt", "w") as f:
    f.write(content)
