package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.app_name
import io.github.sanketdebnath.engawa.desktop.resources.explore
import io.github.sanketdebnath.engawa.desktop.resources.favourites
import io.github.sanketdebnath.engawa.desktop.resources.history
import io.github.sanketdebnath.engawa.desktop.resources.reader_title
import io.github.sanketdebnath.engawa.ui.resources.bookmarks
import io.github.sanketdebnath.engawa.ui.resources.feed
import io.github.sanketdebnath.engawa.ui.resources.ic_bookmark
import io.github.sanketdebnath.engawa.ui.resources.ic_feed
import io.github.sanketdebnath.engawa.ui.resources.ic_storage
import io.github.sanketdebnath.engawa.ui.resources.ic_storage_checked
import io.github.sanketdebnath.engawa.ui.resources.ic_suggestion
import io.github.sanketdebnath.engawa.ui.resources.ic_timelapse
import io.github.sanketdebnath.engawa.ui.resources.ic_updated
import io.github.sanketdebnath.engawa.ui.resources.on_device
import io.github.sanketdebnath.engawa.ui.resources.statistics
import io.github.sanketdebnath.engawa.ui.resources.suggestions
import io.github.sanketdebnath.engawa.ui.resources.updated
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

val TitleBarHeight = 40.dp
val RailWidth = 96.dp

/** Below this height the rail names only the open section, as the Android bar does. */
private val RoomForNames = 700.dp

val Section.title: StringResource
	get() = when (this) {
		Section.HISTORY -> Res.string.history
		Section.FAVOURITES -> Res.string.favourites
		Section.EXPLORE -> Res.string.explore
		Section.FEED -> SharedRes.string.feed
		Section.ON_DEVICE -> SharedRes.string.on_device
		Section.UPDATED -> SharedRes.string.updated
		Section.SUGGESTIONS -> SharedRes.string.suggestions
		Section.BOOKMARKS -> SharedRes.string.bookmarks
	}

@Composable
private fun Section.icon(isOpen: Boolean): ImageVector = when (this) {
	Section.HISTORY -> Icons.History
	Section.FAVOURITES -> if (isOpen) Icons.Heart else Icons.HeartOutline
	Section.EXPLORE -> if (isOpen) Icons.ExploreFilled else Icons.Explore
	Section.FEED -> vectorResource(SharedRes.drawable.ic_feed)
	Section.ON_DEVICE ->
		vectorResource(if (isOpen) SharedRes.drawable.ic_storage_checked else SharedRes.drawable.ic_storage)

	Section.UPDATED -> vectorResource(SharedRes.drawable.ic_updated)
	Section.SUGGESTIONS -> vectorResource(SharedRes.drawable.ic_suggestion)
	Section.BOOKMARKS -> vectorResource(SharedRes.drawable.ic_bookmark)
}

@Composable
fun windowTitle(state: WindowState): String {
	val reader = state.reader
	val page = state.page
	return when {
		reader != null -> stringResource(Res.string.reader_title, reader.manga.title, chapterName(reader.chapter))
		page is Page.Details -> page.manga.title
		page is Page.Cover -> page.manga.title
		else -> stringResource(Res.string.app_name)
	}
}

/** Everything in the window except its title bar, which lies over the top [TitleBarHeight]. */
@Composable
fun WindowContent(
	library: Library,
	web: Sources,
	state: WindowState,
	isFullscreen: Boolean = false,
	onFullscreen: () -> Unit = {},
) {
	val sources = remember(library, web) { library.withSaved(web) }
	val models = rememberViewModelStore(library)
	CompositionLocalProvider(LocalWindowState provides state) {
		val reader = state.reader
		if (reader == null) {
			Sections(library, sources, models, state)
		} else {
			key(reader) {
				ReaderScreen(reader, library, sources, isFullscreen, onFullscreen, onClose = { state.reader = null })
			}
		}
	}
}

@Composable
private fun Sections(library: Library, sources: Sources, models: ViewModelStore, state: WindowState) {
	Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
		val section = state.section
		val page = state.page
		when {
			page != null -> key(page) {
				when (page) {
					is Page.Statistics -> StatisticsScreen(library, state)
					is Page.Source -> SourceScreen(page, library, state)
					is Page.Search -> SearchScreen(page, library, state)
					is Page.Genres -> GenresScreen(page, library, state)
					is Page.Catalogue -> CatalogueScreen(page, library, state)
					is Page.LookInside -> LookInsideScreen(page, library, state)
					is Page.Arrange -> ArrangeScreen(page, library, state)
					is Page.Details -> DetailsScreen(page, library, sources, state)
					is Page.Related -> RelatedScreen(page, library, state)
					is Page.Move -> MoveScreen(page, library, state)
					is Page.Categories -> CategoriesScreen(page, library, state)
					is Page.Edit -> EditScreen(page, library, state)
					is Page.PickPage -> PickPageScreen(page, library, sources, state)
					is Page.Cover -> CoverScreen(page, state)
				}
			}

			section == Section.EXPLORE -> ExploreScreen(library, models, state)
			section == Section.FEED -> FeedScreen(library, models, state)
			section == Section.BOOKMARKS -> BookmarksScreen(library, sources, models, state)
			else -> key(section, state.category) { LibraryScreen(section, library, models, state) }
		}
		if (page !is Page.Cover) Rail(state)
		OpenPanel(library, state)
	}
}

@Composable
private fun Rail(state: WindowState) = BoxWithConstraints {
	val hasNames = maxHeight >= RoomForNames
	Column(
		Modifier
			.width(RailWidth)
			.fillMaxHeight()
			.padding(top = TitleBarHeight + if (hasNames) 20.dp else 8.dp, bottom = if (hasNames) 20.dp else 8.dp)
			.selectableGroup(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(if (hasNames) 18.dp else 6.dp),
	) {
		for (section in Section.entries.filter { it.parent == null }) {
			val isOpen = section == (state.section.parent ?: state.section) && !state.isStatisticsOpen
			RailItem(stringResource(section.title), section.icon(isOpen), isOpen, hasNames || isOpen) { state.open(section) }
		}
		Spacer(Modifier.weight(1f))
		RailItem(
			name = stringResource(SharedRes.string.statistics),
			icon = vectorResource(SharedRes.drawable.ic_timelapse),
			isOpen = state.isStatisticsOpen,
			hasName = hasNames || state.isStatisticsOpen,
			onClick = state::openStatistics,
		)
	}
}

@Composable
private fun RailItem(name: String, icon: ImageVector, isOpen: Boolean, hasName: Boolean, onClick: () -> Unit) {
	val interactions = remember { MutableInteractionSource() }
	Column(
		Modifier
			.width(88.dp)
			// The ripple belongs to the pill only, while the name can be clicked too
			.clickable(interactions, indication = null, role = Role.Tab, onClick = onClick)
			.semantics(mergeDescendants = true) {
				contentDescription = name
				selected = isOpen
			},
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(4.dp),
	) {
		val background = if (isOpen) {
			Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
		} else {
			Modifier
		}
		Box(
			Modifier
				.size(60.dp, if (hasName) 36.dp else 40.dp)
				.clip(CircleShape)
				.then(background)
				.indication(interactions, ripple()),
			contentAlignment = Alignment.Center,
		) {
			Icon(icon, contentDescription = null)
		}
		if (hasName) {
			Text(
				name,
				style = if (isOpen) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
				maxLines = 1,
			)
		}
	}
}
