package com.mohit.dualspace.ui

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.mohit.dualspace.R
import com.mohit.dualspace.admin.DualSpaceAdminReceiver
import com.mohit.dualspace.lock.LockActivity
import com.mohit.dualspace.lock.LockState
import com.mohit.dualspace.util.AppPrefs

/**
 * Sits between the lock screen and the dashboard. On first run (no work
 * profile yet) it shows a short explainer and triggers Android's own
 * provisioning flow; after that it just forwards straight to MainActivity.
 */
class ProvisioningActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_JUST_PROVISIONED = "just_provisioned"

        fun markProvisioningComplete(context: Context) {
            AppPrefs.setWorkProfileProvisioned(context, true)
        }
    }

    private val provisioningLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        // RESULT_OK here only means the OS accepted + started the flow; the
        // actual "finished" signal arrives later via
        // DualSpaceAdminReceiver.onProfileProvisioningComplete(), since
        // provisioning can involve the user stepping through system screens
        // that take this Activity out of the foreground for a while.
        if (result.resultCode != RESULT_OK) {
            showUnavailable()
        }
    }

    override fun onStart() {
        super.onStart()
        if (LockState.shouldReLock()) {
            startActivity(Intent(this, LockActivity::class.java))
            finish()
            return
        }

        if (AppPrefs.isWorkProfileProvisioned(this)) {
            goToDashboard()
            return
        }
        setContentView(R.layout.activity_provisioning)
        findViewById<MaterialButton>(R.id.createSpaceButton).setOnClickListener { startProvisioning() }
    }

    override fun onStop() {
        super.onStop()
        LockState.markBackgrounded()
    }

    private fun startProvisioning() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = DualSpaceAdminReceiver.componentName(this)

        val allowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            dpm.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)
        } else true

        if (!allowed) {
            showUnavailable()
            return
        }

        val intent = Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME, admin)
            // Skip Android's own intro screens since we already explained
            // what's about to happen on the previous screen.
            putExtra(DevicePolicyManager.EXTRA_PROVISIONING_SKIP_EDUCATION_SCREENS, true)
        }
        provisioningLauncher.launch(intent)
    }

    private fun showUnavailable() {
        findViewById<android.widget.TextView>(R.id.unavailableText)?.visibility =
            android.view.View.VISIBLE
    }

    private fun goToDashboard() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
