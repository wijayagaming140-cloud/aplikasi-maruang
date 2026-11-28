package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionRecord
import com.example.data.model.TxType
import com.example.ui.theme.DanaBlue
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WarningAmber

private val ChartPalette = listOf(
  Color(0xFF0D9488),
  Color(0xFF0284C7),
  Color(0xFFD97706),
  Color(0xFFE11D48),
  Color(0xFF7C3AED),
  Color(0xFF059669),
  Color(0xFF64748B),
)

data class CategorySlice(
  val category: String,
  val amount: Long,
  val fraction: Float,
  val color: Color,
)

@Composable
fun ExpenseDonutChartCard(
  periodLabel: String,
  transactions: List<TransactionRecord>,
  modifier: Modifier = Modifier,
) {
  val expenses = remember(transactions) {
    transactions.filter { it.txType == TxType.EXPENSE }
  }
  val totalExpense = remember(expenses) { expenses.sumOf { it.amount } }
  val slices = remember(expenses, totalExpense) {
    if (totalExpense <= 0L) emptyList()
    else {
      expenses.groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .entries
        .sortedByDescending { it.value }
        .mapIndexed { idx, (cat, sum) ->
          CategorySlice(
            category = cat,
            amount = sum,
            fraction = (sum.toFloat() / totalExpense.toFloat()).coerceIn(0f, 1f),
            color = ChartPalette[idx % ChartPalette.size],
          )
        }
    }
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = MaterialTheme.shapes.large,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column {
        Text(
          text = "Grafik Pengeluaran ($periodLabel)",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "Distribusi kategori pengeluaran tercatat",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (slices.isEmpty()) {
        Text(
          text = "Belum ada pengeluaran pada periode ini untuk ditampilkan dalam grafik.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Box(
            modifier = Modifier.size(132.dp),
            contentAlignment = Alignment.Center,
          ) {
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(modifier = Modifier.size(124.dp)) {
              val strokeWidth = 22.dp.toPx()
              val diameter = size.minDimension - strokeWidth
              val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
              val arcSize = Size(diameter, diameter)

              drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth),
              )

              var startAngle = -90f
              slices.forEach { slice ->
                val sweep = (slice.fraction * 360f).coerceAtLeast(2f)
                drawArc(
                  color = slice.color,
                  startAngle = startAngle,
                  sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                  useCenter = false,
                  topLeft = topLeft,
                  size = arcSize,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
                startAngle += sweep
              }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "Total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = formatRupiah(totalExpense),
                style = MaterialTheme.typography.labelMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            slices.take(5).forEach { slice ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier = Modifier
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(slice.color),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = slice.category,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Text(
                  text = "${(slice.fraction * 100).toInt()}%",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          slices.forEach { slice ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(slice.color),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(slice.category, style = MaterialTheme.typography.bodySmall)
              }
              Text(
                text = formatRupiah(slice.amount),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

data class MonthlyCashflowPoint(
  val year: Int,
  val month1Based: Int,
  val label: String,
  val income: Long,
  val expense: Long,
)

@Composable
fun MonthlyCashflowBarChartCard(
  allTransactions: List<TransactionRecord>,
  anchorYearMonth: Pair<Int, Int>,
  modifier: Modifier = Modifier,
) {
  val points = remember(allTransactions, anchorYearMonth) {
    (-5..0).map { offset ->
      val (y, m) = shiftYearMonth(anchorYearMonth.first, anchorYearMonth.second, offset)
      val monthTxs = allTransactions.filter { matchesYearMonth(it.occurredAtEpochMs, y, m) }
      MonthlyCashflowPoint(
        year = y,
        month1Based = m,
        label = formatShortMonthLabel(y, m),
        income = monthTxs.filter { it.txType == TxType.INCOME }.sumOf { it.amount },
        expense = monthTxs.filter { it.txType == TxType.EXPENSE }.sumOf { it.amount },
      )
    }
  }
  val maxValue = remember(points) {
    points.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = MaterialTheme.shapes.large,
    modifier = modifier.fillMaxWidth(),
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
        Column {
          Text("Tren 6 Bulan Terakhir", style = MaterialTheme.typography.titleMedium)
          Text(
            text = "Perbandingan pemasukan vs pengeluaran",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LegendDot(color = IncomeGreen, label = "Pemasukan")
        LegendDot(color = ExpenseRed, label = "Pengeluaran")
        LegendDot(color = DanaBlue, label = "Bulan Dipilih", hollow = true)
      }

      val gridColor = MaterialTheme.colorScheme.outlineVariant
      val highlightBg = WarningAmber.copy(alpha = 0.08f)

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(148.dp),
      ) {
        val count = points.size.coerceAtLeast(1)
        val groupWidth = size.width / count
        val barWidth = (groupWidth * 0.24f).coerceIn(8.dp.toPx(), 18.dp.toPx())
        val gap = 4.dp.toPx()
        val chartHeight = size.height - 8.dp.toPx()

        // Horizontal subtle guide lines
        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ratio ->
          val y = chartHeight * (1f - ratio) + 4.dp.toPx()
          drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
          )
        }

        points.forEachIndexed { index, pt ->
          val centerX = groupWidth * index + groupWidth / 2f
          if (index == count - 1) {
            drawRoundRect(
              color = highlightBg,
              topLeft = Offset(groupWidth * index + 4.dp.toPx(), 0f),
              size = Size(groupWidth - 8.dp.toPx(), size.height),
              cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            )
          }

          val incomeHeight = ((pt.income.toFloat() / maxValue.toFloat()) * chartHeight)
            .let { if (pt.income > 0L) it.coerceAtLeast(4.dp.toPx()) else 2.dp.toPx() }
          val expenseHeight = ((pt.expense.toFloat() / maxValue.toFloat()) * chartHeight)
            .let { if (pt.expense > 0L) it.coerceAtLeast(4.dp.toPx()) else 2.dp.toPx() }

          val incomeLeft = centerX - barWidth - gap / 2f
          val expenseLeft = centerX + gap / 2f

          drawRoundRect(
            color = IncomeGreen,
            topLeft = Offset(incomeLeft, size.height - incomeHeight),
            size = Size(barWidth, incomeHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
          drawRoundRect(
            color = ExpenseRed,
            topLeft = Offset(expenseLeft, size.height - expenseHeight),
            size = Size(barWidth, expenseHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth()) {
        points.forEachIndexed { idx, pt ->
          Text(
            text = pt.label,
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = if (idx == points.lastIndex) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (idx == points.lastIndex) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
          )
        }
      }
    }
  }
}

@Composable
private fun LegendDot(
  color: Color,
  label: String,
  hollow: Boolean = false,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(if (hollow) WarningAmber.copy(alpha = 0.45f) else color),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
