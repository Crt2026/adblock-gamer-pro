# Parche v7.6 (Edición 2027 Anti-Drop + Zero-Ads) listo para copiar (`Crt2026/adblock-gamer-pro`)

Dentro de este paquete ZIP están incluidos **todos los archivos Java (`DnsProviders.java`, `Blocklist.java`, `AdBlockVpnService.java`, `MainActivity.java`), Gradle, Manifest y los 36 Vector Drawables XML 2027** listos para copiar encima de `app/` y compilar el APK **v7.6** (`versionCode 23`, `versionName '7.6'`).

## Pasos rápidos
1. Copia `android-patches/app/` encima de `app/` respetando rutas.
2. Verifica que no falte ningún archivo dentro de `app/src/main/res/drawable/` (**36/36** XMLs completos).
3. Ejecuta `./gradlew assembleRelease` con el keystore fijo `keystore/adblock-gamer-pro.jks`.

## Correcciones raíz de desconexiones y anuncios v7.6
1. **`DnsProviders.java` (36 DNS 2027, `DEFAULT = 2`)**:
   - Cambia el DNS por defecto desde `controld_oisd` (`76.76.2.32`, timeout en UDP/53) a **Control D Ads + Malware (`76.76.2.2`, UDP/53 rápido ~15 ms)**.
   - Marca con aviso honesto los DNS retirados (`mullvad*`) y no-adblock (`controld_hagezi_tif`).
   - Añade 6 resolvers 2027 verificados en índices `30..35`: Control D HaGeZi Pro / Pro++ / Ultimate, DNS4EU NoAds / Child NoAds y dnsforge.de Hard.
2. **`AdBlockVpnService.java` (Anti-desconexión real + Cero fugas Meta)**:
   - Elimina Facebook, Instagram y Messenger de `META_APPS` (solo `com.whatsapp` y `com.whatsapp.w4b` quedan fuera del túnel).
   - Amplía `RESOLVER_IPS` con todos los resolvers DoH/DoT 2027.
   - Caché DNS TTL (`512` entradas / `90s`) y `MAX_TCP_CONNS = 384`.
   - Reemplaza el bloqueo permanente en `useEncryptedDns` por un **circuit-breaker de `20s`** (`encryptedUntilMs`) con rotación UDP y failover `76.76.2.2` ↔ `94.140.14.14`.
   - Migración única `KEY_DNS_MIGRATED_76` que saca al usuario del antiguo default `3` (`controld_oisd`) y Mullvad (`8/24/25`) → `DEFAULT = 2`.
   - `KEY_CUSTOM_DNS` IPv4 override funcional.
   - `relayExecutor` escalado a `ThreadPoolExecutor(16, 160, 45s)`, `dnsExecutor = 12`, `connectExecutor = 16`.
   - `builder.setMetered(false)` (Android 10+), `setUnderlyingNetworks()` en cambios Wi-Fi ↔ 4G/5G, reintento `scheduleRestart(2500)` en fallos transitorios, `readLoop()` usa `stopVpn(false)` antes de `scheduleRestart(1200)`, y timeout TCP `180s` con `FIN` limpio en lugar de `RST`.
3. **`Blocklist.java` (Power Stack de 5 listas 2027)**:
   - `User-Agent: AdblockGamerPro/7.6`, `KEY_DNS_MIGRATED_76`, `KEY_CUSTOM_DNS`.
   - +100 dominios 2026–2027 de ads móviles, juegos, vídeo, OEM, popups, offerwalls y bypass DoH.
   - Descarga **5 listas**: HaGeZi Pro++ (con fallback jsDelivr Pro), OISD Big, AdGuard DNS Filter, 1Hosts Lite y StevenBlack (tope `420000` dominios).
   - `extractHost()` endurecido (omite `@@`, `/`, limpia modificadores `$` y rutas).
4. **`MainActivity.java` (Cyber-Reactor v7.6 Ultra)**:
   - Mantiene todas las animaciones 2027 (radar sweep, doble shockwave, `OvershootInterpolator`, halo radial, modo Eco/Turbo y pausa en `onPause()`), dual-tone `clearColorFilter()` y selector de **36 DNS**.
