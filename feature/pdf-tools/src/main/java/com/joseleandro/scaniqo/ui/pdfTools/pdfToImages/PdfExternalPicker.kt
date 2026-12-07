package com.joseleandro.scaniqo.ui.pdfTools.pdfToImages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

internal class PdfExternalPicker(
    openState: MutableState<Boolean>,
    private val onError: (String) -> Unit,
) {
    var isOpen by openState

    fun launch(onFailure: () -> Unit = {}, action: () -> Unit) {
        if (isOpen) return
        isOpen = true
        try {
            action()
        } catch (_: Exception) {
            isOpen = false
            onFailure()
            onError("Não foi possível abrir o seletor de arquivos.")
        }
    }
}

@Composable
internal fun rememberPdfExternalPicker(
    operationId: String,
    onError: (String) -> Unit,
): PdfExternalPicker = PdfExternalPicker(
    rememberSaveable(operationId) { mutableStateOf(false) },
    onError,
)
