package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog
import io.github.sanketdebnath.engawa.settings.sources.manage.SourcesManageListener
import io.github.sanketdebnath.engawa.settings.sources.manage.SourcesManageScreen
import io.github.sanketdebnath.engawa.settings.sources.manage.SourcesManageViewModel
import io.github.sanketdebnath.engawa.settings.sources.model.SourceConfigItem
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.arrange_remove_all_hint
import io.github.sanketdebnath.engawa.ui.resources.arrange_remove_all_question
import io.github.sanketdebnath.engawa.ui.resources.catalogue_find
import io.github.sanketdebnath.engawa.ui.resources.disable_all
import io.github.sanketdebnath.engawa.ui.resources.ic_disable
import io.github.sanketdebnath.engawa.ui.resources.ic_more_vert
import io.github.sanketdebnath.engawa.ui.resources.more_options
import io.github.sanketdebnath.engawa.ui.resources.source_add_many
import io.github.sanketdebnath.engawa.ui.resources.source_arrange
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koitharu.kotatsu.parsers.model.MangaSource

/** The order that the sources have in Explore. */
@Composable
fun ArrangeScreen(page: Page.Arrange, library: Library, state: WindowState) {
	val model = page.models.viewModel("arrange") { library.discovery.arrangeViewModel() }
	LaunchedEffect(page.query) { model.performSearch(page.query) }
	val content by model.content.collectAsState()
	val covers by model.covers.collectAsState()
	val listener = remember(model, state) { ArrangeActions(model, state) }
	Box(Modifier.fillMaxSize()) {
		Column(Modifier.fillMaxSize().padding(start = RailWidth + 28.dp, top = TitleBarHeight + 16.dp, end = 36.dp)) {
			PageHeader(stringResource(Res.string.source_arrange), state) {
				Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
					SearchField(
						query = page.query,
						placeholder = stringResource(Res.string.catalogue_find),
						requests = state.searchRequests,
						onQueryChange = { page.query = it },
						onFocusChange = { state.isSearchFocused = it },
						modifier = Modifier.width(300.dp),
					)
					if (content?.canRemove == true) {
						RoundButton(Icons.Add, stringResource(Res.string.source_add_many), listener::onOpenCatalogue)
						RemoveAllMenu(model::disableAll)
					}
				}
			}
			Box(Modifier.padding(top = 16.dp)) {
				SourcesManageScreen(
					state = content,
					covers = covers,
					tileWidth = 240.dp,
					sidePadding = 0.dp,
					bottomPadding = 28.dp,
					canCreateShortcut = false,
					canOpenSettings = false,
					listener = listener,
				)
			}
		}
		Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)) { Messages(model.onActionDone, model.onError) }
	}
}

@Composable
private fun RemoveAllMenu(onRemoveAll: () -> Unit) = Box {
	var isOpen by remember { mutableStateOf(false) }
	var isAsking by remember { mutableStateOf(false) }
	RoundButton(vectorResource(Res.drawable.ic_more_vert), stringResource(Res.string.more_options), { isOpen = true })
	LibraryMenu(
		items = listOf(
			LibraryMenuItem(stringResource(Res.string.disable_all), Res.drawable.ic_disable) { isAsking = true },
		),
		isOpen = isOpen,
		onDismiss = { isOpen = false },
	)
	if (isAsking) {
		ConfirmDialog(
			title = stringResource(Res.string.arrange_remove_all_question),
			text = stringResource(Res.string.arrange_remove_all_hint),
			action = stringResource(Res.string.disable_all),
			onConfirm = onRemoveAll,
			onDismiss = { isAsking = false },
		)
	}
}

private class ArrangeActions(
	private val model: SourcesManageViewModel,
	private val state: WindowState,
) : SourcesManageListener {

	override fun onOpenCatalogue() = state.openPage(Page.Catalogue())

	override fun onTipClose() = model.closeTip()

	override fun onOrderClick(order: SourcesSortOrder) = model.setOrder(order)

	override fun onReordered(items: List<SourceConfigItem>) = model.saveSourcesOrder(items)

	override fun onMove(source: MangaSource, offset: Int) = model.moveBy(source, offset)

	override fun onMoveToTop(source: MangaSource) = model.bringToTop(source)

	override fun onPinClick(item: SourceConfigItem) = model.setPinned(item.source, !item.isPinned)

	// The menu of a card leaves both out until the window has them
	override fun onSettingsClick(source: MangaSource) = Unit

	override fun onShortcutClick(source: MangaSource) = Unit

	override fun onRemoveClick(source: MangaSource) = model.remove(source)
}
