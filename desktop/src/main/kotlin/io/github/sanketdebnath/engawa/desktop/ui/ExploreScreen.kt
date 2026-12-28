package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.add_sources
import io.github.sanketdebnath.engawa.desktop.resources.browse_source
import io.github.sanketdebnath.engawa.desktop.resources.explore
import io.github.sanketdebnath.engawa.desktop.resources.in_library
import io.github.sanketdebnath.engawa.desktop.resources.language
import io.github.sanketdebnath.engawa.desktop.resources.many_languages
import io.github.sanketdebnath.engawa.desktop.resources.none_yet
import io.github.sanketdebnath.engawa.desktop.resources.open_website
import io.github.sanketdebnath.engawa.desktop.resources.remove_source
import io.github.sanketdebnath.engawa.desktop.resources.show_more
import io.github.sanketdebnath.engawa.desktop.resources.website
import io.github.sanketdebnath.engawa.desktop.resources.your_manga
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.ui.resources.bookmarks
import io.github.sanketdebnath.engawa.ui.resources.ic_bookmark
import io.github.sanketdebnath.engawa.ui.resources.ic_suggestion
import io.github.sanketdebnath.engawa.ui.resources.suggestions
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** How much of the colour of a source shows on the ground. */
private const val GLOW_ALPHA = 0.32f

/** The added sources as cards. Without any, the reader chooses some first. */
@Composable
fun ExploreScreen(library: Library, sources: Sources, state: WindowState) {
	val names by remember(library) { library.addedSources }.collectAsState(initial = null)
	val manga by remember(library) { library.mangaBySource }.collectAsState(initial = emptyMap())
	val added = names?.let { known -> remember(known) { library.sources.filter { it.name in known } } } ?: return
	if (added.isEmpty()) {
		SourcesScreen(library, state)
		return
	}
	val current = added.find { it.name == state.chosenSource } ?: added.first()
	val browse = { state.openPage(Page.Source(current)) }
	val addSources = { state.openPage(Page.Catalogue()) }
	val scope = rememberCoroutineScope()
	BoxWithConstraints(Modifier.fillMaxSize()) {
		val hasPane = maxWidth >= RoomForPane
		val glow = Brush.radialGradient(listOf(sourceColor(current).copy(alpha = GLOW_ALPHA), Color.Transparent))
		Box(Modifier.fillMaxSize().padding(end = if (hasPane) PaneWidth else 0.dp).background(glow))
		Box(Modifier.fillMaxSize().padding(start = RailWidth, end = if (hasPane) PaneWidth + PaneMargin else 0.dp)) {
			CardDeck(
				items = added,
				current = current,
				keyOf = { it.name },
				titleOf = { it.title },
				steps = state.steps,
				isCompact = !hasPane,
				onChoose = { state.chosenSource = it.name },
				onOpen = browse,
				card = { source, modifier -> SourceCard(source, manga[source.name].orEmpty(), modifier, hasTitle = !hasPane) },
				thumbnail = { source, isCurrent -> SourceThumbnail(source, isCurrent) },
				stripEnd = { RoundButton(Icons.Add, stringResource(Res.string.add_sources), addSources) },
			) {
				if (hasPane) {
					Text(current.title, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
				}
				Text(
					languageName(current) ?: stringResource(Res.string.many_languages),
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					style = MaterialTheme.typography.bodyLarge,
					maxLines = 1,
				)
				PrimaryButton(stringResource(Res.string.browse_source, current.title), browse, Modifier.fillMaxWidth())
			}
			Row(
				Modifier.fillMaxWidth().padding(start = 28.dp, top = TitleBarHeight + 16.dp, end = 28.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Text(stringResource(Res.string.explore), style = MaterialTheme.typography.headlineLarge)
				Box(Modifier.weight(1f).padding(start = 8.dp)) { PlacesMenu(state) }
				// The strip has the button too, but a small window has no strip
				if (!hasPane) {
					RoundButton(Icons.Add, stringResource(Res.string.add_sources), addSources)
				}
			}
		}
		if (hasPane) {
			SourcePane(
				current,
				domain = remember(current) { (sources.repository(current) as? ParserMangaRepository)?.domain.orEmpty() },
				mangaCount = manga[current.name].orEmpty().size,
				onRemove = { scope.launch { library.setAdded(current, false) } },
				modifier = Modifier
					.align(Alignment.TopEnd)
					.padding(top = TitleBarHeight + 8.dp, end = PaneMargin, bottom = PaneMargin)
					.width(PaneWidth)
					.fillMaxHeight(),
			)
		}
	}
}

/** What else can be explored besides the sources. */
@Composable
private fun PlacesMenu(state: WindowState) {
	var isOpen by remember { mutableStateOf(false) }
	RoundButton(Icons.ExpandMore, stringResource(Res.string.show_more), onClick = { isOpen = true })
	LibraryMenu(
		items = listOf(
			LibraryMenuItem(stringResource(SharedRes.string.suggestions), SharedRes.drawable.ic_suggestion) {
				state.open(Section.SUGGESTIONS)
			},
			LibraryMenuItem(stringResource(SharedRes.string.bookmarks), SharedRes.drawable.ic_bookmark) {
				state.open(Section.BOOKMARKS)
			},
		),
		isOpen = isOpen,
		onDismiss = { isOpen = false },
	)
}

/** The colour of the source, with up to three covers the reader knows from it. */
@Composable
fun SourceCard(source: ParserMangaSource, manga: List<Manga>, modifier: Modifier, hasTitle: Boolean = false) {
	val color = sourceColor(source)
	BoxWithConstraints(modifier.background(color)) {
		val coverWidth = maxWidth * 0.5f
		val cover = Modifier
			.align(Alignment.TopCenter)
			.offset(y = maxHeight * 0.13f)
			.size(coverWidth, coverWidth / COVER_RATIO)
		val covers = manga.take(3)
		covers.getOrNull(2)?.let { FannedCover(it, cover.offset(x = coverWidth * 0.42f, y = 14.dp).rotate(11f)) }
		covers.getOrNull(1)?.let { FannedCover(it, cover.offset(x = -coverWidth * 0.42f, y = 14.dp).rotate(-11f)) }
		covers.firstOrNull()?.let { FannedCover(it, cover) }
		if (covers.isEmpty()) {
			Text(
				source.letter,
				Modifier.align(Alignment.Center).offset(y = (-40).dp),
				color = Color.White,
				style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
			)
		}
		Row(
			Modifier.align(Alignment.BottomStart).padding(22.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (covers.isNotEmpty()) {
				Box(Modifier.size(52.dp).background(Color.White, RoundedCornerShape(18.dp)), Alignment.Center) {
					Text(source.letter, color = color, style = MaterialTheme.typography.titleLarge)
				}
			}
			Text(
				if (hasTitle || covers.isEmpty()) source.title else stringResource(Res.string.in_library, manga.size),
				color = Color.White,
				style = MaterialTheme.typography.titleMedium,
				maxLines = 2,
			)
		}
	}
}

@Composable
private fun FannedCover(manga: Manga, modifier: Modifier) =
	Cover(manga, modifier.clip(RoundedCornerShape(20.dp)), hasTitle = false)

@Composable
private fun SourceThumbnail(source: ParserMangaSource, isCurrent: Boolean) {
	val ring = if (isCurrent) {
		Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(17.dp)).padding(5.dp)
	} else {
		Modifier.alpha(0.8f)
	}
	Mark(source, ring, size = if (isCurrent) 38.dp else 36.dp)
}

@Composable
private fun SourcePane(
	source: ParserMangaSource,
	domain: String,
	mangaCount: Int,
	onRemove: () -> Unit,
	modifier: Modifier,
) {
	Surface(modifier, shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
		Column(Modifier.padding(horizontal = 24.dp, vertical = 28.dp), Arrangement.spacedBy(18.dp)) {
			Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
				Mark(source)
				Text(source.title, style = MaterialTheme.typography.headlineMedium)
			}
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				Fact(
					stringResource(Res.string.language),
					languageName(source) ?: stringResource(Res.string.many_languages),
				)
				Fact(
					stringResource(Res.string.your_manga),
					if (mangaCount == 0) stringResource(Res.string.none_yet) else mangaCount.toString(),
				)
				Fact(stringResource(Res.string.website), domain)
			}
			Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				webAddress("https://$domain/")?.let { address ->
					TonalButton(stringResource(Res.string.open_website), Icons.OpenExternal, { openWebsite(address) })
				}
				TonalButton(stringResource(Res.string.remove_source), Icons.Close, onRemove)
			}
		}
	}
}
