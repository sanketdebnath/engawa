package org.koitharu.kotatsu.settings.userdata

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.prefs.observeAsFlow
import org.koitharu.kotatsu.core.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class BackupsSettingsViewModel @Inject constructor(
	private val settings: AppSettings,
) : BaseViewModel() {

	/** Days between automatic backups, or 0 when they are off. */
	@OptIn(ExperimentalCoroutinesApi::class)
	val periodicalBackupFrequency: Flow<Float> = settings.observeAsFlow(
		key = AppSettings.KEY_BACKUP_PERIODICAL_ENABLED,
		valueProducer = { isPeriodicalBackupEnabled },
	).flatMapLatest { isEnabled ->
		if (isEnabled) {
			settings.observeAsFlow(
				key = AppSettings.KEY_BACKUP_PERIODICAL_FREQUENCY,
				valueProducer = { periodicalBackupFrequency },
			)
		} else {
			flowOf(0f)
		}
	}
}

/** Compares numbers, because the stored "7" reads back as 7.0. */
internal fun backupFrequencyIndex(values: Array<String>, days: Float): Int = values.indexOfFirst {
	it.toFloatOrNull() == days
}
