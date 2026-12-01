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

/**
 * Prepara el texto de un `.conf` justo antes de pasarlo al túnel: sustituye el `DNS` de
 * su `[Interface]` por el del bloqueador elegido.
 *
 * El `.conf` guardado en disco no se modifica nunca: esto solo altera la copia que se
 * lee. Con el bloqueo desactivado, o si el `.conf` no tiene `[Interface]`, el texto se
 * devuelve tal cual.
 */
object AdBlockConfig {

    fun inject(configText: String, preset: AdBlockPreset): String {
        if (preset == AdBlockPreset.Off) return configText
        if (!INTERFACE.containsMatchIn(configText)) return configText

        val linea = "DNS = ${preset.servers.joinToString(", ")}"
        if (!DNS_LINE.containsMatchIn(configText)) {
            // Sin línea previa: se cuela justo debajo de la cabecera [Interface].
            return INTERFACE.replace(configText) { "${it.value}\n$linea" }
        }

        // La primera línea lleva el valor nuevo; las demás se quitan para que quede una.
        var primera = true
        return DNS_LINE.replace(configText) {
            if (primera) {
                primera = false
                linea + it.groupValues[1]
            } else {
                ""
            }
        }
    }

    private val INTERFACE = Regex("(?im)^[ \\t]*\\[Interface\\][ \\t]*$")
    private val DNS_LINE = Regex("(?im)^[ \\t]*DNS[ \\t]*=[^\\r\\n]*(\\r?\\n)?")
}
