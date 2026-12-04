package com.expenseinterceptor.ui.main

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expenseinterceptor.data.transfer.ExportResult
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.ExpenseCategory
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.usecase.CategoryShare
import com.expenseinterceptor.domain.usecase.ExpenseSummary
import com.expenseinterceptor.domain.usecase.PersonOwed
import com.expenseinterceptor.ui.components.CategoryIconTile
import com.expenseinterceptor.ui.components.Receipts
import com.expenseinterceptor.ui.components.openInMaps
import com.expenseinterceptor.ui.quickadd.QuickAddScreen
import com.expenseinterceptor.ui.quickadd.QuickAddViewModel
import com.expenseinterceptor.ui.scan.ScanSmsScreen
import com.expenseinterceptor.ui.scan.ScanViewModel
import com.expenseinterceptor.ui.settings.BackupScreen
import com.expenseinterceptor.ui.settings.RecurringScreen
import com.expenseinterceptor.ui.settings.SendersScreen
import com.expenseinterceptor.ui.settings.SettingsScreen
import com.expenseinterceptor.ui.theme.categoryStyle
import com.expenseinterceptor.ui.theme.creditColor
import com.expenseinterceptor.ui.theme.floatingBarColor
import com.expenseinterceptor.ui.theme.owedColor
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private enum class MainSubScreen {
  HOME,
  SCAN,
  SENDERS,
  BACKUP,
  RECURRING,
  SETTINGS
}

/** Formats an amount as Indian Rupee currency. */
internal fun formatCurrency(amount: Money): String = amount.format()

private fun formatTime(timestamp: Long): String =
  SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))

private fun dayOf(timestamp: Long): LocalDate =
  Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()

private fun dayLabel(day: LocalDate, today: LocalDate): String =
  when (day) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else ->
      day.format(
        DateTimeFormatter.ofPattern(
          if (day.year == today.year) "EEE, d MMM" else "EEE, d MMM yyyy",
          Locale.getDefault()
        )
      )
  }

/** Main screen: what was spent, what is owed, and the transactions behind it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  transactions: TransactionsViewModel,
  transfer: TransferViewModel,
  onShare: (ExportResult) -> Unit,
) {
  var currentScreen by rememberSaveable { mutableStateOf(MainSubScreen.HOME) }
  val scanViewModel: ScanViewModel = hiltViewModel()
  val addViewModel: QuickAddViewModel = hiltViewModel()
  var showAdd by rememberSaveable { mutableStateOf(false) }
  var showRange by remember { mutableStateOf(false) }

  val state by transactions.state.collectAsState()
  val editState by transactions.editState.collectAsState()
  val customCategories by transactions.customCategories.collectAsState()
  val transferState by transfer.state.collectAsState()

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
  var showShareOptions by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showOverflow by remember { mutableStateOf(false) }

  val importFileLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri ->
      uri?.let {
        transfer.import(it.toString())
        currentScreen = MainSubScreen.HOME
      }
    }

  LaunchedEffect(transactions) {
    transactions.events.collect { event ->
      when (event) {
        is TransactionsEvent.Message -> snackbarHostState.showSnackbar(event.text)
        is TransactionsEvent.Deleted -> {
          val result =
            snackbarHostState.showSnackbar(
              message = "Transaction deleted",
              actionLabel = "Undo",
              duration = SnackbarDuration.Short,
            )
          if (result == SnackbarResult.ActionPerformed) transactions.restore(event.expense)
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

  // The sub-screens are not destinations of their own, so system Back has to return here.
  BackHandler(enabled = currentScreen != MainSubScreen.HOME) { currentScreen = MainSubScreen.HOME }
  BackHandler(enabled = showAdd) { showAdd = false }

  when (currentScreen) {
    MainSubScreen.SCAN -> {
      ScanSmsScreen(viewModel = scanViewModel, onClose = { currentScreen = MainSubScreen.HOME })
    }
    MainSubScreen.SENDERS -> {
      SendersScreen(onClose = { currentScreen = MainSubScreen.HOME })
    }
    MainSubScreen.BACKUP -> {
      BackupScreen(
        onClose = { currentScreen = MainSubScreen.HOME },
        onRestore = { importFileLauncher.launch("*/*") },
      )
    }
    MainSubScreen.RECURRING -> {
      RecurringScreen(onClose = { currentScreen = MainSubScreen.HOME })
    }
    MainSubScreen.SETTINGS -> {
      SettingsScreen(onClose = { currentScreen = MainSubScreen.HOME })
    }
    MainSubScreen.HOME -> {
      Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
          TopAppBar(
            title = {
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { transactions.shiftMonth(-1) }) {
                  Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
                }
                TextButton(onClick = { showRange = true }) {
                  Text(
                    state.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }
                IconButton(onClick = { transactions.shiftMonth(1) }) {
                  Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
                }
              }
            },
            actions = {
              IconButton(onClick = { showShareOptions = true }) {
                if (transferState.isPreparingShare) {
                  CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                } else {
                  Icon(imageVector = Icons.Default.Share, contentDescription = "Share or export")
                }
              }
              Box {
                IconButton(onClick = { showOverflow = true }) {
                  Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
                  DropdownMenuItem(
                    text = { Text("Import") },
                    onClick = {
                      showOverflow = false
                      importFileLauncher.launch("*/*")
                    },
                    leadingIcon = { Icon(Icons.Default.FileUpload, contentDescription = null) },
                  )
                  DropdownMenuItem(
                    text = { Text("Scan Old SMS") },
                    onClick = {
                      showOverflow = false
                      currentScreen = MainSubScreen.SCAN
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Bank senders") },
                    onClick = {
                      showOverflow = false
                      currentScreen = MainSubScreen.SENDERS
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Backup & restore") },
                    onClick = {
                      showOverflow = false
                      currentScreen = MainSubScreen.BACKUP
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Repeat payments") },
                    onClick = {
                      showOverflow = false
                      currentScreen = MainSubScreen.RECURRING
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Settings") },
                    onClick = {
                      showOverflow = false
                      currentScreen = MainSubScreen.SETTINGS
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Delete all") },
                    onClick = {
                      showOverflow = false
                      showDeleteConfirm = true
                    },
                  )
                }
              }
            },
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                scrolledContainerColor = MaterialTheme.colorScheme.surface
              ),
            scrollBehavior = scrollBehavior,
          )
        },
        bottomBar = {
          FloatingBar(
            query = state.query,
            onQuery = transactions::search,
            onAdd = {
              addViewModel.reset()
              showAdd = true
            },
          )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
      ) { paddingValues ->
        TransactionsContent(
          modifier = Modifier.padding(paddingValues),
          state = state,
          viewModel = transactions,
          onAdd = {
            addViewModel.reset()
            showAdd = true
          },
        )
      }

      editState?.let { edit ->
        ExpenseEditSheet(
          state = edit,
          customCategories = customCategories,
          onDismiss = { transactions.dismissEditing() },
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

      if (showDeleteConfirm) {
        ConfirmDeleteAllDialog(
          onConfirm = {
            showDeleteConfirm = false
            transactions.deleteAllExpenses()
            Receipts.deleteExcept(context, keep = emptySet())
          },
          onDismiss = { showDeleteConfirm = false },
        )
      }
    }
  }
}

/** The dark pill at the bottom: type to search, tap the round button to add. */
@Composable
private fun FloatingBar(query: String, onQuery: (String) -> Unit, onAdd: () -> Unit) {
  Surface(
    color = floatingBarColor(),
    contentColor = Color.White,
    shape = RoundedCornerShape(32.dp),
    modifier =
      Modifier.navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 12.dp)
  ) {
    Row(
      modifier = Modifier.padding(start = 4.dp, end = 6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      TextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text("Search merchant, bank or category", color = Color(0xFFB4BCC8)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { onQuery("") }) {
              Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        colors =
          TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color.White,
            focusedLeadingIconColor = Color.White,
            unfocusedLeadingIconColor = Color(0xFFB4BCC8),
            focusedTrailingIconColor = Color.White,
            unfocusedTrailingIconColor = Color(0xFFB4BCC8),
          ),
        modifier = Modifier.weight(1f)
      )
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onAdd),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          Icons.Default.Add,
          contentDescription = "Add transaction",
          tint = MaterialTheme.colorScheme.onPrimary
        )
      }
    }
  }
}

/** Figures, where the money went, what is owed, and the day-by-day list. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TransactionsContent(
  modifier: Modifier = Modifier,
  state: TransactionsState,
  viewModel: TransactionsViewModel,
  onAdd: () -> Unit,
) {
  val today = remember { LocalDate.now() }
  val days = remember(state.expenses) { state.expenses.groupBy { dayOf(it.timestamp) } }

  LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
    item(key = "figures", contentType = "figures") {
      Figures(
        spent = state.summary.spent,
        received = state.summary.received,
        count = state.summary.count,
        categories = state.categories,
        previous = state.previous,
      )
    }
    if (state.owed.isPositive || state.owedOnly) {
      item(key = "owed", contentType = "owed") {
        OwedBanner(
          owed = state.owed,
          showingOwed = state.owedOnly,
          onClick = { viewModel.showOwedOnly(!state.owedOnly) }
        )
      }
      if (state.owedOnly) {
        items(state.owedByPerson, key = { "owes-${it.name}" }, contentType = { "person" }) {
          PersonOwedRow(it)
        }
      }
    }

    if (state.expenses.isEmpty()) {
      item(key = "empty", contentType = "empty") {
        EmptyState(
          searching = state.query.isNotBlank(),
          onAdd = onAdd,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp)
        )
      }
    } else {
      days.forEach { (day, rows) ->
        stickyHeader(key = "day-$day", contentType = "day") {
          Text(
            dayLabel(day, today),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
              Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 24.dp, vertical = 12.dp)
          )
        }
        items(items = rows, key = { it.id }, contentType = { "expense" }) { expense ->
          ExpenseItem(
            expense = expense,
            onDelete = { viewModel.deleteExpense(expense) },
            onClick = { viewModel.startEditing(expense) },
          )
        }
      }
    }
  }
}

/** The headline number and a bar showing which categories it went to. */
@Composable
private fun Figures(
  spent: Money,
  received: Money,
  count: Int,
  categories: List<CategoryShare>,
  previous: PreviousPeriod?,
) {
  Column(
    modifier =
      Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp)
  ) {
    Text(
      "Spent",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(formatCurrency(spent), style = MaterialTheme.typography.displayMedium)
    Text(
      buildString {
        append(if (count == 1) "1 transaction" else "$count transactions")
        if (received > Money.ZERO) append(", ${formatCurrency(received)} received")
      },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    previous?.let {
      Text(
        compareText(spent, it),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    if (categories.isNotEmpty()) {
      Spacer(modifier = Modifier.height(12.dp))
      CategoryBar(categories)
    }
  }
}

/** One coloured segment per category, with the three largest named underneath. */
@Composable
private fun CategoryBar(categories: List<CategoryShare>) {
  Row(modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))) {
    categories.forEach { part ->
      Box(
        modifier =
          Modifier.weight(part.share.coerceAtLeast(MIN_SEGMENT))
            .fillMaxSize()
            .background(categoryStyle(ExpenseCategory.fromDisplayName(part.category)).ink)
      )
    }
  }
  Spacer(modifier = Modifier.height(8.dp))
  Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    categories.take(LEGEND_ITEMS).forEach { part ->
      Text(
        "${part.category} ${(part.share * PERCENT).toInt()}%",
        style = MaterialTheme.typography.bodySmall,
        color = categoryStyle(ExpenseCategory.fromDisplayName(part.category)).ink,
        maxLines = 1
      )
    }
  }
}

/** "₹2,300.00 more than October", or "the same as" when nothing changed. */
private fun compareText(spent: Money, previous: PreviousPeriod): String {
  val difference = spent - previous.spent
  return when {
    difference.isPositive -> "${formatCurrency(difference)} more than ${previous.title}"
    difference == Money.ZERO -> "Same as ${previous.title}"
    else -> "${formatCurrency(-difference)} less than ${previous.title}"
  }
}

/** One person who owes the user money, with a button that shares a reminder message. */
@Composable
private fun PersonOwedRow(owed: PersonOwed) {
  val context = LocalContext.current
  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 28.dp, end = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      if (owed.amount.isPositive) "${owed.name}  ${formatCurrency(owed.amount)}"
      else "${owed.name}  ${formatCurrency(-owed.amount)} repaid beyond what is listed",
      style = MaterialTheme.typography.bodyLarge,
      modifier = Modifier.weight(1f)
    )
    // A person with no name has nobody to remind.
    if (owed.name != ExpenseSummary.UNNAMED && owed.amount.isPositive) {
      TextButton(
        onClick = {
          val text =
            "Hi ${owed.name}, a reminder that you owe me ${formatCurrency(owed.amount)}. Thanks!"
          val send =
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
          context.startActivity(Intent.createChooser(send, "Remind ${owed.name}"))
        }
      ) {
        Text("Remind")
      }
    }
  }
}

private const val MIN_SEGMENT = 0.02f
private const val LEGEND_ITEMS = 3
private const val PERCENT = 100

/** What others owe the user. Tap to list every split and loan, tap again to go back. */
@Composable
private fun OwedBanner(owed: Money, showingOwed: Boolean, onClick: () -> Unit) {
  Surface(
    color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    shape = RoundedCornerShape(20.dp),
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(Icons.Default.Group, contentDescription = null)
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text("${formatCurrency(owed)} owed to you", style = MaterialTheme.typography.titleMedium)
        Text(
          if (showingOwed) "Showing splits, loans and repayments from all dates"
          else "Splits and loans, all dates",
          style = MaterialTheme.typography.bodySmall
        )
      }
      if (showingOwed) {
        Text("Show all", style = MaterialTheme.typography.labelLarge)
      } else {
        Icon(Icons.Default.ChevronRight, contentDescription = null)
      }
    }
  }
}

/** One transaction: swipe left to delete, tap to edit. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseItem(expense: Expense, onDelete: () -> Unit, onClick: () -> Unit) {
  val dismissState =
    rememberSwipeToDismissBoxState(
      confirmValueChange = { dismissValue ->
        if (dismissValue == SwipeToDismissBoxValue.EndToStart) {
          onDelete()
          true
        } else {
          false
        }
      },
      positionalThreshold = { totalDistance -> totalDistance * 0.5f }
    )

  SwipeToDismissBox(
    state = dismissState,
    enableDismissFromStartToEnd = false,
    backgroundContent = {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterEnd
      ) {
        Icon(
          imageVector = Icons.Default.Delete,
          contentDescription = "Delete",
          tint = MaterialTheme.colorScheme.onErrorContainer
        )
      }
    },
    content = { ExpenseItemContent(expense = expense, onClick = onClick) }
  )
}

@Composable
private fun ExpenseItemContent(expense: Expense, onClick: () -> Unit) {
  val amountColor = if (expense.isCredit) creditColor() else MaterialTheme.colorScheme.onSurface

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(MaterialTheme.colorScheme.surface)
        .clickable { onClick() }
        .padding(horizontal = 24.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    CategoryIconTile(ExpenseCategory.fromDisplayName(expense.category))
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = expense.title ?: expense.merchant,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text =
          buildString {
            append("${expense.category}, ${formatTime(expense.timestamp)}")
            expense.account?.let { append(", A/c $it") }
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    // Credits carry a sign so money in is not told apart by colour alone.
    Column(horizontalAlignment = Alignment.End) {
      Text(
        text =
          if (expense.isCredit) "+${formatCurrency(expense.amount)}"
          else formatCurrency(expense.amount),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = amountColor
      )
      shareLabel(expense)?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = owedColor())
      }
    }

    val latitude = expense.latitude
    val longitude = expense.longitude
    if (latitude != null && longitude != null) {
      val context = LocalContext.current
      IconButton(
        onClick = {
          if (!openInMaps(context, latitude, longitude, expense.merchant)) {
            android.widget.Toast.makeText(
                context,
                "No map app found",
                android.widget.Toast.LENGTH_SHORT
              )
              .show()
          }
        }
      ) {
        Icon(Icons.Default.Place, contentDescription = "Show where you paid on the map")
      }
    }
  }
}

/** What the row says when it is not the user's own spending. */
private fun shareLabel(expense: Expense): String? =
  when (expense.share) {
    Share.MINE -> null
    Share.SPLIT -> "Split, your part ${formatCurrency(expense.counted)}"
    Share.LENT -> expense.person?.let { "Lent to $it" } ?: "Lent"
    Share.REPAYMENT -> expense.person?.let { "Repayment from $it" } ?: "Repayment"
    Share.REFUND -> "Refund"
  }

/** Shown when the list is empty. [searching] says whether a search or the dates caused it. */
@Composable
private fun EmptyState(searching: Boolean, onAdd: () -> Unit, modifier: Modifier = Modifier) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = if (searching) "Nothing matches your search" else "No transactions in this period",
      style = MaterialTheme.typography.titleLarge,
    )
    Text(
      text =
        if (searching) "Clear the search or widen the dates."
        else
          "Bank SMS you receive from now on are added here. To add older ones, use Scan Old SMS in the menu.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (!searching) {
      TextButton(onClick = onAdd, contentPadding = PaddingValues(0.dp)) {
        Text("Add a transaction")
      }
    }
  }
}
