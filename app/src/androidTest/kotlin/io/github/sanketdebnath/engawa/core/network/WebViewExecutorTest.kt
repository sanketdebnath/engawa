package io.github.sanketdebnath.engawa.core.network

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import okhttp3.Headers
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import io.github.sanketdebnath.engawa.core.exceptions.CloudFlareProtectedException
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.core.network.webview.WebViewExecutor
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class WebViewExecutorTest {

	@get:Rule
	var hiltRule = HiltAndroidRule(this)

	/** Created here, because debug builds refuse to create it on the main thread. */
	@Inject
	@BaseHttpClient
	lateinit var httpClient: OkHttpClient

	@Inject
	lateinit var webViewExecutor: WebViewExecutor

	@Before
	fun setUp() = hiltRule.inject()

	@Test
	fun unsolvedCheckIsReportedInsteadOfCancellingTheCaller() = runBlocking {
		val check = CloudFlareProtectedException("http://127.0.0.1:9/", MangaSource("MANGADEX"), Headers.headersOf())
		assertFalse(webViewExecutor.tryResolveCaptcha(check, timeout = 1_000L))
		// Any other failure is attached to the check, and would mean that the timeout was never reached
		assertEquals(emptyList<Throwable>(), check.suppressed.toList())
	}
}
