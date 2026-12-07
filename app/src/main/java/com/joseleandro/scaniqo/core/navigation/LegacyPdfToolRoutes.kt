package com.joseleandro.scaniqo.core.navigation

import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// These keys only decode saved stacks from older releases. They have no navigation entries.
// Keep their serialized names and enum order stable; retired tools resolve to the tools catalog.
@Serializable
@SerialName("com.joseleandro.scaniqo.domain.model.PdfUtility")
internal enum class LegacyPdfUtility {
    EXTRACT_PAGES, PDF_TO_IMAGES, IMAGES_TO_PDF, ID_CARD, RECEIPT, COMPRESS_PDF,
}

@Serializable
@SerialName("pdf_utility")
internal data class LegacyPdfUtilityTool(
    val tool: LegacyPdfUtility,
    val documentId: Long? = null,
    val imageFormat: PdfImageFormat? = null,
) : AppRoute

@Serializable
@SerialName("images_to_pdf")
internal data object LegacyImagesToPdf : AppRoute

@Serializable
@SerialName("id_card")
internal data object LegacyIdCard : AppRoute

@Serializable
@SerialName("receipt")
internal data class LegacyReceipt(val documentId: Long? = null) : AppRoute

@Serializable
@SerialName("document_certificates")
internal data object LegacyDocumentCertificates : AppRoute

internal fun AppRoute.currentDestination(): AppRoute = when (this) {
    is LegacyPdfUtilityTool -> when (tool) {
        LegacyPdfUtility.EXTRACT_PAGES -> AppRoute.ExtractPages(documentId)
        LegacyPdfUtility.PDF_TO_IMAGES -> AppRoute.PdfToImages(documentId, imageFormat)
        LegacyPdfUtility.COMPRESS_PDF -> AppRoute.CompressPdf(documentId)
        LegacyPdfUtility.IMAGES_TO_PDF, LegacyPdfUtility.ID_CARD, LegacyPdfUtility.RECEIPT -> AppRoute.Tools
    }
    LegacyImagesToPdf, LegacyIdCard, is LegacyReceipt, LegacyDocumentCertificates -> AppRoute.Tools
    else -> this
}

internal fun List<AppRoute>.migrateLegacyDestinations(): List<AppRoute> = buildList {
    var previousWasFallback = false
    for (route in this@migrateLegacyDestinations) {
        val destination = route.currentDestination()
        val isFallback = destination == AppRoute.Tools && route != destination
        val duplicatesFallback = destination == AppRoute.Tools && lastOrNull() == destination &&
            (isFallback || previousWasFallback)
        if (!duplicatesFallback) add(destination)
        previousWasFallback = isFallback
    }
}
