package com.joseleandro.scaniqo.ui.backup

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.backup.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.joseleandro.scaniqo.core.localization.localizedDateTime
import com.joseleandro.scaniqo.domain.model.BackupAutomaticProblem
import com.joseleandro.scaniqo.domain.model.BackupFrequency
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupPhase
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupProblem

@Composable
internal fun backupDate(timestamp: Long): String {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(timestamp, configuration) { context.localizedDateTime(timestamp) }
}

internal fun BackupFrequency.label(): Int = when (this) {
    BackupFrequency.DAILY -> R.string.backup_frequency_daily
    BackupFrequency.WEEKLY -> R.string.backup_frequency_weekly
}

internal fun BackupAutomaticProblem.label(): Int = when (this) {
    BackupAutomaticProblem.NETWORK -> R.string.backup_error_network
    BackupAutomaticProblem.QUOTA -> R.string.backup_error_quota
    BackupAutomaticProblem.LOCAL_STORAGE -> R.string.backup_error_local
    BackupAutomaticProblem.CONFIGURATION -> R.string.backup_error_configuration
    BackupAutomaticProblem.REMOTE -> R.string.backup_error_remote
}

internal fun DriveBackupPhase.label(): Int = when (this) {
    DriveBackupPhase.AUTHORIZING -> R.string.backup_authorizing
    DriveBackupPhase.CONNECTING -> R.string.backup_connecting
    DriveBackupPhase.PREPARING -> R.string.backup_preparing
    DriveBackupPhase.UPLOADING -> R.string.backup_uploading
    DriveBackupPhase.DOWNLOADING -> R.string.backup_downloading
    DriveBackupPhase.RESTORING -> R.string.backup_restoring
    DriveBackupPhase.DELETING -> R.string.backup_deleting
    DriveBackupPhase.DISCONNECTING -> R.string.backup_disconnecting
    DriveBackupPhase.CANCELLING -> R.string.backup_cancelling
    DriveBackupPhase.IDLE -> CoreResourcesR.string.backup_title
}

internal fun DriveBackupProblem.messageResource(): Int = when (this) {
    DriveBackupProblem.AUTHORIZATION -> R.string.backup_error_auth
    DriveBackupProblem.AUTHORIZATION_CANCELED -> R.string.backup_error_auth_canceled
    DriveBackupProblem.CONFIGURATION -> R.string.backup_error_configuration
    DriveBackupProblem.API_DISABLED -> R.string.backup_error_api_disabled
    DriveBackupProblem.ACCESS_BLOCKED -> R.string.backup_error_access_blocked
    DriveBackupProblem.PERMISSION -> R.string.backup_error_permission
    DriveBackupProblem.NETWORK -> R.string.backup_error_network
    DriveBackupProblem.QUOTA -> R.string.backup_error_quota
    DriveBackupProblem.LOCAL_STORAGE -> R.string.backup_error_local
    DriveBackupProblem.REMOTE -> R.string.backup_error_remote
    DriveBackupProblem.ACCOUNT_CHANGED -> R.string.backup_error_account
}
