@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.capycdr678.expensetracker.data.ExpenseRepository
import com.capycdr678.expensetracker.data.FolderBackupResult
import com.capycdr678.expensetracker.data.FolderReadResult
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.data.models.Tag
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

fun LocalDate.toEpochMillis(): Long =
    this.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun packYearMonth(year: Int, month: Int): Long =
    (year.toLong() shl 4) or (month.toLong() and 0xFL)

private fun isMonthlyFilter(tagFilter: String?): Boolean =
    tagFilter.isNullOrBlank() ||
        tagFilter.equals("Monthly", ignoreCase = true) ||
        tagFilter.equals("Monthly Total", ignoreCase = true) ||
        tagFilter.equals("All Tags", ignoreCase = true) ||
        tagFilter.equals("All", ignoreCase = true)

private data class SpendEntry(
    val dayOfMonth: Int,
    val tagLower: String,
    val amount: Double,
)

private data class IndexedSpend(
    val byDate: Map<LocalDate, List<SpendEntry>> = emptyMap(),
    val byYearMonth: Map<Long, List<SpendEntry>> = emptyMap(),
)

private data class MonthTagIndex(
    val tags: List<Tag>,
    val excludedNamesLower: Set<String>,
    val includedNamesLower: Set<String>,
    val totalIncludedBudget: Double,
    val tagsByNameLower: Map<String, Tag>,
)

private data class IndexedTags(
    val byYearMonth: Map<Long, MonthTagIndex> = emptyMap(),
    val globalTags: List<Tag> = emptyList(),
    val fallbackByNameLower: Map<String, Tag> = emptyMap(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModel(
    private val repository: ExpenseRepository,
    computationDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    init {
        viewModelScope.launch(computationDispatcher) {
            repository.ensureDefaultCategories()
            repository.ensureDefaultTags()
        }
    }

    val currencySymbol: StateFlow<String> = repository.currencySymbol
    val backupFolderUri: StateFlow<String?> = repository.backupFolderUri
    val backupFolderDisplayName: StateFlow<String?> = repository.backupFolderDisplayName
    val autoBackupEnabled: StateFlow<Boolean> = repository.autoBackupEnabled
    val lastBackupDate: StateFlow<String?> = repository.lastBackupDate

    private val _showBackupFolderPrompt = MutableStateFlow(false)
    val showBackupFolderPrompt: StateFlow<Boolean> = _showBackupFolderPrompt.asStateFlow()

    private val _autoBackupMessage = MutableStateFlow<String?>(null)
    val autoBackupMessage: StateFlow<String?> = _autoBackupMessage.asStateFlow()

    private var lastCheckedOpenDate: String? = null

    fun setCurrencySymbol(symbol: String) {
        repository.setCurrencySymbol(symbol)
    }

    fun setBackupFolderUri(uri: String?) {
        repository.setBackupFolderUri(uri)
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        repository.setAutoBackupEnabled(enabled)
        if (!enabled) {
            _showBackupFolderPrompt.value = false
        }
    }

    fun checkAutoBackupOnOpen() {
        val today = todayProvider()
        val todayStr = today.toString()
        if (lastCheckedOpenDate == todayStr) return
        lastCheckedOpenDate = todayStr

        if (!repository.autoBackupEnabled.value) return

        val folderUri = repository.backupFolderUri.value
        if (folderUri.isNullOrBlank()) {
            if (repository.lastFolderPromptDate.value == todayStr) return
            repository.markFolderPromptShown(todayStr)
            _showBackupFolderPrompt.value = true
            return
        }

        if (repository.lastBackupDate.value == todayStr) return

        viewModelScope.launch {
            repository.allExpenses.first()
            if (!repository.autoBackupEnabled.value) return@launch
            if (repository.lastBackupDate.value == todayStr) return@launch

            val fileName = "ExpBackup-${today.format(BACKUP_FILE_DATE_FORMATTER)}.json"
            when (val result = repository.backupToSelectedFolder(dateStr = todayStr, fileName = fileName)) {
                is FolderBackupResult.Success -> {
                    _autoBackupMessage.value = "Auto-backup saved: ${result.fileName}"
                }
                FolderBackupResult.PermissionDenied -> {
                    repository.markFolderPromptShown(todayStr)
                    _showBackupFolderPrompt.value = true
                    _autoBackupMessage.value = "Backup folder permission expired"
                }
                is FolderBackupResult.Failure -> {
                    _autoBackupMessage.value = "Auto-backup failed: ${result.message}"
                }
                FolderBackupResult.NoFolderSelected -> {
                    if (repository.lastFolderPromptDate.value != todayStr) {
                        repository.markFolderPromptShown(todayStr)
                        _showBackupFolderPrompt.value = true
                    }
                }
            }
        }
    }

    fun dismissBackupFolderPrompt() {
        _showBackupFolderPrompt.value = false
    }

    fun consumeAutoBackupMessage() {
        _autoBackupMessage.value = null
    }

    fun markBackupCompletedToday() {
        repository.markBackupCompleted(todayProvider().toString())
    }

    fun backupFileNameForToday(): String {
        return "ExpBackup-${todayProvider().format(BACKUP_FILE_DATE_FORMATTER)}.json"
    }

    suspend fun backupToSelectedFolder(): FolderBackupResult {
        val today = todayProvider()
        val dateStr = today.toString()
        val fileName = "ExpBackup-${today.format(BACKUP_FILE_DATE_FORMATTER)}.json"
        return repository.backupToSelectedFolder(dateStr = dateStr, fileName = fileName)
    }

    suspend fun saveLocalBackupCopy(fileName: String, jsonContent: String) {
        repository.saveLocalBackupCopy(fileName, jsonContent)
    }

    suspend fun readBackupFile(fileUriString: String): FolderReadResult {
        return repository.readBackupFile(fileUriString)
    }

    val allExpenses: StateFlow<List<Expense>> = repository.allExpenses
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allCategories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allSubcategories: StateFlow<List<Subcategory>> = repository.allSubcategories
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val subcategoriesByCategoryId: StateFlow<Map<Int, List<Subcategory>>> = allSubcategories
        .map { list -> list.groupBy { it.categoryId } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val allTags: StateFlow<List<Tag>> = repository.allTags
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedTagFilter = MutableStateFlow<String?>("Daily")
    val selectedTagFilter: StateFlow<String?> = _selectedTagFilter.asStateFlow()

    fun setSelectedTagFilter(tag: String?) {
        _selectedTagFilter.value = tag
    }

    private val _selectedDate = MutableStateFlow<LocalDate>(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val selectedYearMonth = _selectedDate
        .map { packYearMonth(it.year, it.monthValue) }
        .distinctUntilChanged()

    fun setSelectedDate(date: LocalDate) {
        val previous = _selectedDate.value
        _selectedDate.value = date
        if (previous.year != date.year || previous.monthValue != date.monthValue) {
            val currentFilter = _selectedTagFilter.value
            if (!isMonthlyFilter(currentFilter) && !currentFilter.equals("Daily", ignoreCase = true)) {
                val ymKey = packYearMonth(date.year, date.monthValue)
                val tagIndex = indexedTags.value
                val existsInMonth = tagIndex.byYearMonth[ymKey]
                    ?.tagsByNameLower
                    ?.containsKey(currentFilter!!.lowercase()) == true ||
                    tagIndex.globalTags.any { it.name.equals(currentFilter, ignoreCase = true) }
                if (!existsInMonth) {
                    _selectedTagFilter.value = "Daily"
                }
            }
            viewModelScope.launch {
                repository.ensureDailyTagForMonth(date.year, date.monthValue)
            }
        }
    }

    fun getTagsForMonth(year: Int, month: Int): kotlinx.coroutines.flow.Flow<List<Tag>> {
        return repository.getTagsForMonth(year, month)
    }

    private val indexedSpend: StateFlow<IndexedSpend> = repository.expenseSpendRows
        .map { rows ->
            if (rows.isEmpty()) {
                IndexedSpend()
            } else {
                val zone = ZoneId.systemDefault()
                val byDate = HashMap<LocalDate, MutableList<SpendEntry>>()
                val byYearMonth = HashMap<Long, MutableList<SpendEntry>>()
                for (row in rows) {
                    val localDate = Instant.ofEpochMilli(row.date).atZone(zone).toLocalDate()
                    val entry = SpendEntry(
                        dayOfMonth = localDate.dayOfMonth,
                        tagLower = row.tag.trim().lowercase(),
                        amount = row.amount,
                    )
                    byDate.getOrPut(localDate) { ArrayList() }.add(entry)
                    val ymKey = packYearMonth(localDate.year, localDate.monthValue)
                    byYearMonth.getOrPut(ymKey) { ArrayList() }.add(entry)
                }
                IndexedSpend(byDate = byDate, byYearMonth = byYearMonth)
            }
        }
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IndexedSpend())

    private val indexedTags: StateFlow<IndexedTags> = allTags
        .map { tags ->
            if (tags.isEmpty()) {
                IndexedTags()
            } else {
                val grouped = HashMap<Long, MutableList<Tag>>()
                val global = ArrayList<Tag>()
                val globalByName = HashMap<String, Tag>()
                for (tag in tags) {
                    val y = tag.year
                    val m = tag.month
                    if (y != null && m != null) {
                        grouped.getOrPut(packYearMonth(y, m)) { ArrayList() }.add(tag)
                    } else {
                        global.add(tag)
                        globalByName.putIfAbsent(tag.name.lowercase(), tag)
                    }
                }
                val byMonth = HashMap<Long, MonthTagIndex>(grouped.size)
                for ((ymKey, monthTags) in grouped) {
                    val excluded = HashSet<String>()
                    val included = HashSet<String>()
                    val byName = HashMap<String, Tag>(monthTags.size + 1)
                    var totalBudget = 0.0
                    var hasDaily = false
                    for (tag in monthTags) {
                        val lower = tag.name.lowercase()
                        if (lower == "daily") hasDaily = true
                        byName[lower] = tag
                        if (tag.isIncludedInMonthlyTotal) {
                            included.add(lower)
                            totalBudget += tag.budget
                        } else {
                            excluded.add(lower)
                        }
                    }
                    if (!hasDaily) {
                        included.add("daily")
                    }
                    byMonth[ymKey] = MonthTagIndex(
                        tags = monthTags,
                        excludedNamesLower = excluded,
                        includedNamesLower = included,
                        totalIncludedBudget = totalBudget,
                        tagsByNameLower = byName
                    )
                }
                IndexedTags(
                    byYearMonth = byMonth,
                    globalTags = global,
                    fallbackByNameLower = globalByName
                )
            }
        }
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IndexedTags())

    val activeMonthTags: StateFlow<List<String>> = combine(
        indexedTags,
        selectedYearMonth
    ) { tagIndex, ymKey ->
        val monthTags = tagIndex.byYearMonth[ymKey]?.tags.orEmpty()
        val result = ArrayList<String>(monthTags.size + tagIndex.globalTags.size + 1)
        val seen = HashSet<String>(monthTags.size + tagIndex.globalTags.size + 1)
        result.add("Daily")
        seen.add("daily")
        for (tag in tagIndex.globalTags) {
            if (seen.add(tag.name.lowercase())) result.add(tag.name)
        }
        for (tag in monthTags) {
            if (seen.add(tag.name.lowercase())) result.add(tag.name)
        }
        result
    }
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Daily"))

    val dailySpendByDate: StateFlow<Map<LocalDate, Double>> = combine(
        indexedSpend,
        indexedTags,
        _selectedTagFilter
    ) { spendIndex, tagIndex, tagFilter ->
        if (spendIndex.byDate.isEmpty()) return@combine emptyMap()
        val monthlyMode = isMonthlyFilter(tagFilter)
        val tagFilterLower = tagFilter?.lowercase()
        val result = HashMap<LocalDate, Double>(spendIndex.byDate.size)
        for ((expDate, entries) in spendIndex.byDate) {
            var sum = 0.0
            if (monthlyMode) {
                val excluded = tagIndex.byYearMonth[packYearMonth(expDate.year, expDate.monthValue)]
                    ?.excludedNamesLower
                for (entry in entries) {
                    if (excluded == null || entry.tagLower !in excluded) {
                        sum += entry.amount
                    }
                }
            } else {
                for (entry in entries) {
                    if (entry.tagLower == tagFilterLower) {
                        sum += entry.amount
                    }
                }
            }
            result[expDate] = sum
        }
        result
    }
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val dayExpensesFromDb = _selectedDate.flatMapLatest { selDate ->
        val zone = ZoneId.systemDefault()
        val startMillis = selDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = selDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        repository.getExpensesInRange(startMillis, endMillis)
    }

    val selectedDateExpenses: StateFlow<List<Expense>> = combine(
        dayExpensesFromDb,
        indexedTags,
        _selectedDate,
        _selectedTagFilter
    ) { dayExpenses, tagIndex, selDate, tagFilter ->
        if (dayExpenses.isEmpty()) return@combine emptyList()
        if (isMonthlyFilter(tagFilter)) {
            val excluded = tagIndex.byYearMonth[packYearMonth(selDate.year, selDate.monthValue)]
                ?.excludedNamesLower
            if (excluded.isNullOrEmpty()) {
                dayExpenses
            } else {
                dayExpenses.filter { it.tag.lowercase() !in excluded }
            }
        } else {
            dayExpenses.filter { it.tag.equals(tagFilter, ignoreCase = true) }
        }
    }
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySpend: StateFlow<Double> = selectedDateExpenses.map { expenses ->
        expenses.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val remainingBudget: StateFlow<Double> = combine(
        indexedSpend,
        indexedTags,
        _selectedDate,
        _selectedTagFilter
    ) { spendIndex, tagIndex, selDate, tagFilter ->
        val ymKey = packYearMonth(selDate.year, selDate.monthValue)
        val maxDay = selDate.dayOfMonth
        val monthIndex = tagIndex.byYearMonth[ymKey]
        val monthEntries = spendIndex.byYearMonth[ymKey].orEmpty()

        if (isMonthlyFilter(tagFilter)) {
            val excludedTagNames = monthIndex?.excludedNamesLower
            val totalBudget = monthIndex?.totalIncludedBudget ?: 0.0
            if (totalBudget <= 0.0) {
                0.0
            } else {
                var spendUpToDate = 0.0
                for (entry in monthEntries) {
                    if (entry.dayOfMonth <= maxDay &&
                        (excludedTagNames == null || entry.tagLower !in excludedTagNames)
                    ) {
                        spendUpToDate += entry.amount
                    }
                }
                totalBudget - spendUpToDate
            }
        } else {
            val lowerFilter = tagFilter!!.lowercase()
            val targetTag = monthIndex?.tagsByNameLower?.get(lowerFilter)
                ?: tagIndex.fallbackByNameLower[lowerFilter]
            val tagBudget = targetTag?.budget ?: 0.0
            if (tagBudget <= 0.0) {
                0.0
            } else {
                var tagSpendUpToDate = 0.0
                for (entry in monthEntries) {
                    if (entry.dayOfMonth <= maxDay && entry.tagLower == lowerFilter) {
                        tagSpendUpToDate += entry.amount
                    }
                }
                tagBudget - tagSpendUpToDate
            }
        }
    }
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    private val analyticsIndex: StateFlow<AnalyticsDataIndex> = combine(
        allExpenses,
        allCategories,
        allSubcategories,
        allTags,
    ) { expenses, categories, subcategories, tags ->
        buildAnalyticsDataIndex(
            expenses = expenses,
            categories = categories,
            tags = tags,
            subcategories = subcategories,
        )
    }
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsDataIndex.EMPTY)

    private val _analyticsFilter = MutableStateFlow(
        AnalyticsFilterState(
            periodMode = AnalyticsPeriodMode.CURRENT_MONTH,
            selectedMonths = setOf(YearMonth.from(todayProvider())),
            selectedTag = "Daily",
        )
    )
    val analyticsFilter: StateFlow<AnalyticsFilterState> = _analyticsFilter.asStateFlow()

    val analyticsSummary: StateFlow<AnalyticsSummary> = combine(
        analyticsIndex,
        _analyticsFilter,
    ) { index, filter ->
        index.compute(
            filter = filter,
            currentMonth = YearMonth.from(todayProvider()),
        )
    }
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary())

    fun refreshCurrentDate() {
        val currentMonth = YearMonth.from(todayProvider())
        _analyticsFilter.update { state ->
            if (state.periodMode == AnalyticsPeriodMode.CURRENT_MONTH &&
                (state.selectedMonths.size != 1 || state.selectedMonths.first() != currentMonth)
            ) {
                state.copy(selectedMonths = setOf(currentMonth))
            } else {
                state
            }
        }
    }

    fun selectCurrentMonthAnalytics() {
        val current = YearMonth.from(todayProvider())
        _analyticsFilter.update { state ->
            state.copy(
                periodMode = AnalyticsPeriodMode.CURRENT_MONTH,
                selectedMonths = setOf(current),
            )
        }
    }

    fun selectAllTimeAnalytics() {
        _analyticsFilter.update { state ->
            state.copy(periodMode = AnalyticsPeriodMode.ALL_TIME)
        }
    }

    fun setAnalyticsCustomMonths(months: Set<YearMonth>) {
        if (months.isEmpty()) {
            selectCurrentMonthAnalytics()
            return
        }
        val current = YearMonth.from(todayProvider())
        val mode = if (months.size == 1 && months.first() == current) {
            AnalyticsPeriodMode.CURRENT_MONTH
        } else {
            AnalyticsPeriodMode.CUSTOM_MONTHS
        }
        _analyticsFilter.update { state ->
            state.copy(
                periodMode = mode,
                selectedMonths = months.toSet(),
            )
        }
    }

    fun setAnalyticsTagFilter(tag: String?) {
        _analyticsFilter.update { state ->
            val next = when {
                tag == null -> null
                tag == ANALYTICS_MONTHLY_INCLUDED_TAG -> ANALYTICS_MONTHLY_INCLUDED_TAG
                tag.equals("Daily", ignoreCase = true) -> "Daily"
                state.selectedTag?.equals(tag, ignoreCase = true) == true -> "Daily"
                else -> tag
            }
            state.copy(selectedTag = next)
        }
    }

    fun setAnalyticsCategoryFilter(categoryId: Int?) {
        _analyticsFilter.update { state ->
            val next = if (state.selectedCategoryId == categoryId) null else categoryId
            state.copy(
                selectedCategoryId = next,
                selectedSubcategoryId = null,
            )
        }
    }

    fun setAnalyticsSubcategoryFilter(subcategoryId: Int?) {
        _analyticsFilter.update { state ->
            val next = if (state.selectedSubcategoryId == subcategoryId) null else subcategoryId
            state.copy(selectedSubcategoryId = next)
        }
    }

    fun clearAnalyticsFilters() {
        _analyticsFilter.update { state ->
            state.copy(
                selectedTag = "Daily",
                selectedCategoryId = null,
                selectedSubcategoryId = null,
            )
        }
    }

    fun insertExpense(expense: Expense) = viewModelScope.launch {
        repository.insertExpense(expense)
    }

    fun updateExpense(expense: Expense) = viewModelScope.launch {
        repository.updateExpense(expense)
    }

    fun deleteExpense(expense: Expense) = viewModelScope.launch {
        repository.deleteExpense(expense)
    }

    fun insertCategory(category: Category) = viewModelScope.launch {
        repository.insertCategory(category)
    }

    fun updateCategory(category: Category) = viewModelScope.launch {
        repository.updateCategory(category)
    }

    fun deleteCategory(category: Category) = viewModelScope.launch {
        repository.deleteCategory(category)
        if (_analyticsFilter.value.selectedCategoryId == category.id) {
            _analyticsFilter.update { state ->
                state.copy(selectedCategoryId = null, selectedSubcategoryId = null)
            }
        }
    }

    fun insertSubcategory(categoryId: Int, name: String) = viewModelScope.launch {
        repository.insertSubcategory(categoryId, name)
    }

    fun updateSubcategory(subcategory: Subcategory) = viewModelScope.launch {
        repository.updateSubcategory(subcategory)
    }

    fun deleteSubcategory(subcategory: Subcategory) = viewModelScope.launch {
        repository.deleteSubcategory(subcategory)
        if (_analyticsFilter.value.selectedSubcategoryId == subcategory.id) {
            _analyticsFilter.update { state ->
                state.copy(selectedSubcategoryId = null)
            }
        }
    }

    fun insertTag(tag: Tag) = viewModelScope.launch {
        val selDate = _selectedDate.value
        val scopedTag = if (tag.year == null || tag.month == null) {
            tag.copy(year = tag.year ?: selDate.year, month = tag.month ?: selDate.monthValue)
        } else {
            tag
        }
        repository.insertTag(scopedTag)
    }

    fun renameTag(tag: Tag, newName: String) = viewModelScope.launch {
        val trimmed = newName.trim()
        if (trimmed.isBlank() || tag.name == trimmed) return@launch
        val oldName = tag.name
        val renamed = repository.renameTag(tag, trimmed)
        if (renamed) {
            if (_selectedTagFilter.value?.equals(oldName, ignoreCase = true) == true) {
                _selectedTagFilter.value = trimmed
            }
            if (_analyticsFilter.value.selectedTag?.equals(oldName, ignoreCase = true) == true) {
                _analyticsFilter.update { state ->
                    state.copy(selectedTag = trimmed)
                }
            }
        }
    }

    fun updateTagInclusion(tag: Tag, isIncluded: Boolean) = viewModelScope.launch {
        repository.updateTag(tag.copy(isIncludedInMonthlyTotal = isIncluded))
    }

    fun updateTagBudget(tag: Tag, newBudget: Double) = viewModelScope.launch {
        repository.updateTag(tag.copy(budget = newBudget))
    }

    fun deleteTag(tag: Tag) = viewModelScope.launch {
        val deletedName = tag.name
        repository.deleteTag(tag)
        if (_selectedTagFilter.value?.equals(deletedName, ignoreCase = true) == true) {
            _selectedTagFilter.value = "Daily"
        }
        if (_analyticsFilter.value.selectedTag?.equals(deletedName, ignoreCase = true) == true &&
            allTags.value.none { it.id != tag.id && it.name.equals(deletedName, ignoreCase = true) }
        ) {
            _analyticsFilter.update { state ->
                state.copy(selectedTag = "Daily")
            }
        }
    }

    suspend fun createBackupJson(): String {
        return repository.createBackupJson()
    }

    suspend fun restoreBackupFromJson(jsonString: String): Boolean {
        val restored = repository.restoreBackupFromJson(jsonString)
        if (restored) {
            val currentTag = _selectedTagFilter.value
            if (!isMonthlyFilter(currentTag) && !currentTag.equals("Daily", ignoreCase = true)) {
                _selectedTagFilter.value = "Daily"
            }
            _analyticsFilter.update { state ->
                state.copy(
                    selectedTag = "Daily",
                    selectedCategoryId = null,
                    selectedSubcategoryId = null,
                )
            }
        }
        return restored
    }
    companion object {
        private val BACKUP_FILE_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("dd-MM-yy", Locale.US)
    }
}

class ExpenseViewModelFactory(private val repository: ExpenseRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExpenseViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ExpenseViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

