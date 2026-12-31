package com.mohit.dualspace.lock

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.mohit.dualspace.R
import com.mohit.dualspace.ui.ProvisioningActivity

class LockActivity : AppCompatActivity() {

    private lateinit var store: PasscodeStore
    private lateinit var controller: PasscodeKeypadController
    private lateinit var errorText: TextView
    private var cooldownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = PasscodeStore(this)

        if (!store.hasPasscode()) {
            // Nothing set up yet - send straight to first-run setup instead of a lock screen.
            startActivity(Intent(this, SetupPasscodeActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_passcode)
        findViewById<TextView>(R.id.titleText).text = getString(R.string.unlock_title)
        findViewById<TextView>(R.id.subtitleText).text = ""
        errorText = findViewById(R.id.errorText)

        controller = PasscodeKeypadController(
            context = this,
            dotsContainer = findViewById<LinearLayout>(R.id.dotsContainer),
            keypad = findViewById<GridLayout>(R.id.keypad),
            biometricButton = findViewById<ImageView>(R.id.biometricButton),
            onComplete = ::onPinEntered,
            onBiometricRequested = ::showBiometricPrompt
        )

        if (biometricAvailable()) {
            showBiometricPrompt()
        }
    }

    private fun biometricAvailable(): Boolean {
        val manager = BiometricManager.from(this)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun showBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                unlock()
            }
            // On error/failure we simply fall back to the PIN pad already on screen -
            // no need to surface biometric-specific errors to the user here.
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_prompt_title))
            .setSubtitle(getString(R.string.biometric_prompt_subtitle))
            .setNegativeButtonText(getString(android.R.string.cancel))
            .build()
        prompt.authenticate(info)
    }

    private fun onPinEntered(pin: CharArray) {
        if (isInCooldown()) {
            controller.reset()
            return
        }
        if (store.verify(pin)) {
            unlock()
        } else {
            errorText.text = getString(R.string.wrong_passcode)
            errorText.visibility = TextView.VISIBLE
            controller.reset()
            if (store.failedAttempts() >= PasscodeStore.MAX_ATTEMPTS_BEFORE_COOLDOWN) {
                startCooldown()
            }
        }
    }

    private fun isInCooldown(): Boolean = cooldownTimer != null

    private fun startCooldown() {
        val seconds = 30
        cooldownTimer = object : CountDownTimer(seconds * 1000L, 1000L) {
            override fun onTick(msLeft: Long) {
                errorText.text = getString(R.string.too_many_attempts, (msLeft / 1000).toInt())
                errorText.visibility = TextView.VISIBLE
            }
            override fun onFinish() {
                cooldownTimer = null
                errorText.visibility = TextView.INVISIBLE
            }
        }.start()
    }

    private fun unlock() {
        LockState.markUnlocked()
        startActivity(Intent(this, ProvisioningActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        cooldownTimer?.cancel()
    }
}
