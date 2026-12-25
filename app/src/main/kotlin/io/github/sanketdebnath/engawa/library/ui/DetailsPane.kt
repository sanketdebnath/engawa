package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga

interface PaneListener : PaneLinks {

	fun onAuthorClick(manga: Manga)

	fun onCoverClick(manga: Manga)
}

/**
 * The details beside a Deck or a grid on wide windows.
 *
 * @param onClose clears the selection of the grid, or null beside the Deck, which has its own read button
 */
@Composable
internal fun DetailsPane(
	item: MangaListModel?,
	back: DeckBack,
	progress: DeckProgress?,
	width: Int,
	onClose: (() -> Unit)?,
	onRetry: () -> Unit,
	listener: LibraryListener,
	paneListener: PaneListener,
) {
	Surface(
		modifier = Modifier
			.windowInsetsPadding(
				WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.End),
			)
			.padding(top = 20.dp, end = 20.dp, bottom = 20.dp)
			.width(width.dp)
			.fillMaxHeight(),
		shape = RoundedCornerShape(40.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		if (item == null) {
			OutlinedDeck(
				icon = R.drawable.ic_list,
				title = stringResource(R.string.deck_pane_empty),
				text = "",
				action = null,
				onAction = {},
				modifier = Modifier.padding(vertical = 24.dp),
			)
		} else {
			// Each manga starts at the top of its own chapters
			key(item.id) {
				Column(Modifier.fillMaxSize()) {
					PaneHeader(item, back, onClose, paneListener)
					if (onClose != null) {
						val itemProgress = progress?.takeIf { it.mangaId == item.id }
						PrimaryButton(
							title = stringResource(deckReadLabel(itemProgress)),
							onClick = { listener.onRead(item, itemProgress) },
							modifier = Modifier
								.fillMaxWidth()
								.padding(horizontal = 20.dp),
							icon = R.drawable.ic_play,
						)
					}
					Box(
						Modifier
							.weight(1f)
							.padding(horizontal = 10.dp),
					) {
						CardBack(item, back, onRetry, listener, paneListener)
					}
				}
			}
		}
	}
}

@Composable
private fun PaneHeader(item: MangaListModel, back: DeckBack, onClose: (() -> Unit)?, listener: PaneListener) {
	val ready = (back as? DeckBack.Ready)?.takeIf { it.mangaId == item.id }
	val manga = ready?.details?.toManga() ?: item.manga
	val coverLabel = stringResource(R.string.details_cover_of, item.title)
	Row(
		modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		verticalAlignment = Alignment.Top,
	) {
		Cover(
			item = item,
			modifier = Modifier
				.size(64.dp, 92.dp)
				.clip(RoundedCornerShape(16.dp))
				.clickable(role = Role.Button) { listener.onCoverClick(manga) }
				.semantics { contentDescription = coverLabel },
			showTitleOnError = false,
		)
		Column(Modifier.weight(1f)) {
			Text(
				text = item.title,
				modifier = Modifier.semantics { heading() },
				style = MaterialTheme.typography.headlineSmall,
				maxLines = 3,
				overflow = TextOverflow.Ellipsis,
			)
			manga.authors.firstOrNull()?.takeIf { it.isNotEmpty() }?.let {
				Text(
					text = it,
					modifier = Modifier
						.clickable(role = Role.Button) { listener.onAuthorClick(manga) }
						.padding(vertical = 8.dp),
					style = MaterialTheme.typography.labelLarge,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
			val tags = manga.genreNames.take(2).joinToString()
			val chapters = ready?.chapters?.size?.let { pluralStringResource(R.plurals.chapters, it, it) }
			Text(
				text = listOfNotNull(tags.ifEmpty { null }, chapters).joinToString(" · "),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
		if (onClose != null) {
			HeaderButton(R.drawable.ic_close, stringResource(R.string.close), onClick = onClose)
		}
	}
}
