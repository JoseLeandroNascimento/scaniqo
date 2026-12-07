package com.joseleandro.scaniqo.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.domain.model.AppColorTheme
import com.joseleandro.scaniqo.domain.model.AppSettings
import com.joseleandro.scaniqo.domain.model.AppThemeMode
import com.joseleandro.scaniqo.feature.settings.R
import com.joseleandro.scaniqo.ui.settings.component.SettingsChoices
import com.joseleandro.scaniqo.ui.settings.component.SettingsSectionTitle
import com.joseleandro.scaniqo.ui.theme.personalizedColorScheme

internal fun LazyListScope.personalizationSettingsContent(
    preferences: AppSettings,
    onChange: (SettingsChange) -> Unit,
) {
    item { AppearancePreview(preferences) }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSectionTitle(stringResource(R.string.settings_appearance))
            SettingsChoices(
                AppThemeMode.entries,
                minimumItemWidth = 96.dp,
                maxColumns = 3
            ) { mode, choiceModifier ->
                ModeChoice(
                    mode, preferences.themeMode == mode,
                    { onChange(SettingsChange.Mode(mode)) }, choiceModifier
                )
            }
        }
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSectionTitle(stringResource(R.string.settings_palette))
            SettingsChoices(
                AppColorTheme.entries,
                minimumItemWidth = 136.dp,
                maxColumns = 3
            ) { theme, choiceModifier ->
                PaletteChoice(
                    theme, preferences.colorTheme == theme,
                    { onChange(SettingsChange.Palette(theme)) }, choiceModifier
                )
            }
        }
    }
}

@Composable
private fun ModeChoice(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.selectable(selected, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) colors.primary else colors.outlineVariant
        ),
        color = if (selected) colors.primaryContainer else colors.surface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 104.dp)
                .padding(horizontal = 6.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painterResource(
                    when (mode) {
                        AppThemeMode.SYSTEM -> R.drawable.ic_settings_device
                        AppThemeMode.LIGHT -> R.drawable.ic_settings_sun
                        AppThemeMode.DARK -> R.drawable.ic_settings_moon
                    }
                ), null
            )
            Text(
                stringResource(mode.titleResource()),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PaletteChoice(
    theme: AppColorTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val scheme = personalizedColorScheme(theme, false)
    Surface(
        modifier.selectable(selected, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                Box(
                    Modifier
                        .weight(2f)
                        .fillMaxHeight()
                        .background(scheme.primary)
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(scheme.primaryContainer)
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(scheme.surfaceContainerHighest)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(theme.titleResource()),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge
                )
                Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                    if (selected) Icon(
                        painterResource(CoreResourcesR.drawable.ic_check_24),
                        stringResource(R.string.settings_selected),
                        Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearancePreview(settings: AppSettings) {
    val dark = when (settings.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val scheme = personalizedColorScheme(settings.colorTheme, dark)
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = scheme.surfaceContainer,
        contentColor = scheme.onSurface
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(20.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Canvas(
                Modifier
                    .size(68.dp, 90.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(scheme.surface)
            ) {
                val inset = size.width * .18f
                drawRoundRect(
                    scheme.primary, androidx.compose.ui.geometry.Offset(inset, size.height * .18f),
                    androidx.compose.ui.geometry.Size(size.width * .64f, size.height * .10f),
                    androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                )
                repeat(4) { line ->
                    drawLine(
                        scheme.outlineVariant,
                        androidx.compose.ui.geometry.Offset(
                            inset,
                            size.height * (.4f + .12f * line)
                        ),
                        androidx.compose.ui.geometry.Offset(
                            size.width * .82f,
                            size.height * (.4f + .12f * line)
                        ),
                        2.dp.toPx()
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.settings_live_preview),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    stringResource(R.string.settings_preview_ready),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(
                        scheme.primary,
                        scheme.primaryContainer,
                        scheme.outlineVariant
                    ).forEach { color ->
                        Box(
                            Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}
