package com.lawfirm.manager.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.lawfirm.manager.R
import com.lawfirm.manager.data.CaseEntity
import com.lawfirm.manager.data.DocumentEntity
import com.lawfirm.manager.data.PaymentEntity
import com.lawfirm.manager.data.SessionEntity
import java.io.File

/** Generates a one-click Arabic (RTL) case report PDF using the platform PdfDocument. */
object PdfReport {
    private const val W = 595
    private const val H = 842
    private const val M = 40
    private val NAVY = Color.parseColor("#1A237E")
    private val GOLD = Color.parseColor("#C5A059")

    fun generate(
        ctx: Context, c: CaseEntity, sessions: List<SessionEntity>,
        payments: List<PaymentEntity>, docs: List<DocumentEntity>
    ): File {
        val regular = ResourcesCompat.getFont(ctx, R.font.tajawal_regular) ?: Typeface.DEFAULT
        val bold = ResourcesCompat.getFont(ctx, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        val pdf = PdfDocument()
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var canvas = android.graphics.Canvas()
        var y = 0f

        fun newPage() {
            page?.let { pdf.finishPage(it) }
            pageNo++
            val p = pdf.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create())
            page = p; canvas = p.canvas; y = M.toFloat()
        }

        fun text(s: String, size: Float, isBold: Boolean = false, color: Int = Color.BLACK, gap: Float = 6f) {
            if (s.isBlank()) return
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = if (isBold) bold else regular }
            val layout = StaticLayout.Builder.obtain(s, 0, s.length, tp, W - 2 * M)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1f).build()
            for (i in 0 until layout.lineCount) {
                val top = layout.getLineTop(i); val bottom = layout.getLineBottom(i)
                if (y + (bottom - top) > H - M) newPage()
                canvas.save()
                canvas.translate(M.toFloat(), y - top)
                canvas.clipRect(0f, top.toFloat(), (W - 2 * M).toFloat(), bottom.toFloat())
                layout.draw(canvas)
                canvas.restore()
                y += (bottom - top)
            }
            y += gap
        }

        fun rule() {
            if (y + 10 > H - M) newPage()
            canvas.drawRect(M.toFloat(), y, (W - M).toFloat(), y + 1.2f, Paint().apply { color = GOLD })
            y += 10f
        }

        newPage()
        canvas.drawRect(0f, 0f, W.toFloat(), 78f, Paint().apply { color = NAVY })
        canvas.drawRect(0f, 78f, W.toFloat(), 82f, Paint().apply { color = GOLD })
        y = 22f
        text("تقرير قضية", 22f, true, Color.WHITE, 2f)
        text("رقم ${c.caseNumber} – ${c.caseType}", 13f, false, Color.WHITE, 0f)
        y = 104f

        text("بيانات القضية", 16f, true, NAVY); rule()
        listOf(
            "رقم القضية: ${c.caseNumber}", "نوع القضية: ${c.caseType}", "المحكمة: ${c.court}", "الدائرة: ${c.circuit}",
            "الموكّل: ${c.clientName} (${c.clientRole})", "الخصم: ${c.opponentName}",
            "الحالة: ${if (c.isClosed) "مغلقة" else "متداولة"}",
            c.deadlineDate?.let { "ميعاد إجرائي: ${c.deadlineLabel ?: ""} – ${Fmt.date(it)}" } ?: "",
            if (c.notes.isNotBlank()) "ملاحظات: ${c.notes}" else ""
        ).forEach { text(it, 12f) }

        y += 6f
        text("سجل الجلسات", 16f, true, NAVY); rule()
        if (sessions.isEmpty()) text("لا توجد جلسات مسجلة", 12f)
        sessions.sortedBy { it.date }.forEach { s ->
            text("جلسة ${Fmt.dateLong(s.date)}${if (s.timeText.isNotBlank()) " – ${s.timeText}" else ""}", 13f, true, GOLD, 2f)
            text("ما تم في الجلسة: ${s.happened.ifBlank { "—" }}", 12f, gap = 2f)
            text("المطلوب للجلسة القادمة: ${s.requiredNext.ifBlank { "—" }}", 12f, gap = 10f)
        }

        y += 6f
        text("الحساب المالي", 16f, true, NAVY); rule()
        val received = payments.sumOf { it.amount }
        text("الأتعاب المتفق عليها: ${Fmt.money(c.agreedFee)}", 12f, gap = 2f)
        text("المحصّل: ${Fmt.money(received)}", 12f, gap = 2f)
        text("المتبقي: ${Fmt.money(c.agreedFee - received)}", 13f, true, gap = 8f)
        payments.sortedBy { it.date }.forEach { text("${Fmt.date(it.date)} – ${Fmt.money(it.amount)} ${it.note}", 11f, gap = 2f) }

        y += 8f
        text("المستندات المرفقة", 16f, true, NAVY); rule()
        if (docs.isEmpty()) text("لا توجد مستندات", 12f)
        docs.forEach { text("• [${it.category}] ${it.name}", 12f, gap = 2f) }

        page?.let { pdf.finishPage(it) }
        val dir = File(ctx.cacheDir, "reports").apply { mkdirs() }
        val out = File(dir, "case_${c.caseNumber.filter { ch -> ch.isLetterOrDigit() }.ifEmpty { c.id.toString() }}.pdf")
        out.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        return out
    }
}
