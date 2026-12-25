package io.github.sanketdebnath.engawa.core.parser

import io.github.sanketdebnath.engawa.core.cache.MemoryContentCache
import io.github.sanketdebnath.engawa.core.model.TestMangaSource
import org.koitharu.kotatsu.parsers.MangaLoaderContext

@Suppress("unused")
class TestMangaRepository(
	private val loaderContext: MangaLoaderContext,
	cache: MemoryContentCache
) : EmptyMangaRepository(TestMangaSource)
