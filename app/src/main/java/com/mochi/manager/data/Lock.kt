package com.mochi.manager.data

import android.content.Context
import android.content.SharedPreferences
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** The PIN for the app lock and the Private Folder. Only a salted hash of the PIN is kept. */
object Lock {
    private var prefs: SharedPreferences? = null
    private var leftAt = 0L

    /** App lock switched on. */
    var enabled by mutableStateOf(false)
        private set
    var fingerprint by mutableStateOf(true)
        private set
    var pinSet by mutableStateOf(false)
        private set
    /** True while the lock screen covers the app. */
    var locked by mutableStateOf(false)
    /** True while the Private Folder is open. */
    var privateOpen by mutableStateOf(false)

    fun init(ctx: Context) {
        if (prefs != null) return
        val p = ctx.applicationContext.getSharedPreferences("lock", Context.MODE_PRIVATE)
        prefs = p
        pinSet = p.getString("hash", null) != null
        enabled = p.getBoolean("enabled", false) && pinSet
        fingerprint = p.getBoolean("finger", true)
        locked = enabled
    }

    private fun hash(pin: String, salt: ByteArray): String {
        val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return Base64.encodeToString(f.generateSecret(PBEKeySpec(pin.toCharArray(), salt, 50_000, 256)).encoded, Base64.NO_WRAP)
    }

    fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs?.edit()?.putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))?.putString("hash", hash(pin, salt))
            ?.putInt("fails", 0)?.putLong("until", 0L)?.apply()
        pinSet = true
    }

    private fun matches(pin: String): Boolean {
        val p = prefs ?: return false
        val salt = Base64.decode(p.getString("salt", "") ?: "", Base64.NO_WRAP)
        val want = p.getString("hash", null) ?: return false
        return MessageDigest.isEqual(want.toByteArray(), hash(pin, salt).toByteArray())
    }

    /** Seconds to wait before another try, 0 when allowed. */
    fun waitSeconds(): Int {
        val until = prefs?.getLong("until", 0L) ?: 0L
        val left = until - System.currentTimeMillis()
        return if (left > 0) ((left + 999) / 1000).toInt() else 0
    }

    /** Checks the PIN. Five wrong tries in a row make the next tries wait, longer each time. */
    fun tryPin(pin: String): Boolean {
        val p = prefs ?: return false
        if (waitSeconds() > 0) return false
        if (matches(pin)) {
            p.edit().putInt("fails", 0).putLong("until", 0L).apply()
            return true
        }
        val fails = p.getInt("fails", 0) + 1
        val e = p.edit().putInt("fails", fails)
        if (fails >= 5) e.putLong("until", System.currentTimeMillis() + 30_000L * (fails - 4))
        e.apply()
        return false
    }

    fun errorText(): String {
        val w = waitSeconds()
        return if (w > 0) "Too many tries. Wait $w seconds." else "Wrong PIN"
    }

    fun enable(on: Boolean) {
        enabled = on && pinSet
        prefs?.edit()?.putBoolean("enabled", enabled)?.apply()
        if (!enabled) locked = false
    }

    fun updateFingerprint(on: Boolean) {
        fingerprint = on
        prefs?.edit()?.putBoolean("finger", on)?.apply()
    }

    fun onStop() {
        leftAt = System.currentTimeMillis()
    }

    /** Locks again if the app was away more than a minute; closes the Private Folder after half a minute. */
    fun onStart() {
        if (leftAt == 0L) return
        val away = System.currentTimeMillis() - leftAt
        if (enabled && away > 60_000L) locked = true
        if (away > 30_000L) privateOpen = false
    }
}

/** Fingerprint or face check from the phone itself (no extra library). */
object LockBio {
    @Suppress("DEPRECATION")
    fun available(ctx: Context): Boolean = try {
        ctx.getSystemService(BiometricManager::class.java)?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    } catch (_: Throwable) {
        false
    }

    fun prompt(ctx: Context, onOk: () -> Unit) {
        try {
            val exec = ctx.mainExecutor
            val p = BiometricPrompt.Builder(ctx).setTitle("Unlock MochiManager").setNegativeButton("Use PIN", exec) { _, _ -> }.build()
            p.authenticate(CancellationSignal(), exec, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onOk()
                }
            })
        } catch (_: Throwable) {
        }
    }
}
