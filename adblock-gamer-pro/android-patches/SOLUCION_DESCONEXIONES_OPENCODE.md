# Parche v7.7 (Fix video Emochi + AdGuard DNS + 5 listas 650k) listo para copiar

Copia `android-patches/app/` encima de `app/` en `Crt2026/adblock-gamer-pro` y ejecuta `./gradlew assembleRelease` (`versionCode 24`, `versionName '7.7'`, `applicationId 'com.bloqueador.anuncios'`).

## Resumen de correcciones v7.7
- **`MainActivity.java`**: corrige el bug real captado en el video donde abrir la pestaña **Filtros** disparaba `spProvider.onItemSelected(3)` y revertía el DNS a `Control D + OISD (solo DoH/DoT)`. Ahora migra `KEY_DNS_MIGRATED_77` antes de `loadPrefs()`, ignora disparos automáticos del `Spinner` (`dnsSpinnerUserTouch`), sincroniza `spProvider` en `refresh()` y fuerza una actualización de las 5 listas (`KEY_BLOCKLIST_77_REFRESHED`).
- **`DnsProviders.java`**: `DEFAULT = 0` (**AdGuard DNS `94.140.14.14`**), probado en vivo bloqueando `pagead2.googlesyndication.com`, `googleads.g.doubleclick.net`, `x.thecatmachine.com`, `x.blueduckredapple.com`, `api.mollyflow.com` y `x.everestop.io` con `0.0.0.0` (30–67 ms).
- **`Blocklist.java`**: pone `AdGuardSDNSFilter` primero (especializado en anuncios in-app móviles), sube el límite de `420000 → 650000` para fusionar las 5 listas completas (`AdGuard`, `HaGeZi Pro++`, `1Hosts Lite`, `OISD Big`, `StevenBlack`), y añade dominios de Emochi/FlowGPT/BidMachine (`everestop.io/.com`).
- **`AdBlockVpnService.java`**: migración `KEY_DNS_MIGRATED_77`, rotación UDP más rápida y DoH primero para `Control D` (evita 2.2s de timeout en DoT 853).
- **36/36 XML drawables intactos** en `android-patches/app/src/main/res/drawable/`.
