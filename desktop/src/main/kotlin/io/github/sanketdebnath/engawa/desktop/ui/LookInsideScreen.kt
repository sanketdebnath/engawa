package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.look_inside
import io.github.sanketdebnath.engawa.desktop.resources.open_website
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.favourites.ui.categories.CoverFan
import io.github.sanketdebnath.engawa.settings.sources.catalog.PreviewName
import io.github.sanketdebnath.engawa.settings.sources.catalog.PreviewVersions
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourcePreview
import io.github.sanketdebnath.engawa.ui.resources.catalogue_add_named
import io.github.sanketdebnath.engawa.ui.resources.source_browse
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** What a source shows right now, before it is added. */
@Composable
fun LookInsideScreen(page: Page.LookInside, library: Library, state: WindowState) {
	val catalogue by page.catalogue.content.collectAsState()
	val site = catalogue?.sections.orEmpty().flatMap { it.sites }
		.find { site -> site.versions.any { it.source == page.source } }
		?: page.site
	val version = site.versions.find { it.source == page.source } ?: site.versions.first()
	LaunchedEffect(page.source) {
		val source = page.source
		// A website that failed gets another chance when the reader comes back to it
		if (page.previews[source]?.takeIf { it.error == null } == null) {
			page.previews[source] = library.discovery.previewOf(source)
		}
	}
	val preview = page.previews[page.source] ?: SourcePreview(covers = null)
	Box(Modifier.fillMaxSize()) {
		Column(Modifier.fillMaxSize().padding(start = RailWidth + 28.dp, top = TitleBarHeight + 16.dp, end = 36.dp)) {
			PageHeader(stringResource(Res.string.look_inside), state)
			Row(
				Modifier.fillMaxSize().padding(top = 16.dp, bottom = 24.dp),
				horizontalArrangement = Arrangement.spacedBy(40.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				PreviewCard(page.source, preview, Modifier.weight(1f).fillMaxHeight())
				Column(
					Modifier.weight(1f).verticalScroll(rememberScrollState()),
					verticalArrangement = Arrangement.spacedBy(28.dp),
				) {
					PreviewName(site, version, preview)
					if (site.versions.size > 1) {
						PreviewVersions(site, version, maxWidth = 520.dp) { page.source = it.source }
					}
					Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
						val website = remember(page.source) { library.discovery.websiteOf(page.source)?.let(::webAddress) }
						website?.let {
							TonalButton(
								stringResource(Res.string.open_website), icon = null, { openWebsite(it) }, Modifier.height(64.dp),
							)
						}
						val button = Modifier.weight(1f, fill = false).widthIn(min = 200.dp)
						if (version.isAdded || version.source.isBroken || catalogue?.canChange == false) {
							PrimaryButton(
								stringResource(SharedRes.string.source_browse, site.id.title),
								{ state.openPage(Page.Source(version.source)) },
								button,
							)
						} else {
							PrimaryButton(
								stringResource(SharedRes.string.catalogue_add_named, site.id.title),
								{ page.catalogue.setAdded(version.source, true) },
								button,
							)
						}
					}
				}
			}
		}
		Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)) {
			Messages(page.catalogue.onActionDone, page.catalogue.onError)
		}
	}
}

@Composable
private fun PreviewCard(source: ParserMangaSource, preview: SourcePreview, modifier: Modifier) = BoxWithConstraints(
	modifier.background(source.cardColor(), RoundedCornerShape(40.dp)),
	contentAlignment = Alignment.Center,
) {
	val covers = preview.covers
	if (covers.isNullOrEmpty()) {
		SourceMark(source, 128.dp, background = Color.White.copy(alpha = 0.14f))
	} else {
		val coverWidth = min(maxWidth * 0.42f, maxHeight * 0.6f * COVER_RATIO)
		CoverFan(covers, coverWidth, COVER_RATIO, sideDrop = 18.dp, cornerRadius = 28.dp)
	}
}
