package io.github.sanketdebnath.engawa.core.model

import java.time.Instant

data class MangaHistory(
	val createdAt: Instant,
	val updatedAt: Instant,
	val chapterId: Long,
	val page: Int,
	val scroll: Int,
	val percent: Float,
	val chaptersCount: Int,
)
