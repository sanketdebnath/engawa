package io.github.sanketdebnath.engawa.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

	@Test
	fun acceptsOnlyTheOriginalPassword() {
		val hash = PasswordHasher.hash("1234")
		assertTrue(PasswordHasher.verify("1234", hash))
		assertFalse(PasswordHasher.verify("1235", hash))
	}

	@Test
	fun saltsEveryHash() {
		assertNotEquals(PasswordHasher.hash("1234"), PasswordHasher.hash("1234"))
	}

	@Test
	fun rejectsMalformedHash() {
		assertFalse(PasswordHasher.verify("1234", "81dc9bdb52d04dc20036dbd8313ed055"))
		assertFalse(PasswordHasher.verify("1234", ""))
	}
}
