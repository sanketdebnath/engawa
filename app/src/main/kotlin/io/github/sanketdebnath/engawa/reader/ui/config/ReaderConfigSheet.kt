package io.github.sanketdebnath.engawa.reader.ui.config

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ActionTile
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.util.ext.findParentCallback
import io.github.sanketdebnath.engawa.core.util.ext.viewLifecycleScope
import io.github.sanketdebnath.engawa.reader.domain.PageLoader
import io.github.sanketdebnath.engawa.reader.ui.ReaderHiltViewModel
import io.github.sanketdebnath.engawa.reader.ui.ScreenOrientationHelper
import io.github.sanketdebnath.engawa.reader.ui.SliderRow
import javax.inject.Inject
import kotlin.math.roundToInt

private const val TILES_IN_ROW = 3

@AndroidEntryPoint
class ReaderConfigSheet : ComposeSheet() {

	private val viewModel by activityViewModels<ReaderHiltViewModel>()

	@Inject
	lateinit var orientationHelper: ScreenOrientationHelper

	@Inject
	lateinit var mangaRepositoryFactory: MangaRepository.Factory

	@Inject
	lateinit var pageLoader: PageLoader

	@Inject
	lateinit var settings: AppSettings

	private lateinit var imageServerDelegate: ImageServerDelegate

	/** Null while the source offers no choice of servers. */
	private val imageServer = MutableStateFlow<String?>(null)

	private val callback: Callback?
		get() = findParentCallback(Callback::class.java)

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		imageServerDelegate = ImageServerDelegate(
			mangaRepositoryFactory = mangaRepositoryFactory,
			mangaSource = viewModel.getMangaOrNull()?.source,
		)
	}

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewLifecycleScope.launch {
			if (imageServerDelegate.isAvailable()) {
				updateImageServer()
			}
		}
	}

	@Composable
	override fun Content() {
		val mode by viewModel.readerMode.collectAsStateWithLifecycle()
		val isAutoRotation by remember { orientationHelper.observeAutoOrientation() }
			.collectAsStateWithLifecycle(remember { orientationHelper.isAutoRotationEnabled })
		SheetScaffold(stringResource(R.string.reader_options)) {
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				ReadModeRow(mode, onSelect = { callback?.onReaderModeChanged(it) })
				Text(
					text = stringResource(R.string.reader_mode_hint),
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			Tiles(isAutoRotation)
			Switches(isPaged = mode == ReaderMode.STANDARD || mode == ReaderMode.REVERSED, isAutoRotation)
		}
	}

	@Composable
	private fun Tiles(isAutoRotation: Boolean) {
		val isBookmarkAdded by viewModel.isBookmarkAdded.collectAsStateWithLifecycle()
		val tiles = listOfNotNull(
			Tile(R.string.save_page, R.drawable.ic_save) {
				callback?.let {
					it.onSavePageClick()
					dismissAllowingStateLoss()
				}
			},
			Tile(
				title = if (isBookmarkAdded) R.string.bookmark_remove else R.string.bookmark_add,
				icon = if (isBookmarkAdded) R.drawable.ic_bookmark_checked else R.drawable.ic_bookmark,
				onClick = viewModel::toggleBookmark,
			),
			Tile(R.string.automatic_scroll, R.drawable.ic_timer) {
				callback?.let {
					it.onScrollTimerClick(isLongClick = false)
					dismissAllowingStateLoss()
				}
			},
			Tile(R.string.color_correction, R.drawable.ic_palette, ::openColorFilter),
			if (isAutoRotation) {
				null
			} else {
				Tile(R.string.rotate_screen, R.drawable.ic_screen_rotation) {
					orientationHelper.isLandscape = !orientationHelper.isLandscape
				}
			},
			Tile(R.string.reader_all_settings, R.drawable.ic_settings) {
				router.openReaderSettings()
				dismissAllowingStateLoss()
			},
		)
		Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
			for (row in tiles.chunked(TILES_IN_ROW)) {
				Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
					for (tile in row) {
						ActionTile(stringResource(tile.title), tile.icon, tile.onClick, Modifier.weight(1f))
					}
					repeat(TILES_IN_ROW - row.size) { Spacer(Modifier.weight(1f)) }
				}
			}
		}
	}

	@Composable
	private fun Switches(isPaged: Boolean, isAutoRotation: Boolean) {
		var isDoubleInLandscape by remember { mutableStateOf(settings.isReaderDoubleOnLandscape) }
		var isDoubleOnFoldable by remember { mutableStateOf(settings.isReaderDoubleOnFoldable) }
		var sensitivity by remember { mutableFloatStateOf(settings.readerDoublePagesSensitivity.coerceIn(0f, 1f)) }
		var isRotationLocked by remember { mutableStateOf(orientationHelper.isLocked) }
		val server by imageServer.collectAsStateWithLifecycle()
		val hasSensitivity = isPaged && (isDoubleInLandscape || isDoubleOnFoldable)
		val rowCount = 2 + listOf(hasSensitivity, isAutoRotation, server != null).count { it }
		var index = 0
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			SwitchRow(
				title = stringResource(R.string.reader_two_pages),
				isChecked = isDoubleInLandscape,
				corners = Corners.column(index++, rowCount, 26.dp),
				onChange = {
					isDoubleInLandscape = it
					settings.isReaderDoubleOnLandscape = it
					callback?.onDoubleModeChanged(it)
				},
				support = stringResource(R.string.reader_two_pages_hint),
				isEnabled = isPaged,
			)
			SwitchRow(
				title = stringResource(R.string.reader_two_pages_foldable),
				isChecked = isDoubleOnFoldable,
				corners = Corners.column(index++, rowCount, 26.dp),
				onChange = {
					isDoubleOnFoldable = it
					settings.isReaderDoubleOnFoldable = it
					callback?.onDoubleModeChanged(isDoubleInLandscape)
				},
				isEnabled = isPaged,
			)
			if (hasSensitivity) {
				SliderRow(
					title = stringResource(R.string.reader_two_pages_sensitivity),
					value = sensitivity,
					range = 0f..1f,
					valueText = stringResource(
						R.string.percent_string_pattern,
						(sensitivity * 100).roundToInt().toString(),
					),
					corners = Corners.column(index++, rowCount, 26.dp),
					onChange = {
						sensitivity = it
						settings.readerDoublePagesSensitivity = it
					},
				)
			}
			if (isAutoRotation) {
				SwitchRow(
					title = stringResource(R.string.lock_screen_rotation),
					isChecked = isRotationLocked,
					corners = Corners.column(index++, rowCount, 26.dp),
					onChange = {
						isRotationLocked = it
						orientationHelper.isLocked = it
					},
				)
			}
			server?.let { name ->
				ActionRow(
					title = stringResource(R.string.image_server),
					corners = Corners.column(index, rowCount, 26.dp),
					onClick = ::selectImageServer,
					support = name,
					trailing = { Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null) },
				)
			}
		}
	}

	private fun openColorFilter() {
		val page = viewModel.getCurrentPage() ?: return
		val manga = viewModel.getMangaOrNull() ?: return
		router.openColorFilterConfig(manga, page)
	}

	private fun selectImageServer() {
		viewLifecycleScope.launch {
			if (imageServerDelegate.showDialog(requireContext())) {
				updateImageServer()
				pageLoader.invalidate(clearCache = true)
				viewModel.switchChapterBy(0)
			}
		}
	}

	private suspend fun updateImageServer() {
		imageServer.value = imageServerDelegate.getValue() ?: getString(R.string.automatic)
	}

	private class Tile(val title: Int, val icon: Int, val onClick: () -> Unit)

	interface Callback {

		fun onReaderModeChanged(mode: ReaderMode)

		fun onDoubleModeChanged(isEnabled: Boolean)

		fun onSavePageClick()

		fun onScrollTimerClick(isLongClick: Boolean)

		fun onBookmarkClick()
	}
}
