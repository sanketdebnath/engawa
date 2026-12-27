package io.github.sanketdebnath.engawa.settings.tracker

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.TrackerDownloadStrategy
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.settings.NotificationSettingsLegacyFragment
import io.github.sanketdebnath.engawa.settings.SettingsActivity
import io.github.sanketdebnath.engawa.settings.compose.ChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.DisabledRow
import io.github.sanketdebnath.engawa.settings.compose.KeepTogether
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.MultiChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.utils.DozeHelper
import io.github.sanketdebnath.engawa.tracker.ui.debug.TrackerDebugActivity
import io.github.sanketdebnath.engawa.tracker.work.TrackerNotificationHelper
import javax.inject.Inject

@AndroidEntryPoint
class TrackerSettingsFragment : SettingsPageFragment(R.string.new_chapters) {

	private val viewModel by viewModels<TrackerSettingsViewModel>()
	private val dozeHelper = DozeHelper(this)

	/** Permission for notifications can change while the app is in the background. */
	private var areNotificationsEnabled by mutableStateOf(false)

	@Inject
	lateinit var notificationHelper: TrackerNotificationHelper

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		dozeHelper.update()
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(view, this))
	}

	override fun onResume() {
		super.onResume()
		areNotificationsEnabled = notificationHelper.getAreNotificationsEnabled()
	}

	@Composable
	override fun ColumnScope.Page() {
		val isEnabled = settingOf(AppSettings.KEY_TRACKER_ENABLED) { isTrackerEnabled }
		val lastCheck by viewModel.lastCheck.collectAsStateWithLifecycle()
		val isChecking by viewModel.isChecking.collectAsStateWithLifecycle()
		LastCheckCard(
			lastCheck = lastCheck,
			isEnabled = isEnabled,
			isChecking = isChecking,
			onEnabledChange = { prefs.edit { putBoolean(AppSettings.KEY_TRACKER_ENABLED, it) } },
			onCheckClick = viewModel::checkNow,
			modifier = Modifier.setting(AppSettings.KEY_TRACKER_ENABLED),
		)
		Frequency(isEnabled)
		SourcesGroup(isEnabled)
		NewChaptersGroup(isEnabled)
		KeepTogether {
			DebugGroup(isEnabled)
			Warning()
		}
	}

	@Composable
	private fun Toggle(
		@StringRes title: Int,
		@StringRes support: Int?,
		key: String,
		isChecked: Boolean,
		corners: Corners,
		isEnabled: Boolean = true,
	) = SwitchRow(
		title = stringResource(title),
		isChecked = isChecked,
		corners = corners,
		onChange = { prefs.edit { putBoolean(key, it) } },
		modifier = Modifier.setting(key),
		support = support?.let { stringResource(it) },
		isEnabled = isEnabled,
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)

	@Composable
	private fun Frequency(isEnabled: Boolean) {
		val frequency = settingOf(AppSettings.KEY_TRACKER_FREQUENCY) { trackerFrequencyFactor }
		val names = stringArrayResource(R.array.tracker_frequency)
		val values = stringArrayResource(R.array.values_tracker_frequency)
		val title = stringResource(R.string.frequency_of_check)
		val modifier = Modifier.setting(AppSettings.KEY_TRACKER_FREQUENCY)
		if (!isEnabled) {
			val index = values.indexOfFirst { it.toFloat() == frequency }
			SettingsGroup(null) {
				row { corners -> DisabledRow(title, names.getOrNull(index), corners, modifier) }
			}
			return
		}
		Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(title)
			SegmentedRow(
				items = values.indices.toList(),
				isSelected = { values[it].toFloat() == frequency },
				nameOf = { names[it] },
				onClick = { prefs.edit { putString(AppSettings.KEY_TRACKER_FREQUENCY, values[it]) } },
			)
		}
	}

	@Composable
	private fun SourcesGroup(isEnabled: Boolean) {
		val sources = settingOf(AppSettings.KEY_TRACK_SOURCES) { trackSources }
		val isWifiOnly = settingOf(AppSettings.KEY_TRACKER_WIFI_ONLY) { isTrackerWifiOnly }
		val categories by viewModel.categories.collectAsStateWithLifecycle()
		val names = stringArrayResource(R.array.track_sources)
		val values = stringArrayResource(R.array.values_track_sources).toList()
		val sourcesSummary = values.indices
			.filter { values[it] in sources }
			.joinToString { names[it] }
			.ifEmpty { stringResource(R.string.dont_check) }
		val noCategories = stringResource(R.string.no_categories)
		val categoriesSummary = categories?.let { names -> names.joinToString().ifEmpty { noCategories } }
		SettingsGroup(stringResource(R.string.what_to_check)) {
			row { corners ->
				val modifier = Modifier.setting(AppSettings.KEY_TRACK_SOURCES)
				val title = stringResource(R.string.track_sources)
				if (isEnabled) {
					MultiChoiceRow(
						title = title,
						items = values,
						selected = sources,
						nameOf = { names[values.indexOf(it)] },
						corners = corners,
						onChange = { prefs.edit { putStringSet(AppSettings.KEY_TRACK_SOURCES, it) } },
						modifier = modifier,
						support = sourcesSummary,
					)
				} else {
					DisabledRow(title, sourcesSummary, corners, modifier)
				}
			}
			row { corners ->
				val modifier = Modifier.setting(AppSettings.KEY_TRACK_CATEGORIES)
				val title = stringResource(R.string.only_these_categories)
				if (isEnabled && AppSettings.TRACK_FAVOURITES in sources) {
					LinkRow(
						title = title,
						corners = corners,
						onClick = { router.showTrackerCategoriesConfigSheet() },
						modifier = modifier,
						support = categoriesSummary,
					)
				} else {
					DisabledRow(title, categoriesSummary, corners, modifier)
				}
			}
			row { corners ->
				Toggle(
					R.string.only_using_wifi,
					R.string.tracker_wifi_only_summary,
					AppSettings.KEY_TRACKER_WIFI_ONLY,
					isWifiOnly,
					corners,
					isEnabled,
				)
			}
		}
	}

	@Composable
	private fun NewChaptersGroup(isEnabled: Boolean) {
		val isNotificationsOn = settingOf(AppSettings.KEY_TRACKER_NOTIFICATIONS) { isTrackerNotificationsEnabled }
		val download = settingOf(AppSettings.KEY_TRACKER_DOWNLOAD) { trackerDownloadStrategy }
		val isNsfwDisabled = settingOf(AppSettings.KEY_TRACKER_NO_NSFW) { isTrackerNsfwDisabled }
		val strategies = stringArrayResource(R.array.tracker_download_strategies)
		// The app's own switch is part of the answer, so it is asked again when that changes
		val isShown = remember(isNotificationsOn, areNotificationsEnabled) {
			notificationHelper.getAreNotificationsEnabled()
		}
		val notificationsSummary = stringResource(
			if (isShown) R.string.show_notification_new_chapters_on else R.string.show_notification_new_chapters_off,
		)
		SettingsGroup(stringResource(R.string.when_something_is_new)) {
			row { corners ->
				val modifier = Modifier.setting(AppSettings.KEY_NOTIFICATIONS_SETTINGS)
				val title = stringResource(R.string.sound_and_notifications)
				if (isEnabled) {
					LinkRow(
						title = title,
						corners = corners,
						onClick = ::openNotificationSettings,
						modifier = modifier,
						support = notificationsSummary,
					)
				} else {
					DisabledRow(title, notificationsSummary, corners, modifier)
				}
			}
			row { corners ->
				val modifier = Modifier.setting(AppSettings.KEY_TRACKER_DOWNLOAD)
				val title = stringResource(R.string.download_new_chapters)
				if (isEnabled) {
					ChoiceRow(
						title = title,
						items = TrackerDownloadStrategy.entries,
						selected = download,
						nameOf = { strategies[it.ordinal] },
						corners = corners,
						onSelect = { prefs.edit { putString(AppSettings.KEY_TRACKER_DOWNLOAD, it.name) } },
						modifier = modifier,
					)
				} else {
					DisabledRow(title, strategies[download.ordinal], corners, modifier)
				}
			}
			row { corners ->
				Toggle(
					R.string.disable_nsfw_notifications,
					R.string.disable_nsfw_notifications_summary,
					AppSettings.KEY_TRACKER_NO_NSFW,
					isNsfwDisabled,
					corners,
					isEnabled,
				)
			}
		}
	}

	@Composable
	private fun DebugGroup(isEnabled: Boolean) {
		SettingsGroup(stringResource(R.string.if_checks_stop)) {
			row { corners ->
				val modifier = Modifier.setting(AppSettings.KEY_TRACKER_DEBUG)
				val title = stringResource(R.string.tracker_debug_info)
				val support = stringResource(R.string.tracker_debug_info_summary)
				if (isEnabled) {
					LinkRow(
						title = title,
						corners = corners,
						onClick = { startActivity(Intent(requireContext(), TrackerDebugActivity::class.java)) },
						modifier = modifier,
						support = support,
					)
				} else {
					DisabledRow(title, support, corners, modifier)
				}
			}
			if (dozeHelper.isAvailable) {
				row { corners ->
					val modifier = Modifier.setting(AppSettings.KEY_IGNORE_DOZE)
					val title = stringResource(R.string.disable_battery_optimization)
					val support = stringResource(R.string.disable_battery_optimization_summary)
					if (isEnabled) {
						LinkRow(
							title = title,
							corners = corners,
							onClick = { dozeHelper.startIgnoreDoseActivity() },
							modifier = modifier,
							support = support,
						)
					} else {
						DisabledRow(title, support, corners, modifier)
					}
				}
			}
		}
	}

	@Composable
	private fun Warning() {
		val warning = stringResource(R.string.tracker_warning)
		val readMore = stringResource(R.string.read_more)
		val linkStyle = SpanStyle(
			color = MaterialTheme.colorScheme.onSurface,
			textDecoration = TextDecoration.Underline,
		)
		Text(
			text = buildAnnotatedString {
				append(warning)
				append(" ")
				val link = LinkAnnotation.Clickable("read_more", TextLinkStyles(linkStyle)) {
					router.openExternalBrowser("https://dontkillmyapp.com/")
				}
				withLink(link) { append(readMore) }
			},
			modifier = Modifier.setting(AppSettings.KEY_TRACK_WARNING),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}

	private fun openNotificationSettings() {
		val context = requireContext()
		when {
			Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> startActivitySafe(
				Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
					.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
			)

			!notificationHelper.getAreNotificationsEnabled() -> startActivitySafe(
				Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
					.setData(Uri.fromParts("package", context.packageName, null)),
			)

			else -> (activity as? SettingsActivity)
				?.openFragment(NotificationSettingsLegacyFragment::class.java, null, false)
		}
	}

	private fun startActivitySafe(intent: Intent) {
		try {
			startActivity(intent)
		} catch (_: ActivityNotFoundException) {
			Snackbar.make(snackbarHost, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}
}
