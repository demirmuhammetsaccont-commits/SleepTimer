package com.example.sleeptimer

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val ui = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var enableBtn: Button

    private val tick = object : Runnable {
        override fun run() {
            refresh()
            ui.postDelayed(this, 1000)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun makeButton(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        textSize = 20f
        isFocusable = true
        setOnClickListener { onClick() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(dp(48), dp(32), dp(48), dp(32))
        }

        root.addView(TextView(this).apply {
            text = "Uyku Zamanlayıcı"
            textSize = 32f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })

        status = TextView(this).apply {
            textSize = 26f
            setTextColor(Color.parseColor("#80CBC4"))
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, dp(24))
        }
        root.addView(status)

        enableBtn = makeButton("Erişilebilirlik ayarlarını aç (servisi etkinleştir)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        root.addView(enableBtn)

        val presets = listOf(15, 30, 45, 60, 90, 120)
        var firstPreset: Button? = null
        presets.chunked(3).forEach { rowItems ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(8), 0, dp(8))
            }
            rowItems.forEach { min ->
                val b = makeButton("$min dk") { startTimer(min) }
                if (firstPreset == null) firstPreset = b
                row.addView(b, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { setMargins(dp(6), 0, dp(6), 0) })
            }
            root.addView(row)
        }

        root.addView(makeButton("İptal et") {
            SleepService.instance?.cancel()
            refresh()
        })

        setContentView(root)
        firstPreset?.requestFocus()
    }

    private fun startTimer(minutes: Int) {
        val s = SleepService.instance
        if (s == null) {
            Toast.makeText(this, "Önce erişilebilirlik servisini etkinleştir", Toast.LENGTH_LONG).show()
            return
        }
        s.start(minutes)
        Toast.makeText(this, "$minutes dk sonra ekran kapanacak", Toast.LENGTH_SHORT).show()
        refresh()
    }

    private fun refresh() {
        val s = SleepService.instance
        if (s == null) {
            enableBtn.visibility = View.VISIBLE
            status.text = "Servis kapalı. Aşağıdaki butonla Erişilebilirlik'e girip\n\"Uyku Zamanlayıcı\" servisini aç."
            return
        }
        enableBtn.visibility = View.GONE
        val left = s.remainingMs() / 1000
        status.text = if (left > 0) {
            "Kalan süre: %02d:%02d:%02d".format(left / 3600, (left % 3600) / 60, left % 60)
        } else {
            "Zamanlayıcı kurulu değil"
        }
    }

    override fun onResume() {
        super.onResume()
        ui.post(tick)
    }

    override fun onPause() {
        super.onPause()
        ui.removeCallbacks(tick)
    }
}
