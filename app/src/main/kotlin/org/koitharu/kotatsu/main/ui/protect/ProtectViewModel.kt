package org.koitharu.kotatsu.main.ui.protect

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.viewModelScope
import coil3.ImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import org.koitharu.kotatsu.core.exceptions.WrongPasswordException
import org.koitharu.kotatsu.core.model.isNsfw
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.security.PasswordHasher
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.core.util.ext.MutableEventFlow
import org.koitharu.kotatsu.core.util.ext.call
import org.koitharu.kotatsu.core.util.ext.mangaExtra
import org.koitharu.kotatsu.core.util.ext.printStackTraceDebug
import org.koitharu.kotatsu.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga
import javax.inject.Inject

private const val PASSWORD_COMPARE_DELAY = 1_000L
private const val BACKDROP_DECODE_SIZE = 64
private const val BACKDROP_WIDTH = 6
private const val BACKDROP_HEIGHT = 9

@HiltViewModel
class ProtectViewModel @Inject constructor(
	private val settings: AppSettings,
	private val protectHelper: AppProtectHelper,
	private val imageLoader: ImageLoader,
	@ApplicationContext private val context: Context,
	historyRepository: HistoryRepository,
) : BaseViewModel() {

	private var job: Job? = null

	val onUnlockSuccess = MutableEventFlow<Unit>()

	/** The colors of the last read cover, to tint the lock screen. Null without one that may show there. */
	val backdrop: StateFlow<Bitmap?> = flow {
		val manga = historyRepository.getLastOrNull()?.takeUnless { it.isNsfw() }
		emit(manga?.let { loadBackdrop(it) })
	}
		.catch { it.printStackTraceDebug() }
		.flowOn(Dispatchers.Default)
		.stateIn(viewModelScope, SharingStarted.Lazily, null)

	/**
	 * Anyone holding the phone sees the lock screen, so the cover is shrunk to a few pixels here, whatever size
	 * the decoder hands out. Only a cover that is already stored is used.
	 */
	private suspend fun loadBackdrop(manga: Manga): Bitmap? {
		val request = ImageRequest.Builder(context)
			.data(manga.coverUrl)
			.mangaExtra(manga)
			.size(BACKDROP_DECODE_SIZE)
			.allowHardware(false)
			.memoryCachePolicy(CachePolicy.DISABLED)
			.networkCachePolicy(CachePolicy.DISABLED)
			.build()
		val image = (imageLoader.execute(request) as? SuccessResult)?.image ?: return null
		return Bitmap.createScaledBitmap(image.toBitmap(), BACKDROP_WIDTH, BACKDROP_HEIGHT, true)
	}

	val isBiometricEnabled
		get() = settings.isBiometricProtectionEnabled

	val isNumericPassword
		get() = settings.isAppPasswordNumeric

	fun tryUnlock(password: String) {
		if (job?.isActive == true) {
			return
		}
		job = launchLoadingJob(Dispatchers.Default) {
			if (PasswordHasher.verify(password, settings.appPassword.orEmpty())) {
				unlock()
			} else {
				delay(PASSWORD_COMPARE_DELAY)
				throw WrongPasswordException()
			}
		}
	}

	fun unlock() {
		protectHelper.unlock()
		onUnlockSuccess.call(Unit)
	}
}
