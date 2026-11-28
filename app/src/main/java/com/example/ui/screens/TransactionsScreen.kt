package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BudgetRecord
import com.example.data.model.TransactionRecord
import com.example.data.model.TxType
import com.example.data.model.WalletType
import com.example.export.ReportFormat
import com.example.ui.components.ExpenseDonutChartCard
import com.example.ui.components.MonthlyCashflowBarChartCard
import com.example.ui.components.currentYearMonth
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatShortDate
import com.example.ui.components.formatYearMonthLabel
import com.example.ui.components.matchesYearMonth
import com.example.ui.components.shiftYearMonth
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.KosKuDashboardState

private enum class TransactionsSubTab(val label: String) {
  HISTORY("Riwayat"),
  ANALYTICS_BUDGET("Grafik & Budget"),
}

@Composable
fun TransactionsScreen(
  state: KosKuDashboardState,
  selectedYearMonth: Pair<Int, Int>?,
  selectedWalletFilter: WalletType?,
  selectedCategoryFilter: String?,
  searchQuery: String,
  onSelectYearMonth: (Pair<Int, Int>?) -> Unit,
  onSelectWalletFilter: (WalletType?) -> Unit,
  onSelectCategoryFilter: (String?) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onEditTransactionClick: (TransactionRecord) -> Unit,
  onDeleteTransaction: (TransactionRecord) -> Unit,
  onOpenBudgetDialog: (initialCategory: String) -> Unit,
  onDeleteBudget: (BudgetRecord) -> Unit,
  onExportReport: (format: ReportFormat, periodLabel: String, filteredTxs: List<TransactionRecord>, income: Long, expense: Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var subTab by remember { mutableStateOf(TransactionsSubTab.HISTORY) }
  var txToDelete by remember { mutableStateOf<TransactionRecord?>(null) }
  var showExportMenu by remember { mutableStateOf(false) }

  val periodTransactions = remember(state.transactions, selectedYearMonth) {
    if (selectedYearMonth == null) state.transactions
    else state.transactions.filter {
      matchesYearMonth(it.occurredAtEpochMs, selectedYearMonth.first, selectedYearMonth.second)
    }
  }

  val periodIncome = remember(periodTransactions) {
    periodTransactions.filter { it.txType == TxType.INCOME }.sumOf { it.amount }
  }
  val periodExpense = remember(periodTransactions) {
    periodTransactions.filter { it.txType == TxType.EXPENSE }.sumOf { it.amount }
  }
  val periodLabel = remember(selectedYearMonth) {
    selectedYearMonth?.let { formatYearMonthLabel(it.first, it.second) } ?: "Semua Bulan"
  }

  val availableCategories = remember(periodTransactions) {
    periodTransactions.map { it.category }.distinct().sorted()
  }

  val filteredTransactions = remember(
    periodTransactions,
    selectedWalletFilter,
    selectedCategoryFilter,
    searchQuery,
  ) {
    val q = searchQuery.trim().lowercase()
    periodTransactions.filter { tx ->
      val matchesWallet = selectedWalletFilter == null ||
        tx.sourceWallet == selectedWalletFilter ||
        tx.destinationWallet == selectedWalletFilter
      val matchesCategory = selectedCategoryFilter == null || tx.category == selectedCategoryFilter
      val matchesQuery = q.isEmpty() ||
        tx.category.lowercase().contains(q) ||
        (tx.note?.lowercase()?.contains(q) == true)
      matchesWallet && matchesCategory && matchesQuery
    }
  }

  val groupedTransactions = remember(filteredTransactions) {
    filteredTransactions.groupBy { formatShortDate(it.occurredAtEpochMs) }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Catatan & Analisis",
          style = MaterialTheme.typography.headlineSmall,
        )
        Box {
          FilledTonalButton(
            onClick = { showExportMenu = true },
            modifier = Modifier.testTag("export_report_button"),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Ekspor")
          }
          DropdownMenu(
            expanded = showExportMenu,
            onDismissRequest = { showExportMenu = false },
          ) {
            DropdownMenuItem(
              text = { Text("Bagikan Laporan PDF") },
              onClick = {
                showExportMenu = false
                onExportReport(ReportFormat.PDF, periodLabel, periodTransactions, periodIncome, periodExpense)
              },
            )
            DropdownMenuItem(
              text = { Text("Bagikan Tabel CSV (Excel)") },
              onClick = {
                showExportMenu = false
                onExportReport(ReportFormat.CSV, periodLabel, periodTransactions, periodIncome, periodExpense)
              },
            )
          }
        }
      }
    }

    // Month Selector Card
    item {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              val base = selectedYearMonth ?: currentYearMonth()
              onSelectYearMonth(shiftYearMonth(base.first, base.second, -1))
            },
          ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = periodLabel,
              style = MaterialTheme.typography.titleMedium,
            )
            FilterChip(
              selected = selectedYearMonth == null,
              onClick = {
                if (selectedYearMonth == null) {
                  onSelectYearMonth(currentYearMonth())
                } else {
                  onSelectYearMonth(null)
                }
              },
              label = { Text(if (selectedYearMonth == null) "Semua" else "Per Bulan") },
            )
          }

          IconButton(
            onClick = {
              val base = selectedYearMonth ?: currentYearMonth()
              onSelectYearMonth(shiftYearMonth(base.first, base.second, +1))
            },
          ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
          }
        }
      }
    }

    // Sub-tab switcher: Riwayat vs Grafik & Budget
    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TransactionsSubTab.entries.forEachIndexed { idx, tab ->
          SegmentedButton(
            selected = subTab == tab,
            onClick = { subTab = tab },
            shape = SegmentedButtonDefaults.itemShape(idx, TransactionsSubTab.entries.size),
            modifier = Modifier.testTag("tx_subtab_${tab.name}"),
          ) {
            Text(tab.label, maxLines = 1)
          }
        }
      }
    }

    // Period Cashflow Summary
    item {
      val net = periodIncome - periodExpense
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
          Text(
            text = "Arus Kas $periodLabel",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text("Pemasukan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = formatRupiah(periodIncome),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = IncomeGreen,
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Pengeluaran", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = formatRupiah(periodExpense),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = ExpenseRed,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("Selisih", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = formatRupiah(net),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = if (net >= 0) MaterialTheme.colorScheme.primary else ExpenseRed,
              )
            }
          }
        }
      }
    }

    if (subTab == TransactionsSubTab.ANALYTICS_BUDGET) {
      item {
        ExpenseDonutChartCard(
          periodLabel = periodLabel,
          transactions = periodTransactions,
        )
      }

      item {
        MonthlyCashflowBarChartCard(
          allTransactions = state.transactions,
          anchorYearMonth = selectedYearMonth ?: currentYearMonth(),
        )
      }

      item {
        BudgetManagementSection(
          state = state,
          onOpenBudgetDialog = onOpenBudgetDialog,
          onDeleteBudget = onDeleteBudget,
        )
      }
    } else {
      // Search + Wallet Filter + Category Filter
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Cari catatan atau kategori...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari") },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                }
              }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("tx_search_input"),
          )

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = selectedWalletFilter == null,
                onClick = { onSelectWalletFilter(null) },
                label = { Text("Semua Dompet") },
              )
            }
            items(WalletType.entries) { wallet ->
              FilterChip(
                selected = selectedWalletFilter == wallet,
                onClick = {
                  onSelectWalletFilter(if (selectedWalletFilter == wallet) null else wallet)
                },
                label = { Text(wallet.defaultLabel) },
              )
            }
          }

          if (availableCategories.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                FilterChip(
                  selected = selectedCategoryFilter == null,
                  onClick = { onSelectCategoryFilter(null) },
                  label = { Text("Semua Kategori") },
                )
              }
              items(availableCategories) { cat ->
                FilterChip(
                  selected = selectedCategoryFilter == cat,
                  onClick = {
                    onSelectCategoryFilter(if (selectedCategoryFilter == cat) null else cat)
                  },
                  label = { Text(cat) },
                )
              }
            }
          }
        }
      }

      if (filteredTransactions.isEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
              )
              Text(
                text = if (state.transactions.isEmpty()) "Belum ada catatan keuangan" else "Catatan tidak ditemukan",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = if (state.transactions.isEmpty())
                  "Mulai catat uang masuk atau pengeluaran harian kos dengan tombol + Catat."
                else
                  "Coba ubah filter bulan, dompet, kategori, atau kata kunci.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        groupedTransactions.forEach { (dateLabel, txs) ->
          item(key = "header_$dateLabel") {
            Text(
              text = dateLabel,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 6.dp),
            )
          }
          items(txs, key = { it.id }) { tx ->
            TransactionRowCard(
              tx = tx,
              onClick = { onEditTransactionClick(tx) },
              trailingContent = {
                Row {
                  IconButton(
                    onClick = { onEditTransactionClick(tx) },
                    modifier = Modifier.testTag("edit_tx_${tx.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Edit,
                      contentDescription = "Edit transaksi",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  IconButton(
                    onClick = { txToDelete = tx },
                    modifier = Modifier.testTag("delete_tx_${tx.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "Hapus transaksi",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              },
            )
          }
        }
      }
    }
  }

  val pendingDelete = txToDelete
  if (pendingDelete != null) {
    AlertDialog(
      onDismissRequest = { txToDelete = null },
      title = { Text("Hapus Catatan?") },
      text = {
        Text(
          "Menghapus catatan '${pendingDelete.note ?: pendingDelete.category}' sebesar ${formatRupiah(pendingDelete.amount)} akan otomatis menyesuaikan kembali saldo dompet terkait."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteTransaction(pendingDelete)
            txToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Hapus")
        }
      },
      dismissButton = {
        TextButton(onClick = { txToDelete = null }) { Text("Batal") }
      },
    )
  }
}

@Composable
private fun BudgetManagementSection(
  state: KosKuDashboardState,
  onOpenBudgetDialog: (initialCategory: String) -> Unit,
  onDeleteBudget: (BudgetRecord) -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
        Column(modifier = Modifier.weight(1f)) {
          Text("Limit Budget Bulanan", style = MaterialTheme.typography.titleMedium)
          Text(
            text = "Jatah aman harian: ${formatRupiah(state.safeDailyAllowance)}/hari (sisa ${state.remainingDaysInMonth} hari)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        FilledTonalButton(
          onClick = { onOpenBudgetDialog(BudgetRecord.BUDGET_TOTAL_KEY) },
          modifier = Modifier.testTag("manage_budget_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Atur")
        }
      }

      if (state.budgets.isEmpty()) {
        Text(
          text = "Belum ada batas budget. Atur limit pengeluaran total bulanan atau per kategori (mis. Makan, Kuota) untuk mendapat peringatan otomatis.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        state.budgets.forEach { budget ->
          val spent = if (budget.isTotalMonthlyBudget) {
            state.monthlyExpense
          } else {
            state.currentMonthTransactions
              .filter { it.txType == TxType.EXPENSE && it.category == budget.category }
              .sumOf { it.amount }
          }
          val ratio = if (budget.limitAmount <= 0L) 0f
          else (spent.toFloat() / budget.limitAmount.toFloat()).coerceIn(0f, 1f)
          val animatedRatio by animateFloatAsState(
            targetValue = ratio,
            animationSpec = spring(),
            label = "budget_ratio_${budget.id}",
          )
          val isOver = spent > budget.limitAmount
          val isNearLimit = !isOver && ratio >= 0.8f
          val barColor = when {
            isOver -> ExpenseRed
            isNearLimit -> WarningAmber
            else -> IncomeGreen
          }
          val label = if (budget.isTotalMonthlyBudget) "Total Pengeluaran Bulanan" else budget.category

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "${formatRupiah(spent)} / ${formatRupiah(budget.limitAmount)}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                  color = barColor,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onOpenBudgetDialog(budget.category) }) {
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit budget",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                IconButton(onClick = { onDeleteBudget(budget) }) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus budget",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            LinearProgressIndicator(
              progress = { animatedRatio },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
              color = barColor,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text(
              text = when {
                isOver -> "Melebihi batas ${formatRupiah(spent - budget.limitAmount)}!"
                isNearLimit -> "Hampir habis (${(ratio * 100).toInt()}%), sisa ${formatRupiah(budget.limitAmount - spent)}."
                else -> "Aman (${(ratio * 100).toInt()}%), sisa ${formatRupiah(budget.limitAmount - spent)}."
              },
              style = MaterialTheme.typography.labelSmall,
              color = barColor,
            )
          }
        }
      }
    }
  }
}
