package com.joseleandro.scaniqo.ui.pdfTools.common

import androidx.lifecycle.SavedStateHandle
import com.joseleandro.scaniqo.domain.model.ScannedDocument

private const val PREPARED_OPERATION_ID = "pdf_utility_prepared_operation_id"
private const val PREPARED_URI = "pdf_utility_prepared_uri"
private const val PREPARED_PAGE_COUNT = "pdf_utility_prepared_page_count"
private const val PREPARED_CREATED_AT = "pdf_utility_prepared_created_at"
private const val PREPARED_SIZE_BYTES = "pdf_utility_prepared_size_bytes"
private const val PREPARED_THUMBNAIL = "pdf_utility_prepared_thumbnail"
private const val PREPARED_PROTECTION = "pdf_utility_prepared_protection"
private const val PREPARED_NAME = "pdf_utility_prepared_name"
private const val PREPARED_TAG = "pdf_utility_prepared_tag"

internal class PdfPreparedOutputStore(private val savedStateHandle: SavedStateHandle) {
    fun restore(): PdfPreparedOutput? {
        val operationId = savedStateHandle.get<String>(PREPARED_OPERATION_ID) ?: return null
        val uri = savedStateHandle.get<String>(PREPARED_URI) ?: return null
        val pageCount = savedStateHandle.get<Int>(PREPARED_PAGE_COUNT) ?: return null
        val createdAt = savedStateHandle.get<Long>(PREPARED_CREATED_AT) ?: return null
        val sizeBytes = savedStateHandle.get<Long>(PREPARED_SIZE_BYTES) ?: return null
        val name = savedStateHandle.get<String>(PREPARED_NAME) ?: return null
        if (pageCount <= 0 || uri.isBlank()) return null
        return PdfPreparedOutput(
            scan = ScannedDocument(
                pdfUri = uri,
                pageCount = pageCount,
                createdAt = createdAt,
                sizeBytes = sizeBytes,
                thumbnailUri = savedStateHandle[PREPARED_THUMBNAIL],
                protectionKeyId = savedStateHandle[PREPARED_PROTECTION],
            ),
            operationId = operationId,
            suggestedName = name,
            suggestedTagId = savedStateHandle[PREPARED_TAG],
        )
    }

    fun save(output: PdfPreparedOutput) {
        savedStateHandle[PREPARED_OPERATION_ID] = output.operationId
        savedStateHandle[PREPARED_URI] = output.scan.pdfUri
        savedStateHandle[PREPARED_PAGE_COUNT] = output.scan.pageCount
        savedStateHandle[PREPARED_CREATED_AT] = output.scan.createdAt
        savedStateHandle[PREPARED_SIZE_BYTES] = output.scan.sizeBytes
        savedStateHandle[PREPARED_THUMBNAIL] = output.scan.thumbnailUri
        savedStateHandle[PREPARED_PROTECTION] = output.scan.protectionKeyId
        savedStateHandle[PREPARED_NAME] = output.suggestedName
        savedStateHandle[PREPARED_TAG] = output.suggestedTagId
    }

    fun clear() {
        listOf(PREPARED_OPERATION_ID, PREPARED_URI, PREPARED_PAGE_COUNT, PREPARED_CREATED_AT,
            PREPARED_SIZE_BYTES, PREPARED_THUMBNAIL, PREPARED_PROTECTION, PREPARED_NAME,
            PREPARED_TAG).forEach { savedStateHandle.remove<Any>(it) }
    }

}
