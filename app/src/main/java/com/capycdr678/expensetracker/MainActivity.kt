package com.capycdr678.expensetracker

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.capycdr678.expensetracker.data.FolderBackupResult
import com.capycdr678.expensetracker.ui.components.LocalToday
import com.capycdr678.expensetracker.ui.navigation.AnalyticsRoute
import com.capycdr678.expensetracker.ui.navigation.ConfigRoute
import com.capycdr678.expensetracker.ui.navigation.DashboardRoute
import com.capycdr678.expensetracker.ui.screens.AnalyticsScreen
import com.capycdr678.expensetracker.ui.screens.ConfigScreen
import com.capycdr678.expensetracker.ui.screens.DashboardScreen
import com.capycdr678.expensetracker.ui.theme.ExpenseTrackerTheme
import com.capycdr678.expensetracker.ui.viewmodel.ExpenseViewModel
import com.capycdr678.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.time.Duration.Companion.milliseconds

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = (application as ExpenseTrackerApplication).repository

        setContent {
            ExpenseTrackerTheme {
                val backStack = rememberNavBackStack(DashboardRoute)
                val viewModel: ExpenseViewModel = viewModel(
                    factory = ExpenseViewModelFactory(repository)
                )
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val coroutineScope = rememberCoroutineScope()

                var today by remember { mutableStateOf(LocalDate.now()) }
                val showBackupFolderPrompt by viewModel.showBackupFolderPrompt.collectAsState()
                val autoBackupMessage by viewModel.autoBackupMessage.collectAsState()
                var isBackingUp by remember { mutableStateOf(false) }

                LaunchedEffect(lifecycleOwner, viewModel) {
                    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (isActive) {
                            val now = LocalDateTime.now()
                            val currentDate = now.toLocalDate()
                            if (today != currentDate) {
                                today = currentDate
                            }
                            viewModel.refreshCurrentDate()
                            val nextMidnight = currentDate.plusDays(1).atStartOfDay()
                            val millisUntilMidnight = Duration.between(now, nextMidnight)
                                .toMillis()
                                .coerceAtLeast(1_000L)
                            delay(millisUntilMidnight.milliseconds)
                        }
                    }
                }

                LaunchedEffect(autoBackupMessage) {
                    val message = autoBackupMessage ?: return@LaunchedEffect
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    viewModel.consumeAutoBackupMessage()
                }

                val chooseFolderLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    if (uri != null) {
                        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        try {
                            context.contentResolver.takePersistableUriPermission(uri, flags)
                        } catch (_: SecurityException) {
                        }
                        viewModel.setBackupFolderUri(uri.toString())
                        isBackingUp = true
                        coroutineScope.launch {
                            try {
                                when (val result = viewModel.backupToSelectedFolder()) {
                                    is FolderBackupResult.Success -> {
                                        Toast.makeText(context, "Auto backup folder set", Toast.LENGTH_SHORT).show()
                                        viewModel.dismissBackupFolderPrompt()
                                    }
                                    FolderBackupResult.NoFolderSelected -> Unit
                                    FolderBackupResult.PermissionDenied -> {
                                        Toast.makeText(context, "Folder permission denied", Toast.LENGTH_SHORT).show()
                                    }
                                    is FolderBackupResult.Failure -> {
                                        Toast.makeText(context, "Backup failed: ${result.message}", Toast.LENGTH_SHORT).show()
                                        viewModel.dismissBackupFolderPrompt()
                                    }
                                }
                            } finally {
                                isBackingUp = false
                            }
                        }
                    } else {
                        viewModel.dismissBackupFolderPrompt()
                    }
                }

                DisposableEffect(lifecycleOwner, viewModel) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_START) {
                            viewModel.refreshCurrentDate()
                            viewModel.checkAutoBackupOnOpen()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val popBack: () -> Unit = {
                    if (backStack.size > 1) {
                        backStack.removeLastOrNull()
                    }
                }

                CompositionLocalProvider(LocalToday provides today) {
                    NavDisplay(
                    backStack = backStack,
                    onBack = popBack,
                    modifier = Modifier.fillMaxSize(),
                    entryProvider = entryProvider {
                        entry<DashboardRoute> {
                            DashboardScreen(
                                viewModel = viewModel,
                                onNavigateToConfig = {
                                    if (backStack.lastOrNull() != ConfigRoute) {
                                        backStack.add(ConfigRoute)
                                    }
                                },
                                onNavigateToAnalytics = {
                                    if (backStack.lastOrNull() != AnalyticsRoute) {
                                        backStack.add(AnalyticsRoute)
                                    }
                                },
                            )
                        }
                        entry<ConfigRoute> {
                            ConfigScreen(
                                viewModel = viewModel,
                                onBack = popBack
                            )
                        }
                        entry<AnalyticsRoute> {
                            AnalyticsScreen(
                                viewModel = viewModel,
                                onBack = popBack
                            )
                        }
                    }
                )

                if (showBackupFolderPrompt) {
                    AlertDialog(
                        onDismissRequest = {
                            if (!isBackingUp) viewModel.dismissBackupFolderPrompt()
                        },
                        title = { Text("Auto Backup") },
                        text = {
                            Text("Choose a folder to automatically save a daily backup when you open the app.")
                        },
                        dismissButton = {
                            TextButton(
                                enabled = !isBackingUp,
                                onClick = { viewModel.dismissBackupFolderPrompt() }
                            ) {
                                Text("Later")
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = !isBackingUp,
                                onClick = { chooseFolderLauncher.launch(null) }
                            ) {
                                Text("Choose Folder")
                            }
                        }
                    )
                }
                }
            }
        }
    }
}
