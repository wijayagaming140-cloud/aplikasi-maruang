package com.example.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ReminderItemRecord
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.TransactionRecord
import com.example.data.model.TxType
import com.example.data.model.WalletRecord
import com.example.data.model.WalletType
import com.example.ui.components.categoryIcon
import com.example.ui.components.currentMonthLabel
import com.example.ui.components.currentPeriodKey
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatSavingsDeadlineBadge
import com.example.ui.components.formatShortDate
import com.example.ui.components.formatTargetDate
import com.example.ui.components.walletIcon
import com.example.ui.theme.DanaBlue
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.KosKuDashboardState

@Composable
fun HomeScreen(
  state: KosKuDashboardState,
  userDisplayName: String,
  isDanaAppInstalled: Boolean,
  onOpenDanaClick: () -> Unit,
  onQuickTopUpDanaClick: () -> Unit,
  onQuickDanaExpenseClick: () -> Unit,
  onEditWalletClick: (WalletRecord) -> Unit,
  onSetBudgetClick: () -> Unit,
  onDepositSavingsClick: (SavingsGoalRecord) -> Unit,
  onMarkBillPaidClick: (ReminderItemRecord) -> Unit,
  onNavigateToTransactions: () -> Unit,
  onNavigateToSavings: () -> Unit,
  onNavigateToDebts: () -> Unit,
  onNavigateToReminders: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val currentPeriod = currentPeriodKey()
  val unpaidBills = state.kosBills.filter { it.lastPaidPeriod != currentPeriod }
  val nearestBill = unpaidBills.firstOrNull()
  val topGoal = state.savingsGoals.firstOrNull { !it.completed } ?: state.savingsGoals.firstOrNull()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Greeting Header
    item {
      Column {
        Text(
          text = "Halo, ${userDisplayName.substringBefore(" ").ifBlank { "Anak Kos" }}!",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Ringkasan keuangan bulan ${currentMonthLabel()}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Hero Total Balance Card
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.extraLarge)
          .background(
            Brush.linearGradient(
              colors = listOf(
                MaterialTheme.colorScheme.primary,
                Color(0xFF0F766E),
              )
            )
          )
          .padding(20.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "Total Saldo Aktif",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.85f),
          )
          Text(
            text = formatRupiah(state.totalBalance),
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            HeroStatChip(
              icon = Icons.Rounded.ArrowDownward,
              label = "Masuk Bulan Ini",
              value = formatRupiah(state.monthlyIncome),
              modifier = Modifier.weight(1f),
            )
            HeroStatChip(
              icon = Icons.Rounded.ArrowUpward,
              label = "Keluar Bulan Ini",
              value = formatRupiah(state.monthlyExpense),
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // 3-Wallet Horizontal Strip
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Dompet Kamu",
          style = MaterialTheme.typography.titleMedium,
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(state.wallets, key = { it.id }) { wallet ->
            val isDana = wallet.walletType == WalletType.DANA
            Card(
              onClick = { onEditWalletClick(wallet) },
              colors = CardDefaults.cardColors(
                containerColor = if (isDana) DanaBlue.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surface,
              ),
              shape = MaterialTheme.shapes.medium,
              elevation = CardDefaults.cardElevation(defaultElevation = if (isDana) 0.dp else 1.dp),
              modifier = Modifier
                .width(164.dp)
                .testTag("wallet_card_${wallet.type}"),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = walletIcon(wallet.walletType),
                    contentDescription = null,
                    tint = if (isDana) DanaBlue else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = wallet.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Text(
                  text = formatRupiah(wallet.balance),
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Ketuk untuk ubah",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // Safe Daily Allowance & Monthly Budget Card
    item {
      val hasBudget = state.totalBudgetLimit > 0L
      val isOver = hasBudget && state.monthlyExpense > state.totalBudgetLimit
      val isNear = hasBudget && !isOver && state.budgetUsageFraction >= 0.8f
      val statusColor = when {
        isOver -> ExpenseRed
        isNear -> WarningAmber
        else -> IncomeGreen
      }
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("home_budget_card"),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Jatah Harian Aman",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = if (hasBudget) {
                  "Berdasarkan sisa budget • ${state.remainingDaysInMonth} hari tersisa"
                } else {
                  "Berdasarkan total saldo • ${state.remainingDaysInMonth} hari tersisa"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(onClick = onSetBudgetClick) {
              Text(if (hasBudget) "Ubah Budget" else "Atur Budget")
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${formatRupiah(state.safeDailyAllowance)} / hari",
              style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
              ),
              color = statusColor,
            )
            if (hasBudget) {
              Surface(
                shape = CircleShape,
                color = statusColor.copy(alpha = 0.14f),
              ) {
                Text(
                  text = when {
                    isOver -> "Melebihi Batas"
                    isNear -> "Hampir Habis"
                    else -> "Budget Aman"
                  },
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = statusColor,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }

          if (hasBudget) {
            LinearProgressIndicator(
              progress = { state.budgetUsageFraction.coerceIn(0f, 1f) },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
              color = statusColor,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text(
              text = "Terpakai ${formatRupiah(state.monthlyExpense)} dari limit ${formatRupiah(state.totalBudgetLimit)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Open Split Bills / Debts Banner (if any)
    if (state.openDebtsCount > 0) {
      item {
        Card(
          onClick = onNavigateToDebts,
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          ),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Patungan & Utang Aktif (${state.openDebtsCount})",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "Piutang: ${formatRupiah(state.totalPiutangOpen)} • Utang: ${formatRupiah(state.totalUtangOpen)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
            TextButton(onClick = onNavigateToDebts) {
              Text("Lihat")
            }
          }
        }
      }
    }

    // Quick DANA Connection Card
    item {
      val danaBalance = state.danaWallet?.balance ?: 0L
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                shape = CircleShape,
                color = DanaBlue,
                modifier = Modifier.size(40.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Sambungan Dompet DANA",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                  text = if (isDanaAppInstalled) "Aplikasi DANA siap dibuka" else "Lacak saldo & pintasan DANA",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                )
              }
            }
            Text(
              text = formatRupiah(danaBalance),
              style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
              ),
              color = DanaBlue,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onOpenDanaClick,
              colors = ButtonDefaults.buttonColors(containerColor = DanaBlue, contentColor = Color.White),
              modifier = Modifier
                .weight(1f)
                .testTag("home_open_dana_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Launch,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Buka DANA", maxLines = 1)
            }
            FilledTonalButton(
              onClick = onQuickTopUpDanaClick,
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Top Up", maxLines = 1)
            }
            FilledTonalButton(
              onClick = onQuickDanaExpenseClick,
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Pakai", maxLines = 1)
            }
          }
        }
      }
    }

    // Nearest Kos Bill / Reminder Highlight
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Tagihan & Pengingat", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onNavigateToReminders) {
              Text("Kelola")
            }
          }

          if (nearestBill != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = nearestBill.title,
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "${formatRupiah(nearestBill.amount)} • Jatuh tempo tgl ${nearestBill.dayOfMonth}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              FilledTonalButton(onClick = { onMarkBillPaidClick(nearestBill) }) {
                Text("Bayar")
              }
            }
          } else {
            Text(
              text = if (state.kosBills.isEmpty())
                "Belum ada tagihan kos bulanan. Tambahkan jadwal sewa kos atau listrik di menu Reminder."
              else
                "Mantap! Semua tagihan kos bulan ini sudah lunas.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Top Savings Goal Preview
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
          .fillMaxWidth()
          .animateContentSize(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Savings,
                contentDescription = null,
                tint = IncomeGreen,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Tabungan Anak Kos", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onNavigateToSavings) {
              Text("Semua")
            }
          }

          if (state.savingsGoals.isNotEmpty()) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Target Terkumpul Tabungan",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "${formatRupiah(state.totalSaved)} / ${formatRupiah(state.totalSavingsTarget)}",
                    style = MaterialTheme.typography.titleSmall.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontWeight = FontWeight.Bold,
                    ),
                    color = IncomeGreen,
                  )
                  val nearestDateMs = state.nearestSavingsDeadlineGoal?.targetDateEpochMs
                  if (nearestDateMs != null) {
                    Text(
                      text = "Target terdekat: ${formatTargetDate(nearestDateMs)} (${formatSavingsDeadlineBadge(nearestDateMs, false)})",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                Text(
                  text = "${(state.overallSavingsProgress * 100).toInt()}%",
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          if (topGoal != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(topGoal.title, style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "${formatRupiah(topGoal.currentAmount)} / ${formatRupiah(topGoal.targetAmount)}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val topDateMs = topGoal.targetDateEpochMs
                if (topDateMs != null) {
                  Text(
                    text = "Target: ${formatTargetDate(topDateMs)} • ${formatSavingsDeadlineBadge(topDateMs, topGoal.completed)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              FilledTonalButton(onClick = { onDepositSavingsClick(topGoal) }) {
                Text("Setor")
              }
            }
            LinearProgressIndicator(
              progress = { topGoal.progressFraction },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
              color = IncomeGreen,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
          } else {
            Text(
              text = "Belum ada target tabungan. Mulai sisihkan uang jajan untuk dana darurat atau pulang kampung!",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Recent Transactions Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Transaksi Terbaru", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = onNavigateToTransactions) {
          Text("Lihat Semua")
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    if (state.transactions.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = "Belum ada catatan transaksi",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = "Tekan tombol + Catat di pojok bawah untuk mencatat uang masuk atau jajan hari ini.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(state.transactions.take(5), key = { it.id }) { tx ->
        TransactionRowCard(tx = tx, onClick = onNavigateToTransactions)
      }
    }
  }
}

@Composable
private fun HeroStatChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color.White.copy(alpha = 0.16f),
    shape = MaterialTheme.shapes.medium,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.85f),
          maxLines = 1,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun TransactionRowCard(
  tx: TransactionRecord,
  onClick: (() -> Unit)? = null,
  trailingContent: (@Composable () -> Unit)? = null,
) {
  val isDana = tx.sourceWallet == WalletType.DANA || tx.destinationWallet == WalletType.DANA
  val amountColor = when (tx.txType) {
    TxType.INCOME -> IncomeGreen
    TxType.EXPENSE -> ExpenseRed
    TxType.TRANSFER -> DanaBlue
  }
  val prefix = when (tx.txType) {
    TxType.INCOME -> "+"
    TxType.EXPENSE -> "-"
    TxType.TRANSFER -> ""
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = CircleShape,
        color = if (isDana) DanaBlue.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = categoryIcon(tx.category, tx.txType),
            contentDescription = null,
            tint = if (isDana) DanaBlue else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = tx.note?.takeIf { it.isNotBlank() } ?: tx.category,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val walletText = if (tx.txType == TxType.TRANSFER && tx.destinationWallet != null) {
          "${tx.sourceWallet.defaultLabel.substringBefore(" ")} → ${tx.destinationWallet!!.defaultLabel.substringBefore(" ")}"
        } else {
          "${tx.category} • ${tx.sourceWallet.defaultLabel}"
        }
        Text(
          text = "$walletText • ${formatShortDate(tx.occurredAtEpochMs)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Text(
        text = "$prefix${formatRupiah(tx.amount)}",
        style = MaterialTheme.typography.labelLarge.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
        ),
        color = amountColor,
      )

      if (trailingContent != null) {
        Spacer(modifier = Modifier.width(4.dp))
        trailingContent()
      }
    }
  }
}
