package io.github.sanketdebnath.engawa.settings.sources

import android.os.Bundle
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.TriStateOption
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.settings.SettingsActivity
import io.github.sanketdebnath.engawa.settings.compose.ChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.DisabledRow
import io.github.sanketdebnath.engawa.settings.compose.KeepTogether
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.sources.manage.SourcesManageFragment
import org.jetbrains.compose.resources.stringResource

private const val MARKS_IN_CARD = 6

@AndroidEntryPoint
class SourcesSettingsFragment : SettingsPageFragment(R.string.settings_tile_sources) {

	private val viewModel by viewModels<SourcesSettingsViewModel>()

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(view, this))
	}

	@Composable
	override fun ColumnScope.Page() {
		ListGroup()
		TroubleGroup()
		AdultGroup()
		MoreGroup()
	}

	@Composable
	private fun ListGroup() {
		val order = settingOf(AppSettings.KEY_SOURCES_ORDER) { sourcesSortOrder }
		val isGrid = settingOf(AppSettings.KEY_SOURCES_GRID) { isSourcesGridMode }
		val isAllEnabled = settingOf(AppSettings.KEY_SOURCES_ENABLED_ALL) { isAllSourcesEnabled }
		val availableCount by viewModel.availableSourcesCount.collectAsStateWithLifecycle()
		val availableSummary = when {
			availableCount == 0 -> stringResource(R.string.all_sources_enabled)
			availableCount > 0 -> stringResource(R.string.available_d, availableCount)
			else -> null
		}
		ManageCard()
		val catalogModifier = Modifier.setting(AppSettings.KEY_SOURCES_CATALOG)
		if (isAllEnabled) {
			DisabledRow(stringResource(R.string.sources_catalog), availableSummary, Corners(26.dp), catalogModifier)
		} else {
			TonalButton(
				title = stringResource(R.string.source_add_many),
				onClick = { router.openSourcesCatalog() },
				modifier = catalogModifier.fillMaxWidth(),
				icon = R.drawable.ic_add,
			)
		}
		SettingsGroup(null) {
			row { corners ->
				ChoiceRow(
					title = stringResource(R.string.sort_order),
					items = SourcesSortOrder.entries,
					selected = order,
					nameOf = { stringResource(it.titleRes) },
					corners = corners,
					onSelect = { settings.sourcesSortOrder = it },
					modifier = Modifier.setting(AppSettings.KEY_SOURCES_ORDER),
				)
			}
			row { corners ->
				Toggle(R.string.show_in_grid_view, null, AppSettings.KEY_SOURCES_GRID, isGrid, corners)
			}
		}
	}

	/** The added sources at a glance. Tapping it opens the screen that arranges them. */
	@Composable
	private fun ManageCard() {
		val sources by viewModel.enabledSources.collectAsStateWithLifecycle()
		val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
		PressableSurface(
			onClick = {
				(activity as? SettingsActivity)?.openFragment(SourcesManageFragment::class.java, null, false)
			},
			corners = Corners(32.dp),
			color = cardColor,
			contentColor = MaterialTheme.colorScheme.onSurface,
			modifier = Modifier
				.setting(AppSettings.KEY_REMOTE_SOURCES)
				.fillMaxWidth(),
		) {
			Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
				if (sources.isNotEmpty()) {
					// Each mark has a ring in the colour of the card, so that the overlap stays readable
					Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
						for (source in sources.take(MARKS_IN_CARD)) {
							Box(
								Modifier
									.clip(RoundedCornerShape(24.dp))
									.background(cardColor)
									.padding(4.dp),
							) {
								SourceMark(source, 56.dp)
							}
						}
					}
				}
				Row(verticalAlignment = Alignment.CenterVertically) {
					Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
						Text(
							text = if (sources.isEmpty()) {
								stringResource(R.string.manage_sources)
							} else {
								pluralStringResource(R.plurals.source_count, sources.size, sources.size)
							},
							style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
						)
						Text(
							text = stringResource(R.string.sources_manage_hint),
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
						)
					}
					Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
				}
			}
		}
	}

	@Composable
	private fun AdultGroup() {
		val isNsfwDisabled = settingOf(AppSettings.KEY_DISABLE_NSFW) { isNsfwContentDisabled }
		val isTagsWarnings = settingOf(AppSettings.KEY_TAGS_WARNINGS) { isTagsWarningsEnabled }
		val incognito = settingOf(AppSettings.KEY_INCOGNITO_NSFW) { incognitoModeForNsfw }
		val incognitoNames = stringArrayResource(R.array.incognito_nsfw_options)
		SettingsGroup(stringResource(R.string.adult_manga)) {
			row { corners ->
				Toggle(
					R.string.disable_nsfw,
					R.string.disable_nsfw_summary,
					AppSettings.KEY_DISABLE_NSFW,
					isNsfwDisabled,
					corners,
				)
			}
			row { corners ->
				Toggle(
					R.string.tags_warnings,
					R.string.tags_warnings_summary,
					AppSettings.KEY_TAGS_WARNINGS,
					isTagsWarnings,
					corners,
				)
			}
			row { corners ->
				ChoiceRow(
					title = stringResource(R.string.incognito_for_nsfw),
					items = TriStateOption.entries,
					selected = incognito,
					nameOf = { incognitoNames[it.ordinal] },
					corners = corners,
					onSelect = { settings.incognitoModeForNsfw = it },
					modifier = Modifier.setting(AppSettings.KEY_INCOGNITO_NSFW),
				)
			}
		}
	}

	@Composable
	private fun TroubleGroup() {
		val isMirrorSwitching = settingOf(AppSettings.KEY_MIRROR_SWITCHING) { isMirrorSwitchingEnabled }
		KeepTogether {
			SettingsGroup(stringResource(R.string.source_trouble)) {
				row { corners ->
					Toggle(
						R.string.mirror_switching,
						R.string.mirror_switching_summary,
						AppSettings.KEY_MIRROR_SWITCHING,
						isMirrorSwitching,
						corners,
					)
				}
			}
			Text(
				text = stringResource(R.string.broken_sources_hidden),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}

	@Composable
	private fun MoreGroup() {
		val isAllEnabled = settingOf(AppSettings.KEY_SOURCES_ENABLED_ALL) { isAllSourcesEnabled }
		val isLinksEnabled by viewModel.isLinksEnabled.collectAsStateWithLifecycle()
		SettingsGroup(stringResource(R.string.more)) {
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.handle_links),
					isChecked = isLinksEnabled,
					corners = corners,
					onChange = viewModel::setLinksEnabled,
					modifier = Modifier.setting(AppSettings.KEY_HANDLE_LINKS),
					support = stringResource(R.string.handle_links_summary),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
			row { corners ->
				Toggle(
					R.string.enable_all_sources,
					R.string.enable_all_sources_summary,
					AppSettings.KEY_SOURCES_ENABLED_ALL,
					isAllEnabled,
					corners,
				)
			}
		}
	}

	@Composable
	private fun Toggle(
		@StringRes title: Int,
		@StringRes support: Int?,
		key: String,
		isChecked: Boolean,
		corners: Corners,
	) = SwitchRow(
		title = stringResource(title),
		isChecked = isChecked,
		corners = corners,
		onChange = { prefs.edit { putBoolean(key, it) } },
		modifier = Modifier.setting(key),
		support = support?.let { stringResource(it) },
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)
}
