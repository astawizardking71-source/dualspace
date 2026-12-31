package com.mohit.dualspace.util

import android.content.Context

/**
 * Plain (non-encrypted) preferences for ordinary app state - whether work
 * profile setup has finished, etc. Nothing secret lives here. The passcode
 * itself is handled separately in PasscodeStore with encrypted storage.
 */
object AppPrefs {
    private const val PREFS_NAME = "dualspace_prefs"
    private const val KEY_PROVISIONED = "work_profile_provisioned"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isWorkProfileProvisioned(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PROVISIONED, false)

    fun setWorkProfileProvisioned(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_PROVISIONED, value).apply()
    }
}
