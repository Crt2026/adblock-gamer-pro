# Adblock Gamer Pro v7.6 (Edición 2027 Anti-Drop + Zero-Ads) — Instrucciones para OpenCode

## Objetivo
Actualizar `Crt2026/adblock-gamer-pro` a **v7.6** (`versionCode 23`, `versionName '7.6'`) corrigiendo las **causas reales** de:
1. **Desconexiones constantes del VPN (`tun0`)**
2. **Anuncios que seguían saliendo incluso con la llave activa**

## Causas raíz encontradas y corregidas en v7.6
- **DNS por defecto roto en UDP/53**: el antiguo `DEFAULT = 3` (`controld_oisd`, `76.76.2.32`) daba timeout en UDP/53. Ahora `DEFAULT = 2` (**Control D Ads + Malware**, `76.76.2.2`, probado en vivo a ~15 ms bloqueando anuncios con `0.0.0.0`).
- **DNS retirados / engañosos**: Mullvad DNS público (`194.242.2.x`) fue cerrado oficialmente y `controld_hagezi_tif` solo bloquea malware/phishing (NO anuncios). Ambos quedan claramente marcados; se añaden **6 resolvers 2027 verificados** (`30..35`).
- **Fuga de anuncios en Meta**: `META_APPS` excluía Facebook, Instagram, Messenger y servicios Meta del VPN (`addDisallowedApplication`). En v7.6 solo se excluyen `com.whatsapp` y `com.whatsapp.w4b`.
- **Bloqueo permanente en DoT/DoH**: `useEncryptedDns = true` se quedaba fijado para siempre tras 3 fallos. Reemplazado por circuit-breaker de `20s` (`encryptedUntilMs`) + rotación UDP secundaria + failover rápido (`76.76.2.2` ↔ `94.140.14.14`).
- **Cuello de botella de hilos y cortes TCP**: `relayExecutor` pasó de `24` hilos fijos a `ThreadPoolExecutor(16, 160, 45s)`, `dnsExecutor` de `6 → 12`, `connectExecutor` de `8 → 16`, timeout TCP de `90s → 180s` con cierre limpio `FIN` (sin `RST` abruptos).
- **Autorecuperación en fallos transitorios y cambio de red**: `startVpnWorker()` reintenta (`scheduleRestart(2500)`) en lugar de apagar `KEY_ENABLED`; `readLoop()` usa `stopVpn(false)` antes de `scheduleRestart(1200)`; `builder.setMetered(false)` y `setUnderlyingNetworks()` evitan caídas entre Wi-Fi y 4G/5G.

## Archivos de `android-patches/app/` listos para copiar encima de `app/`
1. `android-patches/app/build.gradle` → `app/build.gradle` (`versionCode 23`, `versionName '7.6'`, mismo `applicationId 'com.bloqueador.anuncios'` y keystore fijo).
2. `android-patches/app/src/main/AndroidManifest.xml` → `app/src/main/AndroidManifest.xml` (`WAKE_LOCK`).
3. `android-patches/app/src/main/java/com/bloqueador/anuncios/DnsProviders.java` → `app/src/main/java/com/bloqueador/anuncios/DnsProviders.java` (**36 proveedores DNS 2027**, índices `0..29` compatibles + 6 nuevos en `30..35`, `DEFAULT = 2`).
4. `android-patches/app/src/main/java/com/bloqueador/anuncios/Blocklist.java` → `app/src/main/java/com/bloqueador/anuncios/Blocklist.java` (`User-Agent: AdblockGamerPro/7.6`, `KEY_DNS_MIGRATED_76`, `KEY_CUSTOM_DNS`, +100 dominios 2026–2027 y bypass DoH, **Power Stack de 5 listas**: HaGeZi Pro++ con fallback jsDelivr Pro, OISD Big, AdGuard DNS Filter, 1Hosts Lite y StevenBlack hasta `420000` dominios, `extractHost()` endurecido).
5. `android-patches/app/src/main/java/com/bloqueador/anuncios/AdBlockVpnService.java` → `app/src/main/java/com/bloqueador/anuncios/AdBlockVpnService.java` (caché DNS TTL `512`/`90s`, sin bypass FB/IG, `RESOLVER_IPS` ampliado, circuit-breaker `20s`, migración automática `KEY_DNS_MIGRATED_76`, `ThreadPoolExecutor 16..160`, `setMetered(false)`, `setUnderlyingNetworks()`, reintentos y timeouts DoT/DoH optimizados).
6. `android-patches/app/src/main/java/com/bloqueador/anuncios/MainActivity.java` → `app/src/main/java/com/bloqueador/anuncios/MainActivity.java` (Cyber-Reactor v7.6 Ultra: radar sweep, doble shockwave, `OvershootInterpolator`, dual-tone `clearColorFilter()`, Eco/Turbo, `onPause()` y 36 DNS).
7. `android-patches/app/src/main/res/drawable/` → `app/src/main/res/drawable/` (**36/36** XML drawables 2027 intactos).

## Nuevos DNS 2027 añadidos (`30..35`)
- `30` · `controld_hagezi_pro` — `76.76.2.41` / `76.76.10.41` (`x-hagezi-pro.freedns.controld.com`)
- `31` · `controld_hagezi_proplus` — `76.76.2.42` / `76.76.10.42` (`x-hagezi-proplus.freedns.controld.com`)
- `32` · `controld_hagezi_ultimate` — `76.76.2.45` / `76.76.10.45` (`x-hagezi-ultimate.freedns.controld.com`)
- `33` · `dns4eu_noads` — `86.54.11.13` / `86.54.11.213` (`noads.joindns4.eu`)
- `34` · `dns4eu_child_noads` — `86.54.11.11` / `86.54.11.211` (`child-noads.joindns4.eu`)
- `35` · `dnsforge_hard` — `49.12.222.213` / `88.198.122.154` (`hard.dnsforge.de`)

## Compilación y verificación
Ejecuta `./gradlew assembleRelease` y verifica que el APK tenga `versionCode 23`, `versionName '7.6'` y `applicationId 'com.bloqueador.anuncios'`.
