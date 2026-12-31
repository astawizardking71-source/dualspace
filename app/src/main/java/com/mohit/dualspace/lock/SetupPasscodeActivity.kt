package com.mohit.dualspace.lock

import android.content.Intent
import android.os.Bundle
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.mohit.dualspace.R
import com.mohit.dualspace.ui.ProvisioningActivity

class SetupPasscodeActivity : AppCompatActivity() {

    private lateinit var store: PasscodeStore
    private var firstEntry: CharArray? = null
    private lateinit var controller: PasscodeKeypadController

    private lateinit var titleText: TextView
    private lateinit var errorText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_passcode)
        store = PasscodeStore(this)

        titleText = findViewById(R.id.titleText)
        findViewById<TextView>(R.id.subtitleText).text = getString(R.string.setup_subtitle)
        errorText = findViewById(R.id.errorText)
        titleText.text = getString(R.string.setup_title)

        controller = PasscodeKeypadController(
            context = this,
            dotsContainer = findViewById<LinearLayout>(R.id.dotsContainer),
            keypad = findViewById<GridLayout>(R.id.keypad),
            biometricButton = null, // no biometric option while creating a new passcode
            onComplete = ::onPinEntered
        )
        // No biometric affordance makes sense during setup; hide the button slot.
        findViewById<ImageView>(R.id.biometricButton).visibility = ImageView.INVISIBLE
    }

    private fun onPinEntered(pin: CharArray) {
        val pending = firstEntry
        if (pending == null) {
            // Step 1 complete - remember it and ask for confirmation.
            firstEntry = pin
            titleText.text = getString(R.string.confirm_title)
            errorText.visibility = TextView.INVISIBLE
            return
        }

        // Step 2: compare to the first entry.
        if (pending.contentEquals(pin)) {
            store.setPasscode(pin)
            pending.fill('0')
            LockState.markUnlocked()
            startActivity(Intent(this, ProvisioningActivity::class.java))
            finish()
        } else {
            errorText.text = getString(R.string.mismatch_error)
            errorText.visibility = TextView.VISIBLE
            pending.fill('0')
            pin.fill('0')
            firstEntry = null
            titleText.text = getString(R.string.setup_title)
        }
    }
}
