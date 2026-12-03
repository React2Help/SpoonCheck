package dev.martinez.spooncheck

import dev.martinez.spooncheck.modelsandstate.AppTheme
import dev.martinez.spooncheck.modelsandstate.SettingsActions
import dev.martinez.spooncheck.modelsandstate.SettingsUIState
import dev.martinez.spooncheck.viewmodels.SettingsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initial selected theme matches repository for every theme`() {
        AppTheme.entries.forEach { theme ->
            val viewModel = SettingsViewModel(FakeThemeRepository(theme))
            assertEquals(theme, viewModel.uiState.value.selectedTheme)
            assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        }
    }

    @Test
    fun `edits update their field and mark state dirty`() {
        val cases =
            listOf(
                SettingsActions.OnNotificationsChanged(false) to
                    { state: SettingsUIState ->
                        !state.notificationsEnabled
                    },
                SettingsActions.OnThemeChanged(AppTheme.DARK) to
                    { state ->
                        state.selectedTheme == AppTheme.DARK
                    },
                SettingsActions.OnNameChanged("Renée") to { state -> state.userName == "Renée" },
                SettingsActions.OnEmailChanged("not-an-email") to
                    { state ->
                        state.userEmail == "not-an-email"
                    },
                SettingsActions.OnPasswordChanged("long password") to
                    { state ->
                        state.password == "long password"
                    },
            )
        cases.forEach { (action, assertion) ->
            val viewModel = SettingsViewModel(FakeThemeRepository(AppTheme.FOREST))
            viewModel.onAction(action)
            assertTrue(assertion(viewModel.uiState.value))
            assertTrue(viewModel.uiState.value.hasUnsavedChanges)
        }
    }

    @Test
    fun `save persists selected theme and clears dirty state`() {
        val repository = FakeThemeRepository(AppTheme.FOREST)
        val viewModel = SettingsViewModel(repository)
        viewModel.onAction(SettingsActions.OnThemeChanged(AppTheme.BEACH))
        viewModel.onAction(SettingsActions.OnSave)

        assertEquals(listOf(AppTheme.BEACH), repository.savedThemes)
        assertTrue(viewModel.uiState.value.wasSaved)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `cancel restores repository theme without saving`() {
        val repository = FakeThemeRepository(AppTheme.FOREST)
        val viewModel = SettingsViewModel(repository)
        viewModel.onAction(SettingsActions.OnThemeChanged(AppTheme.DARK))
        repository.emit(AppTheme.BEACH)
        viewModel.onAction(SettingsActions.OnCancel)

        assertEquals(AppTheme.BEACH, viewModel.uiState.value.selectedTheme)
        assertTrue(viewModel.uiState.value.wasCancelled)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals(emptyList<AppTheme>(), repository.savedThemes)
    }
}
