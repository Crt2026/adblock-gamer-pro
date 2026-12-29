package com.bloqueador.anuncios;

import java.util.ArrayList;
import java.util.List;

/**
 * Catálogo unificado de proveedores DNS — Adblock Gamer Pro v7.7 (Edición 2027 Anti-Drop + Zero-Ads).
 * Sincronizado 1:1 con src/data/adblockRules.ts y server.ts (36 proveedores).
 * DEFAULT = 0 (AdGuard DNS · 94.140.14.14) verificado bloqueando Emochi/BidMachine/AdMob (0.0.0.0) por UDP+DoT+DoH.
 */
public final class DnsProviders {

    public static final class Provider {
        public final String key;
        public final String name;
        public final String primary;
        public final String secondary;
        public final String dotHost;
        public final String note;

        public Provider(String key, String name, String primary, String secondary, String dotHost, String note) {
            this.key = key;
            this.name = name;
            this.primary = primary;
            this.secondary = secondary;
            this.dotHost = dotHost;
            this.note = note;
        }
    }

    public static final Provider[] ALL = new Provider[] {
        new Provider("adguard", "AdGuard DNS (recomendado UDP)",
                "94.140.14.14", "94.140.15.15", "dns.adguard-dns.com",
                "Anuncios, rastreadores y malware · UDP/DoT/DoH activo 2027"),
        new Provider("adguard_family", "AdGuard Familiar",
                "94.140.14.15", "94.140.15.16", "family.adguard-dns.com",
                "Ads + protección familiar y contenido adulto (activo 2027)"),
        new Provider("controld", "Control D Ads + Malware (DoH)",
                "76.76.2.2", "76.76.10.2", "p2.freedns.controld.com",
                "Muy bueno por DoH (61ms); UDP/53 y DoT pueden dar timeout en algunas redes"),
        new Provider("controld_oisd", "Control D + OISD (solo DoH/DoT)",
                "76.76.2.32", "76.76.10.32", "x-oisd.freedns.controld.com",
                "OISD Full por DoH/DoT (sin UDP/53 directo en Control D)"),
        new Provider("controld_hagezi", "Control D + Hagezi TIF (solo amenazas)",
                "76.76.2.46", "76.76.10.46", "x-hagezi-tif.freedns.controld.com",
                "Solo phishing/malware; para ads usa Hagezi Pro/Pro++ (30-32)"),
        new Provider("controld_adguard", "Control D + AdGuard (solo DoH/DoT)",
                "76.76.2.44", "76.76.10.44", "x-adguard.freedns.controld.com",
                "Filtro AdGuard vía DoH/DoT sobre Control D"),
        new Provider("controld_stevenblack", "Control D + StevenBlack (DoH/DoT)",
                "76.76.2.35", "76.76.10.35", "x-stevenblack.freedns.controld.com",
                "Refuerzo espejo vía DoH/DoT de la lista local"),
        new Provider("controld_family", "Control D Familiar (DoH/DoT)",
                "76.76.2.3", "76.76.10.3", "p3.freedns.controld.com",
                "Anuncios, malware y contenido adulto vía DoH/DoT"),
        new Provider("mullvad", "Mullvad Adblock (retirado)",
                "194.242.2.3", "194.242.2.2", "adblock.dns.mullvad.net",
                "Servicio público retirado por Mullvad · usa Control D o DNS4EU NoAds"),
        new Provider("dns4eu", "DNS4EU Protective",
                "86.54.11.1", "86.54.11.2", "protective.joindns4.eu",
                "Red europea oficial anti-phishing y malware"),
        new Provider("dns4eu_family", "DNS4EU Familiar",
                "86.54.11.12", "86.54.11.13", "child.joindns4.eu",
                "Seguridad europea + filtro infantil"),
        new Provider("quad9", "Quad9 Malware Block",
                "9.9.9.9", "149.112.112.112", "dns.quad9.net",
                "Bloqueo de amenazas y DNSSEC estricto (no bloquea ads)"),
        new Provider("quad9_ecs", "Quad9 ECS Rápido",
                "9.9.9.11", "149.112.112.11", "dns11.quad9.net",
                "Menor ping CDN en juegos + seguridad (no bloquea ads)"),
        new Provider("nextdns", "NextDNS Anycast",
                "45.90.28.0", "45.90.30.0", "dns.nextdns.io",
                "Baja latencia global (requiere ID propio para filtrar ads)"),
        new Provider("cloudflare_security", "Cloudflare Security",
                "1.1.1.2", "1.0.0.2", "security.cloudflare-dns.com",
                "Velocidad máxima + corte de malware"),
        new Provider("cloudflare_family", "Cloudflare Familiar",
                "1.1.1.3", "1.0.0.3", "family.cloudflare-dns.com",
                "Velocidad máxima + malware y adultos"),
        new Provider("cleanbrowsing", "CleanBrowsing Security",
                "185.228.168.9", "185.228.169.9", "security-filter-dns.cleanbrowsing.org",
                "Bloqueo de phishing, spam y malware"),
        new Provider("cleanbrowsing_family", "CleanBrowsing Family",
                "185.228.168.168", "185.228.169.168", "family-filter-dns.cleanbrowsing.org",
                "Familiar + publicidad maliciosa"),
        new Provider("opendns_family", "OpenDNS FamilyShield",
                "208.67.222.123", "208.67.220.123", "familyshield.opendns.com",
                "Cisco FamilyShield anti-phishing y adultos"),
        new Provider("ahadns", "AhaDNS",
                "5.2.75.75", "185.213.26.187", "dot.nl.ahadns.net",
                "Filtro independiente de anuncios y rastreo"),
        new Provider("dns0", "DNS0.eu",
                "193.110.81.1", "185.253.5.1", "zero.dns0.eu",
                "Protección europea de amenazas y rastreo"),
        new Provider("alternate", "Alternate DNS",
                "76.76.19.19", "76.223.122.150", "dns.alternate-dns.com",
                "Filtro ligero de banners y popups"),
        new Provider("libredns", "LibreDNS Ads (DoH)",
                "116.202.176.26", "116.202.176.26", "dot.libredns.gr",
                "No-ads DoH/DoT libre sin registros (0.0.0.0)"),
        new Provider("cloudflare", "Cloudflare (sin filtro)",
                "1.1.1.1", "1.0.0.1", "cloudflare-dns.com",
                "Solo filtra el motor local de la app"),
        new Provider("mullvad_base", "Mullvad Base (retirado)",
                "194.242.2.4", "194.242.2.2", "base.dns.mullvad.net",
                "Servicio público retirado por Mullvad · usa Control D o DNS4EU NoAds"),
        new Provider("mullvad_all", "Mullvad All-in-One (retirado)",
                "194.242.2.9", "194.242.2.2", "all.dns.mullvad.net",
                "Servicio público retirado por Mullvad · usa HaGeZi Pro++ o dnsforge Hard"),
        new Provider("controld_malware", "Control D Malware (P1 · DoH)",
                "76.76.2.1", "76.76.10.1", "p1.freedns.controld.com",
                "Anti-malware y phishing ultrarrápido vía DoH/DoT"),
        new Provider("cleanbrowsing_adult", "CleanBrowsing Adult",
                "185.228.168.10", "185.228.169.10", "adult-filter-dns.cleanbrowsing.org",
                "Bloqueo estricto de contenido adulto y malware"),
        new Provider("cira_protected", "CIRA Shield Protected",
                "149.112.121.20", "149.112.122.20", "protected.canadianshield.cira.ca",
                "Escudo anti-malware y anti-phishing de alta velocidad"),
        new Provider("cira_family", "CIRA Shield Family",
                "149.112.121.30", "149.112.122.30", "family.canadianshield.cira.ca",
                "Protección familiar + malware y phishing (DoH/DoT)"),
        new Provider("controld_hagezi_pro", "Control D + HaGeZi Pro (DoH)",
                "76.76.2.41", "76.76.10.41", "x-hagezi-pro.freedns.controld.com",
                "HaGeZi Multi Pro (2027): potente bloqueo móvil sin romper apps"),
        new Provider("controld_hagezi_proplus", "Control D + HaGeZi Pro++ (DoH)",
                "76.76.2.42", "76.76.10.42", "x-hagezi-proplus.freedns.controld.com",
                "HaGeZi Pro++ (2027): máxima limpieza de ads en juegos y WebView"),
        new Provider("controld_hagezi_ultimate", "Control D + HaGeZi Ultimate (DoH)",
                "76.76.2.45", "76.76.10.45", "x-hagezi-ultimate.freedns.controld.com",
                "Ultra agresivo (2027): corta ads, rastreo, telemetría y popups"),
        new Provider("dns4eu_noads", "DNS4EU NoAds (EU 2027)",
                "86.54.11.13", "86.54.11.213", "noads.joindns4.eu",
                "Oficial europeo: UDP/53 verificado que bloquea ads (0.0.0.0)"),
        new Provider("dns4eu_child_noads", "DNS4EU Infantil + NoAds (2027)",
                "86.54.11.11", "86.54.11.211", "child-noads.joindns4.eu",
                "Oficial europeo: ads + protección infantil + malware (0.0.0.0)"),
        new Provider("dnsforge_hard", "dnsforge.de Hard (2027)",
                "49.12.222.213", "88.198.122.154", "hard.dnsforge.de",
                "Bloqueo estricto UDP + DoH (0.0.0.0) sin registros desde Alemania")
    };

    public static final int DEFAULT = 0; // AdGuard DNS (94.140.14.14) — bloquea anuncios/Emochi/BidMachine por UDP+DoT+DoH

    public static Provider get(int index) {
        if (index < 0 || index >= ALL.length) return ALL[DEFAULT];
        return ALL[index];
    }

    public static String[] allIps() {
        List<String> list = new ArrayList<>(ALL.length * 2);
        for (Provider p : ALL) {
            if (p.primary != null && !p.primary.isEmpty()) list.add(p.primary);
            if (p.secondary != null && !p.secondary.isEmpty()) list.add(p.secondary);
        }
        return list.toArray(new String[0]);
    }

    private DnsProviders() {}
}
