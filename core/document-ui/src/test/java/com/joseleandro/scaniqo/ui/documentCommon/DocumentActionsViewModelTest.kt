package com.joseleandro.scaniqo.ui.documentCommon

import androidx.compose.ui.graphics.toArgb

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.joseleandro.scaniqo.domain.model.DOCUMENT_NAME_MAX_LENGTH
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.domain.model.TagModel
import com.joseleandro.scaniqo.domain.repository.DocumentRepository
import com.joseleandro.scaniqo.ui.documentCommon.effect.DocumentActionEffect
import com.joseleandro.scaniqo.ui.documentCommon.event.DocumentActionEvent
import com.joseleandro.scaniqo.ui.documentCommon.state.DocumentMessage
import com.joseleandro.scaniqo.ui.documentCommon.state.DocumentNameError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentActionsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val viewModelStore = ViewModelStore()
    private val savedStateHandle = SavedStateHandle()
    private val repository = FakeDocumentRepository()
    private val tagRepository = FakeTagRepository()

    // A coleta inicial começa dentro do teste, após configurar os valores e as falhas do fake.
    private val viewModel by lazy {
        DocumentActionsViewModel(repository, tagRepository, savedStateHandle)
            .also { viewModelStore.put("documents", it) }
    }

    private val tag = TagModel(id = 3, name = "Trabalho", colorArgb = Color.Blue.toArgb())
    private val document = DocumentModel(
        id = 7,
        name = "Contrato",
        pdfUri = "file:///documents/contract.pdf",
        pageCount = 2,
        createdAt = 1_750_000_000_000,
        sizeBytes = 2048,
        thumbnailUri = "file:///documents/contract.jpg",
        tagId = tag.id,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        dispatcher.scheduler.runCurrent()
        Dispatchers.resetMain()
    }

    @Test
    fun scannerLaunchIsConsumedOnceAndCancellationDoesNotCreateADraft() = runTest(dispatcher) {
        val effects = collectEffects()
        viewModel.onDocumentAction(DocumentActionEvent.StartScan())
        viewModel.onDocumentAction(DocumentActionEvent.StartScan())
        assertTrue(viewModel.uiState.value.isScanning)
        runCurrent()
        assertEquals(listOf(DocumentActionEffect.LaunchScanner), effects)

        viewModel.onDocumentAction(DocumentActionEvent.ScanCancelled)
        viewModel.onDocumentAction(DocumentActionEvent.ScanCompleted(listOf("content://stale-page")))
        runCurrent()

        assertFalse(viewModel.uiState.value.isScanning)
        assertNull(viewModel.uiState.value.editor)
        assertNull(viewModel.uiState.value.message)
        assertTrue(repository.preparedPages.isEmpty())
    }

    @Test
    fun scannerFailureReleasesTheActionForAnotherAttempt() = runTest(dispatcher) {
        viewModel.onDocumentAction(DocumentActionEvent.StartScan())
        viewModel.onDocumentAction(DocumentActionEvent.ScanFailed)

        assertFalse(viewModel.uiState.value.isScanning)
        assertEquals(DocumentMessage.SCAN_ERROR, viewModel.uiState.value.message)

        viewModel.onDocumentAction(DocumentActionEvent.StartScan())
        assertTrue(viewModel.uiState.value.isScanning)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun duplicateScanResultsDoNotPrepareMultipleDocuments() = runTest(dispatcher) {
        repository.prepareGate = CompletableDeferred()
        viewModel.onDocumentAction(DocumentActionEvent.StartScan())
        viewModel.onDocumentAction(DocumentActionEvent.ScanCompleted(listOf("content://page-1")))
        viewModel.onDocumentAction(DocumentActionEvent.ScanCompleted(listOf("content://page-1")))
        viewModel.onDocumentAction(DocumentActionEvent.StartScan())
        runCurrent()

        assertEquals(1, repository.preparedPages.size)
        assertTrue(viewModel.uiState.value.isPreparingScan)
        repository.prepareGate!!.complete(Unit)
        runCurrent()
        assertEquals(repository.scan, viewModel.uiState.value.editor!!.draft)
    }

    @Test
    fun emptyScanResultIsRejectedBeforePreparingFiles() = runTest(dispatcher) {
        viewModel.onDocumentAction(DocumentActionEvent.StartScan())
        viewModel.onDocumentAction(DocumentActionEvent.ScanCompleted(emptyList()))
        runCurrent()

        assertTrue(repository.preparedPages.isEmpty())
        assertFalse(viewModel.uiState.value.isScanning)
        assertFalse(viewModel.uiState.value.isPreparingScan)
        assertEquals(DocumentMessage.PREPARE_ERROR, viewModel.uiState.value.message)
    }

    @Test
    fun preparationFailureLeavesNoEditorAndAllowsAnotherScan() = runTest(dispatcher) {
        repository.prepareFailure = IllegalStateException("Página ilegível")
        prepareDraft()

        assertNull(viewModel.uiState.value.editor)
        assertFalse(viewModel.uiState.value.isPreparingScan)
        assertEquals(DocumentMessage.PREPARE_ERROR, viewModel.uiState.value.message)

        repository.prepareFailure = null
        prepareDraft()
        assertEquals(repository.scan, viewModel.uiState.value.editor!!.draft)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun saveCreatesAnUntaggedDocumentWithATrimmedName() = runTest(dispatcher) {
        prepareDraft()
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("  Recibo  "))
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        assertTrue(viewModel.uiState.value.editor!!.isSaving)
        runCurrent()

        assertEquals(CreateRequest(repository.scan, "Recibo", null), repository.created.single())
        assertNull(viewModel.uiState.value.editor)
        assertEquals(DocumentMessage.SAVED, viewModel.uiState.value.message)
        assertEquals("Recibo", repository.documents.value.single().name)
        assertTrue(repository.discarded.isEmpty())
    }

    @Test
    fun blankAndLongNamesAreRejectedAndTheMaximumLengthIsAccepted() = runTest(dispatcher) {
        prepareDraft()
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("   "))
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        assertEquals(DocumentNameError.REQUIRED, viewModel.uiState.value.editor!!.nameError)

        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("a".repeat(DOCUMENT_NAME_MAX_LENGTH + 1)))
        assertNull(viewModel.uiState.value.editor!!.nameError)
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        assertEquals(DocumentNameError.TOO_LONG, viewModel.uiState.value.editor!!.nameError)
        assertTrue(repository.created.isEmpty())

        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("a".repeat(DOCUMENT_NAME_MAX_LENGTH)))
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        assertEquals(DOCUMENT_NAME_MAX_LENGTH, repository.created.single().name.length)
    }

    @Test
    fun failedSavePreservesTheDraftAndCanBeRetried() = runTest(dispatcher) {
        prepareDraft()
        repository.writeFailure = IllegalStateException("Sem espaço")
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("Comprovante"))
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()

        assertEquals(repository.scan, viewModel.uiState.value.editor!!.draft)
        assertEquals("Comprovante", viewModel.uiState.value.editor!!.name)
        assertTrue(viewModel.uiState.value.editor!!.saveError)
        assertFalse(viewModel.uiState.value.editor!!.isSaving)
        assertTrue(repository.discarded.isEmpty())

        repository.writeFailure = null
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        assertNull(viewModel.uiState.value.editor)
        assertEquals(2, repository.created.size)
        assertEquals(1, repository.documents.value.size)
    }

    @Test
    fun savingBlocksDuplicateClicksAndDiscardingTheDraft() = runTest(dispatcher) {
        prepareDraft()
        val originalName = viewModel.uiState.value.editor!!.name
        repository.writeGate = CompletableDeferred()
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        viewModel.onDocumentAction(DocumentActionEvent.DismissEditor)
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("Mudança indevida"))
        runCurrent()

        assertEquals(1, repository.created.size)
        assertTrue(repository.discarded.isEmpty())
        assertEquals(originalName, viewModel.uiState.value.editor!!.name)

        repository.writeGate!!.complete(Unit)
        runCurrent()
        assertNull(viewModel.uiState.value.editor)
    }

    @Test
    fun editingMetadataUpdatesTheExistingIdAndCanRemoveItsTag() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        tagRepository.tags.value = listOf(tag)
        assertTrue(viewModel.uiState.value.isLoadingTags)
        runCurrent()
        viewModel.onDocumentAction(DocumentActionEvent.EditMetadata(document))
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("Contrato revisado"))
        viewModel.onDocumentAction(DocumentActionEvent.TagChanged(null))
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()

        assertEquals(UpdateRequest(document.id, "Contrato revisado", null), repository.updated.single())
        assertTrue(repository.created.isEmpty())
        assertEquals(DocumentMessage.UPDATED, viewModel.uiState.value.message)
        assertEquals(document.pdfUri, repository.documents.value.single().pdfUri)
        assertNull(repository.documents.value.single().tagId)
    }

    @Test
    fun failedDraftCleanupPreservesTheEditorUntilCleanupCanBeRetried() = runTest(dispatcher) {
        prepareDraft()
        repository.discardFailure = IllegalStateException("Arquivo temporariamente ocupado")
        viewModel.onDocumentAction(DocumentActionEvent.DismissEditor)
        runCurrent()

        assertEquals(repository.scan, viewModel.uiState.value.editor!!.draft)
        assertTrue(viewModel.uiState.value.editor!!.saveError)
        assertFalse(viewModel.uiState.value.editor!!.isSaving)

        repository.discardFailure = null
        viewModel.onDocumentAction(DocumentActionEvent.DismissEditor)
        runCurrent()
        assertNull(viewModel.uiState.value.editor)
        assertEquals(listOf(repository.scan, repository.scan), repository.discarded)
    }

    @Test
    fun dismissingMetadataDoesNotDeleteTheSavedPdf() = runTest(dispatcher) {
        viewModel.onDocumentAction(DocumentActionEvent.EditMetadata(document))
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("Descartar alterações"))
        viewModel.onDocumentAction(DocumentActionEvent.DismissEditor)
        runCurrent()

        assertNull(viewModel.uiState.value.editor)
        assertTrue(repository.discarded.isEmpty())
        assertTrue(repository.updated.isEmpty())
    }

    @Test
    fun movingToTrashNeedsConfirmationPreservesDocumentAndBlocksDuplicateClicks() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        repository.writeGate = CompletableDeferred()
        viewModel.onDocumentAction(DocumentActionEvent.RequestDelete(document))
        runCurrent()
        assertTrue(repository.deleted.isEmpty())

        viewModel.onDocumentAction(DocumentActionEvent.ConfirmDelete)
        viewModel.onDocumentAction(DocumentActionEvent.ConfirmDelete)
        viewModel.onDocumentAction(DocumentActionEvent.DismissDelete)
        runCurrent()
        assertTrue(viewModel.uiState.value.isDeleting)
        assertEquals(document, viewModel.uiState.value.pendingDeletion)
        assertEquals(listOf(document.id), repository.movedToTrash)
        assertTrue(repository.deleted.isEmpty())

        repository.writeGate!!.complete(Unit)
        runCurrent()
        assertFalse(viewModel.uiState.value.isDeleting)
        assertNull(viewModel.uiState.value.pendingDeletion)
        assertTrue(repository.documents.value.isEmpty())
        assertEquals(document.pdfUri, repository.trashedDocuments.value.single().pdfUri)
        assertEquals(DocumentMessage.DELETED, viewModel.uiState.value.message)
    }

    @Test
    fun failedDeletionKeepsConfirmationAndCanBeRetried() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        repository.writeFailure = IllegalStateException("Falha ao excluir")
        viewModel.onDocumentAction(DocumentActionEvent.RequestDelete(document))
        viewModel.onDocumentAction(DocumentActionEvent.ConfirmDelete)
        runCurrent()
        assertEquals(document, viewModel.uiState.value.pendingDeletion)
        assertEquals(DocumentMessage.DELETE_ERROR, viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isDeleting)

        repository.writeFailure = null
        viewModel.onDocumentAction(DocumentActionEvent.ConfirmDelete)
        assertNull(viewModel.uiState.value.message)
        runCurrent()
        assertNull(viewModel.uiState.value.pendingDeletion)
        assertEquals(DocumentMessage.DELETED, viewModel.uiState.value.message)
    }

    @Test
    fun cancellingTheDownloadPickerConsumesTheRequestWithoutExporting() = runTest(dispatcher) {
        val effects = collectEffects()
        viewModel.onDocumentAction(DocumentActionEvent.Download(document))
        viewModel.onDocumentAction(DocumentActionEvent.Download(document))
        runCurrent()
        assertEquals(
            listOf(DocumentActionEffect.ChooseDownloadLocation("Contrato.pdf")),
            effects,
        )
        assertEquals(document.id, viewModel.uiState.value.busyDocumentId)

        viewModel.onDocumentAction(DocumentActionEvent.ExportDestinationSelected(null))
        viewModel.onDocumentAction(DocumentActionEvent.ExportDestinationSelected("content://stale"))
        runCurrent()

        assertNull(viewModel.uiState.value.busyDocumentId)
        assertNull(viewModel.uiState.value.message)
        assertTrue(repository.exported.isEmpty())
    }

    @Test
    fun exportUsesTheChosenUriAndTheLatestDocumentMetadata() = runTest(dispatcher) {
        val latestDocument = document.copy(name = "Contrato atualizado")
        repository.documents.value = listOf(latestDocument)
        viewModel.onDocumentAction(DocumentActionEvent.Download(document))
        viewModel.onDocumentAction(DocumentActionEvent.ExportDestinationSelected("content://downloads/contract"))
        viewModel.onDocumentAction(DocumentActionEvent.ExportDestinationSelected("content://duplicate"))
        runCurrent()

        assertEquals(
            listOf(latestDocument to "content://downloads/contract"),
            repository.exported,
        )
        assertNull(viewModel.uiState.value.busyDocumentId)
        assertEquals(DocumentMessage.DOWNLOADED, viewModel.uiState.value.message)
    }

    @Test
    fun failedExportReleasesTheDocumentAndCanBeRequestedAgain() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        repository.exportFailure = IllegalStateException("Destino inacessível")
        viewModel.onDocumentAction(DocumentActionEvent.Download(document))
        viewModel.onDocumentAction(DocumentActionEvent.ExportDestinationSelected("content://downloads/contract"))
        runCurrent()
        assertNull(viewModel.uiState.value.busyDocumentId)
        assertEquals(DocumentMessage.EXPORT_ERROR, viewModel.uiState.value.message)

        repository.exportFailure = null
        viewModel.onDocumentAction(DocumentActionEvent.Download(document))
        viewModel.onDocumentAction(DocumentActionEvent.ExportDestinationSelected("content://downloads/retry"))
        runCurrent()
        assertEquals(DocumentMessage.DOWNLOADED, viewModel.uiState.value.message)
        assertEquals(2, repository.exported.size)
    }

    @Test
    fun pickerLaunchFailureClearsThePendingDownload() = runTest(dispatcher) {
        viewModel.onDocumentAction(DocumentActionEvent.Download(document))
        viewModel.onDocumentAction(DocumentActionEvent.ExportFailed)
        viewModel.onDocumentAction(DocumentActionEvent.ExportDestinationSelected("content://stale"))
        runCurrent()

        assertNull(viewModel.uiState.value.busyDocumentId)
        assertEquals(DocumentMessage.EXPORT_ERROR, viewModel.uiState.value.message)
        assertTrue(repository.exported.isEmpty())
    }

    @Test
    fun sharingPreparesAContentUriAndEmitsASingleEffect() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        val effects = collectEffects()
        repository.writeGate = CompletableDeferred()
        viewModel.onDocumentAction(DocumentActionEvent.Share(document))
        viewModel.onDocumentAction(DocumentActionEvent.Share(document))
        runCurrent()
        assertEquals(document.id, viewModel.uiState.value.busyDocumentId)
        assertEquals(listOf(document), repository.shared)

        repository.writeGate!!.complete(Unit)
        runCurrent()
        assertNull(viewModel.uiState.value.busyDocumentId)
        assertEquals(
            listOf(DocumentActionEffect.SharePdf("content://shared/7.pdf", "Contrato.pdf")),
            effects,
        )
    }

    @Test
    fun sharingResolvesTheLatestSavedPdfAndNameInsteadOfTheStaleLibrarySnapshot() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        val effects = collectEffects()
        viewModel.onDocumentAction(DocumentActionEvent.Share(document))
        val savedForm = document.copy(
            name = "Formulário/preenchido.pdf",
            pdfUri = "file:///documents/form-filled.pdf",
            pageCount = 4,
            sizeBytes = 8192,
            thumbnailUri = "file:///documents/form-filled.jpg",
        )
        repository.documents.value = listOf(savedForm)
        runCurrent()

        assertEquals(listOf(savedForm), repository.shared)
        assertEquals(listOf(DocumentActionEffect.SharePdf("content://shared/7.pdf", "Formulário_preenchido.pdf")), effects)
        assertNull(viewModel.uiState.value.busyDocumentId)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun sharingARemovedDocumentDoesNotUseItsOldFileAndCanRetryAfterRestoration() = runTest(dispatcher) {
        repository.trashedDocuments.value = listOf(document.copy(deletedAt = 10L))
        val effects = collectEffects()
        viewModel.onDocumentAction(DocumentActionEvent.Share(document))
        runCurrent()

        assertTrue(repository.shared.isEmpty())
        assertTrue(effects.isEmpty())
        assertNull(viewModel.uiState.value.busyDocumentId)
        assertEquals(DocumentMessage.SHARE_ERROR, viewModel.uiState.value.message)

        val restored = document.copy(name = "Restaurado", pdfUri = "file:///documents/restored.pdf")
        repository.documents.value = listOf(restored)
        viewModel.onDocumentAction(DocumentActionEvent.Share(document))
        runCurrent()

        assertEquals(listOf(restored), repository.shared)
        assertEquals(listOf(DocumentActionEffect.SharePdf("content://shared/7.pdf", "Restaurado.pdf")), effects)
        assertNull(viewModel.uiState.value.message)
        assertNull(viewModel.uiState.value.busyDocumentId)
    }

    @Test
    fun shareLookupFailureReportsAnErrorWithoutPreparingOrLaunchingAStalePdf() = runTest(dispatcher) {
        val failingRepository = object : DocumentRepository by repository {
            override suspend fun findById(id: Long): DocumentModel? = error("Falha de leitura")
        }
        val model = DocumentActionsViewModel(failingRepository, tagRepository, SavedStateHandle())
            .also { viewModelStore.put("lookup-failure", it) }
        val effects = collectEffects(model)
        model.onDocumentAction(DocumentActionEvent.Share(document))
        runCurrent()

        assertTrue(repository.shared.isEmpty())
        assertTrue(effects.isEmpty())
        assertEquals(DocumentMessage.SHARE_ERROR, model.uiState.value.message)
        assertNull(model.uiState.value.busyDocumentId)
    }

    @Test
    fun cancelledShareLookupReleasesBusyStateWithoutReportingAnError() = runTest(dispatcher) {
        val cancellingRepository = object : DocumentRepository by repository {
            override suspend fun findById(id: Long): DocumentModel? = throw CancellationException("Cancelado")
        }
        val model = DocumentActionsViewModel(cancellingRepository, tagRepository, SavedStateHandle())
            .also { viewModelStore.put("lookup-cancelled", it) }
        val effects = collectEffects(model)
        model.onDocumentAction(DocumentActionEvent.Share(document))
        runCurrent()

        assertTrue(repository.shared.isEmpty())
        assertTrue(effects.isEmpty())
        assertNull(model.uiState.value.message)
        assertNull(model.uiState.value.busyDocumentId)
    }

    @Test
    fun sharePreparationAndLauncherFailuresAreReported() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        repository.shareFailure = IllegalStateException("Arquivo ausente")
        viewModel.onDocumentAction(DocumentActionEvent.Share(document))
        runCurrent()
        assertNull(viewModel.uiState.value.busyDocumentId)
        assertEquals(DocumentMessage.SHARE_ERROR, viewModel.uiState.value.message)

        viewModel.onDocumentAction(DocumentActionEvent.DismissMessage)
        assertNull(viewModel.uiState.value.message)
        viewModel.onDocumentAction(DocumentActionEvent.ShareFailed)
        assertEquals(DocumentMessage.SHARE_ERROR, viewModel.uiState.value.message)
    }

    @Test
    fun copyingToDriveUsesTheLatestPdfAndOnlyOneTargetedShare() = runTest(dispatcher) {
        val effects = collectEffects()
        viewModel.onDocumentAction(DocumentActionEvent.CopyToDrive(document))
        viewModel.onDocumentAction(DocumentActionEvent.CopyToDrive(document))
        val updated = document.copy(name = "Contrato/revisado", pdfUri = "file:///documents/revised.pdf")
        repository.documents.value = listOf(updated)
        runCurrent()

        assertEquals(listOf(updated), repository.shared)
        assertEquals(
            listOf(DocumentActionEffect.SharePdf("content://shared/7.pdf", "Contrato_revisado.pdf", toGoogleDrive = true)),
            effects,
        )
        assertNull(viewModel.uiState.value.busyDocumentId)
    }

    @Test
    fun printingUsesTheLatestDocumentAndDoesNotCreateAShareCopy() = runTest(dispatcher) {
        val effects = collectEffects()
        viewModel.onDocumentAction(DocumentActionEvent.Print(document))
        viewModel.onDocumentAction(DocumentActionEvent.Print(document))
        val updated = document.copy(name = "Contrato assinado", pageCount = 4, sizeBytes = 8192)
        repository.documents.value = listOf(updated)
        runCurrent()

        assertEquals(listOf(DocumentActionEffect.PrintPdf(updated, "Contrato assinado.pdf")), effects)
        assertTrue(repository.shared.isEmpty())
        assertNull(viewModel.uiState.value.busyDocumentId)
    }

    @Test
    fun printingARemovedDocumentDoesNotLaunchAStalePdf() = runTest(dispatcher) {
        val effects = collectEffects()
        viewModel.onDocumentAction(DocumentActionEvent.Print(document))
        runCurrent()

        assertTrue(effects.isEmpty())
        assertEquals(DocumentMessage.PRINT_ERROR, viewModel.uiState.value.message)
        assertNull(viewModel.uiState.value.busyDocumentId)
    }

    @Test
    fun driveAndPrintFailuresReportTheirOwnMessages() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        repository.shareFailure = IllegalStateException("Arquivo ausente")
        viewModel.onDocumentAction(DocumentActionEvent.CopyToDrive(document))
        runCurrent()
        assertEquals(DocumentMessage.DRIVE_ERROR, viewModel.uiState.value.message)
        assertNull(viewModel.uiState.value.busyDocumentId)

        viewModel.onDocumentAction(DocumentActionEvent.DismissMessage)
        viewModel.onDocumentAction(DocumentActionEvent.CopyToDriveFailed)
        assertEquals(DocumentMessage.DRIVE_ERROR, viewModel.uiState.value.message)
        viewModel.onDocumentAction(DocumentActionEvent.PrintFailed)
        assertEquals(DocumentMessage.PRINT_ERROR, viewModel.uiState.value.message)
    }

    @Test
    fun cancelledPreparationAndSaveAreNotReportedAsFailures() = runTest(dispatcher) {
        repository.prepareFailure = CancellationException("Preparação cancelada")
        prepareDraft()
        assertFalse(viewModel.uiState.value.isPreparingScan)
        assertNull(viewModel.uiState.value.editor)
        assertNull(viewModel.uiState.value.message)

        repository.prepareFailure = null
        prepareDraft()
        repository.writeFailure = CancellationException("Salvamento cancelado")
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        assertEquals(repository.scan, viewModel.uiState.value.editor!!.draft)
        assertFalse(viewModel.uiState.value.editor!!.isSaving)
        assertFalse(viewModel.uiState.value.editor!!.saveError)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun cancelledExportAndDeletionReleaseBusyStateWithoutError() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        repository.exportFailure = CancellationException("Exportação cancelada")
        viewModel.onDocumentAction(DocumentActionEvent.Download(document))
        viewModel.onDocumentAction(DocumentActionEvent.ExportDestinationSelected("content://downloads/contract"))
        runCurrent()
        assertNull(viewModel.uiState.value.busyDocumentId)
        assertNull(viewModel.uiState.value.message)

        repository.writeFailure = CancellationException("Exclusão cancelada")
        viewModel.onDocumentAction(DocumentActionEvent.RequestDelete(document))
        viewModel.onDocumentAction(DocumentActionEvent.ConfirmDelete)
        runCurrent()
        assertFalse(viewModel.uiState.value.isDeleting)
        assertEquals(document, viewModel.uiState.value.pendingDeletion)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun pendingDownloadSurvivesRecreationAndCanComplete() = runTest(dispatcher) {
        repository.documents.value = listOf(document)
        viewModel.onDocumentAction(DocumentActionEvent.Download(document))
        val restored = recreateViewModel()
        assertEquals(document.id, restored.uiState.value.busyDocumentId)

        restored.onDocumentAction(DocumentActionEvent.ExportDestinationSelected("content://downloads/restored"))
        runCurrent()

        assertEquals(listOf(document to "content://downloads/restored"), repository.exported)
        assertNull(restored.uiState.value.busyDocumentId)
        assertEquals(DocumentMessage.DOWNLOADED, restored.uiState.value.message)
    }

    @Test
    fun scannerResultCanReturnAfterRecreation() = runTest(dispatcher) {
        viewModel.onDocumentAction(DocumentActionEvent.StartScan())
        val restored = recreateViewModel()
        assertTrue(restored.uiState.value.isScanning)

        restored.onDocumentAction(DocumentActionEvent.ScanCompleted(listOf("content://restored-page")))
        runCurrent()

        assertFalse(restored.uiState.value.isScanning)
        assertEquals(repository.scan, restored.uiState.value.editor!!.draft)
    }

    @Test
    fun importedProtectedPdfKeepsItsNameAndPasswordVersionAfterRecreation() = runTest(dispatcher) {
        val imported = repository.scan.copy(protectionKeyId = "imported-password")
        viewModel.onDocumentAction(DocumentActionEvent.ImportStarted())
        assertTrue(viewModel.uiState.value.isPreparingScan)
        viewModel.onDocumentAction(DocumentActionEvent.ImportPrepared(imported, "Contrato importado"))
        assertFalse(viewModel.uiState.value.isPreparingScan)
        val restored = recreateViewModel()
        runCurrent()
        assertEquals(imported, restored.uiState.value.editor!!.draft)
        assertEquals("Contrato importado", restored.uiState.value.editor!!.name)
    }

    @Test
    fun cancelledImportReleasesProgressWithoutCreatingADocument() = runTest(dispatcher) {
        viewModel.onDocumentAction(DocumentActionEvent.ImportStarted())
        viewModel.onDocumentAction(DocumentActionEvent.ImportCancelled)
        runCurrent()
        assertFalse(viewModel.uiState.value.isPreparingScan)
        assertNull(viewModel.uiState.value.editor)
        assertTrue(repository.created.isEmpty())
    }

    @Test
    fun actionsLoadTagsWithoutObservingTheDocumentCatalog() = runTest(dispatcher) {
        tagRepository.tags.value = listOf(tag)
        assertTrue(viewModel.uiState.value.isLoadingTags)
        runCurrent()

        assertEquals(listOf(tag), viewModel.uiState.value.tags)
        assertFalse(viewModel.uiState.value.isLoadingTags)
        assertEquals(0, repository.observationCount)
    }

    @Test
    fun failedTagObservationCanBeRetriedWithoutDuplicateCollectors() = runTest(dispatcher) {
        tagRepository.loadFailure = IllegalStateException("Tags indisponíveis")
        assertTrue(viewModel.uiState.value.isLoadingTags)
        runCurrent()
        assertTrue(viewModel.uiState.value.tagsLoadError)

        tagRepository.loadFailure = null
        tagRepository.tags.value = listOf(tag)
        viewModel.onDocumentAction(DocumentActionEvent.RetryTags)
        viewModel.retryLoadingTags()
        runCurrent()

        assertEquals(listOf(tag), viewModel.uiState.value.tags)
        assertFalse(viewModel.uiState.value.tagsLoadError)
        assertEquals(2, tagRepository.observationCount)
        assertEquals(1, tagRepository.activeObservers)
        assertEquals(1, tagRepository.maximumActiveObservers)
    }

    @Test
    fun taggedSaveWaitsForTagValidationWhileUntaggedSaveCanContinue() = runTest(dispatcher) {
        tagRepository.loadGate = CompletableDeferred()
        viewModel.onDocumentAction(DocumentActionEvent.ImportStarted(tag.id))
        viewModel.onDocumentAction(DocumentActionEvent.ImportPrepared(repository.scan, "Importado"))
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        assertTrue(repository.created.isEmpty())
        assertEquals(tag.id, viewModel.uiState.value.editor!!.tagId)

        viewModel.onDocumentAction(DocumentActionEvent.TagChanged(null))
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()

        assertEquals(null, repository.created.single().tagId)
        assertNull(viewModel.uiState.value.editor)
    }

    @Test
    fun taggedSaveCanResumeAfterTagLoadingFailureIsRetried() = runTest(dispatcher) {
        tagRepository.loadFailure = IllegalStateException("Tags indisponíveis")
        viewModel.onDocumentAction(DocumentActionEvent.ImportStarted(tag.id))
        viewModel.onDocumentAction(DocumentActionEvent.ImportPrepared(repository.scan, "Importado"))
        runCurrent()
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        assertTrue(repository.created.isEmpty())
        assertTrue(viewModel.uiState.value.tagsLoadError)

        tagRepository.loadFailure = null
        tagRepository.tags.value = listOf(tag)
        viewModel.retryLoadingTags()
        runCurrent()
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        assertEquals(tag.id, repository.created.single().tagId)
    }

    @Test
    fun scannerDefaultTagSurvivesRecreationBeforeTagsAreLoaded() = runTest(dispatcher) {
        tagRepository.tags.value = listOf(tag)
        tagRepository.loadGate = CompletableDeferred()
        viewModel.onDocumentAction(DocumentActionEvent.StartScan(tag.id))
        val restored = recreateViewModel()
        runCurrent()
        restored.onDocumentAction(DocumentActionEvent.ScanCompleted(listOf("content://restored")))
        runCurrent()
        assertEquals(tag.id, restored.uiState.value.editor!!.tagId)

        tagRepository.loadGate!!.complete(Unit)
        runCurrent()
        assertEquals(tag.id, restored.uiState.value.editor!!.tagId)
    }

    @Test
    fun importDefaultTagSurvivesRecreationAndRepeatedDeliveryKeepsMetadataEdits() = runTest(dispatcher) {
        tagRepository.tags.value = listOf(tag)
        viewModel.onDocumentAction(DocumentActionEvent.ImportStarted(tag.id))
        val restored = recreateViewModel()
        runCurrent()
        restored.onDocumentAction(DocumentActionEvent.ImportPrepared(repository.scan, "Importado"))
        restored.onDocumentAction(DocumentActionEvent.NameChanged("Nome revisado"))
        restored.onDocumentAction(DocumentActionEvent.ImportPrepared(repository.scan, "Importado"))

        assertEquals(tag.id, restored.uiState.value.editor!!.tagId)
        assertEquals("Nome revisado", restored.uiState.value.editor!!.name)
    }

    @Test
    fun deletingTheDefaultTagWhileScanningLeavesTheDraftUntagged() = runTest(dispatcher) {
        tagRepository.tags.value = listOf(tag)
        assertTrue(viewModel.uiState.value.isLoadingTags)
        runCurrent()
        viewModel.onDocumentAction(DocumentActionEvent.StartScan(tag.id))
        tagRepository.tags.value = emptyList()
        runCurrent()
        viewModel.onDocumentAction(DocumentActionEvent.ScanCompleted(listOf("content://page")))
        runCurrent()

        assertNull(viewModel.uiState.value.editor!!.tagId)
    }

    @Test
    fun creationResultSurvivesRecreationUntilItsMatchingAcknowledgement() = runTest(dispatcher) {
        tagRepository.tags.value = listOf(tag)
        prepareDraft()
        viewModel.onDocumentAction(DocumentActionEvent.TagChanged(tag.id))
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        val creation = checkNotNull(viewModel.uiState.value.pendingCreation)

        val restored = recreateViewModel()
        runCurrent()
        assertEquals(creation, restored.uiState.value.pendingCreation)
        assertEquals(repository.documents.value.single().id, creation.documentId)
        assertEquals(tag.id, creation.tagId)

        restored.acknowledgeCreation(creation.documentId + 1)
        assertEquals(creation, restored.uiState.value.pendingCreation)
        restored.acknowledgeCreation(creation.documentId)
        assertNull(restored.uiState.value.pendingCreation)
    }

    @Test
    fun acknowledgedCreationIsNotRestoredAgain() = runTest(dispatcher) {
        prepareDraft()
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        val creation = checkNotNull(viewModel.uiState.value.pendingCreation)
        viewModel.acknowledgeCreation(creation.documentId)

        val restored = recreateViewModel()
        runCurrent()

        assertNull(restored.uiState.value.pendingCreation)
    }


    @Test
    fun generatedDraftSavesChosenNameAndTagWithMatchingResult() = runTest(dispatcher) {
        tagRepository.tags.value = listOf(tag)
        viewModel
        runCurrent()
        val operationId = "utility:extract:1"
        assertTrue(viewModel.acceptGeneratedDraft(operationId, repository.scan, "Seleção", null))
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("  Páginas escolhidas  "))
        viewModel.onDocumentAction(DocumentActionEvent.TagChanged(tag.id))
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()

        assertEquals(CreateRequest(repository.scan, "Páginas escolhidas", tag.id), repository.created.single())
        val createdId = repository.documents.value.single().id
        assertEquals(operationId, viewModel.uiState.value.generatedResult?.operationId)
        assertEquals(createdId, viewModel.uiState.value.generatedResult?.documentId)
        assertEquals(tag.id, viewModel.uiState.value.pendingCreation?.tagId)
        assertNull(viewModel.uiState.value.editor)

        viewModel.acknowledgeGeneratedResult("utility:other:1")
        assertEquals(operationId, viewModel.uiState.value.generatedResult?.operationId)
        viewModel.acknowledgeGeneratedResult(operationId)
        assertNull(viewModel.uiState.value.generatedResult)
    }

    @Test
    fun generatedDraftDismissalDiscardsOnlyThatDraftAndReportsMatchingOperation() = runTest(dispatcher) {
        val operationId = "utility:compress:1"
        val generated = repository.scan.copy(pdfUri = "file:///documents/compressed.pdf")
        assertTrue(viewModel.acceptGeneratedDraft(operationId, generated, "Compacto", null))
        viewModel.onDocumentAction(DocumentActionEvent.DismissEditor)
        runCurrent()

        assertEquals(listOf(generated), repository.discarded)
        assertTrue(repository.created.isEmpty())
        assertNull(viewModel.uiState.value.editor)
        assertEquals(operationId, viewModel.uiState.value.generatedResult?.operationId)
        assertNull(viewModel.uiState.value.generatedResult?.documentId)
        assertTrue(viewModel.acceptGeneratedDraft(operationId, generated, "Entrega repetida", null))
        assertNull(viewModel.uiState.value.editor)
    }

    @Test
    fun duplicateGeneratedDeliveryKeepsMetadataEditsAndRejectsAnotherDraft() = runTest(dispatcher) {
        tagRepository.tags.value = listOf(tag)
        viewModel
        runCurrent()
        val operationId = "utility:extract:2"
        val other = repository.scan.copy(pdfUri = "file:///documents/other.pdf")
        assertTrue(viewModel.acceptGeneratedDraft(operationId, repository.scan, "Sugestão", null))
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("Nome ajustado"))
        viewModel.onDocumentAction(DocumentActionEvent.TagChanged(tag.id))

        assertTrue(viewModel.acceptGeneratedDraft(operationId, repository.scan, "Sugestão antiga", null))
        assertFalse(viewModel.acceptGeneratedDraft("utility:extract:3", other, "Outra saída", null))
        assertEquals("Nome ajustado", viewModel.uiState.value.editor?.name)
        assertEquals(tag.id, viewModel.uiState.value.editor?.tagId)
        assertEquals(repository.scan, viewModel.uiState.value.editor?.draft)
        assertTrue(repository.created.isEmpty())
        assertTrue(repository.discarded.isEmpty())
    }

    @Test
    fun generatedDraftSaveFailureRetainsNameTagAndFileForRetry() = runTest(dispatcher) {
        tagRepository.tags.value = listOf(tag)
        viewModel
        runCurrent()
        val operationId = "utility:compress:2"
        assertTrue(viewModel.acceptGeneratedDraft(operationId, repository.scan, "Cópia", tag.id))
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("Cópia revisada"))
        repository.writeFailure = IllegalStateException("Sem espaço")
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()

        assertTrue(viewModel.uiState.value.editor?.saveError == true)
        assertEquals(repository.scan, viewModel.uiState.value.editor?.draft)
        assertEquals("Cópia revisada", viewModel.uiState.value.editor?.name)
        assertEquals(tag.id, viewModel.uiState.value.editor?.tagId)
        assertNull(viewModel.uiState.value.generatedResult)
        assertTrue(repository.discarded.isEmpty())

        repository.writeFailure = null
        viewModel.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        assertNull(viewModel.uiState.value.editor)
        assertEquals(2, repository.created.size)
        assertEquals(tag.id, repository.created.last().tagId)
        assertEquals(operationId, viewModel.uiState.value.generatedResult?.operationId)
        assertEquals(repository.documents.value.single().id, viewModel.uiState.value.generatedResult?.documentId)
    }

    @Test
    fun generatedDraftRestoresEditableMetadataAndOperationAfterRecreation() = runTest(dispatcher) {
        tagRepository.tags.value = listOf(tag)
        viewModel
        runCurrent()
        val operationId = "utility:extract:restored"
        assertTrue(viewModel.acceptGeneratedDraft(operationId, repository.scan, "Sugestão", null))
        viewModel.onDocumentAction(DocumentActionEvent.NameChanged("Nome escolhido"))
        viewModel.onDocumentAction(DocumentActionEvent.TagChanged(tag.id))

        val restored = recreateViewModel()
        runCurrent()
        assertEquals(operationId, restored.uiState.value.editor?.generatedOperationId)
        assertEquals(repository.scan, restored.uiState.value.editor?.draft)
        assertEquals("Nome escolhido", restored.uiState.value.editor?.name)
        assertEquals(tag.id, restored.uiState.value.editor?.tagId)

        restored.onDocumentAction(DocumentActionEvent.SaveDocument)
        runCurrent()
        assertEquals(CreateRequest(repository.scan, "Nome escolhido", tag.id), repository.created.single())
        assertEquals(operationId, restored.uiState.value.generatedResult?.operationId)
    }

    private fun TestScope.prepareDraft() {
        viewModel.onDocumentAction(DocumentActionEvent.StartScan())
        viewModel.onDocumentAction(DocumentActionEvent.ScanCompleted(listOf("content://page-1")))
        runCurrent()
    }

    private fun TestScope.collectEffects(model: DocumentActionsViewModel = viewModel): List<DocumentActionEffect> {
        val captured = mutableListOf<DocumentActionEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            model.effects.collect { captured += it }
        }
        return captured
    }

    private fun recreateViewModel(): DocumentActionsViewModel {
        val savedValues = savedStateHandle.keys().associateWith { savedStateHandle.get<Any?>(it) }
        viewModelStore.clear()
        dispatcher.scheduler.runCurrent()
        return DocumentActionsViewModel(repository, tagRepository, SavedStateHandle(savedValues))
            .also { viewModelStore.put("restored", it) }
    }

}
