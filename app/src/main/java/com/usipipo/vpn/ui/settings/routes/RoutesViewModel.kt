package com.usipipo.vpn.ui.settings.routes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usipipo.vpn.data.RoutesConfig
import com.usipipo.vpn.settings.AppSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

/** Estado de la subpantalla de Rutas. */
data class RoutesUiState(
    val mode: RoutesConfig.Mode,
    val entries: List<String>,
)

/** Rutas: modo y lista global de destinos del túnel dividido. */
class RoutesViewModel(private val appSettings: AppSettings) : ViewModel() {

    /** Estado actual; se mantiene vivo con los cambios del almacén. */
    val uiState: StateFlow<RoutesUiState> = appSettings.changedKeys
        .map { readState() }
        .onStart { emit(readState()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = readState(),
        )

    fun setMode(mode: RoutesConfig.Mode) {
        appSettings.routesMode = mode.key
    }

    /** Añade un destino. Devuelve `false` si no es un dominio, IPv4 o CIDR válido. */
    fun add(entry: String): Boolean {
        if (!RoutesConfig.isValid(entry)) return false
        appSettings.routesEntries = RoutesConfig.encode(readState().entries + entry)
        return true
    }

    fun remove(entry: String) {
        appSettings.routesEntries = RoutesConfig.encode(readState().entries - entry)
    }

    private fun readState(): RoutesUiState = RoutesUiState(
        mode = RoutesConfig.Mode.fromKey(appSettings.routesMode),
        entries = RoutesConfig.decode(appSettings.routesEntries),
    )
}
