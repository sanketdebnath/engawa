package io.github.sanketdebnath.engawa.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.RowTitleStyle
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.settings.compose.CoverRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.ShareBar
import io.github.sanketdebnath.engawa.settings.userdata.storage.SavedMangaSize
import io.github.sanketdebnath.engawa.settings.userdata.storage.StorageUsage

private const val BIGGEST_COUNT = 3
private const val MAX_COVERS = 6

@Composable
internal fun UsageCard(usage: StorageUsage?, onFreeUpClick: () -> Unit, modifier: Modifier = Modifier) {
	val colors = MaterialTheme.colorScheme
	Card(modifier) {
		val temporary = usage?.run { pagesCache.bytes + otherCache.bytes }
		FlowRow(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.SpaceBetween,
			itemVerticalAlignment = Alignment.CenterVertically,
		) {
			Text(
				text = if (usage != null && temporary != null) {
					stringResource(R.string.storage_used_pattern, formatSize(usage.savedManga.bytes + temporary))
				} else {
					stringResource(R.string.computing_)
				},
				style = MaterialTheme.typography.headlineMedium,
			)
			if (usage != null) {
				Text(
					text = stringResource(R.string.size_free, formatSize(usage.available.bytes)),
					style = MaterialTheme.typography.bodyMedium,
					color = colors.onSurfaceVariant,
				)
			}
		}
		ShareBar(
			parts = listOf(
				(usage?.savedManga?.percent ?: 0f) to colors.onSurface,
				(usage?.run { pagesCache.percent + otherCache.percent } ?: 0f) to colors.onSurfaceVariant,
			),
			height = 24.dp,
		)
		if (usage != null && temporary != null) {
			FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
				val style = MaterialTheme.typography.labelLarge
				Text(stringResource(R.string.saved_manga_size, formatSize(usage.savedManga.bytes)), style = style)
				Text(stringResource(R.string.temporary_size, formatSize(temporary)), style = style)
			}
		}
		TonalButton(
			title = stringResource(R.string.free_up_space),
			onClick = onFreeUpClick,
			modifier = Modifier.fillMaxWidth(),
		)
	}
}

/** @param saved the largest first */
@Composable
internal fun BiggestManga(saved: List<SavedMangaSize>, onClick: (Manga) -> Unit) {
	val biggest = saved.take(BIGGEST_COUNT)
	val max = biggest.firstOrNull()?.bytes?.coerceAtLeast(1L) ?: return
	val colors = MaterialTheme.colorScheme
	SettingsGroup(stringResource(R.string.biggest_manga)) {
		biggest.forEach { item ->
			row { corners ->
				PressableSurface(
					onClick = { onClick(item.manga) },
					corners = corners,
					color = colors.surfaceContainerLow,
					contentColor = colors.onSurface,
					modifier = Modifier.fillMaxWidth(),
				) {
					Row(
						modifier = Modifier.padding(10.dp),
						horizontalArrangement = Arrangement.spacedBy(14.dp),
						verticalAlignment = Alignment.CenterVertically,
					) {
						Cover(
							manga = item.manga,
							coverUrl = item.manga.coverUrl,
							modifier = Modifier
								.size(44.dp, 62.dp)
								.clip(RoundedCornerShape(14.dp)),
						)
						Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
							Text(item.manga.title, style = RowTitleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
							Text(
								text = formatSize(item.bytes),
								style = MaterialTheme.typography.bodyMedium,
								color = colors.onSurfaceVariant,
							)
							ShareBar(
								parts = listOf(item.bytes / max.toFloat() to colors.onSurface),
								height = 8.dp,
								modifier = Modifier.padding(top = 4.dp),
							)
						}
					}
				}
			}
		}
	}
}

/** @param saved null until it is counted */
@Composable
internal fun SavedCard(saved: List<SavedMangaSize>?, freeBytes: Long?, modifier: Modifier = Modifier) {
	Card(modifier) {
		Text(
			text = when {
				saved == null -> stringResource(R.string.computing_)
				saved.isEmpty() -> stringResource(R.string.nothing_saved_yet)
				else -> stringResource(R.string.size_on_this_phone, formatSize(saved.sumOf { it.bytes }))
			},
			style = MaterialTheme.typography.titleLarge,
		)
		if (!saved.isNullOrEmpty()) {
			CoverRow(
				manga = saved.take(MAX_COVERS).map { it.manga },
				coverWidth = 70.dp,
				ground = MaterialTheme.colorScheme.surfaceContainerLow,
			)
		}
		val support = listOfNotNull(
			saved?.takeIf { it.isNotEmpty() }?.let { pluralStringResource(R.plurals.manga_count, it.size, it.size) },
			freeBytes?.let { stringResource(R.string.size_free, formatSize(it)) },
		)
		if (support.isNotEmpty()) {
			Text(
				text = support.joinToString(),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@Composable
private fun Card(modifier: Modifier, content: @Composable () -> Unit) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
	}
}

@Composable
private fun formatSize(bytes: Long): String = FileSize.BYTES.format(LocalContext.current, bytes)
