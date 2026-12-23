package org.koitharu.kotatsu.details.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.library.ui.HeaderButton
import org.koitharu.kotatsu.library.ui.LibraryMenu
import org.koitharu.kotatsu.library.ui.LibraryMenuItem
import org.koitharu.kotatsu.library.ui.LoadingMark

/** What the reader chose in the chapter list. A null [query] means that the search field is closed. */
data class ChaptersView(
	val isReadShown: Boolean = false,
	val query: String? = null,
)

fun LazyListScope.chapterItems(
	state: DetailsState,
	groups: ChapterGroups,
	view: ChaptersView,
	onViewChange: (ChaptersView) -> Unit,
	listener: DetailsListener,
) {
	val isSearching = !view.query.isNullOrBlank()
	// A search looks through everything, so nothing stays folded away
	val shown = if (isSearching) state.chapters else groups.shown(view.isReadShown, state.isReversed)
	item(key = "chapters_header", contentType = "chapters_header") {
		if (view.query == null) {
			ChaptersHeader(state, groups.unread.size, { onViewChange(view.copy(query = "")) }, listener)
		} else {
			ChapterSearch(
				query = view.query,
				onQueryChange = {
					onViewChange(view.copy(query = it))
					listener.onChapterSearch(it)
				},
				onClose = {
					onViewChange(view.copy(query = null))
					listener.onChapterSearch("")
				},
			)
		}
	}
	itemsIndexed(shown, key = { _, it -> it.chapter.id }, contentType = { _, _ -> "chapter" }) { index, chapter ->
		ChapterRow(
			item = chapter,
			isFinished = state.isFinished,
			currentPage = state.history.history?.page,
			corners = Corners.column(index, shown.size, 24.dp),
			onClick = { listener.onChapterClick(chapter) },
			modifier = Modifier.padding(bottom = 3.dp),
		)
	}
	if (shown.isEmpty()) {
		item(key = "chapters_empty") { EmptyChapters(state, isSearching) }
	} else if (!isSearching && groups.read.isNotEmpty() && groups.unread.isNotEmpty()) {
		item(key = "chapters_read") {
			ReadToggle(view.isReadShown, groups.read.size) {
				onViewChange(view.copy(isReadShown = !view.isReadShown))
			}
		}
	}
}

@Composable
private fun ChaptersHeader(
	state: DetailsState,
	unreadCount: Int,
	onSearchClick: () -> Unit,
	listener: DetailsListener,
) {
	var isMenuOpen by remember { mutableStateOf(false) }
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(start = 4.dp, bottom = 4.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = when {
				state.chapters.isEmpty() -> stringResource(R.string.chapters)
				unreadCount == 0 -> stringResource(R.string.details_all_read)
				else -> pluralStringResource(R.plurals.details_to_read, unreadCount, unreadCount)
			},
			modifier = Modifier
				.weight(1f)
				.semantics { heading() },
			style = MaterialTheme.typography.titleMedium,
		)
		HeaderButton(R.drawable.ic_search, stringResource(R.string.details_find_chapter), onClick = onSearchClick)
		HeaderButton(
			icon = R.drawable.ic_images,
			label = stringResource(R.string.details_pages_and_bookmarks),
			onClick = listener::onPagesClick,
		)
		Box {
			HeaderButton(
				icon = R.drawable.ic_tune,
				label = stringResource(R.string.details_chapter_options),
				isActive = state.isDownloadedOnly,
			) { isMenuOpen = true }
			LibraryMenu(chapterMenu(state, listener), isMenuOpen) { isMenuOpen = false }
		}
	}
}

@Composable
private fun chapterMenu(state: DetailsState, listener: DetailsListener): List<LibraryMenuItem> {
	val branches = if (state.branches.size > 1) {
		state.branches.map { branch ->
			LibraryMenuItem(
				title = stringResource(
					R.string.details_translation_count,
					branch.name ?: stringResource(R.string.system_default),
					branch.count,
				),
				icon = if (branch.isCurrent) R.drawable.ic_current_chapter else R.drawable.ic_language,
				isSelected = branch.isSelected,
			) { listener.onBranchClick(branch) }
		}
	} else {
		emptyList()
	}
	return branches + listOfNotNull(
		LibraryMenuItem(
			title = stringResource(R.string.details_newest_first),
			icon = R.drawable.ic_sort_desc,
			isSelected = state.isReversed,
		) { listener.onReversedChange(!state.isReversed) },
		LibraryMenuItem(
			title = stringResource(R.string.details_on_device_only),
			icon = R.drawable.ic_storage,
			isSelected = state.isDownloadedOnly,
		) { listener.onDownloadedOnlyChange(!state.isDownloadedOnly) }.takeIf { state.details.local != null },
		LibraryMenuItem(stringResource(R.string.details_select_chapters), R.drawable.ic_select_group) {
			listener.onSelectChaptersClick()
		},
	)
}

@Composable
private fun ChapterSearch(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
	val focusRequester = remember { FocusRequester() }
	val focusManager = LocalFocusManager.current
	LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
	BackHandler(onBack = onClose)
	TextField(
		value = query,
		onValueChange = onQueryChange,
		modifier = Modifier
			.fillMaxWidth()
			.padding(bottom = 8.dp)
			.focusRequester(focusRequester),
		placeholder = { Text(stringResource(R.string.details_find_chapter_hint)) },
		leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
		trailingIcon = { HeaderButton(R.drawable.ic_close, stringResource(R.string.close), onClick = onClose) },
		keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
		keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
		singleLine = true,
		shape = CircleShape,
		colors = TextFieldDefaults.colors(
			focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
			unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
			focusedIndicatorColor = Color.Transparent,
			unfocusedIndicatorColor = Color.Transparent,
			cursorColor = MaterialTheme.colorScheme.onSurface,
		),
	)
}

@Composable
private fun EmptyChapters(state: DetailsState, isSearching: Boolean) {
	val message = when {
		isSearching -> stringResource(R.string.details_find_nothing)
		state.emptyReason != null -> stringResource(state.emptyReason.msgResId)
		state.isLoading -> null
		else -> stringResource(R.string.deck_no_chapters)
	}
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(min = 140.dp)
			.padding(16.dp),
		contentAlignment = Alignment.Center,
	) {
		if (message == null) {
			LoadingMark()
		} else {
			Text(message, style = MaterialTheme.typography.bodyLarge)
		}
	}
}

@Composable
private fun ReadToggle(isReadShown: Boolean, count: Int, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(26.dp),
		color = MaterialTheme.colorScheme.secondaryContainer,
		modifier = Modifier
			.padding(top = 4.dp)
			.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 52.dp)
				.padding(horizontal = 18.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Text(
				text = pluralStringResource(
					if (isReadShown) R.plurals.deck_hide_read else R.plurals.deck_show_read,
					count,
					count,
				),
				modifier = Modifier.weight(1f),
				style = MaterialTheme.typography.labelLarge,
			)
			Icon(
				painter = painterResource(if (isReadShown) R.drawable.ic_expand_less else R.drawable.ic_expand_more),
				contentDescription = null,
			)
		}
	}
}
