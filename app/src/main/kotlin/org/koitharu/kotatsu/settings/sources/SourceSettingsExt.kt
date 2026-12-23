package org.koitharu.kotatsu.settings.sources

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import okhttp3.Headers
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.network.CommonHeaders
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.ChoiceChip
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.parsers.config.ConfigKey
import org.koitharu.kotatsu.parsers.network.UserAgents
import org.koitharu.kotatsu.settings.compose.ChoiceRow
import org.koitharu.kotatsu.settings.compose.setting
import org.koitharu.kotatsu.settings.utils.validation.DomainValidator

/** Whether Engawa acts on [key]. A switch for any other one would do nothing. */
internal fun isShownConfigKey(key: ConfigKey<*>): Boolean = when (key) {
	is ConfigKey.Domain,
	is ConfigKey.UserAgent,
	is ConfigKey.ShowSuspiciousContent,
	is ConfigKey.SplitByTranslations,
	is ConfigKey.PreferredImageServer -> true

	is ConfigKey.DisableUpdateChecking,
	is ConfigKey.InterceptCloudflare -> false
}

/** One setting that the parser of a source defines, stored in the preferences of that source. */
@Composable
internal fun ConfigKeyRow(key: ConfigKey<*>, prefs: SharedPreferences, corners: Corners) {
	val modifier = Modifier.setting(key.key)
	when (key) {
		is ConfigKey.Domain -> TextConfigRow(
			title = stringResource(R.string.domain),
			key = key.key,
			defaultValue = key.defaultValue,
			presets = key.presetValues.takeIf { it.size > 1 }?.filterNotNull().orEmpty(),
			prefs = prefs,
			corners = corners,
			modifier = modifier,
			keyboardType = KeyboardType.Uri,
			canReset = true,
			isValid = ::isValidSourceDomain,
			problem = R.string.invalid_domain_message,
		)

		is ConfigKey.UserAgent -> TextConfigRow(
			title = stringResource(R.string.user_agent),
			key = key.key,
			defaultValue = key.defaultValue,
			presets = listOf(
				UserAgents.FIREFOX_MOBILE,
				UserAgents.CHROME_MOBILE,
				UserAgents.FIREFOX_DESKTOP,
				UserAgents.CHROME_DESKTOP,
			),
			prefs = prefs,
			corners = corners,
			modifier = modifier,
			keyboardType = KeyboardType.Text,
			canReset = false,
			isValid = ::isValidUserAgent,
			problem = R.string.invalid_value_message,
		)

		is ConfigKey.ShowSuspiciousContent -> SourceSwitchRow(
			title = stringResource(R.string.show_suspicious_content),
			support = null,
			key = key.key,
			defaultValue = key.defaultValue,
			prefs = prefs,
			corners = corners,
		)

		is ConfigKey.SplitByTranslations -> SourceSwitchRow(
			title = stringResource(R.string.split_by_translations),
			support = stringResource(R.string.split_by_translations_summary),
			key = key.key,
			defaultValue = key.defaultValue,
			prefs = prefs,
			corners = corners,
		)

		is ConfigKey.PreferredImageServer -> {
			var selected by remember {
				mutableStateOf(prefs.getString(key.key, key.defaultValue.orEmpty()).orEmpty())
			}
			val automatic = stringResource(R.string.automatic)
			val names = key.presetValues.entries.associate { (value, name) -> value.orEmpty() to (name ?: automatic) }
			ChoiceRow(
				title = stringResource(R.string.image_server),
				items = names.keys.toList(),
				selected = selected,
				nameOf = { names[it] ?: automatic },
				corners = corners,
				onSelect = {
					selected = it
					prefs.edit { putString(key.key, it) }
				},
				modifier = modifier,
			)
		}

		is ConfigKey.DisableUpdateChecking,
		is ConfigKey.InterceptCloudflare -> Unit
	}
}

@Composable
internal fun SourceSwitchRow(
	title: String,
	support: String?,
	key: String,
	defaultValue: Boolean,
	prefs: SharedPreferences,
	corners: Corners,
) {
	var isChecked by remember { mutableStateOf(prefs.getBoolean(key, defaultValue)) }
	SwitchRow(
		title = title,
		isChecked = isChecked,
		corners = corners,
		onChange = {
			isChecked = it
			prefs.edit { putBoolean(key, it) }
		},
		modifier = Modifier.setting(key),
		support = support,
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextConfigRow(
	title: String,
	key: String,
	defaultValue: String,
	presets: List<String>,
	prefs: SharedPreferences,
	corners: Corners,
	modifier: Modifier,
	keyboardType: KeyboardType,
	canReset: Boolean,
	isValid: (String) -> Boolean,
	problem: Int,
) {
	var value by remember { mutableStateOf(prefs.getString(key, null).orEmpty()) }
	var isOpen by rememberSaveable { mutableStateOf(false) }
	val save = { text: String ->
		value = text
		isOpen = false
		prefs.edit { putString(key, text) }
	}
	ActionRow(
		title = title,
		corners = corners,
		onClick = { isOpen = true },
		modifier = modifier,
		support = value.ifEmpty { stringResource(R.string.default_s, defaultValue) },
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)
	if (!isOpen) {
		return
	}
	var text by rememberSaveable { mutableStateOf(value) }
	val isTextValid = isValid(text)
	AlertDialog(
		onDismissRequest = { isOpen = false },
		title = { Text(title) },
		text = {
			Column(
				modifier = Modifier.verticalScroll(rememberScrollState()),
				verticalArrangement = Arrangement.spacedBy(10.dp),
			) {
				TextField(
					value = text,
					onValueChange = { text = it },
					placeholder = { Text(defaultValue) },
					supportingText = problem.takeUnless { isTextValid }?.let { { Text(stringResource(it)) } },
					isError = !isTextValid,
					singleLine = true,
					keyboardOptions = KeyboardOptions(keyboardType = keyboardType, autoCorrectEnabled = false),
				)
				FlowRow(
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					verticalArrangement = Arrangement.spacedBy(6.dp),
				) {
					presets.forEach { preset ->
						ChoiceChip(title = preset, isSelected = preset == text, onClick = { text = preset })
					}
				}
			}
		},
		confirmButton = {
			TextButton(onClick = { save(text.trim()) }, enabled = isTextValid) { Text(stringResource(R.string.save)) }
		},
		dismissButton = {
			Row {
				if (canReset) {
					TextButton(onClick = { save("") }) { Text(stringResource(R.string.reset)) }
				}
				TextButton(onClick = { isOpen = false }) { Text(stringResource(android.R.string.cancel)) }
			}
		},
	)
}

/** Empty means the default of the source. */
internal fun isValidSourceDomain(text: String): Boolean =
	text.isBlank() || DomainValidator.isValidDomain(text.trim())

internal fun isValidUserAgent(text: String): Boolean =
	text.isBlank() || runCatching { Headers.Builder()[CommonHeaders.USER_AGENT] = text.trim() }.isSuccess
