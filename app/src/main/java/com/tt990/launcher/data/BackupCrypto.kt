package com.tt990.launcher.data

import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-protected backups. The key comes from the user's password (PBKDF2-SHA256 with a
 * random salt), the data is encrypted with AES-256-GCM. Nothing secret is stored in the app:
 * the file holds only the salt, nonce, iteration count and ciphertext. A wrong password or a
 * changed file fails the GCM check, so nothing is restored.
 */
object BackupCrypto {
    const val SCHEME = "pbkdf2-sha256/aes-256-gcm"
    // About 4 s on the TT990. Stored in each file, so it can be raised later without breaking old backups.
    private const val ITERATIONS = 200_000
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128

    class WrongPassword : Exception()

    fun isEncrypted(root: JSONObject) = root.has("enc")

    /** Encrypts [plain] into a JSON file body. Slow on purpose (key derivation): call off the UI thread. */
    fun encrypt(plain: ByteArray, password: CharArray): String {
        val rnd = SecureRandom()
        val salt = ByteArray(SALT_LEN).also(rnd::nextBytes)
        val iv = ByteArray(IV_LEN).also(rnd::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt, ITERATIONS), GCMParameterSpec(TAG_BITS, iv))
        return JSONObject()
            .put("app", "2s launcher")
            .put("version", 1)
            .put("enc", SCHEME)
            .put("iter", ITERATIONS)
            .put("salt", b64(salt))
            .put("iv", b64(iv))
            .put("data", b64(cipher.doFinal(plain)))
            .toString(2)
    }

    /** Decrypts a file made by [encrypt]. Throws [WrongPassword] if the password (or the file) is wrong. */
    fun decrypt(root: JSONObject, password: CharArray): ByteArray {
        require(root.getString("enc") == SCHEME) { "unknown scheme" }
        val iter = root.getInt("iter")
        require(iter in 10_000..10_000_000) { "bad iterations" }
        val salt = unb64(root.getString("salt"))
        val iv = unb64(root.getString("iv"))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(password, salt, iter), GCMParameterSpec(TAG_BITS, iv))
        return try {
            cipher.doFinal(unb64(root.getString("data")))
        } catch (e: javax.crypto.AEADBadTagException) {
            throw WrongPassword()
        }
    }

    private fun key(password: CharArray, salt: ByteArray, iter: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iter, 256)
        try {
            val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return SecretKeySpec(raw, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)
    private fun unb64(s: String) = Base64.decode(s, Base64.NO_WRAP)
}
