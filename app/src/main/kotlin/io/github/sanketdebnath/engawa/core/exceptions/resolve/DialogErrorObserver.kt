package io.github.sanketdebnath.engawa.core.exceptions.resolve

import android.view.View
import androidx.core.util.Consumer
import androidx.fragment.app.Fragment
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.isSerializable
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
		} else {
			val router = router()
			if (value is ParseException && router != null && value.isSerializable()) {
				actions += DialogAction(context.getString(R.string.details), isPrimary = onResolved == null) {
					router.showErrorDialog(value)
				}
			}
			if (onResolved != null) {
				actions += DialogAction(context.getString(R.string.try_again), isPrimary = true) { onResolved.accept(true) }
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
