package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.stats.domain.StatsData
import io.github.sanketdebnath.engawa.stats.domain.StatsPeriod
import io.github.sanketdebnath.engawa.stats.ui.ClearStatsDialog
import io.github.sanketdebnath.engawa.stats.ui.StatsContent
import io.github.sanketdebnath.engawa.stats.ui.StatsListener
import io.github.sanketdebnath.engawa.stats.ui.StatsSizes
import io.github.sanketdebnath.engawa.stats.ui.StatsState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.back
import io.github.sanketdebnath.engawa.ui.resources.clear_stats
import io.github.sanketdebnath.engawa.ui.resources.ic_arrow_back
import io.github.sanketdebnath.engawa.ui.resources.ic_delete_all
import io.github.sanketdebnath.engawa.ui.resources.stats_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koitharu.kotatsu.parsers.model.Manga

private val HeaderTop = TitleBarHeight + 16.dp

/** How long was read, and what. */
@Composable
fun StatisticsScreen(library: Library, state: WindowState) {
	val scope = rememberCoroutineScope()
	val categories by remember(library) { library.categories }.collectAsState(initial = emptyList())
	var chosenPeriod by remember { mutableStateOf(StatsPeriod.WEEK) }
	var chosenCategories by remember { mutableStateOf(emptySet<Long>()) }
	var data by remember { mutableStateOf<StatsData?>(null) }
	var isClearing by remember { mutableStateOf(false) }
	LaunchedEffect(chosenPeriod, chosenCategories) { data = library.stats.load(chosenPeriod, chosenCategories) }
	val listener = remember(library, state) {
		object : StatsListener {
			override fun onBack() {
				state.goBack()
			}

			override fun onPeriodClick(period: StatsPeriod) {
				chosenPeriod = period
			}

			override fun onCategoryClick(id: Long, isChecked: Boolean) {
				chosenCategories = if (isChecked) chosenCategories + id else chosenCategories - id
			}

			override fun onMangaClick(manga: Manga) = state.showInHistory(manga.id)

			override fun onClearClick() {
				scope.launch {
					library.stats.clearStats()
					data = StatsData()
				}
			}

			// The window has no switch for counting yet
			override fun onEnableClick() = Unit
		}
	}
	Box(Modifier.fillMaxSize().padding(start = RailWidth + 28.dp, end = 36.dp)) {
		Row(
			Modifier.padding(top = HeaderTop).fillMaxWidth().offset(x = (-12).dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			RoundButton(vectorResource(Res.drawable.ic_arrow_back), stringResource(Res.string.back), listener::onBack)
			Text(
				stringResource(Res.string.stats_title),
				modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
				style = MaterialTheme.typography.headlineLarge,
			)
			RoundButton(
				vectorResource(Res.drawable.ic_delete_all),
				stringResource(Res.string.clear_stats),
				onClick = { isClearing = true },
				modifier = Modifier.offset(x = 12.dp),
			)
		}
	}
	Box(Modifier.fillMaxSize().padding(start = RailWidth + 12.dp, top = HeaderTop + 64.dp, end = 20.dp)) {
		StatsContent(
			state = StatsState(data, chosenPeriod, categories, chosenCategories, isLoading = data == null, isEnabled = true),
			listener = listener,
			large = StatsSizes.WINDOW,
		)
	}
	if (isClearing) {
		ClearStatsDialog(listener::onClearClick) { isClearing = false }
	}
}
