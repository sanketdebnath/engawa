package org.koitharu.kotatsu.settings

import android.content.SharedPreferences
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.ChoiceChip
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.settings.compose.DisabledRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting
import org.koitharu.kotatsu.settings.utils.TagsAutoCompleteProvider
import org.koitharu.kotatsu.suggestions.domain.SuggestionRepository
import org.koitharu.kotatsu.suggestions.ui.SuggestionsWorker
import javax.inject.Inject

@AndroidEntryPoint
class SuggestionsSettingsFragment : SettingsPageFragment(R.string.suggestions),
	SharedPreferences.OnSharedPreferenceChangeListener {

	@Inject
	lateinit var repository: SuggestionRepository

	@Inject
	lateinit var tagsCompletionProvider: TagsAutoCompleteProvider

	@Inject
	lateinit var suggestionsScheduler: SuggestionsWorker.Scheduler

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		settings.subscribe(this)
	}

	override fun onDestroy() {
		super.onDestroy()
		settings.unsubscribe(this)
	}

	override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
		if (settings.isSuggestionsEnabled && (key == AppSettings.KEY_SUGGESTIONS
				|| key == AppSettings.KEY_SUGGESTIONS_EXCLUDE_TAGS
				|| key == AppSettings.KEY_SUGGESTIONS_EXCLUDE_NSFW)
		) {
			updateSuggestions()
		}
	}

	private fun updateSuggestions() {
		lifecycleScope.launch(Dispatchers.Default) {
			suggestionsScheduler.startNow()
		}
	}

	@Composable
	override fun ColumnScope.Page() {
		val isEnabled = settingOf(AppSettings.KEY_SUGGESTIONS) { isSuggestionsEnabled }
		val tags = settingOf(AppSettings.KEY_SUGGESTIONS_EXCLUDE_TAGS) {
			this@SuggestionsSettingsFragment.prefs.getString(AppSettings.KEY_SUGGESTIONS_EXCLUDE_TAGS, null).orEmpty()
		}
		SettingsGroup(null) {
			row { corners ->
				Toggle(R.string.suggestions_enable, null, AppSettings.KEY_SUGGESTIONS, corners)
			}
		}
		SettingsGroup(null) {
			row { corners ->
				Toggle(
					R.string.only_using_wifi,
					R.string.suggestions_wifi_only_summary,
					AppSettings.KEY_SUGGESTIONS_WIFI_ONLY,
					corners,
					isEnabled,
				)
			}
			row { corners ->
				Toggle(
					R.string.include_disabled_sources,
					R.string.suggestions_disabled_sources_summary,
					AppSettings.KEY_SUGGESTIONS_DISABLED_SOURCES,
					corners,
					isEnabled,
				)
			}
			row { corners ->
				Toggle(
					R.string.notifications_enable,
					R.string.suggestions_notifications_summary,
					AppSettings.KEY_SUGGESTIONS_NOTIFICATIONS,
					corners,
					isEnabled,
				)
			}
			row { corners -> ExcludedTags(tags, isEnabled, corners) }
			row { corners ->
				Toggle(
					R.string.exclude_nsfw_from_suggestions,
					R.string.exclude_nsfw_from_suggestions_summary,
					AppSettings.KEY_SUGGESTIONS_EXCLUDE_NSFW,
					corners,
					isEnabled,
				)
			}
		}
		Text(
			text = stringResource(R.string.suggestions_info),
			modifier = Modifier.setting(AppSettings.KEY_TRACK_WARNING),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}

	@Composable
	private fun Toggle(
		@StringRes title: Int,
		@StringRes support: Int?,
		key: String,
		corners: Corners,
		isEnabled: Boolean = true,
	) {
		val isChecked = settingOf(key) { this@SuggestionsSettingsFragment.prefs.getBoolean(key, false) }
		SwitchRow(
			title = stringResource(title),
			isChecked = isChecked,
			corners = corners,
			onChange = { prefs.edit { putBoolean(key, it) } },
			modifier = Modifier.setting(key),
			support = support?.let { stringResource(it) },
			isEnabled = isEnabled,
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		)
	}

	@Composable
	private fun ExcludedTags(tags: String, isEnabled: Boolean, corners: Corners) {
		var isOpen by rememberSaveable { mutableStateOf(false) }
		val title = stringResource(R.string.suggestions_excluded_genres)
		val support = tags.trimEnd(' ', ',').ifEmpty {
			stringResource(R.string.suggestions_excluded_genres_summary)
		}
		val modifier = Modifier.setting(AppSettings.KEY_SUGGESTIONS_EXCLUDE_TAGS)
		if (!isEnabled) {
			DisabledRow(title, support, corners, modifier)
			return
		}
		ActionRow(
			title = title,
			corners = corners,
			onClick = { isOpen = true },
			modifier = modifier,
			support = support,
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		)
		if (isOpen) {
			TagsDialog(title, tags) { isOpen = false }
		}
	}

	@OptIn(ExperimentalLayoutApi::class)
	@Composable
	private fun TagsDialog(title: String, initial: String, onDismiss: () -> Unit) {
		var text by rememberSaveable { mutableStateOf(initial) }
		val query = lastTag(text)
		val completions by produceState(emptyList<String>(), query) {
			value = withContext(Dispatchers.Default) { tagsCompletionProvider.getSuggestions(query) }
		}
		AlertDialog(
			onDismissRequest = onDismiss,
			title = { Text(title) },
			text = {
				Column(
					modifier = Modifier.verticalScroll(rememberScrollState()),
					verticalArrangement = Arrangement.spacedBy(10.dp),
				) {
					TextField(value = text, onValueChange = { text = it })
					FlowRow(
						horizontalArrangement = Arrangement.spacedBy(6.dp),
						verticalArrangement = Arrangement.spacedBy(6.dp),
					) {
						completions.forEach { tag ->
							ChoiceChip(
								title = tag,
								isSelected = false,
								onClick = { text = completeTag(text, tag) },
							)
						}
					}
				}
			},
			confirmButton = {
				TextButton(
					onClick = {
						onDismiss()
						prefs.edit { putString(AppSettings.KEY_SUGGESTIONS_EXCLUDE_TAGS, text) }
					},
				) { Text(stringResource(R.string.save)) }
			},
			dismissButton = {
				TextButton(onDismiss) { Text(stringResource(android.R.string.cancel)) }
			},
		)
	}
}

/** The genre being typed, after the last comma. */
internal fun lastTag(text: String): String = text.substringAfterLast(',').trim()

/** Puts [tag] in place of the genre being typed, ready for the next one. */
internal fun completeTag(text: String, tag: String): String {
	val done = text.substringBeforeLast(',', "").trim()
	return if (done.isEmpty()) "$tag, " else "$done, $tag, "
}
