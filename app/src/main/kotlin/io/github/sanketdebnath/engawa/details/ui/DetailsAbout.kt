package io.github.sanketdebnath.engawa.details.ui

import android.text.Spanned
import android.text.style.URLSpan
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.FactRow
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.reachIntoMargins
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.core.util.ext.isHttpUrl
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.CoverTitle
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerService
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingInfo
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.iconResId
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.titleResId
import io.github.sanketdebnath.engawa.stats.ui.text

private const val COLLAPSED_LINES = 2
private const val STARS = 5

@Composable
fun DetailsHeader(state: DetailsState, listener: DetailsListener) {
	val manga = state.details.toManga()
	val coverLabel = stringResource(R.string.details_cover_of, manga.title)
	Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
		Cover(
			manga = manga,
			coverUrl = state.details.coverUrl,
			modifier = Modifier
				.size(128.dp, 183.dp)
				.clip(RoundedCornerShape(30.dp))
				.clickable(role = Role.Image, onClick = listener::onCoverClick)
				.semantics { contentDescription = coverLabel },
		)
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
			Text(
				text = manga.title,
				modifier = Modifier
					.padding(bottom = 3.dp)
					.clickable(onClickLabel = stringResource(android.R.string.copy), onClick = listener::onTitleClick)
					.semantics { heading() },
				style = MaterialTheme.typography.headlineSmall.copy(
					fontSize = 27.sp,
					lineHeight = 31.sp,
					letterSpacing = (-0.015).em,
				),
				maxLines = 5,
				overflow = TextOverflow.Ellipsis,
			)
			if (manga.authors.isNotEmpty()) {
				Text(
					text = manga.authors.joinToString(),
					style = MaterialTheme.typography.labelLarge,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
			}
			if (manga.tags.isNotEmpty()) {
				Text(
					text = manga.genreNames.take(3).joinToString(),
					style = MaterialTheme.typography.bodyMedium,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
			}
			Text(statusText(state, manga), style = MaterialTheme.typography.bodyMedium)
		}
	}
}

@Composable
private fun statusText(state: DetailsState, manga: Manga): String {
	val total = state.history.totalChapters
	return listOfNotNull(
		manga.state?.let { stringResource(it.titleRes) },
		if (total > 0) pluralStringResource(R.plurals.chapters, total, total) else null,
		manga.contentRating?.takeIf { it != ContentRating.SAFE }?.let { stringResource(it.titleRes) },
	).joinToString()
}

/** Keeping the manga and tracking it, side by side. More trackers follow below as rows. */
@Composable
fun DetailsShortcuts(state: DetailsState, listener: DetailsListener) {
	val isFavourite = state.favouriteNames.isNotEmpty()
	val buttons = if (state.isTrackingAvailable || state.tracking.isNotEmpty()) 2 else 1
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
			Shortcut(
				icon = if (isFavourite) R.drawable.ic_heart else R.drawable.ic_heart_outline,
				title = if (isFavourite) {
					state.favouriteNames.joinToString()
				} else {
					stringResource(R.string.details_favorite)
				},
				corners = Corners.row(0, buttons, 28.dp, 12.dp),
				modifier = Modifier.weight(1f),
				onClick = listener::onFavouriteClick,
			)
			if (buttons > 1) {
				val tracking = state.tracking.firstOrNull()
				Shortcut(
					icon = R.drawable.ic_sync,
					title = tracking?.let { trackingText(it, state.history.totalChapters) }
						?: stringResource(R.string.details_track),
					corners = Corners.row(1, buttons, 28.dp, 12.dp),
					modifier = Modifier.weight(1f),
					onClick = { listener.onTrackingClick(if (tracking == null) null else 0) },
				)
			}
		}
		state.tracking.drop(1).forEachIndexed { index, info ->
			Shortcut(
				icon = info.scrobbler.iconResId,
				title = trackingText(info, state.history.totalChapters),
				corners = Corners(28.dp),
				modifier = Modifier.fillMaxWidth(),
				onClick = { listener.onTrackingClick(index + 1) },
			)
		}
	}
}

/** "MAL, 42 of 61", or without a total when the tracker is ahead of the chapters known here. */
@Composable
internal fun trackingText(info: ScrobblingInfo, totalChapters: Int): String {
	val name = stringResource(
		if (info.scrobbler == ScrobblerService.MAL) R.string.details_tracker_mal else info.scrobbler.titleResId,
	)
	return if (info.chapter in 1..totalChapters) {
		stringResource(R.string.details_tracking_of, name, info.chapter, totalChapters)
	} else {
		stringResource(R.string.deck_tracking_value, name, info.chapter)
	}
}

@Composable
internal fun Shortcut(icon: Int, title: String, corners: Corners, modifier: Modifier, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = corners,
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = MaterialTheme.colorScheme.onSurface,
		modifier = modifier,
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 56.dp)
				.padding(horizontal = 12.dp, vertical = 6.dp),
			horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Icon(painterResource(icon), contentDescription = null, Modifier.size(24.dp))
			Text(
				text = title,
				style = MaterialTheme.typography.labelMedium,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}

/**
 * Two lines of the description. Opened up, it also shows the facts and genres.
 *
 * @param hasTags false where the genres are already shown above it
 */
@Composable
fun DetailsDescription(
	state: DetailsState,
	isExpanded: Boolean,
	onExpandedChange: (Boolean) -> Unit,
	listener: DetailsListener,
	hasTags: Boolean = true,
) {
	val description = state.details.description
	val text = remember(description, listener) { description?.withSafeLinks(listener::onLinkClick) }
	Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
		val shown = text?.takeIf { it.isNotBlank() } ?: AnnotatedString(stringResource(R.string.no_description))
		// Opened up, the text can be selected, so only the arrow folds it away. Folded, a tap anywhere opens it.
		val expand = if (isExpanded) {
			Modifier
		} else {
			Modifier.clickable(onClickLabel = stringResource(R.string.details_show_more)) { onExpandedChange(true) }
		}
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.then(expand)
				.heightIn(min = 48.dp),
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalAlignment = Alignment.Bottom,
		) {
			if (isExpanded) {
				SelectionContainer(Modifier.weight(1f)) {
					Text(shown, style = MaterialTheme.typography.bodyLarge)
				}
				HeaderButton(R.drawable.ic_expand_less, stringResource(R.string.details_show_less)) {
					onExpandedChange(false)
				}
			} else {
				Text(
					text = shown,
					modifier = Modifier.weight(1f),
					style = MaterialTheme.typography.bodyLarge,
					maxLines = COLLAPSED_LINES,
					overflow = TextOverflow.Ellipsis,
				)
				Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null)
			}
		}
		if (isExpanded) {
			SelectionContainer { Facts(state) }
			FactLinks(state, listener)
			if (hasTags && state.tags.isNotEmpty()) {
				TagChips(state.tags, listener::onTagClick)
			}
		}
	}
}

@Composable
internal fun TagChips(tags: List<ChipsView.ChipModel>, onTagClick: (ChipsView.ChipModel) -> Unit) {
	FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
		for (tag in tags) {
			val title = tag.title.orEmpty()
			val onClick = { onTagClick(tag) }
			if (tag.isWarning) {
				WarningChip(title, colorResource(R.color.warning), onClick, Modifier.padding(bottom = 6.dp))
			} else {
				ChoiceChip(title, null, onClick, Modifier.padding(bottom = 6.dp))
			}
		}
	}
}

/** A genre on the warning list. [ChoiceChip] has no tint. */
@Composable
private fun WarningChip(title: String, tint: Color, onClick: () -> Unit, modifier: Modifier) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(16.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = tint,
		modifier = modifier,
	) {
		Box(
			modifier = Modifier
				.heightIn(min = 48.dp)
				.padding(horizontal = 18.dp, vertical = 6.dp),
			contentAlignment = Alignment.Center,
		) {
			Text(title, style = MaterialTheme.typography.labelLarge)
		}
	}
}

/** Descriptions come from websites, so only web links in them can be opened. */
internal fun CharSequence.withSafeLinks(onClick: (String) -> Unit): AnnotatedString {
	val source = this
	return buildAnnotatedString {
		append(source.toString())
		if (source !is Spanned) {
			return@buildAnnotatedString
		}
		val styles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
		for (span in source.getSpans(0, source.length, URLSpan::class.java)) {
			val url = span.url?.takeIf { it.isHttpUrl() } ?: continue
			addLink(
				LinkAnnotation.Clickable(url, styles) { onClick(url) },
				source.getSpanStart(span),
				source.getSpanEnd(span),
			)
		}
	}
}

@Composable
private fun Facts(state: DetailsState) {
	val manga = state.details.toManga()
	val history = state.history
	Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
		Fact(stringResource(R.string.details_other_names), manga.altTitles.joinToString("\n"))
		state.details.getLocale()?.let { Fact(stringResource(R.string.translation), it.getDisplayLanguage(it)) }
		if (manga.hasRating) {
			Fact(stringResource(R.string.rating), stringResource(R.string.details_rating_value, manga.rating * STARS))
		}
		if (history.history != null && history.canContinue) {
			val percent = if (ReadingProgress.isCompleted(history.percent)) 100 else (history.percent * 100f).toInt()
			Fact(
				stringResource(R.string.details_progress),
				stringResource(
					R.string.details_progress_value,
					history.currentChapter + 1,
					history.totalChapters,
					percent,
				),
			)
		}
		history.estimatedTime?.let { time ->
			Fact(
				stringResource(if (time.isContinue) R.string.details_time_left else R.string.details_time_to_read),
				time.text(),
			)
		}
	}
}

@Composable
private fun Fact(name: String, value: String) = FactRow(name, value, nameWidth = 96.dp)

/** Facts that lead somewhere: the source, the authors and the files on the device. */
@Composable
private fun FactLinks(state: DetailsState, listener: DetailsListener) {
	val manga = state.details.toManga()
	val context = LocalContext.current
	val authors = manga.authors.filter { it.isNotBlank() }
	val hasSource = !state.details.isLocal
	val hasFiles = state.localSize > 0L
	val count = authors.size + (if (hasSource) 1 else 0) + (if (hasFiles) 1 else 0)
	var index = 0
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		if (hasSource) {
			FactLink(
				manga.source.getTitle(context),
				stringResource(R.string.source),
				Corners.column(index++, count, 26.dp),
				listener::onSourceClick,
			)
		}
		for (author in authors) {
			FactLink(author, stringResource(R.string.author), Corners.column(index++, count, 26.dp)) {
				listener.onAuthorClick(author)
			}
		}
		if (hasFiles) {
			FactLink(
				FileSize.BYTES.format(context, state.localSize),
				stringResource(R.string.on_device),
				Corners.column(index, count, 26.dp),
				listener::onLocalFilesClick,
			)
		}
	}
}

@Composable
private fun FactLink(title: String, support: String, corners: Corners, onClick: () -> Unit) = ActionRow(
	title = title,
	support = support,
	corners = corners,
	onClick = onClick,
	trailing = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
)

@Composable
fun DetailsRelated(items: List<MangaListModel>, listener: DetailsListener) {
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		Row(verticalAlignment = Alignment.CenterVertically) {
			SectionTitle(stringResource(R.string.details_more_like_this), Modifier.weight(1f))
			PressableSurface(
				onClick = listener::onAllRelatedClick,
				corners = Corners(24.dp),
				color = MaterialTheme.colorScheme.surfaceContainerHigh,
				contentColor = MaterialTheme.colorScheme.onSurface,
				modifier = Modifier.height(48.dp),
			) {
				Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
					Text(stringResource(R.string.show_all), style = MaterialTheme.typography.labelLarge)
				}
			}
		}
		LazyRow(
			modifier = Modifier.reachIntoMargins(16.dp),
			contentPadding = PaddingValues(horizontal = 16.dp),
			horizontalArrangement = Arrangement.spacedBy(10.dp),
		) {
			items(items, key = { it.id }) { item ->
				Column(
					modifier = Modifier
						.width(104.dp)
						// Round corners at the bottom would cut into the title
						.clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
						.clickable(role = Role.Button) { listener.onRelatedClick(item) },
					verticalArrangement = Arrangement.spacedBy(8.dp),
				) {
					Cover(
						item = item,
						modifier = Modifier
							.size(104.dp, 149.dp)
							.clip(RoundedCornerShape(22.dp)),
						showTitleOnError = false,
					)
					CoverTitle(item.title)
				}
			}
		}
	}
}
