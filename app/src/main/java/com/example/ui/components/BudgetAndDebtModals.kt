package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BudgetRecord
import com.example.data.model.DebtKind
import com.example.data.model.DebtRecord
import com.example.data.model.WalletType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetBudgetDialog(
  existingBudgets: List<BudgetRecord>,
  initialCategory: String = BudgetRecord.BUDGET_TOTAL_KEY,
  onDismiss: () -> Unit,
  onSave: (category: String, limitAmount: Long) -> Unit,
) {
  val categories = remember { listOf(BudgetRecord.BUDGET_TOTAL_KEY) + ExpenseCategories }
  var selectedCategory by remember { mutableStateOf(initialCategory) }
  var amountInput by remember {
    mutableStateOf(
      existingBudgets.firstOrNull { it.category == initialCategory }?.limitAmount?.toString() ?: ""
    )
  }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Atur Batas Budget Bulanan") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Pilih Pos Anggaran", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          categories.forEach { cat ->
            val label = if (cat == BudgetRecord.BUDGET_TOTAL_KEY) "Total Bulanan" else cat
            FilterChip(
              selected = selectedCategory == cat,
              onClick = {
                selectedCategory = cat
                amountInput = existingBudgets.firstOrNull { it.category == cat }?.limitAmount?.toString() ?: ""
                errorMsg = null
              },
              label = { Text(label) },
            )
          }
        }
        OutlinedTextField(
          value = amountInput,
          onValueChange = { raw ->
            amountInput = raw.filter { it.isDigit() }.take(10)
            errorMsg = null
          },
          label = { Text("Batas Maksimal per Bulan (Rp)") },
          placeholder = { Text("Contoh: 1500000") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("budget_amount_input"),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(300_000L to "300rb", 500_000L to "500rb", 1_000_000L to "1jt", 1_500_000L to "1,5jt")
            .forEach { (preset, label) ->
              SuggestionChip(
                onClick = {
                  amountInput = preset.toString()
                  errorMsg = null
                },
                label = { Text(label) },
              )
            }
        }
        if (errorMsg != null) {
          Text(
            text = errorMsg ?: "",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = amountInput.toLongOrNull() ?: 0L
          if (parsed <= 0L) {
            errorMsg = "Batas budget harus lebih dari Rp 0."
            return@Button
          }
          onSave(selectedCategory, parsed)
          onDismiss()
        },
        modifier = Modifier.testTag("save_budget_button"),
      ) {
        Text("Simpan Budget")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateDebtDialog(
  onDismiss: () -> Unit,
  onSave: (
    kind: DebtKind,
    personName: String,
    title: String,
    amount: Long,
    walletType: WalletType,
    dueDateEpochMs: Long?,
  ) -> Unit,
) {
  var kind by remember { mutableStateOf(DebtKind.PIUTANG) }
  var personName by remember { mutableStateOf("") }
  var title by remember { mutableStateOf("") }
  var amountInput by remember { mutableStateOf("") }
  var walletType by remember { mutableStateOf(WalletType.DANA) }
  var dueDateMs by remember { mutableStateOf<Long?>(null) }
  var showDueDatePicker by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Catat Patungan / Utang") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          DebtKind.entries.forEachIndexed { idx, item ->
            SegmentedButton(
              selected = kind == item,
              onClick = { kind = item },
              shape = SegmentedButtonDefaults.itemShape(idx, DebtKind.entries.size),
            ) {
              Text(
                text = if (item == DebtKind.PIUTANG) "Piutang" else "Utang",
                maxLines = 1,
              )
            }
          }
        }
        Text(
          text = if (kind == DebtKind.PIUTANG) {
            "Teman berutang atau patungan ke kamu (uang akan kamu terima)."
          } else {
            "Kamu pinjam atau dititipi bayar dulu oleh teman."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = personName,
          onValueChange = {
            personName = it.take(60)
            errorMsg = null
          },
          label = { Text("Nama Teman Kos") },
          placeholder = { Text("Contoh: Budi Kamar 4") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Patungan Galon", "Patungan Token", "Talangi DANA", "Patungan Wi-Fi").forEach { preset ->
            SuggestionChip(
              onClick = {
                title = preset
                errorMsg = null
              },
              label = { Text(preset) },
            )
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it.take(80)
            errorMsg = null
          },
          label = { Text("Keperluan") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = amountInput,
          onValueChange = { raw ->
            amountInput = raw.filter { it.isDigit() }.take(9)
            errorMsg = null
          },
          label = { Text("Nominal (Rp)") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Dompet Terkait", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          WalletType.entries.forEach { w ->
            FilterChip(
              selected = walletType == w,
              onClick = { walletType = w },
              label = { Text(w.defaultLabel.substringBefore(" ")) },
            )
          }
        }
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = dueDateMs?.let { "Jatuh tempo: ${formatTargetDate(it)}" } ?: "Jatuh tempo (opsional)",
                style = MaterialTheme.typography.bodySmall,
              )
            }
            if (dueDateMs != null) {
              IconButton(
                onClick = { dueDateMs = null },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Hapus tanggal", modifier = Modifier.size(16.dp))
              }
            }
            OutlinedButton(onClick = { showDueDatePicker = true }) {
              Text(if (dueDateMs == null) "Pilih" else "Ubah")
            }
          }
        }
        if (errorMsg != null) {
          Text(
            text = errorMsg ?: "",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cleanPerson = personName.trim()
          val cleanTitle = title.trim()
          val parsed = amountInput.toLongOrNull() ?: 0L
          if (cleanPerson.isEmpty()) {
            errorMsg = "Nama teman wajib diisi."
            return@Button
          }
          if (cleanTitle.isEmpty()) {
            errorMsg = "Keperluan wajib diisi."
            return@Button
          }
          if (parsed <= 0L) {
            errorMsg = "Nominal harus lebih dari Rp 0."
            return@Button
          }
          onSave(kind, cleanPerson, cleanTitle, parsed, walletType, dueDateMs)
          onDismiss()
        },
        modifier = Modifier.testTag("save_debt_button"),
      ) {
        Text("Simpan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )

  if (showDueDatePicker) {
    GenericDatePickerDialog(
      initialDateMs = dueDateMs ?: System.currentTimeMillis(),
      onDismiss = { showDueDatePicker = false },
      onConfirmDate = { picked ->
        dueDateMs = picked
        showDueDatePicker = false
      },
    )
  }
}

@Composable
fun SettleDebtDialog(
  debt: DebtRecord,
  onDismiss: () -> Unit,
  onConfirm: (affectWalletAndTx: Boolean) -> Unit,
) {
  var affectWallet by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Tandai Lunas?") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (debt.debtKind == DebtKind.PIUTANG) {
            "${debt.personName} melunasi '${debt.title}' sebesar ${formatRupiah(debt.amount)}?"
          } else {
            "Kamu sudah membayar '${debt.title}' ke ${debt.personName} sebesar ${formatRupiah(debt.amount)}?"
          },
          style = MaterialTheme.typography.bodyMedium,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Checkbox(
            checked = affectWallet,
            onCheckedChange = { affectWallet = it },
          )
          Text(
            text = if (debt.debtKind == DebtKind.PIUTANG) {
              "Tambahkan ke saldo ${debt.walletType.defaultLabel} & catat pemasukan"
            } else {
              "Potong saldo ${debt.walletType.defaultLabel} & catat pengeluaran"
            },
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(affectWallet)
          onDismiss()
        },
        modifier = Modifier.testTag("confirm_settle_debt_button"),
      ) {
        Text("Tandai Lunas")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}
