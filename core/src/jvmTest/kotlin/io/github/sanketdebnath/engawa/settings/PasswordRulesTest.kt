package io.github.sanketdebnath.engawa.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.sanketdebnath.engawa.settings.protect.canSignInToKitsu
import io.github.sanketdebnath.engawa.settings.protect.isPasswordLongEnough
import io.github.sanketdebnath.engawa.settings.protect.isValidEmail

class PasswordRulesTest {

	@Test
	fun length() {
		assertFalse(isPasswordLongEnough("123"))
		assertTrue(isPasswordLongEnough("1234"))
	}

	@Test
	fun signIn() {
		assertTrue(isValidEmail("reader@example.com"))
		assertFalse(isValidEmail("reader@example"))
		assertTrue(canSignInToKitsu("reader@example.com", "abc"))
		assertFalse(canSignInToKitsu("reader@example.com", "ab"))
		assertFalse(canSignInToKitsu("", "abc"))
	}
}
