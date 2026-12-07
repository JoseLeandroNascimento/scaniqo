package com.joseleandro.scaniqo.ui.backup

import com.joseleandro.scaniqo.feature.backup.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.domain.model.BackupHistoryEntry
import com.joseleandro.scaniqo.domain.model.BackupSettings
import com.joseleandro.scaniqo.domain.model.DriveBackupEntry
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupProblem
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupUiState
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme

@Preview(name = "Backup · conectado", widthDp = 390, heightDp = 900, locale = "pt-rBR")
@Preview(
    name = "Backup · compacto",
    widthDp = 320,
    heightDp = 640,
    fontScale = 1.3f,
    locale = "pt-rBR"
)
@Preview(
    name = "Backup · escuro",
    widthDp = 390,
    heightDp = 900,
    locale = "pt-rBR",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun DriveBackupConnectedPreview() {
    ScaniqoTheme {
        DriveBackupScreen(
            DriveBackupUiState(
                accountEmail = "leandro@gmail.com",
                localDocumentCount = 12,
                localSizeBytes = 12_340_000,
                hasLoadedBackups = true,
                settings = BackupSettings(
                    automaticEnabled = true,
                    lastBackupAt = 1792230000000L,
                    lastBackupBytes = 12_340_000,
                    lastBackupDocumentCount = 12,
                ),
                currentBackup = DriveBackupEntry(
                    "preview-0",
                    "Scaniqo-2026-10-17.zip",
                    1792230000000L,
                    12_340_000
                ),
                history = previewBackupHistory(),
            ),
            {}, {}, {}, {}, {}, {},
        )
    }
}

@Preview(name = "Timeline · histórico", widthDp = 390, heightDp = 340, locale = "pt-rBR")
@Preview(
    name = "Timeline · compacto",
    widthDp = 320,
    heightDp = 420,
    fontScale = 1.3f,
    locale = "pt-rBR"
)
@Preview(
    name = "Timeline · escuro",
    widthDp = 390,
    heightDp = 340,
    locale = "pt-rBR",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun BackupTimelinePreview() {
    ScaniqoTheme {
        Surface {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    stringResource(R.string.backup_list_title),
                    style = MaterialTheme.typography.titleMedium
                )
                repeat(3) { index ->
                    BackupTimelineEntry(
                        entry = BackupHistoryEntry(
                            "preview-$index", "Scaniqo.zip",
                            1792230000000L - index * 86_400_000L, 12_340_000L - index * 1_200_000L,
                        ),
                        isCurrent = index == 0,
                        isFirst = index == 0,
                        isLast = index == 2,
                        enabled = true,
                        onDelete = {},
                    )
                }
            }
        }
    }
}

private fun previewBackupHistory(): List<BackupHistoryEntry> = List(8) { index ->
    BackupHistoryEntry(
        id = "preview-$index",
        name = "Scaniqo.zip",
        createdAtMillis = 1792230000000L - index * 86_400_000L,
        sizeBytes = 12_340_000L - index * 1_200_000L,
        documentCount = 12 - index,
    )
}

@Preview(name = "Histórico completo", widthDp = 390, heightDp = 800, locale = "pt-rBR")
@Preview(
    name = "Histórico · fonte grande",
    widthDp = 320,
    heightDp = 640,
    fontScale = 1.5f,
    locale = "pt-rBR"
)
@Composable
private fun BackupHistoryPreview() {
    ScaniqoTheme {
        Surface {
            BackupHistoryContent(
                history = previewBackupHistory(),
                currentId = "preview-0",
                enabled = true,
                onDelete = {},
                onClose = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Preview(name = "Histórico vazio · claro", widthDp = 390, heightDp = 320, locale = "pt-rBR")
@Preview(
    name = "Histórico vazio · escuro",
    widthDp = 390,
    heightDp = 320,
    locale = "pt-rBR",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Preview(
    name = "Histórico vazio · fonte grande",
    widthDp = 320,
    heightDp = 400,
    fontScale = 1.5f,
    locale = "pt-rBR"
)
@Composable
private fun BackupHistoryEmptyPreview() {
    ScaniqoTheme {
        Surface {
            Box(Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                BackupHistoryEmptyState()
            }
        }
    }
}

@Preview(name = "Histórico completo · vazio", widthDp = 390, heightDp = 700, locale = "pt-rBR")
@Composable
private fun BackupHistoryEmptySheetPreview() {
    ScaniqoTheme {
        Surface {
            BackupHistoryContent(
                history = emptyList(),
                currentId = null,
                enabled = true,
                onDelete = {},
                onClose = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Preview(name = "Backup · conectar", widthDp = 390, heightDp = 700, locale = "pt-rBR")
@Composable
private fun DriveBackupDisconnectedPreview() {
    ScaniqoTheme {
        DriveBackupScreen(
            DriveBackupUiState(localDocumentCount = 12),
            {},
            {},
            {},
            {},
            {},
            {})
    }
}

@Preview(name = "Backup · autorização cancelada", widthDp = 390, heightDp = 850, locale = "pt-rBR")
@Preview(
    name = "Autorização cancelada · fonte grande",
    widthDp = 320,
    heightDp = 900,
    fontScale = 1.3f,
    locale = "pt-rBR"
)
@Composable
private fun DriveBackupAuthorizationCanceledPreview() {
    ScaniqoTheme {
        DriveBackupScreen(
            DriveBackupUiState(
                localDocumentCount = 12,
                problem = DriveBackupProblem.AUTHORIZATION_CANCELED
            ),
            {}, {}, {}, {}, {}, {},
        )
    }
}

@Preview(name = "Backup · erro", widthDp = 390, heightDp = 850, locale = "pt-rBR")
@Composable
private fun DriveBackupErrorPreview() {
    ScaniqoTheme {
        DriveBackupScreen(
            DriveBackupUiState(localDocumentCount = 12, problem = DriveBackupProblem.API_DISABLED),
            {}, {}, {}, {}, {}, {},
        )
    }
}
