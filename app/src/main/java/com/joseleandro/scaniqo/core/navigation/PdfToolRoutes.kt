package com.joseleandro.scaniqo.core.navigation

import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.domain.model.PdfUtility

/** Maps catalog actions and legacy saved keys to distinct navigation destinations. */
internal fun PdfUtility.toAppRoute(
    documentId: Long? = null,
    imageFormat: PdfImageFormat? = null,
): AppRoute = when (this) {
    PdfUtility.EXTRACT_PAGES -> AppRoute.ExtractPages(documentId)
    PdfUtility.PDF_TO_IMAGES -> AppRoute.PdfToImages(documentId, imageFormat)
    PdfUtility.COMPRESS_PDF -> AppRoute.CompressPdf(documentId)
}

internal val AppRoute?.pdfUtility: PdfUtility?
    get() = when (this) {
        is AppRoute.ExtractPages -> PdfUtility.EXTRACT_PAGES
        is AppRoute.PdfToImages -> PdfUtility.PDF_TO_IMAGES
        is AppRoute.CompressPdf -> PdfUtility.COMPRESS_PDF
        else -> null
    }
