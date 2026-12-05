@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import com.capycdr678.expensetracker.data.FolderReadResult
import com.capycdr678.expensetracker.data.models.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import com.capycdr678.expensetracker.ui.components.CategoryIcons
import com.capycdr678.expensetracker.ui.components.TagIcons
import com.capycdr678.expensetracker.ui.theme.getCategoryColor
import com.capycdr678.expensetracker.ui.theme.isAppDarkTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.capycdr678.expensetracker.ui.theme.ExpenseTrackerTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.capycdr678.expensetracker.ui.components.formatAmountForInput
import com.capycdr678.expensetracker.ui.components.parseStrictAmount
import com.capycdr678.expensetracker.ui.components.rememberToday
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.ui.viewmodel.ExpenseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class CurrencyOption(
    val symbol: String,
    val code: String,
    val name: String,
) {
    val label: String get() = "$name ($symbol)"
}

val SUPPORTED_CURRENCIES = listOf(
    CurrencyOption("₹", "INR", "Indian Rupee"),
    CurrencyOption("$", "USD", "US Dollar"),
    CurrencyOption("€", "EUR", "Euro"),
    CurrencyOption("£", "GBP", "British Pound"),
    CurrencyOption("¥", "JPY", "Japanese Yen"),
    CurrencyOption("C$", "CAD", "Canadian Dollar"),
    CurrencyOption("A$", "AUD", "Australian Dollar"),
    CurrencyOption("CHF", "CHF", "Swiss Franc"),
    CurrencyOption("S$", "SGD", "Singapore Dollar"),
    CurrencyOption("kr", "SEK", "Swedish Krona")
)

private val CURRENCY_BY_SYMBOL: Map<String, CurrencyOption> =
    SUPPORTED_CURRENCIES.associateBy { it.symbol }

private val MONTH_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val RESERVED_TAG_NAMES = setOf("daily", "monthly", "monthly total", "all", "all tags")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
    viewModel: ExpenseViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allCategories by viewModel.allCategories.collectAsState()
    val allSubcategories by viewModel.allSubcategories.collectAsState()
    val subcategoriesByCategoryId by viewModel.subcategoriesByCategoryId.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val currencySymbol by viewModel.currencySymbol.collectAsState()
    val backupFolderDisplayName by viewModel.backupFolderDisplayName.collectAsState()
    val autoBackupEnabled by viewModel.autoBackupEnabled.collectAsState()
    val lastBackupDate by viewModel.lastBackupDate.collectAsState()

    var showCurrencySheet by remember { mutableStateOf(false) }
    var isBackupDropdownExpanded by remember { mutableStateOf(false) }
    var showDisableAutoBackupConfirm by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var restoreErrorMessage by remember { mutableStateOf<String?>(null) }
    var restoreErrorOfferFileManager by remember { mutableStateOf(false) }
    var isRestoreInProgress by remember { mutableStateOf(false) }

    var showBudgetAndTagsDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    val today = rememberToday()
    val currentYear = today.year
    val currentMonthNumber = today.monthValue

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val selectBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: SecurityException) {
            }
            viewModel.setBackupFolderUri(uri.toString())
            Toast.makeText(context, "Backup folder updated", Toast.LENGTH_SHORT).show()
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val jsonString = viewModel.createBackupJson()
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: error("Unable to open destination file")
                        stream.use { output ->
                            output.write(jsonString.toByteArray(Charsets.UTF_8))
                        }
                    }
                    viewModel.saveLocalBackupCopy(viewModel.backupFileNameForToday(), jsonString)
                    viewModel.markBackupCompletedToday()
                    Toast.makeText(context, "Backup created successfully!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to create backup: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val handleRestoreUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            coroutineScope.launch {
                when (val result = viewModel.readBackupFile(uri.toString())) {
                    is FolderReadResult.Success -> {
                        pendingRestoreJson = result.content
                    }
                    is FolderReadResult.PermissionDenied -> {
                        val isExternalStorageIssue =
                            result.message.contains("externalstorage", ignoreCase = true) ||
                                result.message.contains("media/", ignoreCase = true)
                        restoreErrorOfferFileManager = isExternalStorageIssue
                        restoreErrorMessage = if (isExternalStorageIssue) {
                            "Android's Internal Storage picker blocked reading this file.\n\nSelect the backup from Downloads / Recent, or pick it using File Manager."
                        } else {
                            "Permission denied reading selected file: ${result.message}"
                        }
                    }
                    is FolderReadResult.Failure -> {
                        restoreErrorOfferFileManager = false
                        restoreErrorMessage = result.message
                    }
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleRestoreUri
    )

    val fileManagerRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = handleRestoreUri
    )

    val autoBackupSubtitle = remember(lastBackupDate, autoBackupEnabled) {
        if (!autoBackupEnabled) {
            "Off (manual only)"
        } else if (lastBackupDate != null) {
            val formatted = runCatching {
                LocalDate.parse(lastBackupDate).format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US))
            }.getOrDefault(lastBackupDate!!)
            "Last backup: $formatted"
        } else {
            "Daily on first open"
        }
    }

    val currentCurrencyOption = remember(currencySymbol) {
        CURRENCY_BY_SYMBOL[currencySymbol]
    }
    val currentCurrencyLabel = remember(currentCurrencyOption, currencySymbol) {
        currentCurrencyOption?.let { "${it.name} (${it.code})" } ?: currencySymbol
    }

    val budgetAndTagsSummary = remember(allTags, currentYear, currentMonthNumber, currencySymbol) {
        var count = 0
        var hasDaily = false
        var totalBudget = 0.0
        for (tag in allTags) {
            if (tag.year == currentYear && tag.month == currentMonthNumber) {
                count++
                if (tag.name.equals("Daily", ignoreCase = true)) hasDaily = true
                if (tag.isIncludedInMonthlyTotal) totalBudget += tag.budget
            }
        }
        if (!hasDaily) count++
        val tagWord = if (count == 1) "tag" else "tags"

        if (totalBudget > 0) {
            val formatted = if (totalBudget % 1.0 == 0.0) {
                String.format(Locale.US, "%,d", totalBudget.toLong())
            } else {
                String.format(Locale.US, "%,.2f", totalBudget)
            }
            "$currencySymbol$formatted set for current month ($count $tagWord)"
        } else {
            "No budget set ($count $tagWord)"
        }
    }

    val categorySummary = remember(allCategories, allSubcategories) {
        if (allCategories.isEmpty()) {
            "No categories added"
        } else {
            val catPart = "${allCategories.size} ${if (allCategories.size == 1) "category" else "categories"}"
            val subCount = allSubcategories.size
            if (subCount > 0) {
                val subWord = if (subCount == 1) "subcategory" else "subcategories"
                "$catPart • $subCount $subWord"
            } else {
                catPart
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "Preferences",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column {
                        ListItem(
                            headlineContent = { Text("Currency", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(currentCurrencyLabel, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                            leadingContent = {
                                SettingsIconBox(
                                    icon = Icons.Rounded.CurrencyExchange,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = currencySymbol,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        Icons.Rounded.ArrowDropDown,
                                        contentDescription = "Select Currency",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCurrencySheet = true }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            thickness = 1.dp
                        )

                        ListItem(
                            headlineContent = { Text("Budget & Tags", fontWeight = FontWeight.SemiBold) },
                            supportingContent = {
                                Text(
                                    budgetAndTagsSummary,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingContent = {
                                SettingsIconBox(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            },
                            trailingContent = {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = "Manage Budget & Tags",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showBudgetAndTagsDialog = true }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            thickness = 1.dp
                        )

                        ListItem(
                            headlineContent = { Text("Categories", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(categorySummary, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                            leadingContent = {
                                SettingsIconBox(
                                    icon = Icons.Rounded.Category,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            },
                            trailingContent = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { showAddCategoryDialog = true },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Add Category",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Manage Categories",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCategoryDialog = true }
                        )
                    }
                }
            }

            Column {
                Text(
                    text = "Data Management",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column {
                        ListItem(
                            headlineContent = { Text("Backup Folder", fontWeight = FontWeight.SemiBold) },
                            supportingContent = {
                                Text(
                                    backupFolderDisplayName ?: "Not set",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingContent = {
                                SettingsIconBox(
                                    icon = Icons.Rounded.FolderOpen,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            },
                            trailingContent = {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Choose Backup Folder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectBackupFolderLauncher.launch(null)
                                }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            thickness = 1.dp
                        )

                        ListItem(
                            headlineContent = { Text("Auto Backup", fontWeight = FontWeight.SemiBold) },
                            supportingContent = {
                                Text(
                                    autoBackupSubtitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingContent = {
                                SettingsIconBox(
                                    icon = Icons.Rounded.NotificationsActive,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            },
                            trailingContent = {
                                Switch(
                                    checked = autoBackupEnabled,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            viewModel.setAutoBackupEnabled(true)
                                        } else {
                                            showDisableAutoBackupConfirm = true
                                        }
                                    }
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (autoBackupEnabled) {
                                        showDisableAutoBackupConfirm = true
                                    } else {
                                        viewModel.setAutoBackupEnabled(true)
                                    }
                                }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            thickness = 1.dp
                        )

                        Box {
                            ListItem(
                                headlineContent = { Text("Backup & Restore", fontWeight = FontWeight.SemiBold) },
                                supportingContent = { Text("Export or restore your expense data", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                leadingContent = {
                                    SettingsIconBox(
                                        icon = Icons.Rounded.Backup,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        iconColor = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingContent = {
                                    Icon(
                                        Icons.Rounded.ArrowDropDown,
                                        contentDescription = "Backup Options",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isBackupDropdownExpanded = true }
                            )

                            DropdownMenu(
                                expanded = isBackupDropdownExpanded,
                                onDismissRequest = { isBackupDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Create / Export Backup") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.CloudUpload,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        isBackupDropdownExpanded = false
                                        createBackupLauncher.launch(viewModel.backupFileNameForToday())
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Restore Backup") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.CloudDownload,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        isBackupDropdownExpanded = false
                                        restoreBackupLauncher.launch(
                                            arrayOf("application/json", "text/plain", "application/octet-stream")
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showBudgetAndTagsDialog) {
        BudgetAndTagsDialog(
            tags = allTags,
            currencySymbol = currencySymbol,
            onAddTag = { name, year, month, initialBudget ->
                viewModel.insertTag(
                    Tag(
                        name = name,
                        year = year,
                        month = month,
                        isIncludedInMonthlyTotal = true,
                        budget = initialBudget
                    )
                )
            },
            onUpdateTagBudget = { tag, newBudget ->
                viewModel.updateTagBudget(tag, newBudget)
            },
            onDeleteTag = { tag ->
                viewModel.deleteTag(tag)
            },
            onRenameTag = { tag, newName ->
                viewModel.renameTag(tag, newName)
            },
            onToggleTagInclusion = { tag, isIncluded ->
                viewModel.updateTagInclusion(tag, isIncluded)
            },
            onDismissRequest = { showBudgetAndTagsDialog = false }
        )
    }

    if (showCategoryDialog) {
        CategoryManagementDialog(
            categories = allCategories,
            subcategoriesByCategoryId = subcategoriesByCategoryId,
            onAddCategory = { name, iconName ->
                viewModel.insertCategory(
                    Category(
                        name = name,
                        color = 0xFF6200EE,
                        iconName = iconName
                    )
                )
            },
            onUpdateCategory = { updated ->
                viewModel.updateCategory(updated)
            },
            onDeleteCategory = { category ->
                viewModel.deleteCategory(category)
            },
            onAddSubcategory = { categoryId, name ->
                viewModel.insertSubcategory(categoryId, name)
            },
            onUpdateSubcategory = { updated ->
                viewModel.updateSubcategory(updated)
            },
            onDeleteSubcategory = { sub ->
                viewModel.deleteSubcategory(sub)
            },
            onOpenAddCategoryDialog = {
                showAddCategoryDialog = true
            },
            onDismissRequest = { showCategoryDialog = false }
        )
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            categories = allCategories,
            onAddCategory = { name, iconName ->
                viewModel.insertCategory(
                    Category(
                        name = name,
                        color = 0xFF6200EE,
                        iconName = iconName
                    )
                )
            },
            onDismissRequest = { showAddCategoryDialog = false }
        )
    }

    if (showCurrencySheet) {
        CurrencySelectionSheet(
            selectedSymbol = currencySymbol,
            onSelectCurrency = { newSymbol ->
                viewModel.setCurrencySymbol(newSymbol)
            },
            onDismiss = { showCurrencySheet = false }
        )
    }

    if (showDisableAutoBackupConfirm) {
        AlertDialog(
            onDismissRequest = { showDisableAutoBackupConfirm = false },
            title = { Text("Turn Off Auto Backup?") },
            text = { Text("Daily backups will no longer be saved automatically when you open the app.") },
            dismissButton = {
                TextButton(onClick = { showDisableAutoBackupConfirm = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setAutoBackupEnabled(false)
                        showDisableAutoBackupConfirm = false
                    }
                ) {
                    Text(
                        "Turn Off",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    val errorMsg = restoreErrorMessage
    if (errorMsg != null) {
        AlertDialog(
            onDismissRequest = {
                restoreErrorMessage = null
                restoreErrorOfferFileManager = false
            },
            title = { Text("Restore Failed") },
            text = { Text(errorMsg) },
            dismissButton = if (restoreErrorOfferFileManager) {
                {
                    TextButton(
                        onClick = {
                            restoreErrorMessage = null
                            restoreErrorOfferFileManager = false
                            fileManagerRestoreLauncher.launch("application/json")
                        }
                    ) {
                        Text("File Manager")
                    }
                }
            } else {
                null
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        restoreErrorMessage = null
                        restoreErrorOfferFileManager = false
                    }
                ) {
                    Text("OK")
                }
            }
        )
    }

    val restoreJson = pendingRestoreJson
    if (restoreJson != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isRestoreInProgress) pendingRestoreJson = null
            },
            title = { Text("Restore Backup?") },
            text = { Text("This will replace all current expenses, categories, budgets, and tags with the selected backup.") },
            dismissButton = {
                TextButton(
                    enabled = !isRestoreInProgress,
                    onClick = { pendingRestoreJson = null }
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isRestoreInProgress,
                    onClick = {
                        isRestoreInProgress = true
                        coroutineScope.launch {
                            try {
                                if (viewModel.restoreBackupFromJson(restoreJson)) {
                                    Toast.makeText(context, "Data restored successfully!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Failed to restore backup!", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed to restore backup: ${e.message}", Toast.LENGTH_SHORT).show()
                            } finally {
                                isRestoreInProgress = false
                                pendingRestoreJson = null
                            }
                        }
                    }
                ) {
                    Text(
                        "Restore",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
fun SettingsIconBox(
    icon: ImageVector,
    containerColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun BudgetAndTagsDialog(
    tags: List<Tag>,
    currencySymbol: String,
    onAddTag: (name: String, year: Int?, month: Int?, initialBudget: Double) -> Unit,
    onUpdateTagBudget: (Tag, Double) -> Unit,
    onDeleteTag: (Tag) -> Unit,
    onRenameTag: (Tag, String) -> Unit,
    onToggleTagInclusion: (Tag, Boolean) -> Unit,
    onDismissRequest: () -> Unit
) {
    val today = rememberToday()
    var selectedYear by remember { mutableIntStateOf(today.year) }
    var selectedMonth by remember { mutableIntStateOf(today.monthValue) }

    var tagToDelete by remember { mutableStateOf<Tag?>(null) }
    var tagForOptions by remember { mutableStateOf<Tag?>(null) }
    var tagToRename by remember { mutableStateOf<Tag?>(null) }
    var renameTagNameInput by remember { mutableStateOf("") }
    var tagToEditBudget by remember { mutableStateOf<Tag?>(null) }
    var editBudgetInput by remember { mutableStateOf("") }

    val monthNames = MONTH_NAMES

    val monthlyTotalsByMonth = remember(tags, selectedYear) {
        val totals = HashMap<Int, Double>(12)
        for (tag in tags) {
            if (tag.year == selectedYear && tag.month != null && tag.isIncludedInMonthlyTotal) {
                totals[tag.month] = (totals[tag.month] ?: 0.0) + tag.budget
            }
        }
        totals
    }

    val visibleTags = remember(tags, selectedYear, selectedMonth) {
        val monthTags = tags.filter { tag ->
            tag.year == selectedYear && tag.month == selectedMonth
        }
        val monthNamesLower = monthTags.mapTo(HashSet(monthTags.size)) { it.name.lowercase() }
        val legacyGlobals = tags.filter { tag ->
            (tag.year == null || tag.month == null) && tag.name.lowercase() !in monthNamesLower
        }
        val combined = monthTags + legacyGlobals
        if (combined.none { it.name.equals("Daily", ignoreCase = true) }) {
            listOf(Tag(name = "Daily", year = selectedYear, month = selectedMonth, isIncludedInMonthlyTotal = true, budget = 0.0)) + combined
        } else {
            combined
        }
    }

    val activeMonthFullName = remember(selectedMonth) {
        Month.of(selectedMonth).getDisplayName(TextStyle.FULL, Locale.getDefault())
    }

    val overallTotalBudget = remember(visibleTags) {
        visibleTags.sumOf { if (it.isIncludedInMonthlyTotal) it.budget else 0.0 }
    }
    val totalBudgetFormatted = remember(overallTotalBudget, currencySymbol) {
        val amountStr = if (overallTotalBudget % 1.0 == 0.0) {
            String.format(Locale.US, "%,d", overallTotalBudget.toLong())
        } else {
            String.format(Locale.US, "%,.2f", overallTotalBudget)
        }
        "$currencySymbol$amountStr"
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Icon(
                Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Budget & Tags",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Select Month & Year",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = { selectedYear-- },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Previous Year",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "$selectedYear",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { selectedYear++ },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Next Year",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (row in 0 until 4) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    for (col in 0 until 3) {
                                        val monthIdx = row * 3 + col
                                        val monthNum = monthIdx + 1
                                        val isSel = selectedMonth == monthNum
                                        val monthName = monthNames[monthIdx]

                                        val totalBudgetForMonth = monthlyTotalsByMonth[monthNum] ?: 0.0
                                        val hasBudget = totalBudgetForMonth > 0

                                        val displayAmount = if (hasBudget) {
                                            if (totalBudgetForMonth % 1.0 == 0.0)
                                                "$currencySymbol${totalBudgetForMonth.toLong()}"
                                            else
                                                "$currencySymbol${String.format(Locale.US, "%.0f", totalBudgetForMonth)}"
                                        } else "-"

                                        Surface(
                                            onClick = { selectedMonth = monthNum },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSel) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else if (hasBudget) {
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = if (isSel) {
                                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                            } else {
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                            ) {
                                                Text(
                                                    text = monthName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = displayAmount,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (hasBudget) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else if (hasBudget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedCard(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Total Monthly Budget: $totalBudgetFormatted",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val includedCount = visibleTags.count { it.isIncludedInMonthlyTotal }
                        val includedWord = if (includedCount == 1) "tag" else "tags"
                        Text(
                            text = "For $activeMonthFullName $selectedYear ($includedCount $includedWord included)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val existingTagNamesLower = remember(visibleTags) {
                    visibleTags.mapTo(HashSet(visibleTags.size)) { it.name.lowercase() }
                }
                AddTagForm(
                    currencySymbol = currencySymbol,
                    existingTagNamesLower = existingTagNamesLower,
                    onAddTag = { name, initialBudget ->
                        onAddTag(name, selectedYear, selectedMonth, initialBudget)
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Text(
                    text = "Tags for $activeMonthFullName $selectedYear (${visibleTags.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                if (visibleTags.isEmpty()) {
                    Text(
                        text = "No tags for $activeMonthFullName $selectedYear",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        visibleTags.forEach { tag ->
                            androidx.compose.runtime.key(tag.id, tag.name) {
                                TagBudgetItemCard(
                                    tag = tag,
                                    currencySymbol = currencySymbol,
                                    monthNames = monthNames,
                                    onLongClick = { tagForOptions = tag }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Done")
            }
        }
    )

    if (tagForOptions != null) {
        val tag = tagForOptions!!
        val isDaily = tag.name.equals("Daily", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { tagForOptions = null },
            icon = {
                Icon(
                    imageVector = TagIcons.getIcon(tag.name),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = { Text(text = tag.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        onClick = {
                            tagToEditBudget = tag
                            editBudgetInput = if (tag.budget > 0) formatAmountForInput(tag.budget) else ""
                            tagForOptions = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "Edit Budget",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Edit Budget",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val formatted = if (tag.budget % 1.0 == 0.0) {
                                    "$currencySymbol${tag.budget.toLong()}"
                                } else {
                                    "$currencySymbol${String.format(Locale.US, "%.2f", tag.budget)}"
                                }
                                Text(
                                    text = "Current: $formatted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            onToggleTagInclusion(tag, !tag.isIncludedInMonthlyTotal)
                            tagForOptions = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                if (tag.isIncludedInMonthlyTotal) Icons.Default.Close else Icons.Default.Check,
                                contentDescription = "Toggle Monthly Total Inclusion",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (tag.isIncludedInMonthlyTotal) "Exclude from Monthly Total" else "Include in Monthly Total",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (tag.isIncludedInMonthlyTotal) "Currently included in monthly total" else "Currently excluded from monthly total",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            if (!isDaily) {
                                tagToRename = tag
                                renameTagNameInput = tag.name
                                tagForOptions = null
                            }
                        },
                        enabled = !isDaily,
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDaily) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Rename Tag",
                                tint = if (isDaily) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Rename Tag",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = if (isDaily) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (!isDaily) {
                                tagToDelete = tag
                                tagForOptions = null
                            }
                        },
                        enabled = !isDaily,
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDaily) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete Tag",
                                tint = if (isDaily) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Delete Tag",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = if (isDaily) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { tagForOptions = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (tagToEditBudget != null) {
        val tag = tagToEditBudget!!
        val trimmedBudget = editBudgetInput.trim()
        val parsedBudget = if (trimmedBudget.isEmpty()) 0.0 else parseStrictAmount(trimmedBudget)
        val budgetInvalid = trimmedBudget.isNotEmpty() && (parsedBudget == null || parsedBudget < 0.0)
        AlertDialog(
            onDismissRequest = { tagToEditBudget = null },
            title = { Text("Edit Tag Budget", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Set monthly budget for tag '${tag.name}':")
                    OutlinedTextField(
                        value = editBudgetInput,
                        onValueChange = { editBudgetInput = it },
                        label = { Text("Budget ($currencySymbol)") },
                        placeholder = { Text("0.00") },
                        isError = budgetInvalid,
                        supportingText = if (budgetInvalid) {
                            { Text("Enter a valid non-negative amount", color = MaterialTheme.colorScheme.error) }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !budgetInvalid,
                    onClick = {
                        val amount = parsedBudget ?: 0.0
                        onUpdateTagBudget(tag, amount)
                        tagToEditBudget = null
                    }
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tagToEditBudget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (tagToRename != null) {
        val tag = tagToRename!!
        val trimmedRename = renameTagNameInput.trim()
        val renameLower = trimmedRename.lowercase()
        val renameError = when {
            trimmedRename.isBlank() -> null
            trimmedRename.equals(tag.name, ignoreCase = false) -> null
            renameLower in RESERVED_TAG_NAMES -> "'$trimmedRename' is reserved"
            visibleTags.any { it.id != tag.id && it.name.equals(trimmedRename, ignoreCase = true) } ->
                "Tag '$trimmedRename' already exists in this month"
            else -> null
        }
        val canRename = trimmedRename.isNotBlank() && trimmedRename != tag.name && renameError == null

        AlertDialog(
            onDismissRequest = { tagToRename = null },
            title = { Text("Rename Tag", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter a new name for tag '${tag.name}':")
                    OutlinedTextField(
                        value = renameTagNameInput,
                        onValueChange = { renameTagNameInput = it },
                        label = { Text("New Tag Name") },
                        isError = renameError != null,
                        supportingText = renameError?.let { msg ->
                            { Text(msg, color = MaterialTheme.colorScheme.error) }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (canRename) {
                            onRenameTag(tag, trimmedRename)
                            tagToRename = null
                        }
                    },
                    enabled = canRename
                ) {
                    Text("Rename", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tagToRename = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (tagToDelete != null) {
        val tag = tagToDelete!!
        AlertDialog(
            onDismissRequest = { tagToDelete = null },
            title = { Text("Delete Tag?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to delete tag '${tag.name}'? Any expenses under this tag in this month will be moved to 'Daily'.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTag(tag)
                        tagToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tagToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AddTagForm(
    currencySymbol: String,
    existingTagNamesLower: Set<String> = emptySet(),
    onAddTag: (name: String, initialBudget: Double) -> Unit,
) {
    var newTagName by remember { mutableStateOf("") }
    var newTagBudgetInput by remember { mutableStateOf("") }

    val trimmedName = newTagName.trim()
    val nameLower = trimmedName.lowercase()
    val tagNameError = when {
        trimmedName.isEmpty() -> null
        nameLower in RESERVED_TAG_NAMES -> "'$trimmedName' is reserved"
        nameLower in existingTagNamesLower -> "Tag '$trimmedName' already exists"
        else -> null
    }
    val trimmedBudget = newTagBudgetInput.trim()
    val parsedBudget = if (trimmedBudget.isEmpty()) 0.0 else parseStrictAmount(trimmedBudget)
    val budgetInvalid = trimmedBudget.isNotEmpty() && (parsedBudget == null || parsedBudget < 0.0)
    val canAdd = trimmedName.isNotEmpty() && tagNameError == null && !budgetInvalid

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Add New Tag",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = newTagName,
                onValueChange = { newTagName = it },
                label = { Text("Tag Name") },
                isError = tagNameError != null,
                supportingText = tagNameError?.let { msg ->
                    { Text(msg, color = MaterialTheme.colorScheme.error) }
                },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )

            OutlinedTextField(
                value = newTagBudgetInput,
                onValueChange = { newTagBudgetInput = it },
                label = { Text("Budget ($currencySymbol)") },
                placeholder = { Text("0") },
                isError = budgetInvalid,
                supportingText = if (budgetInvalid) {
                    { Text("Enter valid amount", color = MaterialTheme.colorScheme.error) }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
        }

        Button(
            onClick = {
                if (canAdd) {
                    onAddTag(trimmedName, parsedBudget ?: 0.0)
                    newTagName = ""
                    newTagBudgetInput = ""
                }
            },
            enabled = canAdd,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Tag")
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Tag")
        }
    }
}

@Composable
private fun TagBudgetItemCard(
    tag: Tag,
    currencySymbol: String,
    monthNames: List<String>,
    onLongClick: () -> Unit
) {
    val formattedBudget = remember(tag.budget, currencySymbol) {
        if (tag.budget % 1.0 == 0.0) {
            "$currencySymbol${String.format(Locale.US, "%,d", tag.budget.toLong())}"
        } else {
            "$currencySymbol${String.format(Locale.US, "%,.2f", tag.budget)}"
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = TagIcons.getIcon(tag.name),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = tag.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (tag.isIncludedInMonthlyTotal) {
                            Color(0xFF4CAF50).copy(alpha = 0.15f)
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                        }
                    ) {
                        Text(
                            text = if (tag.isIncludedInMonthlyTotal) "Included" else "Excluded",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = if (tag.isIncludedInMonthlyTotal) {
                                Color(0xFF2E7D32)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (tag.year != null && tag.month != null) {
                    Text(
                        text = "${monthNames.getOrElse(tag.month - 1) { "" }} ${tag.year}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Budget",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formattedBudget,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun AddCategoryDialog(
    categories: List<Category>,
    onAddCategory: (name: String, iconName: String) -> Unit,
    onDismissRequest: () -> Unit,
    categoryToEdit: Category? = null,
) {
    var newCategoryName by remember(categoryToEdit) { mutableStateOf(categoryToEdit?.name ?: "") }
    var selectedIconName by remember(categoryToEdit) { mutableStateOf(categoryToEdit?.iconName ?: "food") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val isEditMode = categoryToEdit != null

    val validateAndSubmit = {
        val trimmed = newCategoryName.trim()
        if (trimmed.isBlank()) {
            errorMessage = "Category name cannot be empty"
        } else if (categories.any { it.id != categoryToEdit?.id && it.name.equals(trimmed, ignoreCase = true) }) {
            errorMessage = "Category '$trimmed' already exists"
        } else {
            errorMessage = null
            keyboardController?.hide()
            onAddCategory(trimmed, selectedIconName)
            onDismissRequest()
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Icon(
                Icons.Rounded.Category,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isEditMode) "Edit Category" else "Add New Category",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val selectedCatColor = getCategoryColor(selectedIconName)
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = {
                        newCategoryName = it
                        if (errorMessage != null) {
                            errorMessage = null
                        }
                    },
                    label = { Text("Category Name") },
                    leadingIcon = {
                        Surface(
                            shape = CircleShape,
                            color = selectedCatColor.containerColor(),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = CategoryIcons.getIcon(selectedIconName),
                                    contentDescription = "Selected Icon",
                                    tint = selectedCatColor.contentColor(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg ->
                        {
                            Text(
                                text = msg,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { validateAndSubmit() }
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Icon",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${CategoryIcons.options.size} available",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    CategoryIconPickerGrid(
                        selectedIconName = selectedIconName,
                        onSelectIcon = { selectedIconName = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { validateAndSubmit() },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (isEditMode) "Save" else "Add Category")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun CategoryIconPickerGrid(
    selectedIconName: String,
    onSelectIcon: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        val isDark = isAppDarkTheme()
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            contentPadding = PaddingValues(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = CategoryIcons.options,
                key = { it.name },
                contentType = { "icon_option" }
            ) { option ->
                val isSelected = selectedIconName == option.name
                val optionColor = getCategoryColor(option.name)
                val optionContainer = optionColor.containerColor(isDark)
                val optionContent = optionColor.contentColor(isDark)

                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.18f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "iconScale"
                )

                val targetContainerColor = if (isSelected) optionContainer else optionContainer.copy(alpha = 0.5f)
                val animatedContainerColor by animateColorAsState(
                    targetValue = targetContainerColor,
                    animationSpec = tween(durationMillis = 200),
                    label = "containerColor"
                )

                val animatedIconColor by animateColorAsState(
                    targetValue = optionContent,
                    animationSpec = tween(durationMillis = 200),
                    label = "iconColor"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        onClick = { onSelectIcon(option.name) },
                        shape = CircleShape,
                        color = animatedContainerColor,
                        border = if (isSelected)
                            BorderStroke(2.5.dp, optionContent)
                        else
                            BorderStroke(1.dp, optionContent.copy(alpha = 0.2f)),
                        shadowElevation = if (isSelected) 4.dp else 0.dp,
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = animatedIconColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected)
                            optionContent
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryManagementDialog(
    categories: List<Category>,
    subcategoriesByCategoryId: Map<Int, List<Subcategory>> = emptyMap(),
    onAddCategory: ((name: String, iconName: String) -> Unit)? = null,
    onUpdateCategory: ((Category) -> Unit)? = null,
    onDeleteCategory: (Category) -> Unit,
    onAddSubcategory: ((categoryId: Int, name: String) -> Unit)? = null,
    onUpdateSubcategory: ((Subcategory) -> Unit)? = null,
    onDeleteSubcategory: ((Subcategory) -> Unit)? = null,
    onDismissRequest: () -> Unit,
    onOpenAddCategoryDialog: (() -> Unit)? = null
) {
    var categoryForOptions by remember { mutableStateOf<Category?>(null) }
    var categoryForSubcategories by remember { mutableStateOf<Category?>(null) }
    var categoryToEdit by remember { mutableStateOf<Category?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    var showLocalAddDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Icon(
                Icons.Rounded.Category,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Column {
                Text(
                    text = "Manage Categories",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${categories.size} ${if (categories.size == 1) "category" else "categories"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        if (onOpenAddCategoryDialog != null) {
                            onOpenAddCategoryDialog()
                        } else {
                            showLocalAddDialog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Category",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add New Category",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                if (categories.isNotEmpty()) {
                    val isDark = isAppDarkTheme()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = categories,
                            key = { it.id },
                            contentType = { "category" }
                        ) { category ->
                            val catColor = getCategoryColor(category.iconName)
                            val tagLabel = CategoryIcons.getLabel(category.iconName)
                            val catContainerColor = catColor.containerColor(isDark)
                            val catContentColor = catColor.contentColor(isDark)
                            val subCount = subcategoriesByCategoryId[category.id]?.size ?: 0

                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            if (onUpdateCategory != null || onAddSubcategory != null) {
                                                categoryForOptions = category
                                            }
                                        },
                                        onLongClick = {
                                            if (onUpdateCategory != null || onAddSubcategory != null) {
                                                categoryForOptions = category
                                            } else {
                                                categoryToDelete = category
                                            }
                                        }
                                    ),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                border = BorderStroke(1.dp, catContentColor.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = catContainerColor,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = CategoryIcons.getIcon(category.iconName),
                                                contentDescription = category.name,
                                                tint = catContentColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = category.name,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = catContainerColor.copy(alpha = 0.6f)
                                            ) {
                                                Text(
                                                    text = tagLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = catContentColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = when (subCount) {
                                                        0 -> "No items"
                                                        1 -> "1 item"
                                                        else -> "$subCount items"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (onAddSubcategory != null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = catContainerColor.copy(alpha = 0.7f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            IconButton(
                                                onClick = { categoryForSubcategories = category },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = "Add Subcategory to ${category.name}",
                                                    tint = catContentColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Category,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No categories added yet",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Close")
            }
        }
    )

    if (categoryForOptions != null) {
        val targetCat = categoryForOptions!!
        val subCount = subcategoriesByCategoryId[targetCat.id]?.size ?: 0
        AlertDialog(
            onDismissRequest = { categoryForOptions = null },
            title = { Text(targetCat.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (onAddSubcategory != null) {
                        Surface(
                            onClick = {
                                categoryForSubcategories = targetCat
                                categoryForOptions = null
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Category,
                                    contentDescription = "Manage Subcategories",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Manage Subcategories ($subCount)",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (onUpdateCategory != null) {
                        Surface(
                            onClick = {
                                categoryToEdit = targetCat
                                categoryForOptions = null
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit Category",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Edit Category",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            categoryToDelete = targetCat
                            categoryForOptions = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete Category",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Delete Category",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { categoryForOptions = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (categoryForSubcategories != null && onAddSubcategory != null) {
        val targetCat = categoryForSubcategories!!
        SubcategoryManagementDialog(
            category = targetCat,
            subcategories = subcategoriesByCategoryId[targetCat.id].orEmpty(),
            onAddSubcategory = { name -> onAddSubcategory(targetCat.id, name) },
            onUpdateSubcategory = { updated -> onUpdateSubcategory?.invoke(updated) },
            onDeleteSubcategory = { sub -> onDeleteSubcategory?.invoke(sub) },
            onDismissRequest = { categoryForSubcategories = null },
        )
    }

    if (categoryToEdit != null && onUpdateCategory != null) {
        val targetCat = categoryToEdit!!
        AddCategoryDialog(
            categories = categories,
            categoryToEdit = targetCat,
            onAddCategory = { newName, newIconName ->
                onUpdateCategory(targetCat.copy(name = newName, iconName = newIconName))
            },
            onDismissRequest = { categoryToEdit = null }
        )
    }

    if (categoryToDelete != null) {
        val targetCat = categoryToDelete!!
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Delete Category?",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete '${targetCat.name}'? Existing expenses in this category will become Uncategorized.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(targetCat)
                        categoryToDelete = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showLocalAddDialog && onAddCategory != null) {
        AddCategoryDialog(
            categories = categories,
            onAddCategory = onAddCategory,
            onDismissRequest = { showLocalAddDialog = false }
        )
    }
}

@Composable
private fun SubcategoryManagementDialog(
    category: Category,
    subcategories: List<Subcategory>,
    onAddSubcategory: (String) -> Unit,
    onUpdateSubcategory: (Subcategory) -> Unit,
    onDeleteSubcategory: (Subcategory) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var pendingAddName by remember { mutableStateOf<String?>(null) }
    var subcategoryForOptions by remember { mutableStateOf<Subcategory?>(null) }
    var editingSubcategory by remember { mutableStateOf<Subcategory?>(null) }
    var subcategoryToDelete by remember { mutableStateOf<Subcategory?>(null) }
    var renameText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Column {
                Text(
                    text = "${category.name} Subcategories",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                )
                val countLabel = "${subcategories.size} ${if (subcategories.size == 1) "item" else "items"}"
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                fun submitNewSubcategory() {
                    val trimmed = newName.trim()
                    when {
                        trimmed.isEmpty() -> errorMsg = "Enter a name"
                        subcategories.any { it.name.equals(trimmed, ignoreCase = true) } ->
                            errorMsg = "Already exists"
                        else -> {
                            errorMsg = null
                            pendingAddName = trimmed
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = {
                            newName = it
                            if (errorMsg != null) errorMsg = null
                        },
                        placeholder = { Text("Subcategory name") },
                        singleLine = true,
                        isError = errorMsg != null,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { submitNewSubcategory() },
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Button(
                        onClick = { submitNewSubcategory() },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Add")
                    }
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (subcategories.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(
                            items = subcategories,
                            key = { it.id },
                        ) { sub ->
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = { subcategoryForOptions = sub },
                                    ),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = sub.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Done")
            }
        },
    )

    if (subcategoryForOptions != null) {
        val targetSub = subcategoryForOptions!!
        AlertDialog(
            onDismissRequest = { subcategoryForOptions = null },
            title = { Text(targetSub.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        onClick = {
                            editingSubcategory = targetSub
                            renameText = targetSub.name
                            subcategoryForOptions = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Subcategory",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Edit Subcategory",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            subcategoryToDelete = targetSub
                            subcategoryForOptions = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Subcategory",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Delete Subcategory",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { subcategoryForOptions = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (pendingAddName != null) {
        val candidateName = pendingAddName!!
        AlertDialog(
            onDismissRequest = { pendingAddName = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = {
                Text(
                    text = "Add Subcategory?",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Text(
                    text = "Add '$candidateName' under ${category.name}?",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddSubcategory(candidateName)
                        newName = ""
                        errorMsg = null
                        pendingAddName = null
                    },
                ) {
                    Text(
                        text = "Add",
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAddName = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (subcategoryToDelete != null) {
        val targetSub = subcategoryToDelete!!
        AlertDialog(
            onDismissRequest = { subcategoryToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = {
                Text(
                    text = "Delete Subcategory?",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete '${targetSub.name}'? Existing expenses using it will stay in ${category.name}.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSubcategory(targetSub)
                        subcategoryToDelete = null
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { subcategoryToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (editingSubcategory != null) {
        val targetSub = editingSubcategory!!
        val trimmed = renameText.trim()
        val duplicate = trimmed.isNotEmpty() && subcategories.any {
            it.id != targetSub.id && it.name.equals(trimmed, ignoreCase = true)
        }
        val canSave = trimmed.isNotEmpty() && !duplicate

        fun submitRename() {
            if (canSave) {
                onUpdateSubcategory(targetSub.copy(name = trimmed))
                editingSubcategory = null
            }
        }

        AlertDialog(
            onDismissRequest = { editingSubcategory = null },
            title = { Text("Rename Subcategory", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    isError = duplicate,
                    supportingText = if (duplicate) {
                        { Text("Already exists", color = MaterialTheme.colorScheme.error) }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { submitRename() },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
            },
            confirmButton = {
                Button(
                    enabled = canSave,
                    onClick = { submitRename() },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSubcategory = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencySelectionSheet(
    selectedSymbol: String,
    onSelectCurrency: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Select Currency",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                items(
                    items = SUPPORTED_CURRENCIES,
                    key = { it.code },
                    contentType = { "currency" }
                ) { option ->
                    val isSelected = option.symbol == selectedSymbol

                    Surface(
                        onClick = {
                            onSelectCurrency(option.symbol)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected)
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else
                            MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (isSelected)
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        else
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = option.symbol,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected)
                                                MaterialTheme.colorScheme.onPrimary
                                            else
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${option.code} • ${option.symbol}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (isSelected) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AddCategoryDialogPreview() {
    ExpenseTrackerTheme {
        AddCategoryDialog(
            categories = listOf(
                Category(id = 1, name = "Food", color = 0, iconName = "food"),
                Category(id = 2, name = "Bus", color = 0, iconName = "bus")
            ),
            onAddCategory = { _, _ -> },
            onDismissRequest = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CategoryManagementDialogPreview() {
    ExpenseTrackerTheme {
        CategoryManagementDialog(
            categories = listOf(
                Category(id = 1, name = "Food & Dining", color = 0, iconName = "food"),
                Category(id = 2, name = "Transport", color = 0, iconName = "bus"),
                Category(id = 3, name = "Movies & Shows", color = 0, iconName = "movie")
            ),
            onDeleteCategory = {},
            onDismissRequest = {}
        )
    }
}



