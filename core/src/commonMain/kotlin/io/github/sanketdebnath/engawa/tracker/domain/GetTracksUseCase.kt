package io.github.sanketdebnath.engawa.tracker.domain

import io.github.sanketdebnath.engawa.tracker.domain.model.MangaTracking

class GetTracksUseCase(
	private val repository: TrackingRepository,
) {

	suspend operator fun invoke(limit: Int): List<MangaTracking> {
		repository.updateTracks()
		return repository.getTracks(offset = 0, limit = limit)
	}
}
