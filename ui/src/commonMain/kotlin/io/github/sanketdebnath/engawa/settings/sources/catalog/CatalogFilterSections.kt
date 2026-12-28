package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.ui.compose.languageName
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.catalogue_count
import io.github.sanketdebnath.engawa.ui.resources.catalogue_count_working
import io.github.sanketdebnath.engawa.ui.resources.catalogue_kind
import io.github.sanketdebnath.engawa.ui.resources.catalogue_new_only
import io.github.sanketdebnath.engawa.ui.resources.catalogue_new_only_hint
import io.github.sanketdebnath.engawa.ui.resources.ic_check
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The language and the kinds that the catalogue shows. Lays out nothing around them. */
@Composable
fun CatalogFilterSections(viewModel: SourcesCatalogViewModel) {
	val filter by viewModel.appliedFilter.collectAsState()
	val languages by viewModel.languages.collectAsState()
	val hasNewSources by viewModel.hasNewSources.collectAsState()
	LanguageSection(languages, filter.locale, viewModel::setLocale)
	KindSection(viewModel, filter)
	if (hasNewSources) {
		SwitchRow(
			title = stringResource(Res.string.catalogue_new_only),
			support = stringResource(Res.string.catalogue_new_only_hint),
			isChecked = filter.isNewOnly,
			corners = Corners(26.dp),
			onChange = viewModel::setNewOnly,
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KindSection(viewModel: SourcesCatalogViewModel, filter: SourcesCatalogFilter) {
	val types by viewModel.contentTypes.collectAsState()
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(stringResource(Res.string.catalogue_kind))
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
					icon = if (isSelected) painterResource(Res.drawable.ic_check) else null,
				)
			}
		}
	}
}

@Composable
private fun LanguageSection(languages: List<CatalogLanguage>, current: String?, onChoose: (String?) -> Unit) {
	// The title above already names it
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		languages.forEachIndexed { index, language ->
			val isSelected = language.locale == current
			val total = pluralStringResource(Res.plurals.catalogue_count, language.total, language.total)
			ActionRow(
				title = language.locale?.toLocale().languageName(),
				support = if (isSelected && language.working < language.total) {
					stringResource(Res.string.catalogue_count_working, total, language.working)
				} else {
					total
				},
				corners = Corners.column(index, languages.size, 26.dp),
				onClick = { onChoose(language.locale) },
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
				painter = painterResource(Res.drawable.ic_check),
				contentDescription = null,
				modifier = Modifier.size(16.dp),
				tint = colors.surface,
			)
		}
	}
}
