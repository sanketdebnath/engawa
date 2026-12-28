package io.github.sanketdebnath.engawa.alternatives.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.core.ui.compose.MaxActionsWidth
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.ui.resources.ic_retry
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.move_comes_along
import io.github.sanketdebnath.engawa.ui.resources.move_looking
import io.github.sanketdebnath.engawa.ui.resources.move_moving
import io.github.sanketdebnath.engawa.ui.resources.move_nothing_hint
import io.github.sanketdebnath.engawa.ui.resources.move_search_more
import io.github.sanketdebnath.engawa.ui.resources.move_searched
import io.github.sanketdebnath.engawa.ui.resources.nothing_found
import io.github.sanketdebnath.engawa.ui.resources.try_again
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.ui.resources.Res as R

interface AlternativesListener {

	fun onOpenDetails(manga: Manga)

	/** Shows everything the source of [manga] finds under the title that is being moved. */
	fun onSearchInSource(manga: Manga)

	fun onMove(target: Manga)

	fun onSearchMore()

	fun onRetry()
}

/** The other sources that have [manga]. Asks before it is moved to one of them. */
@Composable
fun AlternativesList(
	manga: Manga,
	state: AlternativesState,
	columns: GridCells,
	padding: PaddingValues,
	listener: AlternativesListener,
) {
	var targetId by rememberSaveable { mutableStateOf<Long?>(null) }
	if (state.isMoving) {
		Moving()
	} else {
		LazyVerticalGrid(
			columns = columns,
			modifier = Modifier.fillMaxSize(),
			contentPadding = padding,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
			verticalArrangement = Arrangement.spacedBy(22.dp),
		) {
			item(key = "manga", span = { GridItemSpan(maxLineSpan) }) {
				MovedManga(manga, state.current?.mangaModel?.title ?: manga.title, state.current?.mangaModel?.coverUrl)
			}
			state.current?.let { current ->
				item(key = "current") { CurrentSource(current, state.longest(), state.place) }
			}
			items(state.results, key = { it.manga.id }, contentType = { "result" }) { item ->
				AlternativeCard(
					item = item,
					longest = state.longest(),
					readChapters = state.current?.readChapters() ?: 0f,
					place = state.place,
					movedTitle = state.current?.mangaModel?.title ?: manga.title,
					listener = listener,
					onMoveClick = { targetId = item.manga.id },
				)
			}
			footer(state, listener)
		}
	}
	val target = state.results.find { it.manga.id == targetId }
	if (target != null && !state.isMoving) {
		MoveDialog(
			manga = manga,
			target = target,
			place = state.place,
			onConfirm = {
				targetId = null
				listener.onMove(target.manga)
			},
			onDismiss = { targetId = null },
		)
	}
}

private fun AlternativesState.longest(): Int =
	maxOf(current?.chaptersCount ?: 0, results.maxOfOrNull { it.chaptersCount } ?: 0)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyGridScope.footer(state: AlternativesState, listener: AlternativesListener) {
	if (state.isLoading) {
		item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.padding(vertical = 24.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(12.dp),
			) {
				val progress = state.progress
				if (progress == null) {
					LoadingMark()
				} else {
					LinearWavyProgressIndicator(
						progress = { progress.searched.toFloat() / progress.total },
						modifier = Modifier
							.widthIn(max = MaxActionsWidth)
							.fillMaxWidth(),
					)
				}
				Text(
					text = stringResource(R.string.move_looking),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
				if (progress != null) {
					Text(
						text = stringResource(R.string.move_searched, progress.searched, progress.total),
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
			}
		}
		return
	}
	if (state.results.isEmpty()) {
		item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.padding(vertical = 24.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				Text(stringResource(R.string.nothing_found), style = MaterialTheme.typography.headlineSmall)
				Text(
					text = stringResource(R.string.move_nothing_hint),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					textAlign = TextAlign.Center,
				)
			}
		}
		item(key = "retry", span = { GridItemSpan(maxLineSpan) }) {
			LineButton(stringResource(R.string.try_again), R.drawable.ic_retry, listener::onRetry)
		}
	}
	if (state.canSearchMore) {
		item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
			LineButton(stringResource(R.string.move_search_more), R.drawable.ic_search, listener::onSearchMore)
		}
	}
}

@Composable
private fun LineButton(title: String, icon: DrawableResource, onClick: () -> Unit) {
	Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
		TonalButton(
			title = title,
			onClick = onClick,
			modifier = Modifier
				.widthIn(max = MaxActionsWidth)
				.fillMaxWidth(),
			icon = painterResource(icon),
		)
	}
}

@Composable
private fun Moving() {
	Column(
		modifier = Modifier.fillMaxSize(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
	) {
		LoadingMark()
		Text(stringResource(R.string.move_moving), style = MaterialTheme.typography.titleMedium)
	}
}

@Composable
private fun MovedManga(manga: Manga, title: String, coverUrl: String?) {
	Row(
		horizontalArrangement = Arrangement.spacedBy(18.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Cover(
			manga = manga,
			coverUrl = coverUrl ?: manga.coverUrl,
			modifier = Modifier
				.size(104.dp, 149.dp)
				.clip(RoundedCornerShape(26.dp)),
		)
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
			Text(
				text = title,
				style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 28.sp),
				maxLines = 4,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				text = stringResource(R.string.move_comes_along),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}
