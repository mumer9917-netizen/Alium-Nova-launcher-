package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object VaultCrypto {
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256
    private const val DEFAULT_ITERATIONS = 65_536
    private const val VERSION_PREFIX = "pbkdf2_sha256"

    private val secureRandom = SecureRandom()

    data class DerivedSecret(
        val hash: String,
        val salt: String,
    )

    data class VerificationResult(
        val verified: Boolean,
        val needsMigration: Boolean,
    )

    fun deriveSecret(secret: String, iterations: Int = DEFAULT_ITERATIONS): DerivedSecret {
        val saltBytes = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(saltBytes)
        val derivedBytes = pbkdf2(secret, saltBytes, iterations)
        return DerivedSecret(
            hash = "$VERSION_PREFIX:$iterations:${derivedBytes.toHex()}",
            salt = saltBytes.toHex(),
        )
    }

    fun verifySecret(
        secret: String,
        storedHash: String?,
        storedSalt: String?,
    ): VerificationResult {
        if (storedHash.isNullOrBlank()) {
            return VerificationResult(verified = false, needsMigration = false)
        }
        if (!storedSalt.isNullOrBlank()) {
            val saltBytes = hexToBytes(storedSalt) ?: return VerificationResult(false, false)
            val parsed = parseVersionedHash(storedHash)
            val (iterations, expectedBytes) = if (parsed != null) {
                parsed
            } else {
                val rawBytes = hexToBytes(storedHash) ?: return VerificationResult(false, false)
                DEFAULT_ITERATIONS to rawBytes
            }
            val candidateBytes = pbkdf2(secret, saltBytes, iterations)
            val ok = MessageDigest.isEqual(candidateBytes, expectedBytes)
            return VerificationResult(verified = ok, needsMigration = false)
        }

        // Legacy unsalted SHA-256 fallback for pre-upgrade secrets
        val legacyExpected = hexToBytes(storedHash) ?: return VerificationResult(false, false)
        val legacyCandidate = MessageDigest.getInstance("SHA-256").digest(secret.toByteArray(Charsets.UTF_8))
        val ok = MessageDigest.isEqual(legacyCandidate, legacyExpected)
        return VerificationResult(verified = ok, needsMigration = ok)
    }

    fun legacySha256Hex(secret: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(secret.toByteArray(Charsets.UTF_8))
        return bytes.toHex()
    }

    private fun pbkdf2(secret: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun parseVersionedHash(storedHash: String): Pair<Int, ByteArray>? {
        val parts = storedHash.split(':')
        if (parts.size != 3 || parts[0] != VERSION_PREFIX) return null
        val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return null
        val bytes = hexToBytes(parts[2]) ?: return null
        return iterations to bytes
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return try {
            ByteArray(hex.length / 2) { idx ->
                val i = idx * 2
                hex.substring(i, i + 2).toInt(16).toByte()
            }
        } catch (_: Exception) {
            null
        }
    }
}
