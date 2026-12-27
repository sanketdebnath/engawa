package io.github.sanketdebnath.engawa.history.domain.model

import io.github.sanketdebnath.engawa.core.model.MangaHistory
import org.koitharu.kotatsu.parsers.model.Manga

data class MangaWithHistory(
	val manga: Manga,
	val history: MangaHistory
)
