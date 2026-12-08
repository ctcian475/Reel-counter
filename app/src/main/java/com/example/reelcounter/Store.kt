package com.example.reelcounter

import android.content.Context
import android.graphics.Color
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object Store {
    private fun p(c: Context) = c.getSharedPreferences("reels", Context.MODE_PRIVATE)

    fun count(c: Context, d: LocalDate): Int = p(c).getInt("c_$d", 0)
    fun millis(c: Context, d: LocalDate): Long = p(c).getLong("t_$d", 0L)

    fun add(c: Context, d: LocalDate, reels: Int, ms: Long) {
        val sp = p(c)
        sp.edit()
            .putInt("c_$d", sp.getInt("c_$d", 0) + reels)
            .putLong("t_$d", sp.getLong("t_$d", 0L) + ms)
            .apply()
    }

    fun totalMillis(c: Context): Long {
        var sum = 0L
        for ((k, v) in p(c).all) {
            if (k.startsWith("t_") && v is Long) sum += v
        }
        return sum
    }

    fun totalReels(c: Context): Int {
        var sum = 0
        for ((k, v) in p(c).all) {
            if (k.startsWith("c_") && v is Int) sum += v
        }
        return sum
    }

    // ---- limits (0 = off) ----
    fun limitReels(c: Context): Int = p(c).getInt("limit_reels", 0)
    fun limitMin(c: Context): Int = p(c).getInt("limit_min", 0)

    fun setLimits(c: Context, reels: Int, min: Int) {
        val wasOff = limitReels(c) == 0 && limitMin(c) == 0
        val sp = p(c)
        sp.edit().putInt("limit_reels", reels).putInt("limit_min", min).apply()
        if (wasOff && (reels > 0 || min > 0)) {
            sp.edit().putString("anchor", LocalDate.now().toString()).apply()
        }
    }

    // ---- theme ----
    fun dark(c: Context): Boolean = p(c).getBoolean("dark", true)
    fun setDark(c: Context, v: Boolean) {
        p(c).edit().putBoolean("dark", v).apply()
    }

    // ---- overlay look ----
    fun icon(c: Context): String = p(c).getString("icon", "🎬") ?: "🎬"
    fun setIcon(c: Context, v: String) {
        p(c).edit().putString("icon", v).apply()
    }
    fun bubbleColor(c: Context): Int = p(c).getInt("bubble", Color.BLACK)
    fun setBubbleColor(c: Context, v: Int) {
        p(c).edit().putInt("bubble", v).apply()
    }

    // ---- color theme + break popup ----
    fun theme(c: Context): Int = p(c).getInt("theme", 0)
    fun setTheme(c: Context, v: Int) {
        p(c).edit().putInt("theme", v).apply()
    }
    fun breakEvery(c: Context): Int = p(c).getInt("break_every", 0)
    fun setBreakEvery(c: Context, v: Int) {
        p(c).edit().putInt("break_every", v).apply()
    }

    // ---- limit state: 0 ok, 1 near/at limit, 2 crossed ----
    fun level(c: Context): Int {
        val d = LocalDate.now()
        val lr = limitReels(c)
        val lm = limitMin(c)
        var lvl = 0
        if (lr > 0) {
            val n = count(c, d)
            if (n > lr) return 2
            if (n >= lr || n * 10 >= lr * 8) lvl = 1
        }
        if (lm > 0) {
            val ms = millis(c, d)
            val lim = lm * 60000L
            if (ms > lim) return 2
            if (ms >= lim * 8 / 10) lvl = 1
        }
        return lvl
    }

    fun warned(c: Context): Int = p(c).getInt("warn_${LocalDate.now()}", 0)
    fun setWarned(c: Context, v: Int) {
        p(c).edit().putInt("warn_${LocalDate.now()}", v).apply()
    }

    // ---- streak ----
    private fun anchor(c: Context): LocalDate {
        val sp = p(c)
        val a = sp.getString("anchor", null)
        if (a == null) {
            val t = LocalDate.now()
            sp.edit().putString("anchor", t.toString()).apply()
            return t
        }
        return LocalDate.parse(a)
    }

    fun breach(c: Context) {
        val sp = p(c)
        val s = ChronoUnit.DAYS.between(anchor(c), LocalDate.now()).toInt()
        val best = maxOf(sp.getInt("best", 0), s)
        sp.edit()
            .putInt("best", best)
            .putString("anchor", LocalDate.now().toString())
            .putBoolean("breach_${LocalDate.now()}", true)
            .apply()
    }

    fun streak(c: Context): Int {
        val sp = p(c)
        if (sp.getBoolean("breach_${LocalDate.now()}", false)) return 0
        val s = ChronoUnit.DAYS.between(anchor(c), LocalDate.now()).toInt()
        if (s > sp.getInt("best", 0)) sp.edit().putInt("best", s).apply()
        return s
    }

    fun best(c: Context): Int = p(c).getInt("best", 0)

    fun fmt(ms: Long): String {
        val h = ms / 3600000
        val m = (ms / 60000) % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
}
