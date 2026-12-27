package io.github.sanketdebnath.engawa.core.util.ext

import android.os.Build
import java.io.File
import java.nio.file.attribute.BasicFileAttributes
import kotlin.io.path.readAttributes

actual val File.creationTime: Long
	get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
		toPath().readAttributes<BasicFileAttributes>().creationTime().toMillis()
	} else {
		lastModified()
	}
