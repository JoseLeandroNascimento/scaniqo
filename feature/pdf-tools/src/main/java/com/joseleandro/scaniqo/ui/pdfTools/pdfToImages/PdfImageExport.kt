package com.joseleandro.scaniqo.ui.pdfTools.pdfToImages

import com.joseleandro.scaniqo.ui.pdfTools.common.PdfToolSession
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityPageSelectionState
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.feature.pdftools.R
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR

internal class PdfImageExport(
    val isPickingDestination: Boolean,
    val chooseDestination: () -> Unit,
)

@Composable
internal fun rememberPdfImageExport(
    session: PdfToolSession,
    selection: PdfUtilityPageSelectionState,
    format: PdfImageFormat,
    viewModel: PdfUtilityViewModel,
): PdfImageExport {
    val picker = rememberPdfExternalPicker(session.operationId, viewModel::reportError)
    var pendingSourceId by rememberSaveable(session.operationId) { mutableStateOf<Long?>(null) }
    var pendingPages by rememberSaveable(session.operationId) { mutableStateOf("") }
    var pendingFormat by rememberSaveable(session.operationId) { mutableStateOf(PdfImageFormat.JPEG) }
    var pendingPassword by remember(session.operationId) { mutableStateOf<String?>(null) }
    val archiveName = stringResource(CoreResourcesR.string.utility_pages) + ".zip"
    val passwordAgain = stringResource(R.string.utility_zip_password_again)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { destination ->
        picker.isOpen = false
        val sourceId = pendingSourceId
        val pages = pendingPages
        val imageFormat = pendingFormat
        val password = pendingPassword
        pendingSourceId = null
        pendingPassword = null
        if (destination != null && sourceId != null && sourceId == session.selectedId) {
            val source = session.state.documents.firstOrNull { it.id == sourceId }
            if (source?.isProtected == true && password.isNullOrEmpty()) {
                viewModel.reportError(passwordAgain)
            } else if (!viewModel.exportImages(
                    sourceId, pages, imageFormat, destination.toString(), password,
                    // Authorization preceded SAF; returning must not require a second ad.
                    adUnavailable = true,
                )
            ) {
                viewModel.reportError("Não foi possível concluir a ferramenta.")
            }
        }
    }
    return PdfImageExport(
        isPickingDestination = picker.isOpen,
        chooseDestination = choose@{
            val source = session.document ?: return@choose
            if (picker.isOpen || session.state.busy || selection.draftActive ||
                selection.from.isNotBlank() || selection.until.isNotBlank()
            ) return@choose
            val pages = runCatching { selection.selection.parserValue(source.pageCount) }
                .getOrNull() ?: return@choose
            pendingSourceId = source.id
            pendingPages = pages
            pendingFormat = format
            pendingPassword = session.password
            picker.launch(onFailure = {
                pendingSourceId = null
                pendingPassword = null
            }) { launcher.launch(archiveName) }
        },
    )
}
