package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DebtKind
import com.example.data.model.DebtRecord
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatTargetDate
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.KosKuDashboardState

private enum class DebtFilter(val label: String) {
  OPEN("Belum Lunas"),
  SETTLED("Sudah Lunas"),
  ALL("Semua"),
}

@Composable
fun SplitAndDebtsScreen(
  state: KosKuDashboardState,
  onCreateDebtClick: () -> Unit,
  onSettleDebtClick: (DebtRecord) -> Unit,
  onShareReminderClick: (DebtRecord) -> Unit,
  onDeleteDebt: (DebtRecord) -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeFilter by remember { mutableStateOf(DebtFilter.OPEN) }
  var debtToDelete by remember { mutableStateOf<DebtRecord?>(null) }

  val filteredDebts = remember(state.debts, activeFilter) {
    when (activeFilter) {
      DebtFilter.OPEN -> state.debts.filter { !it.settled }
      DebtFilter.SETTLED -> state.debts.filter { it.settled }
      DebtFilter.ALL -> state.debts
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Patungan & Utang Kos",
            style = MaterialTheme.typography.headlineSmall,
          )
          Text(
            text = "Catat pinjaman teman & patungan kos agar tidak lupa",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        FilledTonalButton(
          onClick = onCreateDebtClick,
          modifier = Modifier.testTag("add_debt_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Catat")
        }
      }
    }

    // Piutang vs Utang Summary Card
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = IncomeGreen.copy(alpha = 0.12f)),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.weight(1f),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = null,
                tint = IncomeGreen,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Piutang Teman",
                style = MaterialTheme.typography.labelMedium,
                color = IncomeGreen,
              )
            }
            Text(
              text = formatRupiah(state.totalPiutangOpen),
              style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
              ),
              color = IncomeGreen,
            )
            Text(
              text = "Akan masuk ke kamu",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = ExpenseRed.copy(alpha = 0.1f)),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.weight(1f),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = null,
                tint = ExpenseRed,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Utang Saya",
                style = MaterialTheme.typography.labelMedium,
                color = ExpenseRed,
              )
            }
            Text(
              text = formatRupiah(state.totalUtangOpen),
              style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
              ),
              color = ExpenseRed,
            )
            Text(
              text = "Harus dibayarkan",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Filter chips
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DebtFilter.entries.forEach { filter ->
          FilterChip(
            selected = activeFilter == filter,
            onClick = { activeFilter = filter },
            label = { Text(filter.label) },
          )
        }
      }
    }

    if (filteredDebts.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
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
              imageVector = Icons.Rounded.Group,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(40.dp),
            )
            Text(
              text = if (state.debts.isEmpty()) "Belum ada catatan patungan/utang" else "Tidak ada daftar di filter ini",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = "Catat patungan galon, listrik kos, atau teman yang pinjam saldo DANA di sini.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(filteredDebts, key = { it.id }) { debt ->
        val isPiutang = debt.debtKind == DebtKind.PIUTANG
        val accent = if (debt.settled) IncomeGreen else if (isPiutang) IncomeGreen else ExpenseRed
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
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(42.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = if (debt.settled) Icons.Rounded.CheckCircle
                    else if (isPiutang) Icons.Rounded.ArrowDownward
                    else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = accent,
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${debt.personName} • ${debt.title}",
                  style = MaterialTheme.typography.titleSmall,
                )
                val dueInfo = debt.dueDateEpochMs?.let { " • Tempo ${formatTargetDate(it)}" } ?: ""
                Text(
                  text = "${if (isPiutang) "Piutang" else "Utang"} • ${debt.walletType.defaultLabel}$dueInfo",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = formatRupiah(debt.amount),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = accent,
              )
              IconButton(onClick = { debtToDelete = debt }) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Hapus catatan",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            if (debt.settled) {
              Surface(
                shape = CircleShape,
                color = IncomeGreen.copy(alpha = 0.14f),
              ) {
                Text(
                  text = debt.settledAtEpochMs?.let { "Lunas pada ${formatTargetDate(it)}" } ?: "Sudah Lunas",
                  style = MaterialTheme.typography.labelSmall,
                  color = IncomeGreen,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (isPiutang) {
                  OutlinedButton(
                    onClick = { onShareReminderClick(debt) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ingatkan", maxLines = 1)
                  }
                }
                Button(
                  onClick = { onSettleDebtClick(debt) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("settle_debt_${debt.id}"),
                ) {
                  Text("Tandai Lunas", maxLines = 1)
                }
              }
            }
          }
        }
      }
    }
  }

  val pendingDelete = debtToDelete
  if (pendingDelete != null) {
    AlertDialog(
      onDismissRequest = { debtToDelete = null },
      title = { Text("Hapus Catatan?") },
      text = {
        Text("Catatan '${pendingDelete.title}' bersama ${pendingDelete.personName} akan dihapus.")
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteDebt(pendingDelete)
            debtToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Hapus")
        }
      },
      dismissButton = {
        TextButton(onClick = { debtToDelete = null }) { Text("Batal") }
      },
    )
  }
}
