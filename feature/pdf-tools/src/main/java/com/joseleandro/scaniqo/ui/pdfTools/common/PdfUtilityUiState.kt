package com.joseleandro.scaniqo.ui.pdfTools.common

import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.domain.model.ScannedDocument

data class PdfPreparedOutput(
    val scan: ScannedDocument,
    val operationId: String,
    val suggestedName: String,
    val suggestedTagId: Long?,
)

data class PdfCompressionSummary(
    val originalBytes: Long,
    val resultBytes: Long,
    val documentId: Long?,
)

data class PdfUtilityUiState(
    val operationId: String? = null,
    val documents: List<DocumentModel> = emptyList(),
    val loading: Boolean = true,
    val loadError: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val compressionResult: PdfCompressionSummary? = null,
    val preparedOutput: PdfPreparedOutput? = null,
    val awaitingSaveOperationId: String? = null,
    val savedDocumentId: Long? = null,
    val exportCompleted: Boolean = false,
)

