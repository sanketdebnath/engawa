package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayName
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

/** Two versions can share a language, such as Spanish and Latin American Spanish. Their titles differ. */
@Composable
internal fun versionName(source: ParserMangaSource, siteId: SiteId, versions: List<CatalogSource>): String {
	val language = source.locale.toLocale().getDisplayName(LocalContext.current)
	return if (versions.count { it.source.locale == source.locale } == 1) {
		language
	} else {
		source.title.removePrefix(siteId.title).trim().removeSurrounding("(", ")").ifEmpty { language }
	}
}

/** The language versions of one site. Each can be looked into before it is added. */
@AndroidEntryPoint
class SiteLanguagesSheet : ComposeSheet() {

	private val viewModel by activityViewModels<SourcesCatalogViewModel>()

	@Composable
	override fun Content() {
		val state by viewModel.content.collectAsStateWithLifecycle()
		val siteId = SiteId(
			name = requireArguments().getString(ARG_NAME).orEmpty(),
			title = requireArguments().getString(ARG_TITLE).orEmpty(),
		)
		val site = state?.sections
			?.filterNot { it.kind == CatalogSectionKind.BROKEN }
			?.firstNotNullOfOrNull { section -> section.sites.find { it.id == siteId } }
		val isGone = state != null && site == null
		LaunchedEffect(isGone) {
			if (isGone) {
				dismissAllowingStateLoss()
			}
		}
		SheetScaffold(title = stringResource(R.string.catalogue_add_in, siteId.title)) {
			Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
				val versions = site?.versions.orEmpty()
				versions.forEachIndexed { index, version ->
					VersionRow(
						version = version,
						name = versionName(version.source, siteId, versions),
						corners = Corners.column(index, versions.size, 26.dp),
					)
				}
			}
		}
	}

	@Composable
	private fun VersionRow(version: CatalogSource, name: String, corners: Corners) {
		val colors = MaterialTheme.colorScheme
		PressableSurface(
			onClick = { viewModel.setAdded(version.source, !version.isAdded) },
			corners = corners,
			color = colors.surfaceContainerHigh,
			contentColor = colors.onSurface,
			modifier = Modifier.semantics { toggleableState = ToggleableState(version.isAdded) },
		) {
			Row(
				modifier = Modifier
					.heightIn(min = 60.dp)
					.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Icon(
					painter = painterResource(if (version.isAdded) R.drawable.ic_check else R.drawable.ic_add),
					contentDescription = null,
					modifier = Modifier.size(24.dp),
				)
				Column(Modifier.weight(1f)) {
					Text(name, style = MaterialTheme.typography.titleSmall)
					if (version.isAdded) {
						Text(
							text = stringResource(R.string.catalogue_added),
							style = MaterialTheme.typography.bodyMedium,
							color = colors.onSurfaceVariant,
						)
					}
				}
				HeaderButton(
					icon = R.drawable.ic_eye,
					label = stringResource(R.string.catalogue_look_inside, name),
					onClick = { router.openList(version.source, null, null) },
				)
			}
		}
	}

	companion object {

		private const val TAG = "site_languages"
		private const val ARG_NAME = "name"
		private const val ARG_TITLE = "title"

		fun show(fragmentManager: FragmentManager, siteId: SiteId) {
			if (!fragmentManager.isStateSaved && fragmentManager.findFragmentByTag(TAG) == null) {
				SiteLanguagesSheet().apply {
					arguments = bundleOf(ARG_NAME to siteId.name, ARG_TITLE to siteId.title)
				}.show(fragmentManager, TAG)
			}
		}
	}
}
