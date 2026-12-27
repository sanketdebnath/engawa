package io.github.sanketdebnath.engawa.download.ui.list

import android.content.Context
import android.net.ConnectivityManager
import androidx.collection.ArrayMap
import androidx.collection.LongSparseArray
import androidx.collection.getOrElse
import androidx.collection.set
import androidx.lifecycle.viewModelScope
import androidx.work.NetworkType
import androidx.work.WorkInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.plus
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.core.util.ext.computeSize
import io.github.sanketdebnath.engawa.core.util.ext.isEmpty
import io.github.sanketdebnath.engawa.download.domain.DownloadState
import io.github.sanketdebnath.engawa.download.ui.list.chapters.DownloadChapter
import io.github.sanketdebnath.engawa.download.ui.worker.DownloadWorker
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.LoadingState
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.data.LocalStorageManager
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.canceled
import io.github.sanketdebnath.engawa.ui.resources.downloads_cancelled
import io.github.sanketdebnath.engawa.ui.resources.downloads_empty_hint
import io.github.sanketdebnath.engawa.ui.resources.downloads_paused
import io.github.sanketdebnath.engawa.ui.resources.downloads_ready
import io.github.sanketdebnath.engawa.ui.resources.downloads_removed
import io.github.sanketdebnath.engawa.ui.resources.downloads_resumed
import io.github.sanketdebnath.engawa.ui.resources.downloads_up_next
import io.github.sanketdebnath.engawa.ui.resources.ic_download
import io.github.sanketdebnath.engawa.ui.resources.text_downloads_list_holder
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.mapToSet
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

/** Below this there is little room left for even a few chapters. */
private const val LOW_SPACE_BYTES = 500L * 1024 * 1024

@HiltViewModel
class DownloadsViewModel @Inject constructor(
	private val workScheduler: DownloadWorker.Scheduler,
	private val mangaDataRepository: MangaDataRepository,
	private val mangaRepositoryFactory: MangaRepository.Factory,
	@LocalStorageChanges private val localStorageChanges: MutableSharedFlow<LocalManga?>,
	private val localMangaRepository: LocalMangaRepository,
	private val localStorageManager: LocalStorageManager,
	@ApplicationContext context: Context,
) : BaseViewModel() {

	private val connectivity = context.getSystemService(ConnectivityManager::class.java)
	private val mangaCache = LongSparseArray<Manga>()
	private val cacheMutex = Mutex()
	private val expanded = MutableStateFlow(emptySet<UUID>())
	private val chaptersCache = ArrayMap<UUID, StateFlow<List<DownloadChapter>?>>()
	private val savedCache = ArrayMap<UUID, StateFlow<SavedDownload?>>()
	private val destinations = ConcurrentHashMap<UUID, File>()

	private val works = combine(
		workScheduler.observeWorks(),
		expanded,
	) { list, exp ->
		list.toDownloadsList(exp)
	}.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, null)

	val onActionDone = MutableEventFlow<ReversibleAction>()

	val items = works.map {
		it?.toUiList() ?: listOf(LoadingState)
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, listOf(LoadingState))

	val hasPausedWorks = works.map {
		it?.any { x -> x.canResume } == true
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), false)

	val hasActiveWorks = works.map {
		it?.any { x -> x.canPause } == true
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), false)

	val hasCancellableWorks = works.map {
		it?.any { x -> !x.workState.isFinished } == true
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), false)

	fun cancel(id: UUID) {
		launchJob(Dispatchers.Default) {
			workScheduler.cancel(id)
		}
	}

	fun cancel(ids: Set<Long>) {
		launchJob(Dispatchers.Default) {
			val snapshot = works.value ?: return@launchJob
			for (work in snapshot) {
				if (work.id.mostSignificantBits in ids) {
					workScheduler.cancel(work.id)
				}
			}
			onActionDone.call(ReversibleAction(Res.string.downloads_cancelled, null))
		}
	}

	fun cancelAll() {
		launchJob(Dispatchers.Default) {
			workScheduler.cancelAll()
			onActionDone.call(ReversibleAction(Res.string.downloads_cancelled, null))
		}
	}

	fun pause(ids: Set<Long>) {
		val snapshot = works.value ?: return
		for (work in snapshot) {
			if (work.id.mostSignificantBits in ids) {
				workScheduler.pause(work.id)
			}
		}
		onActionDone.call(ReversibleAction(Res.string.downloads_paused, null))
	}

	fun pauseAll() {
		val snapshot = works.value ?: return
		var isPaused = false
		for (work in snapshot) {
			if (work.canPause) {
				workScheduler.pause(work.id)
				isPaused = true
			}
		}
		if (isPaused) {
			onActionDone.call(ReversibleAction(Res.string.downloads_paused, null))
		}
	}

	fun resumeAll() {
		val snapshot = works.value ?: return
		var isResumed = false
		for (work in snapshot) {
			if (work.workState == WorkInfo.State.RUNNING && work.isPaused) {
				workScheduler.resume(work.id)
				isResumed = true
			}
		}
		if (isResumed) {
			onActionDone.call(ReversibleAction(Res.string.downloads_resumed, null))
		}
	}

	fun resume(ids: Set<Long>) {
		val snapshot = works.value ?: return
		for (work in snapshot) {
			if (work.id.mostSignificantBits in ids) {
				workScheduler.resume(work.id)
			}
		}
		onActionDone.call(ReversibleAction(Res.string.downloads_resumed, null))
	}

	fun remove(ids: Set<Long>) {
		launchJob(Dispatchers.Default) {
			val snapshot = works.value ?: return@launchJob
			val uuids = HashSet<UUID>(ids.size)
			for (work in snapshot) {
				if (work.id.mostSignificantBits in ids) {
					uuids.add(work.id)
				}
			}
			workScheduler.delete(uuids)
			onActionDone.call(ReversibleAction(Res.string.downloads_removed, null))
		}
	}

	fun removeCompleted() {
		launchJob(Dispatchers.Default) {
			workScheduler.removeCompleted()
			onActionDone.call(ReversibleAction(Res.string.downloads_removed, null))
		}
	}

	fun allIds(): Set<Long> = works.value?.mapToSet {
		it.id.mostSignificantBits
	} ?: emptySet()

	fun expandCollapse(item: DownloadItemModel) {
		expanded.update {
			if (item.id in it) {
				it - item.id
			} else {
				it + item.id
			}
		}
	}

	private suspend fun List<WorkInfo>.toDownloadsList(exp: Set<UUID>): List<DownloadItemModel> {
		if (isEmpty()) {
			return emptyList()
		}
		val list = mapNotNullTo(ArrayList(size)) { it.toUiModel(it.id in exp) }
		list.sortByDescending { it.timestamp }
		return list
	}

	private fun List<DownloadItemModel>.toUiList(): List<ListModel> {
		if (isEmpty()) {
			return emptyStateList()
		}
		val groups = groupBy { it.group }
		return buildList {
			for (group in DownloadGroup.entries) {
				val items = groups[group] ?: continue
				val header = when (group) {
					DownloadGroup.ACTIVE,
					DownloadGroup.STOPPED -> null

					DownloadGroup.UP_NEXT -> Res.string.downloads_up_next
					DownloadGroup.READY -> Res.string.downloads_ready
					DownloadGroup.CANCELLED -> Res.string.canceled
				}
				if (header != null) {
					add(ListHeader(header))
				}
				// What waits starts in the order it was added
				addAll(if (group == DownloadGroup.UP_NEXT) items.asReversed() else items)
			}
		}
	}

	private suspend fun WorkInfo.toUiModel(isExpanded: Boolean): DownloadItemModel? {
		val workData = outputData.takeUnless { it.isEmpty }
			?: progress.takeUnless { it.isEmpty }
			?: workScheduler.getInputData(id)
			?: return null
		val mangaId = DownloadState.getMangaId(workData)
		if (mangaId == 0L) return null
		val manga = getManga(mangaId) ?: return null
		val chapters = synchronized(chaptersCache) {
			chaptersCache.getOrPut(id) {
				observeChapters(manga, id)
			}
		}
		return DownloadItemModel(
			id = id,
			workState = state,
			manga = manga,
			error = DownloadState.getError(workData),
			isIndeterminate = DownloadState.isIndeterminate(workData),
			isPaused = DownloadState.isPaused(workData),
			max = DownloadState.getMax(workData),
			progress = DownloadState.getProgress(workData),
			eta = DownloadState.getEta(workData),
			isStuck = DownloadState.isStuck(workData),
			timestamp = DownloadState.getTimestamp(workData),
			chaptersDownloaded = DownloadState.getDownloadedChapters(workData),
			isExpanded = isExpanded,
			chapters = chapters,
		).withDetails(manga, constraints.requiredNetworkType == NetworkType.UNMETERED)
	}

	private suspend fun DownloadItemModel.withDetails(manga: Manga, needsUnmetered: Boolean): DownloadItemModel =
		when (group) {
			DownloadGroup.ACTIVE,
			DownloadGroup.CANCELLED -> this

			DownloadGroup.UP_NEXT -> copy(
				isWaitingForWifi = needsUnmetered && !workState.isFinished && !isPaused &&
					connectivity?.isActiveNetworkMetered == true,
				isWaitingForNetwork = !workState.isFinished && !isPaused && connectivity?.activeNetwork == null,
			)

			DownloadGroup.STOPPED -> copy(lowSpaceBytes = lowSpace(id))
			DownloadGroup.READY -> copy(
				saved = synchronized(savedCache) {
					savedCache.getOrPut(id) { observeSaved(manga) }
				},
			)
		}

	private suspend fun lowSpace(workId: UUID): Long? {
		// The folder of a download never changes, while its free space does
		val dir = destinations[workId]
			?: (workScheduler.getTask(workId)?.destination ?: localStorageManager.getDefaultWriteableDir())
				?.also { destinations[workId] = it }
			?: return null
		return runInterruptible(Dispatchers.IO) { dir.usableSpace }.takeIf { it < LOW_SPACE_BYTES }
	}

	// Measuring reads every file, so it waits until a card asks for it
	private fun observeSaved(manga: Manga): StateFlow<SavedDownload?> = flow {
		suspend fun measure(): SavedDownload? {
			val local = localMangaRepository.findSavedManga(manga) ?: return null
			return SavedDownload(local.manga.chapters?.size ?: 0, local.file.computeSize())
		}
		emit(measure())
		localStorageChanges.collect {
			// Null stands for a deletion, which does not say which manga it was
			if (it == null || it.manga.id == manga.id) {
				emit(measure())
			}
		}
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Lazily, null)

	private fun emptyStateList() = listOf(
		EmptyState(
			textPrimary = Res.string.text_downloads_list_holder,
			textSecondary = Res.string.downloads_empty_hint,
			icon = Res.drawable.ic_download,
		),
	)

	private suspend fun getManga(mangaId: Long): Manga? {
		mangaCache[mangaId]?.let {
			return it
		}
		return cacheMutex.withLock {
			mangaCache.getOrElse(mangaId) {
				mangaDataRepository.findMangaById(mangaId, withChapters = true)?.also {
					mangaCache[mangaId] = it
				} ?: return null
			}
		}
	}

	private fun observeChapters(manga: Manga, workId: UUID): StateFlow<List<DownloadChapter>?> = flow {
		val chapterIds = workScheduler.getTask(workId)?.chaptersIds
		val chapters = (tryLoad(manga) ?: manga).chapters ?: return@flow

		suspend fun mapChapters(): List<DownloadChapter> {
			val size = chapterIds?.size ?: chapters.size
			val localChapters =
				localMangaRepository.findSavedManga(manga)?.manga?.chapters?.mapToSet { it.id }.orEmpty()
			return chapters.mapNotNullTo(ArrayList(size)) {
				if (chapterIds == null || it.id in chapterIds) {
					DownloadChapter(
						number = it.numberString(),
						name = it.name,
						isDownloaded = it.id in localChapters,
					)
				} else {
					null
				}
			}
		}
		emit(mapChapters())
		localStorageChanges.collect {
			if (it?.manga?.id == manga.id) {
				emit(mapChapters())
			}
		}
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, null)

	private suspend fun tryLoad(manga: Manga) = runCatchingCancellable {
		mangaRepositoryFactory.create(manga.source).getDetails(manga)
	}.getOrNull()
}
