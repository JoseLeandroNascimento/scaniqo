package com.joseleandro.scaniqo.ui.settings

import com.joseleandro.scaniqo.domain.model.AppColorTheme
import com.joseleandro.scaniqo.domain.model.AppThemeMode
import com.joseleandro.scaniqo.domain.model.PdfExportQuality
import com.joseleandro.scaniqo.feature.settings.R

internal fun AppThemeMode.titleResource() = when (this) {
    AppThemeMode.SYSTEM -> R.string.settings_mode_system
    AppThemeMode.LIGHT -> R.string.settings_mode_light
    AppThemeMode.DARK -> R.string.settings_mode_dark
}

internal fun AppColorTheme.titleResource() = when (this) {
    AppColorTheme.ORIGINAL -> R.string.settings_palette_original
    AppColorTheme.OCEAN -> R.string.settings_palette_ocean
    AppColorTheme.FOREST -> R.string.settings_palette_forest
    AppColorTheme.LAVENDER -> R.string.settings_palette_lavender
    AppColorTheme.ROSE -> R.string.settings_palette_rose
    AppColorTheme.SUNSET -> R.string.settings_palette_sunset
}

internal fun PdfExportQuality.titleResource() = when (this) {
    PdfExportQuality.HIGH_QUALITY -> R.string.settings_quality_high
    PdfExportQuality.BALANCED -> R.string.settings_quality_balanced
    PdfExportQuality.SMALL -> R.string.settings_quality_small
}
