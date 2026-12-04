package com.usipipo.vpn.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bloqueo de anuncios: el `DNS =` del `.conf` apunta al resolutor con filtro elegido. */
class AdBlockConfigTest {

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

    @Test
    fun `desactivado deja el texto como esta`() {
        assertEquals(conf, AdBlockConfig.inject(conf, AdBlockPreset.Off))
    }

    @Test
    fun `AdGuard sustituye el DNS del perfil`() {
        val texto = AdBlockConfig.inject(conf, AdBlockPreset.AdGuard)

        assertEquals(conf.replace("DNS = 1.1.1.1", "DNS = 94.140.14.14, 94.140.15.15"), texto)
    }

    @Test
    fun `AdGuard familia usa sus propios servidores`() {
        val texto = AdBlockConfig.inject(conf, AdBlockPreset.AdGuardFamily)

        assertEquals(conf.replace("DNS = 1.1.1.1", "DNS = 94.140.14.15, 94.140.15.16"), texto)
    }

    @Test
    fun `sin linea DNS se añade bajo Interface`() {
        val sinDns = conf.replace("DNS = 1.1.1.1\n", "")

        val texto = AdBlockConfig.inject(sinDns, AdBlockPreset.AdGuard)

        assertEquals("DNS = 94.140.14.14, 94.140.15.15", texto.lines()[1])
        assertEquals(1, texto.lines().count { it.startsWith("DNS") })
    }

    @Test
    fun `varias lineas DNS quedan en una`() {
        val variasDns = conf.replace("DNS = 1.1.1.1", "DNS = 1.1.1.1\nDNS = 8.8.8.8")

        val texto = AdBlockConfig.inject(variasDns, AdBlockPreset.AdGuard)

        assertEquals(1, texto.lines().count { it.startsWith("DNS") })
    }

    @Test
    fun `un conf sin Interface no se toca`() {
        val sinInterface = "[Peer]\nPublicKey = x\nAllowedIPs = 0.0.0.0/0"

        assertEquals(sinInterface, AdBlockConfig.inject(sinInterface, AdBlockPreset.AdGuard))
    }

    @Test
    fun `los servidores de cada ajuste son direcciones IPv4 validas`() {
        AdBlockPreset.entries.forEach { preset ->
            preset.servers.forEach { assertTrue("'$it' no es IPv4", Cidr.parse(it) != null) }
        }
    }

    @Test
    fun `una clave desconocida es desactivado`() {
        assertEquals(AdBlockPreset.Off, AdBlockPreset.fromKey("raro"))
        assertEquals(AdBlockPreset.Off, AdBlockPreset.fromKey(null))
        assertEquals(AdBlockPreset.AdGuardFamily, AdBlockPreset.fromKey("adguard_family"))
    }
}
