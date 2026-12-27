package io.github.sanketdebnath.engawa.backups.ui.periodical

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.view.View
import androidx.activity.result.ActivityResultCallback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.os.OpenDocumentTreeHelper
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.periodicalBackupDirectory
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DISABLED_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.tryLaunch
import io.github.sanketdebnath.engawa.settings.compose.ChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.SliderSettingRow
import io.github.sanketdebnath.engawa.settings.compose.TextRow
import io.github.sanketdebnath.engawa.settings.compose.setting
import java.util.Date
import javax.inject.Inject
import kotlin.math.roundToInt

@AndroidEntryPoint
class PeriodicalBackupSettingsFragment : SettingsPageFragment(R.string.backup_by_itself),
	ActivityResultCallback<Uri?> {

	@Inject
	lateinit var telegramBackupUploader: TelegramBackupUploader

	private val viewModel by viewModels<PeriodicalBackupSettingsViewModel>()

	private val outputSelectCall = OpenDocumentTreeHelper(this, this)

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(snackbarHost, this))
	}

	@Composable
	override fun ColumnScope.Page() {
		val isEnabled = settingOf(AppSettings.KEY_BACKUP_PERIODICAL_ENABLED) { isPeriodicalBackupEnabled }
		SettingsGroup(null) {
			row { corners ->
				Toggle(
					key = AppSettings.KEY_BACKUP_PERIODICAL_ENABLED,
					title = stringResource(R.string.backup_by_itself),
					isChecked = isEnabled,
					corners = corners,
				)
			}
		}
		ScheduleGroup(isEnabled)
		if (viewModel.isTelegramAvailable) {
			TelegramGroup(isEnabled)
		}
	}

	@Composable
	private fun ScheduleGroup(isEnabled: Boolean) {
		val preferences = prefs
		val frequency = settingOf(AppSettings.KEY_BACKUP_PERIODICAL_FREQUENCY) {
			preferences.getString(AppSettings.KEY_BACKUP_PERIODICAL_FREQUENCY, null) ?: DEFAULT_FREQUENCY
		}
		val isTrim = settingOf(AppSettings.KEY_BACKUP_PERIODICAL_TRIM) {
			preferences.getBoolean(AppSettings.KEY_BACKUP_PERIODICAL_TRIM, true)
		}
		val count = settingOf(AppSettings.KEY_BACKUP_PERIODICAL_COUNT) {
			preferences.getInt(AppSettings.KEY_BACKUP_PERIODICAL_COUNT, DEFAULT_COUNT)
		}
		val directory by viewModel.backupsDirectory.collectAsStateWithLifecycle()
		val lastBackup by viewModel.lastBackupDate.collectAsStateWithLifecycle()
		val frequencyNames = stringArrayResource(R.array.backup_frequency)
		val frequencies = stringArrayResource(R.array.values_backup_frequency).toList()
		val hasFolder = settingOf(AppSettings.KEY_BACKUP_PERIODICAL_OUTPUT) { periodicalBackupDirectory != null }
		SettingsGroup(null) {
			row { corners ->
				val title = stringResource(R.string.backup_how_often)
				val modifier = Modifier.setting(AppSettings.KEY_BACKUP_PERIODICAL_FREQUENCY)
				val nameOf = { value: String -> frequencyNames.getOrElse(frequencies.indexOf(value)) { value } }
				if (isEnabled) {
					ChoiceRow(
						title = title,
						items = frequencies,
						selected = frequency,
						nameOf = { nameOf(it) },
						corners = corners,
						onSelect = { putString(AppSettings.KEY_BACKUP_PERIODICAL_FREQUENCY, it) },
						modifier = modifier,
					)
				} else {
					Item(title, nameOf(frequency), corners, isEnabled = false, onClick = {}, modifier = modifier)
				}
			}
		}
		SettingsGroup(null) {
			row { corners ->
				val path = directory
				Item(
					title = stringResource(R.string.backup_save_in),
					// The model names the app's own folder here, but nothing is written until one is chosen
					support = if (!hasFolder) {
						stringResource(R.string.backup_no_folder)
					} else {
						path ?: stringResource(R.string.invalid_value_message)
					},
					corners = corners,
					isEnabled = isEnabled,
					onClick = { showNotSupportedUnless(outputSelectCall.tryLaunch(null)) },
					modifier = Modifier.setting(AppSettings.KEY_BACKUP_PERIODICAL_OUTPUT),
					icon = if (!hasFolder || path == null) R.drawable.ic_alert_outline else 0,
				)
			}
			row { corners ->
				Toggle(
					key = AppSettings.KEY_BACKUP_PERIODICAL_TRIM,
					title = stringResource(R.string.delete_old_backups),
					isChecked = isTrim,
					corners = corners,
					support = stringResource(R.string.delete_old_backups_summary),
					isEnabled = isEnabled,
				)
			}
			row { corners -> CountRow(count, isEnabled && isTrim, corners) }
			val date = lastBackup
			if (date != null) {
				row { corners -> LastBackupRow(date, isEnabled, corners) }
			}
		}
	}

	@Composable
	private fun CountRow(count: Int, isEnabled: Boolean, corners: Corners) {
		val title = stringResource(R.string.backup_keep_this_many)
		val modifier = Modifier.setting(AppSettings.KEY_BACKUP_PERIODICAL_COUNT)
		if (!isEnabled) {
			Item(title, count.toString(), corners, isEnabled = false, onClick = {}, modifier = modifier)
			return
		}
		SliderSettingRow(
			title = title,
			value = count.toFloat(),
			range = 1f..MAX_COUNT.toFloat(),
			valueText = { it.roundToInt().toString() },
			corners = corners,
			onSave = {
				prefs.edit().putInt(AppSettings.KEY_BACKUP_PERIODICAL_COUNT, it.roundToInt()).apply()
			},
			modifier = modifier,
			steps = MAX_COUNT - 2,
		)
	}

	@Composable
	private fun LastBackupRow(date: Date, isEnabled: Boolean, corners: Corners) {
		Row(
			modifier = Modifier
				.alpha(if (isEnabled) 1f else DISABLED_ALPHA)
				.setting(AppSettings.KEY_BACKUP_PERIODICAL_LAST)
				.padding(horizontal = 16.dp, vertical = 11.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Icon(painterResource(R.drawable.ic_info_outline), contentDescription = null)
			Text(
				text = stringResource(
					R.string.last_successful_backup,
					DateUtils.getRelativeTimeSpanString(date.time).toString(),
				),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}

	@Composable
	private fun TelegramGroup(isEnabled: Boolean) {
		val isSendEnabled = settingOf(AppSettings.KEY_BACKUP_TG_ENABLED) { isBackupTelegramUploadEnabled }
		val chatId = settingOf(AppSettings.KEY_BACKUP_TG_CHAT) { backupTelegramChatId.orEmpty() }
		val isChecking by viewModel.isTelegramCheckLoading.collectAsStateWithLifecycle()
		val isUsable = isEnabled && isSendEnabled
		SettingsGroup(
			title = stringResource(R.string.telegram_integration),
			modifier = Modifier.setting(AppSettings.KEY_BACKUP_TG),
		) {
			row { corners ->
				Toggle(
					key = AppSettings.KEY_BACKUP_TG_ENABLED,
					title = stringResource(R.string.backup_send_telegram),
					isChecked = isSendEnabled,
					corners = corners,
					isEnabled = isEnabled,
				)
			}
			row { corners ->
				val title = stringResource(R.string.telegram_chat_id)
				val support = chatId.ifEmpty { stringResource(R.string.telegram_chat_id_summary) }
				val modifier = Modifier.setting(AppSettings.KEY_BACKUP_TG_CHAT)
				if (isUsable) {
					TextRow(
						title = title,
						value = chatId,
						corners = corners,
						onSave = { putString(AppSettings.KEY_BACKUP_TG_CHAT, it) },
						modifier = modifier,
						support = support,
					)
				} else {
					Item(title, support, corners, isEnabled = false, onClick = {}, modifier = modifier)
				}
			}
			row { corners ->
				Item(
					title = stringResource(R.string.backup_open_bot),
					support = stringResource(R.string.open_telegram_bot_summary),
					corners = corners,
					isEnabled = isUsable,
					onClick = { showNotSupportedUnless(telegramBackupUploader.openBotInApp(router)) },
					modifier = Modifier.setting(AppSettings.KEY_BACKUP_TG_OPEN),
				)
			}
			row { corners ->
				Item(
					title = stringResource(R.string.test_connection),
					support = null,
					corners = corners,
					isEnabled = isUsable && !isChecking,
					onClick = viewModel::checkTelegram,
					modifier = Modifier.setting(AppSettings.KEY_BACKUP_TG_TEST),
				)
			}
		}
	}

	@Composable
	private fun Toggle(
		key: String,
		title: String,
		isChecked: Boolean,
		corners: Corners,
		support: String? = null,
		isEnabled: Boolean = true,
	) {
		SwitchRow(
			title = title,
			isChecked = isChecked,
			corners = corners,
			onChange = { prefs.edit().putBoolean(key, it).apply() },
			modifier = Modifier.setting(key),
			support = support,
			isEnabled = isEnabled,
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		)
	}

	@Composable
	private fun Item(
		title: String,
		support: String?,
		corners: Corners,
		isEnabled: Boolean,
		onClick: () -> Unit,
		modifier: Modifier,
		icon: Int = 0,
	) {
		ActionRow(
			title = title,
			corners = corners,
			onClick = { if (isEnabled) onClick() },
			modifier = if (isEnabled) {
				modifier
			} else {
				modifier
					.alpha(DISABLED_ALPHA)
					.semantics { disabled() }
			},
			support = support,
			color = MaterialTheme.colorScheme.surfaceContainerLow,
			leading = if (icon != 0) {
				{ Icon(painterResource(icon), contentDescription = null) }
			} else {
				null
			},
		)
	}

	override fun onActivityResult(result: Uri?) {
		if (result != null) {
			val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
			context?.contentResolver?.takePersistableUriPermission(result, takeFlags)
			settings.periodicalBackupDirectory = result
			viewModel.updateSummaryData()
		}
	}

	private fun putString(key: String, value: String) {
		prefs.edit().putString(key, value).apply()
	}

	private fun showNotSupportedUnless(isDone: Boolean) {
		if (!isDone) {
			Snackbar.make(snackbarHost, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	private companion object {

		const val DEFAULT_FREQUENCY = "7"
		const val DEFAULT_COUNT = 10
		const val MAX_COUNT = 32
	}
}
