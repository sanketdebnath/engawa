package io.github.sanketdebnath.engawa.settings.sources

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.network.CommonHeaders
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.parsers.config.ConfigKey
import org.koitharu.kotatsu.parsers.network.UserAgents
import io.github.sanketdebnath.engawa.settings.compose.ChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.DialogTextField
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.utils.validation.DomainValidator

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

/** Whether [key] changes what the source lists. All others are about reaching its website. */
internal fun isContentKey(key: ConfigKey<*>): Boolean =
	key is ConfigKey.ShowSuspiciousContent || key is ConfigKey.SplitByTranslations

/** One setting that the parser of a source defines, stored in the preferences of that source. */
@Composable
internal fun ConfigKeyRow(key: ConfigKey<*>, prefs: SharedPreferences, corners: Corners) {
	val modifier = Modifier.setting(key.key)
	when (key) {
		is ConfigKey.Domain -> TextConfigRow(
			title = stringResource(R.string.domain),
			key = key.key,
			defaultValue = key.defaultValue,
			presets = key.presetValues.takeIf { it.size > 1 }?.filterNotNull().orEmpty().associateWith { it },
			placeholder = key.defaultValue,
			prefs = prefs,
			corners = corners,
			modifier = modifier,
			keyboardType = KeyboardType.Uri,
			isValid = ::isValidSourceDomain,
			problem = R.string.invalid_domain_message,
		)

		is ConfigKey.UserAgent -> TextConfigRow(
			title = stringResource(R.string.user_agent),
			key = key.key,
			defaultValue = key.defaultValue,
			presets = mapOf(
				"" to stringResource(R.string.automatic),
				UserAgents.FIREFOX_MOBILE to stringResource(R.string.source_browser_firefox_phone),
				UserAgents.CHROME_MOBILE to stringResource(R.string.source_browser_chrome_phone),
				UserAgents.FIREFOX_DESKTOP to stringResource(R.string.source_browser_firefox_computer),
				UserAgents.CHROME_DESKTOP to stringResource(R.string.source_browser_chrome_computer),
			),
			placeholder = stringResource(R.string.source_browser_own),
			prefs = prefs,
			corners = corners,
			modifier = modifier,
			keyboardType = KeyboardType.Text,
			isValid = ::isValidUserAgent,
			problem = R.string.invalid_value_message,
			hint = stringResource(R.string.source_browser_hint),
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
	isInverted: Boolean = false,
) {
	var isSet by remember { mutableStateOf(prefs.getBoolean(key, defaultValue)) }
	SwitchRow(
		title = title,
		isChecked = isSet != isInverted,
		corners = corners,
		onChange = {
			isSet = it != isInverted
			prefs.edit { putBoolean(key, isSet) }
		},
		modifier = Modifier.setting(key),
		support = support,
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)
}

/** [presets] are the names of values. An empty value stands for the default of the source. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextConfigRow(
	title: String,
	key: String,
	defaultValue: String,
	presets: Map<String, String>,
	placeholder: String,
	prefs: SharedPreferences,
	corners: Corners,
	modifier: Modifier,
	keyboardType: KeyboardType,
	isValid: (String) -> Boolean,
	problem: Int,
	hint: String? = null,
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
		support = presets[value] ?: value.ifEmpty { stringResource(R.string.default_s, defaultValue) },
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)
	if (!isOpen) {
		return
	}
	var text by rememberSaveable { mutableStateOf(value) }
	val isTextValid = isValid(text)
	EngawaDialog(
		title = title,
		onDismiss = { isOpen = false },
		buttons = {
			if (value.isNotEmpty() && "" !in presets) {
				DialogButton(stringResource(R.string.reset), onClick = { save("") })
			}
			DialogButton(stringResource(android.R.string.cancel), onClick = { isOpen = false })
			DialogButton(
				title = stringResource(R.string.save),
				onClick = { save(text.trim()) },
				isPrimary = true,
				isEnabled = isTextValid,
			)
		},
	) {
		Column(
			modifier = Modifier.verticalScroll(rememberScrollState()),
			verticalArrangement = Arrangement.spacedBy(16.dp),
		) {
			hint?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
			if (presets.isNotEmpty()) {
				FlowRow(
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					verticalArrangement = Arrangement.spacedBy(6.dp),
				) {
					presets.forEach { (preset, name) ->
						ChoiceChip(title = name, isSelected = preset == text, onClick = { text = preset })
					}
				}
			}
			DialogTextField(
				value = text,
				onValueChange = { text = it },
				placeholder = placeholder,
				problem = problem.takeUnless { isTextValid }?.let { stringResource(it) },
				keyboardOptions = KeyboardOptions(keyboardType = keyboardType, autoCorrectEnabled = false),
			)
		}
	}
}

/** Empty means the default of the source. */
internal fun isValidSourceDomain(text: String): Boolean =
	text.isBlank() || DomainValidator.isValidDomain(text.trim())

internal fun isValidUserAgent(text: String): Boolean =
	text.isBlank() || runCatching { Headers.Builder()[CommonHeaders.USER_AGENT] = text.trim() }.isSuccess
