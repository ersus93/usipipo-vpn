package com.usipipo.vpn.ui

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Los interruptores de la app se dibujan con `UsipipoSwitch`, que pone el check en el pulgar
 * cuando está activo. Un `Switch(` suelto vuelve al pulgar liso y el estado queda solo en el
 * color. No hay forma de assertar sobre un composable desde un test de JVM, así que se lee el
 * código fuente, igual que `IconSetStyleTest` lee los vectores.
 */
class SwitchStyleTest {

    @Test
    fun `ningun archivo usa Switch directamente salvo UsipipoSwitch`() {
        val infractores = File(FUENTES).walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "UsipipoSwitch.kt" }
            .filter { SWITCH_SUELTO.containsMatchIn(it.readText()) }
            .map { it.name }
            .toList()
        assertTrue(
            "usa Switch( en vez de UsipipoSwitch: $infractores",
            infractores.isEmpty(),
        )
    }

    @Test
    fun `el directorio de fuentes existe`() {
        // Si la ruta dejara de existir, el test de arriba recorreria cero archivos y pasaria
        // en falso.
        assertTrue("no se encuentra $FUENTES", File(FUENTES).isDirectory)
    }

    private companion object {
        const val FUENTES = "src/main/java"

        /** `Switch(` que no es parte de otro nombre (`UsipipoSwitch(`, `MySwitch(`). */
        val SWITCH_SUELTO = Regex("(?<![A-Za-z0-9_])Switch\\(")
    }
}
