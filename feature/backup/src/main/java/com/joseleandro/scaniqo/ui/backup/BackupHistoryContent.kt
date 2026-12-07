package com.joseleandro.scaniqo.ui.backup

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.backup.R
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.localization.bidiArgument
import com.joseleandro.scaniqo.domain.model.BackupHistoryEntry
import com.joseleandro.scaniqo.ui.components.EmptyStateIllustration
import com.joseleandro.scaniqo.ui.components.ScaniqoEmptyState

@Composable
internal fun BackupHistoryEmptyState(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("backup_history_empty"),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        ScaniqoEmptyState(
            title = stringResource(R.string.backup_empty),
            description = stringResource(R.string.backup_empty_hint),
            illustration = EmptyStateIllustration.BACKUP,
            modifier = Modifier.semantics(mergeDescendants = true) {},
        )
    }
}

@Composable
internal fun BackupHistoryContent(
    history: List<BackupHistoryEntry>,
    currentId: String?,
    enabled: Boolean,
    onDelete: (BackupHistoryEntry) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.backup_history_title),
                Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(onClick = onClose) {
                Icon(
                    painterResource(CoreResourcesR.drawable.ic_toast_close),
                    stringResource(R.string.backup_history_close)
                )
            }
        }
        Text(
            stringResource(R.string.backup_history_note),
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("backup_history"),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (history.isEmpty()) item(key = "empty") {
                BackupHistoryEmptyState(Modifier.animateItem())
            }
            itemsIndexed(history, key = { _, entry -> entry.id }) { index, entry ->
                BackupTimelineEntry(
                    entry = entry,
                    isCurrent = entry.id == currentId,
                    isFirst = index == 0,
                    isLast = index == history.lastIndex,
                    enabled = enabled,
                    onDelete = { onDelete(entry) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
internal fun BackupTimelineEntry(
    entry: BackupHistoryEntry,
    isCurrent: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    enabled: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val date = backupDate(entry.createdAtMillis)
    val colors = MaterialTheme.colorScheme
    var showMenu by remember(entry.id) { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val x =
                    if (layoutDirection == LayoutDirection.Ltr) 16.dp.toPx() else size.width - 16.dp.toPx()
                val markerY = 24.dp.toPx()
                drawLine(
                    color = colors.outlineVariant,
                    start = Offset(x, if (isFirst) markerY else 0f),
                    end = Offset(x, if (isLast) markerY else size.height + 16.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx())),
                )
            }
            .heightIn(min = 64.dp)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = CircleShape,
            color = if (isCurrent) colors.secondaryContainer else colors.surfaceContainerHigh,
            contentColor = if (isCurrent) colors.onSecondaryContainer else colors.onSurfaceVariant,
        ) {
            Icon(
                painterResource(if (isCurrent) CoreResourcesR.drawable.ic_symbol_cloud_done else CoreResourcesR.drawable.ic_symbol_history),
                null, Modifier
                    .padding(8.dp)
                    .size(16.dp),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .padding(vertical = 2.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isCurrent) Text(
                stringResource(R.string.backup_latest),
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
            )
            Text(date, style = MaterialTheme.typography.titleSmall)
            Text(
                entry.documentCount?.let { count ->
                    stringResource(
                        R.string.backup_summary,
                        count,
                        bidiArgument(Formatter.formatFileSize(context, entry.sizeBytes))
                    )
                } ?: Formatter.formatFileSize(context, entry.sizeBytes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Box {
            IconButton(onClick = { showMenu = true }, enabled = enabled) {
                Icon(
                    painterResource(CoreResourcesR.drawable.more_vert_24px),
                    stringResource(R.string.backup_entry_options, bidiArgument(date)),
                )
            }
            DropdownMenu(expanded = showMenu && enabled, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.backup_delete), color = colors.error) },
                    leadingIcon = {
                        Icon(
                            painterResource(CoreResourcesR.drawable.delete_24px),
                            null,
                            tint = colors.error
                        )
                    },
                    onClick = { showMenu = false; onDelete() },
                )
            }
        }
    }
}
