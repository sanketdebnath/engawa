package io.github.sanketdebnath.engawa.settings

import android.content.SharedPreferences
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.favourites.ui.categories.CoverFan
import io.github.sanketdebnath.engawa.settings.compose.DisabledRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.utils.TagsAutoCompleteProvider
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionRepository
import io.github.sanketdebnath.engawa.suggestions.ui.SuggestionsWorker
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

	private val viewModel by viewModels<SuggestionsSettingsViewModel>()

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
		val sources by viewModel.sources.collectAsStateWithLifecycle()
		sources?.let { SourcesCard(it) }
		SettingsGroup(null) {
			row { corners ->
				Toggle(R.string.suggestions_enable, AppSettings.KEY_SUGGESTIONS, corners)
			}
			row { corners ->
				Toggle(R.string.only_using_wifi, AppSettings.KEY_SUGGESTIONS_WIFI_ONLY, corners, isEnabled)
			}
			row { corners ->
				Toggle(
					R.string.include_disabled_sources,
					AppSettings.KEY_SUGGESTIONS_DISABLED_SOURCES,
					corners,
					isEnabled,
				)
			}
			row { corners ->
				Toggle(R.string.suggestions_tell_me, AppSettings.KEY_SUGGESTIONS_NOTIFICATIONS, corners, isEnabled)
			}
			row { corners -> ExcludedTags(tags, isEnabled, corners) }
			row { corners ->
				Toggle(
					R.string.exclude_nsfw_from_suggestions,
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
	private fun SourcesCard(sources: SuggestionSources) {
		Surface(
			modifier = Modifier.fillMaxWidth(),
			shape = RoundedCornerShape(32.dp),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		) {
			Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
				// The side covers hang and tilt below the middle one, so the box leaves room for them
				Box(
					modifier = Modifier
						.fillMaxWidth()
						.height(188.dp),
					contentAlignment = Alignment.Center,
				) {
					CoverFan(
						covers = sources.covers.map { Cover(it.coverUrl, it.source.name) },
						coverWidth = 112.dp,
						coverRatio = 112f / 160f,
						sideDrop = 14.dp,
						cornerRadius = 22.dp,
					)
				}
				Column {
					Text(
						text = stringResource(R.string.suggestions_picked_from),
						style = MaterialTheme.typography.titleMedium,
					)
					val line = when (sources.genres.size) {
						0 -> null
						1 -> stringResource(R.string.suggestions_one_genre, sources.genres[0])
						else -> stringResource(
							R.string.suggestions_two_genres,
							sources.genres[0],
							sources.genres[1],
						)
					}
					if (line != null) {
						Text(
							text = line,
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
						)
					}
				}
			}
		}
	}

	@Composable
	private fun Toggle(
		@StringRes title: Int,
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
			isEnabled = isEnabled,
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		)
	}

	@Composable
	private fun ExcludedTags(tags: String, isEnabled: Boolean, corners: Corners) {
		var isOpen by rememberSaveable { mutableStateOf(false) }
		val title = stringResource(R.string.suggestions_excluded_genres)
		val support = tags.trimEnd(' ', ',').ifEmpty { stringResource(R.string.none) }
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
		EngawaDialog(
			title = title,
			onDismiss = onDismiss,
			buttons = {
				DialogButton(stringResource(android.R.string.cancel), onClick = onDismiss)
				DialogButton(
					title = stringResource(R.string.save),
					onClick = {
						onDismiss()
						prefs.edit { putString(AppSettings.KEY_SUGGESTIONS_EXCLUDE_TAGS, text) }
					},
					isPrimary = true,
				)
			},
		) {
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
		}
	}
}

/** The genre being typed, after the last comma. */
internal fun lastTag(text: String): String = text.substringAfterLast(',').trim()

/** Puts [tag] in place of the genre being typed, ready for the next one. */
internal fun completeTag(text: String, tag: String): String {
	val done = text.substringBeforeLast(',', "").trim()
	return if (done.isEmpty()) "$tag, " else "$done, $tag, "
}
