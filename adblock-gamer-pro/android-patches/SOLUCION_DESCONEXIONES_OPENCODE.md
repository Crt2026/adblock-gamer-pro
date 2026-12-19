# Parche v6.4 completo listo para copiar (`Crt2026/adblock-gamer-pro`)

Dentro de este paquete ZIP ya están incluidos **todos los archivos Java, Gradle, Manifest y los 20 Vector Drawables XML renovados** listos para copiar encima de la carpeta `app/` del repositorio Android y compilar el APK **v6.4** (`versionCode 19`, `versionName '6.4'`) sin desconexiones:

| Archivo dentro de este ZIP | Destino en `Crt2026/adblock-gamer-pro` |
|---|---|
| `android-patches/app/build.gradle` | `app/build.gradle` |
| `android-patches/app/src/main/AndroidManifest.xml` | `app/src/main/AndroidManifest.xml` |
| `android-patches/app/src/main/java/com/bloqueador/anuncios/Blocklist.java` | `app/src/main/java/com/bloqueador/anuncios/Blocklist.java` |
| `android-patches/app/src/main/java/com/bloqueador/anuncios/AdBlockVpnService.java` | `app/src/main/java/com/bloqueador/anuncios/AdBlockVpnService.java` |
| `android-patches/app/src/main/java/com/bloqueador/anuncios/MainActivity.java` | `app/src/main/java/com/bloqueador/anuncios/MainActivity.java` |
| `android-patches/app/src/main/res/drawable/*.xml` | `app/src/main/res/drawable/` |

---

## Correcciones y mejoras técnicas v6.4

1. **`MainActivity.java` (UI Cyber-Reactor v6.4 + 4 anillos + checklist HONOR + ratio)**:
   - Actualiza el encabezado a `· v6.4` y telemetría limpia `TUN0 EN LÍNEA · HH:MM:SS · v6.4`.
   - Mejora el botón central **Cyber-Reactor v6.4** con **4 anillos animados** (`ic_reactor_ring` CW/CCW, `ic_reactor_micro` CW rápido, `ic_reactor_harmonic` CCW) y doble bisel mecanizado (`bg_gamer_on.xml` / `bg_gamer_off.xml` / `bg_gamer_wait.xml`).
   - Añade barra de ratio **Bloqueados vs. Permitidos (`% bloqueado`)** en la pestaña Actividad.
   - Añade interruptores en Filtros para **Bloquear anuncios de video** (`KEY_VIDEO_BLOCK`) y **Cortar telemetría HONOR / MagicOS** (`KEY_HONOR_TELEMETRY`).
   - Convierte la guía **HONOR / MagicOS** en un checklist interactivo persistente de 3 pasos en Permisos.
   - Mantiene el arreglo de `spScope` (`if (pos != cur)` + `loadingPrefs`) y reconexión en caliente `ACTION_RECONNECT`.

2. **`AdBlockVpnService.java` (Estabilidad 24/7 + reglas v6.4)**:
   - Notificación persistente `Adblock Gamer Pro v6.4`.
   - Carga `Blocklist.load(this, blockAll, videoBlock, honorTel)` tanto al iniciar como en `ACTION_RELOAD`.
   - Mantiene `WakeLock`, pool acotado de 24 hilos en `relayExecutor`, purga de flujos cada 30s, tope de 256 conexiones TCP y `registerDefaultNetworkCallback` con debounce de 1500 ms.

3. **`Blocklist.java` (Motor v6.4)**:
   - Añade `KEY_VIDEO_BLOCK`, `KEY_HONOR_TELEMETRY`, `VIDEO_AD_SET`, `HONOR_TELEMETRY_SET`, `matchesVideoPattern()`, `matchesHonorTelemetryPattern()` y sobrecargas retrocompatibles de `RuleSet.load(...)`.
   - Mantiene `ASSET_SET` inmutable compartido sin clonar memoria (~40 MB ahorrados) y `User-Agent: AdblockGamerPro/6.4`.

4. **Iconografía Vectorial XML (`app/src/main/res/drawable/`)**:
   - 20 drawables vectoriales renovados (`ic_nav_*`, `ic_power_*`, `ic_reactor_*`, `ic_row_*`, `ic_perm_*`, `ic_btn_*`, `ic_video_ads.xml`, `ic_honor_shield.xml`) optimizados para tintado dinámico `SRC_IN` en `minSdk 24+`.
