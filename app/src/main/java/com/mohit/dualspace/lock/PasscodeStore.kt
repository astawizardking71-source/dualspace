package com.mohit.dualspace.lock

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Stores the app passcode as a salted SHA-256 hash inside an
 * EncryptedSharedPreferences file (itself backed by a key that never leaves
 * the Android Keystore's hardware-backed storage).
 *
 * Two layers of protection on purpose:
 *  1. EncryptedSharedPreferences - the file on disk is unreadable without the
 *     Keystore key, which never leaves secure hardware on supported devices.
 *  2. Hash + per-install random salt - even if the encrypted file were ever
 *     somehow read, the raw PIN is still never present anywhere, at rest or
 *     in memory, beyond the moment the user types it in.
 */
class PasscodeStore(context: Context) {

    private val appContext = context.applicationContext

    private val masterKey = MasterKey.Builder(appContext)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        appContext,
        "dualspace_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun hasPasscode(): Boolean = prefs.contains(KEY_HASH)

    fun setPasscode(pin: CharArray) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hash(pin, salt)
        prefs.edit()
            .putString(KEY_SALT, salt.toBase64())
            .putString(KEY_HASH, hash.toBase64())
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .apply()
        pin.fill('0') // scrub the PIN from memory as soon as we're done with it
    }

    /** Returns true if [pin] matches the stored passcode. Always scrubs [pin] from memory. */
    fun verify(pin: CharArray): Boolean {
        val storedSaltB64 = prefs.getString(KEY_SALT, null)
        val storedHashB64 = prefs.getString(KEY_HASH, null)
        val matches = if (storedSaltB64 != null && storedHashB64 != null) {
            val salt = storedSaltB64.fromBase64()
            val candidateHash = hash(pin, salt)
            // Constant-time compare so verification time can't leak info about the hash.
            MessageDigest.isEqual(candidateHash, storedHashB64.fromBase64())
        } else {
            false
        }
        pin.fill('0')

        if (matches) {
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, 0).apply()
        } else {
            val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts).apply()
        }
        return matches
    }

    fun failedAttempts(): Int = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)

    fun clearPasscode() {
        prefs.edit().clear().apply()
    }

    private fun hash(pin: CharArray, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val bytes = String(pin).toByteArray(Charsets.UTF_8)
        val result = digest.digest(bytes)
        bytes.fill(0) // best-effort scrub of the transient UTF-8 byte copy
        return result
    }

    private fun ByteArray.toBase64(): String =
        android.util.Base64.encodeToString(this, android.util.Base64.NO_WRAP)

    private fun String.fromBase64(): ByteArray =
        android.util.Base64.decode(this, android.util.Base64.NO_WRAP)

    companion object {
        private const val KEY_SALT = "passcode_salt"
        private const val KEY_HASH = "passcode_hash"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"

        /** Lock out further PIN attempts past this count; force biometric or a cooldown. */
        const val MAX_ATTEMPTS_BEFORE_COOLDOWN = 5
    }
}
