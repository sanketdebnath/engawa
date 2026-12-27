package io.github.sanketdebnath.engawa.main.ui.welcome

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayName
import io.github.sanketdebnath.engawa.filter.ui.model.FilterProperty
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ContentType
import java.util.Locale

/** The device languages come first, so most readers never need the rest. */
private const val FIRST_LANGUAGES = 8

@Composable
fun WelcomeContent(
	isFullWindow: Boolean,
	locales: FilterProperty<Locale>,
	types: FilterProperty<ContentType>,
	onLocaleClick: (Locale) -> Unit,
	onTypeClick: (ContentType) -> Unit,
	onRestoreClick: () -> Unit,
	onSyncClick: () -> Unit,
	onFoldersClick: () -> Unit,
	onStartClick: () -> Unit,
) {
	WelcomeFrame(
		isFullWindow = isFullWindow,
		footer = {
			PrimaryButton(stringResource(R.string.deck_start_reading), onStartClick, Modifier.fillMaxWidth())
		},
	) {
		// Larger than the title of an ordinary sheet, because it greets the reader
		Text(
			text = stringResource(R.string.welcome_engawa),
			modifier = Modifier.semantics { heading() },
			style = MaterialTheme.typography.headlineSmall.copy(fontSize = 34.sp, lineHeight = 38.sp),
		)
		Text(stringResource(R.string.welcome_languages_hint), style = MaterialTheme.typography.bodyLarge)
		val context = LocalContext.current
		var isEveryLanguageShown by rememberSaveable { mutableStateOf(false) }
		val shownLocales = if (isEveryLanguageShown) {
			locales.availableItems
		} else {
			locales.availableItems.filterIndexed { index, locale ->
				index < FIRST_LANGUAGES || locale in locales.selectedItems
			}
		}
		Choices(
			title = stringResource(R.string.languages),
			property = locales,
			items = shownLocales,
			nameOf = { it.getDisplayName(context) },
			onClick = onLocaleClick,
			onShowAll = if (shownLocales.size < locales.availableItems.size) {
				{ isEveryLanguageShown = true }
			} else {
				null
			},
		)
		Choices(
			title = stringResource(R.string.type),
			property = types,
			items = types.availableItems,
			nameOf = { stringResource(it.titleRes) },
			onClick = onTypeClick,
			onShowAll = null,
		)
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			WayIn(stringResource(R.string.restore_backup), R.drawable.ic_backup_restore, 0, onRestoreClick)
			WayIn(stringResource(R.string.sync_auth), R.drawable.ic_sync, 1, onSyncClick)
			WayIn(stringResource(R.string.welcome_folders), R.drawable.ic_folder_file, 2, onFoldersClick)
		}
	}
}

@Composable
private fun <T> Choices(
	title: String,
	property: FilterProperty<T>,
	items: List<T>,
	nameOf: @Composable (T) -> String,
	onClick: (T) -> Unit,
	onShowAll: (() -> Unit)?,
) {
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(title)
		// The defaults are still being worked out, and would replace a choice made now
		if (property.isLoading) {
			LoadingMark(
				Modifier
					.fillMaxWidth()
					.height(48.dp),
			)
			return@Column
		}
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			for (item in items) {
				val isSelected = item in property.selectedItems
				ChoiceChip(
					title = nameOf(item),
					isSelected = isSelected,
					onClick = { onClick(item) },
					icon = if (isSelected) R.drawable.ic_check else 0,
				)
			}
			if (onShowAll != null) {
				ChoiceChip(
					title = stringResource(R.string.welcome_all_languages),
					isSelected = false,
					onClick = onShowAll,
					icon = R.drawable.ic_expand_more,
				)
			}
		}
	}
}

/** A way to bring in manga from somewhere else. */
@Composable
private fun WayIn(title: String, @DrawableRes icon: Int, index: Int, onClick: () -> Unit) {
	ActionRow(
		title = title,
		corners = Corners.column(index, 3, 26.dp),
		onClick = onClick,
		leading = {
			Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
		},
		trailing = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
	)
}
