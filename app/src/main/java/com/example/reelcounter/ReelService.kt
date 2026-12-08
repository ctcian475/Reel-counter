package com.example.reelcounter

import android.accessibilityservice.AccessibilityService
import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate

class ReelService : AccessibilityService() {
    private var bubble: TextView? = null
    private var popup: View? = null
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
            if (current != null && current != insta && current != packageName) {
                bubble?.visibility = View.GONE
                hidePopup()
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
                bubble?.let {
                    ObjectAnimator.ofFloat(it, "translationX", 0f, -30f, 30f, -30f, 30f, 0f)
                        .setDuration(500).start()
                }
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

        // break popup
        val be = Store.breakEvery(this)
        if (addReel == 1 && be > 0 && count % be == 0) showBreak(count)
    }

    private fun showBreak(n: Int) {
        if (popup != null) return
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER
        box.setPadding(70, 60, 70, 60)
        val g = GradientDrawable()
        g.setColor(Color.argb(245, 20, 20, 32))
        g.cornerRadius = 70f
        g.setStroke(3, Color.argb(120, 255, 255, 255))
        box.background = g
        box.minimumWidth = 760

        val t1 = TextView(this)
        t1.text = "⏸ Thoda break lo!"
        t1.textSize = 24f
        t1.setTextColor(Color.WHITE)
        t1.setTypeface(t1.typeface, Typeface.BOLD)
        t1.gravity = Gravity.CENTER
        box.addView(t1)

        val t2 = TextView(this)
        t2.text = "Aaj $n reels dekh chuke ho. Ek lambi saans lo 😮‍💨"
        t2.textSize = 16f
        t2.setTextColor(Color.argb(220, 255, 255, 255))
        t2.gravity = Gravity.CENTER
        t2.setPadding(0, 24, 0, 36)
        box.addView(t2)

        val b = TextView(this)
        b.text = "Theek hai"
        b.textSize = 17f
        b.setTextColor(Color.WHITE)
        b.setTypeface(b.typeface, Typeface.BOLD)
        b.gravity = Gravity.CENTER
        b.setPadding(80, 28, 80, 28)
        val bg = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Color.parseColor("#FF8A00"), Color.parseColor("#E91E63")))
        bg.cornerRadius = 80f
        b.background = bg
        b.setOnClickListener { hidePopup() }
        box.addView(b)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.CENTER
        getSystemService(WindowManager::class.java).addView(box, params)
        popup = box
        box.postDelayed({ hidePopup() }, 12000)
    }

    private fun hidePopup() {
        val p = popup ?: return
        popup = null
        try {
            getSystemService(WindowManager::class.java).removeView(p)
        } catch (e: Exception) {
        }
    }

    private fun pill(color: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = 80f
        return g
    }

    override fun onInterrupt() {}
}
