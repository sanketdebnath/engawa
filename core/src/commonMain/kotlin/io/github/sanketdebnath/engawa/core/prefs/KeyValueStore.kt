package io.github.sanketdebnath.engawa.core.prefs

import kotlinx.coroutines.flow.Flow

/**
 * Named values that outlive the app: SharedPreferences on Android, a file on desktop.
 * The names of its functions are those of SharedPreferences, which existing installations keep using.
 */
interface KeyValueStore {

	val all: Map<String, Any?>

	/** The key of each value as it changes, or null after everything was cleared. */
	val changes: Flow<String?>

	fun getString(key: String, default: String?): String?

	fun getStringSet(key: String, default: Set<String>?): Set<String>?

	fun getInt(key: String, default: Int): Int

	fun getFloat(key: String, default: Float): Float

	fun getBoolean(key: String, default: Boolean): Boolean

	/** Applies all changes of the block at once. */
	fun edit(block: Editor.() -> Unit)

	interface Editor {

		fun putString(key: String, value: String?)

		fun putStringSet(key: String, value: Set<String>?)

		fun putInt(key: String, value: Int)

		fun putLong(key: String, value: Long)

		fun putFloat(key: String, value: Float)

		fun putBoolean(key: String, value: Boolean)

		fun remove(key: String)

		/** Happens before the other changes of the same block, wherever it is called. */
		fun clear()
	}
}

inline fun <reified E : Enum<E>> KeyValueStore.getEnumValue(key: String): E? {
	val name = getString(key, null) ?: return null
	return enumValues<E>().find { it.name == name }
}

inline fun <reified E : Enum<E>> KeyValueStore.getEnumValue(key: String, default: E): E = getEnumValue<E>(key) ?: default

fun KeyValueStore.Editor.putEnumValue(key: String, value: Enum<*>?) = putString(key, value?.name)
