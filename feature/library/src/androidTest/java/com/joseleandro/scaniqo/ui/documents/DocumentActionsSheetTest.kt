package com.joseleandro.scaniqo.ui.documents

import androidx.activity.ComponentActivity
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.joseleandro.scaniqo.core.localization.bidiArgument
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.ui.documentCommon.event.DocumentActionEvent
import com.joseleandro.scaniqo.ui.documents.components.DocumentCard
import com.joseleandro.scaniqo.ui.documents.event.DocumentFileAction
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR

class DocumentActionsSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val document = DocumentModel(
        id = 42,
        name = "Contrato de prestação de serviços",
        pdfUri = "preview.pdf",
        pageCount = 3,
        createdAt = 1781431200000L,
        sizeBytes = 248_000L,
    )

    @Test
    fun allActionsAreReachableAndDispatchOnceWithLargeText() {
        val actions = mutableListOf<DocumentFileAction>()
        val events = mutableListOf<DocumentActionEvent>()
        var opens = 0
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.5f)) {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    ScaniqoTheme {
                        Surface {
                            DocumentCard(
                                document = document,
                                tag = null,
                                isBusy = false,
                                actionsEnabled = true,
                                onOpen = { opens++ },
                                onEvent = events::add,
                                onFileAction = actions::add,
                            )
                        }
                    }
                }
            }
        }

        DocumentFileAction.entries.forEach { action ->
            compose.onNodeWithContentDescription(actionsDescription()).performClick()
            compose.onNodeWithTag("document_actions_sheet").assertIsDisplayed()
            compose.onNodeWithTag("document_action_${action.name}")
                .performScrollTo().assertIsDisplayed().performClick()
            compose.waitForIdle()
            compose.onNodeWithTag("document_actions_sheet").assertDoesNotExist()
        }

        compose.runOnIdle {
            assertEquals(1, opens)
            assertEquals(
                listOf(
                    DocumentActionEvent.Download(document),
                    DocumentActionEvent.Share(document),
                    DocumentActionEvent.EditMetadata(document),
                    DocumentActionEvent.RequestDelete(document),
                ).toSet(),
                events.toSet(),
            )
            assertEquals(4, events.size)
            assertEquals(
                DocumentFileAction.entries.filterNot {
                    it in setOf(
                        DocumentFileAction.VIEW, DocumentFileAction.EXPORT_PDF,
                        DocumentFileAction.SHARE, DocumentFileAction.RENAME, DocumentFileAction.DELETE,
                    )
                },
                actions,
            )
        }
    }

    @Test
    fun disablingActionsClosesTheSheetAndBlocksReopening() {
        val enabled = mutableStateOf(true)
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                ScaniqoTheme {
                    DocumentCard(
                        document = document,
                        tag = null,
                        isBusy = false,
                        actionsEnabled = enabled.value,
                        onOpen = {},
                        onEvent = {},
                    )
                }
            }
        }
        compose.onNodeWithContentDescription(actionsDescription()).performClick()
        compose.onNodeWithTag("document_actions_sheet").assertIsDisplayed()
        compose.runOnIdle { enabled.value = false }
        compose.onNodeWithTag("document_actions_sheet").assertDoesNotExist()
        compose.onNodeWithContentDescription(actionsDescription()).assertIsNotEnabled()
    }

    private fun actionsDescription(): String = compose.activity.getString(
        CoreResourcesR.string.document_actions,
        bidiArgument(document.name, compose.activity.resources.configuration.locales[0]),
    )
}
