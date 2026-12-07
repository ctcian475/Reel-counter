package com.example.reelcounter

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate

class ReelService : AccessibilityService() {
    private var bubble: TextView? = null
    private var lastIndex = -1
    private var lastEventTime = 0L
    private val insta = "com.instagram.android"

    override fun onServiceConnected() {
        val view = TextView(this)
        view.setTextColor(Color.WHITE)
        view.textSize = 16f
        view.setTypeface(view.typeface, Typeface.BOLD)
        view.background = pill(Color.argb(200, 0, 0, 0))
        view.setPadding(32, 14, 32, 14)
        view.visibility = View.GONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.END
        params.y = 200
        getSystemService(WindowManager::class.java).addView(view, params)
        bubble = view
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val current = rootInActiveWindow?.packageName?.toString()
            if (current != null && current != insta) {
                bubble?.visibility = View.GONE
                lastIndex = -1
                lastEventTime = 0L
            }
        }
        if (event.packageName?.toString() != insta) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return

        val id = event.source?.viewIdResourceName ?: return
        if (!id.contains("clips_viewer_view_pager")) return

        val today = LocalDate.now()

        // time spent (gap between scroll events, capped at 90s)
        val now = SystemClock.elapsedRealtime()
        var addMs = 0L
        if (lastEventTime > 0) {
            addMs = minOf(now - lastEventTime, 90_000L)
        }
        lastEventTime = now

        // reel count
        var addReel = 0
        val index = event.fromIndex
        if (index >= 0 && index != lastIndex) {
            if (index > lastIndex) addReel = 1
            lastIndex = index
        }

        Store.add(this, today, addReel, addMs)

        // limit check + warning
        val lvl = Store.level(this)
        val warned = Store.warned(this)
        if (lvl > warned) {
            Store.setWarned(this, lvl)
            if (lvl == 2) {
                Store.breach(this)
                Toast.makeText(this, "🔥 Limit cross ho gayi! Streak khatam.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "⚠️ Limit ke paas ho. Agla reel streak tod sakta hai!", Toast.LENGTH_LONG).show()
            }
        }

        val count = Store.count(this, today)
        val ms = Store.millis(this, today)
        bubble?.text = "${Store.icon(this)} $count • ${Store.fmt(ms)}"
        val base = Store.bubbleColor(this)
        val bg = when (lvl) {
            2 -> Color.argb(220, 211, 47, 47)
            1 -> Color.argb(220, 255, 143, 0)
            else -> Color.argb(200, Color.red(base), Color.green(base), Color.blue(base))
        }
        bubble?.background = pill(bg)
        bubble?.visibility = View.VISIBLE
    }

    private fun pill(color: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = 80f
        return g
    }

    override fun onInterrupt() {}
}
