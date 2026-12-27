package io.github.sanketdebnath.engawa.core.util.ext

/** Set once at the start, because the shared code cannot see how the app was built. */
@Volatile
var isDebugLogEnabled = false

fun Throwable.printStackTraceDebug() {
	if (isDebugLogEnabled) {
		printStackTrace()
	}
}

inline fun logDebug(tag: String, message: () -> String) {
	if (isDebugLogEnabled) {
		println("$tag: ${message()}")
	}
}
