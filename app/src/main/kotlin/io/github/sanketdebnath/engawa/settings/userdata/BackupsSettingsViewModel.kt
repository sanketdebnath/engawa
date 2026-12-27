package io.github.sanketdebnath.engawa.settings.userdata

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runInterruptible
import io.github.sanketdebnath.engawa.backups.domain.ExternalBackupStorage
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.prefs.periodicalBackupDirectory
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import java.util.Date
import javax.inject.Inject

/** A backup the app can read, with its size in bytes, or 0 when that is unknown. */
class BackupEntry(
	val uri: Uri,
	val date: Date,
	val size: Long,
)

@HiltViewModel
class BackupsSettingsViewModel @Inject constructor(
	private val settings: AppSettings,
	private val backupStorage: ExternalBackupStorage,
	@ApplicationContext private val context: Context,
) : BaseViewModel() {

	/** Newest first, and null until the folder has been read. Only reads, never changes a file. */
	val backups = MutableStateFlow<List<BackupEntry>?>(null)

	fun refreshBackups() {
		launchJob(Dispatchers.Default) {
			val files = if (settings.periodicalBackupDirectory == null) {
				emptyList()
			} else {
				backupStorage.listOrNull().orEmpty()
			}
			backups.value = runInterruptible(Dispatchers.IO) {
				files.map { file ->
					val size = DocumentFile.fromSingleUri(context, file.uri)?.length() ?: 0L
					BackupEntry(file.uri, file.dateTime, size)
				}
			}
		}
	}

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
