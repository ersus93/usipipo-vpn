package com.usipipo.vpn.ui.settings.adblock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usipipo.vpn.data.AdBlockPreset
import com.usipipo.vpn.settings.AppSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

/** Estado de la subpantalla de Bloqueo de anuncios. */
data class AdBlockUiState(val preset: AdBlockPreset)

/** Bloqueo de anuncios: ajuste de DNS elegido para todos los perfiles. */
class AdBlockViewModel(private val appSettings: AppSettings) : ViewModel() {

    /** Estado actual; se mantiene vivo con los cambios del almacén. */
    val uiState: StateFlow<AdBlockUiState> = appSettings.changedKeys
        .map { readState() }
        .onStart { emit(readState()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = readState(),
        )

    fun select(preset: AdBlockPreset) {
        appSettings.adBlockPreset = preset.key
    }

    private fun readState(): AdBlockUiState =
        AdBlockUiState(AdBlockPreset.fromKey(appSettings.adBlockPreset))
}
