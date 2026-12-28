package io.github.sanketdebnath.engawa.core.prefs

import android.content.Context
import android.graphics.drawable.Drawable
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.ContextThemeWrapper
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.os.LocaleListCompat
import androidx.documentfile.provider.DocumentFile
import androidx.preference.PreferenceManager
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.util.ext.connectivityManager
import io.github.sanketdebnath.engawa.core.util.ext.getThemeDrawable
import io.github.sanketdebnath.engawa.core.util.ext.toUriOrNull
import io.github.sanketdebnath.engawa.filter.data.SavedFiltersRepository
import org.koitharu.kotatsu.parsers.model.MangaSource
import com.google.android.material.R as materialR

private const val APP_USER_AGENT = "Engawa/${BuildConfig.VERSION_NAME} (Android)"

fun AppSettings(context: Context) =
	AppSettings(PreferencesStore(PreferenceManager.getDefaultSharedPreferences(context)))

fun SourceSettings(context: Context, source: MangaSource) = SourceSettings(sourceStore(context, source), APP_USER_AGENT)

private fun sourceStore(context: Context, source: MangaSource) =
	PreferencesStore(context.getSharedPreferences(SourceSettings.storeName(source), Context.MODE_PRIVATE))

fun SavedFiltersRepository(context: Context) = SavedFiltersRepository { source -> sourceStore(context, source) }

val AppSettings.appLocales: LocaleListCompat
	get() = LocaleListCompat.forLanguageTags(appLocaleTags)

/** [Uri.EMPTY] is silence. */
var AppSettings.notificationSound: Uri
	get() = when (val sound = notificationSoundAddress) {
		null -> Settings.System.DEFAULT_NOTIFICATION_URI
		else -> sound.toUriOrNull() ?: Uri.EMPTY
	}
	set(value) {
		notificationSoundAddress = value.toString()
	}

var AppSettings.periodicalBackupDirectory: Uri?
	get() = periodicalBackupLocation?.toUriOrNull()
	set(value) {
		periodicalBackupLocation = value?.toString()
	}

fun AppSettings.getPagesSaveDir(context: Context): DocumentFile? = pagesSaveLocation?.toUriOrNull()?.let { uri ->
	DocumentFile.fromTreeUri(context, uri)?.takeIf { it.canWrite() }
}

/** For work that the user did not ask for and may not notice. */
fun NetworkPolicy.isAllowedInBackground(context: Context): Boolean {
	val connectivity = context.connectivityManager
	val isRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
		connectivity.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
	return !isRestricted && when (this) {
		NetworkPolicy.NEVER -> false
		NetworkPolicy.ALWAYS -> true
		NetworkPolicy.NON_METERED -> !connectivity.isActiveNetworkMetered
	}
}

fun ReaderBackground.resolve(context: Context): Drawable? = when (this) {
	ReaderBackground.DEFAULT -> context.getThemeDrawable(android.R.attr.windowBackground)
	ReaderBackground.LIGHT -> ContextThemeWrapper(context, materialR.style.ThemeOverlay_Material3_Light)
		.getThemeDrawable(android.R.attr.windowBackground)

	ReaderBackground.DARK -> ContextThemeWrapper(context, materialR.style.ThemeOverlay_Material3_Dark)
		.getThemeDrawable(android.R.attr.windowBackground)

	ReaderBackground.WHITE -> ContextCompat.getColor(context, android.R.color.white).toDrawable()
	ReaderBackground.BLACK -> ContextCompat.getColor(context, android.R.color.black).toDrawable()
}

@get:StringRes
val NavItem.title: Int
	get() = when (this) {
		NavItem.HISTORY -> R.string.history
		NavItem.FAVORITES -> R.string.favourites
		NavItem.LOCAL -> R.string.on_device
		NavItem.EXPLORE -> R.string.explore
		NavItem.SUGGESTIONS -> R.string.suggestions
		NavItem.FEED -> R.string.feed
		NavItem.UPDATED -> R.string.updated
		NavItem.BOOKMARKS -> R.string.bookmarks
	}

@get:StringRes
val SearchSuggestionType.titleResId: Int
	get() = when (this) {
		SearchSuggestionType.GENRES -> R.string.genres
		SearchSuggestionType.QUERIES_RECENT -> R.string.recent_queries
		SearchSuggestionType.QUERIES_SUGGEST -> R.string.suggested_queries
		SearchSuggestionType.MANGA -> R.string.content_type_manga
		SearchSuggestionType.SOURCES -> R.string.remote_sources
		SearchSuggestionType.RECENT_SOURCES -> R.string.recent_sources
		SearchSuggestionType.AUTHORS -> R.string.authors
	}
