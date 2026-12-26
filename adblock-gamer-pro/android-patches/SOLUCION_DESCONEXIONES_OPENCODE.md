# Parche v7.0 (Edición 2027) completo listo para copiar (`Crt2026/adblock-gamer-pro`)

Dentro de este paquete ZIP ya están incluidos **todos los archivos Java (incluido `DnsProviders.java`), Gradle, Manifest y los 36 Vector Drawables XML 2027** listos para copiar encima de la carpeta `app/` del repositorio Android y compilar el APK **v7.0** (`versionCode 21`, `versionName '7.0'`) sin desconexiones.

## Pasos rápidos
1. Copia `android-patches/app/` encima de `app/` respetando rutas.
2. Verifica que no falte ningún archivo dentro de `app/src/main/res/drawable/` (ahora incluye **36/36** XMLs completos).
3. Ejecuta `./gradlew assembleRelease` con el keystore fijo `keystore/adblock-gamer-pro.jks`.

## Correcciones y mejoras técnicas v7.0
1. **`DnsProviders.java` (NUEVO — 24 DNS 2027)**:
   - Sincronizado 1:1 con `src/data/adblockRules.ts` y `server.ts`.
   - Añade Mullvad Adblock, DNS4EU Protective/Familiar, Quad9/ECS, NextDNS, Cloudflare Security/Familiar, CleanBrowsing Security, OpenDNS FamilyShield, Control D Familiar y LibreDNS Ads.
2. **`AdBlockVpnService.java` (Estabilidad 24/7 + DoH extendido + Ahorro de batería)**:
   - Notificación persistente `Adblock Gamer Pro v7.0` (con prefijo `AHORRO BATERÍA · ` cuando el ahorro está activo).
   - `dohPathFor()` ahora soporta `dot.libredns.gr` (`/noads`), `zero.dns0.eu` (`/`), `security-filter-dns.cleanbrowsing.org` y `family-filter-dns.cleanbrowsing.org`.
   - `syncWakeLock()` solo adquiere `PARTIAL_WAKE_LOCK` si `antiDisconnect && !batterySaver && running`; con `batterySaver = true` (default) lo libera de inmediato para ahorrar batería sin cortar el VPN (`START_STICKY`).
   - En modo ahorro, `notifTicker` pasa de `4s → 15s` e `idlePruner` de `30s → 60s`.
3. **`MainActivity.java` (UI Cyber-Reactor v7.0)**:
   - Actualiza encabezados, telemetría `TUN0 EN LÍNEA · HH:MM:SS · v7.0` y notificación de prueba.
   - Añade interruptor `Modo ahorro de batería` (`swBatterySaver`, `switchRow` índice `8`) guardado en `KEY_BATTERY_SAVER` (activo por defecto) y actualiza el botón `Anti-desconexión · Ahorro`.
4. **`Blocklist.java` (Motor v7.0)**:
   - `User-Agent: AdblockGamerPro/7.0`, lista inmutable `ASSET_SET` sin duplicar memoria y nueva constante `KEY_BATTERY_SAVER = "battery_saver"`.
5. **36/36 Iconos XML 2027**:
   - Rediseño Cyber-Glass dual-tone y creación local de los 9 iconos base (`ic_alert_small`, `ic_block_small`, `ic_bug_report`, `ic_check_small`, `ic_chevron_down`, `ic_save_check`, `ic_search_small`, `ic_settings_gear`, `ic_trash`).
