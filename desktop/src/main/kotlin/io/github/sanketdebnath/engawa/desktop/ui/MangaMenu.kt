package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.copy_link
import io.github.sanketdebnath.engawa.desktop.resources.open_website
import io.github.sanketdebnath.engawa.ui.resources.ic_delete
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/**
 * What a list does with its manga besides showing them.
 *
 * @param markAsRead null where the list says nothing about reading
 * @param removal null where the manga cannot be taken out of the list
 */
class MangaActions(val markAsRead: ((Set<Manga>) -> Unit)? = null, val removal: Removal? = null)

/**
 * @param shortTitle names it in the menu of a single manga, beside [menuIcon]
 * @param support says what is kept
 */
class Removal(
	val title: StringResource,
	val shortTitle: StringResource = title,
	val menuIcon: DrawableResource = SharedRes.drawable.ic_delete,
	val support: StringResource? = null,
	val remove: (Set<Long>) -> Unit,
)

/**
 * @param key does the same without the menu
 * @param startsGroup draws a line above it
 */
class MenuEntry(
	val title: String,
	val icon: ImageVector,
	val key: String? = null,
	val startsGroup: Boolean = false,
	val onClick: () -> Unit,
)

/** What a right-click on a manga offers: [entries], and its page on the website. */
@Composable
fun MangaMenu(
	manga: Manga,
	entries: @Composable () -> List<MenuEntry> = { emptyList() },
	content: @Composable () -> Unit,
) = ContextMenu({ entries() + websiteEntries(manga) }, content)

/** Opens where the right button of the mouse is pressed. */
@Composable
fun ContextMenu(entries: @Composable () -> List<MenuEntry>, content: @Composable () -> Unit) {
	var place by remember { mutableStateOf<IntOffset?>(null) }
	Box(
		Modifier.onPointerEvent(PointerEventType.Press) { event ->
			if (event.buttons.isSecondaryPressed) place = event.changes.first().position.round()
		},
		propagateMinConstraints = true,
	) {
		content()
		place?.let { opened ->
			val all = entries()
			if (all.isEmpty()) return@let
			Box(Modifier.matchParentSize()) {
				Box(Modifier.offset { opened }) {
					EntryMenu(all) { place = null }
				}
			}
		}
	}
}

@Composable
fun EntryMenu(entries: List<MenuEntry>, onDismiss: () -> Unit) {
	CloseOnEscape(onDismiss)
	DropdownMenu(
		expanded = true,
		onDismissRequest = onDismiss,
		shape = RoundedCornerShape(28.dp),
		containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
		border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
	) {
		for (entry in entries) {
			if (entry.startsGroup) {
				HorizontalDivider(
					Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
					color = MaterialTheme.colorScheme.outlineVariant,
				)
			}
			DropdownMenuItem(
				text = { Text(entry.title, style = MaterialTheme.typography.labelLarge) },
				onClick = {
					onDismiss()
					entry.onClick()
				},
				modifier = Modifier
					.padding(horizontal = 8.dp)
					.widthIn(min = 276.dp)
					.heightIn(min = 48.dp)
					.clip(RoundedCornerShape(20.dp)),
				leadingIcon = { Icon(entry.icon, contentDescription = null) },
				trailingIcon = entry.key?.let { key ->
					{
						Text(
							key,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
							style = MaterialTheme.typography.bodySmall,
						)
					}
				},
				colors = MenuDefaults.itemColors(leadingIconColor = MaterialTheme.colorScheme.onSurface),
			)
		}
	}
}

@Composable
private fun websiteEntries(manga: Manga): List<MenuEntry> {
	val address = webAddress(manga.publicUrl) ?: return emptyList()
	return listOf(
		MenuEntry(stringResource(Res.string.open_website), Icons.OpenExternal) { openWebsite(address) },
		MenuEntry(stringResource(Res.string.copy_link), Icons.Share) { copyText(address.toString()) },
	)
}

fun copyText(text: String) =
	Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
