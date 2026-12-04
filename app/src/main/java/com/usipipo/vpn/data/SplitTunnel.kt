package com.usipipo.vpn.data

/**
 * Calcula el `AllowedIPs` de WireGuard para el túnel dividido: la tabla de rutas del
 * túnel es la única forma nativa de que solo parte del tráfico pase por la VPN.
 *
 * shortcut: cada destino excluido parte los bloques en hasta 32 trozos; con muchas
 * IPs excluidas la lista crece (unos cientos de entradas son aceptables), ampliar
 * agrupando bloques vecinos si algún usuario llega a miles.
 */
object SplitTunnel {

    /** Quita [excluded] de cada bloque de [blocks]. Resultado ordenado y sin repetidos. */
    fun without(blocks: List<Cidr>, excluded: Collection<Cidr>): List<Cidr> {
        var result = blocks
        for (excluida in excluded.distinct()) {
            result = result.flatMap { subtract(it, excluida) }
        }
        return result.distinct().sortedWith(ORDER)
    }

    /** Solo estos destinos van por la VPN. */
    fun only(included: Collection<Cidr>): List<Cidr> = included.distinct().sortedWith(ORDER)

    fun toAllowedIps(blocks: List<Cidr>): String = blocks.joinToString(", ")

    private val ORDER = compareBy<Cidr>({ it.address }, { it.prefix })

    private fun subtract(block: Cidr, excluded: Cidr): List<Cidr> {
        if (excluded.contains(block)) return emptyList() // el bloque entero se excluye
        if (!block.contains(excluded)) return listOf(block) // sin solape

        // El excluido está dentro: se parte en dos mitades y se sigue por cada una.
        val next = block.prefix + 1
        val low = Cidr(block.address, next)
        val high = Cidr(block.address or (1L shl (32 - next)), next)
        return subtract(low, excluded) + subtract(high, excluded)
    }
}
