package com.joseleandro.scaniqo.ui.documents.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.localization.bidiArgument
import com.joseleandro.scaniqo.core.utils.documentFileSize
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.feature.library.R
import com.joseleandro.scaniqo.ui.documentCommon.components.DocumentThumbnail
import com.joseleandro.scaniqo.ui.documents.event.DocumentFileAction
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import com.joseleandro.scaniqo.ui.theme.documentQuickToolColors
import kotlinx.coroutines.launch
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR

private object DocumentActionsDefaults {
    val dark: Boolean
        @Composable get() = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val containerColor: Color
        @Composable get() = if (dark) MaterialTheme.colorScheme.surfaceContainer
        else MaterialTheme.colorScheme.surface

    val dividerColor: Color
        @Composable get() = MaterialTheme.colorScheme.outlineVariant.copy(
            alpha = if (dark) 0.5f else 1f,
        )

    val border: BorderStroke?
        @Composable get() = if (dark) null
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentActionsSheet(
    document: DocumentModel,
    onDismiss: () -> Unit,
    onAction: (DocumentFileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var selectingAction by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("document_actions_sheet"),
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        DocumentActionsContent(
            document = document,
            onDismiss = onDismiss,
            onAction = { action ->
                if (!selectingAction) {
                    selectingAction = true
                    scope.launch {
                        sheetState.hide()
                        onDismiss()
                        onAction(action)
                    }
                }
            },
            enabled = !selectingAction,
        )
    }
}

@Composable
private fun DocumentActionsContent(
    document: DocumentModel,
    onDismiss: () -> Unit,
    onAction: (DocumentFileAction) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val largeText = LocalDensity.current.fontScale > 1.2f
    val shortcuts =
        listOf(DocumentFileAction.VIEW, DocumentFileAction.EDIT_SCAN, DocumentFileAction.EXPORT_PDF)
    Column(modifier = modifier.fillMaxWidth()) {
        DocumentActionsHeader(
            document = document,
            onDismiss = onDismiss,
            modifier = Modifier.padding(start = 20.dp, end = 8.dp, bottom = 16.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (largeText) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    shortcuts.forEach { action ->
                        DocumentActionShortcut(
                            action = action,
                            enabled = enabled,
                            onClick = { onAction(action) },
                            modifier = Modifier.fillMaxWidth(),
                            horizontal = true,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shortcuts.forEach { action ->
                        DocumentActionShortcut(
                            action = action,
                            enabled = enabled,
                            onClick = { onAction(action) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
            DocumentActionSection(title = stringResource(R.string.document_sheet_tools)) {
                listOf(
                    DocumentFileAction.MERGE, DocumentFileAction.SET_PASSWORD,
                    DocumentFileAction.COMPRESS_PDF, DocumentFileAction.FILL_AND_SIGN,
                ).chunked(if (largeText) 1 else 2).forEach { actions ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        actions.forEach { action ->
                            DocumentActionTool(
                                action = action,
                                enabled = enabled,
                                onClick = { onAction(action) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }
            DocumentActionSection(title = stringResource(R.string.document_sheet_save)) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = DocumentActionsDefaults.containerColor,
                    border = DocumentActionsDefaults.border,
                ) {
                    Column {
                        listOf(
                            DocumentFileAction.COPY_TO_DRIVE,
                            DocumentFileAction.SHARE,
                            DocumentFileAction.SAVE_AS_JPEG,
                            DocumentFileAction.PRINT,
                        ).forEachIndexed { index, action ->
                            if (index > 0) HorizontalDivider(
                                color = DocumentActionsDefaults.dividerColor,
                            )
                            DocumentActionRow(
                                action = action,
                                enabled = enabled,
                                onClick = { onAction(action) },
                            )
                        }
                    }
                }
            }
            DocumentActionSection(title = stringResource(R.string.document_sheet_organize)) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = DocumentActionsDefaults.containerColor,
                    border = DocumentActionsDefaults.border,
                ) {
                    Column {
                        DocumentActionRow(
                            action = DocumentFileAction.RENAME,
                            enabled = enabled,
                            onClick = { onAction(DocumentFileAction.RENAME) },
                        )
                        HorizontalDivider(
                            color = DocumentActionsDefaults.dividerColor,
                        )
                        DocumentActionRow(
                            action = DocumentFileAction.DELETE,
                            enabled = enabled,
                            onClick = { onAction(DocumentFileAction.DELETE) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentActionsHeader(
    document: DocumentModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier
                .width(44.dp)
                .aspectRatio(595f / 842f),
            shape = MaterialTheme.shapes.extraSmall,
            shadowElevation = 1.dp,
        ) {
            DocumentThumbnail(document = document, modifier = Modifier.fillMaxWidth())
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = document.name,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.ContentOrLtr),
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    R.string.document_sheet_details,
                    pluralStringResource(
                        CoreResourcesR.plurals.document_page_count,
                        document.pageCount,
                        document.pageCount
                    ),
                    bidiArgument(documentFileSize(document)),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(
                painter = painterResource(CoreResourcesR.drawable.ic_toast_close),
                contentDescription = stringResource(R.string.document_sheet_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DocumentActionSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            modifier = Modifier
                .padding(start = 4.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun DocumentActionShortcut(
    action: DocumentFileAction,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontal: Boolean = false,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = if (horizontal) 64.dp else 104.dp)
            .testTag("document_action_${action.name}"),
        shape = MaterialTheme.shapes.large,
        color = DocumentActionsDefaults.containerColor,
        border = DocumentActionsDefaults.border,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        if (horizontal) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painterResource(action.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(action.labelRes),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painterResource(action.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(action.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun DocumentActionTool(
    action: DocumentFileAction,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors =
        documentQuickToolColors(dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val pair = when (action) {
        DocumentFileAction.MERGE -> colors.mergePdf
        DocumentFileAction.SET_PASSWORD -> colors.allTools
        DocumentFileAction.FILL_AND_SIGN -> colors.signDocument
        else -> colors.importPdf
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 72.dp)
            .testTag("document_action_${action.name}"),
        shape = MaterialTheme.shapes.large,
        color = pair.container,
        contentColor = pair.onContainer,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painterResource(action.iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = stringResource(action.labelRes),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun DocumentActionRow(
    action: DocumentFileAction,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val destructive = action == DocumentFileAction.DELETE
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .testTag("document_action_${action.name}"),
        color = DocumentActionsDefaults.containerColor,
        contentColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(action.iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(stringResource(action.labelRes), style = MaterialTheme.typography.bodyMedium)
                if (destructive) Text(
                    text = stringResource(CoreResourcesR.string.document_delete),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val DocumentFileAction.labelRes: Int
    @StringRes get() = when (this) {
        DocumentFileAction.COPY_TO_DRIVE -> R.string.document_sheet_copy_to_drive
        DocumentFileAction.SHARE -> CoreResourcesR.string.document_share
        DocumentFileAction.EXPORT_PDF -> R.string.document_sheet_export_pdf
        DocumentFileAction.MERGE -> R.string.document_sheet_merge
        DocumentFileAction.SET_PASSWORD -> R.string.document_sheet_password
        DocumentFileAction.COMPRESS_PDF -> R.string.document_sheet_compress
        DocumentFileAction.FILL_AND_SIGN -> R.string.document_sheet_fill_sign
        DocumentFileAction.SAVE_AS_JPEG -> R.string.document_sheet_jpeg
        DocumentFileAction.EDIT_SCAN -> R.string.document_sheet_edit_scan
        DocumentFileAction.RENAME -> R.string.document_sheet_rename
        DocumentFileAction.PRINT -> R.string.document_sheet_print
        DocumentFileAction.VIEW -> R.string.document_sheet_view
        DocumentFileAction.DELETE -> R.string.document_sheet_delete
    }

private val DocumentFileAction.iconRes: Int
    @DrawableRes get() = when (this) {
        DocumentFileAction.COPY_TO_DRIVE -> CoreResourcesR.drawable.ic_cloud_backup
        DocumentFileAction.SHARE -> CoreResourcesR.drawable.ic_document_share
        DocumentFileAction.EXPORT_PDF -> CoreResourcesR.drawable.ic_document_download
        DocumentFileAction.MERGE -> CoreResourcesR.drawable.ic_document_merge
        DocumentFileAction.SET_PASSWORD -> CoreResourcesR.drawable.ic_tool_lock
        DocumentFileAction.COMPRESS_PDF -> CoreResourcesR.drawable.ic_symbol_compress
        DocumentFileAction.FILL_AND_SIGN -> CoreResourcesR.drawable.ic_symbol_draw
        DocumentFileAction.SAVE_AS_JPEG -> CoreResourcesR.drawable.ic_symbol_photo_library
        DocumentFileAction.EDIT_SCAN -> CoreResourcesR.drawable.ic_symbol_edit_document
        DocumentFileAction.RENAME -> CoreResourcesR.drawable.edit_24px
        DocumentFileAction.PRINT -> R.drawable.ic_document_print
        DocumentFileAction.VIEW -> CoreResourcesR.drawable.ic_visibility
        DocumentFileAction.DELETE -> CoreResourcesR.drawable.delete_24px
    }

@Preview(name = "Ações do arquivo", widthDp = 390, heightDp = 840, locale = "pt-rBR")
@Preview(
    name = "Ações no tema escuro",
    widthDp = 390,
    heightDp = 840,
    locale = "pt-rBR",
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Preview(
    name = "Ações com fonte ampliada",
    widthDp = 320,
    heightDp = 640,
    locale = "pt-rBR",
    fontScale = 1.5f
)
@Composable
private fun DocumentActionsContentPreview() {
    ScaniqoTheme {
        Surface {
            DocumentActionsContent(
                document = DocumentModel(
                    id = 1,
                    name = "Contrato de prestação de serviços",
                    pdfUri = "preview.pdf",
                    pageCount = 3,
                    createdAt = 1781431200000L,
                    sizeBytes = 248_000L,
                ),
                onDismiss = {},
                onAction = {},
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }
}
