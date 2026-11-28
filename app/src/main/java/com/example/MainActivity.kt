package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.dana.DanaAppLauncher
import com.example.data.model.BudgetRecord
import com.example.data.model.DebtRecord
import com.example.data.model.ReminderItemRecord
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.TransactionRecord
import com.example.data.model.TxType
import com.example.data.model.UiState
import com.example.data.model.WalletRecord
import com.example.data.model.WalletType
import com.example.data.repository.FinanceRepository
import com.example.export.ReportExporter
import com.example.notifications.ReminderNotificationHelper
import com.example.ui.components.AddTransactionSheet
import com.example.ui.components.CreateDebtDialog
import com.example.ui.components.CreateKosBillDialog
import com.example.ui.components.CreateSavingsGoalDialog
import com.example.ui.components.DepositSavingsDialog
import com.example.ui.components.EditDanaWalletDialog
import com.example.ui.components.EditRoutineReminderDialog
import com.example.ui.components.EditSavingsTargetDateDialog
import com.example.ui.components.EditWalletBalanceDialog
import com.example.ui.components.SetBudgetDialog
import com.example.ui.components.SettleDebtDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SavingsAndDanaScreen
import com.example.ui.screens.SplitAndDebtsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.KosKuTheme
import com.example.ui.viewmodel.KosKuDashboardState
import com.example.ui.viewmodel.KosKuViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class KosKuTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  HOME("Beranda", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
  TRANSACTIONS("Catatan", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_transactions"),
  SAVINGS_DANA("Tabungan", Icons.Rounded.Savings, Icons.Outlined.Savings, "nav_savings_dana"),
  DEBTS("Patungan", Icons.Rounded.Group, Icons.Outlined.Group, "nav_debts"),
  REMINDERS("Reminder", Icons.Rounded.Notifications, Icons.Outlined.Notifications, "nav_reminders"),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    ReminderNotificationHelper.ensureChannel(this)
    setContent {
      KosKuTheme {
        AppContent()
      }
    }
  }
}

@Composable
fun AppContent() {
  val auth = Firebase.auth
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser

  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    val uid = user.uid
    key(uid) {
      KosKuMainScreen(
        currentUserId = uid,
        userDisplayName = user.displayName ?: "Mahasiswa Kos",
        userEmail = user.email ?: "",
      )
    }
  }
}

@Composable
fun KosKuMainScreen(
  currentUserId: String,
  userDisplayName: String,
  userEmail: String,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val viewModel: KosKuViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY])
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        KosKuViewModel(FinanceRepository(db), currentUserId)
      }
    },
  )

  val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val yearMonthFilter by viewModel.selectedYearMonth.collectAsStateWithLifecycle()
  val walletFilter by viewModel.selectedWalletFilter.collectAsStateWithLifecycle()
  val categoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

  var activeTab by rememberSaveable { mutableStateOf(KosKuTab.HOME) }
  var showAddTxSheet by remember { mutableStateOf(false) }
  var txToEdit by remember { mutableStateOf<TransactionRecord?>(null) }
  var txSheetInitialType by remember { mutableStateOf(TxType.EXPENSE) }
  var txSheetInitialSource by remember { mutableStateOf(WalletType.CASH) }
  var txSheetInitialTarget by remember { mutableStateOf<WalletType?>(WalletType.DANA) }

  var showEditDanaDialog by remember { mutableStateOf(false) }
  var walletToAdjust by remember { mutableStateOf<WalletRecord?>(null) }
  var showCreateGoalDialog by remember { mutableStateOf(false) }
  var goalToDeposit by remember { mutableStateOf<SavingsGoalRecord?>(null) }
  var goalToEditDate by remember { mutableStateOf<SavingsGoalRecord?>(null) }
  var showCreateBillDialog by remember { mutableStateOf(false) }
  var routineToEdit by remember { mutableStateOf<ReminderItemRecord?>(null) }
  var budgetDialogCategory by remember { mutableStateOf<String?>(null) }
  var showCreateDebtDialog by remember { mutableStateOf(false) }
  var debtToSettle by remember { mutableStateOf<DebtRecord?>(null) }

  val isDanaInstalled = remember(context) { DanaAppLauncher.isDanaInstalled(context) }

  // Handle back press on non-Home tabs by returning to Beranda
  BackHandler(enabled = activeTab != KosKuTab.HOME) {
    activeTab = KosKuTab.HOME
  }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  LaunchedEffect(uiState) {
    val success = uiState as? UiState.Success<KosKuDashboardState> ?: return@LaunchedEffect
    ReminderNotificationHelper.syncReminderSchedules(context, success.data.reminders)
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      floatingActionButton = {
        if (activeTab == KosKuTab.HOME || activeTab == KosKuTab.TRANSACTIONS) {
          ExtendedFloatingActionButton(
            onClick = {
              txToEdit = null
              txSheetInitialType = TxType.EXPENSE
              txSheetInitialSource = WalletType.CASH
              txSheetInitialTarget = WalletType.DANA
              showAddTxSheet = true
            },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Catat") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("fab_add_transaction"),
          )
        }
      },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(windowInsets = WindowInsets.navigationBars) {
            KosKuTab.entries.forEach { tab ->
              val selected = activeTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { activeTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label, maxLines = 1) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            Spacer(modifier = Modifier.height(16.dp))
            KosKuTab.entries.forEach { tab ->
              val selected = activeTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { activeTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (val current = uiState) {
            is UiState.Loading -> {
              Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator()
                Text(
                  text = "Menyinkronkan data Maruang Kos...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            is UiState.Error -> {
              Column(
                modifier = Modifier
                  .align(Alignment.Center)
                  .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Gagal memuat data",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.error,
                )
                Text(
                  text = current.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            is UiState.Success -> {
              val data = current.data
              when (activeTab) {
                KosKuTab.HOME -> HomeScreen(
                  state = data,
                  userDisplayName = userDisplayName,
                  isDanaAppInstalled = isDanaInstalled,
                  onOpenDanaClick = {
                    val msg = DanaAppLauncher.openDanaApp(context, data.danaWallet?.danaLink)
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                  onQuickTopUpDanaClick = {
                    txToEdit = null
                    txSheetInitialType = TxType.TRANSFER
                    txSheetInitialSource = WalletType.BANK
                    txSheetInitialTarget = WalletType.DANA
                    showAddTxSheet = true
                  },
                  onQuickDanaExpenseClick = {
                    txToEdit = null
                    txSheetInitialType = TxType.EXPENSE
                    txSheetInitialSource = WalletType.DANA
                    txSheetInitialTarget = null
                    showAddTxSheet = true
                  },
                  onEditWalletClick = { wallet ->
                    if (wallet.walletType == WalletType.DANA) {
                      showEditDanaDialog = true
                    } else {
                      walletToAdjust = wallet
                    }
                  },
                  onSetBudgetClick = { budgetDialogCategory = BudgetRecord.BUDGET_TOTAL_KEY },
                  onDepositSavingsClick = { goal -> goalToDeposit = goal },
                  onMarkBillPaidClick = { bill -> viewModel.markKosBillPaid(bill) },
                  onNavigateToTransactions = { activeTab = KosKuTab.TRANSACTIONS },
                  onNavigateToSavings = { activeTab = KosKuTab.SAVINGS_DANA },
                  onNavigateToDebts = { activeTab = KosKuTab.DEBTS },
                  onNavigateToReminders = { activeTab = KosKuTab.REMINDERS },
                )

                KosKuTab.TRANSACTIONS -> TransactionsScreen(
                  state = data,
                  selectedYearMonth = yearMonthFilter,
                  selectedWalletFilter = walletFilter,
                  selectedCategoryFilter = categoryFilter,
                  searchQuery = searchQuery,
                  onSelectYearMonth = viewModel::setYearMonthFilter,
                  onSelectWalletFilter = viewModel::setWalletFilter,
                  onSelectCategoryFilter = viewModel::setCategoryFilter,
                  onSearchQueryChange = viewModel::setSearchQuery,
                  onEditTransactionClick = { tx ->
                    txToEdit = tx
                    showAddTxSheet = true
                  },
                  onDeleteTransaction = viewModel::deleteTransaction,
                  onOpenBudgetDialog = { cat -> budgetDialogCategory = cat },
                  onDeleteBudget = { b -> viewModel.deleteBudget(b.id) },
                  onExportReport = { format, periodLabel, filteredTxs, income, expense ->
                    ReportExporter.shareReport(
                      context = context,
                      format = format,
                      periodLabel = periodLabel,
                      transactions = filteredTxs,
                      totalIncome = income,
                      totalExpense = expense,
                      userName = userDisplayName,
                    ).onFailure { err ->
                      scope.launch {
                        snackbarHostState.showSnackbar(err.localizedMessage ?: "Gagal mengekspor laporan.")
                      }
                    }
                  },
                )

                KosKuTab.SAVINGS_DANA -> SavingsAndDanaScreen(
                  state = data,
                  isDanaAppInstalled = isDanaInstalled,
                  onOpenDanaClick = {
                    val msg = DanaAppLauncher.openDanaApp(context, data.danaWallet?.danaLink)
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                  onTopUpDanaClick = {
                    txToEdit = null
                    txSheetInitialType = TxType.TRANSFER
                    txSheetInitialSource = WalletType.BANK
                    txSheetInitialTarget = WalletType.DANA
                    showAddTxSheet = true
                  },
                  onEditDanaInfoClick = { showEditDanaDialog = true },
                  onCopyDanaAccount = { value ->
                    if (value.isNotBlank()) {
                      DanaAppLauncher.copyToClipboard(context, "Info DANA", value)
                      scope.launch { snackbarHostState.showSnackbar("Info DANA disalin: $value") }
                    }
                  },
                  onCreateSavingsGoalClick = { showCreateGoalDialog = true },
                  onDepositSavingsClick = { goal -> goalToDeposit = goal },
                  onEditSavingsTargetDateClick = { goal -> goalToEditDate = goal },
                  onDeleteSavingsGoal = { goal -> viewModel.deleteSavingsGoal(goal.id) },
                )

                KosKuTab.DEBTS -> SplitAndDebtsScreen(
                  state = data,
                  onCreateDebtClick = { showCreateDebtDialog = true },
                  onSettleDebtClick = { debt -> debtToSettle = debt },
                  onShareReminderClick = { debt ->
                    context.startActivity(
                      ReportExporter.buildDebtReminderShareIntent(debt.personName, debt.title, debt.amount)
                    )
                  },
                  onDeleteDebt = { debt -> viewModel.deleteDebt(debt.id) },
                )

                KosKuTab.REMINDERS -> RemindersScreen(
                  state = data,
                  userName = userDisplayName,
                  userEmail = userEmail,
                  onToggleReminder = { reminder, enabled ->
                    viewModel.toggleReminderEnabled(reminder.id, enabled)
                  },
                  onEditRoutineReminder = { reminder -> routineToEdit = reminder },
                  onCreateKosBillClick = { showCreateBillDialog = true },
                  onMarkBillPaid = { bill -> viewModel.markKosBillPaid(bill) },
                  onDeleteBill = { bill -> viewModel.deleteReminder(bill.id) },
                  onTestNotification = {
                    ReminderNotificationHelper.showNotification(
                      context = context,
                      notificationId = 9999,
                      title = "Tes Pengingat Maruang Kos",
                      body = "Notifikasi aktif! Pengingat catat jajan, tabungan, dan tagihan kos siap berjalan.",
                    )
                    scope.launch { snackbarHostState.showSnackbar("Notifikasi uji coba dikirim!") }
                  },
                  onSignOutClick = {
                    signOut(credentialManager = credentialManager, scope = scope)
                  },
                )
              }
            }
          }
        }
      }
    }
  }

  val latestSuccess = (uiState as? UiState.Success<KosKuDashboardState>)?.data

  if (showAddTxSheet) {
    val editing = txToEdit
    AddTransactionSheet(
      editingTransaction = editing,
      initialTxType = txSheetInitialType,
      initialSourceWallet = txSheetInitialSource,
      initialTargetWallet = txSheetInitialTarget,
      onDismiss = {
        showAddTxSheet = false
        txToEdit = null
      },
      onSave = { txType, amount, wallet, targetWallet, category, note, occurredAtMs ->
        if (editing != null) {
          viewModel.updateTransaction(editing, txType, amount, wallet, targetWallet, category, note, occurredAtMs)
        } else {
          viewModel.addTransaction(txType, amount, wallet, targetWallet, category, note, occurredAtMs)
        }
      },
    )
  }

  if (showEditDanaDialog) {
    EditDanaWalletDialog(
      danaWallet = latestSuccess?.danaWallet,
      onDismiss = { showEditDanaDialog = false },
      onSave = { balance, phone, link ->
        viewModel.updateDanaWalletInfo(balance, phone, link)
      },
    )
  }

  walletToAdjust?.let { wallet ->
    EditWalletBalanceDialog(
      wallet = wallet,
      onDismiss = { walletToAdjust = null },
      onSave = { newBalance ->
        viewModel.updateWalletBalance(wallet.walletType, newBalance)
      },
    )
  }

  if (showCreateGoalDialog) {
    CreateSavingsGoalDialog(
      onDismiss = { showCreateGoalDialog = false },
      onSave = { title, target, weekly, icon, initialAmount, targetDateEpochMs ->
        viewModel.createSavingsGoal(title, target, weekly, icon, initialAmount, targetDateEpochMs)
      },
    )
  }

  goalToDeposit?.let { goal ->
    DepositSavingsDialog(
      goal = goal,
      onDismiss = { goalToDeposit = null },
      onDeposit = { amount, sourceWallet ->
        viewModel.depositToSavingsGoal(goal, amount, sourceWallet)
      },
    )
  }

  goalToEditDate?.let { goal ->
    EditSavingsTargetDateDialog(
      goal = goal,
      onDismiss = { goalToEditDate = null },
      onSaveDate = { newDateMs ->
        viewModel.updateSavingsGoalTargetDate(goal.id, newDateMs)
      },
    )
  }

  if (showCreateBillDialog) {
    CreateKosBillDialog(
      onDismiss = { showCreateBillDialog = false },
      onSave = { title, amount, wallet, day ->
        viewModel.createKosBill(title, amount, wallet, day)
      },
    )
  }

  routineToEdit?.let { reminder ->
    EditRoutineReminderDialog(
      reminder = reminder,
      onDismiss = { routineToEdit = null },
      onSave = { hour, minute, dayOfWeek ->
        viewModel.updateRoutineReminder(
          reminderId = reminder.id,
          enabled = reminder.enabled,
          hour = hour,
          minute = minute,
          dayOfWeek = dayOfWeek,
        )
      },
    )
  }

  budgetDialogCategory?.let { initialCat ->
    SetBudgetDialog(
      existingBudgets = latestSuccess?.budgets ?: emptyList(),
      initialCategory = initialCat,
      onDismiss = { budgetDialogCategory = null },
      onSave = { cat, limit ->
        viewModel.upsertBudget(cat, limit)
      },
    )
  }

  if (showCreateDebtDialog) {
    CreateDebtDialog(
      onDismiss = { showCreateDebtDialog = false },
      onSave = { kind, personName, title, amount, walletType, dueDateMs ->
        viewModel.createDebt(kind, personName, title, amount, walletType, dueDateMs)
      },
    )
  }

  debtToSettle?.let { debt ->
    SettleDebtDialog(
      debt = debt,
      onDismiss = { debtToSettle = null },
      onConfirm = { affectWalletAndTx ->
        viewModel.markDebtSettled(debt, affectWalletAndTx)
      },
    )
  }
}
