package io.github.sanketdebnath.engawa.core.util.ext

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okio.FileSystem
import okio.IOException
import okio.Path
import org.jetbrains.annotations.Blocking
import java.io.BufferedReader
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/** The time of the last change where the system does not know when a file was created. */
expect val File.creationTime: Long

fun File.takeIfReadable() = takeIf { it.isReadable() }

fun File.takeIfWriteable() = takeIf { it.isWriteable() }

fun File.isReadable() = runCatching {
	canRead()
}.getOrDefault(false)

fun File.isWriteable() = runCatching {
	canWrite()
}.getOrDefault(false)

/** Of everything inside, if this is a folder. */
suspend fun File.computeSize(): Long = runInterruptible(Dispatchers.IO) {
	walk().filter { it.isFile }.sumOf { it.length() }
}

suspend fun File.deleteAwait()= runInterruptible(Dispatchers.IO) {
	delete() || deleteRecursively()
}

@Blocking
fun ZipFile.readText(entry: ZipEntry) = getInputStream(entry).use { output ->
	output.bufferedReader().use(BufferedReader::readText)
}

fun FileSystem.isDirectory(path: Path) = try {
	metadataOrNull(path)?.isDirectory == true
} catch (_: IOException) {
	false
}

fun FileSystem.isRegularFile(path: Path) = try {
	metadataOrNull(path)?.isRegularFile == true
} catch (_: IOException) {
	false
}
