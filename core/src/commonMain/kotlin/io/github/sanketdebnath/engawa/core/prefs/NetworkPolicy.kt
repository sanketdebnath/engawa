package io.github.sanketdebnath.engawa.core.prefs

enum class NetworkPolicy(
	private val key: Int,
) {

	NEVER(0),
	ALWAYS(1),
	NON_METERED(2);

	companion object {

		fun from(key: String?, default: NetworkPolicy): NetworkPolicy {
			val intKey = key?.toIntOrNull() ?: return default
			return NetworkPolicy.entries.find { it.key == intKey } ?: default
		}
	}
}
