package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdMobBannerFooter
import com.example.ads.AdMobManager
import com.example.data.local.MoneyCounterDatabase
import com.example.data.repository.CountingHistoryRepository
import com.example.domain.CurrencyCalculator
import com.example.model.CounterSummary
import com.example.model.SavedCountingRecord
import com.example.ui.AppTab
import com.example.ui.CounterViewModel
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PdfExportDialog
import com.example.ui.components.SaveCountingDialog
import com.example.ui.components.TricolorHeader
import com.example.ui.screens.CounterScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.theme.MoneyCounterIndiaTheme
import com.example.util.PdfReportGenerator
import com.example.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize official AdMob SDK off the critical UI startup path
        AdMobManager.initializeAsync(applicationContext)

        val database = MoneyCounterDatabase.getInstance(applicationContext)
        val repository = CountingHistoryRepository(database.countingHistoryDao())

        setContent {
            MoneyCounterIndiaTheme {
                val counterViewModel: CounterViewModel = viewModel(
                    factory = CounterViewModel.Factory(repository)
                )
                MoneyCounterApp(viewModel = counterViewModel)
            }
        }
    }
}

private data class PdfExportTarget(
    val label: String,
    val timestampMillis: Long,
    val summary: CounterSummary
)

@Composable
fun MoneyCounterApp(
    viewModel: CounterViewModel
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historyRecords by viewModel.historyRecords.collectAsStateWithLifecycle()

    val animatedRotation by animateFloatAsState(
        targetValue = uiState.chakraRotation,
        animationSpec = spring(stiffness = 260f, dampingRatio = 0.7f),
        label = "ashoka_chakra_rotation"
    )

    var showSaveDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var recordPendingDelete by remember { mutableStateOf<SavedCountingRecord?>(null) }
    var pdfExportTarget by remember { mutableStateOf<PdfExportTarget?>(null) }

    // Detect if soft keyboard is visible so AdMob banner never overlaps input fields
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    val isKeyboardVisible = imeBottomPx > 0

    // Zero-permission Storage Access Framework launcher for saving PDF reports
    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val target = pdfExportTarget
        if (uri != null && target != null) {
            scope.launch {
                val success = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            PdfReportGenerator.writePdfToStream(
                                label = target.label,
                                timestampMillis = target.timestampMillis,
                                summary = target.summary,
                                outputStream = stream
                            )
                        } ?: false
                    } catch (_: Exception) {
                        false
                    }
                }
                pdfExportTarget = null
                snackbarHostState.showSnackbar(
                    context.getString(
                        if (success) R.string.msg_pdf_saved else R.string.msg_pdf_error
                    )
                )
                if (success) {
                    AdMobManager.showInterstitialIfReady(activity)
                }
            }
        }
    }

    // Back press from History tab smoothly returns to Counter tab
    BackHandler(enabled = uiState.activeTab == AppTab.HISTORY) {
        viewModel.selectTab(AppTab.COUNTER)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Box(modifier = Modifier.statusBarsPadding()) {
                    TricolorHeader(chakraRotation = animatedRotation)
                }
            },
            bottomBar = {
                if (!isKeyboardVisible) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            if (!isExpanded) {
                                NavigationBar(
                                    windowInsets = WindowInsets(0, 0, 0, 0),
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    NavigationBarItem(
                                        selected = uiState.activeTab == AppTab.COUNTER,
                                        onClick = { viewModel.selectTab(AppTab.COUNTER) },
                                        icon = {
                                            Icon(
                                                imageVector = if (uiState.activeTab == AppTab.COUNTER) {
                                                    Icons.Filled.Calculate
                                                } else {
                                                    Icons.Outlined.Calculate
                                                },
                                                contentDescription = stringResource(R.string.nav_counter)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.nav_counter)) },
                                        modifier = Modifier.testTag("nav_counter")
                                    )
                                    NavigationBarItem(
                                        selected = uiState.activeTab == AppTab.HISTORY,
                                        onClick = { viewModel.selectTab(AppTab.HISTORY) },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (historyRecords.isNotEmpty()) {
                                                        Badge {
                                                            Text(
                                                                if (historyRecords.size > 99) "99+"
                                                                else historyRecords.size.toString()
                                                            )
                                                        }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (uiState.activeTab == AppTab.HISTORY) {
                                                        Icons.Filled.History
                                                    } else {
                                                        Icons.Outlined.History
                                                    },
                                                    contentDescription = stringResource(R.string.nav_history)
                                                )
                                            }
                                        },
                                        label = { Text(stringResource(R.string.nav_history)) },
                                        modifier = Modifier.testTag("nav_history")
                                    )
                                }
                            }

                            // Non-overlapping AdMob Banner docked cleanly at the bottom
                            AdMobBannerFooter()
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRailItem(
                            selected = uiState.activeTab == AppTab.COUNTER,
                            onClick = { viewModel.selectTab(AppTab.COUNTER) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == AppTab.COUNTER) {
                                        Icons.Filled.Calculate
                                    } else {
                                        Icons.Outlined.Calculate
                                    },
                                    contentDescription = stringResource(R.string.nav_counter)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_counter)) },
                            modifier = Modifier.testTag("rail_counter")
                        )
                        NavigationRailItem(
                            selected = uiState.activeTab == AppTab.HISTORY,
                            onClick = { viewModel.selectTab(AppTab.HISTORY) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (historyRecords.isNotEmpty()) {
                                            Badge {
                                                Text(
                                                    if (historyRecords.size > 99) "99+"
                                                    else historyRecords.size.toString()
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (uiState.activeTab == AppTab.HISTORY) {
                                            Icons.Filled.History
                                        } else {
                                            Icons.Outlined.History
                                        },
                                        contentDescription = stringResource(R.string.nav_history)
                                    )
                                }
                            },
                            label = { Text(stringResource(R.string.nav_history)) },
                            modifier = Modifier.testTag("rail_history")
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.activeTab) {
                        AppTab.COUNTER -> {
                            CounterScreen(
                                uiState = uiState,
                                onSelectFilter = viewModel::selectFilter,
                                onQuantityTextChanged = viewModel::onQuantityTextChanged,
                                onIncrement = viewModel::increment,
                                onDecrement = viewModel::decrement,
                                onResetDenomination = viewModel::resetDenomination,
                                onSaveClick = {
                                    if (uiState.summary.isEmpty) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.msg_nothing_to_save)
                                            )
                                        }
                                    } else {
                                        showSaveDialog = true
                                    }
                                },
                                onShareClick = {
                                    if (uiState.summary.isEmpty) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.msg_nothing_to_share)
                                            )
                                        }
                                    } else {
                                        val text = CurrencyCalculator.buildShareText(
                                            label = "Cash Count",
                                            timestampMillis = System.currentTimeMillis(),
                                            summary = uiState.summary
                                        )
                                        val ok = ShareHelper.shareOnWhatsAppOrChooser(context, text)
                                        if (!ok) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    context.getString(R.string.msg_share_error)
                                                )
                                            }
                                        }
                                    }
                                },
                                onPdfClick = {
                                    if (uiState.summary.isEmpty) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.msg_nothing_to_export)
                                            )
                                        }
                                    } else {
                                        pdfExportTarget = PdfExportTarget(
                                            label = "Cash Count",
                                            timestampMillis = System.currentTimeMillis(),
                                            summary = uiState.summary
                                        )
                                    }
                                },
                                onClearAllClick = {
                                    if (!uiState.summary.isEmpty) {
                                        showClearAllDialog = true
                                    }
                                }
                            )
                        }

                        AppTab.HISTORY -> {
                            HistoryScreen(
                                records = historyRecords,
                                searchQuery = uiState.searchQuery,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onLoadRecord = { record ->
                                    viewModel.loadRecordIntoCounter(record)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.msg_loaded_to_counter)
                                        )
                                    }
                                },
                                onShareRecord = { record ->
                                    val text = CurrencyCalculator.buildShareText(
                                        label = record.label,
                                        timestampMillis = record.timestampMillis,
                                        summary = record.summary
                                    )
                                    val ok = ShareHelper.shareOnWhatsAppOrChooser(context, text)
                                    if (!ok) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.msg_share_error)
                                            )
                                        }
                                    }
                                },
                                onPdfRecord = { record ->
                                    pdfExportTarget = PdfExportTarget(
                                        label = record.label,
                                        timestampMillis = record.timestampMillis,
                                        summary = record.summary
                                    )
                                },
                                onDeleteRecord = { record ->
                                    recordPendingDelete = record
                                },
                                onClearAllHistoryClick = {
                                    if (historyRecords.isNotEmpty()) {
                                        showClearHistoryDialog = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showSaveDialog) {
        SaveCountingDialog(
            grandTotalAmount = uiState.summary.grandTotalAmount,
            onDismiss = { showSaveDialog = false },
            onConfirm = { label ->
                showSaveDialog = false
                viewModel.saveCurrentCount(label) {
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.msg_saved_success))
                    }
                    // Natural transition interstitial capped to every 3rd save
                    if ((uiState.activeSaveCountForAds + 1) % 3 == 0) {
                        AdMobManager.showInterstitialIfReady(activity)
                    }
                }
            }
        )
    }

    if (showClearAllDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.clear_dialog_title),
            message = stringResource(R.string.clear_dialog_message),
            confirmLabel = stringResource(R.string.action_confirm_clear),
            onDismiss = { showClearAllDialog = false },
            onConfirm = {
                showClearAllDialog = false
                viewModel.clearAll()
                scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.msg_cleared_all))
                }
            }
        )
    }

    if (showClearHistoryDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.clear_history_dialog_title),
            message = stringResource(R.string.clear_history_dialog_message),
            confirmLabel = stringResource(R.string.action_delete),
            onDismiss = { showClearHistoryDialog = false },
            onConfirm = {
                showClearHistoryDialog = false
                viewModel.clearAllHistory()
                scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.msg_history_cleared))
                }
            }
        )
    }

    recordPendingDelete?.let { record ->
        ConfirmActionDialog(
            title = stringResource(R.string.delete_record_title),
            message = stringResource(R.string.delete_record_message),
            confirmLabel = stringResource(R.string.action_delete),
            onDismiss = { recordPendingDelete = null },
            onConfirm = {
                recordPendingDelete = null
                viewModel.deleteHistoryRecord(record)
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.msg_deleted_record),
                        actionLabel = context.getString(R.string.msg_undo),
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDeleteRecord()
                    }
                }
            }
        )
    }

    pdfExportTarget?.let { target ->
        PdfExportDialog(
            onDismiss = { pdfExportTarget = null },
            onSavePdfClick = {
                val filename = "MoneyCounterIndia_${CurrencyCalculator.formatDateForFile(target.timestampMillis)}.pdf"
                createPdfLauncher.launch(filename)
            },
            onPrintPdfClick = {
                val ok = PdfReportGenerator.printReport(
                    context = context,
                    label = target.label,
                    timestampMillis = target.timestampMillis,
                    summary = target.summary
                )
                pdfExportTarget = null
                if (!ok) {
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.msg_print_error))
                    }
                }
            }
        )
    }
}
