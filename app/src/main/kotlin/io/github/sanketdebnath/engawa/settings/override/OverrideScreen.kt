package io.github.sanketdebnath.engawa.settings.override

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.ActionTile
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.core.ui.model.MangaOverride
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_rating_short
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_rating_source
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.ifNullOrEmpty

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

/** @param data null until the changes made before are loaded */
@Composable
fun OverrideScreen(
	data: Pair<Manga, MangaOverride>?,
	name: String,
	isLoading: Boolean,
	errorMessage: String?,
	onNameChange: (String) -> Unit,
	listener: OverrideListener,
) {
	val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)
	val isWide = LocalConfiguration.current.let { hasRoomForPane(it.screenWidthDp, it.screenHeightDp) }
	val saveButton: @Composable (Modifier) -> Unit = { modifier ->
		PrimaryButton(
			title = stringResource(R.string.save),
			onClick = { listener.onSave(name) },
			modifier = modifier,
			isEnabled = data != null && !isLoading,
		)
	}
	Box(Modifier.fillMaxSize()) {
		Surface(
			modifier = Modifier
				.fillMaxSize()
				.glassSource(),
			color = MaterialTheme.colorScheme.surface,
		) {
			Column(
				modifier = Modifier
					.verticalScroll(rememberScrollState())
					.windowInsetsPadding(insets)
					// Room for the floating button
					.padding(bottom = if (isWide) 16.dp else 104.dp),
				horizontalAlignment = if (isWide) Alignment.Start else Alignment.CenterHorizontally,
			) {
				Row(
					modifier = Modifier
						.fillMaxWidth()
						.padding(8.dp),
					horizontalArrangement = Arrangement.spacedBy(4.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = listener::onBack)
					Text(
						text = stringResource(R.string.sheet_edit_title),
						modifier = Modifier.semantics { heading() },
						style = MaterialTheme.typography.titleLarge,
					)
				}
				if (data == null) {
					LoadingMark(
						Modifier
							.fillMaxWidth()
							.height(295.dp),
					)
				} else {
					// The cover stands beside the fields instead of above them
					EditFrame(isWide, cover = { CoverPicture(data.first, data.second, name) }) {
						CoverChoices(data.second, listener)
						NameField(name, data.first.title, !isLoading, onNameChange)
						RatingPart(data.second.contentRating, listener)
						Text(
							text = stringResource(R.string.sheet_edit_hint),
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
						if (isWide) {
							saveButton(Modifier.fillMaxWidth())
						}
					}
				}
			}
		}
		if (!isWide) {
			GlassSurface(
				shape = RoundedCornerShape(40.dp),
				modifier = Modifier
					.align(Alignment.BottomCenter)
					.windowInsetsPadding(insets)
					.padding(12.dp)
					.widthIn(max = 480.dp),
			) {
				saveButton(
					Modifier
						.padding(8.dp)
						.fillMaxWidth(),
				)
			}
		}
	}
}

@Composable
private fun EditFrame(isWide: Boolean, cover: @Composable () -> Unit, fields: @Composable ColumnScope.() -> Unit) {
	if (isWide) {
		Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
			Box(Modifier.width(300.dp)) { cover() }
			Column(
				modifier = Modifier
					.weight(1f, fill = false)
					.widthIn(max = 480.dp),
				verticalArrangement = Arrangement.spacedBy(22.dp),
				content = fields,
			)
		}
	} else {
		Column(
			modifier = Modifier
				.widthIn(max = 560.dp)
				.padding(horizontal = 16.dp),
			verticalArrangement = Arrangement.spacedBy(22.dp),
		) {
			Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { cover() }
			fields()
		}
	}
}

@Composable
private fun CoverPicture(manga: Manga, override: MangaOverride, name: String) {
	Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
		Cover(
			manga = manga,
			coverUrl = override.coverUrl.ifNullOrEmpty { manga.coverUrl },
			modifier = Modifier
				.size(206.dp, 295.dp)
				.clip(RoundedCornerShape(38.dp)),
		)
		Text(
			text = name.ifBlank { manga.title },
			style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 28.sp),
			textAlign = TextAlign.Center,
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
		ActionTile(stringResource(R.string.sheet_edit_from_file), R.drawable.ic_images, listener::onPickFile, tile)
		ActionTile(
			title = stringResource(R.string.sheet_edit_from_page),
			icon = R.drawable.ic_book_page,
			onClick = listener::onPickPage,
			modifier = tile,
		)
		if (!override.coverUrl.isNullOrEmpty()) {
			ActionTile(
				title = stringResource(R.string.sheet_edit_original_cover),
				icon = R.drawable.ic_revert,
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
		Text(stringResource(R.string.name), style = MaterialTheme.typography.labelLarge)
		TextField(
			value = name,
			onValueChange = { onNameChange(it.take(MAX_NAME_LENGTH)) },
			modifier = Modifier.fillMaxWidth(),
			enabled = isEnabled,
			placeholder = { Text(originalName) },
			trailingIcon = if (name.isNotEmpty()) {
				{ HeaderButton(R.drawable.ic_revert, stringResource(R.string.reset)) { onNameChange("") } }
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
		SectionTitle(stringResource(R.string.content_rating))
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
