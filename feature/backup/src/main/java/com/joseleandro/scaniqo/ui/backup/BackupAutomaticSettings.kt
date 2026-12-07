package com.joseleandro.scaniqo.ui.backup

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.backup.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.joseleandro.scaniqo.domain.repository.PremiumEntitlement
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.domain.model.BackupSettings

@Composable
internal fun BackupPremiumCard(
    entitlement: PremiumEntitlement,
    enabled: Boolean,
    onPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(CoreResourcesR.drawable.ic_symbol_cloud_done), null)
            Text(
                stringResource(CoreResourcesR.string.premium_access_automatic),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(CoreResourcesR.string.premium_access_automatic_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(
                onClick = onPremium,
                enabled = enabled && entitlement != PremiumEntitlement.UNKNOWN
            ) {
                Text(
                    stringResource(
                        if (entitlement == PremiumEntitlement.UNKNOWN)
                            CoreResourcesR.string.premium_access_checking else CoreResourcesR.string.premium_access_explore
                    )
                )
            }
        }
    }
}

@Composable
internal fun BackupAutomaticCard(
    settings: BackupSettings,
    enabled: Boolean,
    canToggle: Boolean,
    onAutomaticEnabledChange: (Boolean) -> Unit,
    onFrequency: () -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onChargingOnlyChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        if (expanded) 180f else 0f,
        tween(220),
        label = "backup preferences"
    )
    val frequency = stringResource(settings.frequency.label())
    val preferencesState = stringResource(
        if (expanded) R.string.backup_preferences_expanded else R.string.backup_preferences_collapsed,
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        BackupSwitchRow(
            title = stringResource(R.string.backup_automatic_title),
            checked = settings.automaticEnabled,
            enabled = canToggle,
            onChange = onAutomaticEnabledChange,
            summary = if (settings.automaticEnabled) frequency else null,
        )
        AnimatedVisibility(visible = settings.automaticEnabled) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.semantics { stateDescription = preferencesState },
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            painterResource(CoreResourcesR.drawable.ic_tool_adjust),
                            null,
                            Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            stringResource(R.string.backup_preferences),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            painterResource(R.drawable.ic_fill_collapse),
                            null,
                            Modifier
                                .size(20.dp)
                                .rotate(rotation)
                        )
                    }
                }
                AnimatedVisibility(visible = expanded) {
                    Column {
                        Surface(
                            onClick = onFrequency,
                            enabled = enabled,
                            modifier = Modifier.semantics { stateDescription = frequency },
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    stringResource(R.string.backup_frequency),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    frequency,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        BackupSwitchRow(
                            title = stringResource(R.string.backup_wifi_only),
                            checked = settings.wifiOnly,
                            enabled = enabled,
                            onChange = onWifiOnlyChange,
                        )
                        BackupSwitchRow(
                            title = stringResource(R.string.backup_charging_only),
                            checked = settings.chargingOnly,
                            enabled = enabled,
                            onChange = onChargingOnlyChange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (summary != null) Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
