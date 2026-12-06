package com.usipipo.vpn.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * `null` = leer el ajuste del sistema; un valor fijo permite previsualizar ambos modos
 * en @Preview y probar el camino reducido sin cambiar ajustes del teléfono.
 */
val LocalReduceMotion = staticCompositionLocalOf<Boolean?> { null }

@Composable
fun rememberReduceMotion(): Boolean {
    LocalReduceMotion.current?.let { return it }
    val context = LocalContext.current
    var reduce by remember { mutableStateOf(systemReducesMotion(context)) }
    // Antes se leia una sola vez: apagar las animaciones del sistema con la app abierta no
    // tenia efecto hasta reiniciarla.
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduce = systemReducesMotion(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer,
        )
        reduce = systemReducesMotion(context)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return reduce
}

private fun systemReducesMotion(context: Context): Boolean =
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f

/**
 * Combina el ajuste de animaciones del usuario con la reducción de movimiento del
 * sistema: si el usuario apaga las animaciones, se apagan aunque el sistema no las
 * reduzca.
 */
fun effectiveReduceMotion(animationsEnabled: Boolean, systemReducesMotion: Boolean): Boolean =
    !animationsEnabled || systemReducesMotion

/** Versión componible de [effectiveReduceMotion]. */
@Composable
fun rememberEffectiveReduceMotion(animationsEnabled: Boolean): Boolean =
    effectiveReduceMotion(animationsEnabled, rememberReduceMotion())
