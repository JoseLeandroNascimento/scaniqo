package com.joseleandro.scaniqo.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.joseleandro.scaniqo.domain.model.AppSettings
import com.joseleandro.scaniqo.feature.settings.R
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsRestoreInteractionTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun restoreRequiresConfirmationAndSurvivesStateRestoration() {
        val changes = mutableListOf<SettingsChange>()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ScaniqoTheme {
                SettingsScreen(
                    preferences = AppSettings(),
                    section = SettingsSection.HOME,
                    onChange = changes::add,
                    onBack = {},
                )
            }
        }
        val restoreLabel = compose.activity.getString(R.string.settings_restore)
        val dialogTitle = compose.activity.getString(R.string.settings_restore_title)
        val cancelLabel = compose.activity.getString(R.string.settings_cancel)
        val confirmLabel = compose.activity.getString(R.string.settings_restore_confirm)

        compose.onNode(hasScrollAction()).performScrollToNode(hasText(restoreLabel))
        compose.onNodeWithText(restoreLabel).performClick()
        compose.onNodeWithText(dialogTitle).assertIsDisplayed()
        compose.runOnIdle { assertEquals(emptyList<SettingsChange>(), changes) }

        compose.onNodeWithText(cancelLabel).performClick()
        compose.onNodeWithText(dialogTitle).assertDoesNotExist()
        compose.runOnIdle { assertEquals(emptyList<SettingsChange>(), changes) }

        compose.onNodeWithText(restoreLabel).performClick()
        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(dialogTitle).assertIsDisplayed()
        compose.runOnIdle { assertEquals(emptyList<SettingsChange>(), changes) }
        compose.onNodeWithText(confirmLabel).performClick()
        compose.onNodeWithText(dialogTitle).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(SettingsChange.RestoreDefaults), changes) }
    }
}
