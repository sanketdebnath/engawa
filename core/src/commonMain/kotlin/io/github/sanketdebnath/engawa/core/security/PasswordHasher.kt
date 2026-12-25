package io.github.sanketdebnath.engawa.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {

	// The SHA-256 variant is only available since Android 8
	private const val ALGORITHM = "PBKDF2WithHmacSHA1"
	private const val ITERATIONS = 300_000
	private const val KEY_LENGTH_BITS = 160
	private const val SALT_LENGTH_BYTES = 16
	private const val SEPARATOR = ':'

	fun hash(password: String): String {
		val salt = ByteArray(SALT_LENGTH_BYTES).also(SecureRandom()::nextBytes)
		return salt.toHexString() + SEPARATOR + derive(password, salt).toHexString()
	}

	fun verify(password: String, storedHash: String): Boolean = runCatching {
		val salt = storedHash.substringBefore(SEPARATOR).hexToByteArray()
		val expected = storedHash.substringAfter(SEPARATOR).hexToByteArray()
		MessageDigest.isEqual(expected, derive(password, salt))
	}.getOrDefault(false)

	private fun derive(password: String, salt: ByteArray): ByteArray {
		val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
		return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
	}
}
