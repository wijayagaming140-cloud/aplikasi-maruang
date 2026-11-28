package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WalletType(val id: String, val defaultLabel: String) {
  CASH("CASH", "Tunai Kos"),
  DANA("DANA", "Dompet DANA"),
  BANK("BANK", "Rekening Bank");

  companion object {
    fun fromRaw(raw: String): WalletType =
      entries.firstOrNull { it.name == raw || it.id == raw } ?: CASH
  }
}

enum class TxType(val label: String) {
  INCOME("Pemasukan"),
  EXPENSE("Pengeluaran"),
  TRANSFER("Pindah Saldo");

  companion object {
    fun fromRaw(raw: String): TxType =
      entries.firstOrNull { it.name == raw } ?: EXPENSE
  }
}

enum class SavingsIconKey(val label: String) {
  PIGGY("Tabungan"),
  EMERGENCY("Dana Darurat"),
  HOME("Bayar Kos"),
  LAPTOP("Gadget"),
  TRIP("Pulang Kampung"),
  BOOK("Kuliah");

  companion object {
    fun fromRaw(raw: String): SavingsIconKey =
      entries.firstOrNull { it.name == raw } ?: PIGGY
  }
}

enum class ReminderKind {
  DAILY_EXPENSE,
  WEEKLY_SAVINGS,
  KOS_BILL;

  companion object {
    fun fromRaw(raw: String): ReminderKind =
      entries.firstOrNull { it.name == raw } ?: KOS_BILL
  }
}

@Keep
@IgnoreExtraProperties
data class WalletRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val type: String = WalletType.CASH.id,
  val name: String = "",
  val balance: Long = 0L,
  val accountNumber: String? = null,
  val danaLink: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val walletType: WalletType get() = WalletType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val type: String = TxType.EXPENSE.name,
  val amount: Long = 0L,
  val walletId: String = WalletType.CASH.id,
  val targetWalletId: String? = null,
  val category: String = "Makan",
  val note: String? = null,
  val occurredAtEpochMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val txType: TxType get() = TxType.fromRaw(type)
  val sourceWallet: WalletType get() = WalletType.fromRaw(walletId)
  val destinationWallet: WalletType? get() = targetWalletId?.let { WalletType.fromRaw(it) }
}

@Keep
@IgnoreExtraProperties
data class SavingsGoalRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val targetAmount: Long = 0L,
  val currentAmount: Long = 0L,
  val weeklyTarget: Long = 0L,
  val targetDateEpochMs: Long? = null,
  val iconKey: String = SavingsIconKey.PIGGY.name,
  val completed: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val icon: SavingsIconKey get() = SavingsIconKey.fromRaw(iconKey)
  val progressFraction: Float
    get() = if (targetAmount <= 0L) 0f else (currentAmount.toFloat() / targetAmount.toFloat()).coerceIn(0f, 1f)
  val remainingAmount: Long
    get() = (targetAmount - currentAmount).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class ReminderItemRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val kind: String = ReminderKind.KOS_BILL.name,
  val title: String = "",
  val amount: Long = 0L,
  val walletId: String = WalletType.DANA.id,
  val hour: Int = 20,
  val minute: Int = 0,
  val dayOfWeek: Int = 7,
  val dayOfMonth: Int = 1,
  val enabled: Boolean = true,
  val lastPaidPeriod: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val reminderKind: ReminderKind get() = ReminderKind.fromRaw(kind)
  val preferredWallet: WalletType get() = WalletType.fromRaw(walletId)
}

enum class DebtKind(val label: String) {
  PIUTANG("Piutang (Teman Utang)"),
  UTANG("Utang (Saya Pinjam)");

  companion object {
    fun fromRaw(raw: String): DebtKind =
      entries.firstOrNull { it.name == raw } ?: PIUTANG
  }
}

@Keep
@IgnoreExtraProperties
data class BudgetRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val category: String = BUDGET_TOTAL_KEY,
  val limitAmount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val isTotalMonthlyBudget: Boolean get() = category == BUDGET_TOTAL_KEY

  companion object {
    const val BUDGET_TOTAL_KEY = "TOTAL"

    fun docIdForCategory(category: String): String {
      if (category == BUDGET_TOTAL_KEY) return BUDGET_TOTAL_KEY
      val sanitized = category.trim().replace(Regex("[^a-zA-Z0-9]+"), "_").trim('_')
      return "CAT_${sanitized.ifEmpty { "OTHER" }}"
    }
  }
}

@Keep
@IgnoreExtraProperties
data class DebtRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val kind: String = DebtKind.PIUTANG.name,
  val personName: String = "",
  val title: String = "",
  val amount: Long = 0L,
  val walletId: String = WalletType.DANA.id,
  val dueDateEpochMs: Long? = null,
  val settled: Boolean = false,
  val settledAtEpochMs: Long? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val debtKind: DebtKind get() = DebtKind.fromRaw(kind)
  val walletType: WalletType get() = WalletType.fromRaw(walletId)
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
