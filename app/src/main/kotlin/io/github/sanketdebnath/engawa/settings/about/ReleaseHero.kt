package io.github.sanketdebnath.engawa.settings.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.favourites.ui.categories.CoverFan
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga
import javax.inject.Inject

private const val COVER_COUNT = 3
private const val LOOK_AT = 12
private const val COVER_RATIO = 124f / 178f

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

/** The notes without the heading that [releaseHeadline] already shows above them. */
internal fun releaseBody(notes: String): String {
	val text = notes.trim()
	return if (text.startsWith("#")) text.substringAfter('\n', "").trim() else text
}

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
				Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
					CoverFan(
						covers = covers.map { Cover(it.coverUrl, it.source.name) },
						coverWidth = 124.dp,
						coverRatio = COVER_RATIO,
						sideDrop = 8.dp,
						cornerRadius = 22.dp,
					)
				}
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