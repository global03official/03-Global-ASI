package com.example.util

import android.content.Context
import android.os.SystemClock

object MonotonicTimeGuard {

    private const val PREFS_NAME = "03_asi_time_guard_v1"
    private const val KEY_MAX_WALL_MS = "max_observed_wall_ms"
    private const val KEY_LAST_ELAPSED_MS = "last_elapsed_realtime_ms"

    /**
     * Pure tamper-resistant timestamp resolver.
     * Prevents users from rolling the device system clock backward to keep expired
     * 28-day VIP or Pro Tool passes active.
     */
    fun computeEffectiveNowMillis(
        wallNowMillis: Long,
        elapsedRealtimeMillis: Long,
        storedMaxWallMillis: Long,
        storedElapsedMillis: Long,
        maxKnownServerMillis: Long = 0L
    ): Long {
        val elapsedProjectedMillis = if (
            storedMaxWallMillis > 0L &&
            storedElapsedMillis >= 0L &&
            elapsedRealtimeMillis >= storedElapsedMillis
        ) {
            storedMaxWallMillis + (elapsedRealtimeMillis - storedElapsedMillis)
        } else {
            storedMaxWallMillis
        }

        return maxOf(
            wallNowMillis,
            maxKnownServerMillis,
            storedMaxWallMillis,
            elapsedProjectedMillis
        )
    }

    fun getEffectiveNowMillis(
        context: Context?,
        knownServerTimestampsMillis: Iterable<Long> = emptyList(),
        wallNowMillis: Long = System.currentTimeMillis(),
        elapsedRealtimeMillis: Long = SystemClock.elapsedRealtime()
    ): Long {
        val maxKnownServerMillis = knownServerTimestampsMillis.maxOrNull() ?: 0L
        if (context == null) {
            return maxOf(wallNowMillis, maxKnownServerMillis)
        }

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedMaxWall = prefs.getLong(KEY_MAX_WALL_MS, 0L)
        val storedElapsed = prefs.getLong(KEY_LAST_ELAPSED_MS, -1L)

        val effectiveNow = computeEffectiveNowMillis(
            wallNowMillis = wallNowMillis,
            elapsedRealtimeMillis = elapsedRealtimeMillis,
            storedMaxWallMillis = storedMaxWall,
            storedElapsedMillis = storedElapsed,
            maxKnownServerMillis = maxKnownServerMillis
        )

        if (effectiveNow > storedMaxWall || storedElapsed < 0L || elapsedRealtimeMillis < storedElapsed) {
            prefs.edit()
                .putLong(KEY_MAX_WALL_MS, effectiveNow)
                .putLong(KEY_LAST_ELAPSED_MS, elapsedRealtimeMillis)
                .apply()
        }

        return effectiveNow
    }
}
