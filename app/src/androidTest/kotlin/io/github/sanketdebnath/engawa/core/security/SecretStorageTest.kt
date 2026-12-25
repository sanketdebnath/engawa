package io.github.sanketdebnath.engawa.core.security

import android.content.Context
import androidx.preference.PreferenceManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.scrobbling.common.data.ScrobblerStorage
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerService

@RunWith(AndroidJUnit4::class)
class SecretStorageTest {

	private val context = InstrumentationRegistry.getInstrumentation().targetContext

	// Without this the test password locks the installed app
	@After
	fun clearSettings() {
		PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
	}

	@Test
	fun trackerTokenIsEncryptedOnDisk() {
		val storage = ScrobblerStorage(context, ScrobblerService.ANILIST)
		storage.accessToken = "secret"
		val rawValues = context.getSharedPreferences(ScrobblerService.ANILIST.name, Context.MODE_PRIVATE).all.values
		assertFalse(rawValues.any { it.toString().contains("secret") })
		assertEquals("secret", storage.accessToken)
		storage.accessToken = null
		assertNull(storage.accessToken)
	}

	@Test
	fun unreadableTokenMeansSignedOut() {
		assertNull(KeystoreCipher.decrypt("not encrypted"))
	}

	@Test
	fun backupNeitherLeaksNorReplacesSecrets() {
		PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
		val settings = AppSettings(context)
		settings.appPassword = "device hash"
		settings.discordToken = "device token"
		val exported = settings.getBackupValues()
		assertFalse(exported.containsKey(AppSettings.KEY_APP_PASSWORD))
		assertFalse(exported.containsKey(AppSettings.KEY_DISCORD_TOKEN))

		settings.restoreBackupValues(mapOf(AppSettings.KEY_APP_PASSWORD to "imported", AppSettings.KEY_DOH to "GOOGLE"))
		assertEquals("device hash", settings.appPassword)
		assertEquals("device token", settings.discordToken)
		assertNotEquals("NONE", settings.dnsOverHttps.name)
	}
}
