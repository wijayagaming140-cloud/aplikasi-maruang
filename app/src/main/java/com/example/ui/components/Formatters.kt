package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.SavingsIconKey
import com.example.data.model.TxType
import com.example.data.model.WalletType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

private val indonesianLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()

fun formatRupiah(amount: Long): String {
  val absVal = kotlin.math.abs(amount)
  val formatted = NumberFormat.getNumberInstance(indonesianLocale).format(absVal)
  return if (amount < 0) "-Rp $formatted" else "Rp $formatted"
}

fun formatShortDate(epochMs: Long): String {
  val nowCal = Calendar.getInstance()
  val targetCal = Calendar.getInstance().apply { timeInMillis = epochMs }

  val isToday = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
    nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
  if (isToday) return "Hari Ini"

  val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
  val isYesterday = yesterday.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
    yesterday.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
  if (isYesterday) return "Kemarin"

  return SimpleDateFormat("EEE, dd MMM yyyy", indonesianLocale).format(Date(epochMs))
}

fun formatTimeHm(hour: Int, minute: Int): String =
  String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

fun currentPeriodKey(): String {
  val cal = Calendar.getInstance()
  val year = cal.get(Calendar.YEAR)
  val month = cal.get(Calendar.MONTH) + 1
  return String.format(Locale.US, "%04d-%02d", year, month)
}

fun currentMonthLabel(): String =
  SimpleDateFormat("MMMM yyyy", indonesianLocale).format(Date())

fun currentYearMonth(): Pair<Int, Int> {
  val cal = Calendar.getInstance()
  return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
}

fun formatYearMonthLabel(year: Int, month1Based: Int): String {
  val cal = Calendar.getInstance().apply {
    clear()
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
    set(Calendar.DAY_OF_MONTH, 1)
  }
  return SimpleDateFormat("MMMM yyyy", indonesianLocale).format(cal.time)
}

fun formatShortMonthLabel(year: Int, month1Based: Int): String {
  val cal = Calendar.getInstance().apply {
    clear()
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
    set(Calendar.DAY_OF_MONTH, 1)
  }
  return SimpleDateFormat("MMM", indonesianLocale).format(cal.time)
}

fun shiftYearMonth(year: Int, month1Based: Int, deltaMonths: Int): Pair<Int, Int> {
  val cal = Calendar.getInstance().apply {
    clear()
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
    set(Calendar.DAY_OF_MONTH, 1)
    add(Calendar.MONTH, deltaMonths)
  }
  return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
}

fun matchesYearMonth(epochMs: Long, year: Int, month1Based: Int): Boolean {
  val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
  return cal.get(Calendar.YEAR) == year && (cal.get(Calendar.MONTH) + 1) == month1Based
}

fun formatTargetDate(epochMs: Long): String =
  SimpleDateFormat("dd MMM yyyy", indonesianLocale).format(Date(epochMs))

fun addMonthsFromTodayNoon(months: Int, nowMs: Long = System.currentTimeMillis()): Long {
  val cal = Calendar.getInstance().apply {
    timeInMillis = nowMs
    add(Calendar.MONTH, months)
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }
  return cal.timeInMillis
}

fun utcPickerMillisToLocalNoon(utcMillis: Long): Long {
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    timeInMillis = utcMillis
  }
  val localCal = Calendar.getInstance().apply {
    set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
    set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
    set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }
  return localCal.timeInMillis
}

fun localNoonToUtcPickerMillis(localMillis: Long): Long {
  val localCal = Calendar.getInstance().apply {
    timeInMillis = localMillis
  }
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    clear()
    set(
      localCal.get(Calendar.YEAR),
      localCal.get(Calendar.MONTH),
      localCal.get(Calendar.DAY_OF_MONTH),
      0,
      0,
      0,
    )
  }
  return utcCal.timeInMillis
}

fun daysUntilTargetDate(targetEpochMs: Long, nowMs: Long = System.currentTimeMillis()): Long {
  val nowLocal = Calendar.getInstance().apply { timeInMillis = nowMs }
  val targetLocal = Calendar.getInstance().apply { timeInMillis = targetEpochMs }

  val nowDayUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    clear()
    set(nowLocal.get(Calendar.YEAR), nowLocal.get(Calendar.MONTH), nowLocal.get(Calendar.DAY_OF_MONTH))
  }
  val targetDayUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    clear()
    set(targetLocal.get(Calendar.YEAR), targetLocal.get(Calendar.MONTH), targetLocal.get(Calendar.DAY_OF_MONTH))
  }
  return TimeUnit.MILLISECONDS.toDays(targetDayUtc.timeInMillis - nowDayUtc.timeInMillis)
}

fun formatSavingsDeadlineBadge(
  targetEpochMs: Long,
  completed: Boolean,
  nowMs: Long = System.currentTimeMillis(),
): String {
  if (completed) return "Tercapai"
  val days = daysUntilTargetDate(targetEpochMs, nowMs)
  return when {
    days > 1L -> "$days hari lagi"
    days == 1L -> "Besok"
    days == 0L -> "Hari ini"
    else -> "Lewat ${-days} hari"
  }
}

fun estimateWeeklyDeposit(
  remainingAmount: Long,
  targetEpochMs: Long,
  nowMs: Long = System.currentTimeMillis(),
): Long {
  if (remainingAmount <= 0L) return 0L
  val days = daysUntilTargetDate(targetEpochMs, nowMs).coerceAtLeast(1L)
  val weeks = ceil(days / 7.0).toLong().coerceAtLeast(1L)
  return ceil(remainingAmount.toDouble() / weeks.toDouble()).toLong()
}

fun dayOfWeekLabel(dayOfWeek: Int): String = when (dayOfWeek) {
  1 -> "Senin"
  2 -> "Selasa"
  3 -> "Rabu"
  4 -> "Kamis"
  5 -> "Jumat"
  6 -> "Sabtu"
  else -> "Minggu"
}

val ExpenseCategories = listOf(
  "Makan",
  "Kos & Tagihan",
  "Transport",
  "Kuota & Pulsa",
  "Laundry",
  "Belanja",
  "Lainnya",
)

val IncomeCategories = listOf(
  "Kiriman Ortu",
  "Beasiswa",
  "Part-time",
  "Bonus / Hadiah",
  "Lainnya",
)

fun categoryIcon(category: String, txType: TxType): ImageVector {
  if (txType == TxType.TRANSFER) return Icons.Rounded.SwapHoriz
  return when (category) {
    "Makan" -> Icons.Rounded.Restaurant
    "Kos & Tagihan" -> Icons.Rounded.Home
    "Transport" -> Icons.Rounded.DirectionsBus
    "Kuota & Pulsa" -> Icons.Rounded.Wifi
    "Laundry" -> Icons.Rounded.LocalLaundryService
    "Belanja" -> Icons.Rounded.ShoppingBag
    "Tabungan" -> Icons.Rounded.Savings
    "Patungan & Piutang", "Bayar Utang" -> Icons.Rounded.Group
    "Kiriman Ortu", "Beasiswa", "Part-time", "Bonus / Hadiah" -> Icons.Rounded.Payments
    "Listrik" -> Icons.Rounded.Bolt
    else -> Icons.Rounded.MoreHoriz
  }
}

fun walletIcon(walletType: WalletType): ImageVector = when (walletType) {
  WalletType.CASH -> Icons.Rounded.AccountBalanceWallet
  WalletType.DANA -> Icons.Rounded.PhoneAndroid
  WalletType.BANK -> Icons.Rounded.AccountBalance
}

fun savingsIcon(key: SavingsIconKey): ImageVector = when (key) {
  SavingsIconKey.PIGGY -> Icons.Rounded.Savings
  SavingsIconKey.EMERGENCY -> Icons.Rounded.Shield
  SavingsIconKey.HOME -> Icons.Rounded.Home
  SavingsIconKey.LAPTOP -> Icons.Rounded.Laptop
  SavingsIconKey.TRIP -> Icons.Rounded.Flight
  SavingsIconKey.BOOK -> Icons.AutoMirrored.Rounded.MenuBook
}
