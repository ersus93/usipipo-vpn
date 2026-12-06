# Handoff: rediseño visual de la barra inferior y los iconos

> Rama: `feat/ui-nav-iconos-material` (desde `main` en `v0.8.0`, `6b423b1`)
> Fecha: 2026-12-05. Estado: **auditoría hecha, implementación por fases (ver tabla)**.
> Otro agente puede continuar desde aquí sin contexto previo.

## Objetivo

Mejorar lo visual de la app (Kotlin + Compose, Material 3): rehacer el estilo de la **barra inferior** y de los **iconos** en general tomando como referencia las capturas de la app "Portal Usuario" (INNOVAPPSOFT) y corregir los estilos que **no se acoplan al sistema**.

Lo que se ve en la referencia y se quiere copiar:

- Barra inferior con **píldora** tonal detrás del icono activo, **etiqueta siempre visible**, icono **contorno** en inactivo y **relleno** en activo.
- Iconos de **contorno redondeado** (trazo ~2 dp, puntas redondas), todos con la misma geometría.
- Ajustes en **tarjetas agrupadas** con esquinas grandes, **encabezados de sección** en color de acento, interruptores con **icono dentro del pulgar** (check).

## Reglas del repo (leer `AGENTS.md` y `CODING_STANDARDS.md`)

- Esta máquina es **solo de escritura**: no instalar ni ejecutar Gradle/JDK/SDK. **Verifica la CI de GitHub** (`android-ci.yml`).
- No inventar APIs: si no está visto en el repo o en documentación, no se escribe. Los APIs de Material usados abajo ya compilan en este repo.
- Commits en español, convencionales, uno por cambio lógico. No tocar `tunnel/`.
- Colores siempre desde `MaterialTheme.colorScheme` o `LocalBottomBarColors`; nada de hex en pantallas.
- Skills de trabajo: ponytail (cambio mínimo), karpathy-guidelines, kotlin-review/patterns, ui-ux-pro-max. `motion-advanced` es de React: **no aplica** a Compose.

## Hallazgos de la auditoría (ordenados por importancia)

| # | Hallazgo | Dónde | Efecto |
|---|----------|-------|--------|
| 1 | La barra no tiene **etiquetas** y el indicador es `Color.Transparent` | `ui/components/UsipipoBottomBar.kt` | Solo iconos, sin píldora. No se parece a la referencia y es menos accesible |
| 2 | Cada pestaña tiene **un solo icono relleno**, sin par contorno/relleno | `ui/nav/MainTab.kt`, `res/drawable/ic_nav_*.xml` | No se puede mostrar estado activo con forma, solo con color |
| 3 | Los vectores son **polilíneas** (cientos de segmentos `L`), no curvas, con `#FFFFFFFF` fijo | `res/drawable/ic_nav_home.xml` y el resto del set | Bordes facetados al escalar; estilos distintos entre iconos |
| 4 | `enableEdgeToEdge()` sin estilo: los iconos de barra de estado/navegación siguen al **sistema**, pero el tema de la app puede ser distinto (`ThemeMode`) | `MainActivity.kt:18` | Con tema oscuro forzado y sistema claro, los iconos de la barra de estado se ven oscuros sobre fondo oscuro |
| 5 | `Theme.Usipipo` hereda de `android:Theme.Material.Light.NoActionBar` (claro) y `values-night/themes.xml` hereda del oscuro: **la ventana sigue al sistema, no al `ThemeMode` de la app** (la nota inicial de que faltaba `values-night/themes.xml` era un error: existe). Solo se nota en el arranque y no se toca |
| 6 | El `ColorScheme` solo define unos pocos tokens; **`surfaceContainer*` y `secondaryContainer` quedan en el valor base de Material** (tonos morados/grises) | `ui/theme/Theme.kt` (`colorScheme()`) | `AlertDialog` (x9), `Switch` (x7), menús usan tonos que no son de la paleta |
| 7 | `BottomBarColors` ignora `bottomBarInactiveLabel` (el token existe) | `Theme.kt` `bottomBarColors()` | Hoy coincide con `inactive` en las 6 paletas, pero es deuda |
| 8 | `SettingsRow` usa `Icon` sin tinte propio y sin contenedor; el hub es una lista plana | `ui/settings/components/SettingsRow.kt`, `SettingsScreen.kt` | No tiene el aspecto de tarjetas agrupadas de la referencia |
| 9 | `Switch(... onCheckedChange = null)` sin `thumbContent` | 7 pantallas de Ajustes/Diagnóstico | Sin icono check en el pulgar |
| 10 | Radios de esquina mezclados: 20 dp (x6), 14, 12, 10, 6 | `RoundedCornerShape(` en `ui/` | Falta una escala de formas en el tema |

Contraste medido (WCAG, icono activo `bottomBarActive` sobre `primaryContainer`):
AzulNoche claro 5.14 · oscuro 6.50 · Verde claro **4.25** · oscuro 6.19 · Ámbar claro **2.59 (falla)** · oscuro 4.34.
**Decisión:** el icono y la etiqueta activos usan `onPrimaryContainer` (contraste alto en las 6 paletas) y la píldora usa `primaryContainer`. El color de marca queda en la píldora.

## Plan por fases

| Fase | Contenido | Commit sugerido | Estado |
|------|-----------|-----------------|--------|
| 0 | Auditoría + este documento | `docs: plan y handoff del rediseño de barra e iconos` | hecho |
| 1 | Iconos de navegación nuevos: 4 pestañas x (contorno, relleno), curvas reales, 24 dp | `feat(ui): iconos de navegación en contorno y relleno` | hecho (commit 9331a46). Ajustado a las reglas de `IconSetStyleTest`: trazo 1.75, `fillColor` en todo `<path>`, puntos de Perfiles como círculos rellenos. El test pasó de esperar 3 a 2 trazos en `ic_nav_profiles` |
| 2 | Barra inferior: píldora `primaryContainer`, etiqueta visible, icono contorno/relleno según selección, colores de `onPrimaryContainer` | `feat(ui): barra inferior con píldora y etiquetas` | hecho, **sin CI aún**. Se quitó el `CompositionLocalProvider` manual (era del ajuste de colores del mockup, no un arreglo de tinte). `bottomBarActive`/`activeLabel` quedan sin uso en la barra (deuda; los usa `PaletteVariantTest`) |
| 3 | Sistema: `SystemBarStyle` según el tema de la app y tokens `surfaceContainer*`/`secondaryContainer` en `colorScheme()` (`values-night` ya existía, ver hallazgo 5) | `fix(ui): acopla barras del sistema y tokens de superficie al tema` | hecho, **sin CI aún**. `SystemBarStyle.auto(...)` y `surfaceContainer*` escritos sin compilar |
| 4 | Iconos de Ajustes (11 del hub) con el mismo trazo; `SettingsRow` en tarjetas agrupadas con encabezados | `feat(ui): ajustes en tarjetas con iconos de contorno` | pendiente |
| 5 | `Switch` con check en el pulgar (componente compartido) y escala de formas | `feat(ui): interruptores con icono y escala de formas` | pendiente |

Cada fase debe quedar en verde en la CI antes de pasar a la siguiente.

## Cómo está hecha la fase 1 (para repetirla)

Los iconos se generan con un script de Python que escribe a la vez el `VectorDrawable` y un SVG con **la misma** `pathData` (la sintaxis es compatible), y se renderiza a PNG para revisar el aspecto sin Android Studio. Convención de nombres: `ic_nav_<x>.xml` (contorno) y `ic_nav_<x>_filled.xml` (relleno). El borrado de `ic_nav_diagnostics.xml` (sin uso) es decisión aparte: antes, `grep` de la referencia en todo el árbol.

## Qué NO verificado

- Nada se compiló ni se probó en local (por regla del repo). La CI manda.
- `SystemBarStyle.auto(...)` y `Switch(thumbContent = ...)` se escriben de memoria de la documentación oficial; si la CI falla ahí, mirar la firma real en la versión de `activity-compose 1.10.1` y de `material3` del BOM `2026.08.00`.

## Pregunta abierta para Ersus

- ¿Quieres además **color dinámico** (Material You, sigue el fondo de pantalla en Android 12+) como una paleta más? La referencia parece usarlo. No se implementa sin confirmarlo: cambia la identidad de marca.

## Memoria

- Buscar con `claude-mem:mem-search`: "uspvpn barra inferior iconos", "feat/ui-nav-iconos-material".
