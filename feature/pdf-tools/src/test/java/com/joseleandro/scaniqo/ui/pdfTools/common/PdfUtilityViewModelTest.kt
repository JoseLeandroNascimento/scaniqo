package com.joseleandro.scaniqo.ui.pdfTools.common

import androidx.lifecycle.ViewModelStore
import com.joseleandro.scaniqo.domain.model.DOCUMENT_NAME_MAX_LENGTH
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.domain.model.PdfCompressionLevel
import com.joseleandro.scaniqo.domain.model.PdfCompressionResult
import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.domain.model.ScannedDocument
import com.joseleandro.scaniqo.domain.repository.PdfUtilityRepository
import com.joseleandro.scaniqo.ui.documentCommon.FakeDocumentRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PdfUtilityViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val documents = FakeDocumentRepository()
    private val utility = FakeUtility()
    private val original = DocumentModel(7, "Original", "file:///original.pdf", 5, 1, 1024, tagId = 3)
    private val viewModel by lazy {
        PdfUtilityViewModel(utility, documents).also { store.put("utility", it) }
    }

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        documents.documents.value = listOf(original)
    }
    @After fun tearDown() {
        store.clear()
        dispatcher.scheduler.runCurrent()
        Dispatchers.resetMain()
    }

    @Test fun newOperationClearsOldResultsButKeepsLibraryAndSameOperationSurvivesRecreation() = runTest(dispatcher) {
        viewModel.beginOperation("first")
        viewModel.prepareCompression(original.id, PdfCompressionLevel.BALANCED, null, "Comprimido")
        runCurrent()
        val snapshot = viewModel.uiState.value
        assertNotNull(snapshot.compressionResult)
        viewModel.beginOperation("first")
        assertEquals(snapshot, viewModel.uiState.value)

        viewModel.reportError("erro antigo")
        viewModel.beginOperation("second")
        runCurrent()

        assertNull(viewModel.uiState.value.compressionResult)
        assertNull(viewModel.uiState.value.savedDocumentId)
        assertNull(viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.message)
        assertEquals(snapshot.documents, viewModel.uiState.value.documents)
        assertEquals(listOf(original), documents.documents.value)
        assertEquals(listOf(utility.scan), documents.discarded)
        assertTrue(documents.deleted.isEmpty())
        viewModel.prepareCompression(original.id, PdfCompressionLevel.STRONG, null, "Outra cópia")
        runCurrent()
        assertEquals(2, utility.compressed.size)
        assertNotNull(viewModel.uiState.value.preparedOutput)
    }

    @Test fun newOperationDoesNotReceiveSaveCompletionFromAnEarlierDraft() = runTest(dispatcher) {
        viewModel.beginOperation("first")
        viewModel.prepareCompression(original.id, PdfCompressionLevel.BALANCED, null, "Cópia")
        runCurrent()
        val output = requireNotNull(viewModel.uiState.value.preparedOutput)
        viewModel.confirmPreparedDelivery(output.operationId)
        viewModel.beginOperation("second")
        viewModel.exportImages(original.id, "1", PdfImageFormat.PNG, "content://destination", null)
        runCurrent()
        val snapshot = viewModel.uiState.value
        assertTrue(snapshot.exportCompleted)

        viewModel.finishGenerated(output.operationId, 42)

        assertEquals(snapshot, viewModel.uiState.value)
        assertNull(viewModel.uiState.value.savedDocumentId)
        assertEquals(listOf(original), documents.documents.value)
        assertTrue(documents.discarded.isEmpty())
    }

    @Test fun failedPreparationKeepsOriginalAndDoesNotPublishPartialOutput() = runTest(dispatcher) {
        utility.compressionFailure = IllegalStateException("arquivo inválido")
        viewModel.prepareCompression(original.id, PdfCompressionLevel.BALANCED, null, "Cópia")
        runCurrent()

        assertEquals(listOf(original), documents.documents.value)
        assertTrue(documents.created.isEmpty())
        assertTrue(documents.discarded.isEmpty())
        assertNull(viewModel.uiState.value.preparedOutput)
        assertNull(viewModel.uiState.value.awaitingSaveOperationId)
        assertNull(viewModel.uiState.value.compressionResult)
        assertEquals("arquivo inválido", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.busy)
    }

    @Test fun suggestedNameIsBoundedBeforeHandingTheDraftToMetadataController() = runTest(dispatcher) {
        viewModel.prepareExtraction(original.id, "1", null, "a".repeat(DOCUMENT_NAME_MAX_LENGTH + 20))
        runCurrent()

        val prepared = requireNotNull(viewModel.uiState.value.preparedOutput)
        assertEquals("a".repeat(DOCUMENT_NAME_MAX_LENGTH), prepared.suggestedName)
        assertTrue(documents.created.isEmpty())
    }

    @Test fun invalidPageSelectionDoesNotPrepareOrChangeFiles() = runTest(dispatcher) {
        viewModel.prepareExtraction(original.id, "8", null, "Seleção")
        runCurrent()

        assertTrue(utility.extracted.isEmpty())
        assertTrue(documents.created.isEmpty())
        assertEquals(listOf(original), documents.documents.value)
        assertNull(viewModel.uiState.value.preparedOutput)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test fun observationCanRecoverWithoutMultipleCollectors() = runTest(dispatcher) {
        documents.loadFailure = IllegalStateException("offline")
        viewModel
        runCurrent()
        assertTrue(viewModel.uiState.value.loadError)
        documents.loadFailure = null
        viewModel.retryDocuments()
        viewModel.retryDocuments()
        runCurrent()
        assertFalse(viewModel.uiState.value.loadError)
        assertEquals(listOf(original), viewModel.uiState.value.documents)
        assertEquals(1, documents.activeObservers)
    }

    @Test fun staleDocumentSelectionDoesNotUseOldFile() = runTest(dispatcher) {
        viewModel
        runCurrent()
        documents.documents.value = emptyList()
        viewModel.prepareExtraction(original.id, "1", null, "Seleção")
        runCurrent()
        assertTrue(utility.extracted.isEmpty())
        assertNull(viewModel.uiState.value.preparedOutput)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test fun imageExportPreservesSelectionFormatDestinationAndProtectedSource() = runTest(dispatcher) {
        val protected = original.copy(protectionKeyId = "key")
        documents.documents.value = listOf(protected)
        viewModel.exportImages(original.id, "5, 2", PdfImageFormat.PNG, "content://output.zip", "secret")
        runCurrent()

        assertEquals(
            ExportRequest(protected, listOf(4, 1), PdfImageFormat.PNG, "content://output.zip", "secret"),
            utility.exported.single(),
        )
        assertTrue(viewModel.uiState.value.exportCompleted)
        assertEquals(listOf(protected), documents.documents.value)
        assertTrue(documents.created.isEmpty())
        assertTrue(documents.updated.isEmpty())
    }

    @Test fun backgroundedExportDoesNotReportSuccessBeforeWritingFinishes() = runTest(dispatcher) {
        utility.exportGate = CompletableDeferred()
        viewModel.exportImages(original.id, "1", PdfImageFormat.JPEG, "content://output.zip", null)
        runCurrent()
        assertTrue(viewModel.uiState.value.busy)

        viewModel.backgrounded()
        runCurrent()

        assertFalse(viewModel.uiState.value.busy)
        assertFalse(viewModel.uiState.value.exportCompleted)
        assertNull(viewModel.uiState.value.message)
        assertEquals(listOf(original), documents.documents.value)
    }

    @Test fun preparedCompressionWaitsForMetadataAndCorrelatesSavedResult() = runTest(dispatcher) {
        val protected = original.copy(protectionKeyId = "key")
        documents.documents.value = listOf(protected)
        viewModel.beginOperation("compress")
        assertTrue(viewModel.prepareCompression(original.id, PdfCompressionLevel.STRONG, "secret", "Cópia compacta"))
        assertFalse(viewModel.prepareCompression(original.id, PdfCompressionLevel.BALANCED, "secret", "Duplicado"))
        runCurrent()

        assertEquals(listOf(Triple(protected, PdfCompressionLevel.STRONG, "secret")), utility.compressed)
        assertTrue(documents.created.isEmpty())
        val prepared = requireNotNull(viewModel.uiState.value.preparedOutput)
        assertEquals(utility.scan.copy(protectionKeyId = "key"), prepared.scan)
        assertEquals("Cópia compacta", prepared.suggestedName)
        assertEquals(protected.tagId, prepared.suggestedTagId)
        assertTrue(prepared.operationId.startsWith("compress:"))
        assertEquals(prepared.operationId, viewModel.uiState.value.awaitingSaveOperationId)
        assertEquals(PdfCompressionSummary(1024, 500, null), viewModel.uiState.value.compressionResult)

        viewModel.confirmPreparedDelivery("other:1")
        assertEquals(prepared, viewModel.uiState.value.preparedOutput)
        viewModel.confirmPreparedDelivery(prepared.operationId)
        assertNull(viewModel.uiState.value.preparedOutput)
        viewModel.finishGenerated("other:1", 42)
        assertNull(viewModel.uiState.value.savedDocumentId)
        viewModel.finishGenerated(prepared.operationId, 42)
        assertEquals(42L, viewModel.uiState.value.savedDocumentId)
        assertEquals(PdfCompressionSummary(1024, 500, 42L), viewModel.uiState.value.compressionResult)
        assertNull(viewModel.uiState.value.awaitingSaveOperationId)
        assertTrue(documents.created.isEmpty())
        assertTrue(documents.discarded.isEmpty())
    }

    @Test fun preparedCompressionWithoutSavingsNeverRequestsMetadata() = runTest(dispatcher) {
        utility.compressionHasSavings = false
        viewModel.beginOperation("compress")
        viewModel.prepareCompression(original.id, PdfCompressionLevel.BALANCED, null, "Sem ganho")
        runCurrent()

        assertEquals(PdfCompressionSummary(1024, 1024, null), viewModel.uiState.value.compressionResult)
        assertNull(viewModel.uiState.value.preparedOutput)
        assertNull(viewModel.uiState.value.awaitingSaveOperationId)
        assertTrue(documents.created.isEmpty())
        viewModel.clearCompressionResult()
        assertNull(viewModel.uiState.value.compressionResult)
    }

    @Test fun preparedExtractionKeepsPageOrderAndWaitsForMetadata() = runTest(dispatcher) {
        viewModel.beginOperation("extract")
        viewModel.prepareExtraction(original.id, "5, 2-3", null, "Páginas escolhidas")
        runCurrent()

        assertEquals(listOf(4, 1, 2), utility.extracted.single().second)
        assertEquals(original, utility.extracted.single().first)
        val prepared = requireNotNull(viewModel.uiState.value.preparedOutput)
        assertEquals(utility.scan, prepared.scan)
        assertEquals("Páginas escolhidas", prepared.suggestedName)
        assertEquals(original.tagId, prepared.suggestedTagId)
        assertEquals(prepared.operationId, viewModel.uiState.value.awaitingSaveOperationId)
        assertTrue(documents.created.isEmpty())
        assertEquals(listOf(original), documents.documents.value)
        assertTrue(documents.discarded.isEmpty())

        viewModel.confirmPreparedDelivery(prepared.operationId)
        viewModel.finishGenerated(prepared.operationId, null)
        assertNull(viewModel.uiState.value.savedDocumentId)
        assertNull(viewModel.uiState.value.awaitingSaveOperationId)
        assertNull(viewModel.uiState.value.preparedOutput)
    }

    @Test fun changingOperationDiscardsOnlyAnUndeliveredPreparedPdf() = runTest(dispatcher) {
        viewModel.beginOperation("first")
        viewModel.prepareExtraction(original.id, "1", null, "Primeira saída")
        runCurrent()
        assertNotNull(viewModel.uiState.value.preparedOutput)

        viewModel.beginOperation("second")
        runCurrent()
        assertEquals(listOf(utility.scan), documents.discarded)
        assertTrue(documents.created.isEmpty())
        assertNull(viewModel.uiState.value.preparedOutput)
        assertNull(viewModel.uiState.value.awaitingSaveOperationId)
        assertEquals("second", viewModel.uiState.value.operationId)
    }

    @Test fun deliveredDraftRemainsOwnedByMetadataControllerWhenOperationChanges() = runTest(dispatcher) {
        viewModel.beginOperation("first")
        viewModel.prepareExtraction(original.id, "1", null, "Primeira saída")
        runCurrent()
        val prepared = requireNotNull(viewModel.uiState.value.preparedOutput)
        viewModel.confirmPreparedDelivery(prepared.operationId)

        viewModel.beginOperation("second")
        runCurrent()
        assertTrue(documents.discarded.isEmpty())
        assertTrue(documents.created.isEmpty())
        assertNull(viewModel.uiState.value.preparedOutput)
        assertEquals("second", viewModel.uiState.value.operationId)
    }

    @Test fun generatedOperationIdDoesNotRepeatAfterViewModelRecreation() = runTest(dispatcher) {
        viewModel.beginOperation("same-route")
        viewModel.prepareExtraction(original.id, "1", null, "Primeira")
        runCurrent()
        val first = requireNotNull(viewModel.uiState.value.preparedOutput)
        viewModel.confirmPreparedDelivery(first.operationId)

        store.clear()
        runCurrent()
        val recreated = PdfUtilityViewModel(utility, documents).also {
            store.put("recreated", it)
        }
        recreated.beginOperation("same-route")
        recreated.prepareExtraction(original.id, "2", null, "Segunda")
        runCurrent()
        val second = requireNotNull(recreated.uiState.value.preparedOutput)

        assertTrue(first.operationId.startsWith("same-route:"))
        assertTrue(second.operationId.startsWith("same-route:"))
        assertFalse(first.operationId == second.operationId)
        assertEquals(2, utility.extracted.size)
        assertTrue(documents.created.isEmpty())
        assertTrue(documents.discarded.isEmpty())
    }

    @Test fun deliveredDraftBlocksNewGenerationUntilMatchingSaveResultArrives() = runTest(dispatcher) {
        viewModel.beginOperation("same-route")
        viewModel.prepareExtraction(original.id, "1", null, "Primeira")
        runCurrent()
        val first = requireNotNull(viewModel.uiState.value.preparedOutput)
        viewModel.confirmPreparedDelivery(first.operationId)

        viewModel.prepareExtraction(original.id, "2", null, "Segunda")
        viewModel.prepareCompression(original.id, PdfCompressionLevel.BALANCED, null, "Compacta")
        runCurrent()
        assertEquals(1, utility.extracted.size)
        assertTrue(utility.compressed.isEmpty())
        assertEquals(first.operationId, viewModel.uiState.value.awaitingSaveOperationId)
        assertNull(viewModel.uiState.value.preparedOutput)
        assertFalse(viewModel.uiState.value.busy)

        viewModel.finishGenerated("same-route:unrelated", null)
        viewModel.prepareCompression(original.id, PdfCompressionLevel.BALANCED, null, "Ainda bloqueada")
        runCurrent()
        assertTrue(utility.compressed.isEmpty())

        viewModel.finishGenerated(first.operationId, null)
        viewModel.prepareCompression(original.id, PdfCompressionLevel.BALANCED, null, "Agora disponível")
        runCurrent()
        assertEquals(1, utility.compressed.size)
        val second = requireNotNull(viewModel.uiState.value.preparedOutput)
        assertFalse(first.operationId == second.operationId)
        assertEquals(second.operationId, viewModel.uiState.value.awaitingSaveOperationId)
        assertTrue(documents.created.isEmpty())
    }

    @Test fun preparedPdfSurvivesViewModelRecreationUntilMetadataControllerAcceptsIt() = runTest(dispatcher) {
        val savedStateHandle = androidx.lifecycle.SavedStateHandle()
        val protected = original.copy(protectionKeyId = "key")
        documents.documents.value = listOf(protected)
        val first = PdfUtilityViewModel(utility, documents, savedStateHandle).also {
            store.put("first", it)
        }
        first.beginOperation("same-route")
        first.prepareExtraction(original.id, "3, 1", "secret", "Páginas escolhidas")
        runCurrent()
        val prepared = requireNotNull(first.uiState.value.preparedOutput)
        assertEquals(listOf(2, 0), utility.extracted.single().second)
        assertEquals("key", prepared.scan.protectionKeyId)
        assertEquals(protected.tagId, prepared.suggestedTagId)

        store.clear()
        runCurrent()
        val recreated = PdfUtilityViewModel(utility, documents, savedStateHandle).also {
            store.put("recreated", it)
        }
        recreated.beginOperation("same-route")
        runCurrent()
        assertEquals(prepared, recreated.uiState.value.preparedOutput)
        assertEquals(prepared.operationId, recreated.uiState.value.awaitingSaveOperationId)
        assertEquals(1, utility.extracted.size)
        assertTrue(documents.created.isEmpty())
        assertTrue(documents.discarded.isEmpty())

        recreated.prepareExtraction(original.id, "2", "secret", "Não deve processar")
        runCurrent()
        assertEquals(1, utility.extracted.size)
        recreated.confirmPreparedDelivery(prepared.operationId)
        assertNull(recreated.uiState.value.preparedOutput)
        assertEquals(prepared.operationId, recreated.uiState.value.awaitingSaveOperationId)
        assertTrue(documents.created.isEmpty())
        assertTrue(documents.discarded.isEmpty())

        store.clear()
        val afterDelivery = PdfUtilityViewModel(utility, documents, savedStateHandle).also {
            store.put("after-delivery", it)
        }
        afterDelivery.beginOperation("same-route")
        assertNull(afterDelivery.uiState.value.preparedOutput)
        afterDelivery.restoreAwaitingSave("other-route:obsolete")
        assertNull(afterDelivery.uiState.value.awaitingSaveOperationId)
        afterDelivery.restoreAwaitingSave(prepared.operationId)
        assertEquals(prepared.operationId, afterDelivery.uiState.value.awaitingSaveOperationId)
    }

    private data class ExportRequest(
        val document: DocumentModel,
        val pages: List<Int>,
        val format: PdfImageFormat,
        val target: String,
        val password: String?,
    )

    private class FakeUtility : PdfUtilityRepository {
        val scan = ScannedDocument("file:///new/document.pdf", 1, 1, 500)
        val extracted = mutableListOf<Pair<DocumentModel, List<Int>>>()
        val compressed = mutableListOf<Triple<DocumentModel, PdfCompressionLevel, String?>>()
        val exported = mutableListOf<ExportRequest>()
        var compressionHasSavings = true
        var compressionFailure: Exception? = null
        var exportGate: CompletableDeferred<Unit>? = null

        override suspend fun compress(
            document: DocumentModel, level: PdfCompressionLevel, password: String?,
        ): PdfCompressionResult {
            compressed += Triple(document, level, password)
            compressionFailure?.let { throw it }
            return if (compressionHasSavings) {
                PdfCompressionResult(scan.copy(protectionKeyId = document.protectionKeyId), 1024, scan.sizeBytes)
            } else PdfCompressionResult(null, 1024, 1024)
        }

        override suspend fun extractPages(
            document: DocumentModel, pages: List<Int>, password: String?,
        ): ScannedDocument {
            extracted += document to pages
            return scan.copy(protectionKeyId = document.protectionKeyId)
        }

        override suspend fun exportImages(
            document: DocumentModel, pages: List<Int>, format: PdfImageFormat,
            targetUri: String, password: String?,
        ) {
            exported += ExportRequest(document, pages, format, targetUri, password)
            exportGate?.await()
        }
    }
}
