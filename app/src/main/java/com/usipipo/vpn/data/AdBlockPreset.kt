package com.usipipo.vpn.data

/**
 * Resolutor DNS con filtro de anuncios y rastreadores que usa el túnel.
 *
 * shortcut: en Android el túnel es el de WireGuard y no hay un resolutor local donde
 * aplicar listas como en Windows, así que el bloqueo es un DNS filtrado público. Si
 * algún día se quieren listas propias, esto pasa a ser un tercer ajuste con servidores
 * a medida.
 */
enum class AdBlockPreset(val key: String, val servers: List<String>) {
    /** Sin bloqueo: se respeta el `DNS` del perfil. */
    Off("off", emptyList()),

    /** Anuncios, rastreadores y dominios maliciosos. */
    AdGuard("adguard", listOf("94.140.14.14", "94.140.15.15")),

    /** Lo anterior más contenido para adultos. */
    AdGuardFamily("adguard_family", listOf("94.140.14.15", "94.140.15.16")),
    ;

    companion object {
        fun fromKey(key: String?): AdBlockPreset = entries.firstOrNull { it.key == key } ?: Off
    }
}
