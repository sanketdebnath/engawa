package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.languageName
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.catalogue_broken
import io.github.sanketdebnath.engawa.ui.resources.catalogue_broken_hide
import io.github.sanketdebnath.engawa.ui.resources.catalogue_broken_hint
import io.github.sanketdebnath.engawa.ui.resources.catalogue_broken_show
import io.github.sanketdebnath.engawa.ui.resources.catalogue_nothing_hint
import io.github.sanketdebnath.engawa.ui.resources.catalogue_section_versions_hint
import io.github.sanketdebnath.engawa.ui.resources.catalogue_working
import io.github.sanketdebnath.engawa.ui.resources.catalogue_working_in
import io.github.sanketdebnath.engawa.ui.resources.catalogue_working_many
import io.github.sanketdebnath.engawa.ui.resources.ic_eye_off
import io.github.sanketdebnath.engawa.ui.resources.no_manga_sources_found
import io.github.sanketdebnath.engawa.ui.resources.nothing_found
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

interface CatalogSiteListener {

	fun onSiteClick(site: CatalogSite)

	fun onAddClick(site: CatalogSite)

	fun onBrokenShownChange(isShown: Boolean)
}

/** @param locale null for every language, empty for the sources that have many */
@Composable
fun workingCountText(count: Int, locale: String?): String = when {
	locale == null -> pluralStringResource(Res.plurals.catalogue_working, count, count)
	locale.isEmpty() -> pluralStringResource(Res.plurals.catalogue_working_many, count, count)
	else -> pluralStringResource(Res.plurals.catalogue_working_in, count, count, locale.toLocale().languageName())
}

fun LazyGridScope.catalogSections(
	state: CatalogState,
	filter: SourcesCatalogFilter,
	isSearch: Boolean,
	listener: CatalogSiteListener,
) {
	if (state.workingCount == 0) {
		wideItem("empty") { NothingFound(isSearch) }
	}
	for (section in state.sections) {
		if (section.kind != CatalogSectionKind.BROKEN) {
			siteSection(section, state.canChange, filter.locale, listener)
		}
	}
	if (state.brokenCount > 0) {
		wideItem("broken") {
			BrokenSwitch(state.brokenCount, filter.isBrokenShown, listener::onBrokenShownChange)
		}
		state.sections.find { it.kind == CatalogSectionKind.BROKEN }?.let {
			siteSection(it, canChange = false, filter.locale, listener)
		}
	}
}

fun LazyGridScope.wideItem(key: String, content: @Composable () -> Unit) {
	item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }
}

private fun LazyGridScope.siteSection(
	section: CatalogSection,
	canChange: Boolean,
	locale: String?,
	listener: CatalogSiteListener,
) {
	val kind = section.kind
	wideItem("title_${kind.name}") {
		Column(Modifier.padding(top = 14.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
			SectionTitle(stringResource(kind.title))
			if (kind == CatalogSectionKind.SEVERAL_VERSIONS && canChange) {
				Text(
					text = stringResource(Res.string.catalogue_section_versions_hint),
					modifier = Modifier.padding(horizontal = 2.dp),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
	items(
		items = section.sites,
		// A site can have working and broken versions, which are in different sections
		key = { site -> "${kind.name}/${site.id.name}/${site.id.title}" },
		contentType = { "site" },
	) { site ->
		SiteTile(
			site = site,
			source = site.versionFor(locale).source,
			isBroken = kind == CatalogSectionKind.BROKEN,
			canChange = canChange,
			onOpen = { listener.onSiteClick(site) },
			onAdd = { listener.onAddClick(site) },
		)
	}
}

@Composable
private fun NothingFound(isSearch: Boolean) {
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 32.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Text(stringResource(Res.string.nothing_found), style = MaterialTheme.typography.headlineSmall)
		Text(
			text = stringResource(
				if (isSearch) Res.string.no_manga_sources_found else Res.string.catalogue_nothing_hint,
			),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
private fun BrokenSwitch(count: Int, isShown: Boolean, onChange: (Boolean) -> Unit) {
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.padding(top = 14.dp),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
			Row(
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Icon(painterResource(Res.drawable.ic_eye_off), contentDescription = null)
				Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
					Text(
						text = pluralStringResource(Res.plurals.catalogue_broken, count, count),
						style = MaterialTheme.typography.titleSmall,
					)
					Text(
						text = stringResource(Res.string.catalogue_broken_hint),
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
			}
			TonalButton(
				title = stringResource(
					if (isShown) Res.string.catalogue_broken_hide else Res.string.catalogue_broken_show,
				),
				onClick = { onChange(!isShown) },
			)
		}
	}
}
