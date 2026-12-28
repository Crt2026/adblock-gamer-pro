package com.bloqueador.anuncios;

import java.util.ArrayList;
import java.util.List;

/**
 * Catálogo unificado de proveedores DNS — Adblock Gamer Pro v7.5 (Edición 2027).
 * Sincronizado 1:1 con src/data/adblockRules.ts y server.ts (30 proveedores).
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
        new Provider("adguard", "AdGuard DNS",
                "94.140.14.14", "94.140.15.15", "dns.adguard-dns.com",
                "Anuncios, rastreadores y malware (2027)"),
        new Provider("adguard_family", "AdGuard Familiar",
                "94.140.14.15", "94.140.15.16", "family.adguard-dns.com",
                "Ads + protección familiar y contenido adulto"),
        new Provider("controld", "Control D (Ads + Malware)",
                "76.76.2.2", "76.76.10.2", "p2.freedns.controld.com",
                "Anycast rápido contra anuncios y malware"),
        new Provider("controld_oisd", "Control D + OISD (recomendado)",
                "76.76.2.32", "76.76.10.32", "x-oisd.freedns.controld.com",
                "OISD Full: máxima cobertura sin romper apps"),
        new Provider("controld_hagezi", "Control D + Hagezi",
                "76.76.2.46", "76.76.10.46", "x-hagezi-tif.freedns.controld.com",
                "Hagezi TIF: ideal para juegos y móvil"),
        new Provider("controld_adguard", "Control D + AdGuard",
                "76.76.2.44", "76.76.10.44", "x-adguard.freedns.controld.com",
                "Filtro AdGuard optimizado sobre Control D"),
        new Provider("controld_stevenblack", "Control D + StevenBlack",
                "76.76.2.35", "76.76.10.35", "x-stevenblack.freedns.controld.com",
                "Refuerzo espejo de la lista local"),
        new Provider("controld_family", "Control D Familiar",
                "76.76.2.3", "76.76.10.3", "p3.freedns.controld.com",
                "Anuncios, malware y contenido adulto"),
        new Provider("mullvad", "Mullvad Adblock",
                "194.242.2.3", "194.242.2.2", "adblock.dns.mullvad.net",
                "Privacidad estricta sin registros + ads"),
        new Provider("dns4eu", "DNS4EU Protective",
                "86.54.11.1", "86.54.11.2", "protective.joindns4.eu",
                "Red europea oficial anti-phishing y malware"),
        new Provider("dns4eu_family", "DNS4EU Familiar",
                "86.54.11.12", "86.54.11.13", "child.joindns4.eu",
                "Seguridad europea + filtro infantil"),
        new Provider("quad9", "Quad9 Malware Block",
                "9.9.9.9", "149.112.112.112", "dns.quad9.net",
                "Bloqueo de amenazas y DNSSEC estricto"),
        new Provider("quad9_ecs", "Quad9 ECS Rápido",
                "9.9.9.11", "149.112.112.11", "dns11.quad9.net",
                "Menor ping CDN en juegos + seguridad"),
        new Provider("nextdns", "NextDNS Anycast",
                "45.90.28.0", "45.90.30.0", "dns.nextdns.io",
                "Baja latencia global DoH/DoT para móvil"),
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
        new Provider("libredns", "LibreDNS Ads",
                "116.202.176.26", "116.202.176.26", "dot.libredns.gr",
                "No-ads DoH/DoT libre sin registros"),
        new Provider("cloudflare", "Cloudflare (sin filtro)",
                "1.1.1.1", "1.0.0.1", "cloudflare-dns.com",
                "Solo filtra el motor local de la app"),
        new Provider("mullvad_base", "Mullvad Base (Ads + Malware)",
                "194.242.2.4", "194.242.2.2", "base.dns.mullvad.net",
                "Ads, rastreadores y malware sin registros (2027)"),
        new Provider("mullvad_all", "Mullvad All-in-One (Máximo)",
                "194.242.2.9", "194.242.2.2", "all.dns.mullvad.net",
                "Ads + rastreo + malware + adulto + apuestas"),
        new Provider("controld_malware", "Control D Malware (P1)",
                "76.76.2.1", "76.76.10.1", "p1.freedns.controld.com",
                "Anti-malware y phishing ultrarrápido para juegos"),
        new Provider("cleanbrowsing_adult", "CleanBrowsing Adult",
                "185.228.168.10", "185.228.169.10", "adult-filter-dns.cleanbrowsing.org",
                "Bloqueo estricto de contenido adulto y malware"),
        new Provider("cira_protected", "CIRA Shield Protected",
                "149.112.121.20", "149.112.122.20", "protected.canadianshield.cira.ca",
                "Escudo anti-malware y anti-phishing de alta velocidad"),
        new Provider("cira_family", "CIRA Shield Family",
                "149.112.121.30", "149.112.122.30", "family.canadianshield.cira.ca",
                "Protección familiar + malware y phishing (DoH/DoT)")
    };

    public static final int DEFAULT = 3;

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
