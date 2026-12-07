package com.example.reelcounter

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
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
    private var border = 0
    private var txt = 0
    private var sub = 0
    private var chip = 0
    private val orange = Color.parseColor("#FF8A00")
    private val pink = Color.parseColor("#E91E63")
    private val accent = Color.parseColor("#FF6D00")

    private var scrollView: ScrollView? = null
    private var spin: ObjectAnimator? = null

    private val icons = listOf(
        "🎬", "📱", "🔥", "⏱️", "🚫", "👀",
        "🧠", "💀", "🎯", "⚡", "🌙", "⭐",
        "🚀", "🦄", "🐼", "🦊", "🐸", "🍿",
        "🎮", "🎧", "💎", "👑", "❤️", "💪",
        "🌈", "☠️", "👻", "🤖", "🧿", "🛑"
    )
    private val bubbleColors = listOf(
        "#000000", "#E91E63", "#2962FF", "#00C853", "#AA00FF", "#FF6D00"
    )

    private val iconCells = ArrayList<Pair<String, TextView>>()
    private val colorCells = ArrayList<Pair<Int, View>>()
    private var preview: TextView? = null

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onPause() {
        super.onPause()
        spin?.cancel()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    @Suppress("DEPRECATION")
    private fun render() {
        spin?.cancel()
        iconCells.clear()
        colorCells.clear()

        dark = Store.dark(this)
        bg = Color.parseColor(if (dark) "#0E0E16" else "#F1F2F8")
        card = Color.parseColor(if (dark) "#191925" else "#FFFFFF")
        border = Color.parseColor(if (dark) "#2A2A3A" else "#E4E6F0")
        chip = Color.parseColor(if (dark) "#242434" else "#EEF0F8")
        txt = if (dark) Color.WHITE else Color.parseColor("#111118")
        sub = Color.parseColor(if (dark) "#9A9AB0" else "#666680")

        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility =
            if (dark) 0 else (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)

        val keepY = scrollView?.scrollY ?: 0
        val today = LocalDate.now()
        val lr = Store.limitReels(this)
        val lm = Store.limitMin(this)
        val count = Store.count(this, today)
        val ms = Store.millis(this, today)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(44), dp(16), dp(40))
        root.clipChildren = false
        root.clipToPadding = false

        // ================= header =================
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.addView(
            tv("Reel Counter", 26f, txt, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        val themeBtn = TextView(this)
        themeBtn.text = if (dark) "☀️" else "🌙"
        themeBtn.textSize = 22f
        themeBtn.gravity = Gravity.CENTER
        themeBtn.background = roundBg(chip, dp(22), border)
        themeBtn.elevation = dp(4).toFloat()
        themeBtn.setOnClickListener {
            Store.setDark(this, !dark)
            render()
        }
        press(themeBtn)
        header.addView(themeBtn, LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(header)

        // ================= hero (3D tilt + spinning icon) =================
        val hero = LinearLayout(this)
        hero.orientation = LinearLayout.VERTICAL
        hero.setPadding(dp(22), dp(20), dp(22), dp(20))
        val hg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(orange, pink))
        hg.cornerRadius = dp(28).toFloat()
        hg.setStroke(dp(1), Color.argb(110, 255, 255, 255))
        hero.background = hg
        hero.elevation = dp(16).toFloat()
        hero.cameraDistance = resources.displayMetrics.density * 9000f
        val hlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        hlp.topMargin = dp(18)
        hero.layoutParams = hlp

        val heroTop = LinearLayout(this)
        heroTop.orientation = LinearLayout.HORIZONTAL
        heroTop.gravity = Gravity.CENTER_VERTICAL
        val heroLeft = LinearLayout(this)
        heroLeft.orientation = LinearLayout.VERTICAL
        heroLeft.addView(tv("AAJ KI REELS", 12f, Color.argb(220, 255, 255, 255), true))
        val big = tv("0", 62f, Color.WHITE, true)
        big.setShadowLayer(dp(6).toFloat(), 0f, dp(3).toFloat(), Color.argb(90, 0, 0, 0))
        heroLeft.addView(big)
        heroTop.addView(heroLeft, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val bigIcon = TextView(this)
        bigIcon.text = Store.icon(this)
        bigIcon.textSize = 52f
        bigIcon.gravity = Gravity.CENTER
        bigIcon.cameraDistance = resources.displayMetrics.density * 9000f
        heroTop.addView(bigIcon, LinearLayout.LayoutParams(dp(84), dp(84)))
        hero.addView(heroTop)

        hero.addView(tv("⏱  ${Store.fmt(ms)} time spent", 15f, Color.WHITE, false))

        if (lr > 0 || lm > 0) {
            var f = 0f
            if (lr > 0) f = maxOf(f, count.toFloat() / lr)
            if (lm > 0) f = maxOf(f, ms.toFloat() / (lm * 60000f))
            val pb = Progress(this, f.coerceIn(0f, 1f))
            val plp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10))
            plp.topMargin = dp(14)
            hero.addView(pb, plp)
            val pct = (f * 100).toInt()
            hero.addView(
                tv(if (pct > 100) "Limit cross ho gayi 🔥" else "Limit ka $pct% use hua", 12f, Color.argb(230, 255, 255, 255), false)
            )
        } else {
            hero.addView(tv("Neeche limit set karo 👇", 12f, Color.argb(230, 255, 255, 255), false))
        }

        hero.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    val nx = ((e.x / v.width - 0.5f) * 2f).coerceIn(-1f, 1f)
                    val ny = ((e.y / v.height - 0.5f) * 2f).coerceIn(-1f, 1f)
                    v.rotationY = nx * 14f
                    v.rotationX = -ny * 14f
                    v.scaleX = 0.98f
                    v.scaleY = 0.98f
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().rotationX(0f).rotationY(0f).scaleX(1f).scaleY(1f).setDuration(260).start()
                }
            }
            true
        }
        root.addView(hero)

        val counter = ValueAnimator.ofInt(0, count)
        counter.duration = 700
        counter.addUpdateListener { big.text = (it.animatedValue as Int).toString() }
        counter.start()

        val sp = ObjectAnimator.ofFloat(bigIcon, "rotationY", 0f, 360f)
        sp.duration = 4500
        sp.repeatCount = ValueAnimator.INFINITE
        sp.interpolator = LinearInterpolator()
        sp.start()
        spin = sp

        // ================= streak + best =================
        val rowS = LinearLayout(this)
        rowS.orientation = LinearLayout.HORIZONTAL
        val sc = mini("🔥 Streak", if (lr == 0 && lm == 0) "—" else "${Store.streak(this)} din", accent)
        val bc = mini("🏆 Best", if (lr == 0 && lm == 0) "—" else "${Store.best(this)} din", Color.parseColor("#FFB300"))
        val l1 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        l1.topMargin = dp(14)
        l1.marginEnd = dp(7)
        val l2 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        l2.topMargin = dp(14)
        l2.marginStart = dp(7)
        rowS.addView(sc, l1)
        rowS.addView(bc, l2)
        root.addView(rowS)
        if (Store.level(this) == 2) {
            root.addView(tv("Aaj limit cross ho gayi, streak tut gayi 😔", 13f, Color.parseColor("#E53935"), true))
        }

        // ================= chart =================
        val c3 = card()
        c3.addView(tv("📊 Pichhle 7 din", 15f, txt, true))
        val labels = ArrayList<String>()
        val values = ArrayList<Int>()
        for (i in 6 downTo 0) {
            val d = today.minusDays(i.toLong())
            labels.add(d.dayOfWeek.name.take(3))
            values.add(Store.count(this, d))
        }
        c3.addView(
            BarChart(this, labels, values, orange, pink, sub, lr),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(200))
        )
        root.addView(c3)

        // ================= analytics =================
        val c4 = card()
        c4.addView(tv("📈 Analytics", 15f, txt, true))
        val yest = today.minusDays(1)
        c4.addView(row("Aaj", "$count reels • ${Store.fmt(ms)}"))
        c4.addView(row("Kal", "${Store.count(this, yest)} reels • ${Store.fmt(Store.millis(this, yest))}"))
        c4.addView(divider())
        val wk = sumRange(today.minusDays(6), today)
        val pwk = sumRange(today.minusDays(13), today.minusDays(7))
        c4.addView(row("Ye hafta", "${wk.first} reels • ${Store.fmt(wk.second)}"))
        c4.addView(row("Pichhla hafta", "${pwk.first} reels • ${Store.fmt(pwk.second)}"))
        c4.addView(pill(change(wk.first, pwk.first), changeColor(wk.first, pwk.first)))
        c4.addView(divider())
        val monthStart = today.withDayOfMonth(1)
        val pmStart = monthStart.minusMonths(1)
        val mo = sumRange(monthStart, today)
        val cand = pmStart.plusDays((today.dayOfMonth - 1).toLong())
        val pmEnd = if (cand.isBefore(monthStart)) cand else monthStart.minusDays(1)
        val pmo = sumRange(pmStart, pmEnd)
        c4.addView(row("Is mahine", "${mo.first} reels • ${Store.fmt(mo.second)}"))
        c4.addView(row("Pichhla mahina", "${pmo.first} reels • ${Store.fmt(pmo.second)}"))
        c4.addView(pill(change(mo.first, pmo.first), changeColor(mo.first, pmo.first)))
        root.addView(c4)

        // ================= total =================
        val rowT = LinearLayout(this)
        rowT.orientation = LinearLayout.HORIZONTAL
        val t1 = mini("⏳ Total time", String.format("%.1f ghante", Store.totalMillis(this) / 3600000.0), pink)
        val t2 = mini("🎞 Total reels", "${Store.totalReels(this)}", orange)
        val m1 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        m1.topMargin = dp(14)
        m1.marginEnd = dp(7)
        val m2 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        m2.topMargin = dp(14)
        m2.marginStart = dp(7)
        rowT.addView(t1, m1)
        rowT.addView(t2, m2)
        root.addView(rowT)

        // ================= customise overlay =================
        val c5 = card()
        c5.addView(tv("🎨 Screen wala logo", 15f, txt, true))
        c5.addView(tv("Reels dekhte waqt jo bubble dikhta hai", 12f, sub, false))

        val pv = TextView(this)
        pv.textSize = 17f
        pv.setTypeface(pv.typeface, Typeface.BOLD)
        pv.setTextColor(Color.WHITE)
        pv.setPadding(dp(18), dp(8), dp(18), dp(8))
        pv.elevation = dp(6).toFloat()
        preview = pv
        val pvlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        pvlp.topMargin = dp(10)
        pvlp.bottomMargin = dp(8)
        c5.addView(pv, pvlp)

        for (chunk in icons.chunked(6)) {
            val r = LinearLayout(this)
            r.orientation = LinearLayout.HORIZONTAL
            for (ic in chunk) {
                val cell = TextView(this)
                cell.text = ic
                cell.textSize = 24f
                cell.gravity = Gravity.CENTER
                cell.setOnClickListener {
                    Store.setIcon(this, ic)
                    refreshPicker()
                }
                press(cell)
                val clp = LinearLayout.LayoutParams(0, dp(48), 1f)
                clp.setMargins(dp(3), dp(3), dp(3), dp(3))
                r.addView(cell, clp)
                iconCells.add(Pair(ic, cell))
            }
            c5.addView(r)
        }

        c5.addView(tv("Bubble ka colour", 13f, sub, false))
        val cr = LinearLayout(this)
        cr.orientation = LinearLayout.HORIZONTAL
        cr.setPadding(0, dp(6), 0, dp(2))
        for (hex in bubbleColors) {
            val col = Color.parseColor(hex)
            val dot = View(this)
            dot.setOnClickListener {
                Store.setBubbleColor(this, col)
                refreshPicker()
            }
            press(dot)
            val dlp = LinearLayout.LayoutParams(dp(38), dp(38))
            dlp.marginEnd = dp(10)
            cr.addView(dot, dlp)
            colorCells.add(Pair(col, dot))
        }
        c5.addView(cr)
        root.addView(c5)
        refreshPicker()

        // ================= limits =================
        val c6 = card()
        c6.addView(tv("⚙️ Daily limit (0 = off)", 15f, txt, true))
        val etReels = field("Max reels / din", lr)
        val etMin = field("Max minutes / din", lm)
        c6.addView(etReels)
        c6.addView(etMin)
        val save = btn("Save limit", orange, pink) {
            val r = etReels.text.toString().toIntOrNull() ?: 0
            val m = etMin.text.toString().toIntOrNull() ?: 0
            Store.setLimits(this, maxOf(r, 0), maxOf(m, 0))
            Toast.makeText(this, "Limit save ho gayi ✅", Toast.LENGTH_SHORT).show()
            render()
        }
        c6.addView(save)
        c6.addView(tv("Limit ke 80% par warning aayegi. Limit cross hui to streak tut jayegi.", 12f, sub, false))
        root.addView(c6)

        // ================= enable =================
        val enable = btn("Enable Reel Counter", Color.parseColor("#3D5AFE"), Color.parseColor("#7C4DFF")) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        val elp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
        elp.topMargin = dp(18)
        root.addView(enable, elp)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bg)
        scroll.clipChildren = false
        scroll.addView(root)
        scrollView = scroll
        setContentView(scroll)
        scroll.post { scroll.scrollTo(0, keepY) }
    }

    private fun refreshPicker() {
        val cur = Store.icon(this)
        val curCol = Store.bubbleColor(this)
        for ((ic, cell) in iconCells) {
            cell.background = if (ic == cur) roundBg(Color.argb(60, 255, 109, 0), dp(14), accent, dp(2))
            else roundBg(chip, dp(14), border)
        }
        for ((col, dot) in colorCells) {
            val g = GradientDrawable()
            g.shape = GradientDrawable.OVAL
            g.setColor(col)
            if (col == curCol) g.setStroke(dp(3), accent) else g.setStroke(dp(1), border)
            dot.background = g
        }
        val today = LocalDate.now()
        preview?.text = "$cur ${Store.count(this, today)} • ${Store.fmt(Store.millis(this, today))}"
        val pg = GradientDrawable()
        pg.setColor(curCol)
        pg.cornerRadius = dp(30).toFloat()
        pg.setStroke(dp(1), border)
        preview?.background = pg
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
        if (prev == 0) Color.parseColor("#9A9AB0")
        else if (now > prev) Color.parseColor("#E53935") else Color.parseColor("#43A047")

    private fun tv(s: String, size: Float, color: Int, bold: Boolean): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
        t.setPadding(0, dp(2), 0, dp(2))
        return t
    }

    private fun row(left: String, right: String): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.setPadding(0, dp(5), 0, dp(5))
        r.addView(tv(left, 14f, sub, false), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val rt = tv(right, 14f, txt, true)
        rt.gravity = Gravity.END
        r.addView(rt, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f))
        return r
    }

    private fun divider(): View {
        val v = View(this)
        v.setBackgroundColor(border)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
        lp.topMargin = dp(8)
        lp.bottomMargin = dp(8)
        v.layoutParams = lp
        return v
    }

    private fun pill(s: String, color: Int): TextView {
        val t = tv(s, 12f, color, true)
        t.setPadding(dp(12), dp(4), dp(12), dp(4))
        val g = GradientDrawable()
        g.setColor(Color.argb(40, Color.red(color), Color.green(color), Color.blue(color)))
        g.cornerRadius = dp(12).toFloat()
        t.background = g
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(4)
        t.layoutParams = lp
        return t
    }

    private fun roundBg(fill: Int, radius: Int, stroke: Int, strokeW: Int = 0): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(fill)
        g.cornerRadius = radius.toFloat()
        g.setStroke(if (strokeW > 0) strokeW else dp(1), stroke)
        return g
    }

    private fun card(): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.VERTICAL
        l.setPadding(dp(18), dp(16), dp(18), dp(16))
        l.background = roundBg(card, dp(22), border)
        l.elevation = dp(8).toFloat()
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(14)
        l.layoutParams = lp
        return l
    }

    private fun mini(label: String, value: String, color: Int): LinearLayout {
        val l = card()
        l.setPadding(dp(16), dp(14), dp(16), dp(14))
        l.addView(tv(label, 12f, sub, false))
        l.addView(tv(value, 22f, color, true))
        return l
    }

    private fun btn(text: String, c1: Int, c2: Int, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = text
        b.isAllCaps = false
        b.textSize = 16f
        b.setTypeface(b.typeface, Typeface.BOLD)
        b.setTextColor(Color.WHITE)
        b.stateListAnimator = null
        val g = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c1, c2))
        g.cornerRadius = dp(26).toFloat()
        b.background = g
        b.elevation = dp(8).toFloat()
        b.setOnClickListener { onClick() }
        press(b)
        return b
    }

    private fun press(v: View) {
        v.setOnTouchListener { x, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> x.animate().scaleX(0.93f).scaleY(0.93f).setDuration(80).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> x.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
            }
            false
        }
    }

    private fun field(hint: String, value: Int): EditText {
        val e = EditText(this)
        e.hint = hint
        e.inputType = InputType.TYPE_CLASS_NUMBER
        e.setTextColor(txt)
        e.setHintTextColor(sub)
        e.setPadding(dp(16), dp(12), dp(16), dp(12))
        e.background = roundBg(chip, dp(14), border)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(10)
        e.layoutParams = lp
        if (value > 0) e.setText(value.toString())
        return e
    }

    private class Progress(ctx: Context, val frac: Float) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            p.color = Color.argb(80, 255, 255, 255)
            canvas.drawRoundRect(RectF(0f, 0f, w, h), h / 2, h / 2, p)
            p.color = Color.WHITE
            val fw = maxOf(w * frac, h)
            canvas.drawRoundRect(RectF(0f, 0f, fw, h), h / 2, h / 2, p)
        }
    }

    private class BarChart(
        ctx: Context,
        val labels: List<String>,
        val values: List<Int>,
        val colorA: Int,
        val colorB: Int,
        val textColor: Int,
        val limit: Int
    ) : View(ctx) {
        private val d = ctx.resources.displayMetrics.density
        private val bar = Paint(Paint.ANTI_ALIAS_FLAG)
        private val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
        private val text = Paint(Paint.ANTI_ALIAS_FLAG)
        private val line = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            text.color = textColor
            text.textSize = 11f * d
            text.textAlign = Paint.Align.CENTER
            shadow.color = Color.argb(70, 0, 0, 0)
            line.color = Color.parseColor("#E53935")
            line.strokeWidth = 1.5f * d

            val topPad = 24f * d
            val bottomPad = 24f * d
            val chartH = h - topPad - bottomPad
            val base = topPad + chartH
            val max = maxOf(values.maxOrNull() ?: 0, limit, 1)
            val slot = w / values.size
            val r = 10f * d

            for (i in values.indices) {
                val bh = chartH * values[i] / max
                val left = i * slot + slot * 0.2f
                val right = i * slot + slot * 0.8f
                val top = base - bh
                canvas.drawRoundRect(RectF(left + 4f * d, top + 4f * d, right + 4f * d, base), r, r, shadow)
                bar.shader = LinearGradient(0f, top, 0f, base, colorA, colorB, Shader.TileMode.CLAMP)
                bar.alpha = if (i == values.size - 1) 255 else 150
                canvas.drawRoundRect(RectF(left, top, right, base), r, r, bar)
                canvas.drawText(values[i].toString(), i * slot + slot / 2, top - 5f * d, text)
                canvas.drawText(labels[i], i * slot + slot / 2, h - 6f * d, text)
            }
            if (limit > 0) {
                val y = base - chartH * limit / max
                canvas.drawLine(0f, y, w, y, line)
            }
        }
    }
}
