package com.bloqueador.anuncios;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.VpnService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.os.SystemClock;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/** Servicio VPN v7.8 (Turbo Speed + Zero-Ads): pools elásticos SynchronousQueue sin colas congeladas, caché O(1), buffers TCP 64KB y AdGuard DNS. */
public class AdBlockVpnService extends VpnService {

    public static final String ACTION_START = "com.bloqueador.anuncios.START";
    public static final String ACTION_STOP = "com.bloqueador.anuncios.STOP";
    public static final String ACTION_RELOAD = "com.bloqueador.anuncios.RELOAD";
    public static final String ACTION_RECONNECT = "com.bloqueador.anuncios.RECONNECT";
    public static final String ACTION_RESET_STATS = "com.bloqueador.anuncios.RESET_STATS";

    public static final AtomicInteger DNS_BLOCKED = new AtomicInteger();
    public static final AtomicInteger SNI_BLOCKED = new AtomicInteger();
    public static final AtomicInteger QUIC_DROPPED = new AtomicInteger();
    public static final AtomicInteger DOT_DROPPED = new AtomicInteger();
    public static final AtomicInteger PACKETS_READ = new AtomicInteger();
    public static final AtomicInteger ENCRYPTED_CUT = new AtomicInteger();
    public static final AtomicBoolean SERVICE_RUNNING = new AtomicBoolean(false);
    public static volatile long STARTED_AT_MS = 0L;

    private static final String[] META_ROUTES = {
        "157.240.0.0", "31.13.0.0", "185.60.216.0",
        "129.134.0.0", "179.60.192.0"
    };
    // Solo excluimos WhatsApp para no cortar llamadas VoIP; Facebook/Instagram SÍ pasan por el bloqueador de anuncios.
    private static final String[] META_APPS = {
        "com.whatsapp", "com.whatsapp.w4b"
    };
    private static final java.util.List<String> RECENT =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    private static final String[] RESOLVER_IPS = {
        "1.1.1.1", "1.0.0.1", "1.1.1.2", "1.0.0.2", "1.1.1.3", "1.0.0.3",
        "8.8.8.8", "8.8.4.4", "9.9.9.9", "9.9.9.10", "9.9.9.11",
        "149.112.112.9", "149.112.112.10", "149.112.112.11", "149.112.112.112",
        "208.67.222.222", "208.67.220.220", "208.67.222.123", "208.67.220.123",
        "64.6.64.6", "64.6.65.6", "223.5.5.5", "223.6.6.6", "119.29.29.29",
        "185.228.168.9", "185.228.169.9", "185.228.168.10", "185.228.169.10",
        "185.228.168.168", "185.228.169.168", "76.76.19.19", "76.223.122.150", "95.85.95.85",
        "94.140.14.14", "94.140.15.15", "94.140.14.15", "94.140.15.16",
        "94.140.14.140", "94.140.14.141", "45.90.28.0", "45.90.30.0",
        "185.222.222.222", "45.11.45.11", "185.95.218.42", "185.95.218.43",
        "194.242.2.2", "194.242.2.3", "194.242.2.4", "194.242.2.5", "194.242.2.6", "194.242.2.9",
        "86.54.11.1", "86.54.11.2", "86.54.11.11", "86.54.11.211",
        "86.54.11.12", "86.54.11.13", "86.54.11.213",
        "176.9.93.198", "176.9.1.117", "49.12.222.213", "88.198.122.154",
        "49.12.43.208", "49.12.223.2", "149.112.121.10", "149.112.121.20", "149.112.121.30",
        "149.112.122.10", "149.112.122.20", "149.112.122.30"
    };
    private static final Set<Integer> RESOLVER_INT_SET = buildResolverSet();

    private static Set<Integer> buildResolverSet() {
        Set<Integer> s = new HashSet<>();
        for (String ip : RESOLVER_IPS) {
            try { s.add(PacketUtils.ipToInt(ip)); } catch (Exception ignored) {}
        }
        for (String ip : DnsProviders.allIps()) {
            try { s.add(PacketUtils.ipToInt(ip)); } catch (Exception ignored) {}
        }
        return s;
    }

    private static final String CHANNEL_ID = "bloqueo_anuncios_channel";
    private static final String CHANNEL_ALERTS_ID = "bloqueo_alertas_channel";
    private static final int NOTIF_ID = 1001;
    private static final String DNS_IP = "10.233.233.1";
    private static final String CLIENT_IP = "10.233.233.2";
    private static final String CLIENT_IP6 = "fd00:233::2";
    private static final int MSS = 1220;
    private static final int MAX_TCP_CONNS = 512;
    private static final int MAX_DNS_CACHE = 1024;
    private static final int MAX_BLOCK_CACHE = 2048;
    private static final long DNS_CACHE_TTL_MS = 180_000L;
    private static final long ENCRYPTED_RETRY_WINDOW_MS = 20_000L;

    private ParcelFileDescriptor vpnFd;
    private FileInputStream input;
    private FileOutputStream output;
    private final Object outLock = new Object();
    private volatile boolean running = false;
    private volatile boolean starting = false;
    private volatile boolean userStopped = false;
    private volatile long lastAlertAt = 0;
    private Thread readerThread;
    private ConnectivityManager cm;
    private ConnectivityManager.NetworkCallback defaultNetCallback;
    private volatile long activeNetHandle = -1;
    private PowerManager.WakeLock wakeLock;
    private volatile int lastNotifBlocked = -1;
    private volatile int lastNotifPackets = -1;

    private final Handler notifHandler = new Handler(Looper.getMainLooper());
    private volatile Network pendingNet = null;
    private final Runnable networkRebindRunnable = new Runnable() {
        @Override public void run() {
            if (!running) return;
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    Network n = pendingNet;
                    setUnderlyingNetworks(n != null ? new Network[]{n} : null);
                }
            } catch (Exception ignored) {}
            rebindDnsUpstream();
            useSecondary = false;
            encryptedUntilMs = 0L;
            udpMisses.set(0);
        }
    };

    private final Runnable notifTicker = new Runnable() {
        @Override public void run() {
            if (!running) return;
            int blk = DNS_BLOCKED.get() + SNI_BLOCKED.get();
            int pkt = PACKETS_READ.get();
            if (blk != lastNotifBlocked || pkt != lastNotifPackets) {
                lastNotifBlocked = blk;
                lastNotifPackets = pkt;
                try {
                    NotificationManager nm =
                            (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null) nm.notify(NOTIF_ID, notification(true));
                } catch (Exception ignored) {}
            }
            notifHandler.postDelayed(this, batterySaver ? 15000 : 4000);
        }
    };

    private final Runnable idlePruner = new Runnable() {
        @Override public void run() {
            if (!running) return;
            pruneIdleFlows();
            notifHandler.postDelayed(this, batterySaver ? 60000 : 30000);
        }
    };

    private final ConcurrentHashMap<String, TcpConn> tcpMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, UdpFlow> udpFlows = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, ClientInfo> dnsClients = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CacheEntry> dnsCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Boolean> blockDecisionCache = new ConcurrentHashMap<>();
    private final AtomicInteger nextDnsId = new AtomicInteger(100);
    private final AtomicInteger udpMisses = new AtomicInteger(0);
    private volatile DatagramSocket dnsUpstream;
    private Thread dnsReaderThread;
    private final ExecutorService controlExecutor = Executors.newSingleThreadExecutor();
    private ExecutorService dnsExecutor;
    private ExecutorService connectExecutor;
    private ExecutorService relayExecutor;

    private Blocklist.RuleSet rules;
    private boolean sniMode;
    private boolean blockQuic;
    private boolean blockDot;
    private boolean metaBlock;
    private boolean notifyBlocks;
    private boolean blockAll;
    private boolean antiDisconnect;
    private volatile boolean batterySaver = true;
    private String upstreamPrimary = "94.140.14.14";
    private String upstreamSecondary = "94.140.15.15";
    private String upstreamDotHost = "dns.adguard-dns.com";
    private volatile boolean useSecondary = false;
    private volatile long encryptedUntilMs = 0L;

    private static final class CacheEntry {
        final byte[] payload;
        final long expiresAt;
        CacheEntry(byte[] payload, long expiresAt) {
            this.payload = payload;
            this.expiresAt = expiresAt;
        }
    }

    private static final class ClientInfo {
        final int ip;
        final int port;
        final int dnsIp;
        final int origId;
        final String cacheKey;
        final long ts;

        ClientInfo(int ip, int port, int dnsIp, int origId, String cacheKey) {
            this.ip = ip;
            this.port = port;
            this.dnsIp = dnsIp;
            this.origId = origId;
            this.cacheKey = cacheKey;
            this.ts = System.currentTimeMillis();
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            userStopped = true;
            getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE)
                    .edit().putBoolean(Blocklist.KEY_ENABLED, false).apply();
            stopVpn(true);
            return START_NOT_STICKY;
        }
        if (ACTION_RELOAD.equals(action)) {
            controlExecutor.execute(() -> {
                SharedPreferences p = getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE);
                blockAll = p.getBoolean(Blocklist.KEY_BLOCK_ALL, true);
                boolean videoBlock = p.getBoolean(Blocklist.KEY_VIDEO_BLOCK, true);
                boolean honorTel = p.getBoolean(Blocklist.KEY_HONOR_TELEMETRY, true);
                rules = Blocklist.load(AdBlockVpnService.this, blockAll, videoBlock, honorTel);
                notifyBlocks = p.getBoolean(Blocklist.KEY_NOTIFY_BLOCKS, true);
                blockQuic = p.getBoolean(Blocklist.KEY_BLOCK_QUIC, true);
                blockDot = p.getBoolean(Blocklist.KEY_BLOCK_DOT, true);
                sniMode = p.getBoolean(Blocklist.KEY_SNI_MODE, true);
                metaBlock = p.getBoolean(Blocklist.KEY_META_BLOCK, true);
                antiDisconnect = p.getBoolean(Blocklist.KEY_ANTI_DISCONNECT, true);
                batterySaver = p.getBoolean(Blocklist.KEY_BATTERY_SAVER, true);
                dnsCache.clear();
                blockDecisionCache.clear();
                syncWakeLock();
            });
            return START_STICKY;
        }
        if (ACTION_RESET_STATS.equals(action)) {
            DNS_BLOCKED.set(0);
            SNI_BLOCKED.set(0);
            QUIC_DROPPED.set(0);
            DOT_DROPPED.set(0);
            PACKETS_READ.set(0);
            ENCRYPTED_CUT.set(0);
            RECENT.clear();
            if (running) STARTED_AT_MS = System.currentTimeMillis();
            lastNotifBlocked = -1;
            lastNotifPackets = -1;
            if (running) {
                try {
                    NotificationManager nm =
                            (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null) nm.notify(NOTIF_ID, notification(true));
                } catch (Exception ignored) {}
            }
            return START_STICKY;
        }
        if (ACTION_RECONNECT.equals(action)) {
            SharedPreferences p = getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE);
            if (!p.getBoolean(Blocklist.KEY_ENABLED, true) || VpnService.prepare(this) != null) {
                return START_NOT_STICKY;
            }
            userStopped = false;
            enterForeground(true);
            controlExecutor.execute(() -> {
                stopVpn(false);
                if (!userStopped) {
                    starting = true;
                    startVpnWorker();
                }
            });
            return START_STICKY;
        }

        SharedPreferences p = getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE);
        if (intent == null) {
            if (!p.getBoolean(Blocklist.KEY_ENABLED, false) || VpnService.prepare(this) != null) {
                stopSelf();
                return START_NOT_STICKY;
            }
        }

        userStopped = false;
        enterForeground(running);
        if (!running && !starting) {
            starting = true;
            controlExecutor.execute(this::startVpnWorker);
        }
        return START_STICKY;
    }

    private void syncWakeLock() {
        try {
            if (antiDisconnect && !batterySaver && running) {
                if (wakeLock == null) {
                    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                    if (pm != null) {
                        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,
                                "AdblockGamerPro::TunnelKeepAlive");
                        wakeLock.setReferenceCounted(false);
                    }
                }
                if (wakeLock != null && !wakeLock.isHeld()) {
                    wakeLock.acquire();
                }
            } else {
                releaseWakeLock();
            }
        } catch (Exception ignored) {}
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        } catch (Exception ignored) {}
    }

    private void enterForeground(boolean active) {
        try {
            Notification n = notification(active);
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, n);
            }
        } catch (Exception e) {
            CrashLogger.log(this, e);
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm =
                    (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                    getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW);
            ch.setDescription(getString(R.string.channel_desc));
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);

            NotificationChannel alerts = new NotificationChannel(CHANNEL_ALERTS_ID,
                    "Alertas de anuncios bloqueados", NotificationManager.IMPORTANCE_DEFAULT);
            alerts.setDescription("Muestra avisos cuando se bloquea un anuncio en juegos");
            alerts.setSound(null, null);
            alerts.enableVibration(false);
            nm.createNotificationChannel(alerts);
        }
    }

    private Notification notification(boolean active) {
        Intent i = new Intent(this, MainActivity.class);
        int fl = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) fl |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(this, 0, i, fl);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            b = new Notification.Builder(this, CHANNEL_ID);
        } else {
            b = new Notification.Builder(this);
        }
        String prefix = batterySaver ? "AHORRO BATERÍA · " : "LLAVE ACTIVA 24/7 · ";
        String txt = active
                ? prefix + (DNS_BLOCKED.get() + SNI_BLOCKED.get())
                        + " bloqueados | " + PACKETS_READ.get() + " paquetes"
                : "Conectando túnel Cyber-Reactor...";
        b.setSmallIcon(R.drawable.ic_stat_shield)
                .setContentTitle("Adblock Gamer Pro v7.8")
                .setContentText(txt)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            b.setCategory(Notification.CATEGORY_SERVICE)
                    .setVisibility(Notification.VISIBILITY_PUBLIC);
        }
        return b.build();
    }

    private void startVpnWorker() {
        if (running) {
            starting = false;
            return;
        }
        SharedPreferences p = getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE);
        try {
            if (VpnService.prepare(this) != null) {
                throw new IOException("Permiso VPN no concedido");
            }
            blockAll = p.getBoolean(Blocklist.KEY_BLOCK_ALL, true);
            boolean videoBlock = p.getBoolean(Blocklist.KEY_VIDEO_BLOCK, true);
            boolean honorTel = p.getBoolean(Blocklist.KEY_HONOR_TELEMETRY, true);
            rules = Blocklist.load(this, blockAll, videoBlock, honorTel);
            sniMode = p.getBoolean(Blocklist.KEY_SNI_MODE, true);
            blockQuic = p.getBoolean(Blocklist.KEY_BLOCK_QUIC, true);
            blockDot = p.getBoolean(Blocklist.KEY_BLOCK_DOT, true);
            metaBlock = p.getBoolean(Blocklist.KEY_META_BLOCK, true);
            notifyBlocks = p.getBoolean(Blocklist.KEY_NOTIFY_BLOCKS, true);
            antiDisconnect = p.getBoolean(Blocklist.KEY_ANTI_DISCONNECT, true);
            batterySaver = p.getBoolean(Blocklist.KEY_BATTERY_SAVER, true);
            // Migración única v7.7: saca al usuario de Control D UDP-inestable (2/3), Mullvad retirado (8/24/25)
            // y controld_hagezi_tif no-adblock (18) hacia AdGuard DNS (0: 94.140.14.14, probado 0.0.0.0 en Emochi/AdMob/BidMachine).
            int provIdx = p.getInt(Blocklist.KEY_DNS_PROVIDER, DnsProviders.DEFAULT);
            if (!p.getBoolean(Blocklist.KEY_DNS_MIGRATED_77, false)) {
                if (provIdx == 2 || provIdx == 3 || provIdx == 8 || provIdx == 18 || provIdx == 24 || provIdx == 25) {
                    provIdx = DnsProviders.DEFAULT;
                    p.edit().putInt(Blocklist.KEY_DNS_PROVIDER, provIdx)
                            .putBoolean(Blocklist.KEY_DNS_MIGRATED_76, true)
                            .putBoolean(Blocklist.KEY_DNS_MIGRATED_77, true).apply();
                } else {
                    p.edit().putBoolean(Blocklist.KEY_DNS_MIGRATED_76, true)
                            .putBoolean(Blocklist.KEY_DNS_MIGRATED_77, true).apply();
                }
            }
            DnsProviders.Provider prov = DnsProviders.get(provIdx);
            String customDns = p.getString(Blocklist.KEY_CUSTOM_DNS, "");
            boolean validCustom = customDns != null && isIpv4(customDns.trim());
            upstreamPrimary = validCustom ? customDns.trim() : prov.primary;
            upstreamSecondary = validCustom ? "94.140.14.14"
                    : (prov.secondary.isEmpty() || prov.secondary.equals(prov.primary)
                            ? "94.140.14.14" : prov.secondary);
            upstreamDotHost = validCustom ? "" : (prov.dotHost == null ? "" : prov.dotHost);
            useSecondary = false;
            encryptedUntilMs = 0L;
            udpMisses.set(0);
            dnsCache.clear();
            blockDecisionCache.clear();
            activeNetHandle = -1L;

            // Dual-Stack sin addDnsServer(IPv6) fantasma para evitar que Android marque el túnel sin DNS.
            VpnService.Builder builder = new VpnService.Builder()
                    .setSession(getString(R.string.app_name))
                    .addAddress(CLIENT_IP, 24)
                    .addAddress(CLIENT_IP6, 64)
                    .setMtu(1280)
                    .addDnsServer(DNS_IP);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false);
            }

            builder.addRoute("::", 0);

            if (sniMode) {
                builder.addRoute("0.0.0.0", 0);
            } else {
                builder.addRoute(DNS_IP, 32);
                for (String rip : RESOLVER_IPS) builder.addRoute(rip, 32);
                for (String rip : DnsProviders.allIps()) builder.addRoute(rip, 32);
            }

            if (metaBlock) {
                for (String ip : META_ROUTES) {
                    try { builder.addRoute(ip, 16); } catch (Exception ignored) {}
                }
                for (String pkg : META_APPS) {
                    try { builder.addDisallowedApplication(pkg); } catch (Exception ignored) {}
                }
            }

            builder.addDisallowedApplication(getPackageName());
            vpnFd = builder.establish();
            if (vpnFd == null) throw new IOException("No se pudo crear la VPN");

            input = new FileInputStream(vpnFd.getFileDescriptor());
            output = new FileOutputStream(vpnFd.getFileDescriptor());
            running = true;
            starting = false;
            if (STARTED_AT_MS == 0L) STARTED_AT_MS = System.currentTimeMillis();
            SERVICE_RUNNING.set(true);
            p.edit().putBoolean(Blocklist.KEY_ENABLED, true).apply();

            syncWakeLock();
            lastNotifBlocked = -1;
            lastNotifPackets = -1;
            enterForeground(true);

            // Pools elásticos con SynchronousQueue: cero colas congeladas al abrir feeds con 40+ imágenes simultáneas.
            dnsExecutor = new ThreadPoolExecutor(
                    8, 48, 30L, TimeUnit.SECONDS,
                    new SynchronousQueue<>(),
                    new ThreadPoolExecutor.DiscardPolicy());
            connectExecutor = new ThreadPoolExecutor(
                    16, 128, 30L, TimeUnit.SECONDS,
                    new SynchronousQueue<>(),
                    new ThreadPoolExecutor.DiscardPolicy());
            relayExecutor = new ThreadPoolExecutor(
                    32, 384, 30L, TimeUnit.SECONDS,
                    new SynchronousQueue<>(),
                    new ThreadPoolExecutor.DiscardPolicy());
            initDnsUpstream();
            registerNetworkWatcher();
            notifHandler.removeCallbacks(notifTicker);
            notifHandler.post(notifTicker);
            notifHandler.removeCallbacks(idlePruner);
            notifHandler.postDelayed(idlePruner, batterySaver ? 60000 : 30000);
            readerThread = new Thread(this::readLoop, "VpnReader");
            readerThread.start();
        } catch (Throwable e) {
            CrashLogger.log(this, e);
            running = false;
            starting = false;
            SERVICE_RUNNING.set(false);
            releaseWakeLock();
            boolean missingPerm = VpnService.prepare(this) != null;
            if (userStopped || missingPerm) {
                STARTED_AT_MS = 0L;
                p.edit().putBoolean(Blocklist.KEY_ENABLED, false).apply();
                stopForeground(true);
                stopSelf();
            } else {
                // Error transitorio (cambio Wi-Fi/4G o wake): NO apagar la llave, reintentar automáticamente.
                scheduleRestart(2500);
            }
        }
    }

    private static boolean isIpv4(String s) {
        if (s == null || s.isEmpty()) return false;
        String[] parts = s.split("\\.");
        if (parts.length != 4) return false;
        for (String pt : parts) {
            try {
                int v = Integer.parseInt(pt);
                if (v < 0 || v > 255) return false;
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return true;
    }

    private void registerNetworkWatcher() {
        try {
            cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            defaultNetCallback = new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network network) {
                    scheduleNetworkRebind(network);
                }
                @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
                    scheduleNetworkRebind(network);
                }
            };
            cm.registerDefaultNetworkCallback(defaultNetCallback);
        } catch (Exception ignored) {}
    }

    private void scheduleNetworkRebind(Network network) {
        if (!running || network == null) return;
        long h = network.getNetworkHandle();
        if (h == activeNetHandle) return;
        boolean hadPrevious = activeNetHandle != -1L;
        activeNetHandle = h;
        pendingNet = network;
        if (hadPrevious) {
            notifHandler.removeCallbacks(networkRebindRunnable);
            notifHandler.postDelayed(networkRebindRunnable, 1200);
        }
    }

    private void pruneIdleFlows() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, TcpConn> entry : tcpMap.entrySet()) {
            TcpConn c = entry.getValue();
            if (!c.alive || now - c.lastActiveMs > 180000) {
                c.close();
                tcpMap.remove(entry.getKey());
            }
        }
        for (Map.Entry<String, UdpFlow> entry : udpFlows.entrySet()) {
            UdpFlow u = entry.getValue();
            if (!u.alive || now - u.lastActiveMs > 30000) {
                u.close();
                udpFlows.remove(entry.getKey());
            }
        }
        if (dnsCache.size() > MAX_DNS_CACHE) {
            for (Map.Entry<String, CacheEntry> e : dnsCache.entrySet()) {
                if (now >= e.getValue().expiresAt || dnsCache.size() > MAX_DNS_CACHE) {
                    dnsCache.remove(e.getKey());
                }
            }
        }
    }

    private void stopVpn(boolean stopService) {
        running = false;
        starting = false;
        SERVICE_RUNNING.set(false);
        if (stopService) STARTED_AT_MS = 0L;
        notifHandler.removeCallbacks(notifTicker);
        notifHandler.removeCallbacks(idlePruner);
        notifHandler.removeCallbacks(networkRebindRunnable);
        if (cm != null && defaultNetCallback != null) {
            try { cm.unregisterNetworkCallback(defaultNetCallback); } catch (Exception ignored) {}
        }
        defaultNetCallback = null;
        releaseWakeLock();
        try { if (input != null) input.close(); } catch (Exception ignored) {}
        try { if (output != null) output.close(); } catch (Exception ignored) {}
        input = null;
        output = null;
        for (TcpConn c : tcpMap.values()) c.close();
        tcpMap.clear();
        for (UdpFlow u : udpFlows.values()) u.close();
        udpFlows.clear();
        if (dnsUpstream != null) try { dnsUpstream.close(); } catch (Exception ignored) {}
        dnsUpstream = null;
        dnsClients.clear();
        if (dnsExecutor != null) {
            dnsExecutor.shutdownNow();
            dnsExecutor = null;
        }
        if (connectExecutor != null) {
            connectExecutor.shutdownNow();
            connectExecutor = null;
        }
        if (relayExecutor != null) {
            relayExecutor.shutdownNow();
            relayExecutor = null;
        }
        try { if (vpnFd != null) vpnFd.close(); } catch (Exception ignored) {}
        vpnFd = null;
        if (stopService) {
            stopForeground(true);
            stopSelf();
        }
    }

    private void scheduleRestart(long delayMs) {
        try {
            Intent i = new Intent(this, RestartReceiver.class);
            int fl = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) fl |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getBroadcast(this, 77, i, fl);
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                long triggerAt = SystemClock.elapsedRealtime() + delayMs;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi);
                } else {
                    am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi);
                }
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void onRevoke() {
        userStopped = true;
        getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE)
                .edit().putBoolean(Blocklist.KEY_ENABLED, false).apply();
        stopVpn(true);
        super.onRevoke();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        SharedPreferences p = getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE);
        if (!userStopped && p.getBoolean(Blocklist.KEY_ENABLED, false)
                && VpnService.prepare(this) == null) {
            scheduleRestart(1500);
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        boolean shouldKeep = !userStopped
                && getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE)
                        .getBoolean(Blocklist.KEY_ENABLED, false)
                && VpnService.prepare(this) == null;
        stopVpn(false);
        if (shouldKeep) scheduleRestart(2000);
        super.onDestroy();
    }

    public static java.util.List<String> recentBlocks() { return RECENT; }

    private static void logBlock(String host) {
        if (host == null || host.isEmpty()) return;
        if (RECENT.size() >= 30) RECENT.remove(0);
        RECENT.add(host);
    }

    private void notifyBlocked(String host) {
        long now = System.currentTimeMillis();
        if (now - lastAlertAt < 2500) return;
        lastAlertAt = now;
        try {
            NotificationManager nm =
                    (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Intent i = new Intent(this, MainActivity.class);
            int fl = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) fl |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(this, 1, i, fl);
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                b = new Notification.Builder(this, CHANNEL_ALERTS_ID);
            } else {
                b = new Notification.Builder(this);
            }
            b.setSmallIcon(R.drawable.ic_stat_shield)
                    .setContentTitle("Anuncio bloqueado (" + (DNS_BLOCKED.get() + SNI_BLOCKED.get()) + ")")
                    .setContentText(host)
                    .setContentIntent(pi)
                    .setOnlyAlertOnce(true)
                    .setAutoCancel(true);
            nm.notify(NOTIF_ID + 1, b.build());
        } catch (Exception ignored) {}
    }

    private void writeOut(byte[] packet) {
        if (packet == null) return;
        synchronized (outLock) {
            try { if (output != null) output.write(packet); } catch (Exception ignored) {}
        }
    }

    private void readLoop() {
        byte[] buf = new byte[8192];
        while (running) {
            try {
                FileInputStream in = input;
                if (in == null) break;
                int n = in.read(buf);
                if (n < 0) break;
                if (n < 20) continue;
                PACKETS_READ.incrementAndGet();
                int ver = (buf[0] >> 4) & 0x0F;
                if (ver == 6) continue;
                if (ver != 4) continue;
                byte[] p = Arrays.copyOf(buf, n);
                PacketUtils.Ip4 ip = PacketUtils.parse(p, n);
                if (ip == null) continue;
                if (ip.proto == PacketUtils.PROTO_UDP) handleUdp(ip, p);
                else if (ip.proto == PacketUtils.PROTO_TCP) handleTcp(ip, p);
            } catch (IOException e) {
                if (!running) break;
                CrashLogger.log(this, e);
                break;
            } catch (Throwable e) {
                if (!running) break;
                CrashLogger.log(this, e);
            }
        }
        if (running) {
            boolean recover = !userStopped
                    && getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE)
                            .getBoolean(Blocklist.KEY_ENABLED, false)
                    && VpnService.prepare(this) == null;
            stopVpn(false);
            if (recover) scheduleRestart(1200);
            else {
                stopForeground(true);
                stopSelf();
            }
        }
    }

    // ---------------- DNS ----------------

    private synchronized void rebindDnsUpstream() {
        DatagramSocket old = dnsUpstream;
        dnsUpstream = null;
        if (old != null) try { old.close(); } catch (Exception ignored) {}
        dnsClients.clear();
        if (running) initDnsUpstream();
    }

    private synchronized void initDnsUpstream() {
        if (dnsUpstream != null) return;
        try {
            DatagramSocket ds = new DatagramSocket(0);
            protect(ds);
            dnsUpstream = ds;
            dnsReaderThread = new Thread(() -> {
                byte[] b = new byte[2048];
                while (running && dnsUpstream == ds) {
                    try {
                        DatagramPacket dp = new DatagramPacket(b, b.length);
                        ds.receive(dp);
                        udpMisses.set(0);
                        int mappedId = DnsUtils.u16(dp.getData(), dp.getOffset());
                        ClientInfo ci = dnsClients.remove(mappedId);
                        if (ci == null) continue;
                        byte[] payload = Arrays.copyOfRange(dp.getData(), dp.getOffset(),
                                dp.getOffset() + dp.getLength());
                        cacheDnsResponse(ci.cacheKey, payload);
                        DnsUtils.setId(payload, ci.origId);
                        writeOut(PacketUtils.udp(ci.dnsIp, ci.ip, 53, ci.port, payload));
                    } catch (Exception e) {
                        if (!running || dnsUpstream != ds) break;
                    }
                }
            }, "DnsReader");
            dnsReaderThread.start();
        } catch (Exception e) {
            dnsUpstream = null;
        }
    }

    private void cacheDnsResponse(String cacheKey, byte[] resp) {
        if (cacheKey == null || resp == null || resp.length < 12) return;
        int rcode = resp[3] & 0x0F;
        if (rcode != 0 && rcode != 3) return;
        if (dnsCache.size() >= MAX_DNS_CACHE) {
            long now = System.currentTimeMillis();
            for (Map.Entry<String, CacheEntry> e : dnsCache.entrySet()) {
                if (now >= e.getValue().expiresAt || dnsCache.size() >= MAX_DNS_CACHE) {
                    dnsCache.remove(e.getKey());
                    if (dnsCache.size() < MAX_DNS_CACHE - 64) break;
                }
            }
        }
        dnsCache.put(cacheKey, new CacheEntry(resp.clone(), System.currentTimeMillis() + DNS_CACHE_TTL_MS));
    }

    private void pruneOldDns() {
        if (dnsClients.isEmpty()) return;
        long now = System.currentTimeMillis();
        int expired = 0;
        Iterator<Map.Entry<Integer, ClientInfo>> it = dnsClients.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ClientInfo> e = it.next();
            if (now - e.getValue().ts > 1800) {
                it.remove();
                expired++;
            }
        }
        if (expired > 0) {
            // Rota al DNS secundario UDP rápido; solo entra a DoH/DoT 20s si siguen cayendo consultas.
            if (expired >= 2) useSecondary = !useSecondary;
            if (udpMisses.addAndGet(expired) >= 4) {
                encryptedUntilMs = now + ENCRYPTED_RETRY_WINDOW_MS;
                udpMisses.set(0);
            }
        }
    }

    private void handleDns(PacketUtils.Ip4 ip, byte[] p) {
        int off = ip.payloadOffset;
        int len = ip.payloadLength;
        if (len < 12) return;
        byte[] query = Arrays.copyOfRange(p, off, off + len);
        String host = DnsUtils.questionName(query, query.length);
        int qt = DnsUtils.qtype(query, query.length);
        boolean blocked = host != null && isHostBlockedCached(host);

        if (blocked) {
            logBlock(host);
            TrafficLog.add(host, true);
            if (notifyBlocks) notifyBlocked(host);
            byte[] resp;
            if (qt == 1) {
                resp = DnsUtils.zeroA(query, query.length);
            } else if (qt == 28) {
                resp = DnsUtils.zeroAAAA(query, query.length);
            } else if (qt == 64 || qt == 65) {
                resp = DnsUtils.nodata(query, query.length);
            } else {
                resp = DnsUtils.nxdomain(query, query.length);
            }
            if (resp == null) resp = DnsUtils.nxdomain(query, query.length);
            if (resp != null) {
                writeOut(PacketUtils.udp(ip.dst, ip.src, 53, ip.srcPort, resp));
                DNS_BLOCKED.incrementAndGet();
            }
            return;
        }

        if (qt == 28) {
            byte[] emptyV6 = DnsUtils.nodata(query, query.length);
            if (emptyV6 != null) {
                writeOut(PacketUtils.udp(ip.dst, ip.src, 53, ip.srcPort, emptyV6));
                return;
            }
        }

        if (host != null && qt == 1) TrafficLog.add(host, false);
        int origId = DnsUtils.u16(query, 0);
        String cacheKey = host != null ? (host.toLowerCase(Locale.ROOT) + ":" + qt) : null;

        if (cacheKey != null) {
            CacheEntry cached = dnsCache.get(cacheKey);
            if (cached != null) {
                if (System.currentTimeMillis() < cached.expiresAt) {
                    byte[] copy = cached.payload.clone();
                    DnsUtils.setId(copy, origId);
                    writeOut(PacketUtils.udp(ip.dst, ip.src, 53, ip.srcPort, copy));
                    return;
                }
                dnsCache.remove(cacheKey);
            }
        }

        if (System.currentTimeMillis() < encryptedUntilMs && dnsExecutor != null) {
            dnsExecutor.execute(() -> sendEncryptedDns(query, ip.src, ip.srcPort, ip.dst, origId, cacheKey));
            return;
        }

        if (dnsUpstream == null) initDnsUpstream();
        if (dnsUpstream == null) {
            if (dnsExecutor != null) {
                encryptedUntilMs = System.currentTimeMillis() + ENCRYPTED_RETRY_WINDOW_MS;
                dnsExecutor.execute(() -> sendEncryptedDns(query, ip.src, ip.srcPort, ip.dst, origId, cacheKey));
            }
            return;
        }

        pruneOldDns();
        int mappedId = nextDnsId.getAndIncrement() & 0xFFFF;
        if (mappedId == 0) mappedId = nextDnsId.getAndIncrement() & 0xFFFF;
        dnsClients.put(mappedId, new ClientInfo(ip.src, ip.srcPort, ip.dst, origId, cacheKey));
        DnsUtils.setId(query, mappedId);

        String target = useSecondary ? upstreamSecondary : upstreamPrimary;
        try {
            InetAddress dest = InetAddress.getByName(target);
            dnsUpstream.send(new DatagramPacket(query, query.length, dest, 53));
        } catch (Exception e) {
            useSecondary = !useSecondary;
            try {
                InetAddress dest = InetAddress.getByName("76.76.2.2".equals(target) ? "94.140.14.14" : "76.76.2.2");
                dnsUpstream.send(new DatagramPacket(query, query.length, dest, 53));
            } catch (Exception ignored) {
                dnsClients.remove(mappedId);
                if (dnsExecutor != null) {
                    DnsUtils.setId(query, origId);
                    encryptedUntilMs = System.currentTimeMillis() + ENCRYPTED_RETRY_WINDOW_MS;
                    dnsExecutor.execute(() -> sendEncryptedDns(query, ip.src, ip.srcPort, ip.dst, origId, cacheKey));
                }
            }
        }
    }

    private void sendEncryptedDns(byte[] query, int clientIp, int clientPort, int dnsIp, int origId, String cacheKey) {
        String sni = upstreamDotHost.isEmpty() ? "dns.adguard-dns.com" : upstreamDotHost;
        String ip = upstreamDotHost.isEmpty() ? "94.140.14.14" : upstreamPrimary;
        byte[] resp;
        // Control D suele bloquear/hacer timeout en DoT 853; probar DoH 443 primero ahorra 2.2s por consulta.
        if (sni.endsWith(".freedns.controld.com")) {
            resp = queryDoh(ip, sni, dohPathFor(sni), query);
            if (resp == null) resp = queryDot(ip, sni, query);
        } else {
            resp = queryDot(ip, sni, query);
            if (resp == null) resp = queryDoh(ip, sni, dohPathFor(sni), query);
        }
        if (resp == null && !"94.140.14.14".equals(ip)) {
            resp = queryDot("94.140.14.14", "dns.adguard-dns.com", query);
        }
        if (resp == null) {
            resp = queryDoh("94.140.14.14", "dns.adguard-dns.com", "/dns-query", query);
        }
        if (resp == null && !"76.76.2.2".equals(ip)) {
            resp = queryDoh("76.76.2.2", "p2.freedns.controld.com", "/p2", query);
        }
        if (resp != null && resp.length >= 12) {
            cacheDnsResponse(cacheKey, resp);
            DnsUtils.setId(resp, origId);
            writeOut(PacketUtils.udp(dnsIp, clientIp, 53, clientPort, resp));
        }
    }

    private static String dohPathFor(String host) {
        if (host == null) return "/dns-query";
        if (host.endsWith(".freedns.controld.com")) {
            int dot = host.indexOf('.');
            if (dot > 0) return "/" + host.substring(0, dot);
        }
        if ("dot.libredns.gr".equals(host)) return "/noads";
        if ("zero.dns0.eu".equals(host)) return "/";
        if ("security-filter-dns.cleanbrowsing.org".equals(host)) return "/doh/security-filter/";
        if ("family-filter-dns.cleanbrowsing.org".equals(host)) return "/doh/family-filter/";
        if ("adult-filter-dns.cleanbrowsing.org".equals(host)) return "/doh/adult-filter/";
        return "/dns-query";
    }

    private byte[] queryDot(String ip, String sniHost, byte[] query) {
        Socket raw = null;
        SSLSocket ssl = null;
        try {
            raw = new Socket();
            protect(raw);
            raw.connect(new InetSocketAddress(ip, 853), 2200);
            raw.setSoTimeout(2400);
            ssl = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault())
                    .createSocket(raw, sniHost, 853, true);
            ssl.startHandshake();
            OutputStream os = ssl.getOutputStream();
            byte[] framed = new byte[2 + query.length];
            framed[0] = (byte) ((query.length >> 8) & 0xFF);
            framed[1] = (byte) (query.length & 0xFF);
            System.arraycopy(query, 0, framed, 2, query.length);
            os.write(framed);
            os.flush();
            DataInputStream dis = new DataInputStream(ssl.getInputStream());
            int rlen = dis.readUnsignedShort();
            if (rlen < 12 || rlen > 4096) return null;
            byte[] resp = new byte[rlen];
            dis.readFully(resp);
            return resp;
        } catch (Exception ignored) {
            return null;
        } finally {
            if (ssl != null) try { ssl.close(); } catch (Exception ignored) {}
            if (raw != null) try { raw.close(); } catch (Exception ignored) {}
        }
    }

    private byte[] queryDoh(String ip, String host, String path, byte[] query) {
        Socket raw = null;
        SSLSocket ssl = null;
        try {
            raw = new Socket();
            protect(raw);
            raw.connect(new InetSocketAddress(ip, 443), 2600);
            raw.setSoTimeout(2800);
            String sni = host.endsWith(".freedns.controld.com") ? "freedns.controld.com" : host;
            ssl = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault())
                    .createSocket(raw, sni, 443, true);
            ssl.startHandshake();
            String hdr = "POST " + path + " HTTP/1.1\r\n"
                    + "Host: " + sni + "\r\n"
                    + "Accept: application/dns-message\r\n"
                    + "Content-Type: application/dns-message\r\n"
                    + "Content-Length: " + query.length + "\r\n"
                    + "Connection: close\r\n\r\n";
            OutputStream os = ssl.getOutputStream();
            os.write(hdr.getBytes(StandardCharsets.US_ASCII));
            os.write(query);
            os.flush();

            InputStream is = ssl.getInputStream();
            ByteArrayOutputStream hbuf = new ByteArrayOutputStream(512);
            int prev3 = 0, prev2 = 0, prev1 = 0, cur;
            while ((cur = is.read()) != -1) {
                hbuf.write(cur);
                if (prev3 == '\r' && prev2 == '\n' && prev1 == '\r' && cur == '\n') break;
                prev3 = prev2; prev2 = prev1; prev1 = cur;
                if (hbuf.size() > 8192) return null;
            }
            String headers = hbuf.toString(StandardCharsets.US_ASCII.name());
            if (!headers.contains("200")) return null;
            String lowerH = headers.toLowerCase(Locale.ROOT);
            int contentLen = -1;
            boolean chunked = lowerH.contains("transfer-encoding: chunked");
            for (String line : lowerH.split("\r\n")) {
                if (line.startsWith("content-length:")) {
                    try { contentLen = Integer.parseInt(line.substring(15).trim()); } catch (Exception ignored) {}
                }
            }
            if (chunked) {
                ByteArrayOutputStream body = new ByteArrayOutputStream();
                while (true) {
                    StringBuilder sz = new StringBuilder();
                    int c;
                    while ((c = is.read()) != -1) {
                        if (c == '\n') break;
                        if (c != '\r') sz.append((char) c);
                    }
                    String hex = sz.toString().trim();
                    int semi = hex.indexOf(';');
                    if (semi >= 0) hex = hex.substring(0, semi);
                    if (hex.isEmpty()) break;
                    int clen = Integer.parseInt(hex, 16);
                    if (clen <= 0) break;
                    byte[] chunk = new byte[clen];
                    new DataInputStream(is).readFully(chunk);
                    body.write(chunk);
                    is.read(); is.read();
                }
                return body.toByteArray();
            } else if (contentLen > 0 && contentLen <= 4096) {
                byte[] resp = new byte[contentLen];
                new DataInputStream(is).readFully(resp);
                return resp;
            } else {
                ByteArrayOutputStream body = new ByteArrayOutputStream();
                byte[] tmp = new byte[1024];
                int r;
                while ((r = is.read(tmp)) != -1) {
                    body.write(tmp, 0, r);
                    if (body.size() > 4096) break;
                }
                return body.toByteArray();
            }
        } catch (Exception ignored) {
            return null;
        } finally {
            if (ssl != null) try { ssl.close(); } catch (Exception ignored) {}
            if (raw != null) try { raw.close(); } catch (Exception ignored) {}
        }
    }

    // ---------------- UDP ----------------

    private void handleUdp(PacketUtils.Ip4 ip, byte[] p) {
        if (ip.dstPort == 53) {
            handleDns(ip, p);
            return;
        }
        if (blockDot && (ip.dstPort == 853
                || (ip.dstPort == 443 && RESOLVER_INT_SET.contains(ip.dst)))) {
            DOT_DROPPED.incrementAndGet();
            ENCRYPTED_CUT.incrementAndGet();
            return;
        }
        if (blockQuic && (ip.dstPort == 443 || ip.dstPort == 8443)) {
            QUIC_DROPPED.incrementAndGet();
            return;
        }
        if (!sniMode || ip.payloadLength <= 0) return;

        String flowKey = ip.src + ":" + ip.srcPort;
        UdpFlow flow = udpFlows.get(flowKey);
        if (flow == null || !flow.alive) {
            if (udpFlows.size() > 200) {
                for (Map.Entry<String, UdpFlow> entry : udpFlows.entrySet()) {
                    entry.getValue().close();
                    udpFlows.remove(entry.getKey());
                    if (udpFlows.size() <= 120) break;
                }
            }
            flow = new UdpFlow(flowKey, ip.src, ip.srcPort);
            if (!flow.open()) return;
            udpFlows.put(flowKey, flow);
        }
        byte[] payload = Arrays.copyOfRange(p, ip.payloadOffset, ip.payloadOffset + ip.payloadLength);
        flow.send(ip.dst, ip.dstPort, payload);
    }

    private final class UdpFlow {
        final String key;
        final int clientIp;
        final int clientPort;
        DatagramSocket socket;
        volatile boolean alive = true;
        volatile long lastActiveMs = System.currentTimeMillis();

        UdpFlow(String key, int clientIp, int clientPort) {
            this.key = key;
            this.clientIp = clientIp;
            this.clientPort = clientPort;
        }

        boolean open() {
            ExecutorService rx = relayExecutor;
            if (rx == null || rx.isShutdown()) return false;
            try {
                socket = new DatagramSocket(0);
                socket.setSoTimeout(15000);
                protect(socket);
                rx.execute(() -> {
                    byte[] buf = new byte[4096];
                    while (alive && running && socket != null) {
                        try {
                            DatagramPacket dp = new DatagramPacket(buf, buf.length);
                            socket.receive(dp);
                            lastActiveMs = System.currentTimeMillis();
                            int remoteIp = PacketUtils.ipToInt(dp.getAddress().getHostAddress());
                            byte[] data = Arrays.copyOfRange(dp.getData(), dp.getOffset(),
                                    dp.getOffset() + dp.getLength());
                            writeOut(PacketUtils.udp(remoteIp, clientIp, dp.getPort(),
                                    clientPort, data));
                        } catch (Exception e) {
                            break;
                        }
                    }
                    close();
                    udpFlows.remove(key);
                });
                return true;
            } catch (Exception e) {
                close();
                return false;
            }
        }

        void send(int remoteIp, int remotePort, byte[] data) {
            lastActiveMs = System.currentTimeMillis();
            try {
                byte[] addr = new byte[] {
                        (byte) (remoteIp >>> 24), (byte) (remoteIp >>> 16),
                        (byte) (remoteIp >>> 8), (byte) remoteIp };
                socket.send(new DatagramPacket(data, data.length,
                        InetAddress.getByAddress(addr), remotePort));
            } catch (Exception e) {
                close();
                udpFlows.remove(key);
            }
        }

        void close() {
            alive = false;
            if (socket != null) try { socket.close(); } catch (Exception ignored) {}
        }
    }

    // ---------------- TCP ----------------

    private void handleTcp(PacketUtils.Ip4 ip, byte[] p) {
        if (blockDot && ip.dstPort == 853) {
            sendRst(ip);
            DOT_DROPPED.incrementAndGet();
            ENCRYPTED_CUT.incrementAndGet();
            return;
        }
        if (blockDot && ip.dstPort == 443 && RESOLVER_INT_SET.contains(ip.dst)) {
            sendRst(ip);
            DOT_DROPPED.incrementAndGet();
            ENCRYPTED_CUT.incrementAndGet();
            return;
        }
        if (ip.dst == 0) {
            sendRst(ip);
            return;
        }
        if (!sniMode) return;

        String key = key(ip);
        if ((ip.flags & PacketUtils.FLAG_SYN) != 0 && (ip.flags & PacketUtils.FLAG_ACK) == 0) {
            if (tcpMap.size() >= MAX_TCP_CONNS) {
                pruneIdleFlows();
                if (tcpMap.size() >= MAX_TCP_CONNS) {
                    Iterator<Map.Entry<String, TcpConn>> it = tcpMap.entrySet().iterator();
                    for (int k = 0; k < 24 && it.hasNext(); k++) {
                        Map.Entry<String, TcpConn> oldest = it.next();
                        oldest.getValue().close();
                        it.remove();
                    }
                }
            }
            TcpConn old = tcpMap.remove(key);
            if (old != null) old.close();
            TcpConn c = new TcpConn(ip, key);
            tcpMap.put(key, c);
            c.sendSynAck();
            return;
        }
        TcpConn c = tcpMap.get(key);
        if (c == null) {
            if ((ip.flags & PacketUtils.FLAG_RST) == 0) sendRst(ip);
            return;
        }
        c.handle(ip, p);
    }

    private String key(PacketUtils.Ip4 ip) {
        return ip.src + ":" + ip.srcPort + ">" + ip.dst + ":" + ip.dstPort;
    }

    private void sendRst(PacketUtils.Ip4 ip) {
        int seq = PacketUtils.u32(ip.raw, ip.ipHeaderLength + 4);
        int ack = ((ip.flags & PacketUtils.FLAG_ACK) != 0)
                ? PacketUtils.u32(ip.raw, ip.ipHeaderLength + 8) : 0;
        writeOut(PacketUtils.tcp(ip.dst, ip.src, ip.dstPort, ip.srcPort,
                ack, seq + 1, PacketUtils.FLAG_RST | PacketUtils.FLAG_ACK, null, 0));
    }

    private static String extractHttpHost(byte[] buf) {
        try {
            int max = Math.min(buf.length, 2048);
            String s = new String(buf, 0, max, StandardCharsets.US_ASCII);
            if (!s.startsWith("GET ") && !s.startsWith("POST ")
                    && !s.startsWith("HEAD ") && !s.startsWith("CONNECT ")) {
                return null;
            }
            String lower = s.toLowerCase(Locale.ROOT);
            int idx = lower.indexOf("\nhost:");
            if (idx < 0) return null;
            int start = idx + 6;
            int end = lower.indexOf('\n', start);
            String host = (end < 0 ? lower.substring(start) : lower.substring(start, end)).trim();
            int colon = host.indexOf(':');
            if (colon > 0) host = host.substring(0, colon);
            return host.isEmpty() ? null : host;
        } catch (Exception ignored) {
            return null;
        }
    }

    private final class TcpConn {
        final String key;
        final int clientIp, serverIp, clientPort, serverPort;
        final long clientIsn, serverIsn;
        long expectedClientSeq;
        long serverSent = 0;
        volatile int state = 0;
        volatile boolean alive = true;
        volatile boolean finPending = false;
        volatile long lastActiveMs = System.currentTimeMillis();
        Socket socket;
        ByteArrayOutputStream helloBuf = new ByteArrayOutputStream(2048);
        final Queue<byte[]> pendingWrites = new ArrayDeque<>();

        TcpConn(PacketUtils.Ip4 ip, String key) {
            this.key = key;
            this.clientIp = ip.src;
            this.serverIp = ip.dst;
            this.clientPort = ip.srcPort;
            this.serverPort = ip.dstPort;
            this.clientIsn = PacketUtils.u32(ip.raw, ip.ipHeaderLength + 4) & 0xFFFFFFFFL;
            this.serverIsn = (long) (Math.random() * 0xFFFFFFFFL) & 0xFFFFFFFFL;
            this.expectedClientSeq = (clientIsn + 1) & 0xFFFFFFFFL;
        }

        void sendSynAck() {
            writeOut(PacketUtils.tcp(serverIp, clientIp, serverPort, clientPort,
                    (int) serverIsn, (int) expectedClientSeq,
                    PacketUtils.FLAG_SYN | PacketUtils.FLAG_ACK, null, MSS));
        }

        void sendAck() {
            writeOut(PacketUtils.tcp(serverIp, clientIp, serverPort, clientPort,
                    (int) ((serverIsn + 1 + serverSent) & 0xFFFFFFFFL),
                    (int) expectedClientSeq, PacketUtils.FLAG_ACK, null, 0));
        }

        void sendRstFromServer() {
            writeOut(PacketUtils.tcp(serverIp, clientIp, serverPort, clientPort,
                    (int) ((serverIsn + 1 + serverSent) & 0xFFFFFFFFL),
                    (int) expectedClientSeq,
                    PacketUtils.FLAG_RST | PacketUtils.FLAG_ACK, null, 0));
        }

        synchronized void handle(PacketUtils.Ip4 ip, byte[] p) {
            if (!alive) return;
            lastActiveMs = System.currentTimeMillis();
            if ((ip.flags & PacketUtils.FLAG_RST) != 0) {
                close();
                tcpMap.remove(key);
                return;
            }
            long seq = PacketUtils.u32(ip.raw, ip.ipHeaderLength + 4) & 0xFFFFFFFFL;
            int len = ip.payloadLength;

            if (state == 0) {
                if (len <= 0) return;
                if (seq != expectedClientSeq) {
                    sendAck();
                    return;
                }
                expectedClientSeq = (seq + len) & 0xFFFFFFFFL;
                sendAck();

                if (helloBuf.size() < 8192) {
                    int take = Math.min(len, 8192 - helloBuf.size());
                    helloBuf.write(p, ip.payloadOffset, take);
                }
                byte[] hb = helloBuf.toByteArray();

                if (hb.length >= 5 && (hb[0] & 0xFF) == 0x16) {
                    int recLen = 5 + (((hb[3] & 0xFF) << 8) | (hb[4] & 0xFF));
                    if (hb.length < recLen && hb.length < 8192) {
                        return;
                    }
                }

                String host = SniParser.extract(hb, 0, hb.length);
                if (host == null) host = extractHttpHost(hb);

                if (host != null) {
                    boolean isBlk = isHostBlockedCached(host);
                    TrafficLog.add(host, isBlk);
                    if (isBlk) {
                        logBlock(host);
                        if (notifyBlocks) notifyBlocked(host);
                        SNI_BLOCKED.incrementAndGet();
                        sendRstFromServer();
                        close();
                        tcpMap.remove(key);
                        return;
                    }
                }

                state = 1;
                helloBuf = null;
                pendingWrites.add(hb);
                if ((ip.flags & PacketUtils.FLAG_FIN) != 0) {
                    expectedClientSeq = (expectedClientSeq + 1) & 0xFFFFFFFFL;
                    finPending = true;
                    sendAck();
                }

                ExecutorService ex = connectExecutor;
                if (ex == null || ex.isShutdown()) {
                    sendRstFromServer();
                    close();
                    tcpMap.remove(key);
                    return;
                }
                ex.execute(this::connectAsync);
                return;
            }

            if (state == 1) {
                if (len > 0) {
                    if (seq == expectedClientSeq) {
                        expectedClientSeq = (seq + len) & 0xFFFFFFFFL;
                        sendAck();
                        if (pendingWrites.size() < 64) {
                            pendingWrites.add(Arrays.copyOfRange(p, ip.payloadOffset, ip.payloadOffset + len));
                        }
                    } else {
                        sendAck();
                        return;
                    }
                }
                if ((ip.flags & PacketUtils.FLAG_FIN) != 0) {
                    expectedClientSeq = (expectedClientSeq + 1) & 0xFFFFFFFFL;
                    finPending = true;
                    sendAck();
                }
                return;
            }

            if (state == 2) {
                if (len > 0) {
                    long end = (seq + len) & 0xFFFFFFFFL;
                    if (seq == expectedClientSeq) {
                        try {
                            if (socket != null) {
                                socket.getOutputStream().write(p, ip.payloadOffset, len);
                            }
                            expectedClientSeq = end;
                            sendAck();
                        } catch (Exception e) {
                            close();
                            tcpMap.remove(key);
                            return;
                        }
                    } else {
                        sendAck();
                        return;
                    }
                }
                if ((ip.flags & PacketUtils.FLAG_FIN) != 0) {
                    expectedClientSeq = (expectedClientSeq + 1) & 0xFFFFFFFFL;
                    try { if (socket != null) socket.shutdownOutput(); } catch (Exception ignored) {}
                    sendAck();
                }
            }
        }

        private void connectAsync() {
            Socket s = null;
            try {
                s = new Socket();
                protect(s);
                s.connect(new InetSocketAddress(
                        PacketUtils.ipToString(serverIp), serverPort), 3500);
                s.setTcpNoDelay(true);
                try { s.setReceiveBufferSize(65536); } catch (Exception ignored) {}
                try { s.setSendBufferSize(65536); } catch (Exception ignored) {}
                s.setSoTimeout(180000);
                OutputStream os = s.getOutputStream();
                synchronized (TcpConn.this) {
                    if (!alive || !running) {
                        try { s.close(); } catch (Exception ignored) {}
                        return;
                    }
                    socket = s;
                    while (!pendingWrites.isEmpty()) {
                        os.write(pendingWrites.poll());
                    }
                    os.flush();
                    state = 2;
                    if (finPending) {
                        try { s.shutdownOutput(); } catch (Exception ignored) {}
                    }
                }
                startReader();
            } catch (Exception e) {
                if (s != null) try { s.close(); } catch (Exception ignored) {}
                sendRstFromServer();
                close();
                tcpMap.remove(key);
            }
        }

        private void startReader() {
            ExecutorService rx = relayExecutor;
            if (rx == null || rx.isShutdown()) {
                sendRstFromServer();
                close();
                tcpMap.remove(key);
                return;
            }
            rx.execute(() -> {
                byte[] b = new byte[16384];
                while (alive && running && socket != null) {
                    try {
                        int n = socket.getInputStream().read(b);
                        lastActiveMs = System.currentTimeMillis();
                        if (n < 0) {
                            int sq = (int) ((serverIsn + 1 + serverSent) & 0xFFFFFFFFL);
                            writeOut(PacketUtils.tcp(serverIp, clientIp, serverPort, clientPort,
                                    sq, (int) expectedClientSeq,
                                    PacketUtils.FLAG_FIN | PacketUtils.FLAG_ACK, null, 0));
                            serverSent = (serverSent + 1) & 0xFFFFFFFFL;
                            break;
                        }
                        int offset = 0;
                        while (offset < n) {
                            int chunk = Math.min(MSS, n - offset);
                            byte[] data = Arrays.copyOfRange(b, offset, offset + chunk);
                            int sq = (int) ((serverIsn + 1 + serverSent) & 0xFFFFFFFFL);
                            writeOut(PacketUtils.tcp(serverIp, clientIp, serverPort, clientPort,
                                    sq, (int) expectedClientSeq,
                                    PacketUtils.FLAG_PSH | PacketUtils.FLAG_ACK, data, 0));
                            serverSent = (serverSent + chunk) & 0xFFFFFFFFL;
                            offset += chunk;
                        }
                    } catch (SocketTimeoutException e) {
                        if (!alive) break;
                        int sq = (int) ((serverIsn + 1 + serverSent) & 0xFFFFFFFFL);
                        writeOut(PacketUtils.tcp(serverIp, clientIp, serverPort, clientPort,
                                sq, (int) expectedClientSeq,
                                PacketUtils.FLAG_FIN | PacketUtils.FLAG_ACK, null, 0));
                        serverSent = (serverSent + 1) & 0xFFFFFFFFL;
                        break;
                    } catch (Exception e) {
                        if (!alive) break;
                        sendRstFromServer();
                        break;
                    }
                }
                close();
                tcpMap.remove(key);
            });
        }

        synchronized void close() {
            alive = false;
            pendingWrites.clear();
            if (socket != null) try { socket.close(); } catch (Exception ignored) {}
        }
    }

    private boolean isHostBlockedCached(String host) {
        if (host == null || rules == null) return false;
        String key = host.toLowerCase(Locale.ROOT);
        Boolean cached = blockDecisionCache.get(key);
        if (cached != null) return cached;
        boolean res = rules.isBlocked(key);
        if (blockDecisionCache.size() >= MAX_BLOCK_CACHE) blockDecisionCache.clear();
        blockDecisionCache.put(key, res);
        return res;
    }

    public static boolean isRunning(Context c) {
        SharedPreferences p = c.getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE);
        return p.getBoolean(Blocklist.KEY_ENABLED, false);
    }
}
