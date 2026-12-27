package io.github.sanketdebnath.engawa.core.prefs

import android.content.SharedPreferences
import io.github.sanketdebnath.engawa.core.util.ext.observeChanges
import kotlinx.coroutines.flow.Flow
import androidx.core.content.edit as editPreferences

/** The same SharedPreferences that the settings screens write to. */
class PreferencesStore(private val prefs: SharedPreferences) : KeyValueStore {

	override val all: Map<String, Any?>
		get() = prefs.all

	override val changes: Flow<String?>
		get() = prefs.observeChanges()

	override fun getString(key: String, default: String?): String? = prefs.getString(key, default)

	override fun getStringSet(key: String, default: Set<String>?): Set<String>? = prefs.getStringSet(key, default)

	override fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)

	override fun getFloat(key: String, default: Float): Float = prefs.getFloat(key, default)

	override fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)

	override fun edit(block: KeyValueStore.Editor.() -> Unit) = prefs.editPreferences { Editor(this).block() }

	private class Editor(private val editor: SharedPreferences.Editor) : KeyValueStore.Editor {

		override fun putString(key: String, value: String?) {
			editor.putString(key, value)
		}

		override fun putStringSet(key: String, value: Set<String>?) {
			editor.putStringSet(key, value)
		}

		override fun putInt(key: String, value: Int) {
			editor.putInt(key, value)
		}

		override fun putLong(key: String, value: Long) {
			editor.putLong(key, value)
		}

		override fun putFloat(key: String, value: Float) {
			editor.putFloat(key, value)
		}

		override fun putBoolean(key: String, value: Boolean) {
			editor.putBoolean(key, value)
		}

		override fun remove(key: String) {
			editor.remove(key)
		}

		override fun clear() {
			editor.clear()
		}
	}
}
