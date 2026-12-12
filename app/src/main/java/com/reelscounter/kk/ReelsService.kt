package com.reelscounter.kk

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.reelscounter.kk.data.Apps
import com.reelscounter.kk.data.DbProvider
import com.reelscounter.kk.data.ReelEvent
import kotlinx.coroutines.*
import java.time.LocalDate
import kotlin.math.abs

/** Counts a reel each time the user swipes to a new one in a supported app. Reads no content. */
class ReelsService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val main = Handler(Looper.getMainLooper())
    private var lastCount = 0L

    override fun onInterrupt() {}

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e == null || e.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return
        val pkg = e.packageName?.toString() ?: return
        val app = Apps.byPkg[pkg] ?: return
        val now = SystemClock.elapsedRealtime()
        if (now - lastCount < 800) return                    // one count per swipe
        if (Build.VERSION.SDK_INT >= 28) {
            val dx = abs(e.scrollDeltaX); val dy = abs(e.scrollDeltaY)
            if (dx > 0 && dx > dy) return                    // ignore horizontal scrolls
        }
        val prefs = getSharedPreferences("rc", 0)
        if (!prefs.getBoolean("loose", false) && app.keys.isNotEmpty() && !onReelScreen(app.keys)) return
        val delta = if (lastCount > 0 && now - lastCount < 60_000) now - lastCount else 0L
        lastCount = now
        val day = LocalDate.now().toEpochDay()
        val limit = prefs.getInt("limit", 100)
        scope.launch {
            val dao = DbProvider.get(applicationContext).dao()
            dao.insert(ReelEvent(ts = System.currentTimeMillis(), day = day, app = app.name, ms = delta))
            val n = dao.countDay(day)
            if (limit > 0 && n >= limit && (n - limit) % 25 == 0) {
                main.post {
                    Toast.makeText(applicationContext, "$n reels today. You passed your limit of $limit.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun onReelScreen(keys: List<String>): Boolean {
        val root = rootInActiveWindow ?: return false
        return scan(root, 0, keys)
    }

    private fun scan(n: AccessibilityNodeInfo?, depth: Int, keys: List<String>): Boolean {
        if (n == null || depth > 12) return false
        val id = n.viewIdResourceName
        if (id != null && keys.any { id.contains(it, ignoreCase = true) }) return true
        for (i in 0 until n.childCount) {
            if (scan(n.getChild(i), depth + 1, keys)) return true
        }
        return false
    }
}
