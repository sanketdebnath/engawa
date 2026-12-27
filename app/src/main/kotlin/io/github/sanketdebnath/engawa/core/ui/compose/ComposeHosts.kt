package io.github.sanketdebnath.engawa.core.ui.compose

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.appcompat.app.AppCompatDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.viewbinding.ViewBinding
import coil3.ImageLoader
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import dev.chrisbanes.haze.HazeState
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseActivity
import io.github.sanketdebnath.engawa.core.ui.sheet.BaseAdaptiveSheet
import io.github.sanketdebnath.engawa.library.ui.PaneMargin
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import javax.inject.Inject
import com.google.android.material.R as materialR

/** As tall as the space below the content of a sheet, so that nothing is faded at its end. */
private val FadeHeight = 20.dp

/** Lets the activity and sheet base classes, which are built around view binding, hold a Compose screen. */
class ComposeBinding(val composeView: ComposeView) : ViewBinding {

	override fun getRoot(): View = composeView
}

/** A full screen drawn in Compose. It keeps the app lock and screenshot rules of [BaseActivity]. */
abstract class ComposeActivity : BaseActivity<ComposeBinding>() {

	@Inject
	lateinit var settings: AppSettings

	@Inject
	lateinit var imageLoader: ImageLoader

	/** Where snackbars attach. */
	protected val snackbarHost: View
		get() = viewBinding.root

	protected fun setScreen(content: @Composable () -> Unit) {
		setContentView(ComposeBinding(ComposeView(this)))
		viewBinding.composeView.setContent {
			val isGlassEnabled by remember {
				settings.observeAsFlow(AppSettings.KEY_GLASS) { isGlassEnabled }
			}.collectAsStateWithLifecycle(settings.isGlassEnabled)
			val glassState = remember(isGlassEnabled) {
				if (isGlassEnabled && isGlassSupported) HazeState() else null
			}
			EngawaTheme(imageLoader, glassState) { FadeBehindButtons(content) }
		}
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat = insets
}

@Composable
fun FadeBehindButtons(content: @Composable () -> Unit) {
	Box(Modifier.fadeBehindButtons(), propagateMinConstraints = true) { content() }
}

/**
 * Keeps Android's three buttons readable above scrolling content that reaches the bottom of the window.
 * With gestures there is nothing to protect.
 */
@Composable
fun Modifier.fadeBehindButtons(): Modifier {
	val color = MaterialTheme.colorScheme.surface
	val buttons = WindowInsets.tappableElement
	return drawWithContent {
		drawContent()
		val height = buttons.getBottom(this).toFloat()
		if (height > 0f) {
			val top = size.height - height
			drawRect(
				brush = Brush.verticalGradient(
					0f to color.copy(alpha = 0f),
					0.35f to color.copy(alpha = 0.9f),
					startY = top,
					endY = size.height,
				),
				topLeft = Offset(0f, top),
			)
		}
	}
}

/** A bottom sheet drawn in Compose. On tablets it opens from the side, like the older sheets. */
abstract class ComposeSheet : BaseAdaptiveSheet<ComposeBinding>() {

	@Inject
	lateinit var imageLoader: ImageLoader

	/** For a page that needs the width of a tablet, instead of a card at the side. */
	protected open val isPageOnTablets = false

	protected val isFullWindow: Boolean
		get() = isPageOnTablets && resources.configuration.let { hasRoomForPane(it.screenWidthDp, it.screenHeightDp) }

	@Composable
	protected abstract fun Content()

	override fun onCreateViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
		ComposeBinding(ComposeView(inflater.context))

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
		binding.composeView.setContent {
			EngawaTheme(imageLoader) { Content() }
		}
	}

	override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
		val dialog = if (isFullWindow) {
			AppCompatDialog(requireContext(), theme)
		} else {
			super.onCreateDialog(savedInstanceState)
		}
		// A sheet has its own window, which does not inherit the screenshot protection of the screen below
		val activityFlags = requireActivity().window.attributes.flags
		if (activityFlags and WindowManager.LayoutParams.FLAG_SECURE != 0) {
			dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
		}
		return dialog
	}

	override fun onStart() {
		super.onStart()
		if (isFullWindow) {
			dialog?.window?.let { window ->
				WindowCompat.setDecorFitsSystemWindows(window, false)
				window.setBackgroundDrawable(null)
				window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
			}
		}
		// The sheet draws its own shape
		dialog?.findViewById<View>(materialR.id.design_bottom_sheet)?.background = null
		// Half open, the footer of a tall sheet would start below the screen
		(dialog as? BottomSheetDialog)?.behavior?.takeIf { it.isFitToContents }?.let {
			it.skipCollapsed = true
			it.state = BottomSheetBehavior.STATE_EXPANDED
		}
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat = insets
}

/**
 * The surface of a sheet, with its handle and title. At the side of a tablet it is as tall as the window and has a
 * button to close it, because a handle at the top would promise that it can be dragged down.
 *
 * @param isScrollable false when [content] has a lazy list of its own. That list then needs [sheetScroll].
 * @param footer stays in place below the scrolling content
 */
@Composable
fun SheetScaffold(
	title: String?,
	modifier: Modifier = Modifier,
	isScrollable: Boolean = true,
	footer: (@Composable () -> Unit)? = null,
	content: @Composable ColumnScope.() -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	val isAtSide = booleanResource(R.bool.is_tablet)
	val window = LocalConfiguration.current
	// A phone on its side also has it at the side, but no height to spare for margins
	val isCard = isAtSide && hasRoomForPane(window.screenWidthDp, window.screenHeightDp)
	Surface(
		modifier = modifier
			.then(if (isCard) Modifier.systemBarsPadding().imePadding().padding(PaneMargin) else Modifier)
			.fillMaxWidth()
			.then(if (isAtSide) Modifier.fillMaxHeight() else Modifier),
		shape = when {
			isCard -> RoundedCornerShape(40.dp)
			isAtSide -> RoundedCornerShape(topStart = 38.dp, bottomStart = 38.dp)
			else -> RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp)
		},
		color = colors.surfaceContainerLow,
		contentColor = colors.onSurface,
	) {
		Column(if (isCard) Modifier else Modifier.navigationBarsPadding().imePadding()) {
			if (isAtSide) {
				SideSheetHeader(title)
			} else {
				Box(
					Modifier
						.align(Alignment.CenterHorizontally)
						.padding(top = 12.dp, bottom = 11.dp)
						.size(36.dp, 5.dp)
						.background(colors.onSurfaceVariant, CircleShape),
				)
			}
			Column(
				modifier = Modifier
					.weight(1f, fill = isCard)
					.then(if (isScrollable && footer != null) Modifier.fadeAtBottom(colors.surfaceContainerLow) else Modifier)
					.then(
						if (isScrollable) {
							Modifier
								.sheetScroll()
								.verticalScroll(rememberScrollState())
						} else {
							Modifier
						},
					)
					.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
				verticalArrangement = Arrangement.spacedBy(20.dp),
			) {
				if (title != null && !isAtSide) {
					SheetTitle(title)
				}
				content()
			}
			if (footer != null) {
				Box(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) { footer() }
			}
		}
	}
}

@Composable
private fun SheetTitle(title: String, modifier: Modifier = Modifier) = Text(
	text = title,
	modifier = modifier.semantics { heading() },
	style = MaterialTheme.typography.titleLarge,
)

@Composable
private fun SideSheetHeader(title: String?) {
	val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		if (title != null) {
			SheetTitle(title, Modifier.weight(1f))
		} else {
			Spacer(Modifier.weight(1f))
		}
		IconButton(onClick = { backDispatcher?.onBackPressed() }) {
			Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.close))
		}
	}
}

/** Shows that there is more below, where scrolling content would otherwise be cut off by a button. */
private fun Modifier.fadeAtBottom(color: Color): Modifier = drawWithContent {
	drawContent()
	val top = size.height - FadeHeight.toPx()
	drawRect(
		brush = Brush.verticalGradient(listOf(color.copy(alpha = 0f), color), startY = top, endY = size.height),
		topLeft = Offset(0f, top),
	)
}

/** Hands leftover scrolling to the sheet, so that it can be dragged away from the top of a list. */
@Composable
fun Modifier.sheetScroll(): Modifier = nestedScroll(rememberNestedScrollInteropConnection())
