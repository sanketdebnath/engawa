package io.github.sanketdebnath.engawa.settings.tracker.categories

import android.os.Bundle
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.favourites.ui.categories.CategoryTile

@AndroidEntryPoint
class TrackerCategoriesConfigSheet : ComposeSheet() {

	private val viewModel by viewModels<TrackerCategoriesConfigViewModel>()

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(binding.composeView, this))
	}

	@Composable
	override fun Content() {
		val categories by viewModel.content.collectAsStateWithLifecycle()
		SheetScaffold(
			title = stringResource(R.string.check_these_categories),
			footer = {
				PrimaryButton(
					title = stringResource(R.string.done),
					onClick = { dismiss() },
					modifier = Modifier.fillMaxWidth(),
				)
			},
		) {
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				categories.entries.chunked(2).forEach { row ->
					Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
						row.forEach { (category, covers) ->
							key(category.id) {
								val isChecked = category.isTrackingEnabled
								CategoryTile(
									title = category.title,
									mangaCount = covers.size,
									covers = covers,
									isSelected = false,
									onClick = { viewModel.toggleItem(category) },
									modifier = Modifier
										.weight(1f)
										.then(if (isChecked) Modifier.checkedBorder() else Modifier)
										.semantics {
											role = Role.Checkbox
											toggleableState = ToggleableState(isChecked)
										},
									handle = if (isChecked) {
										{
											Icon(
												painter = painterResource(R.drawable.ic_check_circle),
												contentDescription = null,
												modifier = Modifier.padding(end = 12.dp),
											)
										}
									} else {
										null
									},
								)
							}
						}
						if (row.size == 1) {
							Spacer(Modifier.weight(1f))
						}
					}
				}
			}
		}
	}

	@Composable
	private fun Modifier.checkedBorder() = border(3.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(34.dp))
}
