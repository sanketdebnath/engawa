package io.github.sanketdebnath.engawa.local.domain

import io.github.sanketdebnath.engawa.core.util.MultiMutex
import org.koitharu.kotatsu.parsers.model.Manga

class MangaLock : MultiMutex<Manga>()
