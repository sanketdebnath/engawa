package io.github.sanketdebnath.engawa.tracker.work

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.core.util.ext.processLifecycleScope
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.history.domain.MarkAsReadUseCase
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import io.github.sanketdebnath.engawa.tracker.domain.TrackingRepository
import javax.inject.Inject

/**
 * Whether the [newCount] new chapters are all that is left to read. Only then can marking them as read move the
 * place of the reader. Anyone further back would lose it.
 */
internal fun isCaughtUp(chapters: List<MangaChapter>, currentId: Long, newCount: Int): Boolean {
	val current = chapters.find { it.id == currentId } ?: return false
	val branch = chapters.filter { it.branch == current.branch }
	return branch.size - 1 - branch.indexOf(current) <= newCount
}

/** The "Mark as read" button of a notification about new chapters. */
@AndroidEntryPoint
class MarkReadReceiver : BroadcastReceiver() {

	@Inject
	lateinit var trackingRepository: TrackingRepository

	@Inject
	lateinit var mangaDataRepository: MangaDataRepository

	@Inject
	lateinit var historyRepository: HistoryRepository

	@Inject
	lateinit var markAsReadUseCase: MarkAsReadUseCase

	override fun onReceive(context: Context, intent: Intent) {
		val mangaId = intent.getLongExtra(EXTRA_MANGA_ID, 0L)
		NotificationManagerCompat.from(context)
			.cancel(TrackerNotificationHelper.TAG, intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0))
		val result = goAsync()
		processLifecycleScope.launch(Dispatchers.Default) {
			try {
				runCatchingCancellable {
					val newCount = trackingRepository.getNewChaptersCount(mangaId)
					// First, because it works without a connection, which finding the last page may need
					trackingRepository.dismissUpdates(mangaId)
					val manga = mangaDataRepository.findMangaById(mangaId, withChapters = true)
					val place = manga?.let { historyRepository.getOne(it) }
					if (place != null && isCaughtUp(manga.chapters.orEmpty(), place.chapterId, newCount)) {
						markAsReadUseCase(manga)
					}
				}.onFailure { it.printStackTraceDebug() }
			} finally {
				result.finish()
			}
		}
	}

	companion object {

		private const val EXTRA_MANGA_ID = "manga_id"
		private const val EXTRA_NOTIFICATION_ID = "notification_id"

		fun createPendingIntent(context: Context, mangaId: Long, notificationId: Int): PendingIntent? =
			PendingIntentCompat.getBroadcast(
				context,
				notificationId,
				Intent(context, MarkReadReceiver::class.java)
					.putExtra(EXTRA_MANGA_ID, mangaId)
					.putExtra(EXTRA_NOTIFICATION_ID, notificationId),
				PendingIntent.FLAG_UPDATE_CURRENT,
				false,
			)
	}
}
