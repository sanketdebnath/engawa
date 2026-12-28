package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.arrange_your_sources
import io.github.sanketdebnath.engawa.desktop.resources.choose_languages
import io.github.sanketdebnath.engawa.desktop.resources.close
import io.github.sanketdebnath.engawa.desktop.resources.look_inside_first
import io.github.sanketdebnath.engawa.desktop.resources.website
import io.github.sanketdebnath.engawa.explore.data.SourceCard
import io.github.sanketdebnath.engawa.explore.ui.AddSourceColor
import io.github.sanketdebnath.engawa.explore.ui.PinButton
import io.github.sanketdebnath.engawa.explore.ui.SourceDeckItem
import io.github.sanketdebnath.engawa.explore.ui.SourceDeckViewModel
import io.github.sanketdebnath.engawa.explore.ui.SourceFactList
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.SourceOption
import io.github.sanketdebnath.engawa.explore.ui.title
import io.github.sanketdebnath.engawa.settings.sources.catalog.workingCountText
import io.github.sanketdebnath.engawa.ui.resources.clear_cookies
import io.github.sanketdebnath.engawa.ui.resources.cookies_cleared
import io.github.sanketdebnath.engawa.ui.resources.ic_dice
import io.github.sanketdebnath.engawa.ui.resources.ic_language
import io.github.sanketdebnath.engawa.ui.resources.ic_reorder_handle
import io.github.sanketdebnath.engawa.ui.resources.ic_web
import io.github.sanketdebnath.engawa.ui.resources.loading_
import io.github.sanketdebnath.engawa.ui.resources.options
import io.github.sanketdebnath.engawa.ui.resources.source_add_hint
import io.github.sanketdebnath.engawa.ui.resources.source_random
import io.github.sanketdebnath.engawa.ui.resources.source_remove
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/**
 * What can be done with the chosen source besides browsing it.
 *
 * @param onClose null where the pane always stands beside the sources
 */
@Composable
fun SourcePane(
	item: SourceDeckItem,
	model: SourceDeckViewModel,
	library: Library,
	state: WindowState,
	onClose: (() -> Unit)?,
	modifier: Modifier,
) = Surface(modifier, shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
	Column(
		Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		when (item) {
			is SourceDeckItem.Source -> AboutSource(item, model, library, onClose)
			is SourceDeckItem.Add -> AboutCatalogue(library, state, onClose)
		}
	}
}

@Composable
private fun ColumnScope.AboutSource(
	item: SourceDeckItem.Source,
	model: SourceDeckViewModel,
	library: Library,
	onClose: (() -> Unit)?,
) {
	val card = item.card
	Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
		SourceMark(card.source, 56.dp)
		Title(item.title(), Modifier.weight(1f))
		PinButton(card) { model.setPinned(listOf(card.source), !card.source.isPinned) }
		CloseButton(onClose)
	}
	SourceFactList(card, signIn = null)
	Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
		val isLoading by model.isLoading.collectAsState()
		val website = remember(card.source.name) { model.websiteOf(card.source)?.let(::webAddress) }
		TonalButton(
			stringResource(if (isLoading) SharedRes.string.loading_ else SharedRes.string.source_random),
			vectorResource(SharedRes.drawable.ic_dice),
			{ model.openRandom(card.source) },
			Modifier.weight(1f),
		)
		website?.let {
			TonalButton(
				stringResource(Res.string.website), vectorResource(SharedRes.drawable.ic_web), { openWebsite(it) },
				Modifier.weight(1f),
			)
		}
	}
	SectionTitle(stringResource(SharedRes.string.options))
	Options(card, model, library)
}

@Composable
private fun Options(card: SourceCard, model: SourceDeckViewModel, library: Library) {
	val scope = rememberCoroutineScope()
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		SourceOption(stringResource(SharedRes.string.clear_cookies)) {
			scope.launch {
				library.discovery.clearCookies(card.source)
				model.onActionDone.call(ReversibleAction(SharedRes.string.cookies_cleared, null))
			}
		}
		if (card.canRemove) {
			SourceOption(stringResource(SharedRes.string.source_remove)) { model.disable(listOf(card.source)) }
		}
	}
}

@Composable
private fun ColumnScope.AboutCatalogue(library: Library, state: WindowState, onClose: (() -> Unit)?) {
	val sites by produceState<Pair<String?, Int>?>(null, library) { value = library.discovery.sitesInOwnLanguage() }
	Row(verticalAlignment = Alignment.CenterVertically) {
		Box(Modifier.size(56.dp).background(AddSourceColor, RoundedCornerShape(20.dp)), Alignment.Center) {
			Icon(Icons.Add, contentDescription = null, tint = Color.White)
		}
		Box(Modifier.weight(1f))
		CloseButton(onClose)
	}
	Title(stringResource(SharedRes.string.source_add_hint))
	sites?.let { (locale, count) ->
		Text(
			stringResource(Res.string.look_inside_first, workingCountText(count, locale)),
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			style = MaterialTheme.typography.bodyLarge,
		)
	}
	TonalButton(
		stringResource(Res.string.choose_languages),
		vectorResource(SharedRes.drawable.ic_language),
		{
			val page = Page.Catalogue()
			state.openPage(page)
			state.panel = Panel.CatalogueFilter(page.model(library))
		},
		Modifier.fillMaxWidth(),
	)
	TonalButton(
		stringResource(Res.string.arrange_your_sources),
		vectorResource(SharedRes.drawable.ic_reorder_handle),
		{ state.openPage(Page.Arrange()) },
		Modifier.fillMaxWidth(),
	)
}

@Composable
private fun Title(text: String, modifier: Modifier = Modifier) =
	Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)

@Composable
private fun CloseButton(onClose: (() -> Unit)?) {
	onClose?.let { RoundButton(Icons.Close, stringResource(Res.string.close), it) }
}
