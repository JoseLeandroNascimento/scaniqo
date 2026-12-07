package com.joseleandro.scaniqo.ui.pdfTools.components

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.pdftools.R
import androidx.compose.runtime.rememberCoroutineScope
import com.joseleandro.scaniqo.ui.documentCommon.components.DocumentPageJumpDialog
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.joseleandro.scaniqo.ui.components.ScaniqoFieldDefaults
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.joseleandro.scaniqo.core.localization.localizedRuntimeMessage
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.ui.ads.ToolAdActionContent
import com.joseleandro.scaniqo.ui.ads.ToolAdRewardHint
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.domain.model.PdfPageSelection
import com.joseleandro.scaniqo.ui.documentCommon.components.PdfSourceSelection
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityUiState
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityPageSelectionState
import com.joseleandro.scaniqo.ui.pdfTools.common.UtilityPageSelection
import com.joseleandro.scaniqo.ui.pdfTools.common.UtilityPageSelectionMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfPageSelectionScreen(
    title: String,
    actionLabel: String,
    videoActionLabel: String,
    selectedPagesActionLabel: @Composable (Int) -> String,
    state: PdfUtilityUiState,
    document: DocumentModel?,
    pageSelection: PdfUtilityPageSelectionState,
    password: String,
    externalPicker: Boolean,
    onBack: () -> Unit,
    onChooseDocument: () -> Unit,
    onPageSelection: (PdfUtilityPageSelectionState) -> Unit,
    onPassword: (String) -> Unit,
    onAction: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    showsVideo: Boolean = false,
    actionInProgress: Boolean = false,
    options: @Composable (enabled: Boolean) -> Unit = {},
) {
    val awaitingSave = state.awaitingSaveOperationId != null
    val enabled = !state.busy && !externalPicker && !awaitingSave && !actionInProgress
    val pageCount = document?.pageCount ?: 0
    val validPageCount = pageCount in 1..100
    val selection = remember(pageSelection.selection, pageCount) {
        if (validPageCount) pageSelection.selection.resolve(pageCount) else emptyList()
    }
    val hasSelectionDraft = pageSelection.draftActive || pageSelection.from.isNotBlank() || pageSelection.until.isNotBlank()
    val ready = enabled && document != null && validPageCount &&
        (!document.isProtected || password.isNotEmpty()) && selection.isNotEmpty() && !hasSelectionDraft
    val canConfirmSelection = enabled && validPageCount && hasSelectionDraft &&
        pageSelection.from.isBlank() && pageSelection.until.isBlank() &&
        runCatching { UtilityPageSelection.fromText(pageSelection.draft, pageCount) }.isSuccess
    val pageGridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var jumpToPage by rememberSaveable(document?.id) { mutableStateOf(false) }
    Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = enabled) {
                        Icon(painterResource(CoreResourcesR.drawable.arrow_back_24px), stringResource(R.string.utility_back))
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding()
                        .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 840.dp).fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(onClick = {
                        if (hasSelectionDraft) onPageSelection(pageSelection.confirm(pageCount)) else onAction()
                    }, enabled = if (hasSelectionDraft) canConfirmSelection else ready,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        ToolAdActionContent(
                            isVideo = showsVideo && !hasSelectionDraft,
                            label = when {
                                awaitingSave -> stringResource(R.string.utility_output_finish_in_sheet)
                                state.busy || actionInProgress -> stringResource(R.string.utility_workspace_busy)
                                hasSelectionDraft -> stringResource(R.string.pages_v2_confirm_selection)
                                showsVideo -> videoActionLabel
                                selection.isEmpty() -> actionLabel
                                else -> selectedPagesActionLabel(selection.size)
                            },
                        )
                    }
                    if (showsVideo && !hasSelectionDraft) ToolAdRewardHint(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    if (hasSelectionDraft) TextButton(
                        onClick = { onPageSelection(pageSelection.cancel(pageCount)) },
                        enabled = enabled, modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) { Text(stringResource(R.string.pages_v2_cancel_edit)) }
                }
            }
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(88.dp),
            state = pageGridState,
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 840.dp).fillMaxWidth(),
            contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "controls", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (state.busy || state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (state.loadError) {
                        WorkspaceNotice(stringResource(R.string.utility_library_error), error = true)
                        TextButton(onClick = onRetry, enabled = enabled) { Text(stringResource(CoreResourcesR.string.documents_retry)) }
                    }
                    state.error?.let { WorkspaceNotice(localizedRuntimeMessage(it), error = true) }
                    state.message?.let { WorkspaceNotice(localizedRuntimeMessage(it)) }
                    if (awaitingSave) WorkspaceNotice(stringResource(R.string.utility_output_ready_to_save))
                    WorkspaceSource(document, enabled, onChooseDocument)
                    if (document != null) {
                        options(enabled)
                        if (document.isProtected) {
                            OutlinedTextField(
                                shape = ScaniqoFieldDefaults.shape,
                                value = password, onValueChange = onPassword, modifier = Modifier.fillMaxWidth(),
                                singleLine = true, enabled = enabled, label = { Text(stringResource(R.string.utility_password)) },
                                leadingIcon = { Icon(painterResource(CoreResourcesR.drawable.ic_document_lock), null) },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            )
                            Text(stringResource(R.string.utility_workspace_locked_pages),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (validPageCount) {
                            PdfUtilityPageSelectionControls(
                                state = pageSelection, pageCount = pageCount, enabled = enabled,
                                onChange = onPageSelection, onGoToPage = { jumpToPage = true },
                            )
                        } else {
                            WorkspaceNotice(localizedRuntimeMessage(
                                runCatching { PdfPageSelection.parse("", pageCount) }.exceptionOrNull()?.message.orEmpty()),
                                error = true)
                        }
                    }
                }
            }
            if (document != null && validPageCount && pageSelection.mode == UtilityPageSelectionMode.THUMBNAILS) {
                items(count = pageCount, key = { "${document.id}:$it" }) { index ->
                    PdfPageSelectionTile(
                        document = document,
                        index = index,
                        selected = index in selection,
                        enabled = enabled && !hasSelectionDraft,
                        onToggle = {
                            onPageSelection(pageSelection.select(pageSelection.selection.toggle(index, pageCount), pageCount))
                        },
                    )
                }
            }
        }
    }
    if (jumpToPage && validPageCount) DocumentPageJumpDialog(
        pageCount = pageCount, onDismiss = { jumpToPage = false },
        onPage = { index -> scope.launch { pageGridState.animateScrollToItem(index + 1) } },
    )
}

@Composable
private fun WorkspaceSource(
    document: DocumentModel?,
    enabled: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PdfSourceSelection(
        document = document,
        emptyTitle = stringResource(R.string.utility_select_pdf),
        emptyHint = stringResource(R.string.utility_workspace_choose_hint),
        changeLabel = stringResource(R.string.utility_change_pdf),
        onChoose = onChoose,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
private fun WorkspaceNotice(message: String, error: Boolean = false) {
    Surface(shape = MaterialTheme.shapes.medium,
        color = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer) {
        Text(message, Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.bodyMedium,
            color = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

