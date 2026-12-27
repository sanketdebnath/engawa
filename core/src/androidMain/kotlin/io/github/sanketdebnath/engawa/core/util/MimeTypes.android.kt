package io.github.sanketdebnath.engawa.core.util

import android.os.Build
import android.webkit.MimeTypeMap
import java.io.File
import java.nio.file.Files

internal actual fun extensionOf(mimeType: String): String? =
	MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)

internal actual fun probeContentType(file: File): String? =
	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Files.probeContentType(file.toPath()) else null
