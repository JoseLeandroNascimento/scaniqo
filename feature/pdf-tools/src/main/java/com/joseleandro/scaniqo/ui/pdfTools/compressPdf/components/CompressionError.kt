package com.joseleandro.scaniqo.ui.pdfTools.compressPdf.components

import com.joseleandro.scaniqo.feature.pdftools.R
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme

@Composable
internal fun CompressionError(message: String, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer) {
        Text(message, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer)
    }
}


@Preview(name = "Erro de compressão", widthDp = 390, locale = "pt-rBR")
@Composable
private fun CompressionErrorPreview() {
    ScaniqoTheme {
        CompressionError(
            message = stringResource(R.string.utility_library_error),
            modifier = Modifier.padding(20.dp),
        )
    }
}
