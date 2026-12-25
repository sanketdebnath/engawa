package io.github.sanketdebnath.engawa.picker.ui.manga

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.fadeBehindButtons
import io.github.sanketdebnath.engawa.library.ui.CompactCoverRow
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.CoverTitle
import io.github.sanketdebnath.engawa.library.ui.DetailedCoverRow
import io.github.sanketdebnath.engawa.list.ui.model.MangaCompactListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaDetailedListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaGridModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel

private val MinCellWidth = 104.dp

/** Like the library grid, which keys its items by manga and so cannot show one twice. */
@Composable
fun PickerGrid(
	rows: List<PickerRow>,
	gridState: LazyGridState,
	gridScale: Float,
	contentPadding: PaddingValues,
	onClick: (MangaListModel) -> Unit,
) {
	LazyVerticalGrid(
		columns = GridCells.Adaptive(MinCellWidth * gridScale),
		modifier = Modifier.fadeBehindButtons(),
		state = gridState,
		contentPadding = contentPadding,
		horizontalArrangement = Arrangement.spacedBy(10.dp),
		verticalArrangement = Arrangement.spacedBy(
			if (rows.any { it is PickerRow.Item && it.model is MangaGridModel }) 18.dp else 6.dp,
		),
	) {
		items(
			items = rows,
			key = { it.key },
			span = { row ->
				val isCell = row is PickerRow.Item && row.model is MangaGridModel
				GridItemSpan(if (isCell) 1 else maxLineSpan)
			},
			contentType = { row -> if (row is PickerRow.Item) row.model::class else PickerRow.Header::class },
		) { row ->
			when (row) {
				is PickerRow.Header -> Text(
					text = row.header.getText(LocalContext.current)?.toString().orEmpty(),
					modifier = Modifier
						.padding(horizontal = 4.dp)
						.semantics { heading() },
					style = MaterialTheme.typography.titleSmall,
				)

				is PickerRow.Item -> when (val model = row.model) {
					is MangaGridModel -> PickerCover(model) { onClick(model) }
					is MangaCompactListModel -> CompactCoverRow(model, false, { onClick(model) }, {})
					is MangaDetailedListModel -> DetailedCoverRow(model, false, { onClick(model) }, {})
				}
			}
		}
	}
}

@Composable
private fun PickerCover(item: MangaListModel, onClick: () -> Unit) {
	Column(
		modifier = Modifier
			.clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
			.clickable(role = Role.Button, onClick = onClick),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Cover(
			item = item,
			modifier = Modifier
				.fillMaxWidth()
				.aspectRatio(30f / 43f)
				.clip(RoundedCornerShape(22.dp)),
			showTitleOnError = false,
		)
		CoverTitle(item.title)
	}
}
