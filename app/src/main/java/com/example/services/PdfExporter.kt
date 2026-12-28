package com.example.services

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.CustomerType
import com.example.data.repository.CustomerDetailData
import java.io.File
import java.io.FileOutputStream

object PdfExporter {

    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private val TEAL = Color.rgb(15, 118, 110)
    private val TEAL_LIGHT = Color.rgb(240, 253, 250)
    private val GOLD = Color.rgb(245, 158, 11)
    private val TEXT_DARK = Color.rgb(15, 23, 42)
    private val TEXT_MUTED = Color.rgb(71, 85, 105)
    private val BORDER = Color.rgb(203, 213, 225)
    private val RED = Color.rgb(185, 28, 28)

    fun exportAndShareStatement(
        context: Context,
        shopName: String,
        shopPhone: String,
        currency: String,
        detail: CustomerDetailData
    ): Result<File> = runCatching {
        val file = generateStatementPdf(context, shopName, shopPhone, currency, detail)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "كشف حساب - ${detail.customer.name}")
            putExtra(
                Intent.EXTRA_TEXT,
                "كشف حساب العميل ${detail.customer.name} - الرصيد المتبقي: ${Formatters.money(detail.balance, currency)}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "مشاركة كشف الحساب PDF")
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(chooser)
        file
    }

    fun generateStatementPdf(
        context: Context,
        shopName: String,
        shopPhone: String,
        currency: String,
        detail: CustomerDetailData
    ): File {
        val cairoTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.cairo)
        }.getOrNull() ?: Typeface.DEFAULT

        val pdf = PdfDocument()
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = BORDER
            strokeWidth = 1f
        }

        fun ensureSpace(y: Float, needed: Float): Float {
            if (y + needed <= PAGE_HEIGHT - MARGIN) return y
            drawFooter(canvas, cairoTypeface, pageNumber)
            pdf.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
            return MARGIN + 10f
        }

        // Top Header Band
        fillPaint.color = TEAL
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 112f, fillPaint)
        fillPaint.color = GOLD
        canvas.drawRect(0f, 112f, PAGE_WIDTH.toFloat(), 118f, fillPaint)

        drawRtlText(
            canvas, shopName, PAGE_WIDTH - MARGIN, 22f, PAGE_WIDTH - 2 * MARGIN,
            cairoTypeface, 22f, Color.WHITE, bold = true
        )
        drawRtlText(
            canvas, "كشف حساب عميل - فاتورة تفصيلية", PAGE_WIDTH - MARGIN, 56f, PAGE_WIDTH - 2 * MARGIN,
            cairoTypeface, 12.5f, Color.rgb(204, 251, 241)
        )
        val metaLine = buildString {
            append("التاريخ: ")
            append(Formatters.date(System.currentTimeMillis()))
            if (shopPhone.isNotBlank()) {
                append("  |  هاتف: ")
                append(shopPhone)
            }
        }
        drawRtlText(
            canvas, metaLine, PAGE_WIDTH - MARGIN, 80f, PAGE_WIDTH - 2 * MARGIN,
            cairoTypeface, 10.5f, Color.rgb(240, 253, 250)
        )

        var y = 136f

        // Customer Box
        val customerBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f)
        fillPaint.color = TEAL_LIGHT
        canvas.drawRoundRect(customerBox, 10f, 10f, fillPaint)
        canvas.drawRoundRect(customerBox, 10f, 10f, strokePaint)

        val typeLabel = if (detail.customer.typeEnum == CustomerType.PHARMACY) "مريض صيدلية" else "عميل محل"
        drawRtlText(
            canvas, "العميل: ${detail.customer.name} ($typeLabel)",
            PAGE_WIDTH - MARGIN - 14f, y + 12f, PAGE_WIDTH - 2 * MARGIN - 28f,
            cairoTypeface, 13.5f, TEXT_DARK, bold = true
        )
        val phoneAddr = buildString {
            if (detail.customer.phone.isNotBlank()) append("الهاتف: ${detail.customer.phone}")
            if (detail.customer.address.isNotBlank()) {
                if (isNotEmpty()) append("   |   ")
                append("العنوان: ${detail.customer.address}")
            }
        }.ifEmpty { "لا توجد بيانات تواصل إضافية" }
        drawRtlText(
            canvas, phoneAddr,
            PAGE_WIDTH - MARGIN - 14f, y + 36f, PAGE_WIDTH - 2 * MARGIN - 28f,
            cairoTypeface, 10.5f, TEXT_MUTED
        )

        y += 84f

        // Summary KPI Row (3 boxes)
        val gap = 10f
        val boxWidth = (PAGE_WIDTH - 2 * MARGIN - 2 * gap) / 3f
        val kpis = listOf(
            Triple("الرصيد المتبقي", Formatters.money(detail.balance, currency), if (detail.balance > 0) RED else TEAL),
            Triple("إجمالي المسدد", Formatters.money(detail.totalPaid, currency), TEAL),
            Triple("إجمالي الديون", Formatters.money(detail.totalDebt, currency), TEXT_DARK)
        )
        kpis.forEachIndexed { idx, (label, value, color) ->
            val left = MARGIN + idx * (boxWidth + gap)
            val rect = RectF(left, y, left + boxWidth, y + 58f)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
            drawRtlText(
                canvas, label, rect.right - 10f, y + 10f, boxWidth - 20f,
                cairoTypeface, 9.5f, TEXT_MUTED
            )
            drawRtlText(
                canvas, value, rect.right - 10f, y + 29f, boxWidth - 20f,
                cairoTypeface, 13f, color, bold = true
            )
        }

        y += 78f

        // Debts & Items Section
        drawRtlText(
            canvas, "تفاصيل الديون والأصناف", PAGE_WIDTH - MARGIN, y, PAGE_WIDTH - 2 * MARGIN,
            cairoTypeface, 13.5f, TEAL, bold = true
        )
        y += 26f

        if (detail.debtsWithItems.isEmpty()) {
            drawRtlText(
                canvas, "لا توجد ديون مسجلة على هذا العميل.", PAGE_WIDTH - MARGIN, y,
                PAGE_WIDTH - 2 * MARGIN, cairoTypeface, 10.5f, TEXT_MUTED
            )
            y += 24f
        } else {
            detail.debtsWithItems.forEach { dwi ->
                val neededHeight = 52f + dwi.items.size * 20f
                y = ensureSpace(y, neededHeight.coerceAtMost(240f))

                fillPaint.color = Color.rgb(248, 250, 252)
                val headerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 28f)
                canvas.drawRoundRect(headerRect, 6f, 6f, fillPaint)
                canvas.drawRoundRect(headerRect, 6f, 6f, strokePaint)

                val status = when {
                    dwi.debt.isPaid -> "مدفوع"
                    dwi.debt.isOverdue() -> "متأخر"
                    else -> "متبقي ${Formatters.money(dwi.debt.remainingAmount, currency)}"
                }
                val headerText = "بتاريخ ${Formatters.date(dwi.debt.createdAt)}  —  المبلغ: ${Formatters.money(dwi.debt.totalAmount, currency)}  ($status)"
                drawRtlText(
                    canvas, headerText, PAGE_WIDTH - MARGIN - 10f, y + 6f,
                    PAGE_WIDTH - 2 * MARGIN - 20f, cairoTypeface, 10f, TEXT_DARK, bold = true
                )
                y += 32f

                if (dwi.items.isNotEmpty()) {
                    dwi.items.forEach { item ->
                        y = ensureSpace(y, 20f)
                        val expText = item.expiryDate?.let { " | انتهاء: ${Formatters.date(it)}" }.orEmpty()
                        val line = "• ${item.name}  (${Formatters.quantity(item.quantity)} × ${Formatters.money(item.unitPrice)})$expText  =  ${Formatters.money(item.lineTotal, currency)}"
                        drawRtlText(
                            canvas, line, PAGE_WIDTH - MARGIN - 14f, y,
                            PAGE_WIDTH - 2 * MARGIN - 28f, cairoTypeface, 9.5f, TEXT_MUTED
                        )
                        y += 18f
                    }
                }
                if (dwi.debt.notes.isNotBlank()) {
                    y = ensureSpace(y, 18f)
                    drawRtlText(
                        canvas, "ملاحظة: ${dwi.debt.notes}", PAGE_WIDTH - MARGIN - 14f, y,
                        PAGE_WIDTH - 2 * MARGIN - 28f, cairoTypeface, 9f, TEXT_MUTED
                    )
                    y += 16f
                }
                y += 8f
            }
        }

        // Payments History Section
        y = ensureSpace(y + 10f, 60f)
        drawRtlText(
            canvas, "سجل الدفعات المسددة", PAGE_WIDTH - MARGIN, y, PAGE_WIDTH - 2 * MARGIN,
            cairoTypeface, 13.5f, TEAL, bold = true
        )
        y += 26f

        if (detail.payments.isEmpty()) {
            drawRtlText(
                canvas, "لم يتم تسجيل دفعات بعد.", PAGE_WIDTH - MARGIN, y,
                PAGE_WIDTH - 2 * MARGIN, cairoTypeface, 10.5f, TEXT_MUTED
            )
            y += 20f
        } else {
            detail.payments.forEach { p ->
                y = ensureSpace(y, 24f)
                val note = if (p.note.isNotBlank()) " — ${p.note}" else ""
                val line = "✓ ${Formatters.date(p.createdAt)}  |  ${Formatters.money(p.amount, currency)}  |  ${p.methodEnum.labelAr}$note"
                drawRtlText(
                    canvas, line, PAGE_WIDTH - MARGIN - 10f, y,
                    PAGE_WIDTH - 2 * MARGIN - 20f, cairoTypeface, 10f, TEXT_DARK
                )
                y += 20f
            }
        }

        drawFooter(canvas, cairoTypeface, pageNumber)
        pdf.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = detail.customer.name.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(24)
        val outFile = File(dir, "statement_${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    private fun drawFooter(canvas: Canvas, typeface: Typeface, pageNumber: Int) {
        val linePaint = Paint().apply { color = BORDER; strokeWidth = 0.8f }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 34f, linePaint)
        drawRtlText(
            canvas,
            "تم الإصدار بواسطة تطبيق دفتر الديون الذكي  •  صفحة $pageNumber",
            PAGE_WIDTH - MARGIN,
            PAGE_HEIGHT - 28f,
            PAGE_WIDTH - 2 * MARGIN,
            typeface,
            8.5f,
            TEXT_MUTED
        )
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        rightX: Float,
        topY: Float,
        width: Float,
        typeface: Typeface,
        sizeSp: Float,
        color: Int,
        bold: Boolean = false
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = sizeSp
            this.typeface = if (bold) Typeface.create(typeface, Typeface.BOLD) else typeface
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(rightX - width, topY)
        layout.draw(canvas)
        canvas.restore()
    }
}
