package com.usipipo.vpn.data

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
