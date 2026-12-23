package org.koitharu.kotatsu.core.util.ext

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.koitharu.kotatsu.R

fun NotificationCompat.Builder.setEngawaColor(context: Context): NotificationCompat.Builder =
	setColor(ContextCompat.getColor(context, R.color.engawa_primary))
