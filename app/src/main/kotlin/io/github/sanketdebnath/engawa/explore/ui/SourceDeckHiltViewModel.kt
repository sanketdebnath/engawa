package io.github.sanketdebnath.engawa.explore.ui

import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.exceptions.resolve.CaptchaHandler
import io.github.sanketdebnath.engawa.core.os.AppShortcutManager
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.explore.domain.ExploreRepository
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionRepository
import kotlinx.coroutines.Dispatchers
import org.koitharu.kotatsu.parsers.model.MangaSource
import javax.inject.Inject

@HiltViewModel
class SourceDeckHiltViewModel @Inject constructor(
	sourcesRepository: MangaSourcesRepository,
	exploreRepository: ExploreRepository,
	mangaRepositoryFactory: MangaRepository.Factory,
	private val shortcutManager: AppShortcutManager,
	settings: AppSettings,
	suggestionRepository: SuggestionRepository,
	captchaHandler: CaptchaHandler,
) : SourceDeckViewModel(
	sourcesRepository = sourcesRepository,
	exploreRepository = exploreRepository,
	openSource = mangaRepositoryFactory::create,
	settings = settings,
	suggestionRepository = suggestionRepository,
	findCheck = captchaHandler::findPending,
) {

	fun requestShortcut(source: MangaSource) {
		launchLoadingJob(Dispatchers.Default) {
			shortcutManager.requestPinShortcut(source)
		}
	}
}
