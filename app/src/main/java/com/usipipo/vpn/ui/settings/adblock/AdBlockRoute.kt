package com.usipipo.vpn.ui.settings.adblock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Enruta la subpantalla de Bloqueo de anuncios con su ViewModel. */
@Composable
fun AdBlockRoute(
    viewModel: AdBlockViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AdBlockScreen(
        preset = state.preset,
        onSelect = viewModel::select,
        onBack = onBack,
    )
}
