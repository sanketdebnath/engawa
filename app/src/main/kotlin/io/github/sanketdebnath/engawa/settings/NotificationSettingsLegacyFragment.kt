package io.github.sanketdebnath.engawa.settings

import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.notificationSound
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DISABLED_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.utils.RingtonePickContract
import javax.inject.Inject

private const val SAMPLE_CHAPTERS = 3

private enum class SoundChoice(@StringRes val title: Int) {
	DEFAULT(R.string.system_default),
	SILENT(R.string.silent),
	CHOSEN(R.string.notification_sound_choose),
}

/** Only opens below Android 8. Later versions have a page of their own for this. */
@AndroidEntryPoint
class NotificationSettingsLegacyFragment : SettingsPageFragment(R.string.notifications) {

	@Inject
	lateinit var historyRepository: HistoryRepository

	private val ringtonePickContract = registerForActivityResult(
		RingtonePickContract(R.string.notification_sound),
	) { uri: Uri? ->
		settings.notificationSound = uri ?: return@registerForActivityResult
	}

	@Composable
	override fun ColumnScope.Page() {
		val isEnabled = settingOf(AppSettings.KEY_TRACKER_NOTIFICATIONS) { isTrackerNotificationsEnabled }
		val isVibrate = settingOf(AppSettings.KEY_NOTIFICATIONS_VIBRATE) { notificationVibrate }
		val isLight = settingOf(AppSettings.KEY_NOTIFICATIONS_LIGHT) { notificationLight }
		Sample()
		SoundChoices(isEnabled)
		SettingsGroup(null) {
			row { corners -> Toggle(R.string.notifications_enable, AppSettings.KEY_TRACKER_NOTIFICATIONS, isEnabled, corners) }
			row { corners ->
				Toggle(R.string.vibration, AppSettings.KEY_NOTIFICATIONS_VIBRATE, isVibrate, corners, isEnabled)
			}
			row { corners ->
				Toggle(
					title = R.string.light_indicator,
					key = AppSettings.KEY_NOTIFICATIONS_LIGHT,
					isChecked = isLight,
					corners = corners,
					isEnabled = isEnabled,
					support = stringResource(R.string.light_indicator_hint),
				)
			}
		}
		if (!isEnabled) {
			Text(
				text = stringResource(R.string.show_notification_new_chapters_off),
				modifier = Modifier.setting(AppSettings.KEY_NOTIFICATIONS_INFO),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}

	/** What a notification looks like, with the manga read last. */
	@Composable
	private fun Sample() {
		val manga by produceState<Manga?>(null) {
			value = historyRepository.getLastOrNull()?.takeUnless { it.isNsfw() }
		}
		Surface(
			modifier = Modifier.fillMaxWidth(),
			shape = RoundedCornerShape(30.dp),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		) {
			Row(
				modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
				horizontalArrangement = Arrangement.spacedBy(14.dp),
			) {
				Box(
					modifier = Modifier
						.size(40.dp)
						.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
					contentAlignment = Alignment.Center,
				) {
					Icon(painterResource(R.drawable.ic_read), contentDescription = null, Modifier.size(22.dp))
				}
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
					Text(
						text = stringResource(R.string.app_name),
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
					Text(
						text = manga?.title ?: stringResource(R.string.notification_sample_title),
						style = MaterialTheme.typography.titleSmall,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
					Text(
						text = pluralStringResource(R.plurals.new_chapters, SAMPLE_CHAPTERS, SAMPLE_CHAPTERS),
						style = MaterialTheme.typography.bodyMedium,
					)
				}
				manga?.let {
					Cover(
						manga = it,
						coverUrl = it.coverUrl,
						modifier = Modifier
							.size(48.dp, 66.dp)
							.clip(RoundedCornerShape(14.dp)),
					)
				}
			}
		}
	}

	@Composable
	private fun SoundChoices(isEnabled: Boolean) {
		val context = LocalContext.current
		val sound = settingOf(AppSettings.KEY_NOTIFICATIONS_SOUND) { notificationSound }
		val chosen = when (sound) {
			Settings.System.DEFAULT_NOTIFICATION_URI -> SoundChoice.DEFAULT
			Uri.EMPTY -> SoundChoice.SILENT
			else -> SoundChoice.CHOSEN
		}
		Column(
			modifier = Modifier
				.setting(AppSettings.KEY_NOTIFICATIONS_SOUND)
				.then(if (isEnabled) Modifier else Modifier.alpha(DISABLED_ALPHA).semantics { disabled() }),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			SectionTitle(stringResource(R.string.notification_sound))
			SegmentedRow(
				items = SoundChoice.entries,
				isSelected = { it == chosen },
				nameOf = { stringResource(it.title) },
				onClick = { if (isEnabled) onSoundClick(it) },
			)
			if (chosen == SoundChoice.CHOSEN) {
				val name = remember(sound) { RingtoneManager.getRingtone(context, sound)?.getTitle(context) }
				if (name != null) {
					Text(
						text = name,
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
			}
		}
	}

	private fun onSoundClick(choice: SoundChoice) = when (choice) {
		SoundChoice.DEFAULT -> settings.notificationSound = Settings.System.DEFAULT_NOTIFICATION_URI
		SoundChoice.SILENT -> settings.notificationSound = Uri.EMPTY
		SoundChoice.CHOSEN -> ringtonePickContract.launch(settings.notificationSound)
	}

	@Composable
	private fun Toggle(
		title: Int,
		key: String,
		isChecked: Boolean,
		corners: Corners,
		isEnabled: Boolean = true,
		support: String? = null,
	) = SwitchRow(
		title = stringResource(title),
		isChecked = isChecked,
		corners = corners,
		onChange = { prefs.edit { putBoolean(key, it) } },
		modifier = Modifier.setting(key),
		support = support,
		isEnabled = isEnabled,
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)
}
