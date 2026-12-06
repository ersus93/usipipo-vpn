package com.usipipo.vpn.settings

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * SharedPreferences guarda sus listeners con referencia debil: una lambda anonima pasada a
 * `registerOnSharedPreferenceChangeListener` la elimina el recolector y el flujo de cambios
 * deja de emitir (el tema no se aplicaba en vivo hasta reiniciar la app). `FakeSharedPreferences`
 * retiene el listener con referencia fuerte, asi que ningun test de comportamiento lo detecta;
 * se lee el codigo fuente, igual que `SwitchStyleTest`.
 */
class PrefsListenerRetentionTest {

    @Test
    fun `ningun archivo registra un listener de preferencias como lambda anonima`() {
        val infractores = File(FUENTES).walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { LAMBDA_ANONIMA.containsMatchIn(it.readText()) }
            .map { it.name }
            .toList()
        assertTrue(
            "registra un listener anonimo (se pierde con el GC), guardalo en un campo: $infractores",
            infractores.isEmpty(),
        )
    }

    @Test
    fun `AppSettings guarda su listener en un campo`() {
        val fuente = File("$FUENTES/com/usipipo/vpn/settings/AppSettings.kt").readText()
        assertTrue(
            "AppSettings debe declarar un OnSharedPreferenceChangeListener como campo",
            Regex("val\\s+\\w+\\s*=\\s*SharedPreferences\\.OnSharedPreferenceChangeListener").containsMatchIn(fuente),
        )
    }

    @Test
    fun `el directorio de fuentes existe`() {
        // Si la ruta dejara de existir, los tests de arriba recorrerian cero archivos y
        // pasarian en falso.
        assertTrue("no se encuentra $FUENTES", File(FUENTES).isDirectory)
    }

    private companion object {
        const val FUENTES = "src/main/java"

        /** `registerOnSharedPreferenceChangeListener {` o `(...) {`: lambda sin referencia. */
        val LAMBDA_ANONIMA = Regex("registerOnSharedPreferenceChangeListener\\s*(\\([^)]*\\))?\\s*\\{")
    }
}
