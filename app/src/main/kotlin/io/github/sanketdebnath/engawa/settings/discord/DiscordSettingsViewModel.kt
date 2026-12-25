package io.github.sanketdebnath.engawa.settings.discord

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.isNetworkError
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import io.github.sanketdebnath.engawa.scrobbling.discord.data.DiscordRepository
import javax.inject.Inject

private const val PREVIEW_CANDIDATES = 20

/** What the presence would show for the manga read last. */
class PresencePreview(
	val manga: Manga,
	/** Null when the chapter list is not stored, so no number can be given. */
	val chapter: Int?,
	val chaptersTotal: Int,
)

@HiltViewModel
class DiscordSettingsViewModel @Inject constructor(
	private val settings: AppSettings,
	private val repository: DiscordRepository,
	private val historyRepository: HistoryRepository,
	private val db: MangaDatabase,
) : BaseViewModel() {

	val preview: StateFlow<PresencePreview?> = settings.observeAsFlow(AppSettings.KEY_DISCORD_RPC_SKIP_NSFW) {
		isDiscordRpcSkipNsfw
	}.map { loadPreview(it) }
		.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, null)

	/** Leaves out what [io.github.sanketdebnath.engawa.scrobbling.discord.ui.DiscordRpc] would not send. */
	private suspend fun loadPreview(isSkipNsfw: Boolean): PresencePreview? {
		val manga = historyRepository.getList(0, PREVIEW_CANDIDATES)
			.firstOrNull { !isSkipNsfw || !it.isNsfw() } ?: return null
		val chapterId = db.getHistoryDao().find(manga.id)?.chapterId
		val chapters = db.getChaptersDao().findAll(manga.id)
		val current = chapters.find { it.chapterId == chapterId }
		val branch = chapters.filter { it.branch == current?.branch }
		return PresencePreview(
			manga = manga,
			chapter = current?.let { branch.indexOf(it) + 1 },
			chaptersTotal = branch.size,
		)
	}

	val tokenState: StateFlow<Pair<TokenState, String?>> = settings.observe(
		AppSettings.KEY_DISCORD_RPC,
		AppSettings.KEY_DISCORD_TOKEN,
	).flatMapLatest {
		checkToken()
	}.stateIn(
		viewModelScope + Dispatchers.Default,
		SharingStarted.Eagerly,
		TokenState.CHECKING to settings.discordToken,
	)

	private fun checkToken(): Flow<Pair<TokenState, String?>> = flow {
		val token = settings.discordToken
		if (!settings.isDiscordRpcEnabled) {
			emit(
				if (token == null) {
					TokenState.EMPTY to null
				} else {
					TokenState.VALID to token
				},
			)
			return@flow
		}
		if (token == null) {
			emit(TokenState.REQUIRED to null)
			return@flow
		}
		emit(TokenState.CHECKING to token)
		if (validateToken(token)) {
			emit(TokenState.VALID to token)
		} else {
			emit(TokenState.INVALID to token)
		}
	}

	private suspend fun validateToken(token: String) = runCatchingCancellable {
		repository.checkToken(token)
	}.fold(
		onSuccess = { true },
		onFailure = { it.isNetworkError() },
	)
}
