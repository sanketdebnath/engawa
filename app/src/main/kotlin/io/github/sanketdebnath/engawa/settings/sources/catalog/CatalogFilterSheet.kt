package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayName
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import org.jetbrains.compose.resources.stringResource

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
			LanguageSection(languages, filter.locale)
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
						title = stringResource(type.titleRes),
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
		// The title of the sheet already names it
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			languages.forEachIndexed { index, language ->
				val isSelected = language.locale == current
				val total = pluralStringResource(R.plurals.catalogue_count, language.total, language.total)
				ActionRow(
					title = language.locale?.toLocale().getDisplayName(context),
					support = if (isSelected && language.working < language.total) {
						stringResource(R.string.catalogue_count_working, total, language.working)
					} else {
						total
					},
					corners = Corners.column(index, languages.size, 26.dp),
					onClick = { viewModel.setLocale(language.locale) },
					modifier = Modifier.semantics { selected = isSelected },
					trailing = { RadioMark(isSelected) },
				)
			}
		}
	}

	@Composable
	private fun RadioMark(isSelected: Boolean) {
		val colors = MaterialTheme.colorScheme
		Box(
			modifier = Modifier
				.size(22.dp)
				.background(if (isSelected) colors.onSurface else Color.Transparent, CircleShape)
				.border(2.dp, if (isSelected) colors.onSurface else colors.onSurfaceVariant, CircleShape),
			contentAlignment = Alignment.Center,
		) {
			if (isSelected) {
				Icon(
					painter = painterResource(R.drawable.ic_check),
					contentDescription = null,
					modifier = Modifier.size(16.dp),
					tint = colors.surface,
				)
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
