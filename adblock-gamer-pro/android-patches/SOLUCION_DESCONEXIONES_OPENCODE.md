# Parche v7.8 (Turbo Speed + Zero-Ads — Fix de carga lenta) listo para copiar

Copia `android-patches/app/` encima de `app/` en `Crt2026/adblock-gamer-pro` y ejecuta `./gradlew assembleRelease` (`versionCode 25`, `versionName '7.8'`, `applicationId 'com.bloqueador.anuncios'`).

## Resumen de correcciones v7.8
- **`AdBlockVpnService.java`**: reemplaza la cola bloqueada `LinkedBlockingQueue<>(64)` por pools elásticos `SynchronousQueue<>()` (`dnsExecutor 8..48`, `connectExecutor 16..128`, `relayExecutor 32..384`), sube `MAX_TCP_CONNS = 512`, `udpFlows` a `200` (`soTimeout 15000ms`), duplica caché DNS (`1024` / `180s`), añade caché `O(1)` `blockDecisionCache` (`2048`), baja `connectTimeout` a `3500ms`, activa buffers TCP `64KB` y lectura `16KB`.
- **`Blocklist.java`**: `HashSet<>(600000)` sin rehashing para `573k` dominios, `isLikelyAdHost()` sin regex `split("\\.")` y `User-Agent: AdblockGamerPro/7.8`.
- **`MainActivity.java`**: cachea `cachedDomainCount` para no invocar `Blocklist.count(this)` cada segundo en `refresh()`, conserva todos los fixes v7.7 del `Spinner` y `AdGuard DNS` (`DEFAULT = 0`), y actualiza etiquetas a `v7.8`.
- **Conservado de v7.7**: `AdGuard DNS` (`94.140.14.14`, `DEFAULT = 0`), 5 listas completas hasta `650k` (`AdGuardSDNSFilter` primero), DoH-first para `Control D`, 36/36 XML drawables intactos en `android-patches/app/src/main/res/drawable/`.
