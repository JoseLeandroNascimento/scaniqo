package com.joseleandro.scaniqo.ui.pdfTools.pdfToImages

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.joseleandro.scaniqo.core.ads.RewardedTool
import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.domain.model.PdfUtility
import com.joseleandro.scaniqo.domain.repository.AppSettingsRepository
import com.joseleandro.scaniqo.feature.pdftools.R
import com.joseleandro.scaniqo.ui.ads.rememberToolAdAction
import com.joseleandro.scaniqo.ui.documentCommon.DocumentActionsViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun PdfToImagesRoute(
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onImport: () -> Unit,
    importBusy: Boolean = false,
    importedDocumentId: Long? = null,
    initialDocumentId: Long? = null,
    initialImageFormat: PdfImageFormat? = null,
    onImportedSelected: () -> Unit = {},
    actionsViewModel: DocumentActionsViewModel,
    viewModel: PdfUtilityViewModel = koinViewModel(key = PdfUtility.PDF_TO_IMAGES.name),
    settingsRepository: AppSettingsRepository = koinInject(),
) {
    val session = rememberPdfToolSession(
        PdfUtility.PDF_TO_IMAGES.name, viewModel, actionsViewModel,
        initialDocumentId, importedDocumentId, onImportedSelected,
    )
    val defaultFormat = remember(session.operationId) {
        initialImageFormat ?: settingsRepository.settings.value.imageFormat
    }
    var format by rememberSaveable(session.operationId) { mutableStateOf(defaultFormat) }
    var selection by rememberSaveable(
        session.operationId, session.selectedId, stateSaver = PdfUtilityPageSelectionSaver,
    ) { mutableStateOf(PdfUtilityPageSelectionState()) }
    val export = rememberPdfImageExport(session, selection, format, viewModel)
    val passwordAgain = stringResource(R.string.strong_compression_password_again)
    val action = rememberToolAdAction(
        tool = RewardedTool.PDF_TO_IMAGES,
        contextKey = listOf(session.operationId, session.document, selection, format),
        active = session.canApply(importBusy, export.isPickingDestination),
        onApply = {
            if (session.document?.isProtected == true && session.password.isEmpty()) {
                viewModel.reportError(passwordAgain)
            } else {
                export.chooseDestination()
            }
        },
    )
    PdfDocumentToolHost(
        tool = PdfUtility.PDF_TO_IMAGES,
        title = R.string.utility_images_export_title,
        session = session,
        importBusy = importBusy,
        externalPicker = export.isPickingDestination,
        actionInProgress = action.inProgress,
        onBack = onBack,
        onImport = onImport,
        onRetry = viewModel::retryDocuments,
        onOpenDocument = onOpenDocument,
    ) {
        PdfToImagesScreen(
            state = session.state,
            document = session.document,
            pageSelection = selection,
            password = session.password,
            format = format,
            externalPicker = export.isPickingDestination || importBusy,
            onBack = { session.step = PdfToolStep.SOURCE },
            onChooseDocument = { session.step = PdfToolStep.SOURCE },
            onPageSelection = { selection = it },
            onPassword = { session.password = it },
            onFormat = { format = it },
            onAction = action.onClick,
            onRetry = viewModel::retryDocuments,
            showsVideo = action.showsVideo,
            actionInProgress = action.inProgress,
        )
    }
}
