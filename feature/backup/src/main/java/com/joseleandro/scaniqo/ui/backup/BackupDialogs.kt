package com.joseleandro.scaniqo.ui.backup

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.backup.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.localization.bidiArgument
import com.joseleandro.scaniqo.domain.model.BackupFrequency
import com.joseleandro.scaniqo.domain.model.BackupHistoryEntry
import com.joseleandro.scaniqo.domain.model.DriveBackupEntry
import com.joseleandro.scaniqo.ui.components.DialogActions

@Composable
internal fun BackupAboutDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(CoreResourcesR.drawable.ic_cloud_backup), null) },
        title = { Text(stringResource(R.string.backup_about)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(stringResource(R.string.backup_scope_note))
                Text(stringResource(R.string.backup_visibility))
                Text(stringResource(R.string.backup_schedule_note))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.backup_close)) }
        },
    )
}

@Composable
internal fun BackupConfirmationDialog(
    accountEmail: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_confirm_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(
                        R.string.backup_confirm_body,
                        bidiArgument(accountEmail)
                    )
                )
                Text(stringResource(R.string.backup_scope_note))
            }
        },
        confirmButton = {
            DialogActions(
                confirmText = stringResource(R.string.backup_confirm),
                onConfirm = onConfirm,
                dismissText = stringResource(R.string.backup_cancel),
                onDismiss = onDismiss,
            )
        },
    )
}

@Composable
internal fun BackupRestoreDialog(
    backup: DriveBackupEntry,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_restore_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(backup.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    backupDate(backup.modifiedTimeMillis),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(stringResource(R.string.backup_restore_body))
            }
        },
        confirmButton = {
            DialogActions(
                confirmText = stringResource(R.string.backup_restore),
                onConfirm = onConfirm,
                dismissText = stringResource(R.string.backup_cancel),
                onDismiss = onDismiss,
            )
        },
    )
}

@Composable
internal fun BackupDeleteDialog(
    entry: BackupHistoryEntry,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painterResource(CoreResourcesR.drawable.delete_24px),
                null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text(stringResource(R.string.backup_delete_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    backupDate(entry.createdAtMillis),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(entry.name, style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.backup_delete_body))
            }
        },
        confirmButton = {
            DialogActions(
                confirmText = stringResource(R.string.backup_delete),
                onConfirm = onConfirm,
                dismissText = stringResource(R.string.backup_cancel),
                onDismiss = onDismiss,
                confirmEnabled = confirmEnabled,
                destructive = true,
            )
        },
    )
}

@Composable
internal fun BackupDisconnectDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_disconnect_title)) },
        text = { Text(stringResource(R.string.backup_disconnect_body)) },
        confirmButton = {
            DialogActions(
                confirmText = stringResource(R.string.backup_disconnect),
                onConfirm = onConfirm,
                dismissText = stringResource(R.string.backup_cancel),
                onDismiss = onDismiss,
            )
        },
    )
}

@Composable
internal fun BackupFrequencyDialog(
    selectedFrequency: BackupFrequency,
    onSelect: (BackupFrequency) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_frequency)) },
        text = {
            Column(Modifier.selectableGroup()) {
                BackupFrequency.entries.forEach { frequency ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(
                                selected = selectedFrequency == frequency,
                                role = Role.RadioButton,
                                onClick = { onSelect(frequency) },
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(
                            selected = selectedFrequency == frequency,
                            onClick = null
                        )
                        Text(
                            stringResource(frequency.label()),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.backup_cancel)) }
        },
    )
}
