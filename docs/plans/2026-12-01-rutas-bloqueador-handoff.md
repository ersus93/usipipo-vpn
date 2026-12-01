# Handoff: rutas (túnel dividido) y bloqueador de anuncios en Android

Estado a 2026-12-01. Rama: `feat/rutas-y-bloqueador-anuncios`, desde `main` @ `200ce38`.

## Objetivo

Portar a usipipo-vpn (Android) dos funciones de `taso-wgwin` (Windows):

1. Túnel dividido por rutas: todo por la VPN excepto destinos indicados, o solo esos destinos.
2. Bloqueo de anuncios integrado en la VPN.

Condiciones: sin cambiar mucho el visual, código corregido y optimizado, y un PR que compile en la CI de GitHub para proponerlo a usipipo.

## Restricciones del repo (AGENTS.md y CODING_STANDARDS.md)

- Esta máquina solo escribe código. No instalar JDK, SDK ni Gradle. La verificación es `android-ci.yml`.
- Commits en español, convencionales, un cambio lógico por commit.
- No tocar la lógica del túnel (`tunnel/`) salvo autorización explícita.
- No inventar APIs; comprobar en el repo o en documentación oficial.

## Commits de la rama

1. `feat(vpn): añade dominio de túnel dividido y bloqueo DNS de anuncios`: `Cidr`, `SplitTunnel`, `RoutesConfig`, `AdBlockConfig` y sus tests.
2. `feat(vpn): inyecta bloqueo y rutas al leer el perfil para el túnel`: claves en `AppSettings`, `ConfigTextReader` (primero DNS, luego rutas, sobre la copia del `.conf`) y `AppContainer`.
3. `feat(ui): añade subpantallas de Rutas y Bloqueo de anuncios en Ajustes`: filas en el hub, navegación en `UsipipoRoot`, resúmenes, strings, iconos y tests de ViewModels.
4. `docs`: este handoff.

## Arreglos hechos en la revisión

- `SettingsViewModel.summary` no cubría `Routes` ni `AdBlock` en su `when` exhaustivo: no habría compilado. Añadidas las ramas.
- Las pantallas de Rutas y Bloqueo no eran alcanzables: no había filas en `SettingsScreen` ni ramas en `UsipipoRoot`. Añadidas ambas.
- Añadidos tests de los resúmenes en `SettingsViewModelTest`.

## Pendiente de verificar (solo la CI puede confirmarlo)

1. Compilación y tests: `testDebugUnitTest`, `assembleDebug`, `assembleRelease`. Hasta ver la CI en verde, nada está verificado.
2. Los tests de esta rama se escribieron después del código, no antes. Hay que anotarlo en el PR.
3. Coherencia visual en claro y oscuro: revisar las previews de `RoutesScreen` y `AdBlockScreen`.

## Decisión de diseño (abierta)

En Windows el bloqueo es un proxy DNS local con listas. En Android, la versión actual usa DNS públicos filtrados de AdGuard (sin listas propias). Se propone como versión inicial; queda anotado como `shortcut:` en `AdBlockConfig`.

## Riesgos conocidos

- Los dominios de rutas se resuelven una vez al conectar. Una CDN que cambie de IP puede escapar de la regla hasta reconectar.
- El endpoint del servidor no se excluye en Android (WireGuard protege su propio socket), a diferencia de Windows.
- Solo IPv4 en las rutas; IPv6 se conserva (modo todo menos) o queda fuera (modo solo).
- `SplitTunnel` crece con muchas exclusiones (`shortcut:` documentado).

## Próximos pasos

1. Confirmar la CI en verde del branch.
2. Abrir el PR hacia `main` y revisar que el workflow pasa.
3. Recoger la revisión de usipipo.

Usar `/handoff` y `/mem-search` al retomar.
