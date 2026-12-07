package com.joseleandro.scaniqo.ui.pdfTools.di

import com.joseleandro.scaniqo.ui.pdfTools.common.PdfUtilityViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val pdfToolsFeatureModule = module {
    viewModel { PdfUtilityViewModel(get(), get(), get(), get()) }
}
