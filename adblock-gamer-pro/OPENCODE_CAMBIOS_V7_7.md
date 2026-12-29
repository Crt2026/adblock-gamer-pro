# Adblock Gamer Pro v7.7 (Fix real del video de Emochi + AdGuard DNS + 5 listas 650k)

## ¿Qué mostró exactamente el video del teléfono?
1. **En el segundo `00:11`–`00:13`**, al abrir la pestaña **Filtros**, el `Spinner` de Android disparó automáticamente `onItemSelected(3)` y **revirtió el DNS otra vez a `Control D + OISD (solo DoH/DoT)`**, mostrando el aviso `DNS: Control D + OISD (solo DoH/DoT)` y reconectando el VPN a ese servidor sin UDP/53.
2. **Prueba DNS en vivo contra los dominios reales de Emochi/BidMachine/AdMob**:
   - **Control D (`76.76.2.2` / `76.76.10.2`)**: dio timeout en UDP/53 y DoT 853 (solo respondió DoH 443).
   - **DNS4EU NoAds (`86.54.11.13`)**: dejó pasar `x.thecatmachine.com`, `x.blueduckredapple.com` y `x.everestop.io`.
   - **AdGuard DNS (`94.140.14.14`)**: **bloqueó TODOS con `0.0.0.0` en 30–67 ms por UDP/53**, además de DoT (71 ms) y DoH (102 ms).
3. **El tope de `420k` en `Blocklist.java` cortó la descarga antes de llegar a `AdGuardSDNSFilter`, `1Hosts Lite` y `StevenBlack`** (por eso el video mostraba `420k` exactos).

## Cambios en `android-patches/app/` (`versionCode 24`, `versionName '7.7'`)
1. **`build.gradle`**: `versionCode 24`, `versionName '7.7'`, mismo `applicationId 'com.bloqueador.anuncios'` y keystore fijo.
2. **`DnsProviders.java`**: **`DEFAULT = 0` (`AdGuard DNS`, `94.140.14.14`)**, nota honesta en `Control D Ads + Malware (DoH)`.
3. **`Blocklist.java`**: `KEY_DNS_MIGRATED_77`, `KEY_BLOCKLIST_77_REFRESHED`, `User-Agent: AdblockGamerPro/7.7`, **orden corregido** (`AdGuardSDNSFilter` primero → `HaGeZi Pro++` → `1Hosts Lite` → `OISD Big` → `StevenBlack`), tope subido **`420000 → 650000`**, dominios Emochi/FlowGPT/BidMachine (`everestop.io/.com`, `*.emochi.com` de ads/tracking) y patrón `.everestop.` / `.appodeal.`.
4. **`AdBlockVpnService.java`**: migración automática `KEY_DNS_MIGRATED_77` (`2/3/8/18/24/25 → 0`), rotación UDP tras `2` fallos, **DoH primero para `*.freedns.controld.com`** (ahorra 2.2s de timeout en DoT 853), defaults `94.140.14.14` / `94.140.15.15`, notificación `v7.7`.
5. **`MainActivity.java`**: migración `KEY_DNS_MIGRATED_77` **antes de `loadPrefs()`**, bloqueo de `onItemSelected` automático con `dnsSpinnerUserTouch`, sincronización de `spProvider` y `tvDnsNote` en `refresh()`, recarga automática única de las 5 listas con `KEY_BLOCKLIST_77_REFRESHED`, etiqueta honesta `Excluir WhatsApp (VoIP)`.
6. **`res/drawable/`**: los **36/36** XMLs intactos.

## Nota importante después de instalar el APK v7.7
- En **Emochi**, ve a **Ajustes > Apps > Emochi > Almacenamiento > Borrar caché** una vez (porque los anuncios intersticiales pre-cargados antes de activar la VPN quedan guardados localmente en caché).
- En **Ajustes > Red e Internet > DNS privado**, asegúrate de dejarlo en **Desactivado** para que no se salte la VPN.
