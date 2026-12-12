package com.example.printer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import androidx.core.content.ContextCompat
import com.example.data.local.OrderType
import com.example.data.repository.CheckoutResult
import com.example.data.repository.ShiftSummaryStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PairedPrinterInfo(
    val name: String,
    val address: String
)

object ThermalPrinterManager {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedPrinters(context: Context): List<PairedPrinterInfo> {
        if (!hasBluetoothPermission(context)) return emptyList()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return emptyList()
        val adapter: BluetoothAdapter = manager.adapter ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()
        return adapter.bondedDevices
            ?.map { dev ->
                PairedPrinterInfo(
                    name = dev.name ?: "طابعة بلوتوث",
                    address = dev.address
                )
            }
            ?.sortedBy { it.name }
            ?: emptyList()
    }

    suspend fun printReceiptToBluetooth(
        context: Context,
        deviceAddress: String,
        receipt: CheckoutResult,
        branchName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val lines = buildReceiptLines(receipt, branchName)
        val bitmap = renderThermalBitmap(lines, widthPx = 384)
        sendBitmapEscPos(context, deviceAddress, bitmap)
    }

    suspend fun printShiftReportToBluetooth(
        context: Context,
        deviceAddress: String,
        stats: ShiftSummaryStats,
        branchName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fmt = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar"))
        val lines = listOf(
            "كافيه المستقبل — $branchName",
            "تقرير الوردية (Z-Report)",
            "--------------------------------",
            "الموظف: ${stats.shift.staffName}",
            "بداية الوردية: ${fmt.format(Date(stats.shift.openedAt))}",
            "العهدة الافتتاحية: ${stats.shift.openingCashLyd} د.ل",
            "عدد الطلبات: ${stats.orderCount}",
            "--------------------------------",
            "مبيعات نقدية: ${stats.cashSalesLyd} د.ل",
            "مبيعات بطاقة/مصرفي: ${stats.cardSalesLyd} د.ل",
            "مبيعات آجل: ${stats.creditSalesLyd} د.ل",
            "المصروفات: -${stats.expensesLyd} د.ل",
            "المسحوبات: -${stats.withdrawalsLyd} د.ل",
            "--------------------------------",
            "النقد المتوقع بالدرج: ${stats.expectedDrawerCashLyd} د.ل",
            "--------------------------------",
            "تمت الطباعة بواسطة نظام المستقبل"
        )
        val bitmap = renderThermalBitmap(lines, widthPx = 384)
        sendBitmapEscPos(context, deviceAddress, bitmap)
    }

    fun printReceiptViaSystemPrintManager(
        context: Context,
        receipt: CheckoutResult,
        branchName: String
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val lines = buildReceiptLines(receipt, branchName)
        val bitmap = renderThermalBitmap(lines, widthPx = 560)
        val jobName = "FutureCafe_Receipt_${receipt.orderId}"

        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                private var pdfDoc: PrintedPdfDocument? = null

                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    pdfDoc = PrintedPdfDocument(context, newAttributes)
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    val doc = pdfDoc ?: return
                    val page = doc.startPage(0)
                    page.canvas.drawBitmap(bitmap, 24f, 24f, null)
                    doc.finishPage(page)
                    try {
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            doc.writeTo(out)
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.localizedMessage)
                    } finally {
                        doc.close()
                        pdfDoc = null
                    }
                }
            },
            null
        )
    }

    private fun buildReceiptLines(receipt: CheckoutResult, branchName: String): List<String> {
        val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")).format(Date())
        val payAr = when (receipt.paymentMethod) {
            "CARD" -> "بطاقة / مصرفي"
            "CREDIT" -> "آجل"
            "SPLIT" -> "دفع مقسم / مختلط"
            else -> "نقدي (كاش)"
        }
        val typeAr = OrderType.entries.firstOrNull { it.name == receipt.orderType }?.arabicTitle ?: "سفري"
        val tableStr = receipt.tableNumber?.let { " — طاولة $it" } ?: ""

        return buildList {
            add("كافيه المستقبل OS")
            add(branchName)
            add("فاتورة ضريبية مبسطة #${receipt.orderId}")
            add("--------------------------------")
            add("التاريخ: $dateStr")
            add("الكاشير: ${receipt.staffName ?: "النظام"}")
            add("نوع الطلب: $typeAr$tableStr")
            add("--------------------------------")
            receipt.summary.split("، ").forEach { itemLine ->
                add(itemLine.trim())
            }
            add("--------------------------------")
            if (receipt.paymentBreakdown.isNotBlank()) {
                add("تفصيل الدفع: ${receipt.paymentBreakdown}")
            }
            if (receipt.loyaltyPointsEarned > 0) {
                add("نقاط الولاء المكتسبة: +${receipt.loyaltyPointsEarned} نقطة")
            }
            add("الإجمالي الصافي: ${receipt.totalLyd} د.ل")
            add("طريقة الدفع: $payAr")
            add("--------------------------------")
            add("شكراً لزيارتكم كافيه المستقبل ☕")
        }
    }

    private fun renderThermalBitmap(lines: List<String>, widthPx: Int): Bitmap {
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = if (widthPx > 420) 26f else 22f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = if (widthPx > 420) 20f else 17f
            typeface = Typeface.DEFAULT
            textAlign = Paint.Align.RIGHT
        }

        val lineHeight = if (widthPx > 420) 32 else 27
        val heightPx = (lines.size * lineHeight + 56).coerceAtLeast(180)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        var y = 34f
        lines.forEachIndexed { idx, text ->
            if (idx <= 2 || idx == lines.lastIndex) {
                titlePaint.textAlign = Paint.Align.CENTER
                canvas.drawText(text, widthPx / 2f, y, if (idx == 0) titlePaint else bodyPaint.apply { textAlign = Paint.Align.CENTER })
                bodyPaint.textAlign = Paint.Align.RIGHT
            } else {
                canvas.drawText(text, widthPx - 12f, y, bodyPaint)
            }
            y += lineHeight
        }
        return bitmap
    }

    @SuppressLint("MissingPermission")
    private fun sendBitmapEscPos(
        context: Context,
        deviceAddress: String,
        bitmap: Bitmap
    ): Result<Unit> {
        if (!hasBluetoothPermission(context)) {
            return Result.failure(IllegalStateException("يرجى منح صلاحية البلوتوث أولاً"))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: return Result.failure(IllegalStateException("البلوتوث غير متاح"))
        val adapter = manager.adapter ?: return Result.failure(IllegalStateException("محول البلوتوث غير متاح"))
        val device: BluetoothDevice = adapter.getRemoteDevice(deviceAddress)
        adapter.cancelDiscovery()

        return try {
            device.createRfcommSocketToServiceRecord(SPP_UUID).use { socket ->
                socket.connect()
                val out = socket.outputStream
                // ESC @ Initialize printer
                out.write(byteArrayOf(0x1B, 0x40))
                // ESC a 1 Center align
                out.write(byteArrayOf(0x1B, 0x61, 0x01))
                // Raster bitmap GS v 0
                out.write(encodeEscPosRasterBitmap(bitmap))
                // Feed 4 lines & Partial cut
                out.write(byteArrayOf(0x1B, 0x64, 0x04))
                out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
                out.flush()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Encodes monochrome bitmap into ESC/POS GS v 0 raster graphics command bytes.
     */
    private fun encodeEscPosRasterBitmap(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val bytesPerRow = (width + 7) / 8
        val out = ByteArray(8 + bytesPerRow * height)
        out[0] = 0x1D // GS
        out[1] = 0x76 // v
        out[2] = 0x30 // 0
        out[3] = 0x00 // normal mode
        out[4] = (bytesPerRow and 0xFF).toByte()
        out[5] = ((bytesPerRow shr 8) and 0xFF).toByte()
        out[6] = (height and 0xFF).toByte()
        out[7] = ((height shr 8) and 0xFF).toByte()

        var offset = 8
        for (y in 0 until height) {
            for (byteIdx in 0 until bytesPerRow) {
                var b = 0
                for (bit in 0 until 8) {
                    val x = byteIdx * 8 + bit
                    if (x < width) {
                        val pixel = bitmap.getPixel(x, y)
                        val luminance = (Color.red(pixel) * 299 + Color.green(pixel) * 587 + Color.blue(pixel) * 114) / 1000
                        if (luminance < 160) {
                            b = b or (1 shl (7 - bit))
                        }
                    }
                }
                out[offset++] = b.toByte()
            }
        }
        return out
    }
}
