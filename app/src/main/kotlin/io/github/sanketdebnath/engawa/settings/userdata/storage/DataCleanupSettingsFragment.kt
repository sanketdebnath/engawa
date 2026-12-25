package io.github.sanketdebnath.engawa.settings.userdata.storage

import android.os.Bundle
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DISABLED_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.RowTitleStyle
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleActionObserver
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.core.util.ext.getQuantityStringSafe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.local.data.CacheDir
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting

@AndroidEntryPoint
class DataCleanupSettingsFragment : SettingsPageFragment(R.string.free_up_space) {

	private val viewModel by viewModels<DataCleanupSettingsViewModel>()

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(view, this))
		viewModel.onActionDone.observeEvent(viewLifecycleOwner, ReversibleActionObserver(view))
		viewModel.onChaptersCleanedUp.observeEvent(viewLifecycleOwner, ::onChaptersCleanedUp)
	}

	override val bottomActions: @Composable RowScope.() -> Unit = {
		val loading by viewModel.loadingKeys.collectAsStateWithLifecycle()
		val selected by viewModel.selectedKeys.collectAsStateWithLifecycle()
		val total = clearableBytes(selected, cacheSizes())
		PrimaryButton(
			title = if (total > 0L) {
				stringResource(R.string.clear_size_pattern, FileSize.BYTES.format(LocalContext.current, total))
			} else {
				stringResource(R.string.clear)
			},
			onClick = {
				clear(selected) { viewModel.selectedKeys.value = emptySet() }
			},
			modifier = Modifier.weight(1f),
			isEnabled = selected.isNotEmpty() && selected.none { it in loading },
		)
	}

	@Composable
	private fun cacheSizes(): Map<String, Long> {
		val pages by checkNotNull(viewModel.cacheSizes[CacheDir.PAGES]).collectAsStateWithLifecycle()
		val thumbs by checkNotNull(viewModel.cacheSizes[CacheDir.THUMBS]).collectAsStateWithLifecycle()
		val http by viewModel.httpCacheSize.collectAsStateWithLifecycle()
		return mapOf(
			AppSettings.KEY_PAGES_CACHE_CLEAR to pages,
			AppSettings.KEY_THUMBS_CACHE_CLEAR to thumbs,
			AppSettings.KEY_HTTP_CACHE_CLEAR to http,
		)
	}

	@Composable
	override fun ColumnScope.Page() {
		val loading by viewModel.loadingKeys.collectAsStateWithLifecycle()
		val searches by viewModel.searchHistoryCount.collectAsStateWithLifecycle()
		val updates by viewModel.feedItemsCount.collectAsStateWithLifecycle()
		val selected by viewModel.selectedKeys.collectAsStateWithLifecycle()
		val sizes = cacheSizes()

		Column(Modifier.padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
			Text(
				text = FileSize.BYTES.format(LocalContext.current, clearableBytes(selected, sizes)),
				style = MaterialTheme.typography.displaySmall,
			)
			Text(
				text = stringResource(R.string.ready_to_clear),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}

		SettingsGroup(null) {
			CleanupItem.entries.forEach { item ->
				row { corners ->
					val support = when (item) {
						CleanupItem.PAGES,
						CleanupItem.THUMBS,
						CleanupItem.NETWORK -> sizeText(sizes.getValue(item.key))
						CleanupItem.SEARCH_HISTORY -> countText(searches)
						CleanupItem.FEED -> countText(updates)
					}
					CheckRow(
						title = stringResource(item.title),
						support = support,
						isChecked = item.key in selected,
						isEnabled = item.key !in loading,
						corners = corners,
						onClick = {
							viewModel.selectedKeys.value =
								if (item.key in selected) selected - item.key else selected + item.key
						},
						modifier = Modifier.setting(item.key),
					)
				}
			}
		}

		MoreGroup(loading)
	}

	@Composable
	private fun MoreGroup(loading: Set<String>) {
		val isAutoCleanup = settingOf(AppSettings.KEY_CHAPTERS_CLEAR_AUTO) { isAutoLocalChaptersCleanupEnabled }
		SettingsGroup(stringResource(R.string.more_to_remove)) {
			row { corners ->
				DangerRow(
					R.string.clear_database,
					R.string.clear_database_summary,
					AppSettings.KEY_CLEAR_MANGA_DATA,
					loading,
					corners,
					viewModel::clearMangaData,
				)
			}
			row { corners ->
				DangerRow(
					R.string.clear_cookies,
					R.string.clear_cookies_summary,
					AppSettings.KEY_COOKIES_CLEAR,
					loading,
					corners,
				) {
					confirm(R.string.clear_cookies, R.string.text_clear_cookies_prompt, R.string.clear) {
						viewModel.clearCookies()
					}
				}
			}
			if (viewModel.isBrowserDataCleanupEnabled) {
				row { corners ->
					DangerRow(
						R.string.clear_browser_data,
						R.string.clear_browser_data_summary,
						AppSettings.KEY_WEBVIEW_CLEAR,
						loading,
						corners,
						viewModel::clearBrowserData,
					)
				}
			}
			row { corners ->
				DangerRow(
					R.string.delete_read_chapters,
					R.string.delete_read_chapters_summary,
					AppSettings.KEY_CHAPTERS_CLEAR,
					loading,
					corners,
				) {
					confirm(R.string.delete_read_chapters, R.string.delete_read_chapters_prompt, R.string.delete) {
						viewModel.cleanupChapters()
					}
				}
			}
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.delete_read_chapters_auto),
					isChecked = isAutoCleanup,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_CHAPTERS_CLEAR_AUTO, it) } },
					modifier = Modifier.setting(AppSettings.KEY_CHAPTERS_CLEAR_AUTO),
					support = stringResource(R.string.runs_on_app_start),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
		}
	}

	@Composable
	private fun DangerRow(
		@StringRes title: Int,
		@StringRes support: Int,
		key: String,
		loading: Set<String>,
		corners: Corners,
		onClick: () -> Unit,
	) = CheckRow(
		title = stringResource(title),
		support = stringResource(support),
		isChecked = null,
		isEnabled = key !in loading,
		corners = corners,
		onClick = onClick,
		modifier = Modifier.setting(key),
	)

	/** @param isChecked null for a row that acts at once instead of being picked */
	@Composable
	private fun CheckRow(
		title: String,
		support: String,
		isChecked: Boolean?,
		isEnabled: Boolean,
		corners: Corners,
		onClick: () -> Unit,
		modifier: Modifier,
	) {
		val colors = MaterialTheme.colorScheme
		PressableSurface(
			onClick = onClick,
			corners = corners,
			color = colors.surfaceContainerLow,
			contentColor = colors.onSurface,
			isEnabled = isEnabled,
			modifier = modifier
				.fillMaxWidth()
				.alpha(if (isEnabled) 1f else DISABLED_ALPHA)
				.semantics {
					if (isChecked != null) {
						role = Role.Checkbox
						toggleableState = ToggleableState(isChecked)
					}
					if (!isEnabled) {
						disabled()
					}
				},
		) {
			Row(
				modifier = Modifier
					.heightIn(min = 60.dp)
					.padding(horizontal = 16.dp, vertical = 11.dp),
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
					Text(title, style = RowTitleStyle)
					Text(support, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
				}
				if (isChecked != null) {
					CheckMark(isChecked)
				}
			}
		}
	}

	@Composable
	private fun CheckMark(isChecked: Boolean) {
		val colors = MaterialTheme.colorScheme
		Box(
			modifier = Modifier
				.size(24.dp)
				.then(
					if (isChecked) {
						Modifier.background(colors.onSurface, CircleShape)
					} else {
						Modifier.border(2.dp, colors.onSurfaceVariant, CircleShape)
					},
				),
			contentAlignment = Alignment.Center,
		) {
			if (isChecked) {
				Icon(
					painter = painterResource(R.drawable.ic_check),
					contentDescription = null,
					modifier = Modifier.size(18.dp),
					tint = colors.surface,
				)
			}
		}
	}

	@Composable
	private fun sizeText(size: Long): String = if (size < 0) {
		stringResource(R.string.computing_)
	} else {
		FileSize.BYTES.format(LocalContext.current, size)
	}

	@Composable
	private fun countText(count: Int): String = if (count < 0) {
		stringResource(R.string.loading_)
	} else {
		LocalContext.current.resources.getQuantityStringSafe(R.plurals.items, count, count)
	}

	private fun clear(keys: Set<String>, onStarted: () -> Unit) {
		val start = {
			CleanupItem.entries.filter { it.key in keys }.forEach { item ->
				when (item) {
					CleanupItem.PAGES -> viewModel.clearCache(item.key, CacheDir.PAGES)
					CleanupItem.THUMBS -> viewModel.clearCache(item.key, CacheDir.THUMBS, CacheDir.FAVICONS)
					CleanupItem.NETWORK -> viewModel.clearHttpCache()
					CleanupItem.SEARCH_HISTORY -> viewModel.clearSearchHistory()
					CleanupItem.FEED -> viewModel.clearUpdatesFeed()
				}
			}
			onStarted()
		}
		if (AppSettings.KEY_SEARCH_HISTORY_CLEAR in keys) {
			confirm(R.string.clear_search_history, R.string.text_clear_search_history_prompt, R.string.clear, start)
		} else {
			start()
		}
	}

	private fun confirm(
		@StringRes title: Int,
		@StringRes message: Int,
		@StringRes action: Int,
		onConfirm: () -> Unit,
	) {
		(context ?: return).showDialog(
			title = getString(title),
			message = getString(message),
			actions = listOf(
				DialogAction(getString(android.R.string.cancel)),
				DialogAction(getString(action), isPrimary = true, onClick = onConfirm),
			),
		)
	}

	private fun onChaptersCleanedUp(result: Pair<Int, Long>) {
		val c = context ?: return
		val text = if (result.first == 0 && result.second == 0L) {
			c.getString(R.string.no_chapters_deleted)
		} else {
			c.getString(
				R.string.chapters_deleted_pattern,
				c.resources.getQuantityStringSafe(R.plurals.chapters, result.first, result.first),
				FileSize.BYTES.format(c, result.second),
			)
		}
		Snackbar.make(snackbarHost, text, Snackbar.LENGTH_SHORT).show()
	}

	private enum class CleanupItem(val key: String, @StringRes val title: Int) {
		PAGES(AppSettings.KEY_PAGES_CACHE_CLEAR, R.string.cleanup_pages),
		THUMBS(AppSettings.KEY_THUMBS_CACHE_CLEAR, R.string.cleanup_covers),
		NETWORK(AppSettings.KEY_HTTP_CACHE_CLEAR, R.string.cleanup_network),
		SEARCH_HISTORY(AppSettings.KEY_SEARCH_HISTORY_CLEAR, R.string.cleanup_searches),
		FEED(AppSettings.KEY_UPDATES_FEED_CLEAR, R.string.feed),
	}
}

/** A size that is still being computed is -1 and must not count. */
internal fun clearableBytes(selected: Collection<String>, sizes: Map<String, Long>): Long =
	selected.sumOf { sizes[it]?.coerceAtLeast(0L) ?: 0L }
