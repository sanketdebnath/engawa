package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold

@AndroidEntryPoint
class CatalogFilterSheet : ComposeSheet() {

	private val viewModel by activityViewModels<SourcesCatalogHiltViewModel>()

	@Composable
	override fun Content() {
		val state by viewModel.content.collectAsStateWithLifecycle()
		val count = state?.workingCount ?: 0
		SheetScaffold(
			title = stringResource(R.string.catalogue_language_kind),
			footer = {
				PrimaryButton(
					title = pluralStringResource(R.plurals.catalogue_show, count, count),
					onClick = ::dismiss,
					modifier = Modifier.fillMaxWidth(),
				)
			},
		) {
			CatalogFilterSections(viewModel)
		}
	}

	companion object {

		private const val TAG = "catalog_filter"

		fun show(fragmentManager: FragmentManager) {
			if (!fragmentManager.isStateSaved && fragmentManager.findFragmentByTag(TAG) == null) {
				CatalogFilterSheet().show(fragmentManager, TAG)
			}
		}
	}
}
