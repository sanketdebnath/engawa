package org.koitharu.kotatsu.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koitharu.kotatsu.settings.protect.canSignInToKitsu
import org.koitharu.kotatsu.settings.protect.isPasswordHintShown
import org.koitharu.kotatsu.settings.protect.isPasswordLongEnough
import org.koitharu.kotatsu.settings.protect.isValidEmail

class PasswordRulesTest {

	@Test
	fun lengthAndHint() {
		assertFalse(isPasswordLongEnough("123"))
		assertTrue(isPasswordLongEnough("1234"))
		assertTrue(isPasswordHintShown("", isSecondStep = false))
		assertFalse(isPasswordHintShown("1234", isSecondStep = false))
		assertTrue(isPasswordHintShown("1234", isSecondStep = true))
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
