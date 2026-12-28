package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.ViewModelStore
import io.github.sanketdebnath.engawa.core.prefs.ListMode
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.SourceList
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.back
import io.github.sanketdebnath.engawa.desktop.resources.change_order
import io.github.sanketdebnath.engawa.desktop.resources.loading
import io.github.sanketdebnath.engawa.desktop.resources.more_failed
import io.github.sanketdebnath.engawa.desktop.resources.nothing_found
import io.github.sanketdebnath.engawa.desktop.resources.nothing_here
import io.github.sanketdebnath.engawa.desktop.resources.open_website
import io.github.sanketdebnath.engawa.desktop.resources.order_added
import io.github.sanketdebnath.engawa.desktop.resources.order_name
import io.github.sanketdebnath.engawa.desktop.resources.order_name_reverse
import io.github.sanketdebnath.engawa.desktop.resources.order_newest
import io.github.sanketdebnath.engawa.desktop.resources.order_oldest
import io.github.sanketdebnath.engawa.desktop.resources.order_popular
import io.github.sanketdebnath.engawa.desktop.resources.order_popular_hour
import io.github.sanketdebnath.engawa.desktop.resources.order_popular_month
import io.github.sanketdebnath.engawa.desktop.resources.order_popular_today
import io.github.sanketdebnath.engawa.desktop.resources.order_popular_week
import io.github.sanketdebnath.engawa.desktop.resources.order_popular_year
import io.github.sanketdebnath.engawa.desktop.resources.order_rating
import io.github.sanketdebnath.engawa.desktop.resources.order_rating_low
import io.github.sanketdebnath.engawa.desktop.resources.order_relevance
import io.github.sanketdebnath.engawa.desktop.resources.order_unpopular
import io.github.sanketdebnath.engawa.desktop.resources.order_updated
import io.github.sanketdebnath.engawa.desktop.resources.order_updated_long_ago
import io.github.sanketdebnath.engawa.desktop.resources.search_source
import io.github.sanketdebnath.engawa.desktop.resources.source_failed
import io.github.sanketdebnath.engawa.desktop.resources.source_needs_browser
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigSection
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.SortOrder

/** Every letter would otherwise be a request to the website. */
private const val TYPING_PAUSE_MS = 500L

private val ProblemTextWidth = 320.dp

/** The manga of one website. */
@Composable
fun SourceScreen(list: SourceList, library: Library, models: ViewModelStore, state: WindowState) {
	val scope = rememberCoroutineScope()
	var attempt by remember { mutableIntStateOf(0) }
	LaunchedEffect(list, list.order, state.query, attempt) {
		if (state.query.isNotBlank()) {
			delay(TYPING_PAUSE_MS)
		}
		list.show(state.query)
	}
	val items = list.items.orEmpty()
	val options = models.viewModel("source options") { library.listConfigViewModel(ListConfigSection.General) }
	val optionState by options.state.collectAsState()
	val mode = optionState.look.mode ?: ListMode.GRID
	val shown by produceState(emptyList<MangaListModel>(), items, mode) { value = library.listModels(items, mode) }
	DeckScreen(
		items = if (items.isEmpty()) emptyList() else shown,
		chosen = list.chosen,
		cards = models.viewModel("cards") { library.cardViewModel() },
		library = library,
		state = state,
		onChoose = { list.chosen = it.id },
		onNearEnd = { scope.launch { list.loadMore() } },
		options = options,
		emptyContent = {
			val known by remember(library) { library.mangaBySource }.collectAsState(initial = emptyMap())
			SourceNotice(list, known[list.source.name].orEmpty(), state.query.trim()) { attempt++ }
		},
	) { tools ->
		DeckHeader(state, stringResource(Res.string.search_source, list.source.title).takeIf { list.canSearch }, tools) {
			SourceTitle(list, isFiltered = state.query.isBlank(), onBack = { state.open(state.section) })
		}
	}
}

/** What the screen says while the website has not given it any manga. */
@Composable
private fun SourceNotice(list: SourceList, manga: List<Manga>, query: String, onRetry: () -> Unit) {
	val name = list.source.title
	val error = list.error
	when {
		error != null -> BrokenSource(list, error, manga, onRetry)
		list.items == null -> Notice(stringResource(Res.string.loading, name), text = null)
		query.isNotEmpty() -> Notice(stringResource(Res.string.nothing_found, query), text = null)
		list.items?.isEmpty() == true -> Notice(stringResource(Res.string.nothing_here, name), text = null)
	}
}

/** The card of the source without its colour, and what can be done. */
@Composable
private fun BrokenSource(list: SourceList, error: Throwable, manga: List<Manga>, onRetry: () -> Unit) {
	val name = list.source.title
	BoxWithConstraints(Modifier.fillMaxSize().padding(top = TitleBarHeight + 80.dp, bottom = 40.dp), Alignment.Center) {
		val height = min(473.dp, maxHeight - 40.dp)
		val gap = height * 0.34f
		val hasCard = maxWidth >= height * COVER_RATIO + gap + ProblemTextWidth + 48.dp
		Row(
			horizontalArrangement = Arrangement.spacedBy(gap),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (hasCard) {
				Box {
					CardOutline(height)
					SourceCard(
						list.source,
						manga,
						Modifier
							.size(height * COVER_RATIO, height)
							.graphicsLayer { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
							.clip(RoundedCornerShape(40.dp)),
					)
				}
			}
			Column(Modifier.width(ProblemTextWidth)) {
				Text(
					stringResource(
						if (error.needsBrowser()) Res.string.source_needs_browser else Res.string.source_failed,
						name,
					),
					style = MaterialTheme.typography.headlineLarge,
				)
				Text(
					failureText(error),
					modifier = Modifier.padding(top = 12.dp, bottom = 24.dp),
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					style = MaterialTheme.typography.bodyLarge,
				)
				if (!error.needsBrowser()) {
					PrimaryButton(stringResource(Res.string.try_again), onRetry, Modifier.fillMaxWidth())
				}
				webAddress("https://${list.domain}/")?.let { address ->
					TonalButton(
						stringResource(Res.string.open_website),
						Icons.OpenExternal,
						{ openWebsite(address) },
						Modifier.fillMaxWidth().padding(top = 14.dp).height(56.dp),
					)
				}
			}
		}
	}
}

@Composable
private fun RowScope.SourceTitle(list: SourceList, isFiltered: Boolean, onBack: () -> Unit) {
	var isMenuOpen by remember { mutableStateOf(false) }
	RoundButton(Icons.ArrowBack, stringResource(Res.string.back), onBack, Modifier.offset(x = (-12).dp))
	Row(Modifier.weight(1f).offset(x = (-12).dp), verticalAlignment = Alignment.CenterVertically) {
		Column(Modifier.weight(1f, fill = false)) {
			Text(
				list.source.title,
				style = MaterialTheme.typography.headlineMedium,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
			val hasStopped = list.error != null && list.items != null
			val order = stringResource(if (hasStopped) Res.string.more_failed else list.order.title)
			Text(
				listOfNotNull(list.filterName.takeIf { isFiltered }, order).joinToString(),
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				style = MaterialTheme.typography.bodyMedium,
				maxLines = 1,
			)
		}
		if (list.orders.size > 1) {
			Box {
				RoundButton(Icons.ExpandMore, stringResource(Res.string.change_order), onClick = { isMenuOpen = true })
				DropdownMenu(isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
					for (order in list.orders) {
						DropdownMenuItem(
							text = { Text(stringResource(order.title)) },
							onClick = {
								isMenuOpen = false
								list.order = order
							},
						)
					}
				}
			}
		}
	}
}

private val SortOrder.title: StringResource
	get() = when (this) {
		SortOrder.UPDATED -> Res.string.order_updated
		SortOrder.UPDATED_ASC -> Res.string.order_updated_long_ago
		SortOrder.POPULARITY -> Res.string.order_popular
		SortOrder.POPULARITY_ASC -> Res.string.order_unpopular
		SortOrder.RATING -> Res.string.order_rating
		SortOrder.RATING_ASC -> Res.string.order_rating_low
		SortOrder.NEWEST -> Res.string.order_newest
		SortOrder.NEWEST_ASC -> Res.string.order_oldest
		SortOrder.ALPHABETICAL -> Res.string.order_name
		SortOrder.ALPHABETICAL_DESC -> Res.string.order_name_reverse
		SortOrder.ADDED -> Res.string.order_added
		SortOrder.ADDED_ASC -> Res.string.order_oldest
		SortOrder.RELEVANCE -> Res.string.order_relevance
		SortOrder.POPULARITY_HOUR -> Res.string.order_popular_hour
		SortOrder.POPULARITY_TODAY -> Res.string.order_popular_today
		SortOrder.POPULARITY_WEEK -> Res.string.order_popular_week
		SortOrder.POPULARITY_MONTH -> Res.string.order_popular_month
		SortOrder.POPULARITY_YEAR -> Res.string.order_popular_year
	}
