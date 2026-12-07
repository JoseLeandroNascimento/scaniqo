package com.joseleandro.scaniqo.ui.backup

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.backup.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.joseleandro.scaniqo.domain.repository.PremiumEntitlement
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.domain.model.BackupFrequency
import com.joseleandro.scaniqo.domain.model.BackupHistoryEntry
import com.joseleandro.scaniqo.domain.model.DriveBackupEntry
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupPhase
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupProblem
import com.joseleandro.scaniqo.ui.backup.state.DriveBackupUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DriveBackupScreen(
    state: DriveBackupUiState,
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onBackup: () -> Unit,
    onRestore: (DriveBackupEntry) -> Unit,
    onDisconnect: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onAutomaticEnabledChange: (Boolean) -> Unit = {},
    onFrequencyChange: (BackupFrequency) -> Unit = {},
    onWifiOnlyChange: (Boolean) -> Unit = {},
    onChargingOnlyChange: (Boolean) -> Unit = {},
    onRetry: () -> Unit = {},
    onDelete: (BackupHistoryEntry) -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    premiumEntitlement: PremiumEntitlement = PremiumEntitlement.FREE,
    onPremium: () -> Unit = {},
) {
    var confirmBackup by rememberSaveable { mutableStateOf(false) }
    var confirmDisconnect by rememberSaveable { mutableStateOf(false) }
    var restoreId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var chooseFrequency by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable(state.settings.accountEmail) { mutableStateOf(false) }
    val busy = state.isBusy || state.automaticRunning
    val accountEmail = state.accountEmail ?: state.settings.accountEmail
    val authorized = state.accountEmail != null && !state.settings.needsAuthorization
    val automaticProblem = state.settings.lastAutomaticProblem
    val settingsEnabled = !busy && !state.isSavingSettings
    val restore = state.currentBackup?.takeIf { it.id == restoreId }
    val deleting = state.history.firstOrNull { it.id == deleteId }
    val recentHistory = state.history.take(5)
    Scaffold(
        modifier = modifier,
        snackbarHost = snackbarHost,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.backup_screen_title)) },
                actions = {
                    IconButton(onClick = { showAbout = true }) {
                        Icon(
                            painterResource(CoreResourcesR.drawable.ic_toast_info),
                            stringResource(R.string.backup_about)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = state.phase != DriveBackupPhase.DELETING
                    ) {
                        Icon(
                            painterResource(CoreResourcesR.drawable.arrow_back_24px),
                            stringResource(R.string.backup_back)
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { padding ->
        Box(Modifier
            .fillMaxSize()
            .padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .testTag("backup_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "hero") {
                    BackupHeroCard(
                        state = state,
                        connected = accountEmail != null,
                        authorized = authorized,
                        enabled = !busy,
                        onConnect = onConnect,
                        onBackup = { confirmBackup = true },
                        onRestore = { restoreId = state.currentBackup?.id },
                    )
                }
                if (accountEmail != null) item(key = "account") {
                    BackupAccountCard(
                        email = accountEmail,
                        needsAuthorization = !authorized,
                        enabled = !busy,
                        onDisconnect = { confirmDisconnect = true },
                    )
                }
                if (state.isBusy) item(key = "progress") {
                    BackupProgressCard(state, onCancel, Modifier.animateItem())
                }
                if (state.automaticRunning && !state.isBusy) item(key = "automatic_progress") {
                    BackupAutomaticProgressCard(Modifier.animateItem())
                }
                state.problem?.let { problem ->
                    item(key = "problem") {
                        val reconnect = problem == DriveBackupProblem.AUTHORIZATION ||
                                problem == DriveBackupProblem.PERMISSION || problem == DriveBackupProblem.ACCOUNT_CHANGED
                        BackupProblemCard(
                            message = stringResource(problem.messageResource()),
                            action = stringResource(if (reconnect) R.string.backup_reconnect else R.string.backup_retry),
                            enabled = !busy,
                            onAction = if (reconnect) onConnect else onRetry,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                state.backedUpCount?.let { count ->
                    item(key = "backup_success") {
                        BackupSuccess(
                            stringResource(R.string.backup_saved, count),
                            Modifier.animateItem()
                        )
                    }
                }
                state.restoredCount?.let { count ->
                    item(key = "restore_success") {
                        BackupSuccess(
                            stringResource(R.string.backup_restored, count),
                            Modifier.animateItem()
                        )
                    }
                }
                if (state.deletedBackup) item(key = "delete_success") {
                    BackupSuccess(stringResource(R.string.backup_deleted), Modifier.animateItem())
                }
                if (state.backupUnchanged) item(key = "backup_unchanged") {
                    BackupSuccess(stringResource(R.string.backup_unchanged), Modifier.animateItem())
                }
                if (accountEmail != null) {
                    item(key = "automatic") {
                        if (!premiumEntitlement.isPremium) {
                            BackupPremiumCard(
                                entitlement = premiumEntitlement,
                                enabled = !busy,
                                onPremium = onPremium,
                                modifier = Modifier.animateItem(),
                            )
                        } else BackupAutomaticCard(
                            settings = state.settings,
                            enabled = settingsEnabled,
                            canToggle = !state.isBusy && !state.isSavingSettings &&
                                    (state.settings.automaticEnabled || (authorized && !state.automaticRunning)),
                            onAutomaticEnabledChange = onAutomaticEnabledChange,
                            onFrequency = { chooseFrequency = true },
                            onWifiOnlyChange = onWifiOnlyChange,
                            onChargingOnlyChange = onChargingOnlyChange,
                            modifier = Modifier.animateItem(),
                        )
                    }
                    if (!state.settings.needsAuthorization && automaticProblem != null && state.problem == null) {
                        item(key = "automatic_problem") {
                            BackupAutomaticProblemContent(automaticProblem)
                        }
                    }
                    item(key = "history_heading") {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.backup_list_title),
                                Modifier
                                    .weight(1f)
                                    .semantics { heading() },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            TextButton(
                                onClick = onConnect,
                                enabled = !busy
                            ) { Text(stringResource(R.string.backup_refresh)) }
                        }
                    }
                    if (state.history.isEmpty() && !busy && state.problem == null) {
                        item(key = "empty") {
                            BackupHistoryEmptyState(Modifier.animateItem())
                        }
                    }
                    itemsIndexed(recentHistory, key = { _, entry -> entry.id }) { index, entry ->
                        BackupTimelineEntry(
                            entry = entry,
                            isCurrent = entry.id == state.currentBackup?.id,
                            isFirst = index == 0,
                            isLast = index == recentHistory.lastIndex,
                            enabled = settingsEnabled,
                            onDelete = { deleteId = entry.id },
                            modifier = Modifier.animateItem(),
                        )
                    }
                    if (state.history.isNotEmpty()) item(key = "history_all") {
                        TextButton(
                            onClick = { showHistory = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                stringResource(R.string.backup_history_all),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
    if (showHistory && accountEmail != null) {
        ModalBottomSheet(
            onDismissRequest = { showHistory = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.fillMaxSize(),
            sheetMaxWidth = 600.dp,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            BackupHistoryContent(
                history = state.history,
                currentId = state.currentBackup?.id,
                enabled = settingsEnabled,
                onDelete = { deleteId = it.id },
                onClose = { showHistory = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
    if (showAbout) BackupAboutDialog(
        onDismiss = { showAbout = false },
    )
    if (confirmBackup && !busy && authorized) BackupConfirmationDialog(
        accountEmail = state.accountEmail.orEmpty(),
        onConfirm = { confirmBackup = false; onBackup() },
        onDismiss = { confirmBackup = false },
    )
    if (restore != null && !busy && authorized) BackupRestoreDialog(
        backup = restore,
        onConfirm = { restoreId = null; onRestore(restore) },
        onDismiss = { restoreId = null },
    )
    if (deleting != null && settingsEnabled) BackupDeleteDialog(
        entry = deleting,
        confirmEnabled = !state.isSavingSettings,
        onConfirm = { deleteId = null; onDelete(deleting) },
        onDismiss = { deleteId = null },
    )
    if (confirmDisconnect && !busy) BackupDisconnectDialog(
        onConfirm = { confirmDisconnect = false; onDisconnect() },
        onDismiss = { confirmDisconnect = false },
    )
    if (chooseFrequency && settingsEnabled) BackupFrequencyDialog(
        selectedFrequency = state.settings.frequency,
        onSelect = { frequency -> chooseFrequency = false; onFrequencyChange(frequency) },
        onDismiss = { chooseFrequency = false },
    )
}
