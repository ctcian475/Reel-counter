package com.example.reelcounter

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import java.time.LocalDate

class ReelService : AccessibilityService() {
    private var bubble: TextView? = null
    private var lastIndex = -1
    private val insta = "com.instagram.android"

    override fun onServiceConnected() {
        val view = TextView(this)
        view.setTextColor(Color.WHITE)
        view.setBackgroundColor(Color.argb(180, 0, 0, 0))
        view.setPadding(24, 12, 24, 12)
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
            }
        }
        if (event.packageName?.toString() != insta) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return

        val id = event.source?.viewIdResourceName ?: return
        if (!id.contains("clips_viewer_view_pager")) return

        val prefs = getSharedPreferences("reels", MODE_PRIVATE)
        val today = LocalDate.now().toString()
        var count = if (prefs.getString("date", "") == today)
            prefs.getInt("count", 0) else 0

        val index = event.fromIndex
        if (index >= 0 && index != lastIndex) {
            if (index > lastIndex) count++
            lastIndex = index
        }
        prefs.edit().putString("date", today).putInt("count", count).apply()

        bubble?.text = "🎬 $count"
        bubble?.visibility = View.VISIBLE
    }

    override fun onInterrupt() {}
}
