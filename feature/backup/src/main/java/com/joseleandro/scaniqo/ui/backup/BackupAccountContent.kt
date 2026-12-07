package com.joseleandro.scaniqo.ui.backup

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.backup.R
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.localization.bidiArgument
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupUiState

@Composable
internal fun BackupHeroCard(
    state: DriveBackupUiState,
    connected: Boolean,
    authorized: Boolean,
    enabled: Boolean,
    onConnect: () -> Unit,
    onBackup: () -> Unit,
    modifier: Modifier = Modifier,
    onRestore: () -> Unit = {},
) {
    val context = LocalContext.current
    val lastBackup = state.currentBackup?.modifiedTimeMillis ?: state.settings.lastBackupAt
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BackupCloudIllustration(isWorking = state.isBusy || state.automaticRunning)
            Text(
                stringResource(R.string.backup_hero_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                if (!connected) stringResource(R.string.backup_intro)
                else state.localDocumentCount?.let {
                    stringResource(
                        R.string.backup_summary,
                        it,
                        bidiArgument(Formatter.formatFileSize(context, state.localSizeBytes))
                    )
                } ?: stringResource(R.string.backup_local_loading),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = if (authorized) onBackup else onConnect,
                enabled = enabled && (!authorized || (state.localDocumentCount ?: 0) > 0),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .heightIn(min = 52.dp),
            ) {
                Text(
                    stringResource(
                        when {
                            !connected -> R.string.backup_connect
                            !authorized -> R.string.backup_reconnect
                            else -> R.string.backup_now
                        },
                    ),
                    textAlign = TextAlign.Center,
                )
            }
            if (authorized && state.currentBackup != null) {
                TextButton(
                    onClick = onRestore,
                    enabled = enabled && !state.isSavingSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        painterResource(CoreResourcesR.drawable.ic_symbol_restore_page),
                        null,
                        Modifier.size(20.dp)
                    )
                    Text(
                        stringResource(R.string.backup_restore_latest),
                        Modifier.padding(start = 8.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (connected && state.localDocumentCount == 0) {
                Text(
                    stringResource(R.string.backup_no_documents),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            } else if (connected && authorized) {
                Column(
                    Modifier.padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (lastBackup != null) {
                        Text(
                            stringResource(R.string.backup_last),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Text(
                        lastBackup?.let { backupDate(it) } ?: stringResource(
                            if (state.hasLoadedBackups) R.string.backup_never else R.string.backup_history_unloaded,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BackupAccountCard(
    email: String,
    needsAuthorization: Boolean,
    enabled: Boolean,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
            Icon(
                painterResource(CoreResourcesR.drawable.ic_cloud_backup), null,
                Modifier
                    .padding(12.dp)
                    .size(24.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.backup_provider),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (needsAuthorization) Text(
                stringResource(R.string.backup_authorization_required),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Box {
            IconButton(onClick = { showMenu = true }, enabled = enabled) {
                Icon(
                    painterResource(CoreResourcesR.drawable.more_vert_24px),
                    stringResource(R.string.backup_account_options)
                )
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.backup_disconnect)) },
                    enabled = enabled,
                    onClick = { showMenu = false; onDisconnect() },
                )
            }
        }
    }
}
