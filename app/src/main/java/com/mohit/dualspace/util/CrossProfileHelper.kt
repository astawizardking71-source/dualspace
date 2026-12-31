package com.mohit.dualspace.util

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.CrossProfileApps
import android.net.Uri
import android.os.Build
import android.os.UserHandle
import android.util.Log
import com.mohit.dualspace.admin.DualSpaceAdminReceiver

/**
 * All cross-profile interaction goes through here so the rest of the app
 * never has to think about API-level differences or what happens if the
 * work profile was removed out from under us (user deleted it in Settings).
 */
object CrossProfileHelper {
    private const val TAG = "CrossProfileHelper"

    /** The business/work profile's UserHandle, or null if there isn't one (anymore). */
    fun workProfileHandle(context: Context): UserHandle? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        return try {
            val crossProfileApps = context.getSystemService(CrossProfileApps::class.java)
            // This app is the DPC, so it's installed in both profiles automatically -
            // getTargetUserProfiles() reliably returns the other profile for us.
            crossProfileApps?.targetUserProfiles?.firstOrNull()
        } catch (e: Exception) {
            Log.w(TAG, "Could not resolve work profile handle", e)
            null
        }
    }

    fun hasWorkProfile(context: Context): Boolean = workProfileHandle(context) != null

    /**
     * Launches [packageName]'s main activity inside the business profile.
     * Returns false if it isn't installed there (caller should offer the
     * Play Store install path instead).
     */
    fun launchInBusinessProfile(context: Context, packageName: String): Boolean {
        val handle = workProfileHandle(context) ?: return false
        val crossProfileApps = context.getSystemService(CrossProfileApps::class.java) ?: return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName)
        val component = launchIntent.component
        return try {
            if (component != null) {
                crossProfileApps.startMainActivity(component, handle)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            // Most commonly: the app genuinely isn't installed in that profile yet.
            Log.i(TAG, "App not launchable in business profile yet: $packageName", e)
            false
        }
    }

    /** Opens this package's Play Store listing - inside the business profile if possible. */
    fun openPlayStoreForBusinessProfile(context: Context, packageName: String) {
        val storeIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName")
        )
        val handle = workProfileHandle(context)
        val crossProfileApps = context.getSystemService(CrossProfileApps::class.java)
        if (handle != null && crossProfileApps != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                crossProfileApps.startActivity(storeIntent, handle, null)
                return
            } catch (e: Exception) {
                Log.w(TAG, "Cross-profile Play Store launch failed, falling back", e)
            }
        }
        // Fallback: open it in the current profile and let the user switch
        // via the Play Store's own profile switcher (shown automatically
        // once a work profile exists).
        context.startActivity(storeIntent)
    }

    fun launchInPersonalProfile(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        context.startActivity(intent)
        return true
    }

    fun isInstalledInPersonalProfile(context: Context, packageName: String): Boolean = try {
        context.packageManager.getApplicationInfo(packageName, 0)
        true
    } catch (e: Exception) {
        false
    }

    /**
     * Shows Android's own "remove this managed profile" confirmation by
     * deep-linking into Settings, rather than silently wiping it ourselves -
     * removal is destructive and irreversible, so it belongs behind the
     * system's own confirmation UI, not a single in-app tap.
     */
    fun openRemoveProfileSettings(context: Context) {
        val intent = Intent(android.provider.Settings.ACTION_SYNC_SETTINGS)
        context.startActivity(intent)
    }
}
