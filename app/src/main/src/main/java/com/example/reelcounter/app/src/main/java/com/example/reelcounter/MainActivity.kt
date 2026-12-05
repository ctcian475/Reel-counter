package com.example.reelcounter

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.time.LocalDate

class MainActivity : Activity() {
    private lateinit var text: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER

        text = TextView(this)
        text.textSize = 28f
        text.gravity = Gravity.CENTER

        val button = Button(this)
        button.text = "Enable Reel Counter"
        button.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        layout.addView(text)
        layout.addView(button)
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences("reels", MODE_PRIVATE)
        val count = if (prefs.getString("date", "") == LocalDate.now().toString())
            prefs.getInt("count", 0) else 0
        text.text = "Aaj ki reels: $count"
    }
}
