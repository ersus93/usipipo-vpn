package com.usipipo.vpn.ui.settings.routes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Enruta la subpantalla de Rutas con su ViewModel. */
@Composable
fun RoutesRoute(
    viewModel: RoutesViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    RoutesScreen(
        mode = state.mode,
        entries = state.entries,
        onModeChange = viewModel::setMode,
        onAdd = viewModel::add,
        onRemove = viewModel::remove,
        onBack = onBack,
    )
}
