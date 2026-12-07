package com.joseleandro.scaniqo.ui.pdfTools.extractPages

import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityViewModel
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfToolStep
import com.joseleandro.scaniqo.ui.pdfTools.common.rememberPdfToolSession
import com.joseleandro.scaniqo.ui.pdfTools.common.canApply
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityPageSelectionSaver
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityPageSelectionState
import com.joseleandro.scaniqo.ui.pdfTools.components.PdfDocumentToolHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.joseleandro.scaniqo.core.ads.RewardedTool
import com.joseleandro.scaniqo.domain.model.DOCUMENT_NAME_MAX_LENGTH
import com.joseleandro.scaniqo.domain.model.PdfUtility
import com.joseleandro.scaniqo.feature.pdftools.R
import com.joseleandro.scaniqo.ui.ads.rememberToolAdAction
import com.joseleandro.scaniqo.ui.documentCommon.DocumentActionsViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun ExtractPagesRoute(
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onImport: () -> Unit,
    importBusy: Boolean = false,
    importedDocumentId: Long? = null,
    initialDocumentId: Long? = null,
    onImportedSelected: () -> Unit = {},
    actionsViewModel: DocumentActionsViewModel,
    viewModel: PdfUtilityViewModel = koinViewModel(key = PdfUtility.EXTRACT_PAGES.name),
) {
    val session = rememberPdfToolSession(
        PdfUtility.EXTRACT_PAGES.name, viewModel, actionsViewModel,
        initialDocumentId, importedDocumentId, onImportedSelected,
    )
    var selection by rememberSaveable(
        session.operationId, session.selectedId, stateSaver = PdfUtilityPageSelectionSaver,
    ) { mutableStateOf(PdfUtilityPageSelectionState()) }
    val suffix = stringResource(R.string.utility_extract_title)
    val passwordAgain = stringResource(R.string.strong_compression_password_again)
    val action = rememberToolAdAction(
        tool = RewardedTool.EXTRACT_PAGES,
        contextKey = listOf(session.operationId, session.document, selection),
        active = session.canApply(importBusy),
        onApply = { adUnavailable ->
            val document = session.document
            if (document?.isProtected == true && session.password.isEmpty()) {
                viewModel.reportError(passwordAgain)
            } else if (document != null && !selection.draftActive &&
                selection.from.isBlank() && selection.until.isBlank()
            ) {
                runCatching { selection.selection.parserValue(document.pageCount) }.getOrNull()?.let {
                    viewModel.prepareExtraction(
                        document.id, it, session.password,
                        (document.name + " — " + suffix).take(DOCUMENT_NAME_MAX_LENGTH),
                        adUnavailable,
                    )
                }
            }
        },
    )
    PdfDocumentToolHost(
        tool = PdfUtility.EXTRACT_PAGES,
        title = R.string.utility_extract_title,
        session = session,
        importBusy = importBusy,
        externalPicker = false,
        actionInProgress = action.inProgress,
        onBack = onBack,
        onImport = onImport,
        onRetry = viewModel::retryDocuments,
        onOpenDocument = onOpenDocument,
    ) {
        ExtractPagesScreen(
            state = session.state,
            document = session.document,
            pageSelection = selection,
            password = session.password,
            externalPicker = importBusy,
            onBack = { session.step = PdfToolStep.SOURCE },
            onChooseDocument = { session.step = PdfToolStep.SOURCE },
            onPageSelection = { selection = it },
            onPassword = { session.password = it },
            onAction = action.onClick,
            onRetry = viewModel::retryDocuments,
            showsVideo = action.showsVideo,
            actionInProgress = action.inProgress,
        )
    }
}
