package com.joseleandro.scaniqo.ui.pdfTools.extractPages

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.feature.pdftools.R
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityUiState
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityPageSelectionState
import com.joseleandro.scaniqo.ui.pdfTools.common.UtilityPageSelection
import com.joseleandro.scaniqo.ui.pdfTools.common.UtilityPageSelectionMode
import androidx.compose.ui.Modifier
import com.joseleandro.scaniqo.ui.pdfTools.components.PdfPageSelectionScreen

@Composable
internal fun ExtractPagesScreen(
    state: PdfUtilityUiState,
    document: DocumentModel?,
    pageSelection: PdfUtilityPageSelectionState,
    password: String,
    externalPicker: Boolean,
    onBack: () -> Unit,
    onChooseDocument: () -> Unit,
    onPageSelection: (PdfUtilityPageSelectionState) -> Unit,
    onPassword: (String) -> Unit,
    onAction: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    showsVideo: Boolean = false,
    actionInProgress: Boolean = false,
) {
    PdfPageSelectionScreen(
        title = stringResource(R.string.utility_extract_title),
        actionLabel = stringResource(R.string.utility_extract_action),
        videoActionLabel = stringResource(CoreResourcesR.string.tool_ad_watch_apply),
        selectedPagesActionLabel = { count ->
            pluralStringResource(R.plurals.pages_v2_create_pdf, count, count)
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
    )
}

@Preview(name = "Extrair páginas", widthDp = 390, heightDp = 844, locale = "pt-rBR")
@Preview(name = "Extrair páginas tablet", widthDp = 1280, heightDp = 800, locale = "pt-rBR")
@Preview(name = "Extrair páginas dobrável", widthDp = 673, heightDp = 841, locale = "pt-rBR")
@Preview(name = "Extrair páginas escuro", widthDp = 390, heightDp = 844, locale = "pt-rBR", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Extrair páginas fonte ampliada", widthDp = 320, heightDp = 740, locale = "pt-rBR", fontScale = 1.5f)
@Composable
private fun ExtractPagesPreview() {
    ExtractPagesPreviewContent(PdfUtilityPageSelectionState(
        selection = UtilityPageSelection.fromText("1,3-5", 6),
    ))
}

@Preview(name = "Seleção por intervalos", widthDp = 390, heightDp = 844, locale = "pt-rBR")
@Preview(name = "Intervalos compacto", widthDp = 320, heightDp = 740, locale = "pt-rBR", fontScale = 1.5f)
@Composable
private fun ExtractPagesRangesPreview() {
    ExtractPagesPreviewContent(PdfUtilityPageSelectionState(
        selection = UtilityPageSelection.none(),
        mode = UtilityPageSelectionMode.INTERVALS,
        draft = "2-4, 6",
        draftActive = true,
    ))
}

@Composable
private fun ExtractPagesPreviewContent(selection: PdfUtilityPageSelectionState) {
    ScaniqoTheme {
        ExtractPagesScreen(
            state = PdfUtilityUiState(loading = false),
            document = DocumentModel(1, "Contrato de prestação de serviços", "preview", 6, 0, 1_250_000),
            pageSelection = selection,
            password = "",
            externalPicker = false,
            onBack = {},
            onChooseDocument = {},
            onPageSelection = {},
            onPassword = {},
            onAction = {},
            onRetry = {},
        )
    }
}
