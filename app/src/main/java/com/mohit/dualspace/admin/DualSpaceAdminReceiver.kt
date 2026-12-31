package com.mohit.dualspace.admin

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import com.mohit.dualspace.ui.ProvisioningActivity

/**
 * This is the "identity" the OS uses to recognise DualSpace as a Profile Owner.
 * Keep this class free of business logic - it only needs to exist, be declared
 * in the manifest with BIND_DEVICE_ADMIN, and react to the two callbacks below.
 */
class DualSpaceAdminReceiver : DeviceAdminReceiver() {

    companion object {
        private const val TAG = "DualSpaceAdmin"

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, DualSpaceAdminReceiver::class.java)
    }

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.i(TAG, "Device admin enabled")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        // Reaching here means the work profile is being torn down (user uninstalled
        // this app, or removed the profile from Settings). There is nothing to clean
        // up on our side - Android deletes the whole profile and its app data itself.
        Log.i(TAG, "Device admin disabled - work profile is being removed")
    }

    /**
     * Fired once the OS finishes creating the managed profile and copying this
     * app into it. This is our cue to mark setup as "done" and route the user
     * to the main dashboard instead of the provisioning flow on next launch.
     */
    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)
        Log.i(TAG, "Profile provisioning complete")

        val dpm = getManager(context)
        val admin = componentName(context)

        // Give the new work profile a clear name so it's obvious in Settings
        // and in the cross-profile app switcher which space is which.
        dpm.setProfileName(admin, "Business space")
        dpm.setProfileEnabled(admin)

        ProvisioningActivity.markProvisioningComplete(context)

        val launchDashboard = Intent(context, ProvisioningActivity::class.java).apply {
            putExtra(ProvisioningActivity.EXTRA_JUST_PROVISIONED, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(launchDashboard)
    }
}
