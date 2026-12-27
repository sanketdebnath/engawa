package io.github.sanketdebnath.engawa.core.cache

class ExpiringValue<T>(
	private val value: T,
	private val expiresAt: Long,
	private val uptime: () -> Long,
) {

	val isExpired: Boolean
		get() = uptime() >= expiresAt

	fun get(): T? = if (isExpired) null else value
}
