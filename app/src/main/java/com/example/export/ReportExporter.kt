package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.TransactionRecord
import com.example.data.model.TxType
import com.example.ui.components.formatRupiah
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ReportFormat {
  CSV,
  PDF,
}

object ReportExporter {
  private val idLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()

  fun shareReport(
    context: Context,
    format: ReportFormat,
    periodLabel: String,
    transactions: List<TransactionRecord>,
    totalIncome: Long,
    totalExpense: Long,
    userName: String,
  ): Result<Unit> {
    return runCatching {
      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val safePeriod = periodLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
      val file = when (format) {
        ReportFormat.CSV -> {
          val target = File(exportDir, "laporan_maruang_kos_$safePeriod.csv")
          writeCsv(target, periodLabel, transactions, totalIncome, totalExpense, userName)
          target
        }
        ReportFormat.PDF -> {
          val target = File(exportDir, "laporan_maruang_kos_$safePeriod.pdf")
          writePdf(target, periodLabel, transactions, totalIncome, totalExpense, userName)
          target
        }
      }

      val mimeType = when (format) {
        ReportFormat.CSV -> "text/csv"
        ReportFormat.PDF -> "application/pdf"
      }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuangan Maruang Kos - $periodLabel")
        putExtra(
          Intent.EXTRA_TEXT,
          "Laporan Keuangan Maruang Kos ($periodLabel)\n" +
            "Pemasukan: ${formatRupiah(totalIncome)}\n" +
            "Pengeluaran: ${formatRupiah(totalExpense)}\n" +
            "Selisih: ${formatRupiah(totalIncome - totalExpense)}",
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(shareIntent, "Bagikan Laporan Keuangan").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(chooser)
    }
  }

  private fun writeCsv(
    file: File,
    periodLabel: String,
    transactions: List<TransactionRecord>,
    totalIncome: Long,
    totalExpense: Long,
    userName: String,
  ) {
    val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", idLocale)
    val sb = StringBuilder()
    sb.append('\uFEFF') // UTF-8 BOM for Excel compatibility
    sb.append("Laporan Keuangan Maruang Kos;$periodLabel;$userName\n")
    sb.append("Total Pemasukan;${totalIncome};Total Pengeluaran;${totalExpense};Selisih;${totalIncome - totalExpense}\n\n")
    sb.append("Tanggal;Tipe;Kategori;Dompet Sumber;Dompet Tujuan;Nominal (Rp);Catatan\n")
    transactions.sortedByDescending { it.occurredAtEpochMs }.forEach { tx ->
      val dateStr = dateFmt.format(Date(tx.occurredAtEpochMs))
      val dest = tx.destinationWallet?.defaultLabel ?: "-"
      val note = (tx.note ?: "").replace(";", ",").replace("\n", " ")
      sb.append("$dateStr;${tx.txType.label};${tx.category};${tx.sourceWallet.defaultLabel};$dest;${tx.amount};$note\n")
    }
    file.writeText(sb.toString(), Charsets.UTF_8)
  }

  private fun writePdf(
    file: File,
    periodLabel: String,
    transactions: List<TransactionRecord>,
    totalIncome: Long,
    totalExpense: Long,
    userName: String,
  ) {
    val doc = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 40f
    var pageNumber = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
    var canvas = page.canvas
    var y = 48f

    val titlePaint = Paint().apply {
      color = Color.parseColor("#0D9488")
      textSize = 18f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = Paint().apply {
      color = Color.DKGRAY
      textSize = 11f
    }
    val headingPaint = Paint().apply {
      color = Color.BLACK
      textSize = 12f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint().apply {
      color = Color.BLACK
      textSize = 10f
    }
    val linePaint = Paint().apply {
      color = Color.LTGRAY
      strokeWidth = 1f
    }

    canvas.drawText("Laporan Keuangan Maruang Kos", margin, y, titlePaint)
    y += 18f
    canvas.drawText("Periode: $periodLabel  •  Mahasiswa: $userName", margin, y, subtitlePaint)
    y += 14f
    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
    y += 20f

    canvas.drawText("Pemasukan: ${formatRupiah(totalIncome)}", margin, y, headingPaint)
    canvas.drawText("Pengeluaran: ${formatRupiah(totalExpense)}", margin + 190f, y, headingPaint)
    canvas.drawText("Selisih: ${formatRupiah(totalIncome - totalExpense)}", margin + 380f, y, headingPaint)
    y += 22f
    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
    y += 18f

    canvas.drawText("Daftar Transaksi (${transactions.size})", margin, y, headingPaint)
    y += 16f

    val dateFmt = SimpleDateFormat("dd MMM yy", idLocale)
    transactions.sortedByDescending { it.occurredAtEpochMs }.forEach { tx ->
      if (y > pageHeight - 50f) {
        doc.finishPage(page)
        pageNumber += 1
        page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        canvas = page.canvas
        y = 48f
      }
      val sign = when (tx.txType) {
        TxType.INCOME -> "+"
        TxType.EXPENSE -> "-"
        TxType.TRANSFER -> "~"
      }
      val label = "${dateFmt.format(Date(tx.occurredAtEpochMs))} | ${tx.category} | ${tx.sourceWallet.defaultLabel.substringBefore(" ")}"
      val note = tx.note?.takeIf { it.isNotBlank() }?.let { " - ${it.take(28)}" } ?: ""
      canvas.drawText((label + note).take(66), margin, y, bodyPaint)
      canvas.drawText("$sign${formatRupiah(tx.amount)}", pageWidth - margin - 110f, y, bodyPaint)
      y += 16f
    }

    doc.finishPage(page)
    FileOutputStream(file).use { out ->
      doc.writeTo(out)
    }
    doc.close()
  }

  fun buildDebtReminderShareIntent(personName: String, title: String, amount: Long): Intent {
    val msg = "Halo $personName, sekadar mengingatkan patungan/pinjaman '$title' sebesar ${formatRupiah(amount)} di Maruang Kos ya. Terima kasih!"
    return Intent.createChooser(
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, msg)
      },
      "Kirim Pengingat ke $personName",
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }
}
