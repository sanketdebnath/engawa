package io.github.sanketdebnath.engawa.desktop

import java.io.File

private const val DATA_ARGUMENT = "--data="

/** The folder for the library, unless `--data=folder` names another one. */
fun dataFolder(
	arguments: Array<String>,
	system: String = System.getProperty("os.name"),
	home: File = File(System.getProperty("user.home")),
	environment: (String) -> String? = System::getenv,
): File {
	arguments.firstOrNull { it.startsWith(DATA_ARGUMENT) }?.let { return File(it.removePrefix(DATA_ARGUMENT)) }
	if (system.startsWith("Windows")) {
		val local = environment("LOCALAPPDATA")?.let(::File) ?: File(home, "AppData/Local")
		return File(local, "Engawa")
	}
	// The standard for Linux says to ignore a relative path here
	val shared = environment("XDG_DATA_HOME")?.let(::File)?.takeIf { it.isAbsolute } ?: File(home, ".local/share")
	return File(shared, "engawa")
}
