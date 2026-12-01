package com.usipipo.vpn.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rutas: validación de destinos y reescritura del `AllowedIPs` del `.conf`. */
class RoutesConfigTest {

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

    private val sinResolver: (String) -> List<String> = { emptyList() }

    private fun allowedIps(texto: String): String =
        texto.lines().first { it.startsWith("AllowedIPs") }.substringAfter("=").trim()

    // --- inyección ---

    @Test
    fun `todo menos nada deja el texto como esta`() {
        val texto = RoutesConfig.inject(conf, RoutesConfig.Mode.AllExcept, emptyList(), sinResolver)

        assertEquals(conf, texto)
    }

    @Test
    fun `todo menos un bloque reescribe solo la linea AllowedIPs`() {
        val texto = RoutesConfig.inject(conf, RoutesConfig.Mode.AllExcept, listOf("10.0.0.0/8"), sinResolver)

        assertEquals(
            conf.replace(
                "AllowedIPs = 0.0.0.0/0",
                "AllowedIPs = 0.0.0.0/5, 8.0.0.0/7, 11.0.0.0/8, 12.0.0.0/6, 16.0.0.0/4, 32.0.0.0/3, 64.0.0.0/2, 128.0.0.0/1",
            ),
            texto,
        )
    }

    @Test
    fun `un dominio se resuelve y sus IP quedan fuera`() {
        val resolver: (String) -> List<String> = { listOf("203.0.113.7", "203.0.113.8") }

        val texto = RoutesConfig.inject(conf, RoutesConfig.Mode.AllExcept, listOf("ejemplo.com"), resolver)

        val esperado = SplitTunnel.without(
            listOf(Cidr.parse("0.0.0.0/0")!!),
            listOf(Cidr.parse("203.0.113.7")!!, Cidr.parse("203.0.113.8")!!),
        )
        assertEquals(SplitTunnel.toAllowedIps(esperado), allowedIps(texto))
    }

    @Test
    fun `solo estos destinos incluye tambien el DNS del tunel`() {
        val texto = RoutesConfig.inject(conf, RoutesConfig.Mode.Only, listOf("203.0.113.0/24"), sinResolver)

        // Sin la ruta al DNS (1.1.1.1) las consultas no entrarían al túnel.
        assertEquals("1.1.1.1/32, 203.0.113.0/24", allowedIps(texto))
    }

    @Test
    fun `solo estos destinos sin ninguno resoluble no toca el texto`() {
        val avisos = mutableListOf<Int>()

        val texto = RoutesConfig.inject(
            conf, RoutesConfig.Mode.Only, listOf("caido.example"), sinResolver, onSkipped = { avisos += it },
        )

        assertEquals(conf, texto)
        assertEquals(listOf(1), avisos)
    }

    @Test
    fun `un dominio que no resuelve se omite y el resto se aplica`() {
        val avisos = mutableListOf<Int>()
        val resolver: (String) -> List<String> = { if (it == "bueno.example") listOf("203.0.113.7") else emptyList() }

        val texto = RoutesConfig.inject(
            conf, RoutesConfig.Mode.Only, listOf("caido.example", "bueno.example"), resolver, onSkipped = { avisos += it },
        )

        assertEquals("1.1.1.1/32, 203.0.113.7/32", allowedIps(texto))
        assertEquals(listOf(1), avisos)
    }

    @Test
    fun `el IPv6 se conserva al excluir y se descarta al limitar`() {
        val conIpv6 = conf.replace("AllowedIPs = 0.0.0.0/0", "AllowedIPs = 0.0.0.0/0, ::/0")

        val excluyendo = RoutesConfig.inject(conIpv6, RoutesConfig.Mode.AllExcept, listOf("10.0.0.0/8"), sinResolver)
        val limitando = RoutesConfig.inject(conIpv6, RoutesConfig.Mode.Only, listOf("203.0.113.0/24"), sinResolver)

        assertTrue(allowedIps(excluyendo).endsWith(", ::/0"))
        assertFalse(allowedIps(limitando).contains(":"))
    }

    @Test
    fun `un perfil ya restringido solo pierde lo excluido`() {
        val restringido = conf.replace("AllowedIPs = 0.0.0.0/0", "AllowedIPs = 10.0.0.0/24")

        val texto = RoutesConfig.inject(restringido, RoutesConfig.Mode.AllExcept, listOf("10.0.0.0/25"), sinResolver)

        assertEquals("10.0.0.128/25", allowedIps(texto))
    }

    @Test
    fun `varias lineas AllowedIPs se funden en una`() {
        val repartido = conf.replace("AllowedIPs = 0.0.0.0/0", "AllowedIPs = 0.0.0.0/1\nAllowedIPs = 128.0.0.0/1")

        val texto = RoutesConfig.inject(repartido, RoutesConfig.Mode.AllExcept, listOf("10.0.0.0/8"), sinResolver)

        assertEquals(1, texto.lines().count { it.startsWith("AllowedIPs") })
        assertTrue(allowedIps(texto).contains("128.0.0.0/1"))
    }

    @Test
    fun `un conf con dos peers no se toca`() {
        val dosPeers = conf + "\n\n[Peer]\nPublicKey = otra\nAllowedIPs = 10.9.0.0/16"

        val texto = RoutesConfig.inject(dosPeers, RoutesConfig.Mode.AllExcept, listOf("10.0.0.0/8"), sinResolver)

        assertEquals(dosPeers, texto)
    }

    @Test
    fun `un conf sin AllowedIPs no se toca`() {
        val sin = conf.replace("AllowedIPs = 0.0.0.0/0\n", "")

        val texto = RoutesConfig.inject(sin, RoutesConfig.Mode.AllExcept, listOf("10.0.0.0/8"), sinResolver)

        assertEquals(sin, texto)
    }

    @Test
    fun `un AllowedIPs que no se entiende no se toca`() {
        val raro = conf.replace("AllowedIPs = 0.0.0.0/0", "AllowedIPs = lo-que-sea")

        val texto = RoutesConfig.inject(raro, RoutesConfig.Mode.AllExcept, listOf("10.0.0.0/8"), sinResolver)

        assertEquals(raro, texto)
    }

    @Test
    fun `se respetan los saltos de linea del conf`() {
        val crlf = conf.replace("\n", "\r\n")

        val texto = RoutesConfig.inject(crlf, RoutesConfig.Mode.AllExcept, listOf("10.0.0.0/8"), sinResolver)

        assertFalse(texto.contains("\n\n\n"))
        assertTrue(texto.contains("128.0.0.0/1\r\n"))
    }

    // --- validación y guardado ---

    @Test
    fun `dominios IP y CIDR son destinos validos`() {
        listOf("ejemplo.com", "Sub.Ejemplo.COM", "203.0.113.7", "10.0.0.0/8", "xn--bcher-kva.example")
            .forEach { assertTrue("'$it' debería valer", RoutesConfig.isValid(it)) }
    }

    @Test
    fun `lo demas no es un destino valido`() {
        listOf("", "localhost", "1.2.3", "no es valido", "-a.com", "a_b.com", "a..com", "http://ejemplo.com", "1.2.3.4/40")
            .forEach { assertFalse("'$it' no debería valer", RoutesConfig.isValid(it)) }
    }

    @Test
    fun `guardar limpia espacios mayusculas repetidos e invalidos`() {
        val guardado = RoutesConfig.encode(listOf(" Ejemplo.com ", "ejemplo.com", "10.0.0.0/8", "basura!", ""))

        assertEquals("ejemplo.com,10.0.0.0/8", guardado)
        assertEquals(listOf("ejemplo.com", "10.0.0.0/8"), RoutesConfig.decode(guardado))
    }

    @Test
    fun `un texto vacio es una lista vacia`() {
        assertEquals(emptyList<String>(), RoutesConfig.decode(""))
        assertEquals(emptyList<String>(), RoutesConfig.decode("  "))
    }

    @Test
    fun `un modo desconocido es todo menos`() {
        assertEquals(RoutesConfig.Mode.AllExcept, RoutesConfig.Mode.fromKey("raro"))
        assertEquals(RoutesConfig.Mode.AllExcept, RoutesConfig.Mode.fromKey(null))
        assertEquals(RoutesConfig.Mode.Only, RoutesConfig.Mode.fromKey("only"))
    }
}
