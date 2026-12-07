package com.joseleandro.scaniqo.ui.pdfTools.pdfToImages

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.feature.pdftools.R
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityUiState
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityPageSelectionState
import com.joseleandro.scaniqo.ui.pdfTools.components.PdfPageSelectionScreen
import com.joseleandro.scaniqo.ui.pdfTools.pdfToImages.components.PdfImageFormatSelection

@Composable
internal fun PdfToImagesScreen(
    state: PdfUtilityUiState,
    document: DocumentModel?,
    pageSelection: PdfUtilityPageSelectionState,
    password: String,
    format: PdfImageFormat,
    externalPicker: Boolean,
    onBack: () -> Unit,
    onChooseDocument: () -> Unit,
    onPageSelection: (PdfUtilityPageSelectionState) -> Unit,
    onPassword: (String) -> Unit,
    onFormat: (PdfImageFormat) -> Unit,
    onAction: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    showsVideo: Boolean = false,
    actionInProgress: Boolean = false,
) {
    PdfPageSelectionScreen(
        title = stringResource(R.string.utility_images_export_title),
        actionLabel = stringResource(R.string.utility_export_action),
        videoActionLabel = stringResource(R.string.tool_ad_watch_export),
        selectedPagesActionLabel = { count ->
            pluralStringResource(R.plurals.pages_v2_export_images, count, count)
        },
        state = state,
        document = document,
        pageSelection = pageSelection,
        password = password,
        externalPicker = externalPicker,
        onBack = onBack,
        onChooseDocument = onChooseDocument,
        onPageSelection = onPageSelection,
        onPassword = onPassword,
        onAction = onAction,
        onRetry = onRetry,
        modifier = modifier,
        showsVideo = showsVideo,
        actionInProgress = actionInProgress,
        options = { enabled -> PdfImageFormatSelection(format, enabled, onFormat) },
    )
}

@Preview(name = "PDF para imagens", widthDp = 390, heightDp = 844, locale = "pt-rBR")
@Composable
private fun PdfToImagesPreview() {
    ScaniqoTheme {
        PdfToImagesScreen(
            state = PdfUtilityUiState(loading = false),
            document = DocumentModel(1, "Contrato de prestação de serviços", "preview", 6, 0, 1_250_000),
            pageSelection = PdfUtilityPageSelectionState(),
            password = "",
            format = PdfImageFormat.JPEG,
            externalPicker = false,
            onBack = {},
            onChooseDocument = {},
            onPageSelection = {},
            onPassword = {},
            onFormat = {},
            onAction = {},
            onRetry = {},
        )
    }
}
