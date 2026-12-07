package com.joseleandro.scaniqo.ui.pdfTools.common

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joseleandro.scaniqo.core.ads.RewardedTool
import com.joseleandro.scaniqo.core.ads.ToolAdAccessPolicy
import com.joseleandro.scaniqo.core.ads.ToolAdPermit
import com.joseleandro.scaniqo.domain.model.DOCUMENT_NAME_MAX_LENGTH
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.domain.model.PdfCompressionLevel
import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.domain.model.PdfPageSelection
import com.joseleandro.scaniqo.domain.model.ScannedDocument
import com.joseleandro.scaniqo.domain.repository.DocumentRepository
import com.joseleandro.scaniqo.domain.repository.PdfUtilityRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val ROUTE_ID = "pdf_utility_route_id"

class PdfUtilityViewModel(
    private val repository: PdfUtilityRepository,
    private val documents: DocumentRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val adAccess: ToolAdAccessPolicy? = null,
) : ViewModel() {
    private val preparedOutputs = PdfPreparedOutputStore(savedStateHandle)
    private val restoredOutput = preparedOutputs.restore()
    private val state = MutableStateFlow(
        PdfUtilityUiState(
            operationId = savedStateHandle[ROUTE_ID],
            preparedOutput = restoredOutput,
            awaitingSaveOperationId = restoredOutput?.operationId,
        ),
    )
    val uiState = state.asStateFlow()
    private var operation: Job? = null
    private var operationGeneration = 0L

    private var observation: Job? = null
    private var toolPermit: ToolAdPermit? = null

    private fun finishToolPermit(permit: ToolAdPermit?, success: Boolean) {
        if (permit == null || toolPermit !== permit) return
        toolPermit = null
        adAccess?.finish(permit, success)
    }

    override fun onCleared() {
        finishToolPermit(toolPermit, success = false)
        super.onCleared()
    }

    init { retryDocuments() }

    /** Nova entrada limpa o rascunho; rotação e retorno do seletor conservam a mesma operação. */
    fun beginOperation(id: String) {
        if (state.value.operationId == id) return
        operationGeneration++
        operation?.cancel()
        finishToolPermit(toolPermit, success = false)
        // Um temporário não entregue ainda pertence a esta ferramenta.
        state.value.preparedOutput?.let { output ->
            viewModelScope.launch { discardPreparedOutput(output.scan) }
        }
        operation = null
        preparedOutputs.clear()
        savedStateHandle[ROUTE_ID] = id
        state.update {
            PdfUtilityUiState(
                operationId = id,
                documents = it.documents,
                loading = it.loading,
                loadError = it.loadError,
            )
        }
    }

    fun retryDocuments() {
        observation?.cancel()
        state.update { it.copy(loading = true, loadError = false) }
        observation = viewModelScope.launch {
            documents.observeDocuments().catch {
                state.update { it.copy(loading = false, loadError = true) }
            }.collect { values ->
                state.update { it.copy(documents = values, loading = false, loadError = false) }
            }
        }
    }

    /** Gera a saída sem cadastrá-la; nome e tag são confirmados no formulário comum. */
    fun prepareCompression(
        id: Long,
        level: PdfCompressionLevel,
        password: String?,
        suggestedName: String,
        adUnavailable: Boolean = false,
    ): Boolean {
        if (state.value.busy || state.value.awaitingSaveOperationId != null) return false
        val permit = if (adAccess != null) {
            adAccess.acquire(RewardedTool.COMPRESSION, UUID.randomUUID().toString(), adUnavailable) ?: return false
        } else null
        toolPermit = permit
        runOperation { request ->
            var awaitingSave = false
            try {
                val document = document(id)
                state.update { it.copy(compressionResult = null, savedDocumentId = null) }
                val result = repository.compress(document, level, password)
                val scan = result.scan
                if (scan != null) {
                    prepareGenerated(scan, document.tagId, suggestedName, request)
                    awaitingSave = request == operationGeneration && state.value.awaitingSaveOperationId != null
                }
                if (request == operationGeneration) state.update {
                    it.copy(compressionResult = PdfCompressionSummary(result.originalBytes, result.resultBytes, null))
                }
            } finally {
                // A failed/no-gain attempt never spends the earned use.
                if (!awaitingSave) finishToolPermit(permit, success = false)
            }
        }
        return true
    }

    fun prepareExtraction(
        id: Long, pages: String, password: String?, suggestedName: String,
        adUnavailable: Boolean = false,
    ): Boolean {
        if (state.value.busy || state.value.awaitingSaveOperationId != null) return false
        val permit = adAccess?.acquire(
            RewardedTool.EXTRACT_PAGES, UUID.randomUUID().toString(), adUnavailable,
        )
        if (adAccess != null && permit == null) return false
        toolPermit = permit
        runOperation { request ->
            var awaitingSave = false
            try {
                val document = document(id)
                val scan = repository.extractPages(
                    document, PdfPageSelection.parse(pages, document.pageCount), password,
                )
                prepareGenerated(scan, document.tagId, suggestedName, request)
                awaitingSave = request == operationGeneration && state.value.awaitingSaveOperationId != null
            } finally {
                if (!awaitingSave) finishToolPermit(permit, success = false)
            }
        }
        return true
    }

    /** Chamar somente depois que o controlador comum aceitou o rascunho. */
    fun confirmPreparedDelivery(operationId: String) {
        if (state.value.preparedOutput?.operationId != operationId) return
        state.update { it.copy(preparedOutput = null) }
        preparedOutputs.clear()
    }

    /** Reassocia o formulário compartilhado após recriação do ViewModel da ferramenta. */
    fun restoreAwaitingSave(operationId: String) {
        val routeId = state.value.operationId ?: return
        if (operationId.startsWith("$routeId:") && state.value.awaitingSaveOperationId == null) {
            state.update { it.copy(awaitingSaveOperationId = operationId) }
        }
    }

    /** Resultado salvo ou descartado, correlacionado com a tentativa que criou o PDF. */
    fun finishGenerated(operationId: String, documentId: Long?) {
        if (state.value.awaitingSaveOperationId != operationId) return
        finishToolPermit(toolPermit, success = documentId != null)
        preparedOutputs.clear()
        state.update {
            it.copy(
                awaitingSaveOperationId = null,
                preparedOutput = null,
                savedDocumentId = documentId,
                compressionResult = it.compressionResult?.copy(documentId = documentId)
                    ?.takeIf { _ -> documentId != null },
            )
        }
    }

    private suspend fun prepareGenerated(
        scan: ScannedDocument, tagId: Long?, suggestedName: String, request: Long,
    ) {
        var accepted = false
        try {
            currentCoroutineContext().ensureActive()
            if (request != operationGeneration) return
            val operationId = "${state.value.operationId ?: "utility"}:${UUID.randomUUID()}"
            val output = PdfPreparedOutput(
                scan, operationId, suggestedName.take(DOCUMENT_NAME_MAX_LENGTH), tagId,
            )
            preparedOutputs.save(output)
            state.update {
                it.copy(
                    preparedOutput = output,
                    awaitingSaveOperationId = operationId,
                    savedDocumentId = null,
                )
            }
            accepted = true
        } finally {
            if (!accepted) withContext(NonCancellable) {
                if (request == operationGeneration) preparedOutputs.clear()
                discardPreparedOutput(scan)
            }
        }
    }

    fun clearCompressionResult() {
        if (!state.value.busy) state.update { it.copy(compressionResult = null, error = null) }
    }

    fun clearGeneratedCompletion() {
        if (!state.value.busy && state.value.awaitingSaveOperationId == null) state.update {
            it.copy(savedDocumentId = null, compressionResult = null, exportCompleted = false, error = null, message = null)
        }
    }

    fun exportImages(
        id: Long, pages: String, format: PdfImageFormat, target: String, password: String?,
        adUnavailable: Boolean = false,
    ): Boolean {
        if (state.value.busy || state.value.awaitingSaveOperationId != null) return false
        val permit = adAccess?.acquire(
            RewardedTool.PDF_TO_IMAGES, UUID.randomUUID().toString(), adUnavailable,
        )
        if (adAccess != null && permit == null) return false
        toolPermit = permit
        runOperation { request ->
            var exported = false
            try {
                val document = document(id)
                repository.exportImages(
                    document, PdfPageSelection.parse(pages, document.pageCount), format, target, password,
                )
                currentCoroutineContext().ensureActive()
                exported = request == operationGeneration
                if (exported) state.update {
                    it.copy(message = "Imagens exportadas em um arquivo ZIP.", exportCompleted = true)
                }
            } finally {
                finishToolPermit(permit, success = exported)
            }
        }
        return true
    }

    fun reportError(message: String) {
        state.update { it.copy(error = message) }
    }

    /** Credenciais nunca entram em SavedStateHandle; tarefas sensíveis param ao sair do app. */
    fun backgrounded() {
        operation?.cancel()
    }

    private fun runOperation(block: suspend (Long) -> Unit) {
        if (state.value.busy || state.value.awaitingSaveOperationId != null) return
        val request = operationGeneration
        state.update { it.copy(busy = true, error = null, message = null) }
        var started = false
        val permitAtStart = toolPermit
        val job = viewModelScope.launch {
            started = true
            try {
                block(request)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (request == operationGeneration) state.update {
                    it.copy(error = failure.message ?: "Não foi possível concluir a ferramenta.")
                }
            } finally {
                if (request == operationGeneration) state.update { it.copy(busy = false) }
            }
        }
        operation = job
        job.invokeOnCompletion {
            // Cancellation before dispatch never enters the coroutine's try/finally.
            if (!started && request == operationGeneration && operation === job) {
                finishToolPermit(permitAtStart, success = false)
                state.update { it.copy(busy = false) }
            }
        }
    }

    private suspend fun document(id: Long): DocumentModel {
        val found = requireNotNull(documents.findById(id)) { "O documento não está mais disponível." }
        currentCoroutineContext().ensureActive()
        return found
    }

    private suspend fun discardPreparedOutput(scan: ScannedDocument) {
        withContext(NonCancellable) {
            runCatching { documents.discardScan(scan) }
        }
    }
}
