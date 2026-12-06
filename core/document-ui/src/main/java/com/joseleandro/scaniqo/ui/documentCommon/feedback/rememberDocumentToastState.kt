package com.joseleandro.scaniqo.ui.documentCommon.feedback

import com.joseleandro.scaniqo.core.documentui.R
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import com.joseleandro.scaniqo.ui.components.toast.AppToastState
import com.joseleandro.scaniqo.ui.components.toast.AppToastType
import com.joseleandro.scaniqo.ui.components.toast.rememberAppToastState
import com.joseleandro.scaniqo.ui.documentCommon.state.DocumentMessage

@Composable
fun rememberDocumentToastState(
    message: DocumentMessage?,
    onMessageShown: () -> Unit,
): AppToastState {
    val state = rememberAppToastState()
    val resource = when (message) {
        DocumentMessage.SAVED -> CoreResourcesR.string.document_saved
        DocumentMessage.UPDATED -> R.string.document_updated
        DocumentMessage.DELETED -> R.string.document_deleted
        DocumentMessage.DOWNLOADED -> R.string.document_downloaded
        DocumentMessage.SCAN_ERROR -> R.string.document_scan_error
        DocumentMessage.PREPARE_ERROR -> R.string.document_prepare_error
        DocumentMessage.EXPORT_ERROR -> R.string.document_export_error
        DocumentMessage.SHARE_ERROR -> R.string.document_share_error
        DocumentMessage.DRIVE_ERROR -> R.string.document_drive_error
        DocumentMessage.PRINT_ERROR -> R.string.document_print_error
        else -> null
    }
    val text = resource?.let { stringResource(it) }
    val type = when (message) {
        DocumentMessage.SCAN_ERROR, DocumentMessage.PREPARE_ERROR,
        DocumentMessage.EXPORT_ERROR, DocumentMessage.SHARE_ERROR,
        DocumentMessage.DRIVE_ERROR, DocumentMessage.PRINT_ERROR -> AppToastType.ERROR

        else -> AppToastType.SUCCESS
    }
    LaunchedEffect(message) {
        if (text != null) {
            state.show(message = text, type = type)
            onMessageShown()
        }
    }
    return state
}
