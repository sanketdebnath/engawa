package org.koitharu.kotatsu.explore.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.MutableCreationExtras
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import okhttp3.Headers
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.exceptions.CloudFlareProtectedException
import org.koitharu.kotatsu.core.model.LocalMangaSource
import org.koitharu.kotatsu.core.model.getTitle
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.parser.ParserMangaRepository
import org.koitharu.kotatsu.core.parser.external.ExternalMangaSource
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.prefs.observeAsFlow
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.core.util.ext.viewLifecycleScope
import org.koitharu.kotatsu.explore.data.SourceCard
import org.koitharu.kotatsu.library.ui.LibraryMenuItem
import org.koitharu.kotatsu.library.ui.SectionFragment
import org.koitharu.kotatsu.settings.sources.SourceSettingsViewModel

@AndroidEntryPoint
class ExploreDeckFragment : SectionFragment(), ExploreListener {

	private val viewModel by viewModels<SourceDeckViewModel>()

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
		EventEffects(viewModel.onError, viewModel.onActionDone)
		ExploreScreen(
			items = items,
			menu = listOf(
				LibraryMenuItem(stringResource(R.string.random), R.drawable.ic_dice) { viewModel.openRandom(null) },
				LibraryMenuItem(stringResource(R.string.on_device), R.drawable.ic_storage) {
					router.openList(LocalMangaSource, null, null)
				},
				LibraryMenuItem(stringResource(R.string.suggestions), R.drawable.ic_suggestion) {
					router.openSuggestions()
				},
				LibraryMenuItem(stringResource(R.string.bookmarks), R.drawable.ic_bookmark) { router.openBookmarks() },
				LibraryMenuItem(stringResource(R.string.downloads), R.drawable.ic_download) { router.openDownloads() },
				LibraryMenuItem(stringResource(R.string.source_add_many), R.drawable.ic_add) { onOpenCatalogue() },
				LibraryMenuItem(stringResource(R.string.source_arrange), R.drawable.ic_reorder_handle) {
					router.openManageSources()
				},
			) + commonMenu(),
			isGrid = isGrid,
			accountOf = { accountOf(it) },
			scrollToStart = scrollToStartRequests,
			listener = this,
		)
	}

	@Composable
	private fun accountOf(card: SourceCard): SourceAccount {
		val sourceViewModel = sourceViewModel(card)
		val username by sourceViewModel.username.collectAsStateWithLifecycle()
		EventEffects(sourceViewModel.onError, sourceViewModel.onActionDone)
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

	override fun onOpenSource(card: SourceCard) {
		val website = viewModel.websiteOf(card.source)
		if (!card.needsCheck || website == null) {
			router.openList(card.source, null, null)
			return
		}
		viewLifecycleScope.launch {
			exceptionResolver.resolve(CloudFlareProtectedException(website, card.source.mangaSource, Headers.EMPTY))
		}
	}

	override fun onOpenCatalogue() = router.openSourcesCatalog()

	override fun onGridToggle() {
		settings.isSourcesGridMode = !settings.isSourcesGridMode
	}

	override fun onPinClick(card: SourceCard) = viewModel.setPinned(card.source, !card.source.isPinned)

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
			viewModel.remove(card.source)
		} else {
			// It belongs to another app, so the only way to remove it is to uninstall that app
			startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", external.packageName, null)))
		}
	}
}
