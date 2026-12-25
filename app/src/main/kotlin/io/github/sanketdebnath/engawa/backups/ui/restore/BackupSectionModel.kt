package io.github.sanketdebnath.engawa.backups.ui.restore

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.backups.domain.BackupSection

data class BackupSectionModel(
	val section: BackupSection,
	val isChecked: Boolean,
	val isEnabled: Boolean,
	/** What the file holds of this section, or null when it is not a countable list. */
	val count: Int? = null,
) {

	@get:StringRes
	val titleResId: Int
		get() = when (section) {
			BackupSection.INDEX -> 0 // should not appear here
			BackupSection.HISTORY -> R.string.history
			BackupSection.CATEGORIES -> R.string.categories
			BackupSection.FAVOURITES -> R.string.favourites
			BackupSection.SETTINGS -> R.string.settings
			BackupSection.SETTINGS_READER_GRID -> R.string.reader_actions
			BackupSection.BOOKMARKS -> R.string.bookmarks
			BackupSection.SOURCES -> R.string.remote_sources
			BackupSection.SCROBBLING -> R.string.tracking
			BackupSection.STATS -> R.string.statistics
			BackupSection.SAVED_FILTERS -> R.string.saved_filters
		}

	@get:DrawableRes
	val iconResId: Int
		get() = when (section) {
			BackupSection.INDEX -> 0 // should not appear here
			BackupSection.HISTORY -> R.drawable.ic_history
			BackupSection.CATEGORIES -> R.drawable.ic_folder_file
			BackupSection.FAVOURITES -> R.drawable.ic_heart_outline
			BackupSection.SETTINGS -> R.drawable.ic_settings
			BackupSection.SETTINGS_READER_GRID -> R.drawable.ic_tap
			BackupSection.BOOKMARKS -> R.drawable.ic_bookmark
			BackupSection.SOURCES -> R.drawable.ic_manga_source
			BackupSection.SCROBBLING -> R.drawable.ic_sync
			BackupSection.STATS -> R.drawable.ic_grid
			BackupSection.SAVED_FILTERS -> R.drawable.ic_filter_menu
		}
}
