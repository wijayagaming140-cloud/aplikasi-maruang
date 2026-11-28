package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ReminderItemRecord
import com.example.data.model.ReminderKind
import com.example.notifications.ReminderNotificationHelper
import com.example.ui.components.currentPeriodKey
import com.example.ui.components.dayOfWeekLabel
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatTimeHm
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.KosKuDashboardState

@Composable
fun RemindersScreen(
  state: KosKuDashboardState,
  userName: String,
  userEmail: String,
  onToggleReminder: (ReminderItemRecord, Boolean) -> Unit,
  onEditRoutineReminder: (ReminderItemRecord) -> Unit,
  onCreateKosBillClick: () -> Unit,
  onMarkBillPaid: (ReminderItemRecord) -> Unit,
  onDeleteBill: (ReminderItemRecord) -> Unit,
  onTestNotification: () -> Unit,
  onSignOutClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var hasPermission by remember {
    mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
  }
  var billToDelete by remember { mutableStateOf<ReminderItemRecord?>(null) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasPermission = granted
  }

  val currentPeriod = currentPeriodKey()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "Reminder & Tagihan Kos",
        style = MaterialTheme.typography.headlineSmall,
      )
    }

    if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = WarningAmber)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Izin Notifikasi Belum Aktif",
                style = MaterialTheme.typography.titleSmall,
                color = WarningAmber,
              )
            }
            Text(
              text = "Aktifkan izin notifikasi agar Maruang Kos bisa mengingatkan waktu catat jajan, setor tabungan, dan bayar kos.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Button(
              onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
              modifier = Modifier.testTag("request_notification_permission_button"),
            ) {
              Text("Izinkan Notifikasi")
            }
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Pengingat Rutin", style = MaterialTheme.typography.titleMedium)
        TextButton(
          onClick = {
            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              onTestNotification()
            }
          },
          modifier = Modifier.testTag("test_notification_button"),
        ) {
          Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Tes Notifikasi")
        }
      }
    }

    state.dailyReminder?.let { daily ->
      item(key = daily.id) {
        RoutineReminderCard(
          reminder = daily,
          scheduleSummary = "Setiap hari pukul ${formatTimeHm(daily.hour, daily.minute)}",
          onToggle = { onToggleReminder(daily, it) },
          onEditSchedule = { onEditRoutineReminder(daily) },
        )
      }
    }

    state.weeklySavingsReminder?.let { weekly ->
      item(key = weekly.id) {
        RoutineReminderCard(
          reminder = weekly,
          scheduleSummary = "Setiap ${dayOfWeekLabel(weekly.dayOfWeek)} pukul ${formatTimeHm(weekly.hour, weekly.minute)}",
          onToggle = { onToggleReminder(weekly, it) },
          onEditSchedule = { onEditRoutineReminder(weekly) },
        )
      }
    }

    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Tagihan Kos & Bulanan", style = MaterialTheme.typography.titleMedium)
        FilledTonalButton(
          onClick = onCreateKosBillClick,
          modifier = Modifier.testTag("add_kos_bill_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Tagihan")
        }
      }
    }

    if (state.kosBills.isEmpty()) {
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
              imageVector = Icons.Rounded.CalendarMonth,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(36.dp),
            )
            Text("Belum ada tagihan kos bulanan", style = MaterialTheme.typography.titleSmall)
            Text(
              text = "Tambahkan jadwal bayar kos, token listrik, atau Wi-Fi supaya tidak telat bayar.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(state.kosBills, key = { it.id }) { bill ->
        val isPaidThisMonth = bill.lastPaidPeriod == currentPeriod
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
              Column(modifier = Modifier.weight(1f)) {
                Text(bill.title, style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "${formatRupiah(bill.amount)} • Tgl ${bill.dayOfMonth} • ${bill.preferredWallet.defaultLabel}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = bill.enabled,
                onCheckedChange = { onToggleReminder(bill, it) },
              )
              IconButton(onClick = { billToDelete = bill }) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Hapus tagihan",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = CircleShape,
                color = if (isPaidThisMonth) IncomeGreen.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (isPaidThisMonth) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = IncomeGreen,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                  }
                  Text(
                    text = if (isPaidThisMonth) "Lunas Bulan Ini" else "Belum Dibayar",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPaidThisMonth) IncomeGreen else MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }

              if (!isPaidThisMonth) {
                Button(
                  onClick = { onMarkBillPaid(bill) },
                  modifier = Modifier.testTag("pay_bill_${bill.id}"),
                ) {
                  Text("Tandai Lunas & Catat")
                }
              }
            }
          }
        }
      }
    }

    // Account & Cloud Sync Card
    item {
      Text(
        text = "Akun & Sinkronisasi",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 6.dp),
      )
    }

    item {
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
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(44.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = userName.firstOrNull()?.uppercase() ?: "K",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(userName.ifBlank { "Mahasiswa Kos" }, style = MaterialTheme.typography.titleMedium)
              Text(
                text = userEmail.ifBlank { "Tersinkronisasi dengan Google" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(
              imageVector = Icons.Rounded.CloudDone,
              contentDescription = "Cloud Sync Aktif",
              tint = IncomeGreen,
            )
          }

          OutlinedButton(
            onClick = onSignOutClick,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Logout,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Keluar Akun Google")
          }
        }
      }
    }
  }

  val pendingDelete = billToDelete
  if (pendingDelete != null) {
    AlertDialog(
      onDismissRequest = { billToDelete = null },
      title = { Text("Hapus Tagihan?") },
      text = { Text("Tagihan '${pendingDelete.title}' akan dihapus dari pengingat bulanan.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteBill(pendingDelete)
            billToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Hapus")
        }
      },
      dismissButton = {
        TextButton(onClick = { billToDelete = null }) { Text("Batal") }
      },
    )
  }
}

@Composable
private fun RoutineReminderCard(
  reminder: ReminderItemRecord,
  scheduleSummary: String,
  onToggle: (Boolean) -> Unit,
  onEditSchedule: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (reminder.reminderKind == ReminderKind.DAILY_EXPENSE)
              Icons.Rounded.Schedule
            else
              Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(reminder.title, style = MaterialTheme.typography.titleSmall)
        Text(
          text = scheduleSummary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
          onClick = onEditSchedule,
          contentPadding = PaddingValues(0.dp),
        ) {
          Text("Ubah Jam / Jadwal", style = MaterialTheme.typography.labelMedium)
        }
      }
      Switch(
        checked = reminder.enabled,
        onCheckedChange = onToggle,
        modifier = Modifier.testTag("toggle_reminder_${reminder.id}"),
      )
    }
  }
}
