package com.joseleandro.scaniqo.ui.pdfTools.compressPdf

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.pdftools.R
import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.joseleandro.scaniqo.ui.components.ScaniqoFieldDefaults
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.ui.ads.ToolAdActionContent
import com.joseleandro.scaniqo.ui.ads.PremiumAdFreeButton
import com.joseleandro.scaniqo.core.localization.localizedRuntimeMessage
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.domain.model.PdfCompressionLevel
import com.joseleandro.scaniqo.ui.documentCommon.components.PdfSourceSelection
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityUiState
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfCompressionSummary
import com.joseleandro.scaniqo.ui.pdfTools.compressPdf.components.CompressionHero
import com.joseleandro.scaniqo.ui.pdfTools.compressPdf.components.CompressionLevelSelection
import com.joseleandro.scaniqo.ui.pdfTools.compressPdf.components.CompressionSizes
import com.joseleandro.scaniqo.ui.pdfTools.compressPdf.components.CompressionError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CompressPdfScreen(
    state: PdfUtilityUiState,
    document: DocumentModel?,
    password: String,
    compression: PdfCompressionLevel,
    externalPicker: Boolean,
    onBack: () -> Unit,
    onChooseDocument: () -> Unit,
    onPassword: (String) -> Unit,
    onCompression: (PdfCompressionLevel) -> Unit,
    onAction: () -> Unit,
    onRetry: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    modifier: Modifier = Modifier,
    showsVideo: Boolean = false,
    actionInProgress: Boolean = false,
) {
    val awaitingSave = state.awaitingSaveOperationId != null
    val enabled = !state.busy && !externalPicker && !awaitingSave && !actionInProgress
    val result = state.compressionResult
    val completedId = result?.documentId
    val ready = enabled && document != null &&
        (!document.isProtected || password.isNotEmpty())
    val scroll = rememberScrollState()
    LaunchedEffect(state.busy, result, awaitingSave) {
        if (state.busy || result != null || awaitingSave) scroll.animateScrollTo(0)
    }
    Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.utility_workspace_compress_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !state.busy && !externalPicker && !awaitingSave) {
                        Icon(painterResource(CoreResourcesR.drawable.arrow_back_24px), stringResource(R.string.utility_back))
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding()
                        .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 840.dp).fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { if (completedId != null) onOpenDocument(completedId) else onAction() },
                        enabled = if (completedId != null) enabled else ready,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        ToolAdActionContent(
                            isVideo = showsVideo && completedId == null,
                            label = stringResource(when {
                                completedId != null -> R.string.utility_workspace_open_result
                                state.busy || actionInProgress -> R.string.utility_workspace_busy
                                awaitingSave -> R.string.utility_output_finish_in_sheet
                                showsVideo -> CoreResourcesR.string.tool_ad_watch_apply
                                else -> R.string.compression_action
                            }),
                        )
                    }
                    Text(stringResource(if (showsVideo && completedId == null)
                        CoreResourcesR.string.tool_ad_reward_hint else R.string.compression_original_kept),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center)
                    if (showsVideo && completedId == null) PremiumAdFreeButton()
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 840.dp).fillMaxWidth()
                .verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            CompressionHero(state.busy, awaitingSave, result, Modifier.fillMaxWidth())
            if (state.busy || state.loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (state.loadError) {
                CompressionError(stringResource(R.string.utility_library_error))
                TextButton(onClick = onRetry, enabled = enabled) {
                    Text(stringResource(CoreResourcesR.string.documents_retry))
                }
            }
            state.error?.let { CompressionError(localizedRuntimeMessage(it)) }
            if (result != null) CompressionSizes(result)
            CompressionSource(document, enabled, onChooseDocument)
            if (!state.busy && !awaitingSave) {
                if (completedId != null) {
                    TextButton(onClick = onChooseDocument, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.compression_choose_another))
                    }
                } else {
                    if (document != null) {
                        if (document.isProtected) {
                            OutlinedTextField(
                                shape = ScaniqoFieldDefaults.shape,
                                value = password, onValueChange = onPassword,
                                modifier = Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                                label = { Text(stringResource(R.string.utility_password)) },
                                leadingIcon = { Icon(painterResource(CoreResourcesR.drawable.ic_document_lock), null) },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            )
                        }
                        CompressionLevelSelection(compression, enabled, onCompression)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompressionSource(
    document: DocumentModel?,
    enabled: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PdfSourceSelection(
        document = document,
        emptyTitle = stringResource(R.string.utility_select_pdf),
        emptyHint = stringResource(R.string.compression_from_library),
        changeLabel = stringResource(R.string.utility_change_pdf),
        onChoose = onChoose,
        modifier = modifier,
        enabled = enabled,
    )
}

@Preview(name = "Compressão em andamento", widthDp = 390, heightDp = 844, locale = "pt-rBR")
@Composable
private fun CompressionBusyPreview() = CompressionStatePreview(PdfUtilityUiState(loading = false, busy = true))

@Preview(name = "Compressão aguardando salvamento", widthDp = 390, heightDp = 844, locale = "pt-rBR")
@Composable
private fun CompressionAwaitingSavePreview() = CompressionStatePreview(
    PdfUtilityUiState(
        loading = false,
        awaitingSaveOperationId = "preview:1",
        compressionResult = PdfCompressionSummary(1_250_000, 680_000, null),
    ),
)

@Preview(name = "PDF comprimido", widthDp = 390, heightDp = 844, locale = "pt-rBR")
@Preview(name = "PDF comprimido escuro", widthDp = 390, heightDp = 844, locale = "pt-rBR",
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CompressionCompletePreview() = CompressionStatePreview(
    PdfUtilityUiState(loading = false, compressionResult = PdfCompressionSummary(1_250_000, 680_000, 2)),
)

@Preview(name = "Compressão sem redução", widthDp = 320, heightDp = 740, locale = "pt-rBR", fontScale = 1.5f)
@Composable
private fun CompressionNoGainPreview() = CompressionStatePreview(
    PdfUtilityUiState(loading = false, compressionResult = PdfCompressionSummary(1_250_000, 1_250_000, null)),
)

@Composable
private fun CompressionStatePreview(state: PdfUtilityUiState, modifier: Modifier = Modifier) {
    ScaniqoTheme {
        CompressPdfScreen(
            state = state, document = DocumentModel(1, "Contrato de prestação de serviços", "preview", 6, 0, 1_250_000),
            password = "", compression = PdfCompressionLevel.BALANCED,
            externalPicker = false, onBack = {}, onChooseDocument = {},
            onPassword = {}, onCompression = {}, onAction = {}, onRetry = {}, onOpenDocument = {}, modifier = modifier,
        )
    }
}

@Preview(name = "Comprimir PDF", widthDp = 390, heightDp = 844, locale = "pt-rBR")
@Preview(name = "Compressão tablet", widthDp = 1280, heightDp = 800, locale = "pt-rBR")
@Preview(name = "Compressão estreita", widthDp = 320, heightDp = 640, fontScale = 1.5f, locale = "pt-rBR")
@Composable
private fun CompressPdfPreview() {
    CompressionStatePreview(PdfUtilityUiState(loading = false))
}
