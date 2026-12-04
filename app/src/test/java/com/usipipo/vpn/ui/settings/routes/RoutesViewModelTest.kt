package com.usipipo.vpn.ui.settings.routes

import com.usipipo.vpn.data.RoutesConfig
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Rutas: modo y lista de destinos del túnel dividido. */
@OptIn(ExperimentalCoroutinesApi::class)
class RoutesViewModelTest {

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
    fun `por defecto todo va por la VPN`() = runTest {
        val viewModel = RoutesViewModel(settings)
        recolectar(viewModel)

        assertEquals(RoutesConfig.Mode.AllExcept, viewModel.uiState.value.mode)
        assertEquals(emptyList<String>(), viewModel.uiState.value.entries)
    }

    @Test
    fun `cambiar el modo lo persiste`() = runTest {
        val viewModel = RoutesViewModel(settings)
        recolectar(viewModel)

        viewModel.setMode(RoutesConfig.Mode.Only)

        assertEquals(RoutesConfig.Mode.Only, viewModel.uiState.value.mode)
        assertEquals("only", settings.routesMode)
    }

    @Test
    fun `añadir un destino valido lo guarda`() = runTest {
        val viewModel = RoutesViewModel(settings)
        recolectar(viewModel)

        assertTrue(viewModel.add("  Ejemplo.com "))

        assertEquals(listOf("ejemplo.com"), viewModel.uiState.value.entries)
        assertEquals("ejemplo.com", settings.routesEntries)
    }

    @Test
    fun `un destino invalido se rechaza y no se guarda`() = runTest {
        val viewModel = RoutesViewModel(settings)
        recolectar(viewModel)

        assertFalse(viewModel.add("esto no vale"))

        assertEquals(emptyList<String>(), viewModel.uiState.value.entries)
    }

    @Test
    fun `un destino repetido no se duplica`() = runTest {
        val viewModel = RoutesViewModel(settings)
        recolectar(viewModel)

        viewModel.add("ejemplo.com")
        assertTrue(viewModel.add("EJEMPLO.com"))

        assertEquals(listOf("ejemplo.com"), viewModel.uiState.value.entries)
    }

    @Test
    fun `quitar un destino conserva los demas`() = runTest {
        settings.routesEntries = "ejemplo.com,10.0.0.0/8"
        val viewModel = RoutesViewModel(settings)
        recolectar(viewModel)

        viewModel.remove("ejemplo.com")

        assertEquals(listOf("10.0.0.0/8"), viewModel.uiState.value.entries)
        assertEquals("10.0.0.0/8", settings.routesEntries)
    }

    /** Mantiene vivo el flujo de estado: sin colector no llegan los cambios. */
    private fun TestScope.recolectar(viewModel: RoutesViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }
}
