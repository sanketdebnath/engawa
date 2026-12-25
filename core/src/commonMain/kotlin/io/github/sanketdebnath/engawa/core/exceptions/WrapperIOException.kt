package io.github.sanketdebnath.engawa.core.exceptions

import okio.IOException

class WrapperIOException(override val cause: Exception) : IOException(cause)
