package com.example.reelcounter

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate

class MainActivity : Activity() {
    private var dark = true
    private var bg = 0
    private var card = 0
    private var txt = 0
    private var sub = 0
    private val accent = Color.parseColor("#FF6D00")

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    @Suppress("DEPRECATION")
    private fun render() {
        dark = Store.dark(this)
        bg = if (dark) Color.parseColor("#121212") else Color.parseColor("#F2F2F2")
        card = if (dark) Color.parseColor("#1E1E1E") else Color.WHITE
        txt = if (dark) Color.WHITE else Color.parseColor("#111111")
        sub = if (dark) Color.parseColor("#AAAAAA") else Color.parseColor("#666666")

        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility =
            if (dark) 0 else (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)

        val today = LocalDate.now()
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(40), dp(16), dp(32))

        // ---- header ----
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val title = tv("🎬 Reel Counter", 24f, txt, true)
        header.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val themeBtn = Button(this)
        themeBtn.text = if (dark) "☀️ Light" else "🌙 Dark"
        themeBtn.setOnClickListener {
            Store.setDark(this, !dark)
            render()
        }
        header.addView(themeBtn)
        root.addView(header)

        // ---- today card ----
        val c1 = card()
        c1.addView(tv("Aaj", 14f, sub, false))
        c1.addView(tv("${Store.count(this, today)} reels", 34f, accent, true))
        c1.addView(tv("⏱ ${Store.fmt(Store.millis(this, today))} time spent", 16f, txt, false))
        val lr = Store.limitReels(this)
        val lm = Store.limitMin(this)
        val limTxt = if (lr == 0 && lm == 0) "Limit set nahi hai"
        else "Limit: " + (if (lr > 0) "$lr reels" else "—") + " / " + (if (lm > 0) "$lm min" else "—")
        c1.addView(tv(limTxt, 13f, sub, false))
        root.addView(c1)

        // ---- streak card ----
        val c2 = card()
        c2.addView(tv("🔥 Streak", 14f, sub, false))
        if (lr == 0 && lm == 0) {
            c2.addView(tv("Neeche limit set karo, streak shuru ho jayegi", 15f, txt, false))
        } else {
            c2.addView(tv("${Store.streak(this)} din", 30f, accent, true))
            c2.addView(tv("Best: ${Store.best(this)} din", 13f, sub, false))
            val lvl = Store.level(this)
            if (lvl == 2) c2.addView(tv("Aaj limit cross ho gayi, streak tut gayi", 13f, Color.parseColor("#E53935"), false))
        }
        root.addView(c2)

        // ---- last 7 days chart ----
        val c3 = card()
        c3.addView(tv("Pichhle 7 din (reels)", 14f, sub, false))
        val labels = ArrayList<String>()
        val values = ArrayList<Int>()
        for (i in 6 downTo 0) {
            val d = today.minusDays(i.toLong())
            labels.add(d.dayOfWeek.name.take(3))
            values.add(Store.count(this, d))
        }
        val chart = BarChart(this, labels, values, accent, sub, lr)
        c3.addView(chart, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(190)))
        root.addView(c3)

        // ---- comparisons ----
        val c4 = card()
        c4.addView(tv("Analytics", 14f, sub, false))
        val yest = today.minusDays(1)
        c4.addView(row("Aaj", "${Store.count(this, today)} reels • ${Store.fmt(Store.millis(this, today))}"))
        c4.addView(row("Kal", "${Store.count(this, yest)} reels • ${Store.fmt(Store.millis(this, yest))}"))

        val wk = sumRange(today.minusDays(6), today)
        val pwk = sumRange(today.minusDays(13), today.minusDays(7))
        c4.addView(row("Ye hafta (7 din)", "${wk.first} reels • ${Store.fmt(wk.second)}"))
        c4.addView(row("Pichhla hafta", "${pwk.first} reels • ${Store.fmt(pwk.second)}"))
        c4.addView(tv(change(wk.first, pwk.first), 13f, changeColor(wk.first, pwk.first), true))

        val monthStart = today.withDayOfMonth(1)
        val pmStart = monthStart.minusMonths(1)
        val mo = sumRange(monthStart, today)
        // same number of days of last month for a fair comparison
        val cand = pmStart.plusDays((today.dayOfMonth - 1).toLong())
        val pmEnd = if (cand.isBefore(monthStart)) cand else monthStart.minusDays(1)
        val pmo = sumRange(pmStart, pmEnd)
        c4.addView(row("Is mahine", "${mo.first} reels • ${Store.fmt(mo.second)}"))
        c4.addView(row("Pichhla mahina (same din tak)", "${pmo.first} reels • ${Store.fmt(pmo.second)}"))
        c4.addView(tv(change(mo.first, pmo.first), 13f, changeColor(mo.first, pmo.first), true))
        root.addView(c4)

        // ---- total ----
        val c5 = card()
        c5.addView(tv("Ab tak total", 14f, sub, false))
        val totalMs = Store.totalMillis(this)
        c5.addView(tv(String.format("%.1f ghante", totalMs / 3600000.0), 28f, accent, true))
        c5.addView(tv("${Store.totalReels(this)} reels dekhi", 14f, txt, false))
        root.addView(c5)

        // ---- limits ----
        val c6 = card()
        c6.addView(tv("⚙️ Daily limit (0 = off)", 14f, sub, false))
        val etReels = field("Max reels / din", lr)
        val etMin = field("Max minutes / din", lm)
        c6.addView(etReels)
        c6.addView(etMin)
        val save = Button(this)
        save.text = "Save limit"
        save.setOnClickListener {
            val r = etReels.text.toString().toIntOrNull() ?: 0
            val m = etMin.text.toString().toIntOrNull() ?: 0
            Store.setLimits(this, maxOf(r, 0), maxOf(m, 0))
            Toast.makeText(this, "Limit save ho gayi", Toast.LENGTH_SHORT).show()
            render()
        }
        c6.addView(save)
        c6.addView(tv("Limit ke 80% par warning aayegi. Limit cross hui to streak tut jayegi.", 12f, sub, false))
        root.addView(c6)

        // ---- enable ----
        val enable = Button(this)
        enable.text = "Enable Reel Counter"
        enable.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        root.addView(enable)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bg)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun sumRange(from: LocalDate, to: LocalDate): Pair<Int, Long> {
        var r = 0
        var t = 0L
        var d = from
        while (!d.isAfter(to)) {
            r += Store.count(this, d)
            t += Store.millis(this, d)
            d = d.plusDays(1)
        }
        return Pair(r, t)
    }

    private fun change(now: Int, prev: Int): String {
        if (prev == 0) return "Pichhle period ka data nahi hai"
        val pct = (now - prev) * 100 / prev
        return if (pct > 0) "▲ $pct% zyada" else if (pct < 0) "▼ ${-pct}% kam" else "Barabar"
    }

    private fun changeColor(now: Int, prev: Int): Int =
        if (now > prev) Color.parseColor("#E53935") else Color.parseColor("#43A047")

    private fun tv(s: String, size: Float, color: Int, bold: Boolean): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, android.graphics.Typeface.BOLD)
        t.setPadding(0, dp(2), 0, dp(2))
        return t
    }

    private fun row(left: String, right: String): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.setPadding(0, dp(4), 0, dp(4))
        r.addView(tv(left, 14f, sub, false), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val rt = tv(right, 14f, txt, true)
        rt.gravity = Gravity.END
        r.addView(rt, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return r
    }

    private fun card(): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.VERTICAL
        l.setPadding(dp(16), dp(14), dp(16), dp(14))
        val g = GradientDrawable()
        g.setColor(card)
        g.cornerRadius = dp(16).toFloat()
        l.background = g
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(12)
        l.layoutParams = lp
        return l
    }

    private fun field(hint: String, value: Int): EditText {
        val e = EditText(this)
        e.hint = hint
        e.inputType = InputType.TYPE_CLASS_NUMBER
        e.setTextColor(txt)
        e.setHintTextColor(sub)
        if (value > 0) e.setText(value.toString())
        return e
    }

    private class BarChart(
        ctx: Context,
        val labels: List<String>,
        val values: List<Int>,
        val barColor: Int,
        val textColor: Int,
        val limit: Int
    ) : View(ctx) {
        private val density = ctx.resources.displayMetrics.density
        private val bar = Paint(Paint.ANTI_ALIAS_FLAG)
        private val text = Paint(Paint.ANTI_ALIAS_FLAG)
        private val line = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            bar.color = barColor
            text.color = textColor
            text.textSize = 11f * density
            text.textAlign = Paint.Align.CENTER
            line.color = Color.parseColor("#E53935")
            line.strokeWidth = 1.5f * density

            val topPad = 22f * density
            val bottomPad = 22f * density
            val chartH = h - topPad - bottomPad
            val max = maxOf(values.maxOrNull() ?: 0, limit, 1)
            val slot = w / values.size

            for (i in values.indices) {
                val bh = chartH * values[i] / max
                val left = i * slot + slot * 0.2f
                val right = i * slot + slot * 0.8f
                val top = topPad + chartH - bh
                canvas.drawRoundRect(RectF(left, top, right, topPad + chartH), 8f, 8f, bar)
                canvas.drawText(values[i].toString(), i * slot + slot / 2, top - 4f * density, text)
                canvas.drawText(labels[i], i * slot + slot / 2, h - 5f * density, text)
            }
            if (limit > 0) {
                val y = topPad + chartH - chartH * limit / max
                canvas.drawLine(0f, y, w, y, line)
            }
        }
    }
}
