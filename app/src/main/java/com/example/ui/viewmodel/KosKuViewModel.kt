package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BudgetRecord
import com.example.data.model.DebtKind
import com.example.data.model.DebtRecord
import com.example.data.model.ReminderItemRecord
import com.example.data.model.ReminderKind
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.SavingsIconKey
import com.example.data.model.TransactionRecord
import com.example.data.model.TxType
import com.example.data.model.UiState
import com.example.data.model.WalletRecord
import com.example.data.model.WalletType
import com.example.data.repository.FinanceRepository
import com.example.ui.components.currentPeriodKey
import com.example.ui.components.currentYearMonth
import com.example.ui.components.matchesYearMonth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class KosKuDashboardState(
  val wallets: List<WalletRecord> = emptyList(),
  val transactions: List<TransactionRecord> = emptyList(),
  val savingsGoals: List<SavingsGoalRecord> = emptyList(),
  val reminders: List<ReminderItemRecord> = emptyList(),
  val budgets: List<BudgetRecord> = emptyList(),
  val debts: List<DebtRecord> = emptyList(),
) {
  val totalBalance: Long get() = wallets.sumOf { it.balance }
  val danaWallet: WalletRecord? get() = wallets.firstOrNull { it.walletType == WalletType.DANA }
  val cashWallet: WalletRecord? get() = wallets.firstOrNull { it.walletType == WalletType.CASH }
  val bankWallet: WalletRecord? get() = wallets.firstOrNull { it.walletType == WalletType.BANK }

  val monthlyIncome: Long
    get() = currentMonthTransactions.filter { it.txType == TxType.INCOME }.sumOf { it.amount }

  val monthlyExpense: Long
    get() = currentMonthTransactions.filter { it.txType == TxType.EXPENSE }.sumOf { it.amount }

  val currentMonthTransactions: List<TransactionRecord>
    get() {
      val (y, m) = currentYearMonth()
      return transactions.filter { matchesYearMonth(it.occurredAtEpochMs, y, m) }
    }

  val totalBudgetLimit: Long
    get() = budgets.firstOrNull { it.isTotalMonthlyBudget }?.limitAmount ?: 0L

  val categoryBudgets: List<BudgetRecord>
    get() = budgets.filter { !it.isTotalMonthlyBudget }

  val remainingDaysInMonth: Int
    get() {
      val cal = Calendar.getInstance()
      val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
      val today = cal.get(Calendar.DAY_OF_MONTH)
      return (maxDay - today + 1).coerceAtLeast(1)
    }

  val remainingMonthlyBudget: Long
    get() = if (totalBudgetLimit > 0L) (totalBudgetLimit - monthlyExpense) else 0L

  val safeDailyAllowance: Long
    get() = if (totalBudgetLimit > 0L) {
      (remainingMonthlyBudget.coerceAtLeast(0L) / remainingDaysInMonth.toLong())
    } else {
      (totalBalance.coerceAtLeast(0L) / remainingDaysInMonth.toLong())
    }

  val budgetUsageFraction: Float
    get() = if (totalBudgetLimit <= 0L) 0f
    else (monthlyExpense.toFloat() / totalBudgetLimit.toFloat()).coerceIn(0f, 1.5f)

  val totalSaved: Long get() = savingsGoals.sumOf { it.currentAmount }
  val totalSavingsTarget: Long get() = savingsGoals.sumOf { it.targetAmount }
  val totalSavingsRemaining: Long get() = (totalSavingsTarget - totalSaved).coerceAtLeast(0L)
  val overallSavingsProgress: Float
    get() = if (totalSavingsTarget <= 0L) 0f else (totalSaved.toFloat() / totalSavingsTarget.toFloat()).coerceIn(0f, 1f)
  val completedSavingsCount: Int get() = savingsGoals.count { it.completed }
  val nearestSavingsDeadlineGoal: SavingsGoalRecord?
    get() = savingsGoals
      .filter { !it.completed && it.targetDateEpochMs != null }
      .minByOrNull { it.targetDateEpochMs ?: Long.MAX_VALUE }

  val totalPiutangOpen: Long
    get() = debts.filter { !it.settled && it.debtKind == DebtKind.PIUTANG }.sumOf { it.amount }
  val totalUtangOpen: Long
    get() = debts.filter { !it.settled && it.debtKind == DebtKind.UTANG }.sumOf { it.amount }
  val openDebtsCount: Int
    get() = debts.count { !it.settled }

  val dailyReminder: ReminderItemRecord?
    get() = reminders.firstOrNull { it.reminderKind == ReminderKind.DAILY_EXPENSE }
  val weeklySavingsReminder: ReminderItemRecord?
    get() = reminders.firstOrNull { it.reminderKind == ReminderKind.WEEKLY_SAVINGS }
  val kosBills: List<ReminderItemRecord>
    get() = reminders.filter { it.reminderKind == ReminderKind.KOS_BILL }
}

private data class CoreDashboardTuple(
  val wallets: List<WalletRecord>,
  val transactions: List<TransactionRecord>,
  val savingsGoals: List<SavingsGoalRecord>,
  val reminders: List<ReminderItemRecord>,
)

class KosKuViewModel(
  private val repository: FinanceRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _selectedWalletFilter = MutableStateFlow<WalletType?>(null)
  val selectedWalletFilter: StateFlow<WalletType?> = _selectedWalletFilter.asStateFlow()

  private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
  val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

  private val _selectedYearMonth = MutableStateFlow<Pair<Int, Int>?>(currentYearMonth())
  val selectedYearMonth: StateFlow<Pair<Int, Int>?> = _selectedYearMonth.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _isMutating = MutableStateFlow(false)
  val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val events: SharedFlow<String> = _events.asSharedFlow()

  private val coreFlow = combine(
    repository.observeWallets(currentUserId),
    repository.observeTransactions(currentUserId),
    repository.observeSavingsGoals(currentUserId),
    repository.observeReminders(currentUserId),
  ) { wallets, transactions, goals, reminders ->
    CoreDashboardTuple(wallets, transactions, goals, reminders)
  }

  val dashboardState: StateFlow<UiState<KosKuDashboardState>> = combine(
    coreFlow,
    repository.observeBudgets(currentUserId),
    repository.observeDebts(currentUserId),
  ) { core, budgets, debts ->
    UiState.Success(
      KosKuDashboardState(
        wallets = core.wallets,
        transactions = core.transactions,
        savingsGoals = core.savingsGoals,
        reminders = core.reminders,
        budgets = budgets,
        debts = debts,
      )
    ) as UiState<KosKuDashboardState>
  }.catch { error ->
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val rootError = firestoreError ?: error
    Log.w(TAG, "Error observing finance data", rootError)
    emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat data keuangan."))
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = UiState.Loading,
  )

  init {
    viewModelScope.launch {
      repository.ensureInitialUserSetup(currentUserId)
        .onFailure { err ->
          _events.tryEmit(err.localizedMessage ?: "Gagal menyiapkan dompet awal.")
        }
    }
  }

  fun setWalletFilter(walletType: WalletType?) {
    _selectedWalletFilter.value = walletType
  }

  fun setCategoryFilter(category: String?) {
    _selectedCategoryFilter.value = category
  }

  fun setYearMonthFilter(yearMonth: Pair<Int, Int>?) {
    _selectedYearMonth.value = yearMonth
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun addTransaction(
    txType: TxType,
    amount: Long,
    walletType: WalletType,
    targetWalletType: WalletType?,
    category: String,
    note: String?,
    occurredAtEpochMs: Long = System.currentTimeMillis(),
  ) {
    runMutation(
      successMessage = when (txType) {
        TxType.INCOME -> "Pemasukan berhasil dicatat."
        TxType.EXPENSE -> "Pengeluaran berhasil dicatat."
        TxType.TRANSFER -> "Pindah saldo berhasil dicatat."
      }
    ) {
      repository.addTransaction(
        userId = currentUserId,
        txType = txType,
        amount = amount,
        walletType = walletType,
        targetWalletType = targetWalletType,
        category = category,
        note = note,
        occurredAtEpochMs = occurredAtEpochMs,
      )
    }
  }

  fun updateTransaction(
    oldTx: TransactionRecord,
    txType: TxType,
    amount: Long,
    walletType: WalletType,
    targetWalletType: WalletType?,
    category: String,
    note: String?,
    occurredAtEpochMs: Long,
  ) {
    runMutation(successMessage = "Catatan transaksi diperbarui & saldo disesuaikan.") {
      repository.updateTransaction(
        userId = currentUserId,
        oldTx = oldTx,
        txType = txType,
        amount = amount,
        walletType = walletType,
        targetWalletType = targetWalletType,
        category = category,
        note = note,
        occurredAtEpochMs = occurredAtEpochMs,
      )
    }
  }

  fun deleteTransaction(tx: TransactionRecord) {
    runMutation(successMessage = "Catatan transaksi dihapus & saldo disesuaikan.") {
      repository.deleteTransaction(currentUserId, tx)
    }
  }

  fun upsertBudget(category: String, limitAmount: Long) {
    val label = if (category == BudgetRecord.BUDGET_TOTAL_KEY) "Budget bulanan" else "Budget $category"
    runMutation(successMessage = "$label disimpan!") {
      repository.upsertBudget(currentUserId, category, limitAmount)
    }
  }

  fun deleteBudget(budgetId: String) {
    runMutation(successMessage = "Batas budget dihapus.") {
      repository.deleteBudget(currentUserId, budgetId)
    }
  }

  fun createDebt(
    kind: DebtKind,
    personName: String,
    title: String,
    amount: Long,
    walletType: WalletType,
    dueDateEpochMs: Long?,
  ) {
    val label = if (kind == DebtKind.PIUTANG) "Piutang dari $personName" else "Utang ke $personName"
    runMutation(successMessage = "$label dicatat!") {
      repository.createDebt(
        userId = currentUserId,
        kind = kind,
        personName = personName,
        title = title,
        amount = amount,
        walletType = walletType,
        dueDateEpochMs = dueDateEpochMs,
      )
    }
  }

  fun markDebtSettled(debt: DebtRecord, affectWalletAndTx: Boolean) {
    runMutation(
      successMessage = if (affectWalletAndTx) {
        "Ditandai lunas & saldo ${debt.walletType.defaultLabel} diperbarui!"
      } else {
        "Catatan ditandai lunas!"
      }
    ) {
      repository.markDebtSettled(
        userId = currentUserId,
        debt = debt,
        affectWalletAndTx = affectWalletAndTx,
        nowEpochMs = System.currentTimeMillis(),
      )
    }
  }

  fun deleteDebt(debtId: String) {
    runMutation(successMessage = "Catatan patungan/utang dihapus.") {
      repository.deleteDebt(currentUserId, debtId)
    }
  }

  fun updateDanaWalletInfo(newBalance: Long, phoneNumber: String, danaLink: String) {
    runMutation(successMessage = "Info Dompet DANA diperbarui.") {
      repository.updateWalletInfo(
        userId = currentUserId,
        walletType = WalletType.DANA,
        newBalance = newBalance,
        accountNumber = phoneNumber,
        danaLink = danaLink,
      )
    }
  }

  fun updateWalletBalance(walletType: WalletType, newBalance: Long) {
    runMutation(successMessage = "Saldo ${walletType.defaultLabel} diperbarui.") {
      repository.updateWalletInfo(
        userId = currentUserId,
        walletType = walletType,
        newBalance = newBalance,
        accountNumber = null,
        danaLink = null,
      )
    }
  }

  fun createSavingsGoal(
    title: String,
    targetAmount: Long,
    weeklyTarget: Long,
    iconKey: SavingsIconKey,
    initialAmount: Long = 0L,
    targetDateEpochMs: Long? = null,
  ) {
    runMutation(successMessage = "Target tabungan '$title' dibuat!") {
      repository.createSavingsGoal(
        userId = currentUserId,
        title = title,
        targetAmount = targetAmount,
        weeklyTarget = weeklyTarget,
        iconKey = iconKey,
        initialAmount = initialAmount,
        targetDateEpochMs = targetDateEpochMs,
      )
    }
  }

  fun updateSavingsGoalTargetDate(goalId: String, targetDateEpochMs: Long?) {
    runMutation(
      successMessage = if (targetDateEpochMs != null) {
        "Tanggal target terkumpul tabungan diperbarui."
      } else {
        "Tanggal target tabungan dihapus."
      }
    ) {
      repository.updateSavingsGoalTargetDate(
        userId = currentUserId,
        goalId = goalId,
        targetDateEpochMs = targetDateEpochMs,
      )
    }
  }

  fun depositToSavingsGoal(goal: SavingsGoalRecord, amount: Long, sourceWallet: WalletType) {
    runMutation(successMessage = "Setoran tabungan berhasil dicatat!") {
      repository.depositToSavingsGoal(
        userId = currentUserId,
        goal = goal,
        amount = amount,
        sourceWallet = sourceWallet,
        nowEpochMs = System.currentTimeMillis(),
      )
    }
  }

  fun deleteSavingsGoal(goalId: String) {
    runMutation(successMessage = "Target tabungan dihapus.") {
      repository.deleteSavingsGoal(currentUserId, goalId)
    }
  }

  fun updateRoutineReminder(
    reminderId: String,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    dayOfWeek: Int,
  ) {
    runMutation(successMessage = "Pengaturan pengingat disimpan.") {
      repository.updateRoutineReminder(
        userId = currentUserId,
        reminderId = reminderId,
        enabled = enabled,
        hour = hour,
        minute = minute,
        dayOfWeek = dayOfWeek,
      )
    }
  }

  fun createKosBill(
    title: String,
    amount: Long,
    walletType: WalletType,
    dayOfMonth: Int,
  ) {
    runMutation(successMessage = "Tagihan kos '$title' ditambahkan.") {
      repository.createKosBill(
        userId = currentUserId,
        title = title,
        amount = amount,
        walletType = walletType,
        dayOfMonth = dayOfMonth,
      )
    }
  }

  fun toggleReminderEnabled(reminderId: String, enabled: Boolean) {
    runMutation(
      successMessage = if (enabled) "Pengingat diaktifkan." else "Pengingat dinonaktifkan."
    ) {
      repository.toggleReminderEnabled(currentUserId, reminderId, enabled)
    }
  }

  fun markKosBillPaid(bill: ReminderItemRecord) {
    val period = currentPeriodKey()
    runMutation(successMessage = "${bill.title} ditandai lunas & tercatat di pengeluaran!") {
      repository.markKosBillPaid(
        userId = currentUserId,
        bill = bill,
        periodKey = period,
        nowEpochMs = System.currentTimeMillis(),
      )
    }
  }

  fun deleteReminder(reminderId: String) {
    runMutation(successMessage = "Tagihan dihapus.") {
      repository.deleteReminder(currentUserId, reminderId)
    }
  }

  private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      _isMutating.value = true
      try {
        val res = block()
        res.onSuccess {
          _events.tryEmit(successMessage)
        }.onFailure { err ->
          _events.tryEmit(err.localizedMessage ?: "Terjadi kesalahan saat menyimpan data.")
        }
      } finally {
        _isMutating.value = false
      }
    }
  }

  private companion object {
    const val TAG = "KosKuVM"
  }
}
