package io.github.sanketdebnath.engawa.explore.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.MutableCreationExtras
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.alternatives.ui.AutoFixService
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.ext.viewLifecycleScope
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaSource
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.explore.data.SourceCard
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.SectionFragment
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.bookmarks
import io.github.sanketdebnath.engawa.ui.resources.downloads
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.ic_bookmark
import io.github.sanketdebnath.engawa.ui.resources.ic_dice
import io.github.sanketdebnath.engawa.ui.resources.ic_download
import io.github.sanketdebnath.engawa.ui.resources.ic_reorder_handle
import io.github.sanketdebnath.engawa.ui.resources.ic_storage
import io.github.sanketdebnath.engawa.ui.resources.ic_suggestion
import io.github.sanketdebnath.engawa.ui.resources.on_device
import io.github.sanketdebnath.engawa.ui.resources.random
import io.github.sanketdebnath.engawa.ui.resources.source_add_many
import io.github.sanketdebnath.engawa.ui.resources.source_arrange
import io.github.sanketdebnath.engawa.ui.resources.suggestions
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.settings.sources.SourceSettingsViewModel

@AndroidEntryPoint
class ExploreDeckFragment : SectionFragment(), ExploreListener {

	private val viewModel by viewModels<SourceDeckHiltViewModel>()

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onOpenManga.observeEvent(viewLifecycleOwner) { router.openDetails(it) }
	}

	@Composable
	override fun Section() {
		val items by viewModel.items.collectAsStateWithLifecycle()
		val isGrid by remember {
			settings.observeAsFlow(AppSettings.KEY_SOURCES_GRID) { isSourcesGridMode }
		}.collectAsStateWithLifecycle(settings.isSourcesGridMode)
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val promo by viewModel.promo.collectAsStateWithLifecycle()
		EventEffects(viewModel.onError, viewModel.onActionDone)
		ExploreScreen(
			items = items,
			promo = promo,
			isBusy = isLoading,
			menu = listOf(
				LibraryMenuItem(stringResource(Res.string.random), Res.drawable.ic_dice) { viewModel.openRandom(null) },
				LibraryMenuItem(stringResource(Res.string.on_device), Res.drawable.ic_storage) {
					router.openList(LocalMangaSource, null, null)
				},
				LibraryMenuItem(stringResource(Res.string.suggestions), Res.drawable.ic_suggestion) {
					router.openSuggestions()
				},
				LibraryMenuItem(stringResource(Res.string.bookmarks), Res.drawable.ic_bookmark) { router.openBookmarks() },
				LibraryMenuItem(stringResource(Res.string.downloads), Res.drawable.ic_download) { router.openDownloads() },
				LibraryMenuItem(stringResource(Res.string.source_add_many), Res.drawable.ic_add) { onOpenCatalogue() },
				LibraryMenuItem(stringResource(Res.string.source_arrange), Res.drawable.ic_reorder_handle) {
					router.openManageSources()
				},
			) + commonMenu(),
			isGrid = isGrid,
			accountOf = { card, isAsked -> accountOf(card, isAsked) },
			scrollToStart = scrollToStartRequests,
			listener = this,
		)
	}

	/** @param isAsked whether the reader turned the card. Beside the Deck nobody asked, so nothing is said if it fails. */
	@Composable
	private fun accountOf(card: SourceCard, isAsked: Boolean): SourceAccount {
		val sourceViewModel = sourceViewModel(card)
		val username by sourceViewModel.username.collectAsStateWithLifecycle()
		val noErrors = remember { MutableEventFlow<Throwable>() }
		EventEffects(if (isAsked) sourceViewModel.onError else noErrors, sourceViewModel.onActionDone)
		LifecycleResumeEffect(sourceViewModel) {
			// The reader can come back from signing in
			sourceViewModel.onResume()
			onPauseOrDispose { }
		}
		return SourceAccount(
			canSignIn = (sourceViewModel.repository as? ParserMangaRepository)?.getAuthProvider() != null,
			username = username,
		)
	}

	private fun sourceViewModel(card: SourceCard): SourceSettingsViewModel {
		val extras = MutableCreationExtras(defaultViewModelCreationExtras)
		extras[DEFAULT_ARGS_KEY] = bundleOf(AppRouter.KEY_SOURCE to card.source.name)
		return ViewModelProvider.create(viewModelStore, defaultViewModelProviderFactory, extras)[
			"source_${card.source.name}", SourceSettingsViewModel::class,
		]
	}

	override fun onOpenSource(card: SourceCard) = router.openList(card.source, null, null)

	override fun onCheckClick(card: SourceCard) {
		viewLifecycleScope.launch {
			exceptionResolver.resolve(viewModel.checkOf(card.source.mangaSource) ?: return@launch)
		}
	}

	override fun onMoveClick(card: SourceCard) {
		viewLifecycleScope.launch {
			val ids = viewModel.libraryMangaOf(card.source)
			requireContext().showDialog(
				title = getString(R.string.source_move_manga),
				message = getString(R.string.manga_fix_prompt),
				actions = listOf(
					DialogAction(getString(android.R.string.cancel)),
					DialogAction(getString(R.string.move_action), isPrimary = true) {
						AutoFixService.start(requireContext(), ids)
					},
				),
			)
		}
	}

	override fun onOpenCatalogue() = router.openSourcesCatalog()

	override fun onGridToggle() {
		settings.isSourcesGridMode = !settings.isSourcesGridMode
	}

	override fun onPinClick(card: SourceCard) = viewModel.setPinned(listOf(card.source), !card.source.isPinned)

	override fun onSelectionModeChanged(isSelecting: Boolean) {
		libraryHost?.setMainBarVisible(!isSelecting)
	}

	override fun onSelectionAction(action: SourceAction, cards: List<SourceCard>) {
		val first = cards.firstOrNull() ?: return
		when (action) {
			SourceAction.DISABLE -> viewModel.disable(cards.map { it.source })
			SourceAction.DELETE -> cards.forEach { onRemoveClick(it) }
			SourceAction.PIN -> viewModel.setPinned(cards.map { it.source }, isPinned = true)
			SourceAction.UNPIN -> viewModel.setPinned(cards.map { it.source }, isPinned = false)
			SourceAction.SHORTCUT -> onShortcutClick(first)
			SourceAction.SETTINGS -> onMoreSettingsClick(first)
		}
	}

	override fun onSuggestionTipResponse(isAccepted: Boolean) = viewModel.respondSuggestionTip(isAccepted)

	override fun onSuggestionClick(manga: Manga) = router.openDetails(manga)

	override fun onAllSuggestionsClick() = router.openSuggestions()

	override fun onRandomClick(card: SourceCard) = viewModel.openRandom(card.source)

	override fun onWebsiteClick(card: SourceCard) {
		val website = viewModel.websiteOf(card.source) ?: return
		router.openBrowser(website, card.source, card.source.getTitle(requireContext()))
	}

	override fun onSignInClick(card: SourceCard) = router.openSourceAuth(card.source)

	override fun onClearCookiesClick(card: SourceCard) = sourceViewModel(card).clearCookies()

	override fun onShortcutClick(card: SourceCard) = viewModel.requestShortcut(card.source)

	override fun onMoreSettingsClick(card: SourceCard) = router.openSourceSettings(card.source)

	override fun onRemoveClick(card: SourceCard) {
		val external = card.source.mangaSource as? ExternalMangaSource
		if (external == null) {
			viewModel.disable(listOf(card.source))
		} else {
			// It belongs to another app, so the only way to remove it is to uninstall that app
			startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", external.packageName, null)))
		}
	}
}
