package io.github.sanketdebnath.engawa.core.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.conscrypt.Conscrypt
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.Security
import java.security.cert.CertificateFactory
import javax.net.ssl.SSLContext

/**
 * The app only installs Conscrypt below Android 10. This checks its native code on the newer versions tests run on.
 */
@RunWith(AndroidJUnit4::class)
class ConscryptTest {

	private val provider = Conscrypt.newProviderBuilder().setName("ConscryptTest").build()

	@Before
	fun install() {
		Security.insertProviderAt(provider, 1)
	}

	@After
	fun uninstall() {
		Security.removeProvider(provider.name)
	}

	@Test
	fun supportsTls13() {
		val sslContext = SSLContext.getInstance("TLS", provider).apply { init(null, null, null) }
		assertTrue("TLSv1.3" in sslContext.supportedSSLParameters.protocols)
	}

	// Conscrypt 2.5.3 aborted the process here: https://github.com/google/conscrypt/issues/1268
	@Test
	fun printsCertificates() {
		val certificate = InstrumentationRegistry.getInstrumentation().targetContext.assets.open("isrgrootx1.pem").use {
			CertificateFactory.getInstance("X.509", provider).generateCertificate(it)
		}
		assertTrue(certificate.toString().contains("ISRG Root X1"))
	}

	@Test
	fun leavesKeystoreEncryptionWorking() {
		assertEquals("secret", KeystoreCipher.decrypt(KeystoreCipher.encrypt("secret")))
	}
}
