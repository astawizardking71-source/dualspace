package com.mohit.dualspace.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mohit.dualspace.R
import com.mohit.dualspace.lock.LockActivity
import com.mohit.dualspace.lock.LockState
import com.mohit.dualspace.util.CrossProfileHelper

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<RecyclerView>(R.id.appList).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = TargetAppAdapter(TargetApps.ALL)
        }

        findViewById<android.widget.TextView>(R.id.removeSpaceText).setOnClickListener {
            confirmRemoveBusinessSpace()
        }
    }

    override fun onStart() {
        super.onStart()
        if (LockState.shouldReLock()) {
            startActivity(Intent(this, LockActivity::class.java))
            finish()
            return
        }
        // If the user deleted the work profile from Settings directly, reflect
        // that here instead of quietly showing a dashboard with nothing in it.
        if (!CrossProfileHelper.hasWorkProfile(this)) {
            startActivity(Intent(this, ProvisioningActivity::class.java))
            finish()
        }
    }

    override fun onStop() {
        super.onStop()
        LockState.markBackgrounded()
    }

    private fun confirmRemoveBusinessSpace() {
        AlertDialog.Builder(this)
            .setTitle(R.string.remove_business_space)
            .setMessage(R.string.remove_business_space_warning)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                CrossProfileHelper.openRemoveProfileSettings(this)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
