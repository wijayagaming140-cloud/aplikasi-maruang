package com.example

import com.example.data.model.BudgetRecord
import com.example.data.model.DebtKind
import com.example.data.model.ReminderKind
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.TxType
import com.example.data.model.WalletType
import com.example.ui.components.daysUntilTargetDate
import com.example.ui.components.estimateWeeklyDeposit
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatSavingsDeadlineBadge
import com.example.ui.components.formatTimeHm
import com.example.ui.components.localNoonToUtcPickerMillis
import com.example.ui.components.matchesYearMonth
import com.example.ui.components.shiftYearMonth
import com.example.ui.components.utcPickerMillisToLocalNoon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {
  @Test
  fun formatRupiah_formatsIndonesianCurrency() {
    assertEquals("Rp 150.000", formatRupiah(150_000L))
    assertEquals("-Rp 25.000", formatRupiah(-25_000L))
    assertEquals("Rp 0", formatRupiah(0L))
  }

  @Test
  fun formatTimeHm_padsHoursAndMinutes() {
    assertEquals("09:05", formatTimeHm(9, 5))
    assertEquals("20:00", formatTimeHm(20, 0))
  }

  @Test
  fun enumFallbacks_neverThrowOnUnknownRawValues() {
    assertEquals(WalletType.CASH, WalletType.fromRaw("UNKNOWN_WALLET"))
    assertEquals(WalletType.DANA, WalletType.fromRaw("DANA"))
    assertEquals(TxType.EXPENSE, TxType.fromRaw("UNKNOWN_TX"))
    assertEquals(ReminderKind.KOS_BILL, ReminderKind.fromRaw("UNKNOWN_KIND"))
    assertEquals(DebtKind.PIUTANG, DebtKind.fromRaw("UNKNOWN_DEBT"))
  }

  @Test
  fun savingsGoalProgress_clampsSafely() {
    val goal = SavingsGoalRecord(targetAmount = 1_000_000L, currentAmount = 250_000L)
    assertEquals(0.25f, goal.progressFraction, 0.001f)
    assertEquals(750_000L, goal.remainingAmount)

    val completedGoal = SavingsGoalRecord(targetAmount = 500_000L, currentAmount = 750_000L)
    assertEquals(1.0f, completedGoal.progressFraction, 0.001f)
    assertEquals(0L, completedGoal.remainingAmount)
  }

  @Test
  fun savingsTargetDate_calculatesDaysRemainingAndWeeklyEstimate() {
    val now = Calendar.getInstance().apply {
      set(2026, Calendar.NOVEMBER, 27, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val target14Days = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 11, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    assertEquals(14L, daysUntilTargetDate(target14Days, now))
    assertEquals("14 hari lagi", formatSavingsDeadlineBadge(target14Days, completed = false, nowMs = now))
    assertEquals("Tercapai", formatSavingsDeadlineBadge(target14Days, completed = true, nowMs = now))
    assertEquals(100_000L, estimateWeeklyDeposit(200_000L, target14Days, nowMs = now))

    val utcMillis = localNoonToUtcPickerMillis(target14Days)
    val roundTripped = utcPickerMillisToLocalNoon(utcMillis)
    assertEquals(14L, daysUntilTargetDate(roundTripped, now))
  }

  @Test
  fun budgetDocIdAndYearMonthFilter_workAccurately() {
    assertEquals("TOTAL", BudgetRecord.docIdForCategory("TOTAL"))
    assertEquals("CAT_Kos_Tagihan", BudgetRecord.docIdForCategory("Kos & Tagihan"))
    assertEquals(2027 to 1, shiftYearMonth(2026, 12, 1))
    assertEquals(2025 to 12, shiftYearMonth(2026, 1, -1))

    val novMs = Calendar.getInstance().apply {
      set(2026, Calendar.NOVEMBER, 15, 12, 0, 0)
    }.timeInMillis
    assertTrue(matchesYearMonth(novMs, 2026, 11))
    assertFalse(matchesYearMonth(novMs, 2026, 10))
  }
}
