package io.github.sanketdebnath.engawa.settings.override

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.ActionTile
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.model.MangaOverride
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.content_rating
import io.github.sanketdebnath.engawa.ui.resources.ic_book_page
import io.github.sanketdebnath.engawa.ui.resources.ic_images
import io.github.sanketdebnath.engawa.ui.resources.ic_revert
import io.github.sanketdebnath.engawa.ui.resources.name
import io.github.sanketdebnath.engawa.ui.resources.reset
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_from_file
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_from_page
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_hint
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_original_cover
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_rating_short
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_rating_source
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.Manga

private const val MAX_NAME_LENGTH = 120
private const val JOINED_MAX_FONT_SCALE = 1.3f

interface OverrideListener {

	fun onBack()

	fun onPickFile()

	fun onPickPage()

	fun onResetCover()

	/** @param rating null follows the source */
	fun onRatingChange(rating: ContentRating?)

	fun onSave(name: String)
}

/** The cover, the name and the rating that the reader gives a manga. Lays out nothing around them. */
@Composable
fun OverrideFields(
	manga: Manga,
	override: MangaOverride,
	name: String,
	isLoading: Boolean,
	errorMessage: String?,
	onNameChange: (String) -> Unit,
	listener: OverrideListener,
) {
	CoverChoices(override, listener)
	NameField(name, manga.title, !isLoading, onNameChange)
	RatingPart(override.contentRating, listener)
	Text(
		text = stringResource(Res.string.sheet_edit_hint),
		style = MaterialTheme.typography.bodyLarge,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
	if (errorMessage != null) {
		Text(
			text = errorMessage,
			modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.error,
		)
	}
}

@Composable
private fun CoverChoices(override: MangaOverride, listener: OverrideListener) {
	Row(
		modifier = Modifier.height(IntrinsicSize.Max),
		horizontalArrangement = Arrangement.spacedBy(6.dp),
	) {
		val tile = Modifier
			.weight(1f)
			.fillMaxHeight()
		ActionTile(
			title = stringResource(Res.string.sheet_edit_from_file),
			icon = painterResource(Res.drawable.ic_images),
			onClick = listener::onPickFile,
			modifier = tile,
		)
		ActionTile(
			title = stringResource(Res.string.sheet_edit_from_page),
			icon = painterResource(Res.drawable.ic_book_page),
			onClick = listener::onPickPage,
			modifier = tile,
		)
		if (!override.coverUrl.isNullOrEmpty()) {
			ActionTile(
				title = stringResource(Res.string.sheet_edit_original_cover),
				icon = painterResource(Res.drawable.ic_revert),
				onClick = listener::onResetCover,
				modifier = tile,
			)
		}
	}
}

@Composable
private fun NameField(name: String, originalName: String, isEnabled: Boolean, onNameChange: (String) -> Unit) {
	val colors = MaterialTheme.colorScheme
	Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
		Text(stringResource(Res.string.name), style = MaterialTheme.typography.labelLarge)
		TextField(
			value = name,
			onValueChange = { onNameChange(it.take(MAX_NAME_LENGTH)) },
			modifier = Modifier.fillMaxWidth(),
			enabled = isEnabled,
			placeholder = { Text(originalName) },
			trailingIcon = if (name.isNotEmpty()) {
				{ HeaderButton(Res.drawable.ic_revert, stringResource(Res.string.reset)) { onNameChange("") } }
			} else {
				null
			},
			keyboardOptions = KeyboardOptions(
				capitalization = KeyboardCapitalization.Sentences,
				imeAction = ImeAction.Done,
			),
			singleLine = true,
			shape = RoundedCornerShape(18.dp),
			colors = TextFieldDefaults.colors(
				focusedContainerColor = colors.surfaceContainerHigh,
				unfocusedContainerColor = colors.surfaceContainerHigh,
				disabledContainerColor = colors.surfaceContainerHigh,
				focusedIndicatorColor = Color.Transparent,
				unfocusedIndicatorColor = Color.Transparent,
				disabledIndicatorColor = Color.Transparent,
				cursorColor = colors.onSurface,
			),
		)
	}
}

@Composable
private fun RatingPart(rating: ContentRating?, listener: OverrideListener) {
	// Null follows the source
	val choices: List<ContentRating?> = listOf(null) + ContentRating.entries
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(stringResource(Res.string.content_rating))
		if (LocalDensity.current.fontScale <= JOINED_MAX_FONT_SCALE) {
			SegmentedRow(
				items = choices,
				isSelected = { it == rating },
				nameOf = { stringResource(it?.titleRes ?: Res.string.sheet_edit_rating_short) },
				onClick = listener::onRatingChange,
			)
		} else {
			FlowRow(
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				for (item in choices) {
					ChoiceChip(
						title = stringResource(item?.titleRes ?: Res.string.sheet_edit_rating_source),
						isSelected = item == rating,
						onClick = { listener.onRatingChange(item) },
					)
				}
			}
		}
	}
}
