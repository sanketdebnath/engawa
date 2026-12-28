package io.github.sanketdebnath.engawa.search.ui.suggestion

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.emptyFlow
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.os.VoiceInputContract
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.MaxActionsWidth
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.fadeBehindButtons
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.ext.resolve
import io.github.sanketdebnath.engawa.core.util.ext.tryLaunch
import io.github.sanketdebnath.engawa.library.ui.DeckCardViewModel
import io.github.sanketdebnath.engawa.library.ui.LibraryContent
import io.github.sanketdebnath.engawa.library.ui.LibraryScreen
import io.github.sanketdebnath.engawa.library.ui.LibraryState
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.PlaceHeader
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.search.ui.FoundMangaActions
import io.github.sanketdebnath.engawa.search.ui.FoundMangaListener

/** Looks in the reader's own manga first. Everything else a query can lead to is one tap away. */
@Composable
fun SearchOverlay(
	viewModel: SearchSuggestionViewModel,
	cardViewModel: DeckCardViewModel,
	router: AppRouter,
	onClose: () -> Unit,
) {
	BackHandler(onBack = onClose)
	val context = LocalContext.current
	val density = LocalDensity.current
	val window = LocalConfiguration.current
	val focusManager = LocalFocusManager.current
	val content by viewModel.content.collectAsStateWithLifecycle()
	val isIncognito by viewModel.isIncognitoModeEnabled.collectAsStateWithLifecycle()
	val isGrid by viewModel.isGrid.collectAsStateWithLifecycle()
	val currentOnClose by rememberUpdatedState(onClose)
	val navigator = remember(viewModel, router) { RoutedSearch(router, viewModel) { currentOnClose() } }

	var text by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
	var isElsewhere by rememberSaveable { mutableStateOf(false) }
	var isSelecting by remember { mutableStateOf(false) }
	val query = text.text.trim()
	val setText = { newText: String -> text = TextFieldValue(newText, TextRange(newText.length)) }
	LaunchedEffect(query) {
		viewModel.onQueryChanged(query)
		if (query.isEmpty()) {
			isElsewhere = false
		}
	}

	val voiceInput = rememberLauncherForActivityResult(VoiceInputContract()) { spoken ->
		spoken?.let(setText)
	}
	val voicePrompt = stringResource(R.string.search_manga)
	val canListen = remember(voiceInput) { voiceInput.resolve(context, null) != null }

	val focusRequester = remember { FocusRequester() }
	var wasOpened by rememberSaveable { mutableStateOf(false) }
	LaunchedEffect(focusRequester) {
		// After a rotation the keyboard would cover what was found
		if (!wasOpened) {
			wasOpened = true
			focusRequester.requestFocus()
		}
	}

	// Results of another query can still be here. They stay while typing goes on, but not after the field is cleared.
	val shown = content?.takeIf { it.query.isEmpty() == query.isEmpty() }
	val matches = shown?.takeIf { query.isNotEmpty() && it.manga.isNotEmpty() }
	val openMatches = matches.takeUnless { isElsewhere }
	var fieldHeight by remember { mutableStateOf(64.dp) }
	val header = @Composable {
		Column {
			Spacer(Modifier.height(fieldHeight))
			if (matches != null) {
				ResultTabs(isElsewhere) { isElsewhere = it }
			}
		}
	}
	val topInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
	val bottomPadding = WindowInsets.systemBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding()
	Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
		Box {
			Box(
				Modifier
					.fillMaxSize()
					.pointerInput(focusManager) {
						// Whoever touches the results is done typing
						awaitEachGesture {
							awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
							focusManager.clearFocus()
						}
					},
			) {
				if (openMatches != null) {
					// Another query means another deck: place and turned side must not carry over
					key(openMatches.query) {
						LibraryMatches(
							manga = openMatches.manga,
							isGrid = isGrid,
							viewModel = viewModel,
							cardViewModel = cardViewModel,
							router = router,
							onClose = onClose,
							onSelectingChange = { isSelecting = it },
							header = header,
						)
					}
				} else {
					Column(
						Modifier
							.windowInsetsPadding(topInsets)
							.fadeBehindButtons(),
					) {
						header()
						when {
							shown == null -> LoadingMark(Modifier.fillMaxSize())

							query.isEmpty() -> SearchStart(
								content = shown,
								hasTwoColumns = hasRoomForPane(window.screenWidthDp, window.screenHeightDp),
								bottomPadding = bottomPadding,
								onQueryFill = setText,
								onQueryRemove = viewModel::deleteQuery,
								onClearRecent = { confirmClearHistory(context, viewModel) },
								navigator = navigator,
							)

							else -> SearchElsewhere(
								content = shown,
								bottomPadding = bottomPadding,
								onSearchAll = { navigator.submit(query) },
								onQueryFill = setText,
								onQueryRemove = viewModel::deleteQuery,
								onClearRecent = { confirmClearHistory(context, viewModel) },
								onSourceToggle = viewModel::onSourceToggle,
								navigator = navigator,
							)
						}
					}
				}
			}
			// The field is outside of the results, because moving it between them would close the keyboard
			if (openMatches == null || !isSelecting) {
				SearchField(
					value = text,
					onValueChange = { text = it },
					isIncognito = isIncognito,
					focusRequester = focusRequester,
					onSubmit = { navigator.submit(query) },
					onClose = onClose,
					onVoiceInput = if (canListen) {
						{ voiceInput.tryLaunch(voicePrompt) }
					} else {
						null
					},
					isGrid = isGrid.takeIf { openMatches != null },
					onGridToggle = viewModel::toggleGrid,
					modifier = Modifier
						.windowInsetsPadding(topInsets)
						.onSizeChanged { fieldHeight = with(density) { it.height.toDp() } },
				)
			}
		}
	}
}

@Composable
private fun ResultTabs(isElsewhere: Boolean, onChange: (Boolean) -> Unit) {
	SegmentedRow(
		items = listOf(false, true),
		isSelected = { it == isElsewhere },
		nameOf = { stringResource(if (it) R.string.search_elsewhere else R.string.search_your_manga) },
		onClick = onChange,
		modifier = Modifier
			.padding(horizontal = 16.dp, vertical = 4.dp)
			.widthIn(max = MaxActionsWidth),
	)
}

@Composable
private fun LibraryMatches(
	manga: List<MangaListModel>,
	isGrid: Boolean,
	viewModel: SearchSuggestionViewModel,
	cardViewModel: DeckCardViewModel,
	router: AppRouter,
	onClose: () -> Unit,
	onSelectingChange: (Boolean) -> Unit,
	header: @Composable () -> Unit,
) {
	val view = LocalView.current
	val gridScale by viewModel.gridScale.collectAsStateWithLifecycle()
	val progress by cardViewModel.progress.collectAsStateWithLifecycle()
	val back by cardViewModel.back.collectAsStateWithLifecycle()
	val state = remember(manga) {
		LibraryState(LibraryContent.Covers(manga, manga), filters = emptyList(), notices = emptyList(), footer = null)
	}
	val currentOnSelectingChange by rememberUpdatedState(onSelectingChange)
	val listener = remember(view, router, viewModel, cardViewModel) {
		object : FoundMangaListener(view, router, cardViewModel, viewModel::toggleGrid) {

			override fun onSelectionModeChanged(isSelecting: Boolean) = currentOnSelectingChange(isSelecting)
		}
	}
	LibraryScreen(
		title = stringResource(R.string.search_your_manga),
		menu = emptyList(),
		state = state,
		isGrid = isGrid,
		gridScale = gridScale,
		actions = FoundMangaActions,
		progress = progress,
		back = back,
		scrollToStart = remember { emptyFlow<Unit>() },
		firstCoverAction = null,
		onCardChange = { item, isTurned -> cardViewModel.showCard(item?.toMangaWithOverride(), isTurned) },
		onRetryBack = cardViewModel::retry,
		listener = listener,
		place = PlaceHeader(onBack = onClose),
		header = header,
	)
}

private fun confirmClearHistory(context: Context, viewModel: SearchSuggestionViewModel) {
	context.showDialog(
		title = context.getString(R.string.clear_search_history),
		message = context.getString(R.string.text_clear_search_history_prompt),
		actions = listOf(
			DialogAction(context.getString(android.R.string.cancel)),
			DialogAction(context.getString(R.string.clear), isPrimary = true) { viewModel.clearSearchHistory() },
		),
	)
}
