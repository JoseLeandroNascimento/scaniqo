package com.joseleandro.scaniqo.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.domain.model.AppSettings
import com.joseleandro.scaniqo.domain.model.PdfCompressionLevel
import com.joseleandro.scaniqo.domain.model.PdfExportQuality
import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.domain.repository.PremiumEntitlement
import com.joseleandro.scaniqo.feature.settings.R
import com.joseleandro.scaniqo.ui.settings.component.SettingsChoices
import com.joseleandro.scaniqo.ui.settings.component.SettingsDestination
import com.joseleandro.scaniqo.ui.settings.component.SettingsDivider
import com.joseleandro.scaniqo.ui.settings.component.SettingsGroup
import com.joseleandro.scaniqo.ui.settings.component.SettingsSectionTitle
import com.joseleandro.scaniqo.ui.settings.component.SettingsToggle

internal fun LazyListScope.pdfSettingsContent(
    preferences: AppSettings,
    premiumEntitlement: PremiumEntitlement,
    onChange: (SettingsChange) -> Unit,
    onPremium: () -> Unit,
) {
    item {
        SettingsGroup(stringResource(R.string.settings_performance)) {
            if (premiumEntitlement.isPremium) {
                SettingsToggle(
                    CoreResourcesR.drawable.ic_symbol_memory,
                    stringResource(R.string.settings_advanced_processing),
                    stringResource(R.string.settings_advanced_processing_body),
                    preferences.advancedProcessingEnabled,
                ) { onChange(SettingsChange.AdvancedProcessing(it)) }
            } else {
                SettingsDestination(
                    CoreResourcesR.drawable.ic_symbol_memory,
                    stringResource(CoreResourcesR.string.premium_access_processing),
                    stringResource(
                        if (premiumEntitlement == PremiumEntitlement.UNKNOWN)
                            CoreResourcesR.string.premium_access_checking
                        else CoreResourcesR.string.premium_access_processing_body
                    ),
                    onPremium,
                )
            }
        }
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSectionTitle(stringResource(R.string.settings_quality))
            Column(
                Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PdfExportQuality.entries.forEach { quality ->
                    QualityChoice(
                        quality,
                        preferences.exportQuality == quality
                    ) {
                        onChange(SettingsChange.Quality(quality))
                    }
                }
            }
            Text(
                stringResource(R.string.settings_pdf_defaults_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    item {
        SettingsGroup(stringResource(R.string.settings_pdf_defaults)) {
            SettingsToggle(
                CoreResourcesR.drawable.ic_symbol_text_snippet,
                stringResource(R.string.settings_ocr),
                stringResource(R.string.settings_ocr_body),
                preferences.ocrEnabled
            ) { onChange(SettingsChange.Ocr(it)) }
            SettingsDivider()
            SettingsToggle(
                R.drawable.ic_overlay_number,
                stringResource(R.string.settings_numbering),
                stringResource(R.string.settings_numbering_body),
                preferences.pageNumbers
            ) { onChange(SettingsChange.Numbering(it)) }
        }
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSectionTitle(stringResource(R.string.settings_images))
            SettingsChoices(
                PdfImageFormat.entries,
                minimumItemWidth = 136.dp,
                maxColumns = 2
            ) { format, choiceModifier ->
                OptionCard(
                    format.name, stringResource(
                        if (format == PdfImageFormat.JPEG)
                            R.string.settings_jpeg_body else R.string.settings_png_body
                    ),
                    preferences.imageFormat == format, choiceModifier
                ) {
                    onChange(SettingsChange.ImageFormat(format))
                }
            }
        }
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSectionTitle(stringResource(R.string.settings_compression))
            SettingsChoices(
                PdfCompressionLevel.entries,
                minimumItemWidth = 136.dp,
                maxColumns = 2
            ) { level, choiceModifier ->
                OptionCard(
                    stringResource(
                        if (level == PdfCompressionLevel.BALANCED)
                            R.string.settings_compression_balanced else R.string.settings_compression_strong
                    ),
                    null, preferences.compressionLevel == level, choiceModifier
                ) {
                    onChange(SettingsChange.Compression(level))
                }
            }
            Text(
                stringResource(R.string.settings_utilities_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QualityChoice(value: PdfExportQuality, selected: Boolean, onClick: () -> Unit) {
    Surface(
        Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                painterResource(
                    when (value) {
                        PdfExportQuality.HIGH_QUALITY -> CoreResourcesR.drawable.ic_symbol_high_quality
                        PdfExportQuality.BALANCED -> CoreResourcesR.drawable.ic_symbol_balance
                        PdfExportQuality.SMALL -> CoreResourcesR.drawable.ic_symbol_compress
                    }
                ), null, tint = MaterialTheme.colorScheme.primary
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(value.titleResource()), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(
                        when (value) {
                            PdfExportQuality.HIGH_QUALITY -> R.string.settings_quality_high_body
                            PdfExportQuality.BALANCED -> R.string.settings_quality_balanced_body
                            PdfExportQuality.SMALL -> R.string.settings_quality_small_body
                        }
                    ), style = MaterialTheme.typography.bodySmall
                )
            }
            RadioButton(selected, onClick = null)
        }
    }
}

@Composable
private fun OptionCard(
    title: String,
    subtitle: String?,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier.selectable(selected, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 86.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) Text(
                subtitle, style = MaterialTheme.typography.bodySmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (selected) Icon(
                painterResource(CoreResourcesR.drawable.ic_check_24), null, Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
