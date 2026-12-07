package com.joseleandro.scaniqo.ui.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joseleandro.scaniqo.core.ads.AdMobManager
import com.joseleandro.scaniqo.feature.settings.R
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsRoute(
    section: SettingsSection,
    onBack: () -> Unit,
    onPersonalization: () -> Unit = {},
    onPdf: () -> Unit = {},
    onBackup: () -> Unit = {},
    onPasswords: () -> Unit = {},
    onTutorial: () -> Unit = {},
    onLanguage: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
    onPremium: () -> Unit = {},
) {
    val ads: AdMobManager = koinInject()
    val adsState by ads.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val privacyError = stringResource(R.string.ads_privacy_error)
    val preferences by viewModel.settings.collectAsStateWithLifecycle()
    val entitlement by viewModel.entitlement.collectAsStateWithLifecycle()
    val failed by viewModel.saveError.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failureText = stringResource(R.string.settings_save_error)
    LaunchedEffect(failed) {
        if (failed) {
            snackbar.showSnackbar(failureText)
            viewModel.dismissError()
        }
    }
    SettingsScreen(
        preferences, section, viewModel::change, onBack,
        onPersonalization, onPdf, onBackup, onPasswords, snackbarHost = { SnackbarHost(snackbar) },
        onTutorial = onTutorial,
        onLanguage = onLanguage,
        premiumEntitlement = entitlement,
        onPremium = onPremium,
        showAdsPrivacyOptions = adsState.privacyOptionsRequired,
        adsPrivacyOptionsEnabled = activity != null && !adsState.privacyFormOpen && !adsState.consentUpdating,
        onAdsPrivacyOptions = {
            activity?.let { host ->
                ads.showPrivacyOptions(host) { success ->
                    if (!success) scope.launch { snackbar.showSnackbar(privacyError) }
                }
            }
        },
    )
}
