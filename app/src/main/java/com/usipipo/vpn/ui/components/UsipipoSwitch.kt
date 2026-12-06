package com.usipipo.vpn.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.usipipo.vpn.R

/**
 * Interruptor solo visual de las filas de Ajustes: la fila entera gestiona el toque (por
 * accesibilidad), así que no recibe `onCheckedChange`. Con el interruptor activo muestra un
 * check en el pulgar, para que el estado no dependa solo del color.
 */
@Composable
fun UsipipoSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        modifier = modifier,
        enabled = enabled,
        thumbContent = if (checked) {
            {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            }
        } else {
            null
        },
    )
}
