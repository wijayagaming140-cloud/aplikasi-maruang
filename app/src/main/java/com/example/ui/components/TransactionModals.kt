package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ReminderItemRecord
import com.example.data.model.ReminderKind
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.SavingsIconKey
import com.example.data.model.TransactionRecord
import com.example.data.model.TxType
import com.example.data.model.WalletRecord
import com.example.data.model.WalletType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionSheet(
  editingTransaction: TransactionRecord? = null,
  initialTxType: TxType = TxType.EXPENSE,
  initialSourceWallet: WalletType = WalletType.CASH,
  initialTargetWallet: WalletType? = WalletType.DANA,
  onDismiss: () -> Unit,
  onSave: (
    txType: TxType,
    amount: Long,
    wallet: WalletType,
    targetWallet: WalletType?,
    category: String,
    note: String?,
    occurredAtEpochMs: Long,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val startType = editingTransaction?.txType ?: initialTxType
  val startSource = editingTransaction?.sourceWallet ?: initialSourceWallet
  val startTarget = editingTransaction?.destinationWallet ?: initialTargetWallet
  var txType by remember(editingTransaction) { mutableStateOf(startType) }
  var amountInput by remember(editingTransaction) {
    mutableStateOf(editingTransaction?.amount?.toString() ?: "")
  }
  var selectedWallet by remember(editingTransaction) { mutableStateOf(startSource) }
  var targetWallet by remember(editingTransaction) {
    mutableStateOf(
      if (startTarget != null && startTarget != startSource) startTarget
      else WalletType.entries.first { it != startSource }
    )
  }
  var category by remember(editingTransaction) {
    mutableStateOf(
      editingTransaction?.category ?: when (startType) {
        TxType.INCOME -> IncomeCategories.first()
        TxType.EXPENSE -> ExpenseCategories.first()
        TxType.TRANSFER -> "Top Up DANA"
      }
    )
  }
  var note by remember(editingTransaction) { mutableStateOf(editingTransaction?.note ?: "") }
  var occurredAtMs by remember(editingTransaction) {
    mutableStateOf(editingTransaction?.occurredAtEpochMs ?: System.currentTimeMillis())
  }
  var showTxDatePicker by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (editingTransaction != null) "Edit Catatan Keuangan" else "Catat Keuangan",
        style = MaterialTheme.typography.headlineSmall,
      )

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TxType.entries.forEachIndexed { index, type ->
          SegmentedButton(
            selected = txType == type,
            onClick = {
              txType = type
              category = when (type) {
                TxType.EXPENSE -> ExpenseCategories.first()
                TxType.INCOME -> IncomeCategories.first()
                TxType.TRANSFER -> if (targetWallet == WalletType.DANA) "Top Up DANA" else "Pindah Saldo"
              }
              if (type == TxType.TRANSFER && targetWallet == selectedWallet) {
                targetWallet = WalletType.entries.first { it != selectedWallet }
              }
            },
            shape = SegmentedButtonDefaults.itemShape(index = index, count = TxType.entries.size),
          ) {
            Text(text = type.label, maxLines = 1)
          }
        }
      }

      OutlinedTextField(
        value = amountInput,
        onValueChange = { raw ->
          amountInput = raw.filter { it.isDigit() }.take(10)
          errorMsg = null
        },
        label = { Text("Nominal (Rp)") },
        placeholder = { Text("Contoh: 25000") },
        prefix = { Text("Rp ") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tx_amount_input"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf(10_000L to "10rb", 20_000L to "20rb", 50_000L to "50rb", 100_000L to "100rb", 250_000L to "250rb")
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

      Text(
        text = if (txType == TxType.TRANSFER) "Dari Dompet" else "Pilih Dompet",
        style = MaterialTheme.typography.titleSmall,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WalletType.entries.forEach { wallet ->
          FilterChip(
            selected = selectedWallet == wallet,
            onClick = {
              selectedWallet = wallet
              if (txType == TxType.TRANSFER && targetWallet == wallet) {
                targetWallet = WalletType.entries.first { it != wallet }
              }
            },
            label = { Text(wallet.defaultLabel.substringBefore(" ")) },
            leadingIcon = {
              Icon(
                imageVector = walletIcon(wallet),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.weight(1f),
          )
        }
      }

      if (txType == TxType.TRANSFER) {
        Text(
          text = "Ke Dompet Tujuan",
          style = MaterialTheme.typography.titleSmall,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          WalletType.entries.filter { it != selectedWallet }.forEach { dest ->
            FilterChip(
              selected = targetWallet == dest,
              onClick = {
                targetWallet = dest
                category = if (dest == WalletType.DANA) "Top Up DANA" else "Pindah Saldo"
              },
              label = { Text(dest.defaultLabel) },
              leadingIcon = {
                Icon(
                  imageVector = walletIcon(dest),
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              modifier = Modifier.weight(1f),
            )
          }
        }
      } else {
        Text(
          text = "Kategori",
          style = MaterialTheme.typography.titleSmall,
        )
        val categories = if (txType == TxType.INCOME) IncomeCategories else ExpenseCategories
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          categories.forEach { item ->
            FilterChip(
              selected = category == item,
              onClick = { category = item },
              label = { Text(item) },
            )
          }
        }
      }

      OutlinedTextField(
        value = note,
        onValueChange = { note = it.take(200) },
        label = { Text("Catatan (opsional)") },
        placeholder = { Text("Contoh: Nasi goreng depan kos") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tx_note_input"),
      )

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
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.CalendarMonth,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "Tanggal Transaksi",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = formatTargetDate(occurredAtMs),
                style = MaterialTheme.typography.titleSmall,
              )
            }
          }
          OutlinedButton(onClick = { showTxDatePicker = true }) {
            Text("Ubah")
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

      Button(
        onClick = {
          val parsed = amountInput.toLongOrNull()
          if (parsed == null || parsed <= 0L) {
            errorMsg = "Masukkan nominal lebih dari Rp 0."
            return@Button
          }
          onSave(
            txType,
            parsed,
            selectedWallet,
            if (txType == TxType.TRANSFER) targetWallet else null,
            category,
            note.trim().takeIf { it.isNotEmpty() },
            occurredAtMs,
          )
          onDismiss()
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("save_transaction_button"),
      ) {
        Text(
          text = if (editingTransaction != null) "Simpan Perubahan" else "Simpan Catatan",
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }
  }

  if (showTxDatePicker) {
    GenericDatePickerDialog(
      initialDateMs = occurredAtMs,
      onDismiss = { showTxDatePicker = false },
      onConfirmDate = { pickedLocalNoon ->
        occurredAtMs = pickedLocalNoon
        showTxDatePicker = false
      },
    )
  }
}

@Composable
fun EditDanaWalletDialog(
  danaWallet: WalletRecord?,
  onDismiss: () -> Unit,
  onSave: (balance: Long, phone: String, link: String) -> Unit,
) {
  var balanceInput by remember { mutableStateOf((danaWallet?.balance ?: 0L).toString()) }
  var phoneInput by remember { mutableStateOf(danaWallet?.accountNumber ?: "") }
  var linkInput by remember { mutableStateOf(danaWallet?.danaLink ?: "") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Atur Dompet DANA") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Sesuaikan saldo DANA agar sama dengan saldo di aplikasi DANA milikmu, dan simpan nomor/link DANA untuk memudahkan patungan kos.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = balanceInput,
          onValueChange = { raw ->
            balanceInput = raw.filter { it.isDigit() || it == '-' }.take(11)
            errorMsg = null
          },
          label = { Text("Saldo DANA Saat Ini (Rp)") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = phoneInput,
          onValueChange = { phoneInput = it.take(40) },
          label = { Text("Nomor HP Akun DANA (opsional)") },
          placeholder = { Text("0812xxxxxxxx") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = linkInput,
          onValueChange = { linkInput = it.take(200) },
          label = { Text("Link Minta / QR DANA (opsional)") },
          placeholder = { Text("https://link.dana.id/...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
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
          val parsed = balanceInput.toLongOrNull()
          if (parsed == null) {
            errorMsg = "Nominal saldo tidak valid."
            return@Button
          }
          onSave(parsed, phoneInput.trim(), linkInput.trim())
          onDismiss()
        },
        modifier = Modifier.testTag("save_dana_info_button"),
      ) {
        Text("Simpan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

@Composable
fun EditWalletBalanceDialog(
  wallet: WalletRecord,
  onDismiss: () -> Unit,
  onSave: (balance: Long) -> Unit,
) {
  var balanceInput by remember { mutableStateOf(wallet.balance.toString()) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Sesuaikan Saldo ${wallet.name}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = balanceInput,
          onValueChange = { raw ->
            balanceInput = raw.filter { it.isDigit() || it == '-' }.take(11)
            errorMsg = null
          },
          label = { Text("Saldo Aktual (Rp)") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorMsg != null) {
          Text(text = errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = balanceInput.toLongOrNull()
          if (parsed == null) {
            errorMsg = "Masukkan angka saldo yang valid."
            return@Button
          }
          onSave(parsed)
          onDismiss()
        }
      ) {
        Text("Simpan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CreateSavingsGoalDialog(
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    target: Long,
    weekly: Long,
    icon: SavingsIconKey,
    initialAmount: Long,
    targetDateEpochMs: Long?,
  ) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var targetInput by remember { mutableStateOf("") }
  var initialAmountInput by remember { mutableStateOf("") }
  var weeklyInput by remember { mutableStateOf("") }
  var selectedIcon by remember { mutableStateOf(SavingsIconKey.PIGGY) }
  var selectedTargetDateMs by remember { mutableStateOf<Long?>(addMonthsFromTodayNoon(1)) }
  var showDatePicker by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val targetPreview = targetInput.toLongOrNull() ?: 0L
  val initialPreview = initialAmountInput.toLongOrNull() ?: 0L
  val remainingPreview = (targetPreview - initialPreview).coerceAtLeast(0L)
  val estimatedWeekly = selectedTargetDateMs?.let { dateMs ->
    estimateWeeklyDeposit(remainingPreview, dateMs)
  } ?: 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Target Tabungan Baru") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it.take(60)
            errorMsg = null
          },
          label = { Text("Nama Target") },
          placeholder = { Text("Contoh: Dana Darurat Kos") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = targetInput,
          onValueChange = { raw ->
            targetInput = raw.filter { it.isDigit() }.take(10)
            errorMsg = null
          },
          label = { Text("Target Dana (Rp)") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = initialAmountInput,
          onValueChange = { raw ->
            initialAmountInput = raw.filter { it.isDigit() }.take(10)
            errorMsg = null
          },
          label = { Text("Sudah Terkumpul Awal (opsional)") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text("Tanggal Target Terkumpul", style = MaterialTheme.typography.labelLarge)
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
              Column {
                Text(
                  text = selectedTargetDateMs?.let { formatTargetDate(it) } ?: "Belum diatur (fleksibel)",
                  style = MaterialTheme.typography.titleSmall,
                )
                val currentTargetDate = selectedTargetDateMs
                if (currentTargetDate != null) {
                  Text(
                    text = formatSavingsDeadlineBadge(currentTargetDate, completed = false),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
            if (selectedTargetDateMs != null) {
              IconButton(
                onClick = { selectedTargetDateMs = null },
                modifier = Modifier.size(36.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Hapus tanggal target",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            OutlinedButton(
              onClick = { showDatePicker = true },
              modifier = Modifier.testTag("pick_goal_target_date_button"),
            ) {
              Text(if (selectedTargetDateMs == null) "Pilih" else "Ubah")
            }
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(1 to "1 Bulan", 3 to "3 Bulan", 6 to "6 Bulan").forEach { (months, label) ->
            SuggestionChip(
              onClick = { selectedTargetDateMs = addMonthsFromTodayNoon(months) },
              label = { Text(label) },
            )
          }
        }

        if (estimatedWeekly > 0L) {
          Text(
            text = "Estimasi butuh ~${formatRupiah(estimatedWeekly)}/minggu agar terkumpul tepat waktu.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        OutlinedTextField(
          value = weeklyInput,
          onValueChange = { raw -> weeklyInput = raw.filter { it.isDigit() }.take(9) },
          label = { Text("Target Setoran Mingguan (opsional)") },
          placeholder = if (estimatedWeekly > 0L) {
            { Text(estimatedWeekly.toString()) }
          } else null,
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Pilih Ikon", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          SavingsIconKey.entries.forEach { key ->
            FilterChip(
              selected = selectedIcon == key,
              onClick = { selectedIcon = key },
              label = { Text(key.label) },
              leadingIcon = {
                Icon(
                  imageVector = savingsIcon(key),
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
            )
          }
        }
        if (errorMsg != null) {
          Text(text = errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cleanTitle = title.trim()
          val target = targetInput.toLongOrNull() ?: 0L
          val initialAmount = initialAmountInput.toLongOrNull() ?: 0L
          val weekly = weeklyInput.toLongOrNull() ?: 0L
          if (cleanTitle.isEmpty()) {
            errorMsg = "Nama target wajib diisi."
            return@Button
          }
          if (target <= 0L) {
            errorMsg = "Target dana harus lebih dari Rp 0."
            return@Button
          }
          onSave(cleanTitle, target, weekly, selectedIcon, initialAmount, selectedTargetDateMs)
          onDismiss()
        },
        modifier = Modifier.testTag("save_goal_button"),
      ) {
        Text("Buat Target")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )

  if (showDatePicker) {
    GenericDatePickerDialog(
      initialDateMs = selectedTargetDateMs ?: addMonthsFromTodayNoon(1),
      onDismiss = { showDatePicker = false },
      onConfirmDate = { pickedLocalNoon ->
        selectedTargetDateMs = pickedLocalNoon
        showDatePicker = false
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSavingsTargetDateDialog(
  goal: SavingsGoalRecord,
  onDismiss: () -> Unit,
  onSaveDate: (targetDateEpochMs: Long?) -> Unit,
) {
  val datePickerState = rememberDatePickerState(
    initialSelectedDateMillis = localNoonToUtcPickerMillis(
      goal.targetDateEpochMs ?: addMonthsFromTodayNoon(1)
    )
  )

  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      Button(
        onClick = {
          val pickedUtc = datePickerState.selectedDateMillis
          onSaveDate(pickedUtc?.let { utcPickerMillisToLocalNoon(it) })
          onDismiss()
        },
        modifier = Modifier.testTag("confirm_edit_goal_date_button"),
      ) {
        Text("Simpan Tanggal")
      }
    },
    dismissButton = {
      Row {
        if (goal.targetDateEpochMs != null) {
          TextButton(
            onClick = {
              onSaveDate(null)
              onDismiss()
            },
          ) {
            Text("Hapus")
          }
        }
        TextButton(onClick = onDismiss) { Text("Batal") }
      }
    },
  ) {
    DatePicker(
      state = datePickerState,
      title = {
        Text(
          text = "Target Terkumpul: ${goal.title}",
          modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
          style = MaterialTheme.typography.titleMedium,
        )
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenericDatePickerDialog(
  initialDateMs: Long,
  onDismiss: () -> Unit,
  onConfirmDate: (Long) -> Unit,
) {
  val datePickerState = rememberDatePickerState(
    initialSelectedDateMillis = localNoonToUtcPickerMillis(initialDateMs)
  )

  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      Button(
        onClick = {
          val pickedUtc = datePickerState.selectedDateMillis
          if (pickedUtc != null) {
            onConfirmDate(utcPickerMillisToLocalNoon(pickedUtc))
          } else {
            onDismiss()
          }
        },
      ) {
        Text("Pilih Tanggal")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  ) {
    DatePicker(state = datePickerState)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DepositSavingsDialog(
  goal: SavingsGoalRecord,
  onDismiss: () -> Unit,
  onDeposit: (amount: Long, sourceWallet: WalletType) -> Unit,
) {
  var amountInput by remember {
    mutableStateOf(if (goal.weeklyTarget > 0L) goal.weeklyTarget.toString() else "")
  }
  var sourceWallet by remember { mutableStateOf(WalletType.DANA) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Setor ke ${goal.title}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Terkumpul ${formatRupiah(goal.currentAmount)} dari ${formatRupiah(goal.targetAmount)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = amountInput,
          onValueChange = { raw ->
            amountInput = raw.filter { it.isDigit() }.take(10)
            errorMsg = null
          },
          label = { Text("Nominal Setoran (Rp)") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(25_000L to "25rb", 50_000L to "50rb", 100_000L to "100rb").forEach { (preset, label) ->
            SuggestionChip(
              onClick = {
                amountInput = preset.toString()
                errorMsg = null
              },
              label = { Text(label) },
            )
          }
        }
        Text("Ambil dari Dompet", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          WalletType.entries.forEach { wallet ->
            FilterChip(
              selected = sourceWallet == wallet,
              onClick = { sourceWallet = wallet },
              label = { Text(wallet.defaultLabel.substringBefore(" ")) },
            )
          }
        }
        if (errorMsg != null) {
          Text(text = errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = amountInput.toLongOrNull() ?: 0L
          if (parsed <= 0L) {
            errorMsg = "Masukkan nominal setoran yang valid."
            return@Button
          }
          onDeposit(parsed, sourceWallet)
          onDismiss()
        },
        modifier = Modifier.testTag("confirm_deposit_button"),
      ) {
        Text("Setor Sekarang")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateKosBillDialog(
  onDismiss: () -> Unit,
  onSave: (title: String, amount: Long, wallet: WalletType, dayOfMonth: Int) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var amountInput by remember { mutableStateOf("") }
  var dayInput by remember { mutableStateOf("5") }
  var selectedWallet by remember { mutableStateOf(WalletType.DANA) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Tambah Tagihan Kos") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Sewa Kos Bulanan", "Listrik / Token", "Wi-Fi Kos", "Air & Galon").forEach { preset ->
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
          label = { Text("Nama Tagihan") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            modifier = Modifier.weight(1.6f),
          )
          OutlinedTextField(
            value = dayInput,
            onValueChange = { raw ->
              dayInput = raw.filter { it.isDigit() }.take(2)
              errorMsg = null
            },
            label = { Text("Tgl (1-31)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Text("Bayar Pakai Dompet", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          WalletType.entries.forEach { wallet ->
            FilterChip(
              selected = selectedWallet == wallet,
              onClick = { selectedWallet = wallet },
              label = { Text(wallet.defaultLabel.substringBefore(" ")) },
            )
          }
        }
        if (errorMsg != null) {
          Text(text = errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cleanTitle = title.trim()
          val amount = amountInput.toLongOrNull() ?: 0L
          val day = dayInput.toIntOrNull() ?: 0
          if (cleanTitle.isEmpty()) {
            errorMsg = "Nama tagihan wajib diisi."
            return@Button
          }
          if (amount <= 0L) {
            errorMsg = "Nominal tagihan harus lebih dari Rp 0."
            return@Button
          }
          if (day !in 1..31) {
            errorMsg = "Tanggal jatuh tempo harus antara 1 sampai 31."
            return@Button
          }
          onSave(cleanTitle, amount, selectedWallet, day)
          onDismiss()
        },
        modifier = Modifier.testTag("save_kos_bill_button"),
      ) {
        Text("Simpan Tagihan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditRoutineReminderDialog(
  reminder: ReminderItemRecord,
  onDismiss: () -> Unit,
  onSave: (hour: Int, minute: Int, dayOfWeek: Int) -> Unit,
) {
  var hour by remember { mutableIntStateOf(reminder.hour) }
  var minute by remember { mutableIntStateOf(reminder.minute) }
  var dayOfWeek by remember { mutableIntStateOf(reminder.dayOfWeek) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Atur Jadwal ${reminder.title}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (reminder.reminderKind == ReminderKind.WEEKLY_SAVINGS) {
          Text("Pilih Hari", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..7).forEach { dow ->
              FilterChip(
                selected = dayOfWeek == dow,
                onClick = { dayOfWeek = dow },
                label = { Text(dayOfWeekLabel(dow).take(3)) },
              )
            }
          }
        }

        Text("Pilih Jam Pengingat", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = hour.toString(),
            onValueChange = { raw ->
              val v = raw.filter { it.isDigit() }.toIntOrNull()
              if (v != null) hour = v.coerceIn(0, 23) else if (raw.isEmpty()) hour = 0
            },
            label = { Text("Jam (0-23)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = minute.toString(),
            onValueChange = { raw ->
              val v = raw.filter { it.isDigit() }.toIntOrNull()
              if (v != null) minute = v.coerceIn(0, 59) else if (raw.isEmpty()) minute = 0
            },
            label = { Text("Menit (0-59)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Notifikasi dijadwalkan pukul ${formatTimeHm(hour, minute)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    confirmButton = {
      Button(onClick = {
        onSave(hour, minute, dayOfWeek)
        onDismiss()
      }) {
        Text("Simpan Jadwal")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}
