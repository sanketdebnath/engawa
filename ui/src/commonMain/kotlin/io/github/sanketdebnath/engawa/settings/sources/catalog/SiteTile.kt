package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.languageName
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.add
import io.github.sanketdebnath.engawa.ui.resources.catalogue_add_named
import io.github.sanketdebnath.engawa.ui.resources.catalogue_added
import io.github.sanketdebnath.engawa.ui.resources.catalogue_added_some
import io.github.sanketdebnath.engawa.ui.resources.catalogue_languages
import io.github.sanketdebnath.engawa.ui.resources.catalogue_look_inside
import io.github.sanketdebnath.engawa.ui.resources.catalogue_many_languages
import io.github.sanketdebnath.engawa.ui.resources.catalogue_remove_named
import io.github.sanketdebnath.engawa.ui.resources.ic_check
import io.github.sanketdebnath.engawa.ui.resources.source_summary_pattern
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

/** @param source the version to look into and to take the colour from */
@Composable
fun SiteTile(
	site: CatalogSite,
	source: ParserMangaSource,
	isBroken: Boolean,
	canChange: Boolean,
	onOpen: () -> Unit,
	onAdd: () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	val lookInside = stringResource(Res.string.catalogue_look_inside, site.id.title)
	PressableSurface(
		onClick = onOpen,
		corners = Corners(30.dp),
		color = colors.surfaceContainerLow,
		contentColor = colors.onSurface,
		modifier = Modifier.semantics {
			onClick(label = lookInside) {
				onOpen()
				true
			}
		},
	) {
		Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
			SourceMark(
				source = source,
				size = 64.dp,
				background = if (isBroken) colors.surfaceContainerHigh else source.cardColor(),
				textColor = if (isBroken) colors.onSurfaceVariant else Color.White,
			)
			Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(
					text = site.id.title,
					style = MaterialTheme.typography.titleSmall.copy(fontSize = 17.sp),
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
				Text(
					text = summaryOf(site, source),
					style = MaterialTheme.typography.bodyMedium,
					color = colors.onSurfaceVariant,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
			}
			if (canChange) {
				AddButton(site, onAdd)
			}
		}
	}
}

/** Two versions can share a language, such as Spanish and Latin American Spanish. Their titles differ. */
@Composable
fun versionName(source: ParserMangaSource, siteId: SiteId, versions: List<CatalogSource>): String {
	val language = source.locale.toLocale().languageName()
	return if (versions.count { it.source.locale == source.locale } == 1) {
		language
	} else {
		source.title.removePrefix(siteId.title).trim().removeSurrounding("(", ")").ifEmpty { language }
	}
}

@Composable
private fun summaryOf(site: CatalogSite, source: ParserMangaSource): String {
	val languages = when {
		site.hasManyLanguages -> stringResource(Res.string.catalogue_many_languages)
		site.versions.size > 1 -> pluralStringResource(
			Res.plurals.catalogue_languages,
			site.versions.size,
			site.versions.size,
		)

		else -> source.locale.toLocale().languageName()
	}
	return if (source.contentType == ContentType.MANGA) {
		languages
	} else {
		stringResource(Res.string.source_summary_pattern, stringResource(source.contentType.titleRes), languages)
	}
}

@Composable
private fun AddButton(site: CatalogSite, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val addedCount = site.versions.count { it.isAdded }
	val isAdded = addedCount > 0
	val isSingle = site.versions.size == 1
	val label = stringResource(
		if (isSingle && isAdded) Res.string.catalogue_remove_named else Res.string.catalogue_add_named,
		site.id.title,
	)
	PressableSurface(
		onClick = onClick,
		corners = Corners(24.dp),
		color = if (isAdded) colors.onSurface else colors.secondaryContainer,
		contentColor = if (isAdded) colors.surface else colors.onSurface,
		modifier = Modifier
			.fillMaxWidth()
			.semantics {
				contentDescription = label
				toggleableState = ToggleableState(isAdded)
			},
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 48.dp)
				.padding(horizontal = 12.dp, vertical = 6.dp),
			horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (isAdded) {
				Icon(painterResource(Res.drawable.ic_check), contentDescription = null, Modifier.size(20.dp))
			}
			Text(
				text = when {
					!isAdded -> stringResource(Res.string.add)
					isSingle -> stringResource(Res.string.catalogue_added)
					else -> stringResource(Res.string.catalogue_added_some, addedCount, site.versions.size)
				},
				style = MaterialTheme.typography.labelLarge,
			)
		}
	}
}
