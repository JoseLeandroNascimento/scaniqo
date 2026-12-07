package com.joseleandro.scaniqo.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.domain.model.AppSettings
import com.joseleandro.scaniqo.domain.repository.PremiumEntitlement
import com.joseleandro.scaniqo.feature.settings.R
import com.joseleandro.scaniqo.ui.components.DialogActions

enum class SettingsSection { HOME, PERSONALIZATION, PDF }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    preferences: AppSettings,
    section: SettingsSection,
    onChange: (SettingsChange) -> Unit,
    onBack: () -> Unit,
    onPersonalization: () -> Unit = {},
    onPdf: () -> Unit = {},
    onBackup: () -> Unit = {},
    onPasswords: () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    showAdsPrivacyOptions: Boolean = false,
    adsPrivacyOptionsEnabled: Boolean = true,
    onAdsPrivacyOptions: () -> Unit = {},
    onTutorial: () -> Unit = {},
    onLanguage: () -> Unit = {},
    premiumEntitlement: PremiumEntitlement = PremiumEntitlement.FREE,
    onPremium: () -> Unit = {},
) {
    var restore by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            when (section) {
                                SettingsSection.HOME -> CoreResourcesR.string.settings_title
                                SettingsSection.PERSONALIZATION -> R.string.settings_personalization
                                SettingsSection.PDF -> R.string.settings_pdf_export
                            }
                        ), style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(CoreResourcesR.drawable.arrow_back_24px),
                            stringResource(CoreResourcesR.string.editor_tool_back)
                        )
                    }
                },
            )
        },
        snackbarHost = snackbarHost,
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                when (section) {
                    SettingsSection.HOME -> settingsHomeContent(
                        preferences = preferences,
                        premiumEntitlement = premiumEntitlement,
                        onPersonalization = onPersonalization,
                        onPdf = onPdf,
                        onBackup = onBackup,
                        onTutorial = onTutorial,
                        onLanguage = onLanguage,
                        onPremium = onPremium,
                        showAdsPrivacyOptions = showAdsPrivacyOptions,
                        adsPrivacyOptionsEnabled = adsPrivacyOptionsEnabled,
                        onAdsPrivacyOptions = onAdsPrivacyOptions,
                        onRestoreDefaults = { restore = true },
                    )
                    SettingsSection.PERSONALIZATION -> personalizationSettingsContent(
                        preferences = preferences,
                        onChange = onChange,
                    )
                    SettingsSection.PDF -> pdfSettingsContent(
                        preferences = preferences,
                        premiumEntitlement = premiumEntitlement,
                        onChange = onChange,
                        onPremium = onPremium,
                    )
                }
                if (section != SettingsSection.HOME) item {
                    Text(
                        stringResource(R.string.settings_saved_automatically),
                        Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
    if (restore) AlertDialog(
        onDismissRequest = { restore = false },
        icon = {
            Icon(
                painterResource(CoreResourcesR.drawable.ic_symbol_settings_backup_restore),
                null
            )
        },
        title = { Text(stringResource(R.string.settings_restore_title)) },
        text = { Text(stringResource(R.string.settings_restore_body)) },
        confirmButton = {
            DialogActions(
                stringResource(R.string.settings_restore_confirm),
                { restore = false; onChange(SettingsChange.RestoreDefaults) },
                stringResource(R.string.settings_cancel), { restore = false })
        },
    )
}
