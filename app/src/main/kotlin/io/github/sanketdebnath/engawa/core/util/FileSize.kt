package io.github.sanketdebnath.engawa.core.util

import android.content.Context
import io.github.sanketdebnath.engawa.R

enum class FileSize(private val multiplier: Int) {

	BYTES(1), KILOBYTES(1024), MEGABYTES(1024 * 1024);

	fun convert(amount: Long, target: FileSize): Long = amount * multiplier / target.multiplier

	fun format(context: Context, amount: Long): String =
		fileSizeText(amount * multiplier, context.getString(R.string.text_file_sizes))
}
