package io.github.sanketdebnath.engawa.list.ui.config

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet

@AndroidEntryPoint
class ListConfigBottomSheet : ComposeSheet() {

	private val viewModel by viewModels<ListConfigViewModel>()

	@Composable
	override fun Content() {
		val state by viewModel.state.collectAsStateWithLifecycle()
		ListConfigContent(
			state = state,
			sortOrders = viewModel.sortOrders,
			onLookChange = viewModel::setLook,
			onGridSizeChange = viewModel::setGridSize,
			onSortOrderChange = viewModel::setSortOrder,
			onGroupedChange = viewModel::setGrouped,
			onQuickFilterChange = viewModel::setQuickFilter,
		)
	}
}
