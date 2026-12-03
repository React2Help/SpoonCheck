package dev.martinez.spooncheck

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.martinez.spooncheck.modelsandstate.AppTheme
import dev.martinez.spooncheck.modelsandstate.SettingsActions
import dev.martinez.spooncheck.modelsandstate.SettingsUIState
import dev.martinez.spooncheck.ui.SettingsScreenGen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun renderingCases_showSelectedThemeAndUnsavedState() {
        data class Case(val state: SettingsUIState, val visible: String, val absent: String)
        val cases =
            listOf(
                Case(
                    SettingsUIState(selectedTheme = AppTheme.FOREST),
                    "Forest",
                    "Careful, you have unsaved changes",
                ),
                Case(
                    SettingsUIState(selectedTheme = AppTheme.BEACH, hasUnsavedChanges = true),
                    "Careful, you have unsaved changes",
                    "—",
                ),
                Case(
                    SettingsUIState(selectedTheme = AppTheme.DARK),
                    "Dark",
                    "Careful, you have unsaved changes",
                ),
            )
        val displayedCase = mutableStateOf(cases.first())
        composeRule.setSpoonContent { SettingsScreenGen({}, displayedCase.value.state, {}, {}, {}) }
        cases.forEach { case ->
            displayedCase.value = case
            composeRule.waitForIdle()
            composeRule.onNodeWithText(case.visible).assertIsDisplayed()
            if (case.absent != "—") composeRule.onNodeWithText(case.absent).assertDoesNotExist()
        }
    }

    @Test
    fun saveCancelAndThemeActions_areForwarded() {
        val actions = mutableListOf<SettingsActions>()
        var back = 0
        composeRule.setSpoonContent {
            SettingsScreenGen(actions::add, SettingsUIState(), {}, {}, { back++ })
        }

        composeRule.onNodeWithText("Beach").performClick()
        composeRule.onNodeWithContentDescription("Save settings").performClick()
        composeRule.onNodeWithContentDescription("Discard changes").performClick()
        composeRule.onNodeWithContentDescription("Navigate Backwards").performClick()

        assertEquals(
            listOf(
                SettingsActions.OnThemeChanged(AppTheme.BEACH),
                SettingsActions.OnSave,
                SettingsActions.OnCancel,
            ),
            actions,
        )
        assertEquals(1, back)
    }

    @Test
    fun notificationSwitch_forwardsNewValue() {
        val actions = mutableListOf<SettingsActions>()
        composeRule.setSpoonContent {
            SettingsScreenGen(
                actions::add,
                SettingsUIState(notificationsEnabled = false),
                {},
                {},
                {},
            )
        }
        composeRule.onAllNodes(isToggleable())[0].performClick()
        assertEquals(listOf(SettingsActions.OnNotificationsChanged(true)), actions)
    }
}
