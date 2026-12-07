package com.joseleandro.scaniqo.ui.pdfTools.compressPdf.components

import com.joseleandro.scaniqo.feature.pdftools.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.domain.model.PdfCompressionLevel
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme

@Composable
internal fun CompressionLevelSelection(
    compression: PdfCompressionLevel,
    enabled: Boolean,
    onCompression: (PdfCompressionLevel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.compression_level), style = MaterialTheme.typography.titleSmall)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth / LocalDensity.current.fontScale < 320.dp) {
                Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PdfCompressionLevel.entries.forEach { level ->
                        CompressionLevelChoice(level, compression == level, enabled,
                            { onCompression(level) }, Modifier.fillMaxWidth())
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PdfCompressionLevel.entries.forEach { level ->
                        CompressionLevelChoice(level, compression == level, enabled,
                            { onCompression(level) }, Modifier.weight(1f))
                    }
                }
            }
        }
        if (compression == PdfCompressionLevel.STRONG) {
            Text(
                stringResource(R.string.strong_compression_reward_quality_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CompressionLevelChoice(
    level: PdfCompressionLevel,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val balanced = level == PdfCompressionLevel.BALANCED
    Surface(
        modifier = modifier.selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RadioButton(selected, onClick = null, enabled = enabled, modifier = Modifier.size(24.dp))
            Text(stringResource(if (balanced) R.string.compression_balanced else R.string.compression_strong),
                style = MaterialTheme.typography.titleSmall)
            Text(stringResource(if (balanced) R.string.compression_balanced_detail else R.string.compression_strong_detail),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}


@Preview(name = "Níveis de compressão", widthDp = 390, locale = "pt-rBR")
@Composable
private fun CompressionLevelsPreview() {
    ScaniqoTheme {
        CompressionLevelSelection(
            compression = PdfCompressionLevel.BALANCED,
            enabled = true,
            onCompression = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}
