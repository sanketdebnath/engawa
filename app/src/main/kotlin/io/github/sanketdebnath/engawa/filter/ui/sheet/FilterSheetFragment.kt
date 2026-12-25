package io.github.sanketdebnath.engawa.filter.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import javax.inject.Inject

/** The filter of a list, as a sheet or as a pane beside the list on wide screens. */
@AndroidEntryPoint
class FilterSheetFragment : ComposeSheet() {

	@Inject
	lateinit var historyRepository: HistoryRepository

	@Composable
	override fun Content() {
		val genreCovers by produceState(emptyMap<String, List<Cover>>()) { value = historyRepository.getGenreCovers() }
		val filter = remember { FilterCoordinator.require(this) }
		val dialogs = remember { SavedFilterDialogs(requireContext(), filter) }
		val snapshot by remember { filter.observe() }.collectAsStateWithLifecycle(filter.snapshot())
		val savedFilters by filter.savedFilters.collectAsStateWithLifecycle()
		val canSave = snapshot.listFilter.isNotEmpty() && savedFilters.selectedItems.isEmpty()
		val sections: @Composable ColumnScope.() -> Unit = {
			FilterSections(
				filter = filter,
				selection = snapshot.listFilter,
				genreCovers = genreCovers,
				onAllGenresClick = { router.showTagsCatalogSheet(excludeMode = false) },
				onRenameClick = dialogs::rename,
			)
		}
		if (showsDialog) {
			SheetScaffold(
				title = stringResource(R.string.filter),
				footer = {
					Row(
						horizontalArrangement = Arrangement.spacedBy(6.dp),
						verticalAlignment = Alignment.CenterVertically,
					) {
						TonalButton(stringResource(R.string.save), { dialogs.save() }, isEnabled = canSave)
						PrimaryButton(
							title = stringResource(R.string.browse_show_results),
							onClick = ::dismiss,
							modifier = Modifier.weight(1f),
						)
					}
				},
				content = sections,
			)
		} else {
			FilterPane(canSave, onSaveClick = { dialogs.save() }, sections)
		}
	}
}

/** Changes show at once in the list beside the pane, so it needs no button to close it. */
@Composable
private fun FilterPane(canSave: Boolean, onSaveClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
	Surface(
		modifier = Modifier.fillMaxSize(),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Column {
			Column(
				modifier = Modifier
					.weight(1f)
					.verticalScroll(rememberScrollState())
					.padding(20.dp),
				verticalArrangement = Arrangement.spacedBy(20.dp),
			) {
				Text(
					text = stringResource(R.string.filter),
					modifier = Modifier.semantics { heading() },
					style = MaterialTheme.typography.titleLarge,
				)
				content()
			}
			Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp)) {
				TonalButton(stringResource(R.string.save), onSaveClick, Modifier.fillMaxWidth(), isEnabled = canSave)
			}
		}
	}
}
