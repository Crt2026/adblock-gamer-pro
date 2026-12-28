# Parche v7.5 (Edición 2027 Ultra) completo listo para copiar (`Crt2026/adblock-gamer-pro`)

Dentro de este paquete ZIP ya están incluidos **todos los archivos Java (`DnsProviders.java`, `Blocklist.java`, `AdBlockVpnService.java`, `MainActivity.java`), Gradle, Manifest y los 36 Vector Drawables XML 2027 Ultra** listos para copiar encima de la carpeta `app/` del repositorio Android y compilar el APK **v7.5** (`versionCode 22`, `versionName '7.5'`) sin desconexiones.

## Pasos rápidos
1. Copia `android-patches/app/` encima de `app/` respetando rutas.
2. Verifica que no falte ningún archivo dentro de `app/src/main/res/drawable/` (**36/36** XMLs completos).
3. Ejecuta `./gradlew assembleRelease` con el keystore fijo `keystore/adblock-gamer-pro.jks`.

## Correcciones y mejoras técnicas v7.5 (Edición 2027 Ultra)
1. **`DnsProviders.java` (30 DNS 2027)**:
   - Sincronizado 1:1 con `src/data/adblockRules.ts` y `server.ts` (índices `0..23` compatibles).
   - Añade 6 resolvers 2027 (`24..29`): Mullvad Base, Mullvad All-in-One, Control D Malware, CleanBrowsing Adult Filter, CIRA Canadian Shield Protected y CIRA Canadian Shield Family.
2. **`AdBlockVpnService.java` (Estabilidad 24/7 + DoH extendido + Ahorro de batería)**:
   - Notificación persistente `Adblock Gamer Pro v7.5` (con prefijo `AHORRO BATERÍA · ` cuando el ahorro está activo).
   - `dohPathFor()` soporta `adult-filter-dns.cleanbrowsing.org` (`/doh/adult-filter/`), `dot.libredns.gr` (`/noads`), `zero.dns0.eu` (`/`), `security-filter-dns.cleanbrowsing.org` y `family-filter-dns.cleanbrowsing.org`.
   - `syncWakeLock()` solo adquiere `PARTIAL_WAKE_LOCK` si `antiDisconnect && !batterySaver && running`; con `batterySaver = true` (default) lo libera de inmediato manteniendo el VPN (`START_STICKY`).
   - En modo ahorro, `notifTicker` pasa de `4s → 15s` e `idlePruner` de `30s → 60s`.
3. **`MainActivity.java` (Cyber-Reactor v7.5 Ultra + Animación 2027 + Dual-Tone + Ahorro de batería)**:
   - Escenario ampliado (`236dp`), bisel triple de titanio (`162dp`), botón (`150dp`), núcleo `ic_power_core` (`40dp`) y llave `ic_key_gamer` dual-tone.
   - Usa `clearColorFilter()` en `logo`, `ivKey`, `ivTopKey` y los 4 anillos del reactor cuando está activo para conservar colores dual-tone esmeralda/cian/blanco en lugar de aplanarlos con `SRC_IN`.
   - Nueva animación nativa: barrido de radar cónico (`GradientDrawable.SWEEP_GRADIENT`), doble onda expansiva (`vShockwave1`/`vShockwave2`) al pulsar o refrescar el túnel, halo radial pulsante (`vCoreHalo`), rebote elástico (`OvershootInterpolator`) en botón/núcleo/llave y pausa automática en `onPause()`.
   - Con `KEY_BATTERY_SAVER` activo usa animación **Eco suave de bajo consumo** (rotación lenta `24s` y pulso tenue); al desactivarlo pasa a **modo Turbo** (`8.5s`).
4. **`Blocklist.java` (Motor v7.5)**:
   - `User-Agent: AdblockGamerPro/7.5`, lista inmutable `ASSET_SET` y constante `KEY_BATTERY_SAVER = "battery_saver"`.
5. **36/36 Iconos y Drawables XML 2027 Ultra**:
   - Rediseño de `ic_key_gamer.xml` (llave hexagonal blindada con triple diente), `ic_power_core.xml` (`80x80`), `ic_power_shield.xml`, `bg_gamer_on.xml`/`bg_gamer_off.xml`/`bg_gamer_wait.xml` (triple bisel de titanio), y `ic_reactor_ring.xml`/`ic_reactor_micro.xml`/`ic_reactor_harmonic.xml` (`320x320`, 60 marcas y 8 nodos).
