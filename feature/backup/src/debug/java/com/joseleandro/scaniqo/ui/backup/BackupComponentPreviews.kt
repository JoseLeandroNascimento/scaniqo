package com.joseleandro.scaniqo.ui.backup

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.joseleandro.scaniqo.domain.model.BackupFrequency
import com.joseleandro.scaniqo.domain.model.BackupHistoryEntry
import com.joseleandro.scaniqo.domain.model.BackupSettings
import com.joseleandro.scaniqo.domain.model.DriveBackupEntry
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupPhase
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupUiState
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme

@Preview(name = "Progresso · enviando", widthDp = 390, locale = "pt-rBR")
@Composable
private fun BackupProgressPreview() {
    ScaniqoTheme {
        BackupProgressCard(
            state = DriveBackupUiState(phase = DriveBackupPhase.UPLOADING, progress = 0.45f),
            onCancel = {},
        )
    }
}

@Preview(name = "Progresso · cancelando", widthDp = 390, locale = "pt-rBR")
@Composable
private fun BackupCancellingPreview() {
    ScaniqoTheme {
        BackupProgressCard(
            state = DriveBackupUiState(phase = DriveBackupPhase.CANCELLING),
            onCancel = {},
        )
    }
}

@Preview(name = "Backup automático · em execução", widthDp = 390, locale = "pt-rBR")
@Composable
private fun BackupAutomaticProgressPreview() {
    ScaniqoTheme {
        BackupAutomaticProgressCard()
    }
}

@Preview(name = "Backup automático · preferências", widthDp = 390, locale = "pt-rBR")
@Composable
private fun BackupAutomaticSettingsPreview() {
    ScaniqoTheme {
        BackupAutomaticCard(
            settings = BackupSettings(automaticEnabled = true),
            enabled = true,
            canToggle = true,
            onAutomaticEnabledChange = {},
            onFrequency = {},
            onWifiOnlyChange = {},
            onChargingOnlyChange = {},
        )
    }
}

@Preview(name = "Backup automático · desabilitado", widthDp = 320, fontScale = 1.5f, locale = "pt-rBR")
@Composable
private fun BackupAutomaticSettingsDisabledPreview() {
    ScaniqoTheme {
        BackupAutomaticCard(
            settings = BackupSettings(automaticEnabled = true),
            enabled = false,
            canToggle = false,
            onAutomaticEnabledChange = {},
            onFrequency = {},
            onWifiOnlyChange = {},
            onChargingOnlyChange = {},
        )
    }
}

internal enum class BackupDialogPreview {
    ABOUT,
    BACKUP,
    RESTORE,
    DELETE,
    DISCONNECT,
    FREQUENCY,
}

internal class BackupDialogPreviewProvider : PreviewParameterProvider<BackupDialogPreview> {
    override val values = BackupDialogPreview.entries.asSequence()
}

@Preview(name = "Confirmações de backup", widthDp = 390, heightDp = 700, locale = "pt-rBR")
@Composable
private fun BackupDialogsPreview(
    @PreviewParameter(BackupDialogPreviewProvider::class) dialog: BackupDialogPreview,
) {
    ScaniqoTheme {
        when (dialog) {
            BackupDialogPreview.ABOUT -> BackupAboutDialog(onDismiss = {})
            BackupDialogPreview.BACKUP -> BackupConfirmationDialog(
                accountEmail = "owner@example.com",
                onConfirm = {},
                onDismiss = {},
            )
            BackupDialogPreview.RESTORE -> BackupRestoreDialog(
                backup = DriveBackupEntry(
                    id = "preview",
                    name = "Scaniqo-2026-10-17.zip",
                    modifiedTimeMillis = 1792230000000L,
                    sizeBytes = 12_340_000L,
                ),
                onConfirm = {},
                onDismiss = {},
            )
            BackupDialogPreview.DELETE -> BackupDeleteDialog(
                entry = BackupHistoryEntry(
                    id = "preview",
                    name = "Scaniqo-documentos-pessoais-2026-10-17.zip",
                    createdAtMillis = 1792230000000L,
                    sizeBytes = 12_340_000L,
                    documentCount = 12,
                ),
                confirmEnabled = true,
                onConfirm = {},
                onDismiss = {},
            )
            BackupDialogPreview.DISCONNECT -> BackupDisconnectDialog(
                onConfirm = {},
                onDismiss = {},
            )
            BackupDialogPreview.FREQUENCY -> BackupFrequencyDialog(
                selectedFrequency = BackupFrequency.WEEKLY,
                onSelect = {},
                onDismiss = {},
            )
        }
    }
}
