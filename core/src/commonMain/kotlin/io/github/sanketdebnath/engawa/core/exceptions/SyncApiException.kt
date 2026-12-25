package io.github.sanketdebnath.engawa.core.exceptions

class SyncApiException(
	message: String,
	val code: Int,
) : RuntimeException(message)
