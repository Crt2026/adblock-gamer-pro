# Adblock Gamer Pro v7.8 (Turbo Speed + Zero-Ads — Fix de carga lenta)

## ¿Qué causaba la carga lenta en v7.7?
El video confirmó que **v7.7 ya bloqueaba todos los anuncios** (`573k` dominios, `AdGuard DNS` fijo y VPN estable), pero las imágenes y feeds de Emochi tardaban 15–20 segundos en aparecer por **cuellos de botella de concurrencia en el túnel VPN**:
1. **`relayExecutor` tenía `new LinkedBlockingQueue<>(64)`**: en Java, `ThreadPoolExecutor` **no crea más de 16 hilos** hasta que la cola de 64 se llena por completo. Con apenas 16 conexiones HTTP/2 keep-alive o flujos UDP abiertos, todas las demás descargas de imágenes quedaban congeladas esperando en la cola (y lo que pasaba de #80 se descartaba en silencio con `DiscardPolicy`).
2. **`connectExecutor` estaba limitado a 16 hilos fijos** con timeout de `6000 ms`, sin buffers TCP de `64 KB` y leyendo solo en bloques de `8 KB`.
3. **Caché DNS pequeña (`512` / `90 s`)**, sin caché `O(1)` de decisiones de bloqueo sobre `573k` dominios, regex `h.split("\\.")` en cada consulta dentro de `Blocklist.isLikelyAdHost()`, `HashSet<>(180000)` haciendo rehashing repetido, y `MainActivity.refresh()` llamando `Blocklist.count(this)` cada segundo.

## Cambios en `android-patches/app/` (`versionCode 25`, `versionName '7.8'`)
1. **`build.gradle`**: `versionCode 25`, `versionName '7.8'`, mismo `applicationId 'com.bloqueador.anuncios'` y keystore fijo.
2. **`AdBlockVpnService.java`**:
   - Pools elásticos con **`SynchronousQueue<>()`** (cero cola congelada):
     - `dnsExecutor`: `8..48` hilos (`30s` keep-alive).
     - `connectExecutor`: `16..128` hilos (`30s` keep-alive).
     - `relayExecutor`: `32..384` hilos (`30s` keep-alive).
   - `MAX_TCP_CONNS = 512`, `udpFlows` hasta `200` (poda a `120`) y `soTimeout` de flujos UDP muertos bajado de `30000 ms → 15000 ms`.
   - Caché DNS duplicada (`MAX_DNS_CACHE = 1024`, `DNS_CACHE_TTL_MS = 180_000L`).
   - Nueva caché `O(1)` **`blockDecisionCache`** (`ConcurrentHashMap`, `2048` entradas) vía `isHostBlockedCached(host)` usada en `handleDns()` y `handleTcp()` (se limpia en `ACTION_RELOAD` y `startVpnWorker()`).
   - `connectTimeout` bajado `6000 ms → 3500 ms`, buffers TCP **`setReceiveBufferSize(65536)` / `setSendBufferSize(65536)`**, buffer de lectura **`8192 → 16384`**.
   - Notificación actualizada a `Adblock Gamer Pro v7.8`.
3. **`Blocklist.java`**:
   - `HashSet<>(600000)` inicial en `assetSet()` para evitar rehashing con `573k` dominios.
   - `isLikelyAdHost()` sin regex (`indexOf('.')` / `substring`).
   - `User-Agent: AdblockGamerPro/7.8`.
4. **`MainActivity.java`**:
   - `cachedDomainCount` y `tickCount`: deja de recalcular `Blocklist.count(this)` cada `1000 ms` (refresca al iniciar, al actualizar/recargar o cada 10 ticks).
   - Mantiene todos los fixes v7.7 del `Spinner` (`dnsSpinnerUserTouch`, `lastSyncedDnsPos`, `KEY_DNS_MIGRATED_77`, `KEY_BLOCKLIST_77_REFRESHED`) y animaciones Cyber-Reactor 2027.
   - Textos y comentarios sincronizados a `v7.8`.
5. **`DnsProviders.java` y `res/drawable/`**: `DEFAULT = 0` (`AdGuard DNS 94.140.14.14`, 36 DNS) y los **36/36** XMLs intactos.

## Compilación
Copia `android-patches/app/` encima de `app/` en `Crt2026/adblock-gamer-pro` y ejecuta `./gradlew assembleRelease` (`versionCode 25`, `versionName '7.8'`).
