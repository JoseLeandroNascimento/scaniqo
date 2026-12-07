package com.joseleandro.scaniqo.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import com.joseleandro.scaniqo.core.navigation.AppRoute
import com.joseleandro.scaniqo.core.navigation.DocumentToolOrigin
import com.joseleandro.scaniqo.core.navigation.NavigationViewModel
import com.joseleandro.scaniqo.core.navigation.migrateLegacyDestinations
import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.domain.model.PdfUtility
import com.joseleandro.scaniqo.core.navigation.toAppRoute
import com.joseleandro.scaniqo.ui.documentEditor.model.DocumentTool
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationViewModelTest {
    private val viewModel = NavigationViewModel(SavedStateHandle())

    @Test
    fun premiumCanRestoreItsStackAndReturnToTheInvokingTool() {
        viewModel.navigateTo(AppRoute.Tools)
        val tool = AppRoute.CompressPdf()
        viewModel.navigateTo(tool)
        viewModel.navigateTo(AppRoute.Premium)
        viewModel.navigateTo(AppRoute.Premium)
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        val restored = Json.decodeFromString(serializer, Json.encodeToString(
            serializer, NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray()),
        ))

        assertEquals(listOf(AppRoute.Documents, AppRoute.Tools, tool, AppRoute.Premium), restored.toList())
        viewModel.goBack()
        assertEquals(tool, viewModel.backStack.last())
    }

    @Test
    fun tagCreateAndEditRestoreTheirIdentityAndReturnToTheList() {
        viewModel.navigateTo(AppRoute.Tags)
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        for (editor in listOf(AppRoute.TagEditor(), AppRoute.TagEditor(Long.MAX_VALUE - 1))) {
            viewModel.navigateTo(editor)
            val restored = Json.decodeFromString(serializer, Json.encodeToString(
                serializer, NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray()),
            ))
            assertEquals(listOf(AppRoute.Documents, AppRoute.Tags, editor), restored.toList())
            viewModel.goBack()
            assertEquals(AppRoute.Tags, viewModel.backStack.last())
        }
    }

    @Test
    fun documentsIsTheInitialDestinationAndCannotBeRemoved() {
        assertEquals(listOf(AppRoute.Documents), viewModel.backStack)

        viewModel.goBack()

        assertEquals(listOf(AppRoute.Documents), viewModel.backStack)
    }

    @Test
    fun openingASearchResultReturnsToSearchAndItsStackCanBeRestored() {
        viewModel.navigateTo(AppRoute.DocumentSearch)
        viewModel.navigateTo(AppRoute.DocumentReader(7, initialPageNumber = 4))
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        val stack = NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray())
        val restored = Json.decodeFromString(serializer, Json.encodeToString(serializer, stack))

        assertEquals(
            listOf(AppRoute.Documents, AppRoute.DocumentSearch, AppRoute.DocumentReader(7, initialPageNumber = 4)),
            restored.toList(),
        )
        viewModel.goBack()
        assertEquals(AppRoute.DocumentSearch, viewModel.backStack.last())
        viewModel.goBack()
        assertEquals(listOf(AppRoute.Documents), viewModel.backStack)
    }

    @Test
    fun returningFromAnEditorPreservesTheReaderAndSearchPage() {
        val reader = AppRoute.DocumentReader(7, initialPageNumber = 4)
        val editor = AppRoute.DocumentViewer(7, initialPageNumber = 6)
        viewModel.navigateTo(AppRoute.DocumentSearch)
        viewModel.navigateTo(reader)
        viewModel.navigateTo(editor)
        viewModel.navigateTo(AppRoute.DocumentEditorTool(7, DocumentTool.FORMS))

        viewModel.goBack()
        assertEquals(editor, viewModel.backStack.last())
        viewModel.goBack()
        assertEquals(reader, viewModel.backStack.last())
        viewModel.goBack()
        assertEquals(AppRoute.DocumentSearch, viewModel.backStack.last())
    }

    @Test
    fun readerAndEditorRemainDistinctAfterRestoringALargeDocumentId() {
        val documentId = Long.MAX_VALUE - 3
        val reader = AppRoute.DocumentReader(documentId)
        val editor = AppRoute.DocumentViewer(documentId, initialPageNumber = 2)
        viewModel.navigateTo(reader)
        viewModel.navigateTo(reader)
        viewModel.navigateTo(editor)
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        val restored = Json.decodeFromString(serializer, Json.encodeToString(
            serializer, NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray()),
        ))

        assertEquals(listOf(AppRoute.Documents, reader, editor), restored.toList())
        viewModel.goBack()
        assertEquals(reader, viewModel.backStack.last())
        viewModel.goBack()
        assertEquals(listOf(AppRoute.Documents), viewModel.backStack)
    }

    @Test
    fun restoringAnOlderViewerRouteDefaultsToNoPageJump() {
        val restored = Json.decodeFromString(
            AppRoute.DocumentViewer.serializer(),
            """{"documentId":7}""",
        )

        assertEquals(AppRoute.DocumentViewer(7), restored)
    }

    @Test
    fun standaloneToolOriginSurvivesChildRoutesAndStackRestoration() {
        viewModel.navigateTo(AppRoute.Tools)
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        for (origin in DocumentToolOrigin.entries) {
            val viewer = AppRoute.DocumentViewer(7, toolOrigin = origin)
            val child = when (origin) {
                DocumentToolOrigin.SIGNATURE -> AppRoute.DocumentSignature(7)
                DocumentToolOrigin.FILL_PAGE -> AppRoute.DocumentEditorTool(7, DocumentTool.FORMS)
            }
            viewModel.navigateTo(viewer)
            viewModel.navigateTo(child)
            val restored = Json.decodeFromString(serializer, Json.encodeToString(
                serializer, NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray()),
            ))

            assertEquals(listOf(AppRoute.Documents, AppRoute.Tools, viewer, child), restored.toList())
            viewModel.goBack()
            assertEquals(viewer, viewModel.backStack.last())
            viewModel.goBack()
        }
    }

    @Test
    fun normalEditorEntryNeverInheritsThePreviousStandaloneToolOrigin() {
        viewModel.navigateTo(AppRoute.Tools)
        viewModel.navigateTo(AppRoute.DocumentViewer(7, toolOrigin = DocumentToolOrigin.FILL_PAGE))
        viewModel.goBack()
        viewModel.navigateTo(AppRoute.DocumentViewer(7))
        viewModel.navigateTo(AppRoute.DocumentEditorTool(7, DocumentTool.FORMS))
        viewModel.goBack()

        assertEquals(AppRoute.DocumentViewer(7, toolOrigin = null), viewModel.backStack.last())
    }

    @Test
    fun everyUtilityRestoresItsSelectionAndReturnsToTheToolsHub() {
        viewModel.navigateTo(AppRoute.Tools)
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        val documentId = Long.MAX_VALUE - 4
        val destinations = listOf(
            AppRoute.ExtractPages(documentId),
            AppRoute.PdfToImages(documentId, PdfImageFormat.JPEG),
            AppRoute.CompressPdf(documentId),
        )
        for (destination in destinations) {
            viewModel.navigateTo(destination)
            val restored = Json.decodeFromString(serializer, Json.encodeToString(
                serializer, NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray()),
            ))
            assertEquals(listOf(AppRoute.Documents, AppRoute.Tools, destination), restored.toList())
            viewModel.goBack()
            assertEquals(AppRoute.Tools, viewModel.backStack.last())
        }
        viewModel.goBack()
        assertEquals(AppRoute.Documents, viewModel.backStack.last())
    }

    @Test
    fun everyCatalogActionOpensItsOwnDestination() {
        val destinations = mapOf(
            PdfUtility.EXTRACT_PAGES to AppRoute.ExtractPages(),
            PdfUtility.PDF_TO_IMAGES to AppRoute.PdfToImages(),
            PdfUtility.COMPRESS_PDF to AppRoute.CompressPdf(),
        )

        destinations.forEach { (tool, destination) ->
            viewModel.navigateTo(tool.toAppRoute())
            viewModel.navigateTo(tool.toAppRoute())
            assertEquals(listOf(AppRoute.Documents, destination), viewModel.backStack)
            viewModel.goBack()
        }
    }

    @Test
    fun legacyUtilityDestinationsMigrateWithoutLosingTheDocumentOrFormat() {
        viewModel.navigateTo(AppRoute.Tools)
        val documentId = Long.MAX_VALUE - 5
        PdfUtility.entries.forEach { tool ->
            val legacy = Json.decodeFromString(
                AppRoute.serializer(),
                """{"type":"pdf_utility","tool":"${tool.name}","documentId":$documentId,"imageFormat":"JPEG"}""",
            )
            val destination = tool.toAppRoute(documentId, PdfImageFormat.JPEG)

            viewModel.navigateTo(legacy)
            viewModel.navigateTo(destination)

            assertEquals(listOf(AppRoute.Documents, AppRoute.Tools, destination), viewModel.backStack)
            viewModel.goBack()
            assertEquals(AppRoute.Tools, viewModel.backStack.last())
        }
    }

    @Test
    fun retiredSavedDestinationsReturnToTheToolsCatalog() {
        val fixtures = listOf(
            """{"type":"pdf_utility","tool":"IMAGES_TO_PDF","documentId":7}""",
            """{"type":"pdf_utility","tool":"ID_CARD"}""",
            """{"type":"pdf_utility","tool":"RECEIPT","documentId":8}""",
            """{"type":"images_to_pdf"}""",
            """{"type":"id_card"}""",
            """{"type":"receipt","documentId":8}""",
            """{"type":"document_certificates"}""",
        )

        fixtures.forEach { fixture ->
            val retiredRoute = Json.decodeFromString(AppRoute.serializer(), fixture)
            viewModel.navigateTo(retiredRoute)
            viewModel.navigateTo(retiredRoute)

            assertEquals(listOf(AppRoute.Documents, AppRoute.Tools), viewModel.backStack)
            viewModel.goBack()
            assertEquals(listOf(AppRoute.Documents), viewModel.backStack)
        }
    }

    @Test
    fun migratingARestoredStackCollapsesOnlyAdjacentFallbackCatalogEntries() {
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        val retiredRoute = Json.decodeFromString(
            AppRoute.serializer(),
            """{"type":"document_certificates"}""",
        )
        val legacyTool = Json.decodeFromString(
            AppRoute.serializer(),
            """{"type":"pdf_utility","tool":"PDF_TO_IMAGES","documentId":7,"imageFormat":"PNG"}""",
        )
        val saved = NavBackStack<AppRoute>(
            AppRoute.Documents, AppRoute.Tools, retiredRoute, legacyTool, AppRoute.Premium,
        )
        val restored = Json.decodeFromString(serializer, Json.encodeToString(serializer, saved))
            .toList().migrateLegacyDestinations()

        assertEquals(
            listOf(AppRoute.Documents, AppRoute.Tools, AppRoute.PdfToImages(7, PdfImageFormat.PNG), AppRoute.Premium),
            restored,
        )
        assertEquals(
            listOf(AppRoute.Documents, AppRoute.Tools, AppRoute.Documents),
            listOf(AppRoute.Documents, retiredRoute, AppRoute.Documents).migrateLegacyDestinations(),
        )
    }

    @Test
    fun openingTheGeneratedDocumentReturnsToTheSameToolAndItsInitialSelection() {
        val tool = AppRoute.PdfToImages(7, PdfImageFormat.JPEG)
        viewModel.navigateTo(AppRoute.Tools)
        viewModel.navigateTo(tool)
        viewModel.navigateTo(AppRoute.DocumentReader(8))

        viewModel.goBack()

        assertEquals(listOf(AppRoute.Documents, AppRoute.Tools, tool), viewModel.backStack)
    }

    @Test
    fun editingFromTheToolsHubKeepsTheViewerBetweenTheToolAndTheHub() {
        viewModel.navigateTo(AppRoute.Tools)
        viewModel.navigateTo(AppRoute.DocumentViewer(42))
        viewModel.navigateTo(AppRoute.DocumentEditorTool(42, DocumentTool.ANNOTATIONS))
        viewModel.goBack()
        assertEquals(AppRoute.DocumentViewer(42), viewModel.backStack.last())
        viewModel.goBack()
        assertEquals(AppRoute.Tools, viewModel.backStack.last())
    }

    @Test
    fun settingsSectionsRestoreTheirStackAndReturnToSettings() {
        viewModel.navigateTo(AppRoute.Settings)
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        for (destination in listOf(AppRoute.Personalization, AppRoute.PdfPreferences,
            AppRoute.DriveBackup, AppRoute.PasswordSettings, AppRoute.LanguageSettings)) {
            viewModel.navigateTo(destination)
            val restored = Json.decodeFromString(serializer, Json.encodeToString(
                serializer, NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray()),
            ))
            assertEquals(listOf(AppRoute.Documents, AppRoute.Settings, destination), restored.toList())
            viewModel.goBack()
            assertEquals(AppRoute.Settings, viewModel.backStack.last())
        }
    }

    @Test
    fun navigatingToTagsAndGoingBackReturnsToDocuments() {
        viewModel.navigateTo(AppRoute.Tags)

        assertEquals(
            listOf(AppRoute.Documents, AppRoute.Tags),
            viewModel.backStack,
        )

        viewModel.goBack()

        assertEquals(listOf(AppRoute.Documents), viewModel.backStack)
    }

    @Test
    fun selectingTheCurrentDestinationDoesNotDuplicateIt() {
        viewModel.navigateTo(AppRoute.Documents)
        assertEquals(listOf(AppRoute.Documents), viewModel.backStack)

        viewModel.navigateTo(AppRoute.Tags)
        viewModel.navigateTo(AppRoute.Tags)

        assertEquals(
            listOf(AppRoute.Documents, AppRoute.Tags),
            viewModel.backStack,
        )
    }

    @Test
    fun openingADocumentPreservesItsLongIdAndBackReturnsToTheList() {
        val documentId = Int.MAX_VALUE.toLong() + 42L
        viewModel.navigateTo(AppRoute.DocumentViewer(documentId))

        assertEquals(
            listOf(AppRoute.Documents, AppRoute.DocumentViewer(documentId)),
            viewModel.backStack,
        )

        viewModel.goBack()

        assertEquals(listOf(AppRoute.Documents), viewModel.backStack)
    }

    @Test
    fun theSameDocumentIsNotDuplicatedButDifferentDocumentsHaveSeparateEntries() {
        val firstDocument = AppRoute.DocumentViewer(7)
        val secondDocument = AppRoute.DocumentViewer(8)
        viewModel.navigateTo(firstDocument)
        viewModel.navigateTo(firstDocument)

        assertEquals(listOf(AppRoute.Documents, firstDocument), viewModel.backStack)

        viewModel.navigateTo(secondDocument)

        assertEquals(
            listOf(AppRoute.Documents, firstDocument, secondDocument),
            viewModel.backStack,
        )

        viewModel.goBack()

        assertEquals(listOf(AppRoute.Documents, firstDocument), viewModel.backStack)
    }

    @Test
    fun signingFromTheLibraryReturnsToTheSameEditorBeforeTheLibrary() {
        val id = Long.MAX_VALUE - 2
        viewModel.navigateTo(AppRoute.DocumentViewer(id))
        viewModel.navigateTo(AppRoute.DocumentSignature(id))
        viewModel.navigateTo(AppRoute.DocumentSignature(id))

        assertEquals(
            listOf(AppRoute.Documents, AppRoute.DocumentViewer(id), AppRoute.DocumentSignature(id)),
            viewModel.backStack,
        )
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        val restored = Json.decodeFromString(serializer, Json.encodeToString(
            serializer, NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray()),
        ))
        assertEquals(viewModel.backStack, restored.toList())
        viewModel.goBack()
        assertEquals(AppRoute.DocumentViewer(id), viewModel.backStack.last())
        viewModel.goBack()
        assertEquals(listOf(AppRoute.Documents), viewModel.backStack)
    }

    @Test
    fun serializingAndRestoringTheNavigationStackPreservesRoutesAndDocumentIds() {
        val documentId = Long.MAX_VALUE - 1
        viewModel.navigateTo(AppRoute.Tags)
        viewModel.navigateTo(AppRoute.DriveBackup)
        viewModel.navigateTo(AppRoute.DocumentViewer(7))
        viewModel.navigateTo(AppRoute.DocumentViewer(documentId))
        viewModel.navigateTo(AppRoute.DocumentMerge(documentId))
        viewModel.navigateTo(AppRoute.DocumentMerge())

        // Exercita o mesmo serializer usado pela navegação, sem simular o ciclo de vida Android.
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        val stack = NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray())
        val serialized = Json.encodeToString(serializer, stack)
        val restored = Json.decodeFromString(serializer, serialized)

        assertEquals(viewModel.backStack, restored.toList())
        assertEquals(AppRoute.DocumentMerge(), restored.last())
        assertEquals(documentId, (restored[restored.lastIndex - 1] as AppRoute.DocumentMerge).documentId)
        viewModel.goBack()
        assertEquals(AppRoute.DocumentMerge(documentId), viewModel.backStack.last())
        viewModel.goBack()
        assertEquals(AppRoute.DocumentViewer(documentId), viewModel.backStack.last())
    }

    @Test
    fun editorToolScreensRestoreTheirTypeAndReturnToTheSameDocument() {
        val id = Long.MAX_VALUE - 3
        viewModel.navigateTo(AppRoute.DocumentViewer(id))
        val serializer = NavBackStackSerializer(AppRoute.serializer())
        for (tool in listOf(DocumentTool.LAYOUT, DocumentTool.PAGES,
            DocumentTool.FORMS, DocumentTool.ANNOTATIONS, DocumentTool.WATERMARK, DocumentTool.REDACTION)) {
            val route = AppRoute.DocumentEditorTool(id, tool)
            viewModel.navigateTo(route)
            viewModel.navigateTo(route)
            val restored = Json.decodeFromString(serializer, Json.encodeToString(
                serializer, NavBackStack<AppRoute>(*viewModel.backStack.toTypedArray()),
            ))
            assertEquals(listOf(AppRoute.Documents, AppRoute.DocumentViewer(id), route), restored.toList())
            viewModel.goBack()
            assertEquals(AppRoute.DocumentViewer(id), viewModel.backStack.last())
        }
    }

    @Test
    fun navigatingToAnEarlierDestinationPushesItOntoTheStack() {
        viewModel.navigateTo(AppRoute.Tags)
        viewModel.navigateTo(AppRoute.Documents)

        assertEquals(
            listOf(AppRoute.Documents, AppRoute.Tags, AppRoute.Documents),
            viewModel.backStack,
        )

        viewModel.goBack()

        assertEquals(
            listOf(AppRoute.Documents, AppRoute.Tags),
            viewModel.backStack,
        )

        viewModel.goBack()

        assertEquals(listOf(AppRoute.Documents), viewModel.backStack)
    }
}
