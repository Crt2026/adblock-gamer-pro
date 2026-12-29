package com.bloqueador.anuncios;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Lista de dominios publicitarios orientada a juegos móviles y apps Android (v7.8 · Turbo Speed + Zero-Ads). */
public final class Blocklist {

    public static final String PREFS = "bloqueo_prefs";
    public static final String KEY_CUSTOM_BLOCK = "custom_block";
    public static final String KEY_CUSTOM_ALLOW = "custom_allow";
    public static final String KEY_SNI_MODE = "sni_mode";
    public static final String KEY_BLOCK_QUIC = "block_quic";
    public static final String KEY_BLOCK_DOT = "block_dot";
    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_AUTO_START = "auto_start";
    public static final String KEY_DNS_PROVIDER = "dns_provider";
    public static final String KEY_DNS_MIGRATED_32 = "dns_migrated_32";
    public static final String KEY_DNS_MIGRATED_76 = "dns_migrated_76";
    public static final String KEY_DNS_MIGRATED_77 = "dns_migrated_77";
    public static final String KEY_BLOCKLIST_77_REFRESHED = "blocklist_77_refreshed";
    public static final String KEY_CUSTOM_DNS = "custom_dns";
    public static final String KEY_META_BLOCK = "meta_block";
    public static final String KEY_NOTIFY_BLOCKS = "notify_blocks";
    public static final String KEY_BLOCK_ALL = "block_all";
    public static final String KEY_VIDEO_BLOCK = "video_ads_block";
    public static final String KEY_HONOR_TELEMETRY = "honor_telemetry_block";
    public static final String KEY_NETWORK_SCOPE = "network_scope";
    public static final String KEY_BLOCKLIST_VERSION = "blocklist_version";
    public static final String KEY_ANTI_DISCONNECT = "anti_disconnect";
    public static final String KEY_BATTERY_SAVER = "battery_saver";

    private static final String[] BUILTIN = {
        // Google / AdMob / DoubleClick / IMA / Medición
        "googleadservices.com", "doubleclick.net", "googlesyndication.com",
        "googleadapis.com", "googleads.com", "adservice.google.com",
        "ads.google.com", "pagead2.googlesyndication.com",
        "securepubads.g.doubleclick.net", "googletagservices.com",
        "imasdk.googleapis.com", "fundingchoicesmessages.google.com",
        "adtrafficquality.google", "ep1.adtrafficquality.google",
        "ep2.adtrafficquality.google", "csi.gstatic.com", "app-measurement.com",
        "adservice.google.cl", "adservice.google.es", "adservice.google.com.mx",
        "adservice.google.com.ar", "adservice.google.com.co", "adservice.google.com.pe",
        "adservice.google.com.br",
        // Meta Audience Network
        "facebook.net", "facebookads.com", "audiencenetwork.com",
        "an.facebook.com", "ads.facebook.com", "fbads.com",
        // AppLovin / MAX / SafeDK
        "applovin.com", "app-lovin.com", "applvn.com", "al-cdn.com",
        "safedk.com", "rt.applovin.com",
        // Unity Ads (sin bloquear unity3d.com completo para no romper multijugador)
        "unityads.unity3d.com", "unityads.com", "config.unityads.unity3d.com",
        "unity3dusercontent.com", "config.uca.cloud.unity3d.com",
        "cdp.cloud.unity3d.com", "ads-privacy-api.prd.mz.internal.unity3d.com",
        "ads-game-configuration-master.ads.prd.ie.internal.unity3d.com",
        "thind-gke-usea.prd.data.corp.unity3d.com", "httpkafka.unityads.unity3d.com",
        // ironSource / LevelPlay / Supersonic
        "ironsource.com", "ironsrc.com", "ironsrc.mobi",
        "supersonicads.com", "supersonic.com", "isnssdk.com", "atom-data.io",
        // Vungle / Liftoff
        "vungle.com", "vungleads.com", "liftoff.io", "liftoff-creatives.io",
        // Pangle / ByteDance / TikTok Ads
        "pangle.io", "pangle-ads.com", "pangolin.com", "panglesdk.com",
        "pangolin-sdk-toutiao.com", "pangolin-sdk-toutiao-b.com", "pangolin-sdk-toutiao1.com",
        "pangolin16.sgsnssdk.com", "byteadx.com", "pglstatp.com", "byteadserving.com",
        "byteoversea.com", "ibytedtos.com", "tiktokads.com", "ads.tiktok.com",
        // Mintegral / Mobvista / Rayjump / Mollyflow / TopOn / TradPlus
        "mintegral.com", "mintegral.net", "mintegrals.com", "mtgads.com",
        "rayjump.com", "analytics-ios.rayjump.com", "mobvista.com",
        "mollyflow.com", "mmtk.mollyflow.com", "mmds.mollyflow.com",
        "anythinktech.com", "toponad.com", "tradplusad.com", "tradplus.com",
        "adtiming.com", "openmediation.com", "tappx.com",
        // Dominios camuflados / rotativos vistos en Emochi y SDKs móviles (BidMachine / Appodeal)
        "thecatmachine.com", "x.thecatmachine.com",
        "blueduckredapple.com", "x.blueduckredapple.com",
        "everestop.io", "x.everestop.io", "everestop.com", "x.everestop.com",
        "data-ingestion.emochi.com", "ads.emochi.com", "ad.emochi.com",
        "adx.emochi.com", "track.emochi.com", "tracking.emochi.com",
        "events.emochi.com", "metrics.emochi.com", "analytics.emochi.com",
        "telemetry.emochi.com", "ads.flowgpt.com", "analytics.flowgpt.com",
        "telemetry.flowgpt.com", "events.flowgpt.com", "data-ingestion.flowgpt.com",
        "appsflyersdk.com", "launches.appsflyersdk.com", "inapps.appsflyersdk.com",
        "attr.appsflyersdk.com", "cdn-settings.appsflyersdk.com",
        // Bigo / BidMachine / Appodeal / HyprMX / Ogury / Start.io / Digital Turbine
        "bigo.sg", "bigoad.com", "bidmachine.io", "bm-cdn.com",
        "appodeal.com", "appodealx.com", "ogury.com", "ogury.co", "presage.io",
        "hyprmx.com", "digitalturbine.com", "dtignite.com",
        "fyber.com", "inner-active.com", "inner-active.mobi",
        "startapp.com", "startappservice.com", "startappexchange.com", "start.io",
        "smaato.net", "smaato.com", "verve.com", "pubnative.net",
        "kidoz.net", "superawesome.tv", "yodo1.com", "yodo1api.com",
        // Moloco / AdColony / Chartboost / InMobi / Tapjoy / Yandex / VK / Medición
        "moloco.com", "molocoads.com", "adsmoloco.com", "moloco-ads.com",
        "dsp-api.moloco.com", "sdkopmetrics-us.dsp-api.moloco.com",
        "adcolony.com", "chartboost.com",
        "inmobi.com", "inmobicdn.net", "tapjoy.com",
        "doubleverify.com", "adsafeprotected.com", "moatads.com", "omid.io",
        "adx.ads.oppomobile.com", "ads.heytapmobile.com", "ads.xiaomi.com",
        "ad.xiaomi.com", "sdkconfig.ad.xiaomi.com",
        "metrics-drcn.dt.hihonorcloud.com", "metrics.data.hicloud.com",
        "metrics-dre.dt.hicloud.com", "logservice.hicloud.com",
        "yandexadexchange.net", "ads.vk.com", "mytarget.ru", "ad.mail.ru",
        // Exchanges, SSP y atribución publicitaria
        "pubmatic.com", "rubiconproject.com", "openx.net",
        "criteo.com", "criteo.net", "casalemedia.com", "bidswitch.net",
        "smartadserver.com", "adform.net", "somoaudience.com", "yieldmo.com",
        "triplelift.com", "3lift.com", "indexww.com", "sharethrough.com",
        "mobfox.com", "tapdaq.com", "admost.com", "mopub.com",
        "vpon.com", "adnxs.com", "adsrvr.org", "spotxchange.com", "spotx.tv",
        "tremorhub.com", "teads.tv", "taboola.com", "outbrain.com",
        "revcontent.com", "mgid.com", "propellerads.com", "kargo.com",
        "flurry.com", "adjust.com", "kochava.com", "singular.net", "tenjin.io", "branch.io",
        // DoH / DoT (impide que apps, Chrome o WebView salten el filtro DNS)
        "dns.google", "dns.google.com", "dns64.dns.google",
        "cloudflare-dns.com", "chrome.cloudflare-dns.com",
        "1dot1dot1dot1.cloudflare-dns.com", "security.cloudflare-dns.com",
        "family.cloudflare-dns.com", "mozilla.cloudflare-dns.com",
        "dns.quad9.net", "dns9.quad9.net", "dns10.quad9.net", "dns11.quad9.net",
        "doh.opendns.com", "familyshield.opendns.com",
        "dns.adguard.com", "dns.adguard-dns.com", "unfiltered.adguard-dns.com",
        "family.adguard-dns.com", "doh.libredns.gr", "dot.libredns.gr",
        "doh.cleanbrowsing.org", "security-filter-dns.cleanbrowsing.org",
        "adult-filter-dns.cleanbrowsing.org", "family-filter-dns.cleanbrowsing.org",
        "dns.nextdns.io", "dns1.nextdns.io", "dns2.nextdns.io",
        "dns.switch.ch", "dns.mullvad.net", "adblock.dns.mullvad.net",
        "all.dns.mullvad.net", "extended.dns.mullvad.net", "base.dns.mullvad.net",
        "family.dns.mullvad.net",
        "p1.freedns.controld.com", "p2.freedns.controld.com", "p3.freedns.controld.com",
        "freedns.controld.com", "dns.controld.com", "family.freedns.controld.com",
        "dot.nl.ahadns.net", "zero.dns0.eu",
        "x-oisd.freedns.controld.com", "x-hagezi-tif.freedns.controld.com",
        "x-hagezi-pro.freedns.controld.com", "x-hagezi-proplus.freedns.controld.com",
        "x-hagezi-ultimate.freedns.controld.com",
        "x-adguard.freedns.controld.com", "x-stevenblack.freedns.controld.com",
        "protective.joindns4.eu", "child.joindns4.eu", "noads.joindns4.eu",
        "child-noads.joindns4.eu", "unfiltered.joindns4.eu",
        "protected.canadianshield.cira.ca", "family.canadianshield.cira.ca",
        "private.canadianshield.cira.ca",
        "dnsforge.de", "clean.dnsforge.de", "hard.dnsforge.de",
        "sky.rethinkdns.com", "doh.dns.sb", "dns.sb", "doh.tiar.app",
        "dns.digitale-gesellschaft.ch", "doh.ffmuc.net", "dot.ffmuc.net",
        "dns.alternate-dns.com", "dns.twnic.tw",
        // Nuevos SDKs de anuncios en juegos y apps 2026-2027
        "admob.com", "admob.googleapis.com", "ade.googlesyndication.com",
        "static.googlesyndication.com", "ad.googlesyndication.com", "s2.2mdn.net",
        "stats.g.doubleclick.net", "cm.g.doubleclick.net", "fls.doubleclick.net",
        "m.doubleclick.net", "google-analytics.com", "ssl.google-analytics.com",
        "region1.google-analytics.com", "region1.app-measurement.com",
        "a4.applovin.com", "assets.applovin.com", "b.applovin.com", "d.applvn.com",
        "edge.applovin.com", "event.applovin.com", "events.applovin.com",
        "imp.applovin.com", "md.applovin.com", "ms4.applovin.com",
        "prod-ms.applovin.com", "res.applovin.com", "vid.applovin.com", "sdk.applovin.com",
        "adserver.unityads.unity3d.com", "cdn-highwinds.unityads.unity3d.com",
        "events.mz.unity3d.com", "publisher-config.unityads.unity3d.com",
        "webview-assets.unityads.unity3d.com", "unityads.unitychina.cn",
        "init.ironsource.mobi", "outcome-ssp.supersonicads.com",
        "outcome-v2.supersonicads.com", "ow.supersonicads.com",
        "ssp.ironsource.com", "rv-mobile.supersonicads.com",
        "logs.ironsource.com", "config.ironsrc.mobi",
        "api-access.pangolin-sdk-toutiao.com", "api-access.pangolin-sdk-toutiao-b.com",
        "is.snssdk.com", "log.snssdk.com", "mon.snssdk.com",
        "analytics.byteoversea.com", "mcs-va.tiktokv.com", "mcs-sg.tiktokv.com",
        "ads.kuaishou.com", "open.e.kuaishou.com",
        "gdt.qq.com", "mi.gdt.qq.com", "e.qq.com", "c.gdt.qq.com",
        "v.gdt.qq.com", "t.gdt.qq.com", "sdk.e.qq.com", "pgdt.gtimg.cn",
        "ad.bigosg.net", "ssp.bigoad.com", "adn.rayjump.com", "hb.rayjump.com",
        "configure.rayjump.com", "analytics.mintegral.net", "api.mintegral.net",
        "config.vungle.com", "report.api.vungle.com", "cdn-lb.vungle.com", "ingest.vungle.com",
        "api.liftoff.io", "ads.liftoff.io", "click.liftoff.io",
        "adserver.moloco.com", "event-api.moloco.com", "sdkapi.moloco.com",
        "live.chartboost.com", "da.chartboost.com", "ssp.chartboost.com",
        "metrics.chartboost.com", "events.chartboost.com",
        "telemetry.inmobi.com", "supply.inmobicdn.net",
        "info.startappservice.com", "init.startappservice.com", "req.startappservice.com",
        "dtsdk.digitalturbine.com", "api.fyber.com", "event.fyber.com",
        "wv.inner-active.mobi", "cdn2.inner-active.mobi",
        "ads.meta.com", "tr.facebook.com", "connect.facebook.net",
        "ads-twitter.com", "ads-api.x.com", "analytics.twitter.com",
        "ads.snapchat.com", "mads.amazon-adsystem.com", "c.amazon-adsystem.com",
        "events.reddit.com", "alb.reddit.com", "ad.reddit.com",
        "ads-fa.spotify.com", "log.spotify.com", "adeventtracker.spotify.com",
        "analytics.spotify.com", "ads.twitch.tv",
        // Popups, redirecciones y offerwalls 2027
        "popcash.net", "exoclick.com", "juicyads.com", "trafficjunky.com",
        "trafficstars.com", "clickadu.com", "adsterra.com",
        "highperformanceformat.com", "effectivegatecpm.com", "profitablegatecpm.com",
        "hilltopads.com", "monetag.com", "alwingulla.com", "pushground.com",
        "richads.com", "evadav.com", "galaksion.com", "a-ads.com", "admaven.com",
        "bitmedia.io", "coinzilla.com", "tapresearch.com", "bitlabs.ai",
        "ayetstudios.com", "adgem.com", "offertoro.com", "lootably.com",
        "torox.io", "adjoe.io", "playtimeads.com", "iasds01.com", "media.net",
        "contextual.media.net", "adcash.com", "realsrv.com", "topcreativeformat.com"
    };

    /** v7.0 - "Bloqueo total de anuncios (de todo)": almacenado sin duplicar los 204k dominios base. */
    private static final String[] TOTAL_BLOCK_DOMAINS = {
        "ads.youtube.com", "ad.youtube.com", "ad.doubleclick.net", "static.doubleclick.net",
        "s0.2mdn.net", "tpc.googlesyndication.com", "securepubads.g.doubleclick.net",
        "pubmatic.com", "openx.net", "rubiconproject.com", "adnxs.com", "casalemedia.com",
        "criteo.com", "criteo.net", "taboola.com", "outbrain.com", "adcolony.com",
        "chartboost.com", "inmobi.com", "inmobicdn.net", "mopub.com", "flurry.com",
        "scorecardresearch.com", "moatads.com", "doubleverify.com",
        "analytics.tiktok.com", "pixel.facebook.com", "ads-api.twitter.com",
        "ads.pinterest.com", "adjust.com", "app.adjust.com", "branch.io",
        "app.appsflyer.com", "appsflyersdk.com", "kochava.com", "singular.net",
        "banner.adcomplicated.com", "popads.net", "popunder.adcomplicated.com",
        "adservice.google.com", "pagead2.googlesyndication.com",
        "app-measurement.com", "firebaselogging-pa.googleapis.com",
        "firebaselogging.googleapis.com", "firebaseinstallations.googleapis.com",
        "an.facebook.com", "ads.linkedin.com", "px.ads.linkedin.com", "analytics.google.com",
        "www.googleadservices.com", "www.googletagmanager.com",
        "www.googletagservices.com", "bat.bing.com", "ads.yahoo.com",
        "ads.yap.yahoo.com", "appmetrica.yandex.com", "mc.yandex.ru",
        "api2.branch.io", "events.appsflyer.com", "register.appsflyer.com",
        "sdk.iad-01.braze.com", "sdk.fra-01.braze.com",
        "wd.adcolony.com", "ads30.adcolony.com",
        "events3alt.adcolony.com", "adc3-launch.adcolony.com",
        "ads.mopub.com", "api.vungle.com",
        "config.unityads.unity3d.com", "auction.unityads.unity3d.com",
        "webview.unityads.unity3d.com", "publisher-event.unityads.unity3d.com",
        "init.supersonicads.com", "outcome.supersonicads.com",
        "ads.ironsrc.com", "track.ironsrc.com",
        "ms.applovin.com", "rt.applovin.com", "d.applovin.com",
        "ads.api.vungle.com", "adx.ads.vungle.com",
        "t.appsflyer.com", "impression.appsflyer.com",
        "tiktokv.com", "mon.tiktokv.com", "log-va.tiktokv.com",
        "log.byteoversea.com", "xlog.byteoversea.com",
        "cdn-adn-https.rayjump.com", "analytics.rayjump.com",
        "setting.rayjump.com", "net.rayjump.com",
        "tk.anythinktech.com", "api.anythinktech.com", "da.anythinktech.com",
        "pangle.io", "api16-access-sg.pangle.io", "log-sg.pangle.io",
        "bidder.criteo.com", "gum.criteo.com", "static.criteo.net",
        "ads.inmobi.com", "i.w.inmobi.com", "telemetry.sdk.inmobi.com",
        "cdn.liftoff.io", "impression-europe.liftoff.io",
        "ads.bidmachine.io", "api.bidmachine.io",
        "s.amazon-adsystem.com", "aax.amazon-adsystem.com",
        "z.moatads.com", "px.moatads.com",
        "sb.scorecardresearch.com", "b.scorecardresearch.com",
        "tr.snapchat.com", "sc-static.net", "app-analytics.snapchat.com",
        "beacons.gcp.gvt2.com", "beacons.gvt2.com",
        "adservice.google.es", "adservice.google.cl", "adservice.google.com.mx",
        // Emochi / FlowGPT y redes de anuncios comunes en apps de chat IA
        "api.mollyflow.com", "adx.mollyflow.com", "ads.mollyflow.com",
        "x.mollyflow.com", "mmtk.mollyflow.com", "mmds.mollyflow.com",
        "thecatmachine.com", "x.thecatmachine.com", "blueduckredapple.com", "x.blueduckredapple.com",
        "toponadss.com", "ssp.toponadss.com", "adx-os.toponadss.com",
        "tpbid.com", "log.tpbid.com", "api.tpbid.com",
        "anythinktech.com", "toponad.com", "tradplusad.com", "tradplus.com",
        "sg.tdatamaster.com", "aa.birdgesdk.com",
        "bidmachine.io", "ssp.bidmachine.io", "x.everestop.io",
        "yodo1.com", "api.yodo1.com", "sdk.yodo1.com", "ro.yodo1api.com",
        "bigoad.com", "ad.bigoad.com", "api.bigoad.com", "sg-static.bigoad.com",
        "mtgglobals.com", "cdn-adn-https.mtgglobals.com",
        "adsmoloco.com", "sdkopmetrics-us.dsp-api.moloco.com",
        "l.doubleclick.net", "googleads4.g.doubleclick.net",
        "adclick.g.doubleclick.net", "googleadservices.com",
        "pagead-googlehosted.l.google.com", "partnerad.l.doubleclick.net",
        "adsafeprotected.com", "dt.adsafeprotected.com", "pixel.adsafeprotected.com",
        "crashlyticsreports-pa.googleapis.com", "firebase-settings.crashlytics.com",
        "impression.link", "tracking.lenzmx.com", "ads.pubmatic.com",
        "hbopenbid.pubmatic.com", "image8.pubmatic.com",
        "ow.pubmatic.com", "simage2.pubmatic.com",
        "config.inmobi.com", "et.w.inmobi.com",
        "i.l.inmobicdn.net", "i.l-dsp.inmobicdn.net",
        "api.applovin.com", "a.applovin.com", "img.applovin.com",
        "pdn.applovin.com", "prod-a.applovin.com", "stage-a.applovin.com",
        "events.ads.vungle.com", "logs.ads.vungle.com",
        "adx-fra.op.hicloud.com", "events.op.hicloud.com",
        "metrics-drcn.dt.hihonorcloud.com", "metrics.data.hicloud.com",
        "dsp-adcreative-prod.zeus.monarch.kargo.com",
        "doh.dns.apple.com", "mask.icloud.com", "dns.alidns.com", "doh.pub"
    };

    private static final Set<String> TOTAL_EXTRA_SET = buildDomainSet(TOTAL_BLOCK_DOMAINS);

    /** v7.0 - Servidores de video-ads pre-roll / mid-roll (YouTube Ads, IMA, Teads, SpotX, JWPlayer). */
    private static final String[] VIDEO_AD_DOMAINS = {
        "imasdk.googleapis.com", "dai.google.com", "ads.youtube.com",
        "ad.youtube.com", "s0.2mdn.net", "s1.2mdn.net",
        "teads.tv", "a.teads.tv", "t.teads.tv",
        "spotx.tv", "spotxchange.com", "search.spotxchange.com",
        "vdo.ai", "a.vdo.ai", "jwpltx.com", "jwpcdn.com",
        "tremorhub.com", "springserve.com", "vid.springserve.com",
        "innovid.com", "s.innovid.com", "fwmrm.net", "2mdn.net",
        "video-ad-stats.googlesyndication.com", "pubads.g.doubleclick.net"
    };

    private static final Set<String> VIDEO_AD_SET = buildDomainSet(VIDEO_AD_DOMAINS);

    /** v7.6 - Telemetría OEM / anuncios del sistema en HONOR, MagicOS, Huawei, Xiaomi, Oppo, Vivo, Samsung y Transsion. */
    private static final String[] HONOR_TELEMETRY_DOMAINS = {
        "metrics-drcn.dt.hihonorcloud.com", "metrics-dre.dt.hihonorcloud.com",
        "metrics-dra.dt.hihonorcloud.com", "logservice.hihonorcloud.com",
        "adx-drcn.op.hihonorcloud.com", "adx-dre.op.hihonorcloud.com",
        "adx-dra.op.hihonorcloud.com", "events-drcn.op.hihonorcloud.com",
        "events-dre.op.hihonorcloud.com", "metrics.data.hicloud.com",
        "metrics1.data.hicloud.com", "metrics2.data.hicloud.com",
        "logservice.hicloud.com", "adx-fra.op.hicloud.com",
        "events.op.hicloud.com", "ads.huawei.com", "pps-api.hicloud.com",
        "ads.xiaomi.com", "ad.xiaomi.com", "sdkconfig.ad.xiaomi.com",
        "api.ad.xiaomi.com", "global.ad.xiaomi.com", "ad.intl.xiaomi.com",
        "zeus.ad.xiaomi.com", "tracker.xiaomi.com", "mistat.xiaomi.com",
        "tracking.intl.miui.com", "data.mistat.xiaomi.com",
        "adx.ads.oppomobile.com", "adsfs.oppomobile.com", "ck.ads.oppomobile.com",
        "data.ads.oppomobile.com", "ads.heytapmobile.com",
        "adreq.vivo.com.cn", "adlog.vivo.com.cn", "vcardsdkservice.vivo.com.cn",
        "samsungads.com", "config.samsungads.com", "events.samsungads.com",
        "lcprd1.samsungcloudsolution.net", "log-config.samsungacr.com",
        "ads.infinix.com", "ads.tecno.com", "ads.transsion.com", "ads.realme.com"
    };

    private static final Set<String> HONOR_TELEMETRY_SET = buildDomainSet(HONOR_TELEMETRY_DOMAINS);

    private static Set<String> buildDomainSet(String[] domains) {
        Set<String> s = new HashSet<>(domains.length * 2);
        for (String d : domains) {
            String n = norm(d);
            if (!TextUtils.isEmpty(n)) s.add(n);
        }
        return Collections.unmodifiableSet(s);
    }

    /** Tokens de "bloqueo total" que complementan la lista de dominios. */
    private static final String[] TOTAL_BLOCK_KEYWORDS = {
        "banner", "popunder", "popup", "video-ads", "videoad", "adserver",
        "adservice", "adx", "pixel", "telemetry", "tracker", "tracking",
        "beacon", "sponsor", "analytics", "metrics", "advertising", "adclick",
        "adform", "adnxs", "adsafeprotected", "adsrvr", "adtech", "adtrack",
        "affiliate", "doubleclick", "googlesyndication", "googleadservices",
        "adsystem", "app-measurement", "crashlytics", "syndication", "promoted"
    };

    private static volatile Set<String> ASSET_SET;

    private static Set<String> assetSet(Context c) {
        if (ASSET_SET != null) return ASSET_SET;
        synchronized (Blocklist.class) {
            if (ASSET_SET != null) return ASSET_SET;
            Set<String> set = new HashSet<>(600000);
            for (String b : BUILTIN) set.add(norm(b));
            try {
                File downloaded = new File(c.getFilesDir(), "ad_domains.txt");
                InputStream in = downloaded.exists()
                        ? new java.io.FileInputStream(downloaded)
                        : c.getAssets().open("ad_domains.txt");
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(in, StandardCharsets.UTF_8), 65536)) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        String n = norm(line);
                        if (!TextUtils.isEmpty(n)) set.add(n);
                    }
                }
            } catch (Exception ignored) {
            }
            ASSET_SET = Collections.unmodifiableSet(set);
            return ASSET_SET;
        }
    }

    public static final class RuleSet {
        private final Set<String> base;
        private final Set<String> extraTotal;
        private final Set<String> extraVideo;
        private final Set<String> extraHonor;
        private final Set<String> customBlock;
        private final Set<String> customAllow;
        private final boolean blockAll;
        private final boolean videoBlock;
        private final boolean honorTelemetry;

        RuleSet(Set<String> base, Set<String> extraTotal,
                Set<String> extraVideo, Set<String> extraHonor,
                Set<String> cb, Set<String> ca,
                boolean blockAll, boolean videoBlock, boolean honorTelemetry) {
            this.base = base;
            this.extraTotal = extraTotal;
            this.extraVideo = extraVideo;
            this.extraHonor = extraHonor;
            this.customBlock = cb;
            this.customAllow = ca;
            this.blockAll = blockAll;
            this.videoBlock = videoBlock;
            this.honorTelemetry = honorTelemetry;
        }

        public boolean isBlocked(String host) {
            String h = norm(host);
            if (TextUtils.isEmpty(h)) return false;
            int i = -1;
            while (true) {
                String part = h.substring(i + 1);
                if (customAllow.contains(part)) return false;
                i = h.indexOf('.', i + 1);
                if (i < 0 || i == h.length() - 1) break;
            }
            i = -1;
            while (true) {
                String part = h.substring(i + 1);
                if (base.contains(part) || customBlock.contains(part)
                        || (blockAll && extraTotal.contains(part))
                        || (videoBlock && extraVideo.contains(part))
                        || (honorTelemetry && extraHonor.contains(part))) {
                    return true;
                }
                i = h.indexOf('.', i + 1);
                if (i < 0 || i == h.length() - 1) break;
            }
            return matchesAdPattern(h)
                    || (blockAll && matchesTotalPattern(h))
                    || (videoBlock && matchesVideoPattern(h))
                    || (honorTelemetry && matchesHonorTelemetryPattern(h));
        }

        private static boolean matchesVideoPattern(String h) {
            return h.contains("videoad") || h.contains("video-ads")
                    || h.contains(".imasdk.") || h.contains(".teads.")
                    || h.contains(".spotx") || h.contains(".springserve.")
                    || h.contains(".innovid.") || h.contains(".fwmrm.");
        }

        private static boolean matchesHonorTelemetryPattern(String h) {
            return h.endsWith(".hihonorcloud.com") && (h.contains("metrics") || h.contains("logservice") || h.contains("adx") || h.contains("events"))
                    || (h.endsWith(".hicloud.com") && (h.contains("metrics") || h.contains("logservice") || h.contains("adx") || h.contains("events")));
        }

        /** v7.0: patrones adicionales del modo "Bloqueo total de anuncios (de todo)". */
        private static boolean matchesTotalPattern(String h) {
            if (isLikelyAdHost(h)) return true;
            for (String kw : TOTAL_BLOCK_KEYWORDS) {
                if (h.equals(kw) || h.startsWith(kw + ".") || h.contains("." + kw + ".")
                        || h.contains("-" + kw + ".") || h.contains(kw + "-")
                        || h.startsWith(kw)) {
                    return true;
                }
            }
            return false;
        }

        /** Heurística rápida sin regex split(): subdominios tipo ads.*, ad.*, adx.*, track.*, metrics.*, etc. */
        private static boolean isLikelyAdHost(String h) {
            int dot = h.indexOf('.');
            if (dot <= 0) return false;
            String l0 = h.substring(0, dot);
            return l0.equals("ads") || l0.equals("ad") || l0.equals("adv")
                    || l0.equals("adx") || l0.equals("adserver")
                    || l0.equals("adservice") || l0.equals("analytics")
                    || l0.equals("tracking") || l0.equals("tracker")
                    || l0.equals("telemetry") || l0.equals("metrics")
                    || l0.equals("pixel") || l0.equals("beacon")
                    || l0.equals("measure") || l0.equals("stats")
                    || l0.equals("banner") || l0.equals("videoad")
                    || l0.equals("popup") || l0.startsWith("ads-")
                    || l0.startsWith("ad-") || l0.startsWith("adx-")
                    || l0.startsWith("track-") || l0.startsWith("analytics-")
                    || l0.startsWith("pixel-") || l0.startsWith("telemetry-")
                    || l0.startsWith("metrics-");
        }

        private static boolean matchesAdPattern(String h) {
            if (h.startsWith("adservice.google.")) return true;
            return h.contains(".moloco.") || h.contains(".adsmoloco.")
                    || h.contains(".rayjump.") || h.contains(".mintegral.")
                    || h.contains(".mollyflow.") || h.contains(".thecatmachine.")
                    || h.contains(".blueduckredapple.") || h.contains(".applovin.")
                    || h.contains(".applvn.") || h.contains(".pangle.")
                    || h.contains(".bidmachine.") || h.contains(".unityads.")
                    || h.contains(".everestop.") || h.contains(".appodeal.")
                    || h.contains(".ironsrc.") || h.contains(".ironsource.")
                    || h.contains(".vungle.") || h.contains(".doubleclick.")
                    || h.contains(".googlesyndication.") || h.contains(".googleadservices.")
                    || h.contains(".adtrafficquality.") || h.contains(".appsflyersdk.")
                    || h.contains(".toponadss.") || h.contains(".tpbid.");
        }

        public int size() {
            return base.size() + customBlock.size()
                    + (blockAll ? extraTotal.size() : 0)
                    + (videoBlock ? extraVideo.size() : 0)
                    + (honorTelemetry ? extraHonor.size() : 0);
        }

        public int allowedSize() { return customAllow.size(); }
    }

    public static RuleSet load(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return load(c,
                p.getBoolean(KEY_BLOCK_ALL, true),
                p.getBoolean(KEY_VIDEO_BLOCK, true),
                p.getBoolean(KEY_HONOR_TELEMETRY, true));
    }

    public static RuleSet load(Context c, boolean blockAll) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return load(c,
                blockAll,
                p.getBoolean(KEY_VIDEO_BLOCK, true),
                p.getBoolean(KEY_HONOR_TELEMETRY, true));
    }

    public static RuleSet load(Context c, boolean blockAll, boolean videoBlock, boolean honorTelemetry) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        // Comparte el set inmutable sin clonar 200k+ strings en memoria (ahorra ~40 MB de RAM).
        return new RuleSet(assetSet(c),
                blockAll ? TOTAL_EXTRA_SET : Collections.emptySet(),
                videoBlock ? VIDEO_AD_SET : Collections.emptySet(),
                honorTelemetry ? HONOR_TELEMETRY_SET : Collections.emptySet(),
                parse(p.getString(KEY_CUSTOM_BLOCK, "")),
                parse(p.getString(KEY_CUSTOM_ALLOW, "")),
                blockAll,
                videoBlock,
                honorTelemetry);
    }

    private static Set<String> parse(String raw) {
        Set<String> out = new HashSet<>();
        if (raw == null) return out;
        for (String s : raw.split("[\n,; ]+")) {
            String n = norm(s);
            if (!TextUtils.isEmpty(n)) out.add(n);
        }
        return out;
    }

    private static String norm(String s) {
        if (s == null) return "";
        String v = s.trim().toLowerCase(Locale.ROOT);
        while (v.endsWith(".")) v = v.substring(0, v.length() - 1);
        if (v.startsWith("*.")) v = v.substring(2);
        if (v.startsWith(".")) v = v.substring(1);
        return v;
    }

    public static String stats(Context c) {
        RuleSet r = load(c);
        return "Dominios bloqueados: " + r.size() + " | Excepciones: " + r.allowedSize();
    }

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int count(Context c) { return load(c).size(); }

    public static void refresh() { ASSET_SET = null; }

    /** v7.7 (2027): AdGuard DNS Filter primero (ads in-app/móviles), luego HaGeZi Pro++, 1Hosts Lite, OISD Big y StevenBlack. */
    public static int download(Context c) {
        Set<String> merged = new HashSet<>(520000);
        fetchInto("https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt", merged);
        int beforeHagezi = merged.size();
        fetchInto("https://raw.githubusercontent.com/hagezi/dns-blocklists/main/domains/pro.plus.txt", merged);
        if (merged.size() - beforeHagezi < 100000) {
            fetchInto("https://cdn.jsdelivr.net/gh/hagezi/dns-blocklists@latest/domains/pro.txt", merged);
        }
        fetchInto("https://badmojr.github.io/1Hosts/Lite/domains.txt", merged);
        fetchInto("https://big.oisd.nl/domainswild2", merged);
        fetchInto("https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts", merged);
        if (merged.size() < 20000) return -1;

        File tmp = new File(c.getFilesDir(), "ad_domains_new.txt");
        try (Writer w = new OutputStreamWriter(
                new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            for (String host : merged) {
                w.write(host);
                w.write('\n');
            }
        } catch (Exception e) {
            tmp.delete();
            return -1;
        }
        File finalFile = new File(c.getFilesDir(), "ad_domains.txt");
        if (finalFile.exists()) finalFile.delete();
        if (!tmp.renameTo(finalFile)) return -1;
        refresh();
        prefs(c).edit().putInt(KEY_BLOCKLIST_VERSION, merged.size()).apply();
        return merged.size();
    }

    private static void fetchInto(String urlStr, Set<String> out) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(45000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "AdblockGamerPro/7.8");
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) return;
            try (InputStream in = conn.getInputStream();
                 BufferedReader br = new BufferedReader(
                         new InputStreamReader(in, StandardCharsets.UTF_8), 65536)) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (out.size() >= 650000) break;
                    String host = extractHost(line);
                    if (host != null && !host.startsWith("localhost")) {
                        out.add(host);
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String extractHost(String line) {
        if (line == null) return null;
        String s = line.trim();
        if (s.isEmpty() || s.startsWith("#") || s.startsWith("!") || s.startsWith("@@") || s.startsWith("/")) {
            return null;
        }
        int hashIdx = s.indexOf('#');
        if (hashIdx >= 0) s = s.substring(0, hashIdx).trim();
        if (s.isEmpty()) return null;
        if (s.startsWith("||")) {
            s = s.substring(2);
            int mod = s.indexOf('$');
            if (mod >= 0) s = s.substring(0, mod);
            int caret = s.indexOf('^');
            if (caret >= 0) s = s.substring(0, caret);
            int slash = s.indexOf('/');
            if (slash >= 0) return null; // ignorar reglas por ruta para no bloquear todo el dominio
        }
        String[] parts = s.split("\\s+");
        String raw = parts.length >= 2 && (parts[0].equals("0.0.0.0") || parts[0].equals("127.0.0.1") || parts[0].equals("::"))
                ? parts[1]
                : (parts.length == 1 ? parts[0] : null);
        if (raw == null || raw.contains("*") || raw.contains("$") || raw.contains(":")) return null;
        String host = norm(raw);
        return host.contains(".") && !host.endsWith(".") ? host : null;
    }

    private Blocklist() {}
}
