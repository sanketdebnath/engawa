package org.koitharu.kotatsu.core.exceptions.resolve

import android.view.View
import androidx.core.util.Consumer
import androidx.fragment.app.Fragment
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.DialogAction
import org.koitharu.kotatsu.core.ui.compose.showDialog
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.core.util.ext.isSerializable
import org.koitharu.kotatsu.parsers.exception.ParseException

class DialogErrorObserver(
	host: View,
	fragment: Fragment?,
	resolver: ExceptionResolver?,
	private val onResolved: Consumer<Boolean>?,
) : ErrorObserver(host, fragment, resolver, onResolved) {

	constructor(
		host: View,
		fragment: Fragment?,
	) : this(host, fragment, null, null)

	override suspend fun emit(value: Throwable) {
		val context = activity ?: host.context
		val onClose = { onResolved?.accept(false) ?: Unit }
		val actions = mutableListOf(DialogAction(context.getString(R.string.close), onClick = onClose))
		if (canResolve(value)) {
			val title = context.getString(ExceptionResolver.getResolveStringId(value))
			actions += DialogAction(title, isPrimary = true) { resolve(value) }
		} else if (value is ParseException) {
			val router = router()
			if (router != null && value.isSerializable()) {
				actions += DialogAction(context.getString(R.string.details), isPrimary = true) {
					router.showErrorDialog(value)
				}
			}
		}
		context.showDialog(
			title = null,
			message = value.getDisplayMessage(host.context.resources),
			actions = actions,
			onCancel = onClose,
		)
	}
}
