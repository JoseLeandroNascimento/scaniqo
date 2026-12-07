package com.joseleandro.scaniqo.ui.pdfTools.compressPdf

import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityViewModel
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfToolStep
import com.joseleandro.scaniqo.ui.pdfTools.common.rememberPdfToolSession
import com.joseleandro.scaniqo.ui.pdfTools.common.canApply
import com.joseleandro.scaniqo.ui.pdfTools.components.PdfDocumentToolHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.joseleandro.scaniqo.core.ads.RewardedTool
import com.joseleandro.scaniqo.domain.model.DOCUMENT_NAME_MAX_LENGTH
import com.joseleandro.scaniqo.domain.model.PdfUtility
import com.joseleandro.scaniqo.domain.repository.AppSettingsRepository
import com.joseleandro.scaniqo.feature.pdftools.R
import com.joseleandro.scaniqo.ui.ads.rememberToolAdAction
import com.joseleandro.scaniqo.ui.documentCommon.DocumentActionsViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun CompressPdfRoute(
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onImport: () -> Unit,
    importBusy: Boolean = false,
    importedDocumentId: Long? = null,
    initialDocumentId: Long? = null,
    onImportedSelected: () -> Unit = {},
    actionsViewModel: DocumentActionsViewModel,
    viewModel: PdfUtilityViewModel = koinViewModel(key = PdfUtility.COMPRESS_PDF.name),
    settingsRepository: AppSettingsRepository = koinInject(),
) {
    val session = rememberPdfToolSession(
        PdfUtility.COMPRESS_PDF.name, viewModel, actionsViewModel,
        initialDocumentId, importedDocumentId, onImportedSelected,
    )
    val defaultLevel = remember(session.operationId) { settingsRepository.settings.value.compressionLevel }
    var compression by rememberSaveable(session.operationId) { mutableStateOf(defaultLevel) }
    val suffix = stringResource(R.string.utility_workspace_compress_title)
    val passwordAgain = stringResource(R.string.strong_compression_password_again)
    val action = rememberToolAdAction(
        tool = RewardedTool.COMPRESSION,
        contextKey = listOf(session.operationId, session.document, compression),
        active = session.canApply(importBusy),
        onApply = { adUnavailable ->
            val document = session.document
            if (document?.isProtected == true && session.password.isEmpty()) {
                viewModel.reportError(passwordAgain)
            } else if (document != null) {
                viewModel.prepareCompression(
                    document.id, compression, session.password,
                    (document.name + " — " + suffix).take(DOCUMENT_NAME_MAX_LENGTH),
                    adUnavailable,
                )
            }
        },
    )
    PdfDocumentToolHost(
        tool = PdfUtility.COMPRESS_PDF,
        title = R.string.utility_workspace_compress_title,
        session = session,
        importBusy = importBusy,
        externalPicker = false,
        actionInProgress = action.inProgress,
        onBack = onBack,
        onImport = onImport,
        onRetry = viewModel::retryDocuments,
        onOpenDocument = onOpenDocument,
    ) {
        CompressPdfScreen(
            state = session.state,
            document = session.document,
            password = session.password,
            compression = compression,
            externalPicker = importBusy,
            onBack = { session.step = PdfToolStep.SOURCE },
            onChooseDocument = { session.step = PdfToolStep.SOURCE },
            onPassword = { session.password = it },
            onCompression = { compression = it; viewModel.clearCompressionResult() },
            onAction = action.onClick,
            onRetry = viewModel::retryDocuments,
            onOpenDocument = onOpenDocument,
            showsVideo = action.showsVideo,
            actionInProgress = action.inProgress,
        )
    }
}
