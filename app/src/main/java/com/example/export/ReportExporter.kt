package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.local.CustomerEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PersonalWithdrawalEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object ReportExporter {

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportPdfReport(
        context: Context,
        periodLabel: String,
        orders: List<OrderEntity>,
        expenses: List<ExpenseEntity>,
        withdrawals: List<PersonalWithdrawalEntity>,
        customers: List<CustomerEntity>
    ): Uri {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.parseColor("#070B14") }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

        val borderPaint = Paint().apply {
            color = Color.parseColor("#E5A93C")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(24f, 24f, pageWidth - 24f, pageHeight - 24f, borderPaint)

        val totalSales = orders.sumOf { it.totalLyd }
        val totalCogs = orders.sumOf { it.costLyd }.roundToInt()
        val totalExp = expenses.sumOf { it.amountLyd }
        val totalWithdrawals = withdrawals.sumOf { it.amountLyd }
        val netProfit = totalSales - totalCogs - totalExp
        val netAfterWithdrawals = netProfit - totalWithdrawals
        val totalDebts = customers.sumOf { it.debtBalanceLyd }.roundToInt()

        val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")).format(Date())

        val sb = StringBuilder()
        sb.appendLine("كافيه المستقبل — التقرير المالي ($periodLabel)")
        sb.appendLine("تاريخ الإصدار: $dateStr")
        sb.appendLine("--------------------------------------------------")
        sb.appendLine("إجمالي المبيعات: $totalSales د.ل")
        sb.appendLine("تكلفة المواد المستهلكة: $totalCogs د.ل")
        sb.appendLine("إجمالي المصروفات: $totalExp د.ل")
        sb.appendLine("صافي ربح المقهى: $netProfit د.ل")
        sb.appendLine("المسحوبات الشخصية: $totalWithdrawals د.ل")
        sb.appendLine("صافي المتبقي بعد المسحوبات: $netAfterWithdrawals د.ل")
        sb.appendLine("إجمالي الذمم (الآجل): $totalDebts د.ل")
        sb.appendLine("عدد الطلبات: ${orders.size}")
        sb.appendLine("--------------------------------------------------")
        sb.appendLine("أحدث الطلبات:")
        orders.take(12).forEach { order ->
            val t = SimpleDateFormat("MM/dd HH:mm", Locale("ar")).format(Date(order.timestamp))
            val typeAr = if (order.paymentMethod == "CREDIT") "آجل (${order.customerName ?: ""})" else "نقدي"
            sb.appendLine("• [$t] ${order.summaryText} — ${order.totalLyd} د.ل ($typeAr)")
        }
        if (expenses.isNotEmpty()) {
            sb.appendLine("--------------------------------------------------")
            sb.appendLine("المصروفات:")
            expenses.take(8).forEach { exp ->
                sb.appendLine("• ${exp.title}: ${exp.amountLyd} د.ل")
            }
        }
        if (withdrawals.isNotEmpty()) {
            sb.appendLine("--------------------------------------------------")
            sb.appendLine("المسحوبات الشخصية:")
            withdrawals.take(8).forEach { w ->
                sb.appendLine("• ${w.personName} (${w.note}): ${w.amountLyd} د.ل")
            }
        }

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F3F6FC")
            textSize = 13f
        }

        val layout = StaticLayout.Builder.obtain(
            sb.toString(),
            0,
            sb.length,
            textPaint,
            pageWidth - 80
        )
            .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
            .setLineSpacing(6f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(40f, 44f)
        layout.draw(canvas)
        canvas.restore()

        doc.finishPage(page)

        val file = File(reportsDir(context), "future_cafe_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun exportExcelCsvReport(
        context: Context,
        periodLabel: String,
        orders: List<OrderEntity>,
        expenses: List<ExpenseEntity>,
        withdrawals: List<PersonalWithdrawalEntity>,
        customers: List<CustomerEntity>
    ): Uri {
        val file = File(reportsDir(context), "future_cafe_excel_${System.currentTimeMillis()}.csv")
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel renders Arabic RTL text cleanly
        sb.append('\uFEFF')
        sb.appendLine("تقرير كافيه المستقبل,$periodLabel")
        sb.appendLine("رقم الطلب,التاريخ,التفاصيل,طريقة الدفع,العميل,الإجمالي (د.ل),التكلفة (د.ل)")
        orders.forEach { o ->
            val method = if (o.paymentMethod == "CREDIT") "آجل" else "نقدي"
            val cust = o.customerName.orEmpty().replace(",", " ")
            val desc = o.summaryText.replace(",", " - ")
            sb.appendLine("${o.id},${dateFmt.format(Date(o.timestamp))},$desc,$method,$cust,${o.totalLyd},${o.costLyd.roundToInt()}")
        }
        sb.appendLine()
        sb.appendLine("المصروفات,التاريخ,البند,المبلغ (د.ل)")
        expenses.forEach { e ->
            sb.appendLine("${e.id},${dateFmt.format(Date(e.timestamp))},${e.title.replace(",", " ")},${e.amountLyd}")
        }
        sb.appendLine()
        sb.appendLine("المسحوبات الشخصية,التاريخ,الاسم,البيان,المبلغ (د.ل)")
        withdrawals.forEach { w ->
            sb.appendLine("${w.id},${dateFmt.format(Date(w.timestamp))},${w.personName.replace(",", " ")},${w.note.replace(",", " ")},${w.amountLyd}")
        }
        sb.appendLine()
        sb.appendLine("الديون (الآجل),العميل,الهاتف,الرصيد المستحق (د.ل)")
        customers.forEach { c ->
            sb.appendLine("${c.id},${c.name.replace(",", " ")},${c.phone},${c.debtBalanceLyd.roundToInt()}")
        }

        file.writeText(sb.toString(), Charsets.UTF_8)

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun shareExportedFile(context: Context, uri: Uri, mimeType: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
