package org.koitharu.kotatsu.settings.sources.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.titleResId
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.ChoiceChip
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SectionTitle
import org.koitharu.kotatsu.core.ui.compose.SheetScaffold
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.core.util.ext.getDisplayName
import org.koitharu.kotatsu.core.util.ext.toLocale

@AndroidEntryPoint
class CatalogFilterSheet : ComposeSheet() {

	private val viewModel by activityViewModels<SourcesCatalogViewModel>()

	@Composable
	override fun Content() {
		val filter by viewModel.appliedFilter.collectAsStateWithLifecycle()
		val state by viewModel.content.collectAsStateWithLifecycle()
		val languages by viewModel.languages.collectAsStateWithLifecycle()
		val hasNewSources by viewModel.hasNewSources.collectAsStateWithLifecycle()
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
			KindSection(filter)
			if (hasNewSources) {
				SwitchRow(
					title = stringResource(R.string.catalogue_new_only),
					support = stringResource(R.string.catalogue_new_only_hint),
					isChecked = filter.isNewOnly,
					corners = Corners(26.dp),
					onChange = viewModel::setNewOnly,
				)
			}
			LanguageSection(languages, filter.locale)
		}
	}

	@Composable
	private fun KindSection(filter: SourcesCatalogFilter) {
		val types by viewModel.contentTypes.collectAsStateWithLifecycle()
		Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(stringResource(R.string.catalogue_kind))
			FlowRow(
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				for (type in types) {
					val isSelected = type in filter.types
					ChoiceChip(
						title = stringResource(type.titleResId),
						isSelected = isSelected,
						onClick = { viewModel.toggleContentType(type) },
						icon = if (isSelected) R.drawable.ic_check else 0,
					)
				}
			}
		}
	}

	@Composable
	private fun LanguageSection(languages: List<CatalogLanguage>, current: String?) {
		val context = LocalContext.current
		Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(stringResource(R.string.language))
			Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
				languages.forEachIndexed { index, language ->
					val isSelected = language.locale == current
					ActionRow(
						title = language.locale?.toLocale().getDisplayName(context),
						support = pluralStringResource(R.plurals.catalogue_count, language.count, language.count),
						corners = Corners.column(index, languages.size, 26.dp),
						onClick = { viewModel.setLocale(language.locale) },
						modifier = Modifier.semantics { selected = isSelected },
						trailing = {
							if (isSelected) {
								Icon(painterResource(R.drawable.ic_check), contentDescription = null)
							}
						},
					)
				}
			}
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
