package com.joseleandro.scaniqo.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.joseleandro.scaniqo.domain.model.PdfUtility
import com.joseleandro.scaniqo.ui.documentCommon.DocumentActionsViewModel
import com.joseleandro.scaniqo.ui.documents.model.PdfImportDestination
import com.joseleandro.scaniqo.ui.pdfTools.extractPages.ExtractPagesRoute
import com.joseleandro.scaniqo.ui.pdfTools.pdfToImages.PdfToImagesRoute
import com.joseleandro.scaniqo.ui.pdfTools.compressPdf.CompressPdfRoute

/** Each tool owns a navigation entry, its saved UI state, and its ViewModel store. */
internal fun EntryProviderScope<AppRoute>.pdfToolEntries(
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onImportForTool: (PdfImportDestination) -> Unit,
    importBusy: Boolean,
    importedDocumentId: Long?,
    importedTool: PdfUtility?,
    onImportedSelected: () -> Unit,
    actionsViewModel: DocumentActionsViewModel,
) {
    entry<AppRoute.ExtractPages> { route ->
        ExtractPagesRoute(
            onBack = onBack,
            onOpenDocument = onOpenDocument,
            onImport = { onImportForTool(PdfImportDestination.EXTRACT_PAGES) },
            importBusy = importBusy,
            importedDocumentId = importedDocumentId.takeIf { importedTool == PdfUtility.EXTRACT_PAGES },
            initialDocumentId = route.documentId,
            onImportedSelected = onImportedSelected,
            actionsViewModel = actionsViewModel,
        )
    }
    entry<AppRoute.PdfToImages> { route ->
        PdfToImagesRoute(
            onBack = onBack,
            onOpenDocument = onOpenDocument,
            onImport = { onImportForTool(PdfImportDestination.PDF_TO_IMAGES) },
            importBusy = importBusy,
            importedDocumentId = importedDocumentId.takeIf { importedTool == PdfUtility.PDF_TO_IMAGES },
            initialDocumentId = route.documentId,
            initialImageFormat = route.imageFormat,
            onImportedSelected = onImportedSelected,
            actionsViewModel = actionsViewModel,
        )
    }
    entry<AppRoute.CompressPdf> { route ->
        CompressPdfRoute(
            onBack = onBack,
            onOpenDocument = onOpenDocument,
            onImport = { onImportForTool(PdfImportDestination.COMPRESS_PDF) },
            importBusy = importBusy,
            importedDocumentId = importedDocumentId.takeIf { importedTool == PdfUtility.COMPRESS_PDF },
            initialDocumentId = route.documentId,
            onImportedSelected = onImportedSelected,
            actionsViewModel = actionsViewModel,
        )
    }
}
