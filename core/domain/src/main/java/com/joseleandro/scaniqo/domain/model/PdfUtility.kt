package com.joseleandro.scaniqo.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class PdfUtility { EXTRACT_PAGES, PDF_TO_IMAGES, COMPRESS_PDF }

enum class PdfCompressionLevel { BALANCED, STRONG }

/** Uma cópia só é devolvida quando o tamanho real ficou menor que o original. */
data class PdfCompressionResult(
    val scan: ScannedDocument?,
    val originalBytes: Long,
    val resultBytes: Long,
)

enum class PdfImageFormat(val extension: String) { JPEG("jpg"), PNG("png") }
