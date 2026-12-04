package com.usipipo.vpn.ui.settings.adblock

import com.usipipo.vpn.data.AdBlockPreset
import com.usipipo.vpn.settings.AppSettings
import com.usipipo.vpn.settings.FakeSharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Bloqueo de anuncios: ajuste elegido. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdBlockViewModelTest {

    private val settings = AppSettings(FakeSharedPreferences())

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `por defecto esta desactivado`() = runTest {
        val viewModel = AdBlockViewModel(settings)
        recolectar(viewModel)

        assertEquals(AdBlockPreset.Off, viewModel.uiState.value.preset)
    }

    @Test
    fun `elegir un ajuste lo persiste`() = runTest {
        val viewModel = AdBlockViewModel(settings)
        recolectar(viewModel)

        viewModel.select(AdBlockPreset.AdGuardFamily)

        assertEquals(AdBlockPreset.AdGuardFamily, viewModel.uiState.value.preset)
        assertEquals("adguard_family", settings.adBlockPreset)
    }

    @Test
    fun `volver a desactivado deja la clave de apagado`() = runTest {
        settings.adBlockPreset = "adguard"
        val viewModel = AdBlockViewModel(settings)
        recolectar(viewModel)

        viewModel.select(AdBlockPreset.Off)

        assertEquals(AdBlockPreset.Off, viewModel.uiState.value.preset)
        assertEquals("off", settings.adBlockPreset)
    }

    /** Mantiene vivo el flujo de estado: sin colector no llegan los cambios. */
    private fun TestScope.recolectar(viewModel: AdBlockViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }
}
