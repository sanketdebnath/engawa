package io.github.sanketdebnath.engawa.local.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.comics_archive
import io.github.sanketdebnath.engawa.ui.resources.comics_archive_import_description
import io.github.sanketdebnath.engawa.ui.resources.folder_with_images
import io.github.sanketdebnath.engawa.ui.resources.folder_with_images_import_description
import io.github.sanketdebnath.engawa.ui.resources.ic_file_zip
import io.github.sanketdebnath.engawa.ui.resources.ic_folder_file
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val ArchiveColor = Color(0xFF2B4F86)
private val FolderColor = Color(0xFF1D6B4D)

/** The two kinds of manga that readers can bring in themselves. */
@Composable
fun ImportChoices(onFiles: () -> Unit, onFolder: () -> Unit, modifier: Modifier = Modifier) = Row(
	modifier = modifier.height(IntrinsicSize.Max),
	horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
	val tile = Modifier
		.weight(1f)
		.fillMaxHeight()
	Choice(
		title = Res.string.comics_archive,
		description = Res.string.comics_archive_import_description,
		icon = Res.drawable.ic_file_zip,
		color = ArchiveColor,
		modifier = tile,
		onClick = onFiles,
	)
	Choice(
		title = Res.string.folder_with_images,
		description = Res.string.folder_with_images_import_description,
		icon = Res.drawable.ic_folder_file,
		color = FolderColor,
		modifier = tile,
		onClick = onFolder,
	)
}

@Composable
private fun Choice(
	title: StringResource,
	description: StringResource,
	icon: DrawableResource,
	color: Color,
	modifier: Modifier,
	onClick: () -> Unit,
) = PressableSurface(
	onClick = onClick,
	corners = Corners(34.dp),
	color = color,
	contentColor = Color.White,
	modifier = modifier,
) {
	Column(
		modifier = Modifier
			.heightIn(min = 230.dp)
			.padding(horizontal = 18.dp, vertical = 20.dp),
		verticalArrangement = Arrangement.SpaceBetween,
	) {
		Icon(painterResource(icon), contentDescription = null, Modifier.size(56.dp))
		Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
			Text(stringResource(title), style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp))
			Text(stringResource(description), style = MaterialTheme.typography.bodyMedium)
		}
	}
}
