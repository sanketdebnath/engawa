package io.github.sanketdebnath.engawa.settings.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ListMode
import io.github.sanketdebnath.engawa.core.prefs.ProgressIndicatorMode
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.list.ui.model.MangaGridModel
import javax.inject.Inject

private const val PREVIEW_COUNT = 3
private const val STOP_TIMEOUT_MS = 5_000L

/** The covers last read, marked the way the lists mark them with the current choices. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ListsPreviewViewModel @Inject constructor(
	historyRepository: HistoryRepository,
	mapper: MangaListMapper,
	settings: AppSettings,
) : ViewModel() {

	val covers: StateFlow<List<MangaGridModel>> = combine(
		historyRepository.observeAll(PREVIEW_COUNT),
		settings.observeAsFlow(AppSettings.KEY_PROGRESS_INDICATORS) { progressIndicatorMode },
		settings.observeAsFlow(AppSettings.KEY_MANGA_LIST_BADGES) { getMangaListBadges() },
	) { manga, _, _ -> manga }
		.mapLatest { mapper.toListModelList(it, ListMode.GRID).filterIsInstance<MangaGridModel>() }
		.catch { it.printStackTraceDebug() }
		.flowOn(Dispatchers.Default)
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
}

@Composable
internal fun ListsPreview(covers: List<MangaGridModel>) {
	Surface(
		modifier = Modifier.fillMaxWidth(),
		shape = RoundedCornerShape(40.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
			covers.forEach { PreviewCover(it, Modifier.weight(1f)) }
			// Fewer covers keep their size
			repeat(PREVIEW_COUNT - covers.size) { Spacer(Modifier.weight(1f)) }
		}
	}
}

@Composable
private fun PreviewCover(item: MangaGridModel, modifier: Modifier) {
	Box(modifier) {
		Cover(
			item = item,
			modifier = Modifier
				.fillMaxWidth()
				.aspectRatio(2f / 3f)
				.clip(RoundedCornerShape(22.dp)),
			showTitleOnError = false,
		)
		val label = if (item.counter > 0) {
			stringResource(R.string.appearance_new_count, item.counter)
		} else {
			item.progress?.takeIf { it.isValid() }?.let { progressText(it) }
		}
		if (label != null) {
			Mark(Modifier.align(Alignment.BottomStart)) {
				Text(label, style = MaterialTheme.typography.labelSmall)
			}
		}
		if (item.isFavorite || item.isSaved) {
			Mark(Modifier.align(Alignment.TopEnd)) {
				Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
					if (item.isFavorite) {
						Icon(
							painter = painterResource(R.drawable.ic_heart),
							contentDescription = stringResource(R.string.favourites),
							modifier = Modifier.size(16.dp),
						)
					}
					if (item.isSaved) {
						Icon(
							painter = painterResource(R.drawable.ic_save_ok),
							contentDescription = stringResource(R.string.on_device),
							modifier = Modifier.size(16.dp),
						)
					}
				}
			}
		}
	}
}

@Composable
private fun Mark(modifier: Modifier, content: @Composable () -> Unit) {
	Surface(
		modifier = modifier.padding(6.dp),
		shape = CircleShape,
		color = MaterialTheme.colorScheme.onSurface,
		contentColor = MaterialTheme.colorScheme.surface,
	) {
		Box(Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) { content() }
	}
}

@Composable
private fun progressText(progress: ReadingProgress): String? = when (progress.mode) {
	ProgressIndicatorMode.NONE -> null
	ProgressIndicatorMode.PERCENT_READ -> stringResource(
		R.string.percent_string_pattern,
		ReadingProgress.percentToString(progress.percent),
	)

	ProgressIndicatorMode.PERCENT_LEFT -> stringResource(
		R.string.appearance_left,
		stringResource(R.string.percent_string_pattern, ReadingProgress.percentToString(progress.percentLeft)),
	)

	ProgressIndicatorMode.CHAPTERS_READ -> stringResource(R.string.appearance_chapters_read, progress.chapters)
	ProgressIndicatorMode.CHAPTERS_LEFT -> stringResource(
		R.string.appearance_left,
		progress.chaptersLeft.toString(),
	)
}
