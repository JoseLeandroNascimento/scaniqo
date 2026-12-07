package com.joseleandro.scaniqo.ui.pdfTools.components

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.pdftools.R
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.ui.documentCommon.components.DocumentPageThumbnail
import com.joseleandro.scaniqo.ui.documentCommon.components.DocumentPdfPage
import com.joseleandro.scaniqo.ui.documentCommon.components.DocumentPreviewZoom
import androidx.compose.ui.tooling.preview.Preview
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme

@Composable
internal fun PdfPageSelectionTile(
    document: DocumentModel,
    index: Int,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.utility_workspace_page, index + 1)
    var inspecting by rememberSaveable(document.id, index) { mutableStateOf(false) }
    var pageAspectRatio by rememberSaveable(document.pdfUri, index) { mutableStateOf(595f / 842f) }
    val selectionColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "pageSelection",
    )
    Surface(
        modifier = modifier.semantics { contentDescription = description }
            .selectable(selected, enabled = enabled, role = Role.Checkbox, onClick = onToggle),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        color = selectionColor,
    ) {
        Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().aspectRatio(pageAspectRatio).clip(MaterialTheme.shapes.small)
                .background(Color.White), contentAlignment = Alignment.Center) {
                if (!document.isProtected) DocumentPageThumbnail(document.pdfUri, index, Modifier.fillMaxSize(),
                    onImageBitmapChanged = { bitmap ->
                        if (bitmap != null && bitmap.height > 0) pageAspectRatio = bitmap.width.toFloat() / bitmap.height
                    })
                else Icon(painterResource(CoreResourcesR.drawable.ic_document_lock), null, tint = MaterialTheme.colorScheme.primary)
                androidx.compose.animation.AnimatedVisibility(
                    visible = selected, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                    enter = fadeIn() + scaleIn(initialScale = .8f),
                    exit = fadeOut() + scaleOut(targetScale = .8f),
                ) {
                    Surface(shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                        Icon(painterResource(CoreResourcesR.drawable.ic_check_24), null, Modifier.size(20.dp).padding(2.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text((index + 1).toString(), Modifier.weight(1f).padding(start = 6.dp),
                    style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr))
                if (!document.isProtected) IconButton(onClick = { inspecting = true }, enabled = enabled) {
                    Icon(painterResource(CoreResourcesR.drawable.ic_preview_expand),
                        stringResource(R.string.utility_workspace_inspect_page, index + 1), Modifier.size(20.dp))
                }
            }
        }
    }
    if (inspecting && !document.isProtected) Dialog(
        onDismissRequest = { inspecting = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(description, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { inspecting = false }) {
                        Icon(painterResource(CoreResourcesR.drawable.ic_toast_close), stringResource(CoreResourcesR.string.preview_zoom_close))
                    }
                }
                DocumentPreviewZoom(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentKey = "${document.id}:$index",
                    singleFingerPan = true,
                    allowFullscreen = false,
                    contentAspectRatio = pageAspectRatio,
                ) {
                    DocumentPdfPage(document.pdfUri, index, Modifier.fillMaxSize())
                }
                Button(onClick = { onToggle(); inspecting = false }, enabled = enabled,
                    modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp)) {
                    Text(stringResource(if (selected) R.string.utility_workspace_deselect_page
                        else R.string.utility_workspace_select_page))
                }
            }
        }
    }
}


@Preview(name = "Página selecionada", widthDp = 120, locale = "pt-rBR")
@Composable
private fun PdfPageSelectionTilePreview() {
    ScaniqoTheme {
        PdfPageSelectionTile(
            document = DocumentModel(1, "Contrato de prestação de serviços", "preview", 6, 0, 1_250_000),
            index = 0,
            selected = true,
            enabled = true,
            onToggle = {},
            modifier = Modifier.padding(8.dp),
        )
    }
}
