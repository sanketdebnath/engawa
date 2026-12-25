package io.github.sanketdebnath.engawa.settings.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import io.github.sanketdebnath.engawa.core.ui.compose.SearchBackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.searchFieldColors
import javax.inject.Inject

/** Lies over the settings pages while the search is open. */
@AndroidEntryPoint
class SettingsSearchFragment : Fragment() {

	@Inject
	lateinit var imageLoader: ImageLoader

	private val viewModel: SettingsSearchViewModel by activityViewModels()

	override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
		return ComposeView(inflater.context).apply {
			setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
			setContent {
				EngawaTheme(imageLoader) { Screen() }
			}
		}
	}

	@Composable
	private fun Screen() {
		val results by viewModel.content.collectAsStateWithLifecycle()
		val listState = rememberLazyListState()
		LaunchedEffect(results.size) { listState.scrollToItem(0) }
		SearchBackHandler(enabled = true, onBack = viewModel::discardSearch)
		Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
			Column(
				Modifier
					.windowInsetsPadding(
						WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
					)
					.imePadding(),
			) {
				Header()
				SearchField()
				LazyColumn(
					modifier = Modifier.navigationBarsPadding(),
					state = listState,
					contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
					verticalArrangement = Arrangement.spacedBy(3.dp),
				) {
					item(key = "count") {
						SectionTitle(
							pluralStringResource(R.plurals.settings_search_results, results.size, results.size),
							Modifier.padding(bottom = 7.dp),
						)
					}
					itemsIndexed(results, key = { _, item -> item.fragmentClass.name + item.key }) { index, item ->
						ActionRow(
							title = item.title.toString(),
							corners = Corners.column(index, results.size, 26.dp),
							onClick = { viewModel.navigateToPreference(item) },
							support = item.breadcrumbs.joinToString(stringResource(R.string.breadcrumbs_separator)),
							color = MaterialTheme.colorScheme.surfaceContainerLow,
						)
					}
				}
			}
		}
	}

	@Composable
	private fun Header() {
		Row(
			modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
			horizontalArrangement = Arrangement.spacedBy(4.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = viewModel::discardSearch)
			Text(
				text = stringResource(R.string.settings_search_hint),
				modifier = Modifier.semantics { heading() },
				style = MaterialTheme.typography.titleLarge,
			)
		}
	}

	@Composable
	private fun SearchField() {
		var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
			val initial = viewModel.currentQuery
			mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
		}
		val focusRequester = remember { FocusRequester() }
		LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
		TextField(
			value = query,
			onValueChange = {
				query = it
				viewModel.onQueryChanged(it.text)
			},
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp)
				.focusRequester(focusRequester),
			textStyle = MaterialTheme.typography.bodyLarge,
			placeholder = { Text(stringResource(R.string.settings_search_hint)) },
			trailingIcon = if (query.text.isNotEmpty()) {
				{
					HeaderButton(R.drawable.ic_close, stringResource(R.string.clear)) {
						query = TextFieldValue()
						viewModel.onQueryChanged("")
					}
				}
			} else {
				null
			},
			singleLine = true,
			shape = RoundedCornerShape(18.dp),
			colors = searchFieldColors(),
		)
	}
}
