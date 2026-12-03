package com.usipipo.vpn.data

import com.usipipo.vpn.diagnostics.AppLog
import com.usipipo.vpn.settings.AppSettings
import java.net.Inet4Address
import java.net.InetAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lee un `.conf` guardado y lo deja listo para el túnel.
 *
 * Es el único punto donde se inyectan los ajustes globales (bloqueo de anuncios, rutas
 * y apps excluidas): los sitios que leen el `.conf` antes de pasarlo al túnel usan este
 * lector en lugar de `ConfigStore`.
 */
class ConfigTextReader(
    private val store: ConfigStore,
    private val appSettings: AppSettings,
    /**
     * Paquetes instalados en el dispositivo. `null` significa que no se pueden
     * consultar: en ese caso no se poda nada de la lista guardada.
     */
    private val installedPackages: (() -> Set<String>?)? = null,
    /** Direcciones IPv4 de un dominio de las rutas. Bloqueante: se llama fuera del hilo principal. */
    private val resolveHost: (String) -> List<String> = ::resolveSystem,
) {

    /**
     * Texto del `.conf` con los ajustes globales inyectados.
     *
     * Devuelve `null` si el `.conf` no existe. Los paquetes de la lista que ya no
     * estén instalados se quitan de la lista guardada, para no dejar basura.
     */
    suspend fun readForTunnel(configId: String): String? {
        val text = store.readText(configId) ?: return null
        var excluidas = ExcludedAppsConfig.decode(appSettings.excludedApps)
        installedPackages?.invoke()?.let { instalados ->
            val vivas = ExcludedAppsConfig.keepInstalled(excluidas, instalados)
            if (vivas != excluidas) {
                appSettings.excludedApps = ExcludedAppsConfig.encode(vivas)
                excluidas = vivas
            }
        }

        // Primero el DNS y luego las rutas: en modo "solo" las rutas leen el DNS ya definitivo.
        val conAnuncios = AdBlockConfig.inject(text, AdBlockPreset.fromKey(appSettings.adBlockPreset))
        val conRutas = withContext(Dispatchers.IO) {
            RoutesConfig.inject(
                configText = conAnuncios,
                mode = RoutesConfig.Mode.fromKey(appSettings.routesMode),
                entries = RoutesConfig.decode(appSettings.routesEntries),
                resolve = resolveHost,
                onSkipped = { AppLog.w("Rutas", "$it destino(s) sin resolver omitidos") },
            )
        }
        return ExcludedAppsConfig.inject(conRutas, excluidas)
    }
}

private fun resolveSystem(host: String): List<String> =
    InetAddress.getAllByName(host).filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress }
