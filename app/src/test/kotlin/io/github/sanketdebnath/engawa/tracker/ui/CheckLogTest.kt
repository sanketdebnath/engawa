package io.github.sanketdebnath.engawa.tracker.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.tracker.ui.debug.problemText

class CheckLogTest {

	@Test
	fun knownErrorsAreExplained() {
		val prefix = "org.jsoup.HttpStatusException: . Status="
		assertEquals(R.string.problem_not_found, problemText(prefix + "404, URL=[https://a.b/500]"))
		assertEquals(R.string.problem_refused, problemText(prefix + "403, URL=[https://a.b/]"))
		assertEquals(R.string.problem_site, problemText(prefix + "502, URL=[https://a.b/]"))
		assertEquals(R.string.problem_no_answer, problemText("java.net.SocketTimeoutException: timeout"))
	}

	@Test
	fun unknownErrorsStayAsTheyAre() {
		assertNull(problemText("java.lang.IllegalStateException: 404 cats"))
		assertNull(problemText(null))
	}
}
