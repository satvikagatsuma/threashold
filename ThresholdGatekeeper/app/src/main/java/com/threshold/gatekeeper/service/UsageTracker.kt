package com.threshold.gatekeeper.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

class UsageTracker(private val context: Context) {

    private val usageStatsManager: UsageStatsManager?
        get() = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    /**
     * Safely returns per-package foreground minutes since local midnight.
     * Returns emptyMap() if Usage Access permission has not been granted yet.
     */
    fun getTodayUsageMinutesByPackage(): Map<String, Int> {
        if (!PermissionHelper.hasUsageStatsPermission(context)) return emptyMap()
        val manager = usageStatsManager ?: return emptyMap()

        val zone = ZoneId.systemDefault()
        val startOfDayMs = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMs = System.currentTimeMillis()
        if (nowMs <= startOfDayMs) return emptyMap()

        val totalsMs = mutableMapOf<String, Long>()
        val activeStartMs = mutableMapOf<String, Long>()

        try {
            val events = manager.queryEvents(startOfDayMs, nowMs)
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        activeStartMs[pkg] = event.timeStamp
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val started = activeStartMs.remove(pkg)
                        if (started != null && event.timeStamp > started) {
                            totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + (event.timeStamp - started)
                        }
                    }
                }
            }
            // Account for currently foregrounded app
            for ((pkg, started) in activeStartMs) {
                if (nowMs > started) {
                    totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + (nowMs - started)
                }
            }
        } catch (_: SecurityException) {
            return emptyMap()
        } catch (_: Exception) {
            // Fallback to aggregated stats
            val stats = runCatching {
                manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDayMs, nowMs)
            }.getOrDefault(emptyList())
            for (stat in stats) {
                if (stat.totalTimeInForeground > 0L) {
                    totalsMs[stat.packageName] = stat.totalTimeInForeground
                }
            }
        }

        return totalsMs.mapValues { (_, ms) -> (ms / 60_000.0).roundToInt() }
    }

    fun getUsageMinutesForPackageToday(packageName: String): Int =
        getTodayUsageMinutesByPackage()[packageName] ?: 0

    fun getTotalScreenMinutesToday(): Int =
        getTodayUsageMinutesByPackage()
            .filterKeys { it != context.packageName }
            .values
            .sum()
}
