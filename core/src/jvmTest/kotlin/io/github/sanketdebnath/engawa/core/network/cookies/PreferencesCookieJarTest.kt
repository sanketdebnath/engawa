package io.github.sanketdebnath.engawa.core.network.cookies

import io.github.sanketdebnath.engawa.core.prefs.FileStore
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PreferencesCookieJarTest {

	@get:Rule
	val folder = TemporaryFolder()

	private val url = "https://example.com/list".toHttpUrl()

	private fun openJar() = PreferencesCookieJar(FileStore(File(folder.root, "cookies.json")))

	private fun cookie(text: String) = requireNotNull(Cookie.parse(url, text))

	@Test
	fun onlyLastingCookiesSurviveARestart() {
		openJar().saveFromResponse(url, listOf(cookie("session=1"), cookie("login=a=b; Max-Age=1000; Secure; HttpOnly")))
		assertEquals(listOf("a=b"), openJar().loadForRequest(url).map { it.value })
		assertEquals(emptyList<Cookie>(), openJar().loadForRequest("https://other.com/".toHttpUrl()))
	}

	@Test
	fun aNewCookieWinsOverTheStoredOne() {
		openJar().saveFromResponse(url, listOf(cookie("login=old; Max-Age=1000; Secure")))
		val jar = openJar()
		jar.saveFromResponse(url, listOf(cookie("login=new; Max-Age=1000; Secure")))
		assertEquals(listOf("new"), jar.loadForRequest(url).map { it.value })
	}

	@Test
	fun removesOnlyWhatIsAskedFor() {
		val jar = openJar()
		jar.saveFromResponse(url, listOf(cookie("a=1; Max-Age=1000"), cookie("b=2; Max-Age=1000")))
		jar.removeCookies(url) { it.name == "a" }
		assertEquals(listOf("b"), openJar().loadForRequest(url).map { it.name })
	}
}
