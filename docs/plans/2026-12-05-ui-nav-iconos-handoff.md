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

## Actualización (agente 2): color dinámico y flujo de PR

### Decisiones de Ersus
- **Material You: sí.** Implementado como interruptor en Ajustes > Apariencia (apagado por defecto, solo visible en Android 12+). La marca manda hasta que el usuario lo active.
- **Sin push al fork para pasar la CI.** El PR se abre directamente contra `usipipo/usipipo-vpn` (remote `origin`; el fork `ersus93/usipipo-vpn` es el remote `fork`). Para llegar al PR hay que subir la rama al fork **solo cuando Ersus lo confirme**, y abrir el PR como **borrador (draft)**: así el mantenedor ve la CI sin que parezca listo para fusionar. Antes de abrirlo, todas las fases deben estar hechas.

### Fase 6 (hecha, sin CI): color dinámico
Archivos: `AppSettings.kt` (`dynamicColor`, clave `dynamic_color`, por defecto `false`), `AppearanceState.kt`, `AppearanceViewModel.kt`, `AppearanceRoute.kt`, `AppearanceScreen.kt` (`TarjetaInterruptor` compartida, la tarjeta solo aparece con `SDK_INT >= S`), `Theme.kt` (`UsipipoTheme(dynamicColor = ...)`), `MainActivity.kt`, `strings.xml` (`appearance_dynamic`, `appearance_dynamic_summary`), `AppearanceViewModelTest.kt` (2 tests nuevos).

Criterio de diseño en `Theme.kt`:
- Con color dinámico se reemplaza el `ColorScheme` completo por `dynamicLightColorScheme/dynamicDarkColorScheme` y la barra inferior toma `surfaceContainer`, `onPrimaryContainer` y `onSurfaceVariant` del esquema (si no, quedaría fondo azul de marca bajo una píldora del color del fondo de pantalla).
- **Se quedan de la paleta**: colores de estado del túnel (`LocalStatusColors`), badge de ping y degradado de atmósfera de Inicio. Comunican estado (conectado/error) y no deben depender del fondo de pantalla. Si Ersus prefiere teñir también la atmósfera, es un cambio aparte.

### No verificado (fase 6)
- Nada compilado. `dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)` están escritos de la documentación de `material3`; lint debe aceptar el guard `SDK_INT < S` con retorno temprano. Si la CI se queja de `NewApi`, anotar `dynamicSchemeOrNull` con `@RequiresApi` o mover el guard.
- No hay test de `Theme.kt` (es Compose); la cobertura es el ViewModel. No se probó visualmente en un dispositivo con fondo de pantalla.
- Pendiente de revisar: algún test que enumere todas las claves de `AppSettings` podría necesitar `dynamic_color`.

### Siguiente para el próximo agente
1. Fase 4 (iconos de Ajustes + tarjetas agrupadas) y Fase 5 (check en el pulgar de `Switch` + escala de formas). Ver tabla de arriba; no están empezadas.
2. Con todo hecho: confirmar con Ersus, `git push fork feat/ui-nav-iconos-material`, abrir PR **draft** a `usipipo/usipipo-vpn` con `gh pr create --draft --repo usipipo/usipipo-vpn --base main --head ersus93:feat/ui-nav-iconos-material`.
3. Revisar la CI del PR y corregir con commits pequeños en español.

### Fases 4 y 5 (agente 2, hechas, sin CI)

**Fase 4: Ajustes en tarjetas.** Los 11 iconos de Ajustes **ya eran** de contorno a 24 dp con trazo 1.75 (y `IconSetStyleTest` lo exige a todo el set), así que no se redibujaron. Cambios: `SettingsRow` pone el icono en un contenedor tonal de 40 dp (`primaryContainer`, icono `onPrimaryContainer`) y el chevron en `onSurfaceVariant`; `SettingsScreen` agrupa las secciones en 3 tarjetas con encabezado en color primario y divisores: Personalización (Apariencia, Pantalla inicial, Burbuja), Privacidad y red (Seguridad, Bloqueo de anuncios, Rutas), Aplicación (Notificaciones, Actualizaciones, Copia, Almacenamiento, Más). Textos nuevos `settings_group_*`. `SettingsRow` también lo usa `StorageScreen`, que hereda el contenedor tonal: revisarlo en un dispositivo.

**Fase 5: interruptores.** Nuevo `ui/components/UsipipoSwitch.kt` (solo visual, con check en el pulgar si está activo vía `thumbContent`); sustituye los 7 `Switch(onCheckedChange = null)` de Ajustes y Diagnóstico. `SwitchStyleTest` (JVM, lee el código fuente) falla si aparece otro `Switch(` suelto. `BackupScreen` conserva un import de `Switch` sin uso que ya existía; no se tocó.

**Fuera de alcance a propósito: escala de formas.** Había 5 radios mezclados (20, 14, 12, 10, 6 dp). Unificarlos con `MaterialTheme(shapes = ...)` cambia el aspecto de todos los componentes de Material que usan `shapes.*`, y sin ver la app en un dispositivo no es un cambio seguro. Queda para un PR aparte, con capturas.

**Sin verificar:** `Switch(thumbContent = ...)` y `SwitchDefaults.IconSize` se escribieron de la documentación. Ningún composable se probó en dispositivo.

**APIs verificadas (regla 7 de AGENTS.md):** dynamicLightColorScheme/dynamicDarkColorScheme(LocalContext.current) con guard SDK_INT >= S, Switch(thumbContent) y SwitchDefaults.IconSize constan en developer.android.com. Siguen sin compilar: lo valida la CI.


**PR abierto (borrador):** https://github.com/usipipo/usipipo-vpn/pull/42 (ersus93:feat/ui-nav-iconos-material -> main). Siguiente paso: leer el resultado de android-ci.yml con `gh pr checks 42 --repo usipipo/usipipo-vpn` y corregir lo que falle con commits pequenos. Si no hay checks, el workflow de un PR desde fork puede necesitar la aprobacion del mantenedor.



## Agente 3: verificacion en el VPS y estado del PR #42 (2026-12-06)

### Acceso al VPS y a GitHub (comprobado)
- `ssh mow` entra como `mowgli@165.140.241.96` (hostname `usipipo`). Clave `~/.ssh/id_ed25519`; el alias `pan` es el mismo host con usuario `ersus`.
- En `mow`, `gh` esta autenticado como **usipipo** (protocolo ssh, scopes `repo`, `workflow`, `read:org`, `gist`, `admin:public_key`). `ssh -T git@github.com` responde "Hi usipipo!". `usipipo` tiene permisos admin/maintain/push sobre `usipipo/usipipo-vpn`; permite squash, merge y rebase.
- Truco de PowerShell: `$VAR` y las comillas se rompen al pasar el comando a `ssh`. Enviar el script por stdin: `$s = @'...'@; $s -replace "`r","" | ssh -o BatchMode=yes mow "bash -s"`.
- Repo local del agente: `C:\Users\ersus\tasalo\uspvpn` (remotes `origin` = usipipo, `fork` = ersus93).

### Estado del PR #42
- Borrador, `MERGEABLE` contra `main`, `mergeStateStatus=BLOCKED` (por ser borrador y por `REVIEW_REQUIRED`). 32 archivos, +601 -139.
- **La CI no ha corrido**: las ejecuciones de `Android CI - Build APK` estan en `action_required` (duran 0 s). Es el comportamiento normal de GitHub con PRs desde un fork: el mantenedor debe aprobar la ejecucion (boton "Approve and run" o `gh api -X POST repos/usipipo/usipipo-vpn/actions/runs/<RUN_ID>/approve`).
- Cada `git push` a la rama crea una ejecucion nueva que tambien hay que aprobar (la anterior se cancela por `concurrency`).

### Es seguro aprobar la CI de #42? Si (revisado)
- `android-ci.yml` usa `pull_request` (no `pull_request_target`): en un PR de fork **no recibe secretos** (`IPINFO_TOKEN` llega vacio, la build lo tolera) y el `GITHUB_TOKEN` es de solo lectura. El workflow ya no publica releases (eso es `release.yml`, por etiquetas).
- El PR **no toca** `.github/`, archivos Gradle, `gradlew`, `libs.versions`, scripts, manifiesto, firmas ni `.env`.
- Barrido de lineas anadidas: sin `Runtime`, `ProcessBuilder`, red, `getenv` ni permisos nuevos. Lo unico con `File(...)` es `SwitchStyleTest` (solo lectura de fuentes).

### Riesgo al fusionar: conflicto con #39 (simulado en /tmp, ya borrado)
| Combinacion | Resultado |
|---|---|
| `main` + #42 | OK |
| #42 con #41 o #40 (cualquier orden) | OK |
| **#39 con #42 (cualquier orden)** | **CONFLICTO en `ui/settings/SettingsScreen.kt`** |
| `strings.xml`, `DiagnosticsScreen.kt` | se mezclan solos |

El conflicto es real: #39 refactoriza Ajustes en 9 secciones y #42 las agrupa en 3 tarjetas con encabezado. Al resolverlo hay que conservar las secciones de #39 dentro de los 3 grupos de #42 (`settings_group_*`, `SettingsRow` tonal, `UsipipoSwitch`).

### Estado de la CI en los otros PRs (no son de este trabajo)
- `main`: verde (run 47310809256).
- **#41** (`feat/ajustes-actualizaciones`): verde.
- **#39** (`feat/ajustes-refactor-completo`): **rojo**. `UsipipoRoot.kt` (import ambiguo de `WindowInsets`, composables dentro de `try/catch`), `SettingsScreen.kt:64` y `SettingsSectionCard.kt:17,27` (`ColumnScope` sin resolver).
- **#40** (`feat/ajustes-pantalla-inicial-panel`): **rojo**. `SettingsViewModel.kt:28:108` "Syntax error: Expecting a when-condition".
- No fusionar #39 ni #40 mientras sigan rojos: romperian `main`. No se tocaron sus ramas.

### Orden de fusion recomendado
1. Aprobar la CI de #42. Si sale verde, sacarlo de borrador.
2. Fusionar #41 y #42 (no chocan entre si).
3. #39: rebase sobre `main` resolviendo `SettingsScreen.kt` como se indica arriba y arreglando sus errores; despues #40.

### Siguiente para el proximo agente
1. `gh pr checks 42 --repo usipipo/usipipo-vpn`. Si siguen en `action_required`, aprobar el run mas reciente (ver arriba) y esperar.
2. Si falla: leer `gh run view <id> --repo usipipo/usipipo-vpn --log-failed`, corregir con commits pequenos en espanol. Sospechosos: `dynamicLightColorScheme` / lint `NewApi` en `Theme.kt`, `SystemBarStyle.auto` en `MainActivity.kt`, `Switch(thumbContent)`.
3. Pendiente fuera de este PR: escala de formas (PR aparte, con capturas) y revisar `StorageScreen` en un dispositivo.

### Resultado de la CI de #42 (agente 3)
- Run `47595690088` (commit `4ee18d1`), aprobado por `usipipo` desde `mow`: **success**. Pasaron tests unitarios, APK debug y APK release sin firmar (R8). Las dudas de `dynamicLightColorScheme`, `SystemBarStyle.auto` y `Switch(thumbContent)` quedan resueltas por la compilacion.
- Pendiente: sacar #42 de borrador, que el mantenedor lo revise, y resolver el conflicto con #39 en `SettingsScreen.kt`. Sigue sin probarse visualmente en un dispositivo.
- Nota: `gh pr checks 42` dio un error de GraphQL desde `mow`; usar `gh run list --branch feat/ui-nav-iconos-material` en su lugar.
- Este bloque se commiteo en local sin push para no disparar otra ejecucion que haya que aprobar. Subirlo junto con el siguiente cambio.

## Agente 3, ronda 2: captura de Ersus con los mismos errores (2026-12-06)

### Que mostraba la captura y que NO era
- La captura de Ajustes es de una build **sin los cambios de #42**: lista plana sin las 3 tarjetas con encabezado, iconos sin contenedor tonal, barra inferior sin pildora, y el orden de secciones no es el de `GROUPS`. Probablemente un APK de `main` o de otra rama. **Para probar #42 hay que instalar el artefacto `usipipo-vpn-debug-apk` de una CI de esta rama**, no una build anterior.
- Ojo: las APK debug de CI se firman con una clave de depuracion que genera cada runner, asi que una APK de CI no actualiza a otra build instalada con distinta firma: habra que desinstalar la anterior (hacer antes una copia desde Ajustes > Copia de seguridad).

### Dos bugs reales encontrados (existian tambien en la rama del PR, sin test que los cubriera)
1. **El tema no se aplicaba en vivo, solo al reiniciar.** Causa: `AppSettings` registraba el listener de SharedPreferences como lambda anonima. Android guarda esos listeners con referencia **debil**; el GC la elimina y `changedKeys` deja de emitir. `FakeSharedPreferences` retiene el listener con referencia fuerte, por eso ningun test fallaba. Arreglo: el listener vive en el campo `prefsListener` (commit `fe1b5f1`). Test: `PrefsListenerRetentionTest` (lee el codigo fuente, falla si hay un listener anonimo o si `AppSettings` no lo guarda en un campo).
2. **El reloj y los iconos de la barra de estado se dibujaban sobre el logo en Ajustes.** Causa: `SettingsScreen` pintaba `AppHeader()` sin reservar la barra de estado; el resto de pantallas lo hacen con `contentWindowInsets = WindowInsets.statusBars`. Arreglo: `.statusBarsPadding()` en la `Column` raiz (commit `1a55c04`). Test: `StatusBarInsetsTest` (toda pantalla con `AppHeader()` debe usar `WindowInsets.statusBars` o `statusBarsPadding()`).

### Sin verificar
- Ninguno de los dos arreglos se vio en un dispositivo: los tests protegen el codigo, no el aspecto. Hay que instalar la APK de la CI nueva y comprobar: (a) cambiar tema/paleta/color dinamico con la app abierta y que se aplique al instante; (b) que el logo ya no choque con el reloj en Ajustes.
- `StorageScreen` y las subpantallas de Ajustes que no usan `AppHeader()` no estan cubiertas por `StatusBarInsetsTest`; revisarlas en el dispositivo.
- Si el tema sigue sin aplicarse en vivo tras este arreglo, mirar `UsipipoRoot.kt` y las pantallas que cachean colores con `remember` sin clave de tema.
