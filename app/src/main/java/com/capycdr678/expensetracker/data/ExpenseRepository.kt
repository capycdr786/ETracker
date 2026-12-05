package com.capycdr678.expensetracker.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.room.withTransaction
import com.capycdr678.expensetracker.data.local.AppDatabase
import com.capycdr678.expensetracker.data.local.BudgetDao
import com.capycdr678.expensetracker.data.local.CategoryDao
import com.capycdr678.expensetracker.data.local.ExpenseDao
import com.capycdr678.expensetracker.data.local.ExpenseSpendRow
import com.capycdr678.expensetracker.data.local.SubcategoryDao
import com.capycdr678.expensetracker.data.local.TagDao
import com.capycdr678.expensetracker.data.models.BackupData
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.data.models.Tag
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URLDecoder
import java.util.Calendar

sealed interface FolderBackupResult {
    data class Success(val fileName: String) : FolderBackupResult
    data object NoFolderSelected : FolderBackupResult
    data object PermissionDenied : FolderBackupResult
    data class Failure(val message: String) : FolderBackupResult
}

sealed interface FolderReadResult {
    data class Success(val content: String) : FolderReadResult
    data class PermissionDenied(val message: String) : FolderReadResult
    data class Failure(val message: String) : FolderReadResult
}

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val categoryDao: CategoryDao,
    private val budgetDao: BudgetDao,
    private val tagDao: TagDao? = null,
    private val subcategoryDao: SubcategoryDao? = null,
    private val context: Context? = null,
    private val database: AppDatabase? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val folderBackupWriter: (suspend (folderUri: String, fileName: String, jsonContent: String) -> FolderBackupResult)? = null
) {
    private val prefs = context?.getSharedPreferences("expense_tracker_prefs", Context.MODE_PRIVATE)
    private val _currencySymbol = MutableStateFlow(prefs?.getString("currency_symbol", "₹") ?: "₹")
    val currencySymbol: StateFlow<String> = _currencySymbol.asStateFlow()

    private val _backupFolderUri = MutableStateFlow(prefs?.getString(KEY_BACKUP_FOLDER_URI, null))
    val backupFolderUri: StateFlow<String?> = _backupFolderUri.asStateFlow()

    private val _backupFolderDisplayName = MutableStateFlow(
        resolveTreeFolderDisplayName(context, _backupFolderUri.value)
    )
    val backupFolderDisplayName: StateFlow<String?> = _backupFolderDisplayName.asStateFlow()

    private val _autoBackupEnabled = MutableStateFlow(
        prefs?.let {
            if (it.contains(KEY_AUTO_BACKUP_ENABLED)) {
                it.getBoolean(KEY_AUTO_BACKUP_ENABLED, true)
            } else {
                it.getBoolean(LEGACY_KEY_DAILY_BACKUP_REMINDER_ENABLED, true)
            }
        } ?: true
    )
    val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled.asStateFlow()

    private val _lastFolderPromptDate = MutableStateFlow(
        prefs?.getString(KEY_LAST_FOLDER_PROMPT_DATE, null)
            ?: prefs?.getString(LEGACY_KEY_LAST_BACKUP_REMINDER_DATE, null)
    )
    val lastFolderPromptDate: StateFlow<String?> = _lastFolderPromptDate.asStateFlow()

    private val _lastBackupDate = MutableStateFlow(
        prefs?.getString(KEY_LAST_BACKUP_DATE, null)
    )
    val lastBackupDate: StateFlow<String?> = _lastBackupDate.asStateFlow()

    private val dailyTagMutex = Mutex()
    private val ensuredDailyTags = HashMap<Long, Tag>()

    private fun packYearMonth(year: Int, month: Int): Long =
        (year.toLong() shl 4) or (month.toLong() and 0xFL)

    fun setCurrencySymbol(symbol: String) {
        prefs?.edit { putString("currency_symbol", symbol) }
        _currencySymbol.value = symbol
    }

    fun setBackupFolderUri(uri: String?) {
        val normalized = uri?.takeIf { it.isNotBlank() }
        prefs?.edit {
            if (normalized == null) remove(KEY_BACKUP_FOLDER_URI) else putString(KEY_BACKUP_FOLDER_URI, normalized)
        }
        _backupFolderUri.value = normalized
        _backupFolderDisplayName.value = resolveTreeFolderDisplayName(context, normalized)
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        prefs?.edit { putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled) }
        _autoBackupEnabled.value = enabled
    }

    fun markFolderPromptShown(dateStr: String) {
        prefs?.edit { putString(KEY_LAST_FOLDER_PROMPT_DATE, dateStr) }
        _lastFolderPromptDate.value = dateStr
    }

    fun markBackupCompleted(dateStr: String) {
        prefs?.edit { putString(KEY_LAST_BACKUP_DATE, dateStr) }
        _lastBackupDate.value = dateStr
    }

    suspend fun backupToSelectedFolder(dateStr: String, fileName: String): FolderBackupResult {
        val folderUri = _backupFolderUri.value
        if (folderUri.isNullOrBlank()) {
            return FolderBackupResult.NoFolderSelected
        }
        val jsonString = createBackupJson()
        val result = folderBackupWriter?.invoke(folderUri, fileName, jsonString)
            ?: writeBackupToTreeUri(folderUri, fileName, jsonString)
        when (result) {
            is FolderBackupResult.Success -> {
                saveLocalBackupCopy(fileName, jsonString)
                markBackupCompleted(dateStr)
            }
            FolderBackupResult.PermissionDenied -> setBackupFolderUri(null)
            else -> Unit
        }
        return result
    }

    suspend fun saveLocalBackupCopy(fileName: String, jsonContent: String) = withContext(ioDispatcher) {
        val appContext = context ?: return@withContext
        val safeName = File(fileName).name
        if (safeName.isBlank()) return@withContext
        try {
            val dir = File(appContext.filesDir, "backups")
            if (!dir.exists()) dir.mkdirs()
            File(dir, safeName).writeText(jsonContent, Charsets.UTF_8)
            val existing = dir.listFiles { file -> file.isFile && file.name.endsWith(".json", ignoreCase = true) }
            if (existing != null && existing.size > 30) {
                existing.sortedByDescending { it.lastModified() }
                    .drop(30)
                    .forEach { it.delete() }
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun writeBackupToTreeUri(
        folderUriString: String,
        fileName: String,
        jsonContent: String,
    ): FolderBackupResult = withContext(ioDispatcher) {
        val appContext = context ?: return@withContext FolderBackupResult.Failure("No context available")
        try {
            val treeUri = folderUriString.toUri()
            val resolver = appContext.contentResolver
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)

            var existingDocUri: Uri? = null
            resolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol) else null
                    if (displayName == fileName && idCol >= 0) {
                        val docId = cursor.getString(idCol)
                        existingDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        break
                    }
                }
            }

            val existing = existingDocUri
            val targetUri: Uri? = if (existing != null) {
                val deleted = try {
                    DocumentsContract.deleteDocument(resolver, existing)
                } catch (se: SecurityException) {
                    throw se
                } catch (_: Exception) {
                    false
                }
                if (deleted) {
                    DocumentsContract.createDocument(resolver, parentDocUri, "application/json", fileName)
                } else {
                    existing
                }
            } else {
                DocumentsContract.createDocument(resolver, parentDocUri, "application/json", fileName)
            }

            if (targetUri == null) {
                return@withContext FolderBackupResult.Failure("Could not create backup file")
            }

            val openMode = if (existing != null && targetUri == existing) "wt" else "w"
            val stream = try {
                resolver.openOutputStream(targetUri, openMode)
            } catch (se: SecurityException) {
                throw se
            } catch (_: IllegalArgumentException) {
                resolver.openOutputStream(targetUri)
            } catch (_: UnsupportedOperationException) {
                resolver.openOutputStream(targetUri)
            } ?: return@withContext FolderBackupResult.Failure("Unable to open backup file")

            stream.use { output ->
                output.write(jsonContent.toByteArray(Charsets.UTF_8))
            }
            FolderBackupResult.Success(fileName)
        } catch (_: SecurityException) {
            FolderBackupResult.PermissionDenied
        } catch (e: Exception) {
            FolderBackupResult.Failure(e.message ?: "Backup failed")
        }
    }

    suspend fun readBackupFile(fileUriString: String): FolderReadResult = withContext(ioDispatcher) {
        val appContext = context ?: return@withContext FolderReadResult.Failure("No context available")
        val uri = fileUriString.toUri()
        try {
            val content = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            if (content.isNullOrBlank()) {
                FolderReadResult.Failure("Backup file is empty")
            } else {
                FolderReadResult.Success(content)
            }
        } catch (se: SecurityException) {
            val localCopy = readLocalBackupCopyForUri(appContext, uri)
            if (localCopy != null) {
                FolderReadResult.Success(localCopy)
            } else {
                FolderReadResult.PermissionDenied(se.message ?: "Permission denied")
            }
        } catch (e: Exception) {
            FolderReadResult.Failure(e.message ?: "Unable to read file")
        }
    }

    private fun readLocalBackupCopyForUri(appContext: Context, uri: Uri): String? {
        val dir = File(appContext.filesDir, "backups")
        if (!dir.exists()) return null
        val displayName = resolveUriDisplayName(appContext, uri) ?: return null
        val safeName = File(displayName).name
        if (safeName.isBlank()) return null
        val candidate = File(dir, safeName)
        return try {
            if (candidate.isFile) candidate.readText(Charsets.UTF_8).takeIf { it.isNotBlank() } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveUriDisplayName(appContext: Context, uri: Uri): String? {
        try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                val nameCol = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameCol >= 0) {
                    val name = cursor.getString(nameCol)
                    if (!name.isNullOrBlank()) return name
                }
            }
        } catch (_: Exception) {
        }
        return uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.substringAfterLast(':')
            ?.takeIf { it.isNotBlank() }
    }

    suspend fun createBackupJson(): String {
        val backupData = withContext(ioDispatcher) {
            coroutineScope {
                val categoriesDeferred = async { categoryDao.getAllCategoriesList() }
                val subcategoriesDeferred = async { subcategoryDao?.getAllSubcategoriesList() ?: emptyList() }
                val budgetsDeferred = async { budgetDao.getAllBudgetsList() }
                val expensesDeferred = async { expenseDao.getAllExpensesList() }
                val tagsDeferred = async { tagDao?.getAllTagsList() ?: emptyList() }
                BackupData(
                    categories = categoriesDeferred.await(),
                    subcategories = subcategoriesDeferred.await(),
                    budgets = budgetsDeferred.await(),
                    expenses = expensesDeferred.await(),
                    tags = tagsDeferred.await(),
                    currencySymbol = currencySymbol.value
                )
            }
        }
        return withContext(defaultDispatcher) {
            backupEncodeJson.encodeToString(BackupData.serializer(), backupData)
        }
    }

    suspend fun restoreBackupFromJson(jsonString: String): Boolean {
        return try {
            val backupData = withContext(defaultDispatcher) {
                backupDecodeJson.decodeFromString(BackupData.serializer(), jsonString)
            }

            val seenCategoryIds = HashSet<Int>(backupData.categories.size)
            val sanitizedCategories = backupData.categories
                .mapNotNull { category ->
                    val trimmedName = category.name.trim()
                    if (trimmedName.isEmpty()) {
                        null
                    } else if (category.id > 0 && !seenCategoryIds.add(category.id)) {
                        null
                    } else {
                        category.copy(name = trimmedName)
                    }
                }
            val validCategoryIds = sanitizedCategories
                .asSequence()
                .map { it.id }
                .filter { it > 0 }
                .toHashSet()

            val seenSubIds = HashSet<Int>(backupData.subcategories.size)
            val seenSubKeys = HashSet<String>(backupData.subcategories.size)
            val sanitizedSubcategories = backupData.subcategories
                .mapNotNull { sub ->
                    val trimmedName = sub.name.trim()
                    if (trimmedName.isEmpty() || sub.categoryId !in validCategoryIds) {
                        null
                    } else if (sub.id > 0 && !seenSubIds.add(sub.id)) {
                        null
                    } else {
                        val key = "${sub.categoryId}|${trimmedName.lowercase()}"
                        if (!seenSubKeys.add(key)) null else sub.copy(name = trimmedName)
                    }
                }
            val subcategoryParentById = HashMap<Int, Int>(sanitizedSubcategories.size)
            for (sub in sanitizedSubcategories) {
                if (sub.id > 0) {
                    subcategoryParentById[sub.id] = sub.categoryId
                }
            }

            val sanitizedBudgets = backupData.budgets
                .filter {
                    it.amount.isFinite() &&
                        it.amount >= 0.0 &&
                        it.month in 1..12 &&
                        it.year in 1900..2100
                }

            val sanitizedExpenses = backupData.expenses
                .mapNotNull { expense ->
                    val trimmedTitle = expense.title.trim()
                    if (trimmedTitle.isEmpty() || !expense.amount.isFinite() || expense.amount < 0.0) {
                        null
                    } else {
                        val validCategoryId = expense.categoryId?.takeIf { it > 0 && it in validCategoryIds }
                        val expSubId = expense.subcategoryId
                        val validSubcategoryId = if (
                            validCategoryId != null &&
                            expSubId != null &&
                            expSubId > 0 &&
                            subcategoryParentById[expSubId] == validCategoryId
                        ) {
                            expSubId
                        } else {
                            null
                        }
                        val validTag = expense.tag.trim().ifBlank { "Daily" }
                        expense.copy(
                            title = trimmedTitle,
                            categoryId = validCategoryId,
                            subcategoryId = validSubcategoryId,
                            tag = validTag,
                        )
                    }
                }

            val seenTagKeys = HashSet<String>(backupData.tags.size)
            val sanitizedTags = backupData.tags
                .mapNotNull { tag ->
                    val trimmedName = tag.name.trim()
                    val validMonth = tag.month == null || tag.month in 1..12
                    val validYear = tag.year == null || tag.year in 1900..2100
                    if (
                        trimmedName.isEmpty() ||
                        trimmedName.lowercase() in RESERVED_FILTER_ONLY_TAG_NAMES ||
                        !validMonth ||
                        !validYear
                    ) {
                        null
                    } else {
                        val key = "${trimmedName.lowercase()}|${tag.year}|${tag.month}"
                        if (!seenTagKeys.add(key)) {
                            null
                        } else {
                            val safeBudget = if (tag.budget.isFinite() && tag.budget >= 0.0) tag.budget else 0.0
                            tag.copy(name = trimmedName, budget = safeBudget)
                        }
                    }
                }

            val restoreBlock: suspend () -> Unit = {
                expenseDao.deleteAllExpenses()
                subcategoryDao?.deleteAllSubcategories()
                budgetDao.deleteAllBudgets()
                categoryDao.deleteAllCategories()
                tagDao?.deleteAllTags()

                if (sanitizedCategories.isNotEmpty()) {
                    categoryDao.insertCategories(sanitizedCategories)
                } else {
                    ensureDefaultCategories()
                }
                if (sanitizedSubcategories.isNotEmpty()) {
                    subcategoryDao?.insertSubcategories(sanitizedSubcategories)
                }
                if (sanitizedBudgets.isNotEmpty()) {
                    budgetDao.insertBudgets(sanitizedBudgets)
                }
                if (sanitizedExpenses.isNotEmpty()) {
                    expenseDao.insertExpenses(sanitizedExpenses)
                }
                if (sanitizedTags.isNotEmpty()) {
                    tagDao?.insertTags(sanitizedTags)
                } else {
                    ensureDefaultTags()
                }
            }

            withContext(ioDispatcher) {
                if (database != null) {
                    database.withTransaction {
                        restoreBlock()
                    }
                } else {
                    restoreBlock()
                }
            }

            dailyTagMutex.withLock {
                ensuredDailyTags.clear()
            }

            if (backupData.currencySymbol.isNotBlank()) {
                setCurrencySymbol(backupData.currencySymbol)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    val allExpenses: Flow<List<Expense>> = expenseDao.getAllExpenses()

    val expenseSpendRows: Flow<List<ExpenseSpendRow>> = expenseDao.getExpenseSpendRows()

    fun getExpensesInRange(startDate: Long, endDate: Long): Flow<List<Expense>> =
        expenseDao.getExpensesInRange(startDate, endDate)

    suspend fun insertExpense(expense: Expense) = expenseDao.insertExpense(expense)

    suspend fun updateExpense(expense: Expense) = expenseDao.updateExpense(expense)

    suspend fun deleteExpense(expense: Expense) = expenseDao.deleteExpense(expense)

    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()

    suspend fun ensureDefaultCategories() {
        if (categoryDao.getCategoryCount() == 0) {
            val defaultCategories = listOf(
                Category(name = "Food", color = 0xFF4CAF50, iconName = "food"),
                Category(name = "Grocery", color = 0xFF1B5E20, iconName = "grocery"),
                Category(name = "Snack", color = 0xFFEF6C00, iconName = "snack"),
                Category(name = "Beverage", color = 0xFF00796B, iconName = "beverage"),
                Category(name = "Transport", color = 0xFF2196F3, iconName = "bus"),
                Category(name = "Tech & Electronics", color = 0xFF00BCD4, iconName = "tech"),
                Category(name = "Subscription", color = 0xFF673AB7, iconName = "subscription"),
                Category(name = "Recharge", color = 0xFFFF9800, iconName = "recharge"),
                Category(name = "Bills", color = 0xFF0277BD, iconName = "bills"),
                Category(name = "Tea/Coffee", color = 0xFF795548, iconName = "coffee"),
                Category(name = "Miscellaneous", color = 0xFF607D8B, iconName = "default"),
                Category(name = "Shopping", color = 0xFFE91E63, iconName = "shopping"),
                Category(name = "Health", color = 0xFFF44336, iconName = "health"),
            )
            categoryDao.insertCategories(defaultCategories)
        }
    }

    suspend fun insertCategory(category: Category) = categoryDao.insertCategory(category)

    suspend fun updateCategory(category: Category) = categoryDao.updateCategory(category)

    suspend fun deleteCategory(category: Category) = categoryDao.deleteCategory(category)

    val allSubcategories: Flow<List<Subcategory>> = subcategoryDao?.getAllSubcategories() ?: flowOf(emptyList())

    suspend fun insertSubcategory(categoryId: Int, name: String) {
        if (subcategoryDao == null) return
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val existing = subcategoryDao.getSubcategoriesForCategoryList(categoryId)
        if (existing.any { it.name.equals(trimmed, ignoreCase = true) }) return
        subcategoryDao.insertSubcategory(Subcategory(categoryId = categoryId, name = trimmed))
    }

    suspend fun updateSubcategory(subcategory: Subcategory) {
        if (subcategoryDao == null) return
        val trimmed = subcategory.name.trim()
        if (trimmed.isEmpty()) return
        val existing = subcategoryDao.getSubcategoriesForCategoryList(subcategory.categoryId)
        if (existing.any { it.id != subcategory.id && it.name.equals(trimmed, ignoreCase = true) }) return
        subcategoryDao.updateSubcategory(subcategory.copy(name = trimmed))
    }

    suspend fun deleteSubcategory(subcategory: Subcategory) {
        subcategoryDao?.deleteSubcategory(subcategory)
    }

    val allTags: Flow<List<Tag>> = tagDao?.getAllTags() ?: flowOf(listOf(Tag(name = "Daily")))

    suspend fun ensureDailyTagForMonth(year: Int, month: Int): Tag {
        if (tagDao == null) return Tag(name = "Daily", year = year, month = month)
        val key = packYearMonth(year, month)
        return dailyTagMutex.withLock {
            ensuredDailyTags[key]?.let { return@withLock it }

            val existing = tagDao.getDailyTagForMonth(year, month)
            if (existing != null) {
                ensuredDailyTags[key] = existing
                return@withLock existing
            }

            val legacy = tagDao.getLegacyDailyTag()
            if (legacy != null) {
                val updated = legacy.copy(year = year, month = month)
                tagDao.updateTag(updated)
                ensuredDailyTags[key] = updated
                return@withLock updated
            }

            val newTag = Tag(
                name = "Daily",
                year = year,
                month = month,
                isIncludedInMonthlyTotal = true,
                budget = 0.0
            )
            tagDao.insertTag(newTag)
            val inserted = tagDao.getDailyTagForMonth(year, month) ?: newTag
            ensuredDailyTags[key] = inserted
            inserted
        }
    }

    suspend fun ensureDefaultTags() {
        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR)
        val currentMonth = cal.get(Calendar.MONTH) + 1
        ensureDailyTagForMonth(currentYear, currentMonth)
    }

    fun getTagsForMonth(year: Int, month: Int): Flow<List<Tag>> {
        val baseFlow = tagDao?.getTagsForMonth(year, month)
            ?: tagDao?.getAllTags()?.map { list -> list.filter { it.year == year && it.month == month } }
            ?: flowOf(listOf(Tag(name = "Daily", year = year, month = month)))
        return baseFlow.onStart {
            ensureDailyTagForMonth(year, month)
        }
    }

    suspend fun insertTag(tag: Tag) {
        if (tagDao == null) return
        val trimmedName = tag.name.trim()
        if (trimmedName.isEmpty() || trimmedName.lowercase() in RESERVED_FILTER_ONLY_TAG_NAMES) return
        val safeBudget = if (tag.budget.isFinite() && tag.budget >= 0.0) tag.budget else 0.0

        if (trimmedName.equals("Daily", ignoreCase = true) && tag.year != null && tag.month != null) {
            val ensured = ensureDailyTagForMonth(tag.year, tag.month)
            if (ensured.budget != safeBudget || ensured.isIncludedInMonthlyTotal != tag.isIncludedInMonthlyTotal) {
                updateTag(
                    ensured.copy(
                        budget = safeBudget,
                        isIncludedInMonthlyTotal = tag.isIncludedInMonthlyTotal,
                    )
                )
            }
            return
        }

        val existingTags = if (tag.year != null && tag.month != null) {
            tagDao.getTagsForMonthList(tag.year, tag.month)
        } else {
            tagDao.getAllTagsList()
        }
        if (existingTags.any { it.name.equals(trimmedName, ignoreCase = true) }) return

        tagDao.insertTag(tag.copy(name = trimmedName, budget = safeBudget))
    }

    private fun monthMillisRange(year: Int, month: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val endMillis = cal.timeInMillis
        return startMillis to endMillis
    }

    suspend fun updateTag(tag: Tag) {
        if (tagDao == null) return
        val safeBudget = if (tag.budget.isFinite() && tag.budget >= 0.0) tag.budget else 0.0
        val targetTag = if (tag.id == 0 && tag.name.equals("Daily", ignoreCase = true) && tag.year != null && tag.month != null) {
            val ensured = ensureDailyTagForMonth(tag.year, tag.month)
            ensured.copy(
                isIncludedInMonthlyTotal = tag.isIncludedInMonthlyTotal,
                budget = safeBudget
            )
        } else {
            tag.copy(budget = safeBudget)
        }
        tagDao.updateTag(targetTag)
        if (targetTag.name.equals("Daily", ignoreCase = true) && targetTag.year != null && targetTag.month != null) {
            dailyTagMutex.withLock {
                ensuredDailyTags[packYearMonth(targetTag.year, targetTag.month)] = targetTag
            }
        }
    }

    suspend fun renameTag(tag: Tag, newName: String): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isBlank() || tag.name == trimmed) return false
        if (tag.name.equals("Daily", ignoreCase = true)) return false
        if (trimmed.lowercase() in RESERVED_RENAME_TAG_NAMES) return false

        if (tagDao != null) {
            val scopeTags = if (tag.year != null && tag.month != null) {
                tagDao.getTagsForMonthList(tag.year, tag.month)
            } else {
                tagDao.getAllTagsList()
            }
            if (scopeTags.any { it.id != tag.id && it.name.equals(trimmed, ignoreCase = true) }) {
                return false
            }
        }

        val oldName = tag.name

        val renameBlock: suspend () -> Unit = {
            tagDao?.updateTag(tag.copy(name = trimmed))
            if (tag.year != null && tag.month != null) {
                val (startMillis, endMillis) = monthMillisRange(tag.year, tag.month)
                expenseDao.renameTagInDateRange(oldName, trimmed, startMillis, endMillis)
            } else {
                expenseDao.renameTagAll(oldName, trimmed)
            }
        }

        if (database != null) {
            database.withTransaction { renameBlock() }
        } else {
            renameBlock()
        }

        if (oldName.equals("Daily", ignoreCase = true)) {
            dailyTagMutex.withLock { ensuredDailyTags.clear() }
        }
        return true
    }

    suspend fun deleteTag(tag: Tag) {
        val deleteBlock: suspend () -> Unit = {
            tagDao?.deleteTag(tag)
            if (!tag.name.equals("Daily", ignoreCase = true)) {
                if (tag.year != null && tag.month != null) {
                    val (startMillis, endMillis) = monthMillisRange(tag.year, tag.month)
                    expenseDao.renameTagInDateRange(tag.name, "Daily", startMillis, endMillis)
                } else {
                    expenseDao.renameTagAll(tag.name, "Daily")
                }
            }
        }
        if (database != null) {
            database.withTransaction { deleteBlock() }
        } else {
            deleteBlock()
        }
        if (tag.name.equals("Daily", ignoreCase = true) && tag.year != null && tag.month != null) {
            dailyTagMutex.withLock {
                ensuredDailyTags.remove(packYearMonth(tag.year, tag.month))
            }
        }
    }

    companion object {
        private const val KEY_BACKUP_FOLDER_URI = "backup_folder_uri"
        private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        private const val KEY_LAST_FOLDER_PROMPT_DATE = "last_folder_prompt_date"
        private const val KEY_LAST_BACKUP_DATE = "last_backup_date"
        private const val LEGACY_KEY_DAILY_BACKUP_REMINDER_ENABLED = "daily_backup_reminder_enabled"
        private const val LEGACY_KEY_LAST_BACKUP_REMINDER_DATE = "last_backup_reminder_date"

        private val RESERVED_FILTER_ONLY_TAG_NAMES = setOf("monthly", "monthly total", "all", "all tags")
        private val RESERVED_RENAME_TAG_NAMES = RESERVED_FILTER_ONLY_TAG_NAMES + "daily"

        private val backupEncodeJson = Json {
            prettyPrint = true
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

        private val backupDecodeJson = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        private fun resolveTreeFolderDisplayName(context: Context?, uriString: String?): String? {
            if (uriString.isNullOrBlank()) return null
            if (context == null) {
                val decoded = runCatching { URLDecoder.decode(uriString, "UTF-8") }.getOrDefault(uriString)
                val colonIdx = decoded.lastIndexOf(':')
                return if (colonIdx >= 0) {
                    decoded.substring(colonIdx + 1).ifBlank { "Internal Storage" }
                } else {
                    decoded.substringAfterLast('/').ifBlank { "Selected Folder" }
                }
            }
            return try {
                val treeUri = uriString.toUri()
                val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
                if (treeDocId.startsWith("primary:")) {
                    return treeDocId.removePrefix("primary:").ifBlank { "Internal Storage" }
                }
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
                context.contentResolver.query(
                    docUri,
                    arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)
                        if (!name.isNullOrBlank()) return name
                    }
                }
                val colonIndex = treeDocId.indexOf(':')
                if (colonIndex >= 0) {
                    treeDocId.substring(colonIndex + 1).ifBlank { "Selected Folder" }
                } else {
                    treeDocId.ifBlank { "Selected Folder" }
                }
            } catch (_: Exception) {
                "Selected Folder"
            }
        }
    }
}
