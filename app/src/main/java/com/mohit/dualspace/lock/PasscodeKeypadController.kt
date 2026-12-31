package com.mohit.dualspace.lock

import android.content.Context
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import com.google.android.material.button.MaterialButton
import com.mohit.dualspace.R

/**
 * Drives a 4-digit PIN entry UI: fills dots as digits are typed, clears them
 * on backspace, and calls [onComplete] once 4 digits are entered. The PIN is
 * held only as a CharArray for its brief lifetime and is the caller's
 * responsibility to clear (PasscodeStore already does this internally).
 */
class PasscodeKeypadController(
    private val context: Context,
    private val dotsContainer: LinearLayout,
    keypad: GridLayout,
    private val biometricButton: ImageView?,
    private val onComplete: (CharArray) -> Unit,
    private val onBiometricRequested: (() -> Unit)? = null
) {
    companion object {
        const val PIN_LENGTH = 4
    }

    private val digits = CharArray(PIN_LENGTH)
    private var enteredCount = 0
    private val dots = mutableListOf<ImageView>()

    init {
        buildDots()
        wireKeypad(keypad)
        biometricButton?.setOnClickListener { onBiometricRequested?.invoke() }
    }

    private fun buildDots() {
        dotsContainer.removeAllViews()
        dots.clear()
        repeat(PIN_LENGTH) {
            val dot = ImageView(context).apply {
                setImageResource(R.drawable.dot_empty)
                val size = (14 * context.resources.displayMetrics.density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginStart = (8 * context.resources.displayMetrics.density).toInt()
                    marginEnd = marginStart
                }
            }
            dots.add(dot)
            dotsContainer.addView(dot)
        }
    }

    private fun wireKeypad(keypad: GridLayout) {
        val digitIds = mapOf(
            R.id.key0 to '0', R.id.key1 to '1', R.id.key2 to '2', R.id.key3 to '3',
            R.id.key4 to '4', R.id.key5 to '5', R.id.key6 to '6', R.id.key7 to '7',
            R.id.key8 to '8', R.id.key9 to '9'
        )
        digitIds.forEach { (id, digit) ->
            keypad.findViewById<MaterialButton>(id).setOnClickListener { onDigit(digit) }
        }
        keypad.findViewById<View>(R.id.backspaceButton).setOnClickListener { onBackspace() }
    }

    private fun onDigit(digit: Char) {
        if (enteredCount >= PIN_LENGTH) return
        digits[enteredCount] = digit
        dots[enteredCount].setImageResource(R.drawable.dot_filled)
        enteredCount++

        if (enteredCount == PIN_LENGTH) {
            // Hand off a copy; caller owns scrubbing it from memory when done.
            onComplete(digits.copyOf())
            reset()
        }
    }

    private fun onBackspace() {
        if (enteredCount == 0) return
        enteredCount--
        digits[enteredCount] = '0'
        dots[enteredCount].setImageResource(R.drawable.dot_empty)
    }

    /** Clears the displayed dots and internal buffer, e.g. after a wrong attempt. */
    fun reset() {
        digits.fill('0')
        enteredCount = 0
        dots.forEach { it.setImageResource(R.drawable.dot_empty) }
    }
}
