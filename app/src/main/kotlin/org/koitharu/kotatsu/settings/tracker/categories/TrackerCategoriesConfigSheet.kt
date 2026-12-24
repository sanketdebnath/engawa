package org.koitharu.kotatsu.settings.tracker.categories

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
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
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.ui.compose.ComposeBinding
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.RowTitleStyle
import org.koitharu.kotatsu.core.ui.compose.SheetScaffold
import org.koitharu.kotatsu.core.util.ext.observeEvent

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
		val colors = MaterialTheme.colorScheme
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
			Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
				categories.forEachIndexed { index, category ->
					key(category.id) {
						val isChecked = category.isTrackingEnabled
						PressableSurface(
							onClick = { viewModel.toggleItem(category) },
							corners = Corners.column(index, categories.size, 26.dp),
							color = if (isChecked) colors.onSurface else colors.surfaceContainerHigh,
							contentColor = if (isChecked) colors.surface else colors.onSurface,
							modifier = Modifier
								.fillMaxWidth()
								.semantics {
									role = Role.Checkbox
									toggleableState = ToggleableState(isChecked)
								},
						) {
							Row(
								modifier = Modifier
									.heightIn(min = 60.dp)
									.padding(horizontal = 16.dp, vertical = 11.dp),
								horizontalArrangement = Arrangement.spacedBy(14.dp),
								verticalAlignment = Alignment.CenterVertically,
							) {
								Text(
									text = category.title,
									modifier = Modifier.weight(1f),
									style = RowTitleStyle,
								)
								if (isChecked) {
									Icon(painterResource(R.drawable.ic_check), contentDescription = null)
								}
							}
						}
					}
				}
			}
		}
	}
}
