package com.joseleandro.scaniqo.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.domain.model.AppColorTheme
import com.joseleandro.scaniqo.domain.model.AppSettings
import com.joseleandro.scaniqo.domain.repository.PremiumEntitlement
import com.joseleandro.scaniqo.feature.settings.R
import com.joseleandro.scaniqo.ui.settings.component.SettingsDestination
import com.joseleandro.scaniqo.ui.settings.component.SettingsGroup
import com.joseleandro.scaniqo.ui.theme.personalizedColorScheme

internal fun LazyListScope.settingsHomeContent(
    preferences: AppSettings,
    premiumEntitlement: PremiumEntitlement,
    onPersonalization: () -> Unit,
    onPdf: () -> Unit,
    onBackup: () -> Unit,
    onTutorial: () -> Unit,
    onLanguage: () -> Unit,
    onPremium: () -> Unit,
    showAdsPrivacyOptions: Boolean,
    adsPrivacyOptionsEnabled: Boolean,
    onAdsPrivacyOptions: () -> Unit,
    onRestoreDefaults: () -> Unit,
) {
    item { PremiumSettingsEntry(premiumEntitlement, onPremium) }
    item { PersonalizationEntry(preferences, onPersonalization) }
    item {
        SettingsGroup(stringResource(R.string.localization_title)) {
            SettingsDestination(
                CoreResourcesR.drawable.ic_symbol_translate,
                stringResource(R.string.localization_language),
                currentLanguageSummary(),
                onLanguage
            )
        }
    }
    item {
        SettingsGroup(stringResource(R.string.settings_pdf_export)) {
            SettingsDestination(
                CoreResourcesR.drawable.ic_symbol_picture_as_pdf,
                stringResource(R.string.settings_pdf_defaults),
                stringResource(
                    R.string.settings_pdf_summary,
                    stringResource(preferences.exportQuality.titleResource()),
                    preferences.imageFormat.name
                ),
                onPdf,
            )
        }
    }
    item {
        SettingsGroup(stringResource(R.string.settings_protection)) {
            SettingsDestination(
                CoreResourcesR.drawable.ic_cloud_backup,
                stringResource(CoreResourcesR.string.backup_title),
                stringResource(R.string.settings_backup_body),
                onBackup
            )
        }
    }
    item {
        SettingsGroup(stringResource(R.string.settings_tutorial_group)) {
            SettingsDestination(
                CoreResourcesR.drawable.ic_symbol_auto_stories,
                stringResource(R.string.settings_tutorial_replay),
                stringResource(R.string.settings_tutorial_summary),
                onTutorial
            )
        }
    }
    if (showAdsPrivacyOptions) item {
        TextButton(
            onClick = onAdsPrivacyOptions,
            enabled = adsPrivacyOptionsEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Icon(
                painterResource(CoreResourcesR.drawable.ic_symbol_privacy_tip),
                null,
                Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.ads_privacy_options),
                textAlign = TextAlign.Center
            )
        }
    }
    item {
        TextButton(
            onClick = onRestoreDefaults,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Icon(
                painterResource(CoreResourcesR.drawable.ic_symbol_settings_backup_restore),
                null,
                Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.settings_restore),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PremiumSettingsEntry(
    entitlement: PremiumEntitlement,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(CoreResourcesR.drawable.ic_tag_star), null, Modifier.size(32.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(
                        if (entitlement.isPremium) CoreResourcesR.string.premium_access_active
                        else CoreResourcesR.string.premium_access_title
                    ),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    stringResource(
                        when (entitlement) {
                            PremiumEntitlement.UNKNOWN -> CoreResourcesR.string.premium_access_checking
                            PremiumEntitlement.FREE -> CoreResourcesR.string.premium_access_offer_summary
                            PremiumEntitlement.PREMIUM -> CoreResourcesR.string.premium_access_active_summary
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Icon(
                painterResource(CoreResourcesR.drawable.arrow_back_24px), null,
                Modifier
                    .size(20.dp)
                    .rotate(180f)
            )
        }
    }
}

@Composable
private fun PersonalizationEntry(settings: AppSettings, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(CoreResourcesR.drawable.ic_settings_palette),
                    null,
                    Modifier.size(28.dp)
                )
                Spacer(Modifier.weight(1f))
                AppColorTheme.entries.forEach { theme ->
                    Box(
                        Modifier
                            .padding(start = 4.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(personalizedColorScheme(theme, false).primary)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.settings_personalization),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    stringResource(
                        R.string.settings_summary, stringResource(settings.themeMode.titleResource()),
                        stringResource(settings.colorTheme.titleResource())
                    ), style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.settings_personalization_body), Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge
                )
                Icon(
                    painterResource(CoreResourcesR.drawable.arrow_back_24px),
                    null,
                    Modifier
                        .size(20.dp)
                        .rotate(180f)
                )
            }
        }
    }
}
