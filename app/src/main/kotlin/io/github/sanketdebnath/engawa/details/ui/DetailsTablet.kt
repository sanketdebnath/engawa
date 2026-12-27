package io.github.sanketdebnath.engawa.details.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.FactRow
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.keepWordsWhole
import io.github.sanketdebnath.engawa.details.ui.pager.SheetTab
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.CoverTitle
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.iconResId
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ContentRating

private val CoverWidth = 272.dp
private val ColumnGap = 40.dp
private val SideMargin = 12.dp
private val TabsWidth = 520.dp
private val RelatedWidth = 150.dp
private val RelatedGap = 12.dp
private const val COVER_RATIO = 272f / 390f
private const val SHOWN_TAGS = 6

/** What the lower part of the page shows. Those with a [sheetTab] are also tabs of the chapters sheet. */
enum class DetailsTab(val sheetTab: SheetTab?, @StringRes val title: Int) {

	CHAPTERS(SheetTab.CHAPTERS, R.string.chapters),
	PAGES(SheetTab.PAGES, R.string.pages),
	BOOKMARKS(SheetTab.BOOKMARKS, R.string.bookmarks),
	RELATED(null, R.string.details_related),
}

/** How wide the rows beside the cover are, in a window of this [width]. */
@Composable
internal fun tabletTextWidth(width: Dp, padding: PaddingValues): Dp {
	val direction = LocalLayoutDirection.current
	val margins = padding.calculateStartPadding(direction) + padding.calculateEndPadding(direction) + SideMargin * 2
	return width - margins - CoverWidth - ColumnGap
}

/** The cover with everything to do with the manga beside its text, chapters and pages. */
@Composable
internal fun DetailsTablet(
	state: DetailsState,
	isExpanded: Boolean,
	onExpandedChange: (Boolean) -> Unit,
	textWidth: Dp,
	padding: PaddingValues,
	listState: LazyListState,
	thumbs: DetailsThumbs,
	chapters: LazyListScope.() -> Unit,
	listener: DetailsListener,
) {
	val direction = LocalLayoutDirection.current
	val tabs = DetailsTab.entries.filter {
		when (it) {
			DetailsTab.PAGES -> thumbs.arePagesEnabled
			DetailsTab.RELATED -> state.related.isNotEmpty()
			DetailsTab.CHAPTERS, DetailsTab.BOOKMARKS -> true
		}
	}
	var selectedTab by rememberSaveable { mutableStateOf(thumbs.firstTab) }
	val tab = selectedTab.takeIf { it in tabs } ?: DetailsTab.CHAPTERS
	val thumbContent = when (tab) {
		DetailsTab.PAGES, DetailsTab.BOOKMARKS -> thumbs.contentOf(tab)
		DetailsTab.CHAPTERS, DetailsTab.RELATED -> null
	}
	Row(Modifier.fillMaxSize()) {
		Column(
			modifier = Modifier
				.padding(start = padding.calculateStartPadding(direction) + SideMargin)
				.width(CoverWidth)
				.fillMaxHeight()
				.verticalScroll(rememberScrollState())
				.padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()),
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			CoverColumn(state, listener)
		}
		LazyColumn(
			modifier = Modifier
				.weight(1f)
				.fillMaxHeight(),
			state = listState,
			contentPadding = PaddingValues(
				start = ColumnGap,
				end = padding.calculateEndPadding(direction) + SideMargin,
				top = padding.calculateTopPadding(),
				bottom = padding.calculateBottomPadding(),
			),
		) {
			item(key = "header") { TabletHeader(state, isExpanded, onExpandedChange, listener) }
			item(key = "tabs") {
				SegmentedRow(
					items = tabs,
					isSelected = { it == tab },
					nameOf = { stringResource(it.title) },
					onClick = {
						selectedTab = it
						thumbs.onTabClick(it)
					},
					modifier = Modifier
						.padding(top = 20.dp, bottom = 14.dp)
						.widthIn(max = TabsWidth),
				)
			}
			if (thumbContent != null) {
				thumbItems(thumbContent, textWidth, listener) { tab.sheetTab?.let(listener::onSelectThumbs) }
			} else if (tab == DetailsTab.RELATED) {
				relatedItems(state.related, textWidth, listener)
			} else {
				chapters()
			}
		}
	}
}

@Composable
private fun CoverColumn(state: DetailsState, listener: DetailsListener) {
	val manga = state.details.toManga()
	val coverLabel = stringResource(R.string.details_cover_of, manga.title)
	Cover(
		manga = manga,
		coverUrl = state.details.coverUrl,
		modifier = Modifier
			.fillMaxWidth()
			.aspectRatio(COVER_RATIO)
			.clip(RoundedCornerShape(40.dp))
			.clickable(role = Role.Image, onClick = listener::onCoverClick)
			.semantics { contentDescription = coverLabel },
	)
	PrimaryButton(
		title = readLabel(state),
		onClick = listener::onReadClick,
		modifier = Modifier
			.padding(top = 6.dp)
			.fillMaxWidth(),
		icon = if (state.history.isIncognitoMode) R.drawable.ic_incognito else R.drawable.ic_play,
		isEnabled = state.isReadEnabled,
	)
	QuickActions(state, listener)
	Box(Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
		FactRow(stringResource(R.string.details_kept_in), state.favouriteNames.joinToString(), nameWidth = 88.dp)
	}
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		state.tracking.forEachIndexed { index, info ->
			Shortcut(
				icon = info.scrobbler.iconResId,
				title = trackingText(info, state.history.totalChapters),
				corners = Corners.column(index, state.tracking.size, 26.dp),
				modifier = Modifier.fillMaxWidth(),
				onClick = { listener.onTrackingClick(index) },
			)
		}
	}
}

private class QuickAction(@DrawableRes val icon: Int, @StringRes val title: Int, val onClick: () -> Unit)

@Composable
private fun QuickActions(state: DetailsState, listener: DetailsListener) {
	val heart = if (state.favouriteNames.isEmpty()) R.drawable.ic_heart_outline else R.drawable.ic_heart
	val actions = listOfNotNull(
		QuickAction(heart, R.string.details_favorite, listener::onFavouriteClick),
		QuickAction(R.drawable.ic_download, R.string.download, listener::onDownloadClick)
			.takeUnless { state.details.isLocal },
		QuickAction(R.drawable.ic_sync_alt, R.string.tracking) {
			listener.onTrackingClick(if (state.tracking.isEmpty()) null else 0)
		}.takeIf { state.isTrackingAvailable || state.tracking.isNotEmpty() },
		QuickAction(R.drawable.ic_more_horiz, R.string.more, listener::onMenuClick),
	)
	Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
		actions.forEachIndexed { index, action ->
			PressableSurface(
				onClick = action.onClick,
				corners = Corners.row(index, actions.size, 26.dp, 10.dp),
				color = MaterialTheme.colorScheme.secondaryContainer,
				contentColor = MaterialTheme.colorScheme.onSurface,
				modifier = Modifier.weight(1f),
			) {
				Column(
					modifier = Modifier
						.fillMaxWidth()
						.heightIn(min = 64.dp)
						.padding(horizontal = 4.dp, vertical = 8.dp),
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
				) {
					Icon(painterResource(action.icon), contentDescription = null, Modifier.size(24.dp))
					Text(
						text = stringResource(action.title),
						autoSize = keepWordsWhole(MaterialTheme.typography.labelSmall),
						style = MaterialTheme.typography.labelSmall,
						textAlign = TextAlign.Center,
						// Only a word broken over two lines makes the text smaller
						maxLines = 2,
					)
				}
			}
		}
	}
}

@Composable
private fun TabletHeader(
	state: DetailsState,
	isExpanded: Boolean,
	onExpandedChange: (Boolean) -> Unit,
	listener: DetailsListener,
) {
	Column {
		Text(
			text = state.details.toManga().title,
			modifier = Modifier
				.clickable(onClickLabel = stringResource(android.R.string.copy), onClick = listener::onTitleClick)
				.semantics { heading() },
			style = MaterialTheme.typography.headlineSmall.copy(
				fontSize = 38.sp,
				lineHeight = 44.sp,
				letterSpacing = (-0.03).em,
			),
			maxLines = 3,
			overflow = TextOverflow.Ellipsis,
		)
		Origin(state, listener)
		val tags = if (isExpanded) state.tags else state.tags.take(SHOWN_TAGS)
		if (tags.isNotEmpty()) {
			Box(Modifier.padding(top = 14.dp)) { TagChips(tags, listener::onTagClick) }
		}
		Box(
			Modifier
				.padding(top = 10.dp)
				.widthIn(max = 720.dp),
		) {
			DetailsDescription(state, isExpanded, onExpandedChange, listener, hasTags = false)
		}
	}
}

/** Who made it, where it comes from and how far it is. */
@Composable
private fun Origin(state: DetailsState, listener: DetailsListener) {
	val manga = state.details.toManga()
	val context = LocalContext.current
	val total = state.history.totalChapters
	val styles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
	val facts = listOfNotNull(
		if (total > 0) pluralStringResource(R.plurals.chapters, total, total) else null,
		manga.state?.let { stringResource(it.titleRes) },
		manga.contentRating?.takeIf { it != ContentRating.SAFE }?.let { stringResource(it.titleRes) },
	)
	val text = buildAnnotatedString {
		val separate = { if (length > 0) append(", ") }
		for (author in manga.authors.filter { it.isNotBlank() }) {
			separate()
			withLink(LinkAnnotation.Clickable(author, styles) { listener.onAuthorClick(author) }) { append(author) }
		}
		if (!state.details.isLocal) {
			separate()
			withLink(LinkAnnotation.Clickable("source", styles) { listener.onSourceClick() }) {
				append(manga.source.getTitle(context))
			}
		}
		for (fact in facts) {
			separate()
			append(fact)
		}
	}
	Text(text, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyLarge)
}

private fun LazyListScope.relatedItems(related: List<MangaListModel>, width: Dp, listener: DetailsListener) {
	val columns = ((width + RelatedGap) / (RelatedWidth + RelatedGap)).toInt().coerceAtLeast(1)
	items(related.chunked(columns), key = { "related_${it.first().id}" }) { line ->
		Row(Modifier.padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(RelatedGap)) {
			for (item in line) {
				Column(
					modifier = Modifier
						.weight(1f)
						// Round corners at the bottom would cut into the title
						.clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
						.clickable(role = Role.Button) { listener.onRelatedClick(item) },
					verticalArrangement = Arrangement.spacedBy(8.dp),
				) {
					Cover(
						item = item,
						modifier = Modifier
							.fillMaxWidth()
							.aspectRatio(COVER_RATIO)
							.clip(RoundedCornerShape(30.dp)),
						showTitleOnError = false,
					)
					CoverTitle(item.title)
				}
			}
			repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
		}
	}
	item(key = "related_all") { TonalButton(stringResource(R.string.show_all), listener::onAllRelatedClick) }
}
