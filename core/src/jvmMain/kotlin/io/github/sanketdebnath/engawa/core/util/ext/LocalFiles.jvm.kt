package io.github.sanketdebnath.engawa.core.util.ext

import java.io.File
import java.nio.file.attribute.BasicFileAttributes
import kotlin.io.path.readAttributes

actual val File.creationTime: Long
	get() = toPath().readAttributes<BasicFileAttributes>().creationTime().toMillis()
