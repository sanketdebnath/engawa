package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.errorText
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.catalogue_add_it_in
import io.github.sanketdebnath.engawa.ui.resources.catalogue_more_versions
import io.github.sanketdebnath.engawa.ui.resources.catalogue_shows_now
import io.github.sanketdebnath.engawa.ui.resources.ic_check
import io.github.sanketdebnath.engawa.ui.resources.loading_
import io.github.sanketdebnath.engawa.ui.resources.nothing_found
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** More versions than this are folded away behind a chip that names how many there are. */
private const val VERSIONS_SHOWN = 6

@Composable
fun PreviewName(site: CatalogSite, version: CatalogSource, preview: SourcePreview) = Row(
	horizontalArrangement = Arrangement.spacedBy(14.dp),
	verticalAlignment = Alignment.CenterVertically,
) {
	SourceMark(version.source, 60.dp)
	Column(Modifier.weight(1f)) {
		Text(site.id.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
		val covers = preview.covers
		val error = preview.error
		Text(
			text = when {
				covers == null -> stringResource(Res.string.loading_)
				error != null -> errorText(error)
				covers.isEmpty() -> stringResource(Res.string.nothing_found)
				else -> stringResource(Res.string.catalogue_shows_now)
			},
			modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreviewVersions(site: CatalogSite, chosen: CatalogSource, maxWidth: Dp, onClick: (CatalogSource) -> Unit) {
	var isUnfolded by rememberSaveable { mutableStateOf(false) }
	// The one chosen at first leads, so that it is never folded away. Later choices must not move the chips
	val first = remember(site.id) { chosen.source }
	val versions = site.versions.sortedByDescending { it.source == first }
	val shown = if (isUnfolded || versions.size <= VERSIONS_SHOWN) versions else versions.take(VERSIONS_SHOWN - 1)
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(stringResource(Res.string.catalogue_add_it_in))
		FlowRow(
			modifier = Modifier
				.widthIn(max = maxWidth)
				.selectableGroup(),
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			for (version in shown) {
				ChoiceChip(
					title = versionName(version.source, site.id, site.versions),
					isSelected = version.source == chosen.source,
					onClick = { onClick(version) },
					icon = if (version.isAdded) painterResource(Res.drawable.ic_check) else null,
				)
			}
			if (shown.size < versions.size) {
				ChoiceChip(
					title = stringResource(Res.string.catalogue_more_versions, versions.size - shown.size),
					isSelected = null,
					onClick = { isUnfolded = true },
				)
			}
		}
	}
}
