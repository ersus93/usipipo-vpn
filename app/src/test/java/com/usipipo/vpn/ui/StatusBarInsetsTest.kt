package com.usipipo.vpn.ui

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * La app dibuja de borde a borde (`enableEdgeToEdge`): una pantalla que pinta `AppHeader()` sin
 * reservar la barra de estado deja el reloj y los iconos del sistema encima del logo (paso en
 * Ajustes). No se puede assertar sobre insets desde un test de JVM, asi que se lee el codigo
 * fuente, igual que `SwitchStyleTest`.
 */
class StatusBarInsetsTest {

    @Test
    fun `toda pantalla con AppHeader reserva la barra de estado`() {
        val infractores = File(FUENTES).walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "AppHeader.kt" }
            .map { it to it.readText() }
            .filter { (_, texto) -> USA_APP_HEADER.containsMatchIn(texto) }
            .filterNot { (_, texto) -> RESERVA_BARRA.containsMatchIn(texto) }
            .map { (archivo, _) -> archivo.name }
            .toList()
        assertTrue(
            "usa AppHeader() sin WindowInsets.statusBars ni statusBarsPadding(): $infractores",
            infractores.isEmpty(),
        )
    }

    @Test
    fun `hay pantallas con AppHeader que comprobar`() {
        // Si se renombrara AppHeader, el test de arriba no encontraria nada y pasaria en
        // falso.
        val usos = File(FUENTES).walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "AppHeader.kt" }
            .count { USA_APP_HEADER.containsMatchIn(it.readText()) }
        assertTrue("no se encuentra ningun uso de AppHeader() en $FUENTES", usos > 0)
    }

    private companion object {
        const val FUENTES = "src/main/java/com/usipipo/vpn/ui"

        /** Llamada `AppHeader(` que no es parte de otro nombre. */
        val USA_APP_HEADER = Regex("(?<![A-Za-z0-9_])AppHeader\\(")

        val RESERVA_BARRA = Regex("WindowInsets\\.statusBars|statusBarsPadding\\(")
    }
}
