package com.joseleandro.scaniqo.ui.pdfTools.components

import com.joseleandro.scaniqo.ui.pdfTools.common.PdfToolSession
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfToolStep
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.joseleandro.scaniqo.domain.model.PdfUtility
import com.joseleandro.scaniqo.feature.pdftools.R
import com.joseleandro.scaniqo.ui.documentCommon.components.DocumentSourceStep
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfDocumentToolHost(
    tool: PdfUtility,
    @StringRes title: Int,
    session: PdfToolSession,
    importBusy: Boolean,
    externalPicker: Boolean,
    actionInProgress: Boolean,
    onBack: () -> Unit,
    onImport: () -> Unit,
    onRetry: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    content: @Composable () -> Unit,
) {
    val state = session.state
    val blocked = state.busy || importBusy || externalPicker || actionInProgress
    BackHandler(enabled = blocked) {}
    BackHandler(
        enabled = !blocked && session.step == PdfToolStep.OPTIONS &&
            state.awaitingSaveOperationId == null && state.savedDocumentId == null,
    ) {
        if (state.exportCompleted) session.chooseAnotherDocument()
        else session.step = PdfToolStep.SOURCE
    }

    when {
        session.step == PdfToolStep.SOURCE -> Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack, enabled = !blocked) {
                            Icon(
                                painterResource(CoreResourcesR.drawable.arrow_back_24px),
                                stringResource(R.string.utility_back),
                            )
                        }
                    },
                )
            },
        ) { padding ->
            DocumentSourceStep(
                toolTitle = stringResource(title),
                documents = state.documents,
                isLoading = state.loading,
                loadError = state.loadError,
                enabled = !blocked,
                onSelectDocument = session::selectDocument,
                onPickDevice = onImport,
                onRetryDocuments = onRetry,
                currentDocument = session.document,
                onResume = { if (session.document != null) session.step = PdfToolStep.OPTIONS },
                modifier = Modifier.padding(padding),
            )
        }
        state.busy -> Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(title)) },
                    navigationIcon = {
                        IconButton(onClick = {}, enabled = false) {
                            Icon(
                                painterResource(CoreResourcesR.drawable.arrow_back_24px),
                                stringResource(R.string.utility_back),
                            )
                        }
                    },
                )
            },
        ) { padding ->
            PdfToolProcessingContent(tool, busy = true, modifier = Modifier.padding(padding))
        }
        state.awaitingSaveOperationId != null ->
            PdfUtilityPendingSaveContent(tool, session.document?.name, state.compressionResult)
        state.savedDocumentId != null || state.exportCompleted ->
            PdfUtilityCompletedContent(
                tool = tool,
                onBack = session::chooseAnotherDocument,
                onOpenDocument = state.savedDocumentId?.let { id -> { onOpenDocument(id) } },
            )
        else -> content()
    }
}

