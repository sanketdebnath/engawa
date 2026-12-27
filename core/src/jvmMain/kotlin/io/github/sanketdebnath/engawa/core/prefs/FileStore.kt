package io.github.sanketdebnath.engawa.core.prefs

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Settings in a JSON file. Only one store at a time may use a file. */
class FileStore(private val file: File) : KeyValueStore {

	private val mutableChanges = MutableSharedFlow<String?>(extraBufferCapacity = Int.MAX_VALUE)

	@Volatile
	override var all: Map<String, Any?> = read()
		private set

	override val changes: SharedFlow<String?> = mutableChanges.asSharedFlow()

	override fun getString(key: String, default: String?): String? = all[key] as String? ?: default

	override fun getStringSet(key: String, default: Set<String>?): Set<String>? =
		(all[key] as Set<*>?)?.filterIsInstanceTo(LinkedHashSet()) ?: default

	override fun getInt(key: String, default: Int): Int = (all[key] as Number?)?.toInt() ?: default

	override fun getFloat(key: String, default: Float): Float = (all[key] as Number?)?.toFloat() ?: default

	override fun getBoolean(key: String, default: Boolean): Boolean = all[key] as Boolean? ?: default

	@Synchronized
	override fun edit(block: KeyValueStore.Editor.() -> Unit) {
		val editor = Editor().apply(block)
		val old = all
		val new = if (editor.isCleared) HashMap() else HashMap(old)
		for ((key, value) in editor.values) {
			if (value == null) new.remove(key) else new[key] = value
		}
		if (new == old) {
			return
		}
		write(new)
		all = new
		if (editor.isCleared) {
			mutableChanges.tryEmit(null)
		}
		for (key in old.keys + new.keys) {
			if (old[key] != new[key]) {
				mutableChanges.tryEmit(key)
			}
		}
	}

	private fun read(): Map<String, Any?> {
		if (!file.exists()) {
			return emptyMap()
		}
		val json = try {
			JSONObject(file.readText())
		} catch (_: JSONException) {
			// Starting with the default settings is better than not starting, and the old file can still be looked at
			file.copyTo(File(file.path + ".broken"), overwrite = true)
			return emptyMap()
		}
		return json.keySet().associateWith { key ->
			val value = json.get(key)
			if (value is JSONArray) value.mapTo(LinkedHashSet()) { it.toString() } else value
		}
	}

	/** Replaces the file in one step, so that a crash leaves either the old or the new one. */
	private fun write(values: Map<String, Any?>) {
		val folder = file.absoluteFile.parentFile
		Files.createDirectories(folder.toPath())
		val part = File(folder, file.name + ".part")
		part.writeText(JSONObject(values).toString(2))
		Files.move(part.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
	}

	private class Editor : KeyValueStore.Editor {

		val values = LinkedHashMap<String, Any?>()

		var isCleared = false
			private set

		override fun putString(key: String, value: String?) = put(key, value)

		override fun putStringSet(key: String, value: Set<String>?) = put(key, value?.toSet())

		override fun putInt(key: String, value: Int) = put(key, value)

		override fun putLong(key: String, value: Long) = put(key, value)

		override fun putFloat(key: String, value: Float) = put(key, value)

		override fun putBoolean(key: String, value: Boolean) = put(key, value)

		override fun remove(key: String) = put(key, null)

		override fun clear() {
			isCleared = true
		}

		private fun put(key: String, value: Any?) {
			values[key] = value
		}
	}
}
