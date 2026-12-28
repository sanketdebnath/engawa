package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.BottomActions
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.GLASS_FILL_OVER_PAGES
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.LocalGlassFill
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.favourites.ui.categories.CoverFan
import io.github.sanketdebnath.engawa.library.ui.HeaderButton

private const val COVER_RATIO = 156f / 224f

/** More versions than this are folded away behind a chip that names how many there are. */
private const val VERSIONS_SHOWN = 6

interface SourcePreviewListener {

	fun onPreviewClose()

	fun onVersionClick(version: CatalogSource)

	fun onBrowseClick(version: CatalogSource)

	fun onWebsiteClick(version: CatalogSource)

	fun onAddVersionClick(version: CatalogSource)
}

/** What a source shows right now, before it is added. */
@Composable
fun SourcePreviewScreen(
	site: CatalogSite,
	version: CatalogSource,
	preview: SourcePreview,
	canAdd: Boolean,
	listener: SourcePreviewListener,
) {
	BackHandler(onBack = listener::onPreviewClose)
	val focusManager = LocalFocusManager.current
	LaunchedEffect(focusManager) { focusManager.clearFocus() }
	Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
		Column(Modifier.navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
			Column(
				modifier = Modifier
					.weight(1f)
					.glassSource()
					.verticalScroll(rememberScrollState()),
			) {
				Hero(site, version, preview, listener)
				Column(
					modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
					verticalArrangement = Arrangement.spacedBy(22.dp),
				) {
					Name(site, version, preview)
					if (site.versions.size > 1) {
						Versions(site, version, listener::onVersionClick)
					}
				}
			}
			BottomActions {
				TonalButton(stringResource(R.string.sheet_track_website), { listener.onWebsiteClick(version) })
				if (canAdd && !version.isAdded) {
					PrimaryButton(
						title = stringResource(R.string.catalogue_add_named, site.id.title),
						onClick = { listener.onAddVersionClick(version) },
						modifier = Modifier.weight(1f),
					)
				} else {
					PrimaryButton(
						title = stringResource(R.string.source_browse, site.id.title),
						onClick = { listener.onBrowseClick(version) },
						modifier = Modifier.weight(1f),
					)
				}
			}
		}
		Box(Modifier.safeDrawingPadding().padding(12.dp)) {
			CompositionLocalProvider(LocalGlassFill provides GLASS_FILL_OVER_PAGES) {
				GlassSurface(CircleShape) {
					HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = listener::onPreviewClose)
				}
			}
		}
	}
}

@Composable
private fun Hero(
	site: CatalogSite,
	version: CatalogSource,
	preview: SourcePreview,
	listener: SourcePreviewListener,
) = Surface(
	modifier = Modifier
		.fillMaxWidth()
		.clickable(
			onClickLabel = stringResource(R.string.catalogue_look_inside, site.id.title),
			role = Role.Button,
			onClick = { listener.onBrowseClick(version) },
		),
	shape = RoundedCornerShape(bottomStart = 48.dp, bottomEnd = 48.dp),
	color = version.source.cardColor(),
	contentColor = Color.White,
) {
	Box(
		modifier = Modifier
			.statusBarsPadding()
			.heightIn(min = 370.dp),
		contentAlignment = Alignment.Center,
	) {
		val covers = preview.covers
		if (covers.isNullOrEmpty()) {
			SourceMark(version.source, 120.dp, background = Color.White.copy(alpha = 0.16f))
		} else {
			CoverFan(covers,coverWidth = 156.dp, COVER_RATIO, sideDrop = 14.dp, cornerRadius = 25.dp)
		}
	}
}

@Composable
private fun Name(site: CatalogSite, version: CatalogSource, preview: SourcePreview) = Row(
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
				covers == null -> stringResource(R.string.loading_)
				error != null -> error.getDisplayMessage(LocalResources.current)
				covers.isEmpty() ->stringResource(R.string.nothing_found)
				else -> stringResource(R.string.catalogue_shows_now)
			},
			modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
private fun Versions(site: CatalogSite, chosen: CatalogSource, onClick: (CatalogSource) -> Unit) {
	var isUnfolded by rememberSaveable { mutableStateOf(false) }
	// The one chosen at first leads, so that it is never folded away. Later choices must not move the chips
	val first = remember(site.id) { chosen.source }
	val versions = site.versions.sortedByDescending { it.source == first }
	val shown = if (isUnfolded || versions.size <= VERSIONS_SHOWN) versions else versions.take(VERSIONS_SHOWN - 1)
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(stringResource(R.string.catalogue_add_it_in))
		FlowRow(
			modifier = Modifier
				.widthIn(max = 480.dp)
				.selectableGroup(),
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			for (version in shown) {
				ChoiceChip(
					title = versionName(version.source, site.id, site.versions),
					isSelected = version.source == chosen.source,
					onClick = { onClick(version) },
					icon = if (version.isAdded) R.drawable.ic_check else 0,
				)
			}
			if (shown.size < versions.size) {
				ChoiceChip(
					title = stringResource(R.string.catalogue_more_versions, versions.size - shown.size),
					isSelected = null,
					onClick = { isUnfolded = true },
				)
			}
		}
	}
}
