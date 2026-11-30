package dev.martinez.spooncheck

import dev.martinez.spooncheck.modelsandstate.DailyReflectionActions
import dev.martinez.spooncheck.viewmodels.DailyReflectionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DailyReflectionViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `reflection text is stored exactly for representative inputs`() {
        listOf("", "   ", "A productive day", "Line one\nLine two", "Café ☕").forEach { text ->
            val viewModel = DailyReflectionViewModel()
            viewModel.onAction(DailyReflectionActions.OnReflectionChanged(text))
            assertEquals(text, viewModel.uiState.value.reflectionText)
        }
    }

    @Test
    fun `skip and submit set their current independent flags`() {
        val viewModel = DailyReflectionViewModel()
        viewModel.onAction(DailyReflectionActions.OnSubmit)
        viewModel.onAction(DailyReflectionActions.OnSkip)

        assertTrue(viewModel.uiState.value.wasSubmitted)
        assertTrue(viewModel.uiState.value.wasSkipped)
        assertFalse(viewModel.uiState.value.reflectionText.isNotEmpty())
    }
}
