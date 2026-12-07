package com.joseleandro.scaniqo.ui.settings

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.joseleandro.scaniqo.domain.model.AppColorTheme
import com.joseleandro.scaniqo.domain.model.AppSettings
import com.joseleandro.scaniqo.domain.repository.PremiumEntitlement
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme

@Preview(name = "Configurações", widthDp = 390, heightDp = 820, locale = "pt-rBR")
@Preview(
    name = "Configurações escuro",
    widthDp = 390,
    heightDp = 820,
    locale = "pt-rBR",
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Preview(
    name = "Configurações fonte ampliada",
    widthDp = 320,
    heightDp = 720,
    locale = "pt-rBR",
    fontScale = 1.5f
)
@Composable
private fun SettingsHomePreview() {
    ScaniqoTheme { SettingsScreen(AppSettings(), SettingsSection.HOME, {}, {}) }
}

@Preview(name = "Personalizar", widthDp = 390, heightDp = 900, locale = "pt-rBR")
@Preview(name = "Personalizar tablet", widthDp = 1024, heightDp = 768, locale = "pt-rBR")
@Preview(name = "Personalizar dobrável fechado", widthDp = 280, heightDp = 720, locale = "pt-rBR")
@Preview(
    name = "Personalizar fonte ampliada",
    widthDp = 320,
    heightDp = 900,
    locale = "pt-rBR",
    fontScale = 1.5f
)
@Composable
private fun PersonalizationPreview() {
    val settings = AppSettings(colorTheme = AppColorTheme.LAVENDER)
    ScaniqoTheme(colorTheme = settings.colorTheme) {
        SettingsScreen(
            settings,
            SettingsSection.PERSONALIZATION,
            {},
            {})
    }
}

@Preview(name = "Preferências PDF", widthDp = 390, heightDp = 900, locale = "pt-rBR")
@Composable
private fun PdfSettingsPreview() {
    ScaniqoTheme { SettingsScreen(AppSettings(), SettingsSection.PDF, {}, {}) }
}

@Preview(
    name = "Preferências PDF Rose escuro",
    widthDp = 390,
    heightDp = 900,
    locale = "pt-rBR",
    fontScale = 1.5f
)
@Composable
private fun PdfSettingsRoseDarkPreview() {
    val settings = AppSettings(colorTheme = AppColorTheme.ROSE)
    ScaniqoTheme(darkTheme = true, colorTheme = settings.colorTheme) {
        SettingsScreen(settings, SettingsSection.PDF, {}, {})
    }
}


private class PdfPremiumEntitlementProvider : PreviewParameterProvider<PremiumEntitlement> {
    override val values = sequenceOf(PremiumEntitlement.UNKNOWN, PremiumEntitlement.PREMIUM)
}

@Preview(name = "Preferências PDF e Premium", widthDp = 390, heightDp = 900, locale = "pt-rBR")
@Composable
private fun PdfPremiumSettingsPreview(
    @PreviewParameter(PdfPremiumEntitlementProvider::class) entitlement: PremiumEntitlement,
) {
    val settings = AppSettings(advancedProcessingEnabled = true, ocrEnabled = true, pageNumbers = true)
    ScaniqoTheme {
        SettingsScreen(
            preferences = settings,
            section = SettingsSection.PDF,
            onChange = {},
            onBack = {},
            premiumEntitlement = entitlement,
        )
    }
}

@Preview(name = "Configurações e privacidade desabilitada", widthDp = 390, heightDp = 1400, locale = "pt-rBR")
@Composable
private fun SettingsPrivacyOptionsPreview() {
    ScaniqoTheme {
        SettingsScreen(
            preferences = AppSettings(),
            section = SettingsSection.HOME,
            onChange = {},
            onBack = {},
            showAdsPrivacyOptions = true,
            adsPrivacyOptionsEnabled = false,
        )
    }
}
