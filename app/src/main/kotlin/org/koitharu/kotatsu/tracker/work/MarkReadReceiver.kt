package org.koitharu.kotatsu.tracker.work

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koitharu.kotatsu.core.parser.MangaDataRepository
import org.koitharu.kotatsu.core.util.ext.printStackTraceDebug
import org.koitharu.kotatsu.core.util.ext.processLifecycleScope
import org.koitharu.kotatsu.history.domain.MarkAsReadUseCase
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import org.koitharu.kotatsu.tracker.domain.TrackingRepository
import javax.inject.Inject

/** The "Mark as read" button of a notification about new chapters. */
@AndroidEntryPoint
class MarkReadReceiver : BroadcastReceiver() {

	@Inject
	lateinit var trackingRepository: TrackingRepository

	@Inject
	lateinit var mangaDataRepository: MangaDataRepository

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
					// First, because it works without a connection, which finding the last page may need
					trackingRepository.clearUpdates(listOf(mangaId))
					mangaDataRepository.findMangaById(mangaId, withChapters = true)?.let { markAsReadUseCase(it) }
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
