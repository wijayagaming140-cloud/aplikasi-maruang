package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SavingsGoalRecord
import com.example.ui.components.daysUntilTargetDate
import com.example.ui.components.estimateWeeklyDeposit
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatSavingsDeadlineBadge
import com.example.ui.components.formatTargetDate
import com.example.ui.components.savingsIcon
import com.example.ui.theme.DanaBlue
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.KosKuDashboardState

@Composable
fun SavingsAndDanaScreen(
  state: KosKuDashboardState,
  isDanaAppInstalled: Boolean,
  onOpenDanaClick: () -> Unit,
  onTopUpDanaClick: () -> Unit,
  onEditDanaInfoClick: () -> Unit,
  onCopyDanaAccount: (String) -> Unit,
  onCreateSavingsGoalClick: () -> Unit,
  onDepositSavingsClick: (SavingsGoalRecord) -> Unit,
  onEditSavingsTargetDateClick: (SavingsGoalRecord) -> Unit,
  onDeleteSavingsGoal: (SavingsGoalRecord) -> Unit,
  modifier: Modifier = Modifier,
) {
  var goalToDelete by remember { mutableStateOf<SavingsGoalRecord?>(null) }
  val danaWallet = state.danaWallet
  val danaBalance = danaWallet?.balance ?: 0L
  val danaPhone = danaWallet?.accountNumber?.takeIf { it.isNotBlank() }
  val danaLink = danaWallet?.danaLink?.takeIf { it.isNotBlank() }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Text(
        text = "Tabungan & Dompet DANA",
        style = MaterialTheme.typography.headlineSmall,
      )
    }

    // DANA Wallet Center Card
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.extraLarge)
          .background(
            Brush.linearGradient(
              colors = listOf(
                DanaBlue,
                Color(0xFF0369A1),
              )
            )
          )
          .padding(20.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size(40.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = Color.White,
                  )
                }
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Dompet DANA",
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                )
                Text(
                  text = if (isDanaAppInstalled) "Aplikasi DANA terpasang" else "Tersambung sebagai dompet pelacak",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
            }

            IconButton(
              onClick = onEditDanaInfoClick,
              modifier = Modifier.testTag("edit_dana_info_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Atur saldo dan info DANA",
                tint = Color.White,
              )
            }
          }

          Text(
            text = formatRupiah(danaBalance),
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = Color.White,
          )

          if (danaPhone != null || danaLink != null) {
            Surface(
              color = Color.White.copy(alpha = 0.16f),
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
                  if (danaPhone != null) {
                    Text(
                      text = "No. DANA: $danaPhone",
                      style = MaterialTheme.typography.labelLarge,
                      color = Color.White,
                    )
                  }
                  if (danaLink != null) {
                    Text(
                      text = danaLink,
                      style = MaterialTheme.typography.bodySmall,
                      color = Color.White.copy(alpha = 0.85f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                IconButton(
                  onClick = { onCopyDanaAccount(danaPhone ?: danaLink ?: "") },
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Salin info DANA",
                    tint = Color.White,
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = onOpenDanaClick,
              colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = DanaBlue,
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("open_dana_app_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Launch,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Buka DANA", maxLines = 1)
            }

            OutlinedButton(
              onClick = onTopUpDanaClick,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
              modifier = Modifier
                .weight(1f)
                .testTag("topup_dana_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Top Up DANA", maxLines = 1)
            }
          }
        }
      }
    }

    // Savings Summary + Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Target Tabungan", style = MaterialTheme.typography.titleLarge)
          Text(
            text = "${state.completedSavingsCount}/${state.savingsGoals.size} target tercapai",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        FilledTonalButton(
          onClick = onCreateSavingsGoalClick,
          modifier = Modifier.testTag("add_savings_goal_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Target Baru")
        }
      }
    }

    // Total Collected vs Total Target Card
    if (state.savingsGoals.isNotEmpty()) {
      item {
        val animatedOverall by animateFloatAsState(
          targetValue = state.overallSavingsProgress,
          animationSpec = spring(),
          label = "overall_savings_progress",
        )
        Card(
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          ),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("savings_total_summary_card"),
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
              Text(
                text = "Target Terkumpul Tabungan",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Surface(
                shape = CircleShape,
                color = IncomeGreen.copy(alpha = 0.16f),
              ) {
                Text(
                  text = "${(state.overallSavingsProgress * 100).toInt()}% Tercapai",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = IncomeGreen,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = "Sudah Terkumpul",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = formatRupiah(state.totalSaved),
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = IncomeGreen,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = "Total Target",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = formatRupiah(state.totalSavingsTarget),
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }

            LinearProgressIndicator(
              progress = { animatedOverall },
              modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape),
              color = IncomeGreen,
              trackColor = MaterialTheme.colorScheme.surface,
            )

            Text(
              text = if (state.totalSavingsRemaining == 0L)
                "Luar biasa! Seluruh target tabunganmu sudah terpenuhi."
              else
                "Kurang ${formatRupiah(state.totalSavingsRemaining)} lagi untuk mencapai semua target.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val nearestGoal = state.nearestSavingsDeadlineGoal
            val nearestDateMs = nearestGoal?.targetDateEpochMs
            if (nearestGoal != null && nearestDateMs != null) {
              Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Target terdekat: ${nearestGoal.title} • ${formatTargetDate(nearestDateMs)} (${formatSavingsDeadlineBadge(nearestDateMs, false)})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
      }
    }

    if (state.savingsGoals.isEmpty()) {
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
              imageVector = Icons.Rounded.Savings,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(40.dp),
            )
            Text("Belum ada target tabungan", style = MaterialTheme.typography.titleSmall)
            Text(
              text = "Buat celengan khusus untuk dana darurat kos, bayar semester, atau beli barang impian.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(state.savingsGoals, key = { it.id }) { goal ->
        val animatedProgress by animateFloatAsState(
          targetValue = goal.progressFraction,
          animationSpec = spring(),
          label = "goal_progress",
        )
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
                color = if (goal.completed) IncomeGreen.copy(alpha = 0.15f)
                else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = if (goal.completed) Icons.Rounded.CheckCircle else savingsIcon(goal.icon),
                    contentDescription = null,
                    tint = if (goal.completed) IncomeGreen else MaterialTheme.colorScheme.primary,
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = goal.title,
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = if (goal.weeklyTarget > 0L)
                    "Target mingguan: ${formatRupiah(goal.weeklyTarget)}"
                  else
                    "Tabungan fleksibel",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { goalToDelete = goal }) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Hapus target tabungan",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Bottom,
            ) {
              Text(
                text = formatRupiah(goal.currentAmount),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = IncomeGreen,
              )
              Text(
                text = "dari ${formatRupiah(goal.targetAmount)} (${(goal.progressFraction * 100).toInt()}%)",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            LinearProgressIndicator(
              progress = { animatedProgress },
              modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape),
              color = IncomeGreen,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            val targetDateMs = goal.targetDateEpochMs
            val daysLeft = targetDateMs?.let { daysUntilTargetDate(it) }
            val deadlineColor = when {
              goal.completed -> IncomeGreen
              daysLeft == null -> MaterialTheme.colorScheme.primary
              daysLeft < 0L -> ExpenseRed
              daysLeft <= 7L -> WarningAmber
              else -> MaterialTheme.colorScheme.primary
            }

            Surface(
              onClick = { onEditSavingsTargetDateClick(goal) },
              color = if (targetDateMs != null) {
                deadlineColor.copy(alpha = 0.1f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
              },
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_goal_date_${goal.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 9.dp),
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
                    tint = deadlineColor,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Column {
                    if (targetDateMs != null) {
                      Text(
                        text = "Target terkumpul: ${formatTargetDate(targetDateMs)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      val pace = if (!goal.completed && goal.remainingAmount > 0L) {
                        estimateWeeklyDeposit(goal.remainingAmount, targetDateMs)
                      } else 0L
                      val subText = if (pace > 0L) {
                        "${formatSavingsDeadlineBadge(targetDateMs, goal.completed)} • ~${formatRupiah(pace)}/minggu"
                      } else {
                        formatSavingsDeadlineBadge(targetDateMs, goal.completed)
                      }
                      Text(
                        text = subText,
                        style = MaterialTheme.typography.labelSmall,
                        color = deadlineColor,
                      )
                    } else {
                      Text(
                        text = "Atur tanggal target terkumpul",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = "Ubah tanggal target terkumpul",
                  tint = deadlineColor,
                  modifier = Modifier.size(16.dp),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              Button(
                onClick = { onDepositSavingsClick(goal) },
                enabled = !goal.completed,
                modifier = Modifier.testTag("deposit_goal_${goal.id}"),
              ) {
                Text(if (goal.completed) "Target Tercapai!" else "Setor Tabungan")
              }
            }
          }
        }
      }
    }
  }

  val pendingDelete = goalToDelete
  if (pendingDelete != null) {
    AlertDialog(
      onDismissRequest = { goalToDelete = null },
      title = { Text("Hapus Target Tabungan?") },
      text = { Text("Target '${pendingDelete.title}' akan dihapus dari daftar tabungan.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteSavingsGoal(pendingDelete)
            goalToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Hapus")
        }
      },
      dismissButton = {
        TextButton(onClick = { goalToDelete = null }) { Text("Batal") }
      },
    )
  }
}
