package io.github.sanketdebnath.engawa.core.util

import java.io.File
import java.nio.file.Files

/** Only images are ever named by their type. */
internal actual fun extensionOf(mimeType: String): String? = when (mimeType) {
	"image/jpeg", "image/jpg" -> "jpg"
	"image/svg+xml" -> "svg"
	"image/x-icon", "image/vnd.microsoft.icon" -> "ico"
	else -> mimeType.takeIf { it.startsWith("image/") }?.substringAfter('/')
}

internal actual fun probeContentType(file: File): String? = Files.probeContentType(file.toPath())
