package io.github.sanketdebnath.engawa.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object KeystoreCipher {

	private const val KEYSTORE = "AndroidKeyStore"
	private const val KEY_ALIAS = "engawa_secrets"
	private const val TRANSFORMATION = "AES/GCM/NoPadding"
	private const val KEY_SIZE_BITS = 256
	private const val IV_LENGTH_BYTES = 12
	private const val TAG_LENGTH_BITS = 128

	fun encrypt(plainText: String): String {
		val cipher = Cipher.getInstance(TRANSFORMATION)
		cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
		return Base64.encodeToString(cipher.iv + cipher.doFinal(plainText.toByteArray()), Base64.NO_WRAP)
	}

	/**
	 * Returns null if the value cannot be read anymore, for example because the system has dropped the key.
	 */
	fun decrypt(encrypted: String): String? = runCatching {
		val bytes = Base64.decode(encrypted, Base64.NO_WRAP)
		val cipher = Cipher.getInstance(TRANSFORMATION)
		val parameters = GCMParameterSpec(TAG_LENGTH_BITS, bytes, 0, IV_LENGTH_BYTES)
		cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), parameters)
		cipher.doFinal(bytes, IV_LENGTH_BYTES, bytes.size - IV_LENGTH_BYTES).decodeToString()
	}.onFailure { e ->
		e.printStackTraceDebug()
	}.getOrNull()

	@Synchronized
	private fun getOrCreateKey(): SecretKey {
		val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
		(keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
		val spec = KeyGenParameterSpec.Builder(
			KEY_ALIAS,
			KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
		).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
			.setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
			.setKeySize(KEY_SIZE_BITS)
			.build()
		return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
			init(spec)
			generateKey()
		}
	}
}
