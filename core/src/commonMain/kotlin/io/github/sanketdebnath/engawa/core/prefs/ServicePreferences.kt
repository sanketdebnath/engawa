package io.github.sanketdebnath.engawa.core.prefs

import io.github.sanketdebnath.engawa.core.network.DoHProvider
import org.koitharu.kotatsu.parsers.util.find
import org.koitharu.kotatsu.parsers.util.mapToSet
import org.koitharu.kotatsu.parsers.util.nullIfEmpty
import java.net.Proxy
import java.util.concurrent.TimeUnit

/** The part of [AppSettings] about the network and about work in the background. */
abstract class ServicePreferences(prefs: KeyValueStore) : ReaderPreferences(prefs) {

	val isTrackerEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_TRACKER_ENABLED, true)

	val isTrackerWifiOnly: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_TRACKER_WIFI_ONLY, false)

	val trackerFrequencyFactor: Float
		get() = prefs.getString(AppSettings.KEY_TRACKER_FREQUENCY, null)?.toFloatOrNull() ?: 1f

	val isTrackerNotificationsEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_TRACKER_NOTIFICATIONS, true)

	val isTrackerNsfwDisabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_TRACKER_NO_NSFW, false)

	val trackerDownloadStrategy: TrackerDownloadStrategy
		get() = prefs.getEnumValue(AppSettings.KEY_TRACKER_DOWNLOAD, TrackerDownloadStrategy.DISABLED)

	val trackSources: Set<String>
		get() = prefs.getStringSet(AppSettings.KEY_TRACK_SOURCES, null) ?: setOf(AppSettings.TRACK_FAVOURITES)

	/** The address of the sound. Null stands for the one of the system, an empty text for silence. */
	var notificationSoundAddress: String?
		get() = prefs.getString(AppSettings.KEY_NOTIFICATIONS_SOUND, null)
		set(value) = prefs.edit { putString(AppSettings.KEY_NOTIFICATIONS_SOUND, value) }

	val notificationVibrate: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_NOTIFICATIONS_VIBRATE, false)

	val notificationLight: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_NOTIFICATIONS_LIGHT, true)

	var isSuggestionsEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_SUGGESTIONS, false)
		set(value) = prefs.edit { putBoolean(AppSettings.KEY_SUGGESTIONS, value) }

	val isSuggestionsWiFiOnly: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_SUGGESTIONS_WIFI_ONLY, false)

	val isSuggestionsExcludeNsfw: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_SUGGESTIONS_EXCLUDE_NSFW, false)

	val isSuggestionsIncludeDisabledSources: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_SUGGESTIONS_DISABLED_SOURCES, false)

	val isSuggestionsNotificationAvailable: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_SUGGESTIONS_NOTIFICATIONS, false)

	val suggestionsTagsBlacklist: Set<String>
		get() {
			val string = prefs.getString(AppSettings.KEY_SUGGESTIONS_EXCLUDE_TAGS, null)?.trimEnd(' ', ',')
			if (string.isNullOrEmpty()) {
				return emptySet()
			}
			return string.split(',').mapToSet { it.trim() }
		}

	var allowDownloadOnMeteredNetwork: TriStateOption
		get() = prefs.getEnumValue(AppSettings.KEY_DOWNLOADS_METERED_NETWORK, TriStateOption.ASK)
		set(value) = prefs.edit { putEnumValue(AppSettings.KEY_DOWNLOADS_METERED_NETWORK, value) }

	val preferredDownloadFormat: DownloadFormat
		get() = prefs.getEnumValue(AppSettings.KEY_DOWNLOADS_FORMAT, DownloadFormat.AUTOMATIC)

	val isAutoLocalChaptersCleanupEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_CHAPTERS_CLEAR_AUTO, false)

	val isMirrorSwitchingEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_MIRROR_SWITCHING, false)

	val isAdBlockEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_ADBLOCK, false)

	val isOfflineCheckDisabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_OFFLINE_DISABLED, false)

	/** Whether details and chapters are loaded ahead. */
	val contentPrefetchPolicy: NetworkPolicy
		get() = NetworkPolicy.from(prefs.getString(AppSettings.KEY_PREFETCH_CONTENT, null), NetworkPolicy.NEVER)

	val imagesProxy: Int
		get() {
			val raw = prefs.getString(AppSettings.KEY_IMAGES_PROXY, null)?.toIntOrNull()
			return raw ?: if (prefs.getBoolean(KEY_IMAGES_PROXY_OLD, false)) 0 else -1
		}

	val dnsOverHttps: DoHProvider
		get() = prefs.getEnumValue(AppSettings.KEY_DOH, DoHProvider.NONE)

	val proxyType: Proxy.Type
		get() {
			val raw = prefs.getString(AppSettings.KEY_PROXY_TYPE, null) ?: return Proxy.Type.DIRECT
			return enumValues<Proxy.Type>().find { it.name == raw } ?: Proxy.Type.DIRECT
		}

	val proxyAddress: String?
		get() = prefs.getString(AppSettings.KEY_PROXY_ADDRESS, null)

	val proxyPort: Int
		get() = prefs.getString(AppSettings.KEY_PROXY_PORT, null)?.toIntOrNull() ?: 0

	val proxyLogin: String?
		get() = prefs.getString(AppSettings.KEY_PROXY_LOGIN, null)?.nullIfEmpty()

	val proxyPassword: String?
		get() = prefs.getString(AppSettings.KEY_PROXY_PASSWORD, null)?.nullIfEmpty()

	val isDiscordRpcEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_DISCORD_RPC, false)

	val isDiscordRpcSkipNsfw: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_DISCORD_RPC_SKIP_NSFW, false)

	var discordToken: String?
		get() = prefs.getString(AppSettings.KEY_DISCORD_TOKEN, null)?.trim()?.nullIfEmpty()
		set(value) = prefs.edit { putString(AppSettings.KEY_DISCORD_TOKEN, value?.nullIfEmpty()) }

	val isPeriodicalBackupEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_BACKUP_PERIODICAL_ENABLED, false)

	val periodicalBackupFrequency: Float
		get() = prefs.getString(AppSettings.KEY_BACKUP_PERIODICAL_FREQUENCY, null)?.toFloatOrNull() ?: 7f

	val periodicalBackupFrequencyMillis: Long
		get() = (TimeUnit.DAYS.toMillis(1) * periodicalBackupFrequency).toLong()

	val periodicalBackupMaxCount: Int
		get() = if (prefs.getBoolean(AppSettings.KEY_BACKUP_PERIODICAL_TRIM, true)) {
			prefs.getInt(AppSettings.KEY_BACKUP_PERIODICAL_COUNT, 10)
		} else {
			Int.MAX_VALUE
		}

	/** The address of the folder, in the form of the system. */
	var periodicalBackupLocation: String?
		get() = prefs.getString(AppSettings.KEY_BACKUP_PERIODICAL_OUTPUT, null)
		set(value) = prefs.edit { putString(AppSettings.KEY_BACKUP_PERIODICAL_OUTPUT, value) }

	val isBackupTelegramUploadEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_BACKUP_TG_ENABLED, false)

	val backupTelegramChatId: String?
		get() = prefs.getString(AppSettings.KEY_BACKUP_TG_CHAT, null)?.nullIfEmpty()

	private companion object {

		// Written by old versions only
		const val KEY_IMAGES_PROXY_OLD = "images_proxy"
	}
}
