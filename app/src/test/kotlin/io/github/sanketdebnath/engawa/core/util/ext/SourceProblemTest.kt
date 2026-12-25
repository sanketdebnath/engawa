package io.github.sanketdebnath.engawa.core.util.ext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceProblemTest {

	@Test
	fun `messages for developers are recognised`() {
		assertEquals(
			SourceProblem.Captcha,
			sourceProblem("Failed: . Status=403, URL=[https://a.b/c]\nSolve captcha in webview and then reload"),
		)
		assertEquals(SourceProblem.Status(503), sourceProblem("HTTP error fetching URL. Status=503, URL=[https://a.b]"))
		assertEquals(SourceProblem.Unreadable, sourceProblem("Cannot parse https://a.b/c"))
	}

	@Test
	fun `a plain sentence is kept`() {
		assertNull(sourceProblem("This chapter is not out yet"))
	}
}
