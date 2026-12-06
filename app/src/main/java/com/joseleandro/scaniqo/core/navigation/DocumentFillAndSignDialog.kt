package com.joseleandro.scaniqo.core.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.library.R as LibraryR

@Composable
internal fun DocumentFillAndSignDialog(
    onFill: () -> Unit,
    onSign: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(LibraryR.string.document_sheet_fill_sign)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onFill, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(CoreResourcesR.string.tools_hub_fill))
                }
                OutlinedButton(onClick = onSign, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(CoreResourcesR.string.quick_tools_sign))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreResourcesR.string.document_cancel))
            }
        },
    )
}

@Preview(name = "Preencher e assinar", locale = "pt-rBR")
@Composable
private fun DocumentFillAndSignDialogPreview() {
    ScaniqoTheme {
        DocumentFillAndSignDialog(onFill = {}, onSign = {}, onDismiss = {})
    }
}
