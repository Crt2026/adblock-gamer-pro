# Adblock Gamer Pro v7.0 (Edición 2027) — Instrucciones para OpenCode

## Objetivo
Actualizar `Crt2026/adblock-gamer-pro` a **v7.0 (Edición 2027)** con:
- **24 proveedores DNS 2027** (en Web, servidor Express y nuevo `DnsProviders.java` en Android).
- **Todos los iconos rediseñados (2027 Precision Cyber-Glass)**: `Icons.tsx` en Web y los **36/36 Vector Drawables XML** incluidos localmente en `android-patches/app/src/main/res/drawable/` (ningún `R.drawable.*` faltante).
- **DNS IPv4 personalizado + filtros por categoría + benchmark en vivo (Top 5)** en la pestaña Filtros.
- **Soporte DoH extendido en Android** (`LibreDNS /noads`, `DNS0.eu /`, `CleanBrowsing security/family`).
- **Modo ahorro de batería (`KEY_BATTERY_SAVER`, activo por defecto)**: libera el `PARTIAL_WAKE_LOCK` en reposo, espacia la actualización de la notificación (`4s → 15s`) y la limpieza de conexiones inactivas (`30s → 60s`), manteniendo el servicio VPN activo (`START_STICKY` + `vpn_always_on`).
- **Estabilidad anti-desconexión 24/7** y keystore fijo (`com.bloqueador.anuncios`).

## Archivos a copiar (respetando rutas exactas)
Copia toda la carpeta `android-patches/app/` de este ZIP encima de `app/` en tu repo:

1. `android-patches/app/build.gradle` → `app/build.gradle` (`versionCode 21`, `versionName '7.0'`, keystore fijo)
2. `android-patches/app/src/main/AndroidManifest.xml` → `app/src/main/AndroidManifest.xml` (`WAKE_LOCK`)
3. `android-patches/app/src/main/java/com/bloqueador/anuncios/DnsProviders.java` → `app/src/main/java/com/bloqueador/anuncios/DnsProviders.java` (**NUEVO** — 24 proveedores DNS 2027)
4. `android-patches/app/src/main/java/com/bloqueador/anuncios/Blocklist.java` → `app/src/main/java/com/bloqueador/anuncios/Blocklist.java` (`User-Agent: AdblockGamerPro/7.0`, `KEY_BATTERY_SAVER = "battery_saver"`)
5. `android-patches/app/src/main/java/com/bloqueador/anuncios/AdBlockVpnService.java` → `app/src/main/java/com/bloqueador/anuncios/AdBlockVpnService.java` (notificación `v7.0`, `dohPathFor` ampliado, modo ahorro de batería que libera WakeLock y espacia tickers `15s`/`60s`)
6. `android-patches/app/src/main/java/com/bloqueador/anuncios/MainActivity.java` → `app/src/main/java/com/bloqueador/anuncios/MainActivity.java` (`· v7.0`, reloj `TUN0`, 24 DNS, interruptor `swBatterySaver` en `switchRow(..., 8)`)
7. `android-patches/app/src/main/res/drawable/*.xml` → `app/src/main/res/drawable/` (**36/36 iconos 2027** completos, incluidos los 9 que antes faltaban)

## Catálogo de 24 DNS 2027 (`DnsProviders.java` / `adblockRules.ts` / `server.ts`)
- **Ads + Juegos**: AdGuard DNS, Control D (Ads + Malware), Control D + OISD (default), Control D + Hagezi, Control D + AdGuard, Control D + StevenBlack, Mullvad Adblock, NextDNS Anycast, AhaDNS, Alternate DNS, LibreDNS Ads
- **Seguridad**: DNS4EU Protective, Quad9 Malware Block, Quad9 ECS Rápido, Cloudflare Security, CleanBrowsing Security, DNS0.eu
- **Familiar**: AdGuard Familiar, Control D Familiar, DNS4EU Familiar, Cloudflare Familiar, CleanBrowsing Family, OpenDNS FamilyShield
- **Sin filtro**: Cloudflare (`1.1.1.1`)

## Compilación
```bash
./gradlew assembleRelease
```
Verifica que el APK resultante tenga `versionCode 21`, `versionName 7.0` y el mismo `applicationId 'com.bloqueador.anuncios'`.
