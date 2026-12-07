package com.joseleandro.scaniqo.ui.pdfTools.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joseleandro.scaniqo.core.security.SecureWindow
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.ui.documentCommon.DocumentActionsViewModel
import java.util.UUID

internal enum class PdfToolStep { SOURCE, OPTIONS }

internal class PdfToolSession(
    val operationId: String,
    val state: PdfUtilityUiState,
    private val viewModel: PdfUtilityViewModel,
    selectedIdState: MutableState<Long?>,
    stepState: MutableState<PdfToolStep>,
    passwordState: MutableState<String>,
) {
    var selectedId by selectedIdState
        private set
    var step by stepState
    var password by passwordState

    val document: DocumentModel?
        get() = state.documents.firstOrNull { it.id == selectedId }

    fun selectDocument(document: DocumentModel) {
        if (selectedId != document.id) {
            selectedId = document.id
            password = ""
            viewModel.clearGeneratedCompletion()
            viewModel.clearCompressionResult()
        }
        step = PdfToolStep.OPTIONS
    }

    fun clearSelection() {
        selectedId = null
        password = ""
        step = PdfToolStep.SOURCE
        viewModel.clearGeneratedCompletion()
    }

    fun chooseAnotherDocument() {
        step = PdfToolStep.SOURCE
        viewModel.clearGeneratedCompletion()
    }
}

/** Owns the lifecycle and the handoff to the shared save form, independently of tool options. */
@Composable
internal fun rememberPdfToolSession(
    routeKey: String,
    viewModel: PdfUtilityViewModel,
    actionsViewModel: DocumentActionsViewModel,
    initialDocumentId: Long?,
    importedDocumentId: Long?,
    onImportedSelected: () -> Unit,
): PdfToolSession {
    val operationId = rememberSaveable(routeKey) { UUID.randomUUID().toString() }
    val currentState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = if (currentState.operationId == operationId) currentState else PdfUtilityUiState(
        operationId = operationId,
        documents = currentState.documents,
        loading = currentState.loading,
        loadError = currentState.loadError,
    )
    val selectedId = rememberSaveable(operationId) { mutableStateOf<Long?>(null) }
    val step = rememberSaveable(operationId) { mutableStateOf(PdfToolStep.SOURCE) }
    val password = remember(operationId, selectedId.value) { mutableStateOf("") }
    val session = PdfToolSession(operationId, state, viewModel, selectedId, step, password)
    val actionsState by actionsViewModel.uiState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    SecureWindow(enabled = session.document?.isProtected == true)
    LaunchedEffect(operationId) { viewModel.beginOperation(operationId) }
    DisposableEffect(lifecycle, viewModel, password) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                password.value = ""
                viewModel.backgrounded()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    var initialDocumentSelected by rememberSaveable(operationId) { mutableStateOf(false) }
    LaunchedEffect(initialDocumentId, state.documents, initialDocumentSelected) {
        if (!initialDocumentSelected) {
            state.documents.firstOrNull { it.id == initialDocumentId }?.let {
                session.selectDocument(it)
                initialDocumentSelected = true
            }
        }
    }
    LaunchedEffect(importedDocumentId, state.documents) {
        state.documents.firstOrNull { it.id == importedDocumentId }?.let {
            session.selectDocument(it)
            onImportedSelected()
        }
    }
    LaunchedEffect(session.selectedId, state.loading, state.documents) {
        if (!state.loading && session.selectedId != null && session.document == null) {
            session.clearSelection()
        }
    }
    LaunchedEffect(state.preparedOutput?.operationId, actionsState) {
        state.preparedOutput?.let { output ->
            if (actionsViewModel.acceptGeneratedDraft(
                    output.operationId, output.scan, output.suggestedName, output.suggestedTagId,
                )
            ) viewModel.confirmPreparedDelivery(output.operationId)
        }
    }
    LaunchedEffect(actionsState.editor?.generatedOperationId, state.operationId) {
        actionsState.editor?.generatedOperationId?.takeIf { it.startsWith("$operationId:") }?.let {
            viewModel.restoreAwaitingSave(it)
            session.step = PdfToolStep.OPTIONS
        }
    }
    LaunchedEffect(actionsState.generatedResult?.operationId, state.operationId) {
        actionsState.generatedResult?.takeIf { it.operationId.startsWith("$operationId:") }?.let {
            viewModel.restoreAwaitingSave(it.operationId)
            viewModel.finishGenerated(it.operationId, it.documentId)
            actionsViewModel.acknowledgeGeneratedResult(it.operationId)
            session.step = PdfToolStep.OPTIONS
        }
    }
    return session
}

internal fun PdfToolSession.canApply(importBusy: Boolean, externalPicker: Boolean = false): Boolean =
    step == PdfToolStep.OPTIONS && document != null && !state.busy && !importBusy &&
        !externalPicker && state.awaitingSaveOperationId == null &&
        state.savedDocumentId == null && !state.exportCompleted
