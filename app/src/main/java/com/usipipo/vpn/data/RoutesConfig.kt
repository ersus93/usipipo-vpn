package com.usipipo.vpn.data

import java.io.IOException

/**
 * Prepara el texto de un `.conf` justo antes de pasarlo al túnel: reescribe el
 * `AllowedIPs` de su `[Peer]` según las rutas elegidas (túnel dividido).
 *
 * El `.conf` guardado en disco no se modifica nunca: esto solo altera la copia que se
 * lee. Ante cualquier duda (conf de varios peers, `AllowedIPs` ilegible, ningún destino
 * resoluble) se devuelve el texto tal cual: se prefiere conectar con todo el tráfico por
 * la VPN antes que no conectar.
 *
 * shortcut: los dominios se resuelven una sola vez al conectar; una CDN que cambie de IP
 * puede escapar de la regla hasta reconectar. El endpoint del servidor no se excluye
 * como en Windows: aquí WireGuard protege su socket y no puede entrar en su propio túnel.
 * En modo "solo" solo entran al túnel los DNS del perfil que son IP; un DNS por nombre
 * queda fuera y sus consultas salen sin túnel.
 */
object RoutesConfig {

    enum class Mode(val key: String) {
        /** Todo el tráfico por la VPN excepto los destinos indicados. */
        AllExcept("all_except"),

        /** Solo los destinos indicados van por la VPN. */
        Only("only");

        companion object {
            fun fromKey(key: String?): Mode = entries.firstOrNull { it.key == key } ?: AllExcept
        }
    }

    /**
     * Devuelve [configText] con el `AllowedIPs` calculado.
     *
     * - [entries]: dominios, IPv4 o CIDR. Un dominio que no resuelve se omite y se avisa
     *   con el número de omitidos en [onSkipped] (nunca con los nombres: son datos del usuario).
     * - En modo [Mode.Only] el DNS del `.conf` entra también al túnel, o las consultas no llegarían.
     */
    fun inject(
        configText: String,
        mode: Mode,
        entries: List<String>,
        resolve: (String) -> List<String>,
        onSkipped: (Int) -> Unit = {},
    ): String {
        if (mode == Mode.AllExcept && entries.isEmpty()) return configText
        if (PEER.findAll(configText).count() != 1) return configText
        val lineas = ALLOWED_IPS.findAll(configText).toList()
        if (lineas.isEmpty()) return configText

        // Lo que el perfil ya permite: IPv4 como bloques, IPv6 tal cual.
        val base = mutableListOf<Cidr>()
        val ipv6 = mutableListOf<String>()
        for (valor in lineas.flatMap { it.groupValues[1].split(',') }.map { it.trim() }.filter { it.isNotEmpty() }) {
            if (':' in valor) ipv6 += valor else base += Cidr.parse(valor) ?: return configText
        }

        var omitidos = 0
        val elegidos = entries.map { it.trim() }.flatMap { entrada ->
            val bloques = Cidr.parse(entrada)?.let { listOf(it) } ?: resolveOrEmpty(entrada, resolve)
            if (bloques.isEmpty()) omitidos++
            bloques
        }
        if (omitidos > 0) onSkipped(omitidos)
        if (elegidos.isEmpty()) return configText

        val nuevos = when (mode) {
            Mode.AllExcept -> SplitTunnel.without(base, elegidos).map(Cidr::toString) + ipv6
            Mode.Only -> SplitTunnel.only(elegidos + dnsServers(configText)).map(Cidr::toString)
        }
        if (nuevos.isEmpty()) return configText

        // La primera línea lleva el valor nuevo; las demás (WireGuard admite varias) se quitan.
        val linea = "AllowedIPs = ${nuevos.joinToString(", ")}"
        var primera = true
        return ALLOWED_IPS.replace(configText) {
            if (primera) {
                primera = false
                linea
            } else {
                ""
            }
        }
    }

    /** Dominio, IPv4 o bloque CIDR. */
    fun isValid(entry: String): Boolean {
        val texto = entry.trim().lowercase()
        return Cidr.parse(texto) != null || DOMAIN.matches(texto)
    }

    /** Texto que se guarda en `routes_entries`. */
    fun encode(entries: List<String>): String = normalize(entries).joinToString(",")

    /** Lista que representa el texto guardado en `routes_entries`. */
    fun decode(text: String): List<String> = normalize(text.split(','))

    /** Sin huecos, en minúsculas, sin repetidos ni inválidos; se conserva el orden de alta. */
    private fun normalize(entries: List<String>): List<String> =
        entries.map { it.trim().lowercase() }.filter { it.isNotEmpty() && isValid(it) }.distinct()

    private fun resolveOrEmpty(host: String, resolve: (String) -> List<String>): List<Cidr> =
        try {
            resolve(host).mapNotNull { Cidr.parse(it) }
        } catch (e: IOException) {
            emptyList()
        }

    private fun dnsServers(configText: String): List<Cidr> =
        DNS_LINE.findAll(configText)
            .flatMap { it.groupValues[1].split(',') }
            .mapNotNull { Cidr.parse(it) }
            .toList()

    private val PEER = Regex("(?im)^[ \\t]*\\[Peer\\][ \\t]*$")
    private val ALLOWED_IPS = Regex("(?im)^[ \\t]*AllowedIPs[ \\t]*=([^\\r\\n]*)$")
    private val DNS_LINE = Regex("(?im)^[ \\t]*DNS[ \\t]*=([^\\r\\n]*)$")

    // Etiquetas de 1 a 63 caracteres sin guion en los extremos; el último tramo empieza por
    // letra, así que una IP mal escrita ("1.2.3") nunca pasa por dominio.
    private val DOMAIN =
        Regex("(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z][a-z0-9-]*[a-z0-9]")
}
