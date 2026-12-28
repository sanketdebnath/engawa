package io.github.sanketdebnath.engawa.search.domain

/** What the reader has searched before. */
interface SearchHistory {

	/** Searches that contain [query], the last one first. */
	suspend fun find(query: String, limit: Int): List<String>

	fun save(query: String)

	suspend fun delete(query: String)

	suspend fun clear()

	suspend fun count(): Int
}
