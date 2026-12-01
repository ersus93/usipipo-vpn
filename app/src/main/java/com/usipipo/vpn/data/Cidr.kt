package com.usipipo.vpn.data

/**
 * Bloque IPv4 normalizado: los bits de host van a cero.
 *
 * shortcut: solo IPv4. Con rutas personalizadas el tráfico IPv6 del perfil se conserva
 * (modo "todo menos") o queda fuera del túnel (modo "solo"); ampliar si algún servidor lo exige.
 */
class Cidr(address: Long, val prefix: Int) {

    /** Dirección como entero sin signo en un `Long`. */
    val address: Long = address and mask(prefix)

    fun contains(other: Cidr): Boolean =
        prefix <= other.prefix && (other.address and mask(prefix)) == address

    override fun equals(other: Any?): Boolean =
        other is Cidr && address == other.address && prefix == other.prefix

    override fun hashCode(): Int = 31 * address.hashCode() + prefix

    override fun toString(): String =
        "${address shr 24}.${(address shr 16) and 255}.${(address shr 8) and 255}.${address and 255}/$prefix"

    companion object {
        private fun mask(prefix: Int): Long =
            if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL

        /** `a.b.c.d` o `a.b.c.d/n`; `null` si no es IPv4/CIDR (un dominio, por ejemplo). */
        fun parse(text: String): Cidr? {
            val partes = text.trim().split('/')
            if (partes.size > 2) return null

            val octetos = partes[0].split('.')
            if (octetos.size != 4) return null
            var address = 0L
            for (octeto in octetos) {
                if (octeto.isEmpty() || octeto.length > 3 || !octeto.all { it in '0'..'9' }) return null
                val valor = octeto.toInt()
                if (valor > 255) return null
                address = (address shl 8) or valor.toLong()
            }

            var prefix = 32
            if (partes.size == 2) {
                val texto = partes[1]
                if (texto.isEmpty() || texto.length > 2 || !texto.all { it in '0'..'9' }) return null
                prefix = texto.toInt()
                if (prefix > 32) return null
            }
            return Cidr(address, prefix)
        }
    }
}
