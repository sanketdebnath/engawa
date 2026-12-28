package io.github.sanketdebnath.engawa.desktop

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.favourites.ui.categories.edit.CategoryForm
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriesPageTest : WindowTest() {

	private val state = WindowState().apply { open(Section.FAVOURITES) }

	@Test
	fun categoriesAreShownOpenedAndPutInOrder() {
		runBlocking { database.fillWithSamples() }
		create("Finished")
		create("Someday")
		val someday = categories().last()
		runBlocking { library.search(Section.HISTORY, "e") }.take(2).forEach {
			library.favoriteDialogViewModel(listOf(it.manga)).setChecked(someday.id, true)
		}
		state.openPage(Page.Categories())
		draw("categories", state)
		draw("categories-light", state, isDark = false)
		draw("categories-small", state, width = 900, height = 600)
		draw("categories-moved", state) { drag(from = Offset(1057f, 316f), to = Offset(720f, 316f)) }
		assertEquals(listOf("Finished", "Read later", "Someday"), categories().map { it.title })
		draw("category-opened", state) { click(1220f, 200f) }
		assertEquals(someday.id to null, state.category to state.page)
	}

	@Test
	fun categoryIsChangedInItsPanel() {
		runBlocking { database.fillWithSamples() }
		state.openPage(Page.Categories())
		val category = categories().single()
		state.panel = Panel.Category(category.id)
		draw("category-edit", state)
		draw("category-edit-small", state, isDark = false, width = 900, height = 600)
		draw("category-saved", state) {
			click(1090f, 454f)
			render((FRAME_COUNT / 2 + 1) * FRAME_NANOS)
			click(1230f, 826f)
		}
		assertNull(state.panel)
		assertEquals(ListSortOrder.ALPHABETIC, categories().single().order)
	}

	@Test
	fun newCategoryLeadsBackToTheMangaItIsFor() {
		runBlocking { database.fillWithSamples() }
		val manga = runBlocking { library.search(Section.HISTORY, "ferry") }.map { it.manga }
		val keeping = Panel.KeepIn(manga)
		state.panel = Panel.Category(id = null, from = keeping)
		draw("category-new", state)
		assertTrue(state.goBackFromPanel())
		assertEquals(keeping, state.panel)
	}

	@Test
	fun mangaWithoutAnyCategoryIsNotKept() {
		runBlocking { database.fillWithSamples() }
		library.categoriesViewModel().deleteCategories(categories().mapTo(HashSet()) { it.id })
		runBlocking {
			withTimeout(10_000) { library.categories.first { it.isEmpty() } }
			val manga = library.search(Section.HISTORY, "ferry").single().manga
			assertFalse(library.setFavourite(manga, true))
		}
		state.openPage(Page.Categories())
		draw("categories-empty", state)
	}

	private fun WindowState.goBackFromPanel(): Boolean {
		var isClosed = false
		draw("category-new-closed", this) { isClosed = goBack() }
		return isClosed
	}

	private fun categories(): List<FavouriteCategory> = runBlocking { library.categories.first() }

	private fun create(name: String) = runBlocking {
		val model = library.categoryEditViewModel(null)
		model.save(CategoryForm(name, ListSortOrder.NEWEST, isTrackerEnabled = true, isVisibleOnShelf = true))
		withTimeout(10_000) { model.onSaved.filterNotNull().first() }
	}

	private fun ImageComposeScene.drag(from: Offset, to: Offset) {
		val pressed = PointerButtons(isPrimaryPressed = true)
		sendPointerEvent(PointerEventType.Move, from)
		sendPointerEvent(PointerEventType.Press, from, buttons = pressed, button = PointerButton.Primary)
		for (step in 1..DRAG_STEPS) {
			sendPointerEvent(PointerEventType.Move, from + (to - from) * (step / DRAG_STEPS.toFloat()), buttons = pressed)
			render((FRAME_COUNT / 2 + step) * FRAME_NANOS)
		}
		sendPointerEvent(PointerEventType.Release, to, buttons = PointerButtons(), button = PointerButton.Primary)
	}

	private companion object {

		const val DRAG_STEPS = 10
	}
}
