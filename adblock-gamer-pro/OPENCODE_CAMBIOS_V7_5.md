# Adblock Gamer Pro v7.5 (Edición 2027 Ultra) — Instrucciones para OpenCode

## Objetivo
Actualizar `Crt2026/adblock-gamer-pro` a **v7.5 (Edición 2027 Ultra)** con:
- **30 proveedores DNS 2027** (sincronizados 1:1 en `src/data/adblockRules.ts`, `server.ts` y `DnsProviders.java`).
- **Iconos y llave VPN 2027 Ultra dual-tone** (`ic_key_gamer.xml` llave hexagonal blindada de triple diente, `ic_power_core.xml` núcleo biselado `80x80`, `ic_power_shield.xml` escudo de marca, `36/36` Vector Drawables XML completos). En `MainActivity.java` se usa `clearColorFilter()` para preservar los colores esmeralda/cian/blanco en lugar de aplanarlos con `SRC_IN`.
- **Botón Cyber-Reactor v7.5 Ultra + Animación 2027**: escenario ampliado (`236dp`), triple bisel de titanio (`bg_gamer_on.xml`, `bg_gamer_off.xml`, `bg_gamer_wait.xml`), dial de 60 marcas y anillo armónico de 8 nodos (`ic_reactor_ring.xml`, `ic_reactor_micro.xml`, `ic_reactor_harmonic.xml`). Incluye **barrido de radar cónico** (`GradientDrawable.SWEEP_GRADIENT`), **doble onda expansiva (shockwave)** al tocar o refrescar, **rebote elástico (`OvershootInterpolator`)**, halo radial pulsante y pausa automática en `onPause()`.
- **Ahorro de batería inteligente sincronizado en Web y Android (`KEY_BATTERY_SAVER`, activo por defecto)**: libera `PARTIAL_WAKE_LOCK` en reposo, espacia la notificación (`4s → 15s`) y la limpieza de flujos (`30s → 60s`), y cambia la animación del reactor a **modo Eco suave de bajo consumo** (rotación lenta por GPU `24s`, barrido `9.5s` y pulso suave), pasando a **modo Turbo** cuando se desactiva el ahorro.
- **Soporte DoH extendido en Android**: incluye `adult-filter-dns.cleanbrowsing.org` → `/doh/adult-filter/`, `LibreDNS /noads`, `DNS0.eu /`, `CleanBrowsing security/family`.
- **Estabilidad anti-desconexión 24/7** y keystore fijo (`com.bloqueador.anuncios`).

## Archivos a copiar (respetando rutas exactas)
Copia toda la carpeta `android-patches/app/` de este ZIP encima de `app/` en tu repo:

1. `android-patches/app/build.gradle` → `app/build.gradle` (`versionCode 22`, `versionName '7.5'`, keystore fijo)
2. `android-patches/app/src/main/AndroidManifest.xml` → `app/src/main/AndroidManifest.xml` (`WAKE_LOCK`)
3. `android-patches/app/src/main/java/com/bloqueador/anuncios/DnsProviders.java` → `app/src/main/java/com/bloqueador/anuncios/DnsProviders.java` (**30 proveedores DNS 2027**, índices `0..23` compatibles + 6 nuevos en `24..29`)
4. `android-patches/app/src/main/java/com/bloqueador/anuncios/Blocklist.java` → `app/src/main/java/com/bloqueador/anuncios/Blocklist.java` (`User-Agent: AdblockGamerPro/7.5`, `KEY_BATTERY_SAVER = "battery_saver"`)
5. `android-patches/app/src/main/java/com/bloqueador/anuncios/AdBlockVpnService.java` → `app/src/main/java/com/bloqueador/anuncios/AdBlockVpnService.java` (notificación `v7.5`, DoH `/doh/adult-filter/` para CleanBrowsing, modo ahorro de batería)
6. `android-patches/app/src/main/java/com/bloqueador/anuncios/MainActivity.java` → `app/src/main/java/com/bloqueador/anuncios/MainActivity.java` (Cyber-Reactor v7.5 Ultra: radar sweep, doble shockwave, rebote `OvershootInterpolator`, `clearColorFilter()` dual-tone, Eco suave en ahorro de batería, `onPause()` y 30 DNS)
7. `android-patches/app/src/main/res/drawable/*.xml` → `app/src/main/res/drawable/` (**36/36 drawables XML 2027 Ultra** completos)

## Catálogo de 30 DNS 2027 (`DnsProviders.java` / `adblockRules.ts` / `server.ts`)
- **Ads + Juegos**: AdGuard DNS, Control D (Ads + Malware), Control D + OISD (default), Control D + Hagezi, Control D + AdGuard, Control D + StevenBlack, Mullvad Adblock, NextDNS Anycast, AhaDNS, Alternate DNS, LibreDNS Ads, **Mullvad Base (24)**, **Mullvad All-in-One (25)**
- **Seguridad**: DNS4EU Protective, Quad9 Malware Block, Quad9 ECS Rápido, Cloudflare Security, CleanBrowsing Security, DNS0.eu, **Control D Malware (26)**, **CIRA Canadian Shield Protected (28)**
- **Familiar**: AdGuard Familiar, Control D Familiar, DNS4EU Familiar, Cloudflare Familiar, CleanBrowsing Family, OpenDNS FamilyShield, **CleanBrowsing Adult Filter (27)**, **CIRA Canadian Shield Family (29)**
- **Sin filtro**: Cloudflare (`1.1.1.1`)

## Compilación
```bash
./gradlew assembleRelease
```
Verifica que el APK resultante tenga `versionCode 22`, `versionName 7.5` y el mismo `applicationId 'com.bloqueador.anuncios'`.
