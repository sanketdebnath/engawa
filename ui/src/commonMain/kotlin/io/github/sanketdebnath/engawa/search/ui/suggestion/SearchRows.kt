package io.github.sanketdebnath.engawa.search.ui.suggestion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.model.summary
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.InkSwitch
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.errorText
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.search.ui.suggestion.model.SearchSuggestionItem
import io.github.sanketdebnath.engawa.ui.resources.ic_close
import io.github.sanketdebnath.engawa.ui.resources.ic_history
import io.github.sanketdebnath.engawa.ui.resources.ic_north_west
import io.github.sanketdebnath.engawa.ui.resources.recent_queries
import io.github.sanketdebnath.engawa.ui.resources.recent_sources
import io.github.sanketdebnath.engawa.ui.resources.remote_sources
import io.github.sanketdebnath.engawa.ui.resources.search_clear_recent
import io.github.sanketdebnath.engawa.ui.resources.search_edit_query
import io.github.sanketdebnath.engawa.ui.resources.search_forget_query
import io.github.sanketdebnath.engawa.ui.resources.search_use_source
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaSource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

private val GroupCorner = 26.dp

/** A section title with room above it, for lists whose rows are 3 apart. */
@Composable
fun ListSectionTitle(text: String, modifier: Modifier = Modifier) {
	SectionTitle(text, modifier.padding(top = 19.dp, bottom = 7.dp))
}

internal fun LazyListScope.recentQueryRows(
	queries: List<String>,
	onClick: (String) -> Unit,
	onFill: (String) -> Unit,
	onRemove: (String) -> Unit,
	onClear: () -> Unit,
) {
	if (queries.isEmpty()) {
		return
	}
	item(key = "recentTitle") {
		Row(verticalAlignment = Alignment.CenterVertically) {
			SectionTitle(stringResource(R.string.recent_queries), Modifier.weight(1f))
			PressableSurface(onClick = onClear, corners = Corners(24.dp), color = Color.Transparent) {
				Box(
					modifier = Modifier
						.heightIn(min = 48.dp)
						.padding(horizontal = 14.dp),
					contentAlignment = Alignment.Center,
				) {
					Text(
						text = stringResource(R.string.search_clear_recent),
						style = MaterialTheme.typography.labelLarge,
						color = MaterialTheme.colorScheme.onSurface,
					)
				}
			}
		}
	}
	itemsIndexed(queries, key = { _, query -> "recent/$query" }) { index, query ->
		QueryRow(query, R.drawable.ic_history, Corners.column(index, queries.size, GroupCorner), onClick) {
			Row {
				HeaderButton(R.drawable.ic_north_west, stringResource(R.string.search_edit_query, query)) { onFill(query) }
				HeaderButton(R.drawable.ic_close, stringResource(R.string.search_forget_query, query)) { onRemove(query) }
			}
		}
	}
}

/** @param group sets the rows of this list apart from others that could hold the same text */
internal fun LazyListScope.queryRows(
	group: String,
	title: @Composable () -> String,
	icon: DrawableResource,
	queries: List<String>,
	onClick: (String) -> Unit,
) {
	if (queries.isEmpty()) {
		return
	}
	item(key = "${group}Title") { ListSectionTitle(title()) }
	itemsIndexed(queries, key = { _, query -> "$group/$query" }) { index, query ->
		QueryRow(query, icon, Corners.column(index, queries.size, GroupCorner), onClick, trailing = null)
	}
}

@Composable
private fun QueryRow(
	query: String,
	icon: DrawableResource,
	corners: Corners,
	onClick: (String) -> Unit,
	trailing: (@Composable () -> Unit)?,
) {
	ActionRow(
		title = query,
		corners = corners,
		onClick = { onClick(query) },
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		leading = {
			Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
		},
		trailing = if (trailing != null) {
			{ trailing() }
		} else {
			null
		},
	)
}

internal fun LazyListScope.recentSourceRows(sources: List<MangaSource>, onClick: (MangaSource) -> Unit) {
	if (sources.isEmpty()) {
		return
	}
	item(key = "recentSourceTitle") { ListSectionTitle(stringResource(R.string.recent_sources)) }
	itemsIndexed(sources, key = { _, source -> "recentSource/${source.name}" }) { index, source ->
		SourceRow(source, Corners.column(index, sources.size, GroupCorner), onClick)
	}
}

internal fun LazyListScope.sourceRows(
	sources: List<SearchSuggestionItem.Source>,
	onClick: (MangaSource) -> Unit,
	onToggle: (MangaSource, Boolean) -> Unit,
) {
	if (sources.isEmpty()) {
		return
	}
	item(key = "sourceTitle") { ListSectionTitle(stringResource(R.string.remote_sources)) }
	itemsIndexed(sources, key = { _, item -> "source/${item.source.name}" }) { index, item ->
		SourceRow(item.source, Corners.column(index, sources.size, GroupCorner), onClick) {
			val label = stringResource(R.string.search_use_source, item.source.displayTitle())
			Box(
				modifier = Modifier
					.heightIn(min = 48.dp)
					.widthIn(min = 56.dp)
					.toggleable(value = item.isEnabled, role = Role.Switch) { onToggle(item.source, it) }
					.semantics { contentDescription = label },
				contentAlignment = Alignment.Center,
			) {
				InkSwitch(item.isEnabled)
			}
		}
	}
}

@Composable
private fun SourceRow(
	source: MangaSource,
	corners: Corners,
	onClick: (MangaSource) -> Unit,
	trailing: (@Composable () -> Unit)? = null,
) {
	ActionRow(
		title = source.displayTitle(),
		corners = corners,
		onClick = { onClick(source) },
		support = source.summary(),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		leading = { SourceMark(source, 40.dp) },
		trailing = if (trailing != null) {
			{ trailing() }
		} else {
			null
		},
	)
}

internal fun LazyListScope.errorRow(error: Throwable?) {
	if (error == null) {
		return
	}
	item(key = "error") {
		Text(
			text = errorText(error),
			modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}
