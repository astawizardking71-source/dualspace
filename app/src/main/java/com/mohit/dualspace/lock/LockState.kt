package com.mohit.dualspace.lock

import android.os.SystemClock

/**
 * Process-wide (not persisted) record of the last time the app went to the
 * background. Any screen past the lock gate should call [shouldReLock] in
 * onStart() and, if true, send the user back to LockActivity before showing
 * anything sensitive.
 */
object LockState {
    private const val AUTO_LOCK_AFTER_MS = 30_000L // re-lock after 30s in background

    private var lastBackgroundedAt: Long? = null
    private var unlockedThisSession = false

    fun markUnlocked() {
        unlockedThisSession = true
        lastBackgroundedAt = null
    }

    fun markBackgrounded() {
        lastBackgroundedAt = SystemClock.elapsedRealtime()
    }

    fun shouldReLock(): Boolean {
        if (!unlockedThisSession) return true
        val backgroundedAt = lastBackgroundedAt ?: return false
        return SystemClock.elapsedRealtime() - backgroundedAt >= AUTO_LOCK_AFTER_MS
    }

    fun forceLockOnNextCheck() {
        unlockedThisSession = false
    }
}
