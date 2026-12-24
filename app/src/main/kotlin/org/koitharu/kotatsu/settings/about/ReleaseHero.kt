package org.koitharu.kotatsu.settings.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import org.koitharu.kotatsu.core.model.isNsfw
import org.koitharu.kotatsu.core.util.ext.printStackTraceDebug
import org.koitharu.kotatsu.history.data.HistoryRepository
import org.koitharu.kotatsu.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga
import javax.inject.Inject

private const val COVER_COUNT = 3
private const val LOOK_AT = 12
private const val TILT = 11f

private val HeroColor = Color(0xFF103E4A)

/** The covers that stand at the head of the release notes: the reader's own, none of them adult. */
@HiltViewModel
class ReleaseCoversViewModel @Inject constructor(
	historyRepository: HistoryRepository,
) : ViewModel() {

	val covers: StateFlow<List<Manga>> = flow {
		emit(historyRepository.getList(0, LOOK_AT).filterNot { it.isNsfw() }.take(COVER_COUNT))
	}
		.catch { it.printStackTraceDebug() }
		.flowOn(Dispatchers.Default)
		.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
}

/** The first heading of release notes, which names what the release is about. */
internal fun releaseHeadline(notes: String): String? = notes.lineSequence()
	.map { it.trim() }
	.firstOrNull { it.startsWith("#") }
	?.trimStart('#')
	?.replace("*", "")
	?.trim()
	?.takeIf { it.isNotEmpty() }

@Composable
internal fun ReleaseHero(title: String, text: String?, covers: List<Manga>, modifier: Modifier = Modifier) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(40.dp),
		color = HeroColor,
		contentColor = Color.White,
	) {
		Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
			if (covers.isNotEmpty()) {
				CoverFan(covers)
			}
			Text(
				text = title,
				modifier = Modifier.semantics { heading() },
				style = MaterialTheme.typography.headlineSmall,
			)
			if (text != null) {
				Text(text, style = MaterialTheme.typography.bodyMedium)
			}
		}
	}
}

@Composable
private fun CoverFan(covers: List<Manga>) {
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.height(200.dp),
		contentAlignment = Alignment.Center,
	) {
		// The side covers are drawn first, so that the first one lies on top of them
		covers.getOrNull(1)?.let { FanCover(it, Modifier.offset(x = (-76).dp, y = 8.dp).rotate(-TILT)) }
		covers.getOrNull(2)?.let { FanCover(it, Modifier.offset(x = 76.dp, y = 8.dp).rotate(TILT)) }
		FanCover(covers.first(), Modifier)
	}
}

@Composable
private fun FanCover(manga: Manga, modifier: Modifier) {
	Cover(
		manga = manga,
		coverUrl = manga.coverUrl,
		modifier = modifier
			.size(width = 124.dp, height = 178.dp)
			.clip(RoundedCornerShape(22.dp)),
	)
}
