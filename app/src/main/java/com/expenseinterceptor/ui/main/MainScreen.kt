package com.expenseinterceptor.ui.main

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expenseinterceptor.data.receipts.Receipts
import com.expenseinterceptor.data.transfer.ExportResult
import com.expenseinterceptor.ui.components.Glass
import com.expenseinterceptor.ui.components.LocalBarInset
import com.expenseinterceptor.ui.components.glass
import com.expenseinterceptor.ui.components.glassSource
import com.expenseinterceptor.ui.components.rememberGlass
import com.expenseinterceptor.ui.quickadd.QuickAddScreen
import com.expenseinterceptor.ui.quickadd.QuickAddViewModel
import com.expenseinterceptor.ui.scan.ScanSmsScreen
import com.expenseinterceptor.ui.scan.ScanViewModel
import com.expenseinterceptor.ui.settings.BackupScreen
import com.expenseinterceptor.ui.settings.RecurringScreen
import com.expenseinterceptor.ui.settings.SendersScreen
import com.expenseinterceptor.ui.settings.SettingsActions
import com.expenseinterceptor.ui.settings.SettingsScreen
import kotlinx.coroutines.flow.collectLatest

private const val SLIDE_MILLIS = 350
private val FORM_BLUR = 16.dp

/** A screen opened on top of the tabs. */
private enum class Pushed {
  NONE,
  SCAN,
  SENDERS,
  BACKUP
}

/** The four tabs, the screens pushed over them, and the sheets and messages they share. */
@Composable
fun MainScreen(
  transactions: TransactionsViewModel,
  transfer: TransferViewModel,
  onShare: (ExportResult) -> Unit,
) {
  var tab by rememberSaveable { mutableStateOf(Tab.TRANSACTIONS) }
  var pushed by rememberSaveable { mutableStateOf(Pushed.NONE) }
  val scanViewModel: ScanViewModel = hiltViewModel()
  val addViewModel: QuickAddViewModel = hiltViewModel()
  var showAdd by rememberSaveable { mutableStateOf(false) }
  var showRange by remember { mutableStateOf(false) }
  var showShareOptions by remember { mutableStateOf(false) }
  var showDeleteAll by remember { mutableStateOf(false) }
  var showDeleteSelected by remember { mutableStateOf(false) }
  var swipedId by remember { mutableStateOf<Long?>(null) }

  val state by transactions.state.collectAsState()
  val owedState by transactions.owedState.collectAsState()
  val selection by transactions.selection.collectAsState()
  val editState by transactions.editState.collectAsState()
  val customCategories by transactions.customCategories.collectAsState()
  val transferState by transfer.state.collectAsState()
  val picked = selection?.let { ids -> state.expenses.count { it.id in ids } }

  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  val tabStates = rememberSaveableStateHolder()
  val glass = rememberGlass()
  val pager = rememberPagerState(initialPage = tab.ordinal) { Tab.entries.size }
  // While the Owed tab is open the shared state holds its list, so the month list is kept here.
  val month = remember { mutableStateOf(state) }
  if (!state.owedOnly) month.value = state

  val importFileLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri ->
      uri?.let {
        transfer.import(it.toString())
        pushed = Pushed.NONE
        tab = Tab.TRANSACTIONS
      }
    }

  LaunchedEffect(transactions) {
    // Latest only: a second delete must replace the first Undo bar, not wait behind it.
    transactions.events.collectLatest { event ->
      haptics.performHapticFeedback(HapticFeedbackType.Confirm)
      when (event) {
        is TransactionsEvent.Message -> snackbarHostState.showSnackbar(event.text)
        is TransactionsEvent.Deleted -> {
          val count = event.expenses.size
          val result =
            snackbarHostState.showSnackbar(
              message = if (count == 1) "Transaction deleted" else "$count transactions deleted",
              actionLabel = "Undo",
              duration = SnackbarDuration.Long,
            )
          if (result == SnackbarResult.ActionPerformed) transactions.restore(event.expenses)
        }
      }
    }
  }

  LaunchedEffect(transfer) {
    transfer.events.collect { event ->
      when (event) {
        is TransferEvent.Message -> snackbarHostState.showSnackbar(event.text)
        is TransferEvent.Share -> onShare(event.result)
      }
    }
  }

  // The list shown follows the tab, including after the process is restored.
  LaunchedEffect(tab) {
    swipedId = null
    if (tab == Tab.OWED) transactions.showOwedOnly(true)
    if (tab == Tab.TRANSACTIONS) transactions.showOwedOnly(false)
  }

  fun select(next: Tab) {
    if (next == tab) return
    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    transactions.endSelection()
    tab = next
  }

  val add = {
    addViewModel.reset()
    showAdd = true
  }

  // Later handlers win, so these are listed from the outermost to the innermost.
  BackHandler(enabled = tab != Tab.TRANSACTIONS) { select(Tab.TRANSACTIONS) }
  BackHandler(enabled = selection != null) { transactions.endSelection() }
  BackHandler(enabled = pushed != Pushed.NONE) { pushed = Pushed.NONE }
  BackHandler(enabled = showAdd) { showAdd = false }

  val formOpen = showAdd || editState != null
  Scaffold(
    modifier = if (formOpen) Modifier.blur(FORM_BLUR) else Modifier,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      if (pushed == Pushed.NONE) {
        if (picked != null) {
          DeleteBar(glass, picked) { showDeleteSelected = true }
        } else {
          TabBar(
            glass = glass,
            selected = tab,
            position = { pager.currentPage + pager.currentPageOffsetFraction },
            onSelect = ::select,
          )
        }
      }
    },
    snackbarHost = {
      // Keeps the Undo bar clear of the add button.
      val addShown = tab == Tab.TRANSACTIONS && pushed == Pushed.NONE && selection == null
      SnackbarHost(snackbarHostState, Modifier.padding(bottom = if (addShown) 80.dp else 0.dp))
    },
  ) { padding ->
    AnimatedContent(
      targetState = pushed,
      modifier = Modifier.glassSource(glass),
      transitionSpec = {
        if (targetState != Pushed.NONE) {
          slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 4 } + fadeOut()
        } else {
          slideInHorizontally { -it / 4 } + fadeIn() togetherWith slideOutHorizontally { it }
        }
      },
      label = "screen",
    ) { screen ->
      val back = { pushed = Pushed.NONE }
      when (screen) {
        Pushed.SCAN -> ScanSmsScreen(viewModel = scanViewModel, onClose = back)
        Pushed.SENDERS -> SendersScreen(onClose = back)
        Pushed.BACKUP ->
          BackupScreen(onClose = back, onRestore = { importFileLauncher.launch("*/*") })
        Pushed.NONE -> {
          LaunchedEffect(tab) { pager.slideTo(tab.ordinal) }
          // Finger swipes stay with the rows, which use them to delete.
          HorizontalPager(
            state = pager,
            userScrollEnabled = false,
            // All tabs stay built, so none is composed (or blank) in the middle of a slide.
            beyondViewportPageCount = Tab.entries.size - 1,
          ) { index ->
            val page = Tab.entries[index]
            CompositionLocalProvider(LocalBarInset provides padding.calculateBottomPadding()) {
              Box(if (index == pager.currentPage) Modifier else Modifier.clearAndSetSemantics {}) {
                tabStates.SaveableStateProvider(page.name) {
                  val actions = RowActions(selection, swipedId, { swipedId = it }, transactions)
                  when (page) {
                    Tab.TRANSACTIONS ->
                      TransactionsScreen(
                        state = month.value,
                        actions = actions,
                        isPreparingShare = transferState.isPreparingShare,
                        onShare = { showShareOptions = true },
                        onRange = { showRange = true },
                        onOwed = { select(Tab.OWED) },
                        onAdd = add,
                      )
                    Tab.OWED -> OwedScreen(if (state.owedOnly) state else owedState, actions)
                    Tab.REPEATS -> RecurringScreen()
                    Tab.SETTINGS ->
                      SettingsScreen(
                        SettingsActions(
                          onScan = { pushed = Pushed.SCAN },
                          onSenders = { pushed = Pushed.SENDERS },
                          onBackup = { pushed = Pushed.BACKUP },
                          onImport = { importFileLauncher.launch("*/*") },
                          onExport = { showShareOptions = true },
                          onDeleteAll = { showDeleteAll = true },
                        )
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

  editState?.let { edit ->
    ExpenseEditSheet(
      state = edit,
      customCategories = customCategories,
      onDismiss = { transactions.dismissEditing() },
      onDelete = {
        transactions.dismissEditing()
        transactions.deleteExpense(edit.original)
      },
      onCategoryChange = transactions::updateEditCategory,
      onBankChange = transactions::updateEditBank,
      onTypeChange = transactions::updateEditType,
      onSave = { transactions.saveEditedExpense() },
      onMerchantChange = transactions::updateEditMerchant,
      onTitleChange = transactions::updateEditTitle,
      onShareChange = transactions::updateEditShare,
      onMyShareChange = transactions::updateEditMyShare,
      onPersonChange = transactions::updateEditPerson,
      onNoteChange = transactions::updateEditNote,
      onPhotoChange = transactions::updateEditPhoto,
    )
  }

  if (showAdd) {
    QuickAddScreen(
      viewModel = addViewModel,
      onDismiss = { showAdd = false },
      onSaved = { showAdd = false },
    )
  }

  if (showRange) {
    RangeDialog(state = state, viewModel = transactions, onClose = { showRange = false })
  }

  if (showShareOptions) {
    ShareOptionsSheet(
      onDismiss = { showShareOptions = false },
      onSelect = { format ->
        showShareOptions = false
        transfer.export(format)
      },
    )
  }

  if (showDeleteSelected) {
    ConfirmDeleteSelectedDialog(
      count = picked ?: 0,
      onConfirm = {
        showDeleteSelected = false
        transactions.deleteSelected()
      },
      onDismiss = { showDeleteSelected = false },
    )
  }

  if (showDeleteAll) {
    ConfirmDeleteAllDialog(
      onConfirm = {
        showDeleteAll = false
        transactions.deleteAllExpenses()
        Receipts.deleteExcept(context, keep = emptySet())
      },
      onDismiss = { showDeleteAll = false },
    )
  }
}

/**
 * Scrolls across every page in between. The pager's own animateScrollToPage jumps over them when
 * the target is more than one page away.
 */
private suspend fun PagerState.slideTo(page: Int) {
  val pages = page - currentPage - currentPageOffsetFraction
  if (pages != 0f) {
    animateScrollBy(
      pages * (layoutInfo.pageSize + layoutInfo.pageSpacing),
      tween(SLIDE_MILLIS, easing = FastOutSlowInEasing),
    )
  }
  scrollToPage(page)
}

/** Takes the tab bar's place while selecting. */
@Composable
private fun DeleteBar(glass: Glass, count: Int, onDelete: () -> Unit) {
  Box(Modifier.glass(glass)) {
    Button(
      onClick = onDelete,
      enabled = count > 0,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.error,
          contentColor = MaterialTheme.colorScheme.onError
        ),
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .heightIn(min = 52.dp)
    ) {
      Icon(Icons.Default.Delete, contentDescription = null)
      Text(
        if (count == 0) "Delete" else "Delete ($count)",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 8.dp)
      )
    }
  }
}
