package com.usipipo.vpn.data

import com.usipipo.vpn.settings.AppSettings
import com.usipipo.vpn.settings.FakeSharedPreferences
import com.usipipo.vpn.ui.home.FakeConfigStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Lector del `.conf` listo para el túnel: rutas y bloqueo de anuncios. */
class ConfigTextReaderRoutesTest {

    private val conf = """
        [Interface]
        PrivateKey = c1X3i1SeWVfHBDEYVA7IwJ4KiIb5OY5jgobosZdvtys=
        Address = 10.0.0.2/32
        DNS = 1.1.1.1

        [Peer]
        PublicKey = LvgFZ6NZXTEL5/jc4CXF2zCMcXa3nrSIM8b/r/+8kt0=
        AllowedIPs = 0.0.0.0/0
        Endpoint = 1.2.3.4:51820
    """.trimIndent()

    private val settings = AppSettings(FakeSharedPreferences())

    private fun reader(resolve: (String) -> List<String> = { emptyList() }) = ConfigTextReader(
        store = FakeConfigStore(texts = mapOf("cfg" to conf)),
        appSettings = settings,
        installedPackages = { null },
        resolveHost = resolve,
    )

    @Test
    fun `con los ajustes por defecto el texto no cambia`() = runTest {
        assertEquals(conf, reader().readForTunnel("cfg"))
    }

    @Test
    fun `las rutas guardadas se aplican al leer`() = runTest {
        settings.routesMode = "all_except"
        settings.routesEntries = "10.0.0.0/8"

        val texto = reader().readForTunnel("cfg")

        assertEquals(
            "AllowedIPs = 0.0.0.0/5, 8.0.0.0/7, 11.0.0.0/8, 12.0.0.0/6, 16.0.0.0/4, 32.0.0.0/3, 64.0.0.0/2, 128.0.0.0/1",
            texto?.lines()?.first { it.startsWith("AllowedIPs") },
        )
    }

    @Test
    fun `el bloqueo de anuncios cambia el DNS`() = runTest {
        settings.adBlockPreset = "adguard"

        val texto = reader().readForTunnel("cfg")

        assertEquals("DNS = 94.140.14.14, 94.140.15.15", texto?.lines()?.first { it.startsWith("DNS") })
    }

    @Test
    fun `en modo solo el DNS del bloqueador tambien entra al tunel`() = runTest {
        settings.adBlockPreset = "adguard"
        settings.routesMode = "only"
        settings.routesEntries = "203.0.113.0/24"

        val texto = reader().readForTunnel("cfg")

        assertEquals(
            "AllowedIPs = 94.140.14.14/32, 94.140.15.15/32, 203.0.113.0/24",
            texto?.lines()?.first { it.startsWith("AllowedIPs") },
        )
    }

    @Test
    fun `los dominios se resuelven con el resolvedor recibido`() = runTest {
        settings.routesMode = "only"
        settings.routesEntries = "ejemplo.com"

        val texto = reader(resolve = { listOf("203.0.113.7") }).readForTunnel("cfg")

        assertEquals(
            "AllowedIPs = 1.1.1.1/32, 203.0.113.7/32",
            texto?.lines()?.first { it.startsWith("AllowedIPs") },
        )
    }

    @Test
    fun `un resolvedor que falla no impide conectar`() = runTest {
        settings.routesMode = "only"
        settings.routesEntries = "ejemplo.com"

        val texto = reader(resolve = { throw java.net.UnknownHostException(it) }).readForTunnel("cfg")

        assertEquals(conf, texto)
    }
}
