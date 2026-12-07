package com.joseleandro.scaniqo.ui.pdfTools.pdfToImages.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.feature.pdftools.R
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import androidx.compose.foundation.layout.padding

@Composable
internal fun PdfImageFormatSelection(
    format: PdfImageFormat,
    enabled: Boolean,
    onFormat: (PdfImageFormat) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.utility_workspace_format), style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            PdfImageFormat.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = format == option,
                    onClick = { onFormat(option) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, PdfImageFormat.entries.size),
                ) {
                    Text(if (option == PdfImageFormat.JPEG) "JPG" else "PNG")
                }
            }
        }
        Text(
            stringResource(R.string.utility_workspace_zip_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}


@Preview(name = "Formato das imagens", widthDp = 390, locale = "pt-rBR")
@Composable
private fun PdfImageFormatSelectionPreview() {
    ScaniqoTheme {
        PdfImageFormatSelection(
            format = PdfImageFormat.JPEG,
            enabled = true,
            onFormat = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}
