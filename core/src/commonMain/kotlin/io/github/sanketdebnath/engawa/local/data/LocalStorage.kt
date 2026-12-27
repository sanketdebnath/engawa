package io.github.sanketdebnath.engawa.local.data

import java.io.File

/** The folders that hold manga. */
interface LocalStorage {

	suspend fun getReadableDirs(): List<File>

	suspend fun getWriteableDirs(): List<File>

	suspend fun getDefaultWriteableDir(): File?
}
