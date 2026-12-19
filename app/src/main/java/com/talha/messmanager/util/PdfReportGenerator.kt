package com.talha.messmanager.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.talha.messmanager.domain.BalanceStatus
import com.talha.messmanager.domain.MessSummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class ReportInfo(
    val messName: String,
    val managerName: String,
    val periodLabel: String,
    val fixedMeals: Double = 0.0
)

object PdfReportGenerator {

    private const val W = 595
    private const val H = 842
    private const val M = 28f
    private const val FOOTER_H = 30f
    private const val CW = W - 2 * M

    private val DARK = Color.parseColor("#2A0E61")
    private val PURPLE = Color.parseColor("#4A148C")
    private val LAVENDER = Color.parseColor("#EFE9FF")
    private val LAVENDER_LIGHT = Color.parseColor("#F8F5FF")
    private val BORDER = Color.parseColor("#C8B6F2")
    private val TEXT = Color.parseColor("#1A1033")
    private val MUTED = Color.parseColor("#5E5875")
    private val GREEN = Color.parseColor("#2E9E4F")
    private val RED = Color.parseColor("#D32F2F")
    private val BLUE = Color.parseColor("#3949D6")

    fun generate(context: Context, info: ReportInfo, summary: MessSummary): File {
        val doc = PdfDocument()
        val b = Builder(doc, info, summary)
        b.startPage()
        b.header()
        b.periodBar()
        b.overview()
        b.table()
        b.details()
        b.closing()
        b.endPage()

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.ENGLISH).format(Date())
        val file = File(dir, "Mess_Report_$stamp.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    // ---------------- helpers ----------------

    private fun paint(
        size: Float, color: Int, bold: Boolean = false, italic: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        textAlign = align
        typeface = Typeface.create(
            Typeface.DEFAULT,
            when {
                bold && italic -> Typeface.BOLD_ITALIC
                bold -> Typeface.BOLD
                italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
        )
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL; this.color = color
    }

    private fun stroke(color: Int, w: Float = 0.8f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; this.color = color; strokeWidth = w
    }

    private fun fit(text: String, p: Paint, maxW: Float): String {
        if (p.measureText(text) <= maxW) return text
        var t = text
        while (t.isNotEmpty() && p.measureText("$t…") > maxW) t = t.dropLast(1)
        return "$t…"
    }

    private fun fmt(v: Double): String {
        val x = if (abs(v) < 0.005) 0.0 else v
        return if (abs(x - Math.rint(x)) < 0.005) String.format(Locale.US, "%,.0f", x)
        else String.format(Locale.US, "%,.2f", x)
    }

    private fun signed(v: Double): String = when {
        abs(v) < 0.005 -> "0"
        v > 0 -> "+" + fmt(v)
        else -> fmt(v)
    }

    private fun tk(v: Double) = "৳" + fmt(v)

    private fun balanceWord(v: Double) = when {
        v > 0.005 -> "Receivable"
        v < -0.005 -> "Payable"
        else -> "Settled"
    }

    // ---------------- page builder ----------------

    private class Builder(
        val doc: PdfDocument,
        val info: ReportInfo,
        val s: MessSummary
    ) {
        private val mess = info.messName.trim().ifBlank { "My Mess" }
        private val manager = info.managerName.trim()
        private var pageNo = 0
        private lateinit var page: PdfDocument.Page
        private lateinit var c: Canvas
        private var y = 0f
        private val limit get() = H - FOOTER_H - 12f
        private val grand = s.members.sumOf { it.finalBalance }

        fun startPage() {
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create())
            c = page.canvas
            c.drawColor(Color.WHITE)
            footer()
            y = M
        }

        fun endPage() = doc.finishPage(page)

        private fun ensure(h: Float, onNew: () -> Unit = {}) {
            if (y + h > limit) {
                endPage(); startPage(); onNew()
            }
        }

        private fun footer() {
            c.drawRect(0f, H - FOOTER_H, W.toFloat(), H.toFloat(), fill(DARK))
            val base = H - FOOTER_H / 2 + 3f
            c.drawText(
                fit("$mess  |  Generated by Mess Manager", paint(9f, Color.WHITE, italic = true), 400f),
                M, base, paint(9f, Color.WHITE, italic = true)
            )
            c.drawText("Page $pageNo", W - M, base, paint(9f, Color.WHITE, align = Paint.Align.RIGHT))
        }

        // ---- header (shudhu prothom page) ----
        fun header() {
            val hh = 118f
            val path = Path().apply {
                moveTo(0f, 0f); lineTo(W.toFloat(), 0f); lineTo(W.toFloat(), hh - 24)
                quadTo(W / 2f, hh + 22, 0f, hh - 24); close()
            }
            c.drawPath(path, fill(DARK))

            val ic = stroke(Color.WHITE, 3f)
            c.drawLine(34f, 62f, 66f, 32f, ic); c.drawLine(66f, 32f, 98f, 62f, ic)
            c.drawRect(44f, 62f, 88f, 94f, ic)
            c.drawLine(60f, 70f, 60f, 90f, ic); c.drawLine(72f, 70f, 72f, 90f, ic)
            c.drawCircle(66f, 70f, 4f, fill(Color.WHITE))

            val cx = W / 2f + 40f
            var size = 26f
            var np = paint(size, Color.WHITE, bold = true, align = Paint.Align.CENTER)
            while (np.measureText(mess.uppercase()) > 380f && size > 12f) {
                size -= 1f
                np = paint(size, Color.WHITE, bold = true, align = Paint.Align.CENTER)
            }
            c.drawText(mess.uppercase(), cx, 52f, np)
            c.drawText(
                "Mess Account & Settlement Report", cx, 76f,
                paint(14f, Color.parseColor("#E4D9FF"), italic = true, align = Paint.Align.CENTER)
            )
            if (manager.isNotBlank()) {
                val tp = paint(11f, Color.WHITE, bold = true, align = Paint.Align.CENTER)
                val txt = fit("Manager: $manager", tp, 300f)
                val w = tp.measureText(txt) + 30f
                c.drawRoundRect(RectF(cx - w / 2, 86f, cx + w / 2, 106f), 10f, 10f, fill(PURPLE))
                c.drawText(txt, cx, 100f, tp)
            }
            y = hh + 12f
        }

        fun periodBar() {
            c.drawRoundRect(RectF(M, y, M + CW, y + 28f), 8f, 8f, fill(LAVENDER))
            c.drawText(
                fit("Report Period: ${info.periodLabel}", paint(13f, DARK, bold = true), CW - 20f),
                M + CW / 2, y + 19f, paint(13f, DARK, bold = true, align = Paint.Align.CENTER)
            )
            y += 28f + 14f
        }

        private fun sectionTitle(title: String, x: Float = M) {
            val p = paint(12f, Color.WHITE, bold = true)
            val w = p.measureText(title) + 32f
            c.drawRoundRect(RectF(x, y, x + w, y + 24f), 8f, 8f, fill(DARK))
            c.drawText(title, x + 16f, y + 16f, p)
            y += 24f
        }

        private fun card(x: Float, w: Float, label: String, value: String, valueColor: Int = DARK, sub: String? = null) {
            val h = 54f
            val r = RectF(x, y, x + w, y + h)
            c.drawRoundRect(r, 10f, 10f, fill(LAVENDER))
            c.drawRoundRect(r, 10f, 10f, stroke(BORDER))
            val cx = x + w / 2
            c.drawText(
                fit(label, paint(9f, MUTED, align = Paint.Align.CENTER), w - 8f),
                cx, y + 15f, paint(9f, MUTED, align = Paint.Align.CENTER)
            )
            val vp = paint(15f, valueColor, bold = true, align = Paint.Align.CENTER)
            c.drawText(fit(value, vp, w - 8f), cx, y + 34f, vp)
            sub?.let { c.drawText(it, cx, y + 47f, paint(9f, valueColor, align = Paint.Align.CENTER)) }
        }

        fun overview() {
            sectionTitle("Summary Overview")
            y += 6f
            val gap = 8f
            val w4 = (CW - gap * 3) / 4
            card(M, w4, "Total Members", s.totalMembers.toString())
            card(M + (w4 + gap), w4, "Total Meals", s.totalMeals.count(), DARK,
                if (s.totalGuestMeals > 0) "(incl. ${s.totalGuestMeals.count()} guest)" else null)
            card(M + (w4 + gap) * 2, w4, "Total Bazar", tk(s.totalBazar))
            card(M + (w4 + gap) * 3, w4, "Meal Rate", tk(s.mealRate))
            y += 54f + gap

            val w3 = (CW - gap * 2) / 3
            card(M, w3, "Total Deposits", tk(s.totalDeposits))
            card(M + (w3 + gap), w3, "Other Expenses", tk(s.totalOtherExpenses))
            val gc = when {
                grand > 0.005 -> GREEN
                grand < -0.005 -> RED
                else -> BLUE
            }
            card(M + (w3 + gap) * 2, w3, "Grand Total Balance", tk(abs(grand)), gc, "(${balanceWord(grand)})")
            y += 54f + 16f
        }

        // ---- member table ----
        // #, Name, B/L/D, Guest, Total, Food, Deposit, Other, Opening, Final, Status
        private val colW = floatArrayOf(20f, 80f, 54f, 30f, 38f, 58f, 52f, 50f, 52f, 63f, 42f)
        private val headerH = 34f
        private val rowH = 22f

        private fun tableHeader() {
            val heads = listOf(
                "#", "Member\nName", "Meals\n(B/L/D)", "Guest\nMeals", "Total\nMeals",
                "Food Cost\n(৳${fmt(s.mealRate)}/Meal)", "Deposit\n(৳)",
                "Other\nExpense", "Opening\nBalance", "Final\nBalance", "Status"
            )
            var x = M
            val hp = paint(8f, Color.WHITE, bold = true, align = Paint.Align.CENTER)
            heads.forEachIndexed { i, t ->
                c.drawRect(x, y, x + colW[i], y + headerH, fill(DARK))
                c.drawRect(x, y, x + colW[i], y + headerH, stroke(Color.parseColor("#6A4BB0"), 0.5f))
                val lines = t.split("\n")
                val total = lines.size * 10f
                lines.forEachIndexed { li, line ->
                    c.drawText(
                        fit(line, hp, colW[i] - 3f), x + colW[i] / 2,
                        y + (headerH - total) / 2 + 8f + li * 10f, hp
                    )
                }
                x += colW[i]
            }
            y += headerH
        }

        private fun cell(i: Int, x: Float, text: String, bold: Boolean = false, color: Int = TEXT, left: Boolean = false) {
            val p = paint(9f, color, bold = bold, align = if (left) Paint.Align.LEFT else Paint.Align.CENTER)
            val t = fit(text, p, colW[i] - 6f)
            val tx = if (left) x + 4f else x + colW[i] / 2
            c.drawText(t, tx, y + rowH / 2 + 3.2f, p)
        }

        fun table() {
            sectionTitle("Member-wise Settlement Details")
            y += 6f
            ensure(headerH + rowH * 2)
            tableHeader()

            s.members.forEachIndexed { idx, m ->
                ensure(rowH) { tableHeader() }
                var x = M
                val bg = if (idx % 2 == 0) Color.WHITE else LAVENDER_LIGHT
                colW.forEachIndexed { i, w ->
                    c.drawRect(x, y, x + w, y + rowH, fill(bg))
                    c.drawRect(x, y, x + w, y + rowH, stroke(BORDER, 0.5f))
                    x += w
                }
                x = M
                val statusColor = when (m.status) {
                    BalanceStatus.RECEIVABLE -> GREEN
                    BalanceStatus.PAYABLE -> RED
                    BalanceStatus.SETTLED -> BLUE
                }
                val statusText = when (m.status) {
                    BalanceStatus.RECEIVABLE -> "পাবে"
                    BalanceStatus.PAYABLE -> "দিবে"
                    BalanceStatus.SETTLED -> "সমান"
                }
                val vals = listOf(
                    (idx + 1).toString(), m.member.name,
                    "${m.breakfast.count()}/${m.lunch.count()}/${m.dinner.count()}",
                    if (m.guestMeals > 0) m.guestMeals.count() else "-",
                    m.totalMeals.count() + if (m.fixedApplied) "*" else "",
                    fmt(m.foodCost), fmt(m.deposit),
                    fmt(m.expenseShare), fmt(m.openingBalance), signed(m.finalBalance)
                )
                vals.forEachIndexed { i, v ->
                    cell(
                        i, x, v,
                        bold = (i == 1 || i == 9),
                        color = if (i == 9) statusColor else TEXT,
                        left = (i == 1)
                    )
                    x += colW[i]
                }
                val pw = colW[10] - 8f
                val pr = RectF(x + 4f, y + 4f, x + 4f + pw, y + rowH - 4f)
                c.drawRoundRect(pr, 4f, 4f, fill(statusColor))
                c.drawText(statusText, pr.centerX(), y + rowH / 2 + 3f,
                    paint(8f, Color.WHITE, bold = true, align = Paint.Align.CENTER))
                y += rowH
            }

            // total row
            ensure(rowH) { tableHeader() }
            var x = M
            colW.forEachIndexed { i, w ->
                c.drawRect(x, y, x + w, y + rowH, fill(LAVENDER))
                c.drawRect(x, y, x + w, y + rowH, stroke(BORDER, 0.5f))
                x += w
            }
            x = M
            val totals = listOf(
                "", "Total", "",
                if (s.totalGuestMeals > 0) s.totalGuestMeals.count() else "-",
                s.totalMeals.count(),
                fmt(s.members.sumOf { it.foodCost }),
                fmt(s.members.sumOf { it.deposit }),
                fmt(s.members.sumOf { it.expenseShare }),
                fmt(s.members.sumOf { it.openingBalance }),
                signed(grand), ""
            )
            totals.forEachIndexed { i, v ->
                if (v.isNotEmpty()) cell(i, x, v, bold = true, color = DARK, left = (i == 1))
                x += colW[i]
            }
            y += rowH + 16f
        }

        // ---- Detailed information + Final summary ----
        fun details() {
            ensure(230f)
            val gap = CW * 0.04f
            val colWd = (CW - gap) / 2
            val xL = M
            val xR = M + colWd + gap
            val top = y

            // left
            sectionTitle("Detailed Information", xL)
            val boxTop = y + 4f
            val rows = buildList {
                add("Mess Name" to mess)
                add("Manager Name" to manager.ifBlank { "-" })
                add("Total Members" to s.totalMembers.toString())
                add("Total Meals" to s.totalMeals.count())
                if (s.totalGuestMeals > 0)
                    add("Member Meals" to (s.totalMeals - s.totalGuestMeals).coerceAtLeast(0.0).count())
                if (s.fixedMeals > 0) add("Fixed Meal" to s.fixedMeals.count())
                if (s.totalGuestMeals > 0) add("Guest Meals" to s.totalGuestMeals.count())
                add("Total Bazar" to tk(s.totalBazar))
                add("Meal Rate" to tk(s.mealRate))
                add("Total Deposits" to tk(s.totalDeposits))
                add("Total Expenses" to tk(s.totalOtherExpenses))
            }
            val boxH = rows.size * 15f + 16f
            val box = RectF(xL, boxTop, xL + colWd, boxTop + boxH)
            c.drawRoundRect(box, 10f, 10f, fill(Color.WHITE))
            c.drawRoundRect(box, 10f, 10f, stroke(BORDER, 1f))
            val lp = paint(9.5f, TEXT, bold = true)
            val vp = paint(9.5f, TEXT)
            rows.forEachIndexed { i, (k, v) ->
                val by = boxTop + 17f + i * 15f
                c.drawText(k, xL + 10f, by, lp)
                c.drawText(":", xL + 92f, by, lp)
                c.drawText(fit(v, vp, colWd - 112f), xL + 102f, by, vp)
            }
            val leftBottom = boxTop + boxH

            // right
            y = top
            sectionTitle("Final Summary", xR)
            val gc = when {
                grand > 0.005 -> GREEN
                grand < -0.005 -> RED
                else -> BLUE
            }
            val bgc = when {
                grand > 0.005 -> Color.parseColor("#E8F7EC")
                grand < -0.005 -> Color.parseColor("#FDECEA")
                else -> Color.parseColor("#E8EBFD")
            }
            val fbTop = y + 4f
            val fb = RectF(xR, fbTop, xR + colWd, fbTop + 50f)
            c.drawRoundRect(fb, 10f, 10f, fill(bgc))
            c.drawRoundRect(fb, 10f, 10f, stroke(gc, 1f))
            c.drawText("Mess Balance: ${tk(abs(grand))}", xR + colWd / 2, fbTop + 22f,
                paint(14f, gc, bold = true, align = Paint.Align.CENTER))
            c.drawText("(${balanceWord(grand)})", xR + colWd / 2, fbTop + 39f,
                paint(11f, gc, bold = true, align = Paint.Align.CENTER))

            val notes = buildList {
                add("• Positive Balance = Member will get money")
                add("• Negative Balance = Member will give money")
                add("• Zero Balance = Account Settled")
                if (s.members.any { it.fixedApplied })
                    add("• * = Fixed meal applied (min ${s.fixedMeals.count()})")
                if (s.totalGuestMeals > 0)
                    add("• Guest meals are added to the host member's total")
                add("• Earlier deposits are included in Opening Balance")
            }
            val nbH = 24f + notes.size * 13f
            val nTop = fbTop + 50f + 8f
            val nb = RectF(xR, nTop, xR + colWd, nTop + nbH)
            c.drawRoundRect(nb, 10f, 10f, fill(LAVENDER))
            c.drawRoundRect(nb, 10f, 10f, stroke(BORDER, 1f))
            c.drawText("Note:", xR + 10f, nTop + 15f, paint(10f, TEXT, bold = true))
            val np = paint(8.5f, TEXT)
            notes.forEachIndexed { i, t ->
                c.drawText(fit(t, np, colWd - 24f), xR + 12f, nTop + 30f + i * 13f, np)
            }

            y = maxOf(leftBottom, nTop + nbH) + 18f
        }

        // ---- signature + generated time ----
        fun closing() {
            ensure(40f)
            y += 14f
            c.drawText("Manager Signature", M, y, paint(10f, TEXT, bold = true))
            c.drawLine(M + 100f, y + 2f, M + 240f, y + 2f, stroke(DARK, 1f))
            val stamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date())
            c.drawText("Generated on: $stamp", W - M, y, paint(9.5f, TEXT, bold = true, align = Paint.Align.RIGHT))
            y += 16f
        }
    }
}
