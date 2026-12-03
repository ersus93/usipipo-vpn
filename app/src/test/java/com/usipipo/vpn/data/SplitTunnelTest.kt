package com.usipipo.vpn.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bloques IPv4 y cálculo del `AllowedIPs` del túnel dividido. */
class SplitTunnelTest {

    private fun cidr(text: String): Cidr = Cidr.parse(text)!!

    @Test
    fun `una IP suelta es un bloque de 32 bits`() {
        assertEquals("203.0.113.7/32", cidr("203.0.113.7").toString())
    }

    @Test
    fun `los bits de host se ponen a cero`() {
        assertEquals("10.0.0.0/8", cidr("10.1.2.3/8").toString())
    }

    @Test
    fun `el prefijo cero abarca todo el espacio IPv4`() {
        assertEquals("0.0.0.0/0", cidr("200.1.2.3/0").toString())
    }

    @Test
    fun `lo que no es IPv4 ni CIDR no se interpreta`() {
        listOf(
            "", " ", "256.1.1.1", "1.2.3", "1.2.3.4.5", "1.2.3.4/33", "1.2.3.4/", "1.2.3.4/-1",
            "10.0.0.0/8/8", "a.b.c.d", "ejemplo.com", "::1", "1.2.3.+4",
        ).forEach { assertNull("'$it' no debería ser válido", Cidr.parse(it)) }
    }

    @Test
    fun `un bloque contiene a los suyos y a si mismo`() {
        assertTrue(cidr("10.0.0.0/8").contains(cidr("10.1.0.0/16")))
        assertTrue(cidr("10.0.0.0/8").contains(cidr("10.0.0.0/8")))
        assertTrue(!cidr("10.1.0.0/16").contains(cidr("10.0.0.0/8")))
        assertTrue(!cidr("10.0.0.0/8").contains(cidr("11.0.0.1")))
    }

    @Test
    fun `quitar un bloque de 8 bits a todo el espacio deja ocho trozos`() {
        val resto = SplitTunnel.without(listOf(cidr("0.0.0.0/0")), listOf(cidr("10.0.0.0/8")))

        assertEquals(
            "0.0.0.0/5, 8.0.0.0/7, 11.0.0.0/8, 12.0.0.0/6, 16.0.0.0/4, 32.0.0.0/3, 64.0.0.0/2, 128.0.0.0/1",
            SplitTunnel.toAllowedIps(resto),
        )
    }

    @Test
    fun `quitar una IP de un bloque de 24 bits deja un trozo por prefijo`() {
        val resto = SplitTunnel.without(listOf(cidr("192.168.1.0/24")), listOf(cidr("192.168.1.10")))

        assertEquals(8, resto.size)
        assertTrue(resto.none { it.contains(cidr("192.168.1.10")) })
    }

    @Test
    fun `sin solape el bloque queda igual`() {
        val resto = SplitTunnel.without(listOf(cidr("10.0.0.0/8")), listOf(cidr("192.168.0.0/16")))

        assertEquals(listOf(cidr("10.0.0.0/8")), resto)
    }

    @Test
    fun `excluir el bloque entero lo deja vacio`() {
        val resto = SplitTunnel.without(listOf(cidr("10.0.0.0/8")), listOf(cidr("0.0.0.0/0")))

        assertTrue(resto.isEmpty())
    }

    @Test
    fun `solo ordena y quita repetidos`() {
        val bloques = SplitTunnel.only(listOf(cidr("9.9.9.9"), cidr("1.1.1.1"), cidr("9.9.9.9")))

        assertEquals("1.1.1.1/32, 9.9.9.9/32", SplitTunnel.toAllowedIps(bloques))
    }
}
