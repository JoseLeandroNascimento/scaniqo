package com.joseleandro.scaniqo.ui.pdfTools.components

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.pdftools.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityPageSelectionState
import com.joseleandro.scaniqo.ui.pdfTools.common.UtilityPageSelection
import com.joseleandro.scaniqo.ui.pdfTools.common.UtilityPageSelectionMode
import androidx.compose.ui.tooling.preview.Preview
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme

@Composable
internal fun PdfUtilityPageSelectionControls(
    state: PdfUtilityPageSelectionState,
    pageCount: Int,
    enabled: Boolean,
    onChange: (PdfUtilityPageSelectionState) -> Unit,
    onGoToPage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = if (state.draftActive && state.mode == UtilityPageSelectionMode.INTERVALS) {
        runCatching { UtilityPageSelection.fromText(state.draft, pageCount).resolve(pageCount) }
            .getOrNull() ?: state.selection.resolve(pageCount)
    } else state.selection.resolve(pageCount)
    Column(modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val selectionActions: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onChange(state.select(UtilityPageSelection(), pageCount)) },
                    enabled = enabled && (selected.size != pageCount || state.draftActive)) {
                    Text(stringResource(R.string.utility_workspace_select_all))
                }
                TextButton(onClick = { onChange(state.select(UtilityPageSelection.none(), pageCount)) },
                    enabled = enabled && (selected.isNotEmpty() || state.draftActive)) {
                    Text(stringResource(R.string.utility_workspace_clear))
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth / LocalDensity.current.fontScale < 280.dp) {
                Column(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.utility_workspace_selection, selected.size, pageCount),
                        style = MaterialTheme.typography.titleSmall)
                    Box(Modifier.align(Alignment.End)) { selectionActions() }
                }
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.utility_workspace_selection, selected.size, pageCount),
                    Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                selectionActions()
            }
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            UtilityPageSelectionMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    modifier = Modifier.fillMaxHeight(),
                    selected = state.mode == mode,
                    onClick = { onChange(state.show(mode, pageCount)) },
                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                    enabled = enabled,
                ) {
                    Text(stringResource(if (mode == UtilityPageSelectionMode.THUMBNAILS)
                        R.string.pages_v2_thumbnails else R.string.pages_v2_intervals))
                }
            }
        }
        if (state.selection.customOrder) {
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.pages_v2_order,
                        selected.take(12).joinToString(" → ") { (it + 1).toString() } +
                            if (selected.size > 12) " …" else ""),
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr))
                    TextButton(onClick = {
                        onChange(state.select(state.selection.inDocumentOrder(pageCount), pageCount))
                    }, enabled = enabled) { Text(stringResource(R.string.pages_v2_document_order)) }
                }
            }
        }
        AnimatedVisibility(state.mode == UtilityPageSelectionMode.INTERVALS) {
            PdfPageRangeEditor(state, pageCount, enabled, onChange)
        }
        if (state.mode == UtilityPageSelectionMode.THUMBNAILS && pageCount > 12) {
            TextButton(onClick = onGoToPage, enabled = enabled) {
                Icon(painterResource(CoreResourcesR.drawable.ic_preview_expand), null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(CoreResourcesR.string.pages_v2_go_to_page))
            }
        }
        if (selected.isEmpty() && !state.draftActive) {
            Text(stringResource(R.string.utility_workspace_empty_selection),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        if ((state.draftActive || state.from.isNotBlank() || state.until.isNotBlank()) && state.mode == UtilityPageSelectionMode.THUMBNAILS) {
            Text(stringResource(R.string.pages_v2_pending_selection),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { onChange(state.cancel(pageCount)) }, enabled = enabled) {
                Text(stringResource(R.string.pages_v2_cancel_edit))
            }
        }
    }
}


@Preview(name = "Controles de seleção", widthDp = 390, locale = "pt-rBR")
@Composable
private fun PdfPageSelectionControlsPreview() {
    ScaniqoTheme {
        PdfUtilityPageSelectionControls(
            state = PdfUtilityPageSelectionState(
                selection = UtilityPageSelection.fromText("1, 3-5", 6),
            ),
            pageCount = 6,
            enabled = true,
            onChange = {},
            onGoToPage = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}
