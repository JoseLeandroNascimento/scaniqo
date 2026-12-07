package com.joseleandro.scaniqo.ui.pdfTools.components

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.pdftools.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.joseleandro.scaniqo.ui.components.ScaniqoFieldDefaults
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.localization.localizedRuntimeMessage
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityPageSelectionState
import com.joseleandro.scaniqo.ui.pdfTools.common.UtilityPageSelection
import com.joseleandro.scaniqo.ui.pdfTools.common.UtilityPageSelectionMode
import com.joseleandro.scaniqo.ui.pdfTools.common.utilityPageRanges
import com.joseleandro.scaniqo.ui.pdfTools.common.utilityPageRangeText
import androidx.compose.ui.tooling.preview.Preview
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme

@Composable
internal fun PdfPageRangeEditor(
    state: PdfUtilityPageSelectionState,
    pageCount: Int,
    enabled: Boolean,
    onChange: (PdfUtilityPageSelectionState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val parsed = runCatching { UtilityPageSelection.fromText(state.draft, pageCount) }
    val indices = parsed.getOrNull()?.resolve(pageCount).orEmpty()
    val ranges = utilityPageRanges(indices)
    val from = state.from.map { Character.digit(it, 10) }.joinToString("").toIntOrNull()
    val until = state.until.map { Character.digit(it, 10) }.joinToString("").toIntOrNull()
    val rangeError = when {
        state.from.isBlank() || state.until.isBlank() -> stringResource(R.string.pages_v2_range_incomplete)
        from == null || until == null || from !in 1..pageCount || until !in 1..pageCount ->
            stringResource(CoreResourcesR.string.pages_v2_range_bounds, pageCount)
        from > until -> stringResource(R.string.pages_v2_range_reversed)
        else -> null
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.pages_v2_intervals), Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { onChange(state.showAdvanced(!state.advanced)) }, enabled = enabled) {
                Text(stringResource(if (state.advanced) R.string.pages_v2_add_range else R.string.pages_v2_edit_list))
            }
        }
        if (state.advanced) {
            OutlinedTextField(
                shape = ScaniqoFieldDefaults.shape,
                value = state.draft, onValueChange = { onChange(state.edit(it)) },
                modifier = Modifier.fillMaxWidth(), enabled = enabled,
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                label = { Text(stringResource(CoreResourcesR.string.utility_pages)) },
                supportingText = {
                    Text(if (state.draftActive && parsed.isFailure)
                        localizedRuntimeMessage(parsed.exceptionOrNull()?.message.orEmpty())
                    else stringResource(R.string.pages_v2_list_hint))
                },
                isError = state.draftActive && parsed.isFailure,
                minLines = 1, maxLines = 3,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    shape = ScaniqoFieldDefaults.shape,
                    value = state.from,
                    onValueChange = { value ->
                        if (value.length <= pageCount.toString().length && value.all { Character.digit(it, 10) >= 0 })
                            onChange(state.copy(from = value, attemptedRange = false))
                    },
                    modifier = Modifier.weight(1f), enabled = enabled, singleLine = true,
                    label = { Text(stringResource(R.string.pages_v2_from)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                    isError = state.attemptedRange && rangeError != null,
                )
                OutlinedTextField(
                    shape = ScaniqoFieldDefaults.shape,
                    value = state.until,
                    onValueChange = { value ->
                        if (value.length <= pageCount.toString().length && value.all { Character.digit(it, 10) >= 0 })
                            onChange(state.copy(until = value, attemptedRange = false))
                    },
                    modifier = Modifier.weight(1f), enabled = enabled, singleLine = true,
                    label = { Text(stringResource(R.string.pages_v2_until)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                    isError = state.attemptedRange && rangeError != null,
                )
            }
            if (state.attemptedRange && rangeError != null) {
                Text(rangeError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(
                onClick = {
                    if (rangeError == null) {
                        runCatching { state.addRange(pageCount) }.onSuccess(onChange)
                    } else onChange(state.copy(attemptedRange = true))
                },
                enabled = enabled && (state.draft.isBlank() || parsed.isSuccess),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(if (state.editingRange == null) R.string.pages_v2_add_range else R.string.pages_v2_update_range))
            }
            if (state.draft.isNotBlank() && parsed.isFailure) {
                Text(localizedRuntimeMessage(parsed.exceptionOrNull()?.message.orEmpty()),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (ranges.isNotEmpty()) FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ranges.forEachIndexed { index, range ->
                val label = utilityPageRangeText(range)
                val editLabel = stringResource(R.string.pages_v2_edit_range, label)
                Surface(shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                onChange(state.copy(from = (range.first() + 1).toString(),
                                    until = (range.last() + 1).toString(), editingRange = index,
                                    advanced = false, attemptedRange = false))
                            },
                            enabled = enabled, modifier = Modifier.semantics { contentDescription = editLabel },
                        ) { Text(label, style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr)) }
                        IconButton(onClick = { onChange(state.removeRange(index, pageCount)) }, enabled = enabled) {
                            Icon(painterResource(CoreResourcesR.drawable.ic_toast_close),
                                stringResource(R.string.pages_v2_remove_range, label), Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        if (state.draftActive || state.from.isNotBlank() || state.until.isNotBlank()) {
            if (parsed.getOrNull()?.customOrder == true) {
                Text(stringResource(R.string.pages_v2_order,
                    indices.take(12).joinToString(" → ") { (it + 1).toString() } + if (indices.size > 12) " …" else ""),
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr))
            }

        }
    }
}

@Preview(name = "Editor de intervalos", widthDp = 390, locale = "pt-rBR")
@Composable
private fun PdfPageRangeEditorPreview() {
    ScaniqoTheme {
        PdfPageRangeEditor(
            state = PdfUtilityPageSelectionState(
                mode = UtilityPageSelectionMode.INTERVALS,
                draft = "2-4, 6",
                draftActive = true,
            ),
            pageCount = 6,
            enabled = true,
            onChange = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}
