package com.example.sleeptimer

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

/**
 * Zamanlayıcıyı tutan servis. Süre dolunca ekranı kilitler (cihaz uykuya geçer).
 * Erişilebilirlik servisi olduğu için sistem tarafından kolay kolay kapatılmaz.
 */
class SleepService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var endTime = 0L

    companion object {
        @Volatile
        var instance: SleepService? = null
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cancel()
        instance = null
        return super.onUnbind(intent)
    }

    fun start(minutes: Int) {
        cancel()
        val ms = minutes * 60_000L
        endTime = SystemClock.elapsedRealtime() + ms

        // Süre dolana kadar cihaz derin uykuya geçip sayacı geciktirmesin
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sleeptimer:wl").apply {
            acquire(ms + 10_000L)
        }

        if (minutes > 1) {
            handler.postDelayed({
                Toast.makeText(this, "1 dakika sonra kapanacak", Toast.LENGTH_LONG).show()
            }, ms - 60_000L)
        }

        handler.postDelayed({
            endTime = 0L
            releaseLock()
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }, ms)
    }

    fun cancel() {
        handler.removeCallbacksAndMessages(null)
        endTime = 0L
        releaseLock()
    }

    fun remainingMs(): Long =
        if (endTime == 0L) 0L else maxOf(0L, endTime - SystemClock.elapsedRealtime())

    private fun releaseLock() {
        if (wakeLock?.isHeld == true) wakeLock?.release()
        wakeLock = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
