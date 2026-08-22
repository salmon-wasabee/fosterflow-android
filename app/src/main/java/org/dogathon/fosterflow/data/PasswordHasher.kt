package org.dogathon.fosterflow.data

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal object PasswordHasher {
    private const val iterations = 120_000
    private const val keyLengthBits = 256

    fun create(password: String): Pair<String, String> {
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        return encode(password, salt) to Base64.getEncoder().encodeToString(salt)
    }

    fun verify(password: String, expectedHash: String, encodedSalt: String): Boolean {
        val salt = Base64.getDecoder().decode(encodedSalt)
        return encode(password, salt) == expectedHash
    }

    private fun encode(password: String, salt: ByteArray): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, keyLengthBits)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return Base64.getEncoder().encodeToString(bytes)
    }
}
