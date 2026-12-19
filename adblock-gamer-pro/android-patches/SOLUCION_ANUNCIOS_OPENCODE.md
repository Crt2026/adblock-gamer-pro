# Solución real: Por qué siguen saliendo anuncios y cómo corregirlo en `Crt2026/adblock-gamer-pro`

Este parche corrige **5 fugas reales** detectadas en `AdBlockVpnService.java` y `Blocklist.java` del APK v6.2:

## 1. Fuga crítica de DNS IPv6 (`AdBlockVpnService.java` línea 319)
**Problema:** `builder.addDnsServer(DNS_IP6)` envía consultas DNS hacia `fd00:233::1`, pero `readLoop()` descarta todo paquete IPv6 (`if (ver == 6) continue;`). Android detecta timeout en `DNS_IP6` y termina filtrando DNS por fuera o usando caché previa.

**Solución en `AdBlockVpnService.java` (`startVpnWorker`):**
- **Eliminar** `.addDnsServer(DNS_IP6)` del `VpnService.Builder`.
- **Mantener** `.addAddress(CLIENT_IP6, 64)` y `builder.addRoute("::", 0)` para capturar y descartar tráfico IPv6 directo sin darle DNS IPv6 al sistema, obligando al 100% de las consultas DNS a pasar por `10.233.233.1` (IPv4 filtrado).

## 2. Bloqueo erróneo de TCP:53 + corte de `Host:` HTTP (`AdBlockVpnService.java` líneas 987 y 1046)
**Problema:**
- Línea 987: `if (blockDot && (ip.dstPort == 853 || ip.dstPort == 53))` corta respuestas DNS largas sobre TCP:53.
- Línea 1046: `int start = idx + 7;` recorta el primer carácter del host si viene como `host:dominio.com` sin espacio.

**Solución en `AdBlockVpnService.java`:**
- Cambiar línea 987 a: `if (blockDot && ip.dstPort == 853)` (dejar TCP:53 pasar o redirigirlo, no bloquearlo como DoT).
- Cambiar línea 1046 a: `int start = idx + 6;` (ya se hace `.trim()` después).
- Añadir en `RESOLVER_IPS`: `"76.76.2.32"`, `"76.76.10.32"`, `"76.76.2.2"`, `"76.76.2.46"`, `"94.140.14.14"`, `"94.140.15.15"`, `"86.54.11.1"`, `"193.110.81.1"` para cortar DoH directo de navegadores y WebViews.

## 3. `ACTION_RELOAD` no recargaba todos los interruptores (`AdBlockVpnService.java` línea 199)
**Solución:** En `ACTION_RELOAD` recargar `blockAll`, `sniMode`, `metaBlock`, `blockQuic`, `blockDot`, `notifyBlocks` y llamar a `Blocklist.load(AdBlockVpnService.this, blockAll)`.

## 4. Patrones faltantes en `Blocklist.java` (`matchesTotalPattern` + `TOTAL_BLOCK_DOMAINS`)
**Problema:** `matchesTotalPattern` solo buscaba `h.startsWith(kw + ".")` o `h.contains("." + kw + ".")`, dejando pasar subdominios como `ads.vungle.com`, `ads-sg.tiktok.com`, `adserver-us...`, `video-ad-stats...`, `banner-cdn...`.

**Solución en `Blocklist.java`:**
- Ampliar `matchesTotalPattern(String h)` para bloquear también:
  - `h.startsWith("ads.") || h.startsWith("ad.") || h.startsWith("adx.") || h.startsWith("ads-") || h.contains(".ads.") || h.contains(".adx.")`
  - `h.contains("adserver") || h.contains("adsdk") || h.contains("videoad") || h.contains("video-ad") || h.contains("popunder") || h.contains("banner")`
- Añadir a `TOTAL_BLOCK_DOMAINS`: `amazon-adsystem.com`, `aax.amazon-adsystem.com`, `ads.inmobi.com`, `ads.vungle.com`, `ads.chartboost.com`, `ads.pubmatic.com`, `ads-sg.tiktok.com`, `api16-access-sg.pangle.io`, `mon.byteoversea.com`, `moloco.com`, `adsterra.com`, `popcash.net`, `hilltopads.net`, `clickadu.com`, `monetag.com`, `mgid.com`, `revcontent.com`, `propellerads.com`, `exoclick.com`, `adservice.google.com.mx`, `adservice.google.com.ar`, `adservice.google.com.co`, `adservice.google.com.pe`, `adservice.google.com.br`.

## 5. Ajustes obligatorios en el teléfono Android (evita el salto del sistema)
1. **Ajustes > Red e Internet / Conexiones > DNS privado** -> cambiar de *Automático* a **Desactivado** (si está activo, Android envía el DNS por fuera del túnel `tun0`).
2. **Chrome > Configuración > Privacidad y seguridad > Usar DNS seguro** -> **Desactivar** (para que Chrome no use DoH propio saltándose el filtro).
3. Dentro de **Adblock Gamer Pro** -> pestaña **Filtros** -> pulsar **Actualizar listas ahora** (descarga +204.312 dominios de HaGeZi Pro + StevenBlack) y **borrar la caché** del juego antes de abrirlo.
