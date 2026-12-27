package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.DeckActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.GLASS_FILL_OVER_PAGES
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.LocalGlassFill
import io.github.sanketdebnath.engawa.core.ui.compose.MaxActionsWidth
import io.github.sanketdebnath.engawa.core.ui.compose.SearchBackHandler
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.TopFade
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.ChapterSheetRow
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.toChapterSheetRows
import io.github.sanketdebnath.engawa.library.ui.CoverBackdrop
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane

private val WideScreen = 720.dp
private val FloatingBarSpace = 104.dp
private val TopButtonsSpace = 64.dp

/**
 * @param state null until the first details are known
 * @param actionBarAnchor fills the floating bar with a view, so that snackbars can sit above it
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
	state: DetailsState?,
	isLoading: Boolean,
	isDescriptionExpanded: Boolean,
	thumbs: DetailsThumbs,
	actionBarAnchor: @Composable (Modifier) -> Unit,
	listener: DetailsListener,
) {
	val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
	val direction = LocalLayoutDirection.current
	val start = insets.calculateStartPadding(direction)
	val end = insets.calculateEndPadding(direction)
	BoxWithConstraints(Modifier.fillMaxSize()) {
		val isTablet = hasRoomForPane(maxWidth.value.toInt(), maxHeight.value.toInt())
		Surface(
			Modifier
				.fillMaxSize()
				.glassSource(),
			color = MaterialTheme.colorScheme.surface,
		) {
			if (state == null) {
				NoDetails(isLoading, listener::onRefresh)
			} else {
				CoverBackdrop(
					manga = state.details.toManga(),
					coverUrl = state.details.coverUrl,
					modifier = Modifier
						.fillMaxWidth()
						.fillMaxHeight(0.7f),
				)
				PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = listener::onRefresh) {
					DetailsContent(
						state = state,
						isInitiallyExpanded = isDescriptionExpanded,
						isTablet = isTablet,
						thumbs = thumbs,
						padding = PaddingValues(
							start = start + 16.dp,
							end = end + 16.dp,
							top = insets.calculateTopPadding() + TopButtonsSpace,
							bottom = insets.calculateBottomPadding() + if (isTablet) 24.dp else FloatingBarSpace,
						),
						listener = listener,
					)
				}
			}
		}
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(start = start + 12.dp, end = end + 12.dp, top = insets.calculateTopPadding() + 4.dp),
			horizontalArrangement = Arrangement.SpaceBetween,
		) {
			// A cover can be behind these two, unlike the bar below
			CompositionLocalProvider(LocalGlassFill provides GLASS_FILL_OVER_PAGES) {
				GlassSurface(CircleShape) {
					HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = listener::onBack)
				}
				// On a tablet the menu and the buttons of the bar below are under the cover
				if (state != null && !isTablet) {
					GlassSurface(CircleShape) {
						HeaderButton(
							icon = R.drawable.ic_more_vert,
							label = stringResource(R.string.more_options),
							onClick = listener::onMenuClick,
						)
					}
				}
			}
		}
		if (state != null && !isTablet) {
			val isNarrow = this@BoxWithConstraints.maxWidth < WideScreen
			Box(
				modifier = Modifier
					.align(if (isNarrow) Alignment.BottomCenter else Alignment.BottomStart)
					// Beside each other, the bar belongs to the manga and leaves the chapters free
					.fillMaxWidth(if (isNarrow) 1f else 0.5f)
					.padding(start = start + 12.dp, end = if (isNarrow) end + 12.dp else 12.dp)
					.padding(bottom = insets.calculateBottomPadding() + 12.dp),
				contentAlignment = Alignment.Center,
			) {
				Box(Modifier.widthIn(max = MaxActionsWidth)) {
					actionBarAnchor(Modifier.matchParentSize())
					ReadBar(state, listener)
				}
			}
		}
	}
}

/** A link can point to a manga that no longer exists. The reason is in the snackbar. */
@Composable
private fun NoDetails(isLoading: Boolean, onRetry: () -> Unit) {
	// Loading starts a moment after the screen opens
	var hasStarted by rememberSaveable { mutableStateOf(false) }
	LaunchedEffect(isLoading) { hasStarted = hasStarted || isLoading }
	if (isLoading || !hasStarted) {
		LoadingMark(Modifier.fillMaxSize())
		return
	}
	Column(
		modifier = Modifier
			.fillMaxSize()
			.padding(24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
	) {
		Text(stringResource(R.string.deck_load_failed), style = MaterialTheme.typography.headlineSmall)
		TonalButton(stringResource(R.string.try_again), onRetry)
	}
}

private class ChapterList(
	val groups: ChapterGroups,
	val rows: List<ChapterSheetRow>,
	val numbers: Map<Long, String?>,
)

@Composable
private fun DetailsContent(
	state: DetailsState,
	isInitiallyExpanded: Boolean,
	isTablet: Boolean,
	thumbs: DetailsThumbs,
	padding: PaddingValues,
	listener: DetailsListener,
) {
	var isExpanded by rememberSaveable { mutableStateOf(isInitiallyExpanded) }
	var isReadShown by rememberSaveable { mutableStateOf(false) }
	var query by rememberSaveable { mutableStateOf<String?>(null) }
	val about: LazyListScope.() -> Unit = {
		item(key = "header") { DetailsHeader(state, listener) }
		item(key = "shortcuts") {
			Box(Modifier.padding(top = 18.dp)) { DetailsShortcuts(state, listener) }
		}
		item(key = "description") {
			Box(Modifier.padding(vertical = 18.dp)) {
				DetailsDescription(state, isExpanded, { isExpanded = it }, listener)
			}
		}
	}
	val related: LazyListScope.() -> Unit = {
		if (state.related.isNotEmpty()) {
			item(key = "related") {
				Box(Modifier.padding(top = 22.dp)) { DetailsRelated(state.related, listener) }
			}
		}
	}
	val context = LocalContext.current
	val isSearching = !query.isNullOrBlank()
	// A long list takes too long to build during composition. The last one stays shown while the next is built
	val built by produceState<ChapterList?>(
		null,
		state.chapters,
		state.isFinished,
		state.isReversed,
		isReadShown,
		isSearching,
		context,
	) {
		val isShown = isReadShown
		value = withContext(Dispatchers.Default) {
			val groups = state.chapters.toChapterGroups(state.isFinished)
			// A search looks through everything, so nothing stays folded away
			val shown = if (isSearching) state.chapters else groups.shown(isShown, state.isReversed)
			ChapterList(
				groups = groups,
				rows = shown.withVolumeHeaders(context).toChapterSheetRows(),
				numbers = state.chapters.associate { it.chapter.id to it.chapter.numberString() },
			)
		}
	}
	// The field keeps its text through process death, while the list below it does not stay filtered
	LaunchedEffect(query) { query?.let(listener::onChapterSearch) }
	SearchBackHandler(enabled = query != null) {
		query = null
		listener.onChapterSearch("")
	}
	// Nothing is drawn before the first list, so that a restored scroll position still has its rows
	val chapterList = built ?: return
	val groups = chapterList.groups
	val rows = chapterList.rows
	val chapterNumbers = chapterList.numbers
	BoxWithConstraints(Modifier.fillMaxSize()) {
		val aboutListState = rememberLazyListState()
		val isNarrow = maxWidth < WideScreen
		val direction = LocalLayoutDirection.current
		val listWidth = when {
			isNarrow -> maxWidth - padding.calculateStartPadding(direction) - padding.calculateEndPadding(direction)
			isTablet -> tabletTextWidth(maxWidth, padding)
			// Half of the screen, without the margins of the panel the chapters are in
			else -> maxWidth / 2 - padding.calculateEndPadding(direction) - 32.dp
		}
		val columns = if (state.isGrid) gridColumns(listWidth) else 1
		val lines = remember(rows, columns) { rows.toLines(columns) }
		val chapters: LazyListScope.() -> Unit = {
			chapterItems(
				state = state,
				groups = groups,
				lines = lines,
				columns = columns,
				view = ChaptersView(isReadShown, query),
				onViewChange = {
					isReadShown = it.isReadShown
					query = it.query
				},
				isTablet = isTablet,
				listener = listener,
			)
		}
		if (isNarrow) {
			LazyColumn(Modifier.fillMaxSize(), aboutListState, contentPadding = padding) {
				about()
				chapters()
				related()
			}
			FastScroller(aboutListState, padding) { _, key -> chapterNumbers[key] }
		} else if (isTablet) {
			DetailsTablet(
				state = state,
				isExpanded = isExpanded,
				onExpandedChange = { isExpanded = it },
				textWidth = listWidth,
				padding = padding,
				listState = aboutListState,
				thumbs = thumbs,
				chapters = chapters,
				listener = listener,
			)
			FastScroller(aboutListState, padding) { _, key -> chapterNumbers[key] }
		} else {
			Row(Modifier.fillMaxSize()) {
				LazyColumn(
					modifier = Modifier
						.weight(1f)
						.fillMaxHeight(),
					state = aboutListState,
					contentPadding = PaddingValues(
						start = padding.calculateStartPadding(direction),
						end = 16.dp,
						top = padding.calculateTopPadding(),
						bottom = padding.calculateBottomPadding(),
					),
				) {
					about()
					related()
				}
				Surface(
					modifier = Modifier
						.weight(1f)
						.fillMaxHeight()
						.padding(
							end = padding.calculateEndPadding(direction),
							top = padding.calculateTopPadding(),
						),
					shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				) {
					val chapterListState = rememberLazyListState()
					val chapterPadding = PaddingValues(
						start = 16.dp,
						end = 16.dp,
						top = 16.dp,
						// The floating bar is over the other half
						bottom = padding.calculateBottomPadding() - FloatingBarSpace + 16.dp,
					)
					Box {
						LazyColumn(state = chapterListState, contentPadding = chapterPadding, content = chapters)
						FastScroller(chapterListState, chapterPadding) { _, key -> chapterNumbers[key] }
					}
				}
			}
		}
		TopFade(aboutListState, padding.calculateTopPadding())
	}
}

@Composable
private fun ReadBar(state: DetailsState, listener: DetailsListener) {
	val isLocal = state.details.isLocal
	GlassSurface(RoundedCornerShape(40.dp)) {
		Box(Modifier.padding(8.dp)) {
			DeckActionRow(
				label = readLabel(state),
				icon = if (state.history.isIncognitoMode) R.drawable.ic_incognito else R.drawable.ic_play,
				onClick = listener::onReadClick,
				isEnabled = state.isReadEnabled,
				turnIcon = R.drawable.ic_download,
				turnLabel = stringResource(R.string.download),
				onTurn = if (isLocal) null else listener::onDownloadClick,
			)
		}
	}
}

private const val MAX_CHAPTER_FONT_SCALE = 1.5f

@Composable
internal fun readLabel(state: DetailsState): String {
	val number = state.currentChapter?.numberString()
	return when {
		!state.isReadEnabled && state.isLoading -> stringResource(R.string.loading_)
		state.history.isIncognitoMode -> stringResource(R.string.incognito)
		state.isFinished -> stringResource(R.string.deck_read_again)
		!state.history.canContinue -> stringResource(R.string.deck_start_reading)
		// With large letters the number would be cut off
		number != null && LocalDensity.current.fontScale <= MAX_CHAPTER_FONT_SCALE ->
			stringResource(R.string.details_continue_chapter, number)

		else -> stringResource(R.string._continue)
	}
}
