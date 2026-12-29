package com.bloqueador.anuncios;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Interfaz nativa Cyber-Reactor v7.8 (Turbo Speed + Zero-Ads) sincronizada con la Web App y 36 DNS. */
public class MainActivity extends Activity {

    private static final int REQ_VPN = 42;
    private static final int REQ_NOTIF = 43;

    private static final int BG_DARK = Color.parseColor("#080D17");
    private static final int BG_BAR = Color.parseColor("#0C1322");
    private static final int BG_SURFACE = Color.parseColor("#111A2D");
    private static final int BG_SURFACE_2 = Color.parseColor("#18243E");
    private static final int BORDER_SUBTLE = Color.parseColor("#213254");
    private static final int CYAN = Color.parseColor("#00E5FF");
    private static final int EMERALD = Color.parseColor("#00E68A");
    private static final int ROSE = Color.parseColor("#FF4D6D");
    private static final int AMBER = Color.parseColor("#FFC247");
    private static final int INDIGO = Color.parseColor("#93C5FD");
    private static final int TEXT_PRIMARY = Color.parseColor("#F1F5FF");
    private static final int TEXT_MUTED = Color.parseColor("#879BC0");

    private final ScrollView[] tabViews = new ScrollView[4];
    private final LinearLayout[] navItems = new LinearLayout[4];
    private final View[] navBars = new View[4];
    private final ImageView[] navIcons = new ImageView[4];
    private final TextView[] navLabels = new TextView[4];
    private int activeTab = 0;

    // Header & Protection tab (Cyber-Reactor v7.8 Turbo — 4-ring HUD + Radar Sweep + Shockwave)
    private TextView tvTopNet, tvTopKey, tvTopUptime;
    private LinearLayout topKeyBox, btnPower, powerOuterBezel, powerInnerPlate, alertBanner;
    private View vPulseRing, vRadarSweep, vShockwave1, vShockwave2, vCoreHalo;
    private ObjectAnimator pulseAnim, orbitAnim, innerOrbitAnim, microOrbitAnim, harmonicOrbitAnim, radarAnim, corePulseAnim;
    private ImageView ivTopKey, ivKey, ivOrbitalRing, ivInnerOrbit, ivMicroRing, ivHarmonicRing;
    private TextView tvKeyLabel, tvState, tvSubState, tvAlertText;
    private TextView tvHeroNet, tvHeroQuic, tvHeroSni, tvHeroVideo, tvHeroHonor;
    private final TextView[] scopeButtons = new TextView[3];
    private LinearLayout btnAntiDisconnect;
    private TextView tvAntiDisconnect;
    private TextView tvAds, tvQueries, tvListCount, tvLast;
    private TextView tvRowPackets, tvRowDoh, tvRowQuic, tvRowDns;

    // Activity tab
    private final TextView[] filterPills = new TextView[3];
    private int activityFilter = 0;
    private String activityQuery = "";
    private EditText etSearch;
    private LinearLayout boxHistory;
    private TextView tvRatioPct, tvRatioDetail, tvManual;
    private View vRatioBlocked, vRatioAllowed;

    // Filters tab
    private Switch swBlockAll, swSni, swMeta, swQuic, swDot, swNotify, swVideoAds, swHonorTelemetry, swBatterySaver;
    private Spinner spScope;
    private Spinner spProvider;
    private EditText etBlock, etAllow;
    private TextView tvRules, tvUpdateStatus, tvDnsNote;

    // Permissions tab
    private LinearLayout boxPerms, btnGrantPermsBox;
    private ImageView ivGrantPerms;
    private TextView tvPermsSummary, btnGrantPerms;

    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean loadingPrefs = false;
    private boolean dnsSpinnerUserTouch = false;
    private int lastSyncedDnsPos = -1;
    private long enabledAt = 0;
    private long lastAutoStartAt = 0;
    private int cachedDomainCount = -1;
    private int tickCount = 0;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            try {
                refresh();
            } catch (Throwable t) {
                CrashLogger.log(MainActivity.this, t);
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashLogger.install(getApplicationContext());
        try {
            prefs = Blocklist.prefs(this);

            if (!prefs.getBoolean(Blocklist.KEY_DNS_MIGRATED_77, false)) {
                int oldProv = prefs.getInt(Blocklist.KEY_DNS_PROVIDER, DnsProviders.DEFAULT);
                SharedPreferences.Editor ed = prefs.edit()
                        .putBoolean(Blocklist.KEY_DNS_MIGRATED_32, true)
                        .putBoolean(Blocklist.KEY_DNS_MIGRATED_76, true)
                        .putBoolean(Blocklist.KEY_DNS_MIGRATED_77, true);
                if (oldProv == 2 || oldProv == 3 || oldProv == 8 || oldProv == 18 || oldProv == 24 || oldProv == 25) {
                    ed.putInt(Blocklist.KEY_DNS_PROVIDER, DnsProviders.DEFAULT);
                }
                ed.apply();
            }

            setContentView(buildUi());
            loadPrefs();
            selectTab(0);
            autoEnsureVpn();
            refresh();
            requestNotifications();
            autoUpdateListIfNeeded();
            handler.post(ticker);
        } catch (Throwable t) {
            CrashLogger.log(this, t);
            showErrorScreen(t);
        }
    }

    private void autoUpdateListIfNeeded() {
        int before = Blocklist.count(this);
        cachedDomainCount = before;
        boolean refreshed77 = prefs.getBoolean(Blocklist.KEY_BLOCKLIST_77_REFRESHED, false);
        if (before >= 140000 && refreshed77) return;
        new Thread(() -> {
            int n = Blocklist.download(getApplicationContext());
            if (n > 0) {
                prefs.edit().putBoolean(Blocklist.KEY_BLOCKLIST_77_REFRESHED, true).apply();
                handler.post(() -> {
                    int after = Blocklist.count(MainActivity.this);
                    cachedDomainCount = after;
                    reloadRules();
                    refresh();
                    if (tvRules != null) tvRules.setText(Blocklist.stats(MainActivity.this));
                    if (tvUpdateStatus != null) {
                        tvUpdateStatus.setText("Base activa: " + String.format("%,d", after) + " dominios");
                    }
                    if (after > before + 1000) {
                        toast("Lista ampliada: " + String.format("%,d", after) + " dominios");
                    }
                });
            }
        }, "AutoUpdateList").start();
    }

    private void showErrorScreen(Throwable t) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(BG_DARK);
        box.setPadding(dp(20), dp(28), dp(20), dp(28));
        TextView t1 = new TextView(this);
        t1.setText("Error al iniciar la aplicación");
        t1.setTextSize(18);
        t1.setTypeface(null, Typeface.BOLD);
        t1.setTextColor(ROSE);
        box.addView(t1);
        TextView t2 = new TextView(this);
        t2.setText(String.valueOf(t));
        t2.setTextSize(12);
        t2.setTextColor(TEXT_PRIMARY);
        t2.setPadding(0, dp(12), 0, dp(18));
        box.addView(t2);
        box.addView(pillButton("Reintentar", CYAN, BG_DARK, v -> recreate()));
        box.addView(spaceV(8));
        box.addView(pillButton("Ver registro de errores", BG_SURFACE_2, TEXT_PRIMARY, v -> showDiagnostic()));
        box.addView(spaceV(8));
        box.addView(pillButton("Restablecer configuración", ROSE, Color.WHITE, v -> {
            try {
                getSharedPreferences(Blocklist.PREFS, MODE_PRIVATE).edit().clear().apply();
                CrashLogger.clear(this);
                recreate();
            } catch (Exception ignored) {}
        }));
        setContentView(box);
    }

    private void showDiagnostic() {
        try {
            new AlertDialog.Builder(this)
                    .setTitle("Registro de errores")
                    .setMessage(CrashLogger.read(this))
                    .setPositiveButton("Limpiar", (d, w) -> CrashLogger.clear(this))
                    .setNeutralButton("Cerrar", null)
                    .show();
        } catch (Exception ignored) {}
    }

    @Override protected void onResume() {
        super.onResume();
        autoEnsureVpn();
        refresh();
    }

    @Override protected void onPause() {
        pauseReactorEffects();
        super.onPause();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(ticker);
        pauseReactorEffects();
        super.onDestroy();
    }

    private void pauseReactorEffects() {
        if (pulseAnim != null) pulseAnim.cancel();
        if (orbitAnim != null) orbitAnim.cancel();
        if (innerOrbitAnim != null) innerOrbitAnim.cancel();
        if (microOrbitAnim != null) microOrbitAnim.cancel();
        if (harmonicOrbitAnim != null) harmonicOrbitAnim.cancel();
        if (radarAnim != null) radarAnim.cancel();
        if (corePulseAnim != null) corePulseAnim.cancel();
    }

    private void autoEnsureVpn() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Blocklist.KEY_ENABLED, false);
        boolean real = AdBlockVpnService.SERVICE_RUNNING.get();
        if (!enabled || real) return;
        if (VpnService.prepare(this) != null) {
            prefs.edit().putBoolean(Blocklist.KEY_ENABLED, false).apply();
            enabledAt = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastAutoStartAt < 3500) return;
        lastAutoStartAt = now;
        enabledAt = now;
        sendServiceAction(AdBlockVpnService.ACTION_START);
    }

    // ---------------------------------------------------------------- UI ROOT

    private ViewGroup buildUi() {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(BG_DARK);

        shell.addView(buildTopHeader());

        View headerLine = new View(this);
        headerLine.setBackgroundColor(Color.parseColor("#162138"));
        headerLine.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        shell.addView(headerLine);

        FrameLayout content = new FrameLayout(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        tabViews[0] = wrapScroll(buildProtectionTab());
        tabViews[1] = wrapScroll(buildActivityTab());
        tabViews[2] = wrapScroll(buildFiltersTab());
        tabViews[3] = wrapScroll(buildPermissionsTab());

        for (ScrollView sv : tabViews) {
            content.addView(sv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }
        shell.addView(content);

        View navLine = new View(this);
        navLine.setBackgroundColor(Color.parseColor("#162138"));
        navLine.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        shell.addView(navLine);

        shell.addView(buildBottomNav());
        return shell;
    }

    private LinearLayout buildTopHeader() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(BG_BAR);
        bar.setPadding(dp(14), dp(11), dp(14), dp(11));

        LinearLayout logoWrap = new LinearLayout(this);
        logoWrap.setGravity(Gravity.CENTER);
        logoWrap.setBackground(roundedBg(Color.parseColor("#0F233C"), Color.parseColor("#235D85"), 13));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(40), dp(40));
        llp.setMargins(0, 0, dp(10), 0);
        logoWrap.setLayoutParams(llp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_power_shield);
        logo.clearColorFilter();
        logo.setLayoutParams(new LinearLayout.LayoutParams(dp(25), dp(25)));
        logoWrap.addView(logo);
        bar.addView(logoWrap);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView brand = new TextView(this);
        brand.setText("Adblock Gamer Pro");
        brand.setTextSize(14.5f);
        brand.setTypeface(null, Typeface.BOLD);
        brand.setTextColor(TEXT_PRIMARY);
        titleRow.addView(brand);

        TextView ver = new TextView(this);
        ver.setText("· v7.8");
        ver.setTextSize(12);
        ver.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        ver.setTextColor(CYAN);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.setMargins(dp(6), 0, 0, 0);
        ver.setLayoutParams(vlp);
        titleRow.addView(ver);

        left.addView(titleRow);

        tvTopNet = new TextView(this);
        tvTopNet.setText("Comprobando red...");
        tvTopNet.setTextSize(11);
        tvTopNet.setTextColor(TEXT_MUTED);
        tvTopNet.setSingleLine(true);
        tvTopNet.setEllipsize(TextUtils.TruncateAt.END);
        tvTopNet.setPadding(0, dp(2), 0, 0);
        left.addView(tvTopNet);

        bar.addView(left);

        topKeyBox = new LinearLayout(this);
        topKeyBox.setOrientation(LinearLayout.HORIZONTAL);
        topKeyBox.setGravity(Gravity.CENTER_VERTICAL);
        topKeyBox.setBackground(roundedBg(Color.parseColor("#24111B"), Color.parseColor("#5C2032"), 999));
        topKeyBox.setPadding(dp(10), dp(6), dp(11), dp(6));

        ivTopKey = new ImageView(this);
        ivTopKey.setImageResource(R.drawable.ic_key_gamer);
        ivTopKey.setColorFilter(ROSE, PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams iklp = new LinearLayout.LayoutParams(dp(14), dp(14));
        iklp.setMargins(0, 0, dp(5), 0);
        ivTopKey.setLayoutParams(iklp);
        topKeyBox.addView(ivTopKey);

        tvTopKey = new TextView(this);
        tvTopKey.setText("SIN LLAVE");
        tvTopKey.setTextSize(10);
        tvTopKey.setTypeface(null, Typeface.BOLD);
        tvTopKey.setTextColor(ROSE);
        tvTopKey.setIncludeFontPadding(false);
        topKeyBox.addView(tvTopKey);
        topKeyBox.setOnClickListener(v -> {
            if (btnPower != null) btnPower.performClick();
        });

        bar.addView(topKeyBox);
        return bar;
    }

    // --------------------------------------------------------- TAB 1: PROTECCIÓN (CYBER-REACTOR v7.8)

    private LinearLayout buildProtectionTab() {
        LinearLayout root = tabContainer();

        LinearLayout hero = cardBox(16, 13);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);

        // Clean unboxed live TUN0 telemetry line matching Web v7.8
        tvTopUptime = new TextView(this);
        tvTopUptime.setText("TUN0 · EN ESPERA · v7.8");
        tvTopUptime.setTextSize(10.5f);
        tvTopUptime.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvTopUptime.setTextColor(TEXT_MUTED);
        tvTopUptime.setPadding(0, dp(2), 0, dp(6));
        hero.addView(tvTopUptime);

        // 4-Ring Cyber-Reactor v7.8 Turbo Stage
        FrameLayout powerStage = new FrameLayout(this);
        int stageSize = dp(236);
        LinearLayout.LayoutParams stageLp = new LinearLayout.LayoutParams(stageSize, stageSize);
        stageLp.gravity = Gravity.CENTER_HORIZONTAL;
        powerStage.setLayoutParams(stageLp);

        // Breathing outer halo
        vPulseRing = new View(this);
        vPulseRing.setBackground(roundedBg(Color.TRANSPARENT, Color.parseColor("#33FF4D6D"), 999));
        vPulseRing.setLayoutParams(new FrameLayout.LayoutParams(dp(230), dp(230), Gravity.CENTER));
        vPulseRing.setAlpha(0.32f);
        powerStage.addView(vPulseRing);

        // Conic Radar Sweep Beam behind HUD rings
        vRadarSweep = new View(this);
        vRadarSweep.setBackground(makeRadarSweepDrawable(EMERALD, CYAN));
        vRadarSweep.setAlpha(0.0f);
        vRadarSweep.setLayoutParams(new FrameLayout.LayoutParams(dp(224), dp(224), Gravity.CENTER));
        powerStage.addView(vRadarSweep);

        // Interactive Double Shockwave Ripples (triggered on tap/toggle/reconnect)
        vShockwave1 = new View(this);
        vShockwave1.setBackground(roundedBg(Color.TRANSPARENT, EMERALD, 999));
        vShockwave1.setAlpha(0f);
        vShockwave1.setLayoutParams(new FrameLayout.LayoutParams(dp(190), dp(190), Gravity.CENTER));
        powerStage.addView(vShockwave1);

        vShockwave2 = new View(this);
        vShockwave2.setBackground(roundedBg(Color.TRANSPARENT, CYAN, 999));
        vShockwave2.setAlpha(0f);
        vShockwave2.setLayoutParams(new FrameLayout.LayoutParams(dp(190), dp(190), Gravity.CENTER));
        powerStage.addView(vShockwave2);

        // Core pulsing aura directly behind button bezel
        vCoreHalo = new View(this);
        vCoreHalo.setBackground(makeCoreHaloDrawable(EMERALD));
        vCoreHalo.setAlpha(0f);
        vCoreHalo.setLayoutParams(new FrameLayout.LayoutParams(dp(186), dp(186), Gravity.CENTER));
        powerStage.addView(vCoreHalo);

        // Ring 1: Outer orbital HUD arc (CW)
        ivOrbitalRing = new ImageView(this);
        ivOrbitalRing.setImageResource(R.drawable.ic_reactor_ring);
        ivOrbitalRing.setColorFilter(ROSE, PorterDuff.Mode.SRC_IN);
        ivOrbitalRing.setAlpha(0.60f);
        ivOrbitalRing.setLayoutParams(new FrameLayout.LayoutParams(dp(222), dp(222), Gravity.CENTER));
        powerStage.addView(ivOrbitalRing);

        // Ring 2: Inner counter-rotating orbital telemetry arc (CCW)
        ivInnerOrbit = new ImageView(this);
        ivInnerOrbit.setImageResource(R.drawable.ic_reactor_ring);
        ivInnerOrbit.setColorFilter(CYAN, PorterDuff.Mode.SRC_IN);
        ivInnerOrbit.setRotation(45f);
        ivInnerOrbit.setAlpha(0.42f);
        ivInnerOrbit.setLayoutParams(new FrameLayout.LayoutParams(dp(202), dp(202), Gravity.CENTER));
        powerStage.addView(ivInnerOrbit);

        // Ring 3: Micro-tick radar track (CW fast)
        ivMicroRing = new ImageView(this);
        ivMicroRing.setImageResource(R.drawable.ic_reactor_micro);
        ivMicroRing.setColorFilter(EMERALD, PorterDuff.Mode.SRC_IN);
        ivMicroRing.setAlpha(0.35f);
        ivMicroRing.setLayoutParams(new FrameLayout.LayoutParams(dp(186), dp(186), Gravity.CENTER));
        powerStage.addView(ivMicroRing);

        // Ring 4: Harmonic precision bezel ring (CCW)
        ivHarmonicRing = new ImageView(this);
        ivHarmonicRing.setImageResource(R.drawable.ic_reactor_harmonic);
        ivHarmonicRing.setColorFilter(CYAN, PorterDuff.Mode.SRC_IN);
        ivHarmonicRing.setAlpha(0.38f);
        ivHarmonicRing.setLayoutParams(new FrameLayout.LayoutParams(dp(174), dp(174), Gravity.CENTER));
        powerStage.addView(ivHarmonicRing);

        // Triple-step machined metallic outer bezel around core button
        powerOuterBezel = new LinearLayout(this);
        powerOuterBezel.setGravity(Gravity.CENTER);
        powerOuterBezel.setBackground(roundedBg(Color.parseColor("#131D34"), Color.parseColor("#2A416E"), 999));
        powerOuterBezel.setLayoutParams(new FrameLayout.LayoutParams(dp(162), dp(162), Gravity.CENTER));

        btnPower = new LinearLayout(this);
        btnPower.setOrientation(LinearLayout.VERTICAL);
        btnPower.setGravity(Gravity.CENTER);
        btnPower.setPadding(0, 0, 0, 0);
        btnPower.setLayoutParams(new LinearLayout.LayoutParams(dp(150), dp(150)));
        btnPower.setBackgroundResource(R.drawable.bg_gamer_off);

        powerInnerPlate = new LinearLayout(this);
        powerInnerPlate.setGravity(Gravity.CENTER);
        powerInnerPlate.setBackground(roundedBg(Color.parseColor("#2A1524"), Color.parseColor("#6E2842"), 999));
        LinearLayout.LayoutParams plateLp = new LinearLayout.LayoutParams(dp(68), dp(68));
        plateLp.gravity = Gravity.CENTER_HORIZONTAL;
        powerInnerPlate.setLayoutParams(plateLp);

        ivKey = new ImageView(this);
        ivKey.setImageResource(R.drawable.ic_power_core);
        ivKey.setScaleType(ImageView.ScaleType.FIT_CENTER);
        ivKey.setColorFilter(ROSE, PorterDuff.Mode.SRC_IN);
        ivKey.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        powerInnerPlate.addView(ivKey);
        btnPower.addView(powerInnerPlate);

        tvKeyLabel = new TextView(this);
        tvKeyLabel.setText("ACTIVAR");
        tvKeyLabel.setTextSize(9.5f);
        tvKeyLabel.setTypeface(null, Typeface.BOLD);
        tvKeyLabel.setLetterSpacing(0.11f);
        tvKeyLabel.setTextColor(TEXT_PRIMARY);
        tvKeyLabel.setIncludeFontPadding(false);
        tvKeyLabel.setGravity(Gravity.CENTER);
        tvKeyLabel.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        tvKeyLabel.setBackground(roundedBg(Color.parseColor("#1A1328"), Color.parseColor("#54243B"), 999));
        tvKeyLabel.setPadding(dp(11), dp(4), dp(11), dp(4));
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.gravity = Gravity.CENTER_HORIZONTAL;
        tLp.setMargins(0, dp(7), 0, 0);
        tvKeyLabel.setLayoutParams(tLp);
        btnPower.addView(tvKeyLabel);

        btnPower.setOnClickListener(v -> {
            boolean enabled = prefs.getBoolean(Blocklist.KEY_ENABLED, false);
            boolean real = AdBlockVpnService.SERVICE_RUNNING.get();
            triggerReactorBurst(enabled && real ? ROSE : EMERALD);
            if (enabled && !real && (enabledAt == 0 || System.currentTimeMillis() - enabledAt > 4000)) {
                startProtection();
            } else {
                toggleProtection();
            }
        });
        powerOuterBezel.addView(btnPower);
        powerStage.addView(powerOuterBezel);
        hero.addView(powerStage);

        tvState = new TextView(this);
        tvState.setText("Protección desactivada");
        tvState.setTextSize(17);
        tvState.setTypeface(null, Typeface.BOLD);
        tvState.setTextColor(ROSE);
        tvState.setGravity(Gravity.CENTER);
        tvState.setPadding(0, dp(8), 0, dp(2));
        hero.addView(tvState);

        tvSubState = new TextView(this);
        tvSubState.setText("Pulsa el reactor para proteger WiFi y Datos 4G/5G");
        tvSubState.setTextSize(12);
        tvSubState.setTextColor(TEXT_MUTED);
        tvSubState.setGravity(Gravity.CENTER);
        tvSubState.setPadding(0, 0, 0, dp(10));
        hero.addView(tvSubState);

        // Quick Network Coverage Selector right inside Protection (synced with Filtros Spinner)
        LinearLayout scopeQuickRow = new LinearLayout(this);
        scopeQuickRow.setOrientation(LinearLayout.HORIZONTAL);
        scopeQuickRow.setWeightSum(3);
        LinearLayout.LayoutParams sqLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sqLp.setMargins(0, 0, 0, dp(9));
        scopeQuickRow.setLayoutParams(sqLp);

        String[] scopeLabels = { "Wi-Fi + Datos", "Solo Wi-Fi", "Datos 4G/5G" };
        for (int i = 0; i < 3; i++) {
            final int sIdx = i;
            TextView sb = new TextView(this);
            sb.setText(scopeLabels[i]);
            sb.setTextSize(10.5f);
            sb.setTypeface(null, Typeface.BOLD);
            sb.setGravity(Gravity.CENTER);
            sb.setPadding(dp(4), dp(7), dp(4), dp(7));
            LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 2) sblp.setMargins(0, 0, dp(6), 0);
            sb.setLayoutParams(sblp);
            sb.setOnClickListener(v -> applyNetworkScope(sIdx, true));
            scopeButtons[i] = sb;
            scopeQuickRow.addView(sb);
        }
        hero.addView(scopeQuickRow);

        // Anti-desconexión 24/7 + Refrescar túnel strip
        LinearLayout guardRow = new LinearLayout(this);
        guardRow.setOrientation(LinearLayout.HORIZONTAL);
        guardRow.setWeightSum(2);
        LinearLayout.LayoutParams grLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        grLp.setMargins(0, 0, 0, dp(9));
        guardRow.setLayoutParams(grLp);

        btnAntiDisconnect = new LinearLayout(this);
        btnAntiDisconnect.setOrientation(LinearLayout.HORIZONTAL);
        btnAntiDisconnect.setGravity(Gravity.CENTER);
        btnAntiDisconnect.setPadding(dp(8), dp(7), dp(8), dp(7));
        LinearLayout.LayoutParams adLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        adLp.setMargins(0, 0, dp(6), 0);
        btnAntiDisconnect.setLayoutParams(adLp);

        tvAntiDisconnect = new TextView(this);
        tvAntiDisconnect.setText("Anti-desconexión 24/7");
        tvAntiDisconnect.setTextSize(10.5f);
        tvAntiDisconnect.setTypeface(null, Typeface.BOLD);
        tvAntiDisconnect.setSingleLine(true);
        btnAntiDisconnect.addView(tvAntiDisconnect);
        btnAntiDisconnect.setOnClickListener(v -> toggleAntiDisconnect());
        guardRow.addView(btnAntiDisconnect);

        LinearLayout btnRefreshTunnel = pillIconButton(R.drawable.ic_btn_radar, "Refrescar túnel",
                BG_SURFACE_2, CYAN, v -> {
            triggerReactorBurst(CYAN);
            if (AdBlockVpnService.SERVICE_RUNNING.get()) {
                reconnectVpn();
                toast("Refrescando túnel sin desconectar...");
            } else {
                startProtection();
            }
        });
        btnRefreshTunnel.setPadding(dp(8), dp(7), dp(8), dp(7));
        btnRefreshTunnel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        guardRow.addView(btnRefreshTunnel);
        hero.addView(guardRow);

        hero.addView(divider());

        LinearLayout heroStrip = new LinearLayout(this);
        heroStrip.setOrientation(LinearLayout.HORIZONTAL);
        heroStrip.setWeightSum(3);
        heroStrip.setPadding(0, dp(8), 0, 0);
        heroStrip.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tvHeroNet = miniTag(heroStrip, "WiFi + 4G/5G");
        tvHeroQuic = miniTag(heroStrip, "QUIC / DoH");
        tvHeroSni = miniTag(heroStrip, "Filtro SNI");
        hero.addView(heroStrip);

        LinearLayout heroStrip2 = new LinearLayout(this);
        heroStrip2.setOrientation(LinearLayout.HORIZONTAL);
        heroStrip2.setWeightSum(2);
        heroStrip2.setPadding(0, dp(5), 0, 0);
        heroStrip2.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tvHeroVideo = miniTag(heroStrip2, "Video-Ads: ON");
        tvHeroHonor = miniTag(heroStrip2, "HONOR Telemetría: OFF");
        hero.addView(heroStrip2);

        root.addView(hero);

        alertBanner = new LinearLayout(this);
        alertBanner.setOrientation(LinearLayout.HORIZONTAL);
        alertBanner.setGravity(Gravity.CENTER_VERTICAL);
        alertBanner.setBackground(roundedBg(Color.parseColor("#241B0E"), Color.parseColor("#664818"), 14));
        alertBanner.setPadding(dp(12), dp(9), dp(12), dp(9));
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        abLp.setMargins(0, dp(9), 0, 0);
        alertBanner.setLayoutParams(abLp);

        ImageView alertIc = new ImageView(this);
        alertIc.setImageResource(R.drawable.ic_alert_small);
        alertIc.setColorFilter(AMBER, PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams aicLp = new LinearLayout.LayoutParams(dp(16), dp(16));
        aicLp.setMargins(0, 0, dp(8), 0);
        alertIc.setLayoutParams(aicLp);
        alertBanner.addView(alertIc);

        tvAlertText = new TextView(this);
        tvAlertText.setText("Faltan permisos recomendados");
        tvAlertText.setTextSize(12);
        tvAlertText.setTextColor(AMBER);
        tvAlertText.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        alertBanner.addView(tvAlertText);

        TextView fixBtn = new TextView(this);
        fixBtn.setText("Revisar");
        fixBtn.setTextSize(11);
        fixBtn.setTypeface(null, Typeface.BOLD);
        fixBtn.setTextColor(BG_DARK);
        fixBtn.setBackground(roundedBg(AMBER, AMBER, 999));
        fixBtn.setPadding(dp(11), dp(4), dp(11), dp(4));
        alertBanner.addView(fixBtn);
        alertBanner.setOnClickListener(v -> selectTab(3));
        root.addView(alertBanner);

        LinearLayout metrics = new LinearLayout(this);
        metrics.setOrientation(LinearLayout.HORIZONTAL);
        metrics.setWeightSum(3);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.setMargins(0, dp(9), 0, 0);
        metrics.setLayoutParams(mlp);

        tvAds = metricCard(metrics, R.drawable.ic_nav_shield, "0", "Bloqueados", EMERALD, true, v -> selectTab(1));
        tvQueries = metricCard(metrics, R.drawable.ic_nav_activity, "0", "Consultas", CYAN, true, v -> selectTab(1));
        tvListCount = metricCard(metrics, R.drawable.ic_perm_data, "204k", "Dominios", INDIGO, false, v -> selectTab(2));
        root.addView(metrics);

        LinearLayout lastCard = cardBox(15, 10);
        lastCard.addView(cardTitleIcon(R.drawable.ic_block_small, ROSE, "ÚLTIMO ANUNCIO CORTADO"));
        tvLast = new TextView(this);
        tvLast.setText("Ninguno aún — abre un juego o app");
        tvLast.setTextSize(12);
        tvLast.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvLast.setTextColor(TEXT_PRIMARY);
        tvLast.setSingleLine(true);
        tvLast.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        tvLast.setPadding(0, dp(2), 0, 0);
        lastCard.addView(tvLast);
        root.addView(lastCard);

        LinearLayout tunnelCard = cardBox(15, 10);
        tunnelCard.addView(cardTitleIcon(R.drawable.ic_nav_shield, CYAN, "ESTADO DEL TÚNEL (tun0)"));
        tvRowPackets = kvRowIcon(tunnelCard, R.drawable.ic_row_packets, CYAN, "Paquetes filtrados", "0");
        tunnelCard.addView(divider());
        tvRowDoh = kvRowIcon(tunnelCard, R.drawable.ic_row_doh, EMERALD, "DoT / DoH bloqueados", "0");
        tunnelCard.addView(divider());
        tvRowQuic = kvRowIcon(tunnelCard, R.drawable.ic_row_quic, AMBER, "QUIC cortados (443/8443)", "0");
        tunnelCard.addView(divider());
        tvRowDns = kvRowIcon(tunnelCard, R.drawable.ic_row_dns, INDIGO, "Servidor DNS", "Control D + OISD");
        tunnelCard.addView(spaceV(8));
        tunnelCard.addView(pillIconButton(R.drawable.ic_trash, "Reiniciar contadores",
                BG_DARK, TEXT_MUTED, v -> resetSessionStats()));
        root.addView(tunnelCard);

        LinearLayout quick = new LinearLayout(this);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        quick.setWeightSum(2);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qlp.setMargins(0, dp(10), 0, 0);
        quick.setLayoutParams(qlp);

        LinearLayout b1 = pillIconButton(R.drawable.ic_btn_download, "Actualizar listas",
                EMERALD, Color.parseColor("#041A11"), v -> downloadBlocklistNow());
        LinearLayout.LayoutParams b1lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1lp.setMargins(0, 0, dp(5), 0);
        b1.setLayoutParams(b1lp);
        quick.addView(b1);

        LinearLayout b2 = pillIconButton(R.drawable.ic_btn_radar, "Ver actividad",
                BG_SURFACE_2, TEXT_PRIMARY, v -> selectTab(1));
        LinearLayout.LayoutParams b2lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b2lp.setMargins(dp(5), 0, 0, 0);
        b2.setLayoutParams(b2lp);
        quick.addView(b2);

        root.addView(quick);
        return root;
    }

    // --------------------------------------------------------- TAB 2: ACTIVIDAD

    private LinearLayout buildActivityTab() {
        LinearLayout root = tabContainer();

        LinearLayout headerCard = cardBox(15, 13);
        headerCard.addView(cardTitleIcon(R.drawable.ic_btn_radar, CYAN, "TRÁFICO EN TIEMPO REAL"));
        TextView desc = new TextView(this);
        desc.setText("Pulsa Bloquear en cualquier dominio verde si ves publicidad en un juego o app.");
        desc.setTextSize(12);
        desc.setTextColor(TEXT_MUTED);
        desc.setPadding(0, dp(2), 0, dp(10));
        headerCard.addView(desc);

        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = { "Todos", "Bloqueados", "Permitidos" };
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView chip = new TextView(this);
            chip.setText(names[i]);
            chip.setTextSize(11);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(10), dp(7), dp(10), dp(7));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 2) clp.setMargins(0, 0, dp(6), 0);
            chip.setLayoutParams(clp);
            chip.setOnClickListener(v -> {
                activityFilter = idx;
                styleFilterChips();
                renderHistory();
            });
            filterPills[i] = chip;
            chips.addView(chip);
        }
        styleFilterChips();
        headerCard.addView(chips);

        LinearLayout searchBox = new LinearLayout(this);
        searchBox.setOrientation(LinearLayout.HORIZONTAL);
        searchBox.setGravity(Gravity.CENTER_VERTICAL);
        searchBox.setBackground(roundedBg(BG_DARK, BORDER_SUBTLE, 11));
        searchBox.setPadding(dp(10), dp(2), dp(8), dp(2));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, dp(9), 0, 0);
        searchBox.setLayoutParams(slp);

        ImageView sIc = new ImageView(this);
        sIc.setImageResource(R.drawable.ic_search_small);
        sIc.setColorFilter(TEXT_MUTED, PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams silp = new LinearLayout.LayoutParams(dp(15), dp(15));
        silp.setMargins(0, 0, dp(8), 0);
        sIc.setLayoutParams(silp);
        searchBox.addView(sIc);

        etSearch = new EditText(this);
        etSearch.setHint("Buscar dominio (ej: mollyflow, emochi)...");
        etSearch.setTextSize(12);
        etSearch.setSingleLine(true);
        etSearch.setBackground(null);
        etSearch.setTextColor(TEXT_PRIMARY);
        etSearch.setHintTextColor(Color.parseColor("#52668A"));
        etSearch.setPadding(0, dp(7), 0, dp(7));
        etSearch.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                activityQuery = s == null ? "" : s.toString().trim().toLowerCase();
                renderHistory();
            }
        });
        searchBox.addView(etSearch);

        TextView clearBtn = new TextView(this);
        clearBtn.setText("Limpiar");
        clearBtn.setTextSize(10);
        clearBtn.setTypeface(null, Typeface.BOLD);
        clearBtn.setTextColor(TEXT_MUTED);
        clearBtn.setPadding(dp(8), dp(5), dp(6), dp(5));
        clearBtn.setOnClickListener(v -> etSearch.setText(""));
        searchBox.addView(clearBtn);

        headerCard.addView(searchBox);
        root.addView(headerCard);

        LinearLayout ratioCard = cardBox(15, 11);
        LinearLayout ratioHead = new LinearLayout(this);
        ratioHead.setOrientation(LinearLayout.HORIZONTAL);
        ratioHead.setGravity(Gravity.CENTER_VERTICAL);
        ratioHead.setPadding(0, 0, 0, dp(6));

        tvRatioDetail = new TextView(this);
        tvRatioDetail.setText("Bloqueados vs. Permitidos (0/0)");
        tvRatioDetail.setTextSize(11);
        tvRatioDetail.setTypeface(null, Typeface.BOLD);
        tvRatioDetail.setTextColor(TEXT_MUTED);
        tvRatioDetail.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ratioHead.addView(tvRatioDetail);

        tvRatioPct = new TextView(this);
        tvRatioPct.setText("0% bloqueado");
        tvRatioPct.setTextSize(11);
        tvRatioPct.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvRatioPct.setTextColor(ROSE);
        ratioHead.addView(tvRatioPct);
        ratioCard.addView(ratioHead);

        LinearLayout ratioBarWrap = new LinearLayout(this);
        ratioBarWrap.setOrientation(LinearLayout.HORIZONTAL);
        ratioBarWrap.setBackground(roundedBg(BG_DARK, BORDER_SUBTLE, 999));
        ratioBarWrap.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(8)));

        vRatioBlocked = new View(this);
        vRatioBlocked.setBackgroundColor(ROSE);
        vRatioBlocked.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 50f));
        ratioBarWrap.addView(vRatioBlocked);

        vRatioAllowed = new View(this);
        vRatioAllowed.setBackgroundColor(EMERALD);
        vRatioAllowed.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 50f));
        ratioBarWrap.addView(vRatioAllowed);

        ratioCard.addView(ratioBarWrap);
        root.addView(ratioCard);

        LinearLayout listCard = cardBox(12, 8);
        boxHistory = new LinearLayout(this);
        boxHistory.setOrientation(LinearLayout.VERTICAL);
        listCard.addView(boxHistory);
        root.addView(listCard);

        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.HORIZONTAL);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.setMargins(0, dp(10), 0, 0);
        foot.setLayoutParams(flp);

        tvManual = new TextView(this);
        tvManual.setText("Bloqueados a mano: 0 | Permitidos: 0");
        tvManual.setTextSize(11);
        tvManual.setTextColor(TEXT_MUTED);
        tvManual.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        foot.addView(tvManual);

        foot.addView(pillIconButton(R.drawable.ic_trash, "Limpiar lista", BG_SURFACE_2, TEXT_PRIMARY, v -> {
            TrafficLog.clear();
            renderHistory();
            toast("Historial limpio");
        }));

        root.addView(foot);
        return root;
    }

    // --------------------------------------------------------- TAB 3: FILTROS

    private LinearLayout buildFiltersTab() {
        LinearLayout root = tabContainer();

        LinearLayout scopeCard = cardBox(15, 13);
        scopeCard.addView(cardTitleIcon(R.drawable.ic_perm_vpn, CYAN, "COBERTURA DE RED (DUAL-STACK)"));
        spScope = new Spinner(this);
        spScope.setBackground(roundedBg(BG_DARK, BORDER_SUBTLE, 12));
        spScope.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ArrayAdapter<String> scopeAdapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, new String[] {
                        "Wi-Fi + Datos (Dual-Stack)",
                        "Solo Wi-Fi (IPv4/UDP + IPv6)",
                        "Datos 4G/5G (DoH + DoT TLS 853)"
                }) {
            @Override public View getView(int pos, View cv, ViewGroup p) {
                TextView v = (TextView) super.getView(pos, cv, p);
                v.setTextColor(TEXT_PRIMARY);
                v.setTextSize(12);
                v.setPadding(dp(10), dp(9), dp(10), dp(9));
                return v;
            }
            @Override public View getDropDownView(int pos, View cv, ViewGroup p) {
                TextView v = (TextView) super.getDropDownView(pos, cv, p);
                v.setBackgroundColor(BG_SURFACE);
                v.setTextColor(TEXT_PRIMARY);
                v.setTextSize(12);
                v.setPadding(dp(14), dp(10), dp(14), dp(10));
                return v;
            }
        };
        spScope.setAdapter(scopeAdapter);
        scopeCard.addView(spScope);
        TextView scopeNote = new TextView(this);
        scopeNote.setText("Filtrado simultáneo en Wi-Fi y 4G/5G. Reconexión en caliente sin perder la llave VPN.");
        scopeNote.setTextSize(11);
        scopeNote.setTextColor(TEXT_MUTED);
        scopeNote.setPadding(0, dp(7), 0, 0);
        scopeCard.addView(scopeNote);
        root.addView(scopeCard);

        LinearLayout dnsCard = cardBox(15, 13);
        dnsCard.addView(cardTitleIcon(R.drawable.ic_row_dns, CYAN, "SERVIDOR DNS (WIFI Y DATOS 4G/5G)"));

        LinearLayout spBox = new LinearLayout(this);
        spBox.setOrientation(LinearLayout.HORIZONTAL);
        spBox.setGravity(Gravity.CENTER_VERTICAL);
        spBox.setBackground(roundedBg(BG_DARK, BORDER_SUBTLE, 12));
        spBox.setPadding(dp(10), dp(4), dp(12), dp(4));

        spProvider = new Spinner(this);
        spProvider.setBackground(null);
        spProvider.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        String[] items = new String[DnsProviders.ALL.length];
        for (int i = 0; i < DnsProviders.ALL.length; i++) {
            items[i] = DnsProviders.ALL[i].name + " (" + DnsProviders.ALL[i].primary + ")";
        }
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, items) {
            @Override public View getView(int pos, View cv, ViewGroup p) {
                TextView v = (TextView) super.getView(pos, cv, p);
                v.setTextColor(TEXT_PRIMARY);
                v.setTextSize(13);
                v.setSingleLine(true);
                v.setEllipsize(TextUtils.TruncateAt.END);
                v.setPadding(dp(4), dp(8), dp(4), dp(8));
                return v;
            }
            @Override public View getDropDownView(int pos, View cv, ViewGroup p) {
                TextView v = (TextView) super.getDropDownView(pos, cv, p);
                v.setBackgroundColor(BG_SURFACE);
                v.setTextColor(TEXT_PRIMARY);
                v.setTextSize(13);
                v.setPadding(dp(14), dp(12), dp(14), dp(12));
                return v;
            }
        };
        spProvider.setAdapter(ad);
        spBox.addView(spProvider);

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_chevron_down);
        chevron.setColorFilter(CYAN, PorterDuff.Mode.SRC_IN);
        chevron.setLayoutParams(new LinearLayout.LayoutParams(dp(16), dp(16)));
        spBox.addView(chevron);
        dnsCard.addView(spBox);

        tvDnsNote = new TextView(this);
        tvDnsNote.setTextSize(11);
        tvDnsNote.setTextColor(TEXT_MUTED);
        tvDnsNote.setPadding(0, dp(7), 0, 0);
        dnsCard.addView(tvDnsNote);
        root.addView(dnsCard);

        LinearLayout swCard = cardBox(15, 6);
        swCard.addView(switchRow(R.drawable.ic_power_shield, "Bloqueo total de anuncios", "Bloquea banners, video-ads, popups, SDKs y rastreadores", 0));
        swCard.addView(divider());
        swCard.addView(switchRow(R.drawable.ic_video_ads, "Bloquear anuncios de video", "Corta pre-roll IMA, Teads, SpotX y servidores de video-ads", 6));
        swCard.addView(divider());
        swCard.addView(switchRow(R.drawable.ic_honor_shield, "Cortar telemetría HONOR / MagicOS", "Bloquea métricas OEM en HONOR, Huawei, Xiaomi y Oppo", 7));
        swCard.addView(divider());
        swCard.addView(switchRow(R.drawable.ic_nav_shield, "Filtro profundo HTTPS (SNI)", "Corta anuncios que esquivan el DNS en juegos y apps", 1));
        swCard.addView(divider());
        swCard.addView(switchRow(R.drawable.ic_row_doh, "Excluir WhatsApp (VoIP)", "Evita fallos en llamadas; Facebook/Instagram SÍ filtrados", 2));
        swCard.addView(divider());
        swCard.addView(switchRow(R.drawable.ic_nav_activity, "Cortar QUIC (UDP 443 y 8443)", "Evita que Chrome/WebView/ads esquiven el filtro TCP", 3));
        swCard.addView(divider());
        swCard.addView(switchRow(R.drawable.ic_perm_vpn, "Cortar DoT / DoH evasivo", "Impide que los SDKs usen DNS privado 1.1.1.1 / 8.8.8.8", 4));
        swCard.addView(divider());
        swCard.addView(switchRow(R.drawable.ic_perm_notif, "Notificar anuncios bloqueados", "Muestra aviso en Android al cortar publicidad", 5));
        swCard.addView(divider());
        swCard.addView(switchRow(R.drawable.ic_perm_battery, "Modo ahorro de batería", "Libera WakeLock en reposo y espacia sondeos para durar más", 8));
        root.addView(swCard);

        LinearLayout listCard = cardBox(15, 13);
        listCard.addView(cardTitleIcon(R.drawable.ic_row_packets, EMERALD, "BASE DE DOMINIOS PUBLICITARIOS"));
        tvUpdateStatus = new TextView(this);
        tvUpdateStatus.setText("HaGeZi Pro + StevenBlack (+204.312 dominios)");
        tvUpdateStatus.setTextSize(12);
        tvUpdateStatus.setTextColor(TEXT_PRIMARY);
        tvUpdateStatus.setPadding(0, dp(2), 0, dp(10));
        listCard.addView(tvUpdateStatus);
        listCard.addView(pillIconButton(R.drawable.ic_btn_download, "Actualizar listas ahora",
                EMERALD, Color.parseColor("#041A11"), v -> downloadBlocklistNow()));
        root.addView(listCard);

        LinearLayout manualCard = cardBox(15, 13);
        manualCard.addView(cardTitleIcon(R.drawable.ic_save_check, CYAN, "REGLAS MANUALES"));
        manualCard.addView(fieldLabel("Dominios extra a bloquear (uno por línea)"));
        etBlock = editor("ej: mollyflow.com");
        manualCard.addView(etBlock);
        manualCard.addView(spaceV(10));
        manualCard.addView(fieldLabel("Excepciones (no bloquear)"));
        etAllow = editor("ej: ads.mijuego.com");
        manualCard.addView(etAllow);
        manualCard.addView(spaceV(12));
        manualCard.addView(pillIconButton(R.drawable.ic_save_check, "Guardar y aplicar reglas",
                CYAN, BG_DARK, v -> saveAndApply()));

        tvRules = new TextView(this);
        tvRules.setTextSize(11);
        tvRules.setTextColor(TEXT_MUTED);
        tvRules.setGravity(Gravity.CENTER);
        tvRules.setPadding(0, dp(8), 0, 0);
        manualCard.addView(tvRules);
        root.addView(manualCard);

        return root;
    }

    // --------------------------------------------------------- TAB 4: PERMISOS

    private LinearLayout buildPermissionsTab() {
        LinearLayout root = tabContainer();

        LinearLayout topCard = cardBox(15, 13);
        topCard.addView(cardTitleIcon(R.drawable.ic_nav_perms, EMERALD, "PERMISOS DEL SISTEMA ANDROID"));
        tvPermsSummary = new TextView(this);
        tvPermsSummary.setText("Comprobando estado...");
        tvPermsSummary.setTextSize(12);
        tvPermsSummary.setTextColor(TEXT_MUTED);
        tvPermsSummary.setPadding(0, dp(2), 0, dp(10));
        topCard.addView(tvPermsSummary);

        btnGrantPermsBox = new LinearLayout(this);
        btnGrantPermsBox.setOrientation(LinearLayout.HORIZONTAL);
        btnGrantPermsBox.setGravity(Gravity.CENTER);
        btnGrantPermsBox.setBackground(roundedBg(EMERALD, EMERALD, 12));
        btnGrantPermsBox.setPadding(dp(14), dp(11), dp(14), dp(11));

        ivGrantPerms = new ImageView(this);
        ivGrantPerms.setImageResource(R.drawable.ic_check_small);
        ivGrantPerms.setColorFilter(Color.parseColor("#041A11"), PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams gip = new LinearLayout.LayoutParams(dp(16), dp(16));
        gip.setMargins(0, 0, dp(7), 0);
        ivGrantPerms.setLayoutParams(gip);
        btnGrantPermsBox.addView(ivGrantPerms);

        btnGrantPerms = new TextView(this);
        btnGrantPerms.setText("Conceder permisos pendientes");
        btnGrantPerms.setTextSize(13);
        btnGrantPerms.setTypeface(null, Typeface.BOLD);
        btnGrantPerms.setTextColor(Color.parseColor("#041A11"));
        btnGrantPerms.setIncludeFontPadding(false);
        btnGrantPermsBox.addView(btnGrantPerms);
        btnGrantPermsBox.setOnClickListener(v -> grantNextMissingPermission());
        topCard.addView(btnGrantPermsBox);

        topCard.addView(spaceV(8));
        topCard.addView(pillIconButton(R.drawable.ic_perm_notif, "Enviar notificación de prueba",
                BG_SURFACE_2, TEXT_PRIMARY, v -> sendTestNotification()));
        root.addView(topCard);

        LinearLayout listCard = cardBox(15, 12);
        listCard.addView(cardTitleIcon(R.drawable.ic_perm_vpn, CYAN, "ESTADO DETALLADO"));
        boxPerms = new LinearLayout(this);
        boxPerms.setOrientation(LinearLayout.VERTICAL);
        listCard.addView(boxPerms);
        root.addView(listCard);

        // HONOR / MagicOS Interactive Anti-Kill Checklist Card (v7.0)
        LinearLayout honorCard = cardBox(15, 13);
        honorCard.addView(cardTitleIcon(R.drawable.ic_honor_shield, AMBER, "CHECKLIST HONOR / MAGICOS ANTI-DESCONEXIÓN"));
        String[] honorSteps = {
                "1. Batería > Inicio de aplicaciones: Gestionar manualmente (activa las 3 opciones)",
                "2. Red móvil > VPN: Activa 'VPN siempre activa'",
                "3. Ajustes > Más conexiones > DNS privado: Déjalo en Desactivado"
        };
        for (int idx = 0; idx < honorSteps.length; idx++) {
            final String prefKey = "honor_step_" + (idx + 1);
            final boolean checked = prefs.getBoolean(prefKey, false);
            LinearLayout stepRow = new LinearLayout(this);
            stepRow.setOrientation(LinearLayout.HORIZONTAL);
            stepRow.setGravity(Gravity.CENTER_VERTICAL);
            stepRow.setBackground(roundedBg(
                    checked ? Color.parseColor("#0D291E") : BG_DARK,
                    checked ? Color.parseColor("#1D6B4B") : BORDER_SUBTLE, 11));
            stepRow.setPadding(dp(10), dp(9), dp(10), dp(9));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.setMargins(0, 0, 0, dp(7));
            stepRow.setLayoutParams(slp);

            ImageView stIc = new ImageView(this);
            stIc.setImageResource(checked ? R.drawable.ic_check_small : R.drawable.ic_perm_battery);
            stIc.setColorFilter(checked ? EMERALD : AMBER, PorterDuff.Mode.SRC_IN);
            LinearLayout.LayoutParams silp = new LinearLayout.LayoutParams(dp(15), dp(15));
            silp.setMargins(0, 0, dp(8), 0);
            stIc.setLayoutParams(silp);
            stepRow.addView(stIc);

            TextView stTx = new TextView(this);
            stTx.setText(honorSteps[idx]);
            stTx.setTextSize(11.5f);
            stTx.setTextColor(checked ? EMERALD : TEXT_PRIMARY);
            stTx.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            stepRow.addView(stTx);

            stepRow.setOnClickListener(v -> {
                boolean next = !prefs.getBoolean(prefKey, false);
                prefs.edit().putBoolean(prefKey, next).apply();
                stIc.setImageResource(next ? R.drawable.ic_check_small : R.drawable.ic_perm_battery);
                stIc.setColorFilter(next ? EMERALD : AMBER, PorterDuff.Mode.SRC_IN);
                stTx.setTextColor(next ? EMERALD : TEXT_PRIMARY);
                stepRow.setBackground(roundedBg(
                        next ? Color.parseColor("#0D291E") : BG_DARK,
                        next ? Color.parseColor("#1D6B4B") : BORDER_SUBTLE, 11));
            });
            honorCard.addView(stepRow);
        }
        honorCard.addView(pillIconButton(R.drawable.ic_perm_battery, "Abrir ajustes de batería / app",
                AMBER, BG_DARK, v -> openBatteryOptimizationList()));
        root.addView(honorCard);

        LinearLayout cacheCard = cardBox(15, 13);
        cacheCard.addView(cardTitleIcon(R.drawable.ic_settings_gear, CYAN, "LIMPIAR CACHÉ DE ANUNCIOS EN JUEGOS"));
        TextView info = new TextView(this);
        info.setText("Si un juego o app ya había descargado publicidad antes de activar el filtro, fuérzale el cierre y borra su caché.");
        info.setTextSize(12);
        info.setTextColor(TEXT_MUTED);
        info.setPadding(0, dp(2), 0, dp(10));
        cacheCard.addView(info);

        cacheCard.addView(pillIconButton(R.drawable.ic_settings_gear, "Abrir aplicaciones (forzar cierre / caché)",
                CYAN, BG_DARK, v -> {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_SETTINGS));
            } catch (Exception e) { toast("No se pudo abrir"); }
        }));
        cacheCard.addView(spaceV(8));
        cacheCard.addView(pillIconButton(R.drawable.ic_row_dns, "Abrir Google Play Services",
                BG_SURFACE_2, TEXT_PRIMARY, v -> openPackage("com.google.android.gms")));
        cacheCard.addView(spaceV(8));
        cacheCard.addView(pillIconButton(R.drawable.ic_power_shield, "Ajustes avanzados de esta app",
                BG_SURFACE_2, TEXT_PRIMARY, v -> openPackage(getPackageName())));
        cacheCard.addView(spaceV(8));
        cacheCard.addView(pillIconButton(R.drawable.ic_bug_report, "Registro de errores (diagnóstico)",
                Color.parseColor("#26121C"), ROSE, v -> showDiagnostic()));
        root.addView(cacheCard);

        return root;
    }

    // --------------------------------------------------------- BOTTOM NAV

    private LinearLayout buildBottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setWeightSum(4);
        nav.setBackgroundColor(BG_BAR);
        nav.setPadding(dp(8), dp(6), dp(8), dp(8));

        int[] iconRes = {
                R.drawable.ic_nav_shield,
                R.drawable.ic_nav_activity,
                R.drawable.ic_nav_filters,
                R.drawable.ic_nav_perms
        };
        String[] labels = { "Protección", "Actividad", "Filtros", "Permisos" };

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(4), dp(4), dp(4), dp(6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            item.setLayoutParams(lp);

            View bar = new View(this);
            bar.setBackground(roundedBg(CYAN, CYAN, 999));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(26), dp(3));
            blp.gravity = Gravity.CENTER_HORIZONTAL;
            blp.setMargins(0, 0, 0, dp(4));
            bar.setLayoutParams(blp);
            item.addView(bar);

            ImageView ic = new ImageView(this);
            ic.setImageResource(iconRes[i]);
            ic.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(21), dp(21));
            ilp.gravity = Gravity.CENTER_HORIZONTAL;
            ic.setLayoutParams(ilp);
            item.addView(ic);

            TextView lb = new TextView(this);
            lb.setText(labels[i]);
            lb.setTextSize(11);
            lb.setTypeface(null, Typeface.BOLD);
            lb.setGravity(Gravity.CENTER);
            lb.setIncludeFontPadding(false);
            LinearLayout.LayoutParams lblp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lblp.gravity = Gravity.CENTER_HORIZONTAL;
            lblp.setMargins(0, dp(4), 0, 0);
            lb.setLayoutParams(lblp);
            item.addView(lb);

            item.setOnClickListener(v -> selectTab(idx));
            navItems[i] = item;
            navBars[i] = bar;
            navIcons[i] = ic;
            navLabels[i] = lb;
            nav.addView(item);
        }
        return nav;
    }

    private void selectTab(int index) {
        activeTab = index;
        for (int i = 0; i < 4; i++) {
            boolean sel = (i == index);
            tabViews[i].setVisibility(sel ? View.VISIBLE : View.GONE);
            navItems[i].setBackground(sel
                    ? roundedBg(Color.parseColor("#12233C"), Color.parseColor("#1D4E6E"), 12)
                    : null);
            navBars[i].setVisibility(sel ? View.VISIBLE : View.INVISIBLE);
            int tint = sel ? CYAN : TEXT_MUTED;
            navIcons[i].setColorFilter(tint, PorterDuff.Mode.SRC_IN);
            navLabels[i].setTextColor(tint);
        }
    }

    // --------------------------------------------------------- UI HELPERS

    private ScrollView wrapScroll(LinearLayout child) {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG_DARK);
        sv.setFillViewport(true);
        sv.addView(child);
        return sv;
    }

    private LinearLayout tabContainer() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(12), dp(8), dp(12), dp(18));
        return l;
    }

    private LinearLayout cardBox(int padH, int padV) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(roundedBg(BG_SURFACE, BORDER_SUBTLE, 16));
        c.setPadding(dp(padH), dp(padV), dp(padH), dp(padV));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(10), 0, 0);
        c.setLayoutParams(lp);
        return c;
    }

    private LinearLayout cardTitleIcon(int iconRes, int iconTint, String text) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, dp(6));

        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setColorFilter(iconTint, PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(13), dp(13));
        ilp.setMargins(0, 0, dp(6), 0);
        ic.setLayoutParams(ilp);
        row.addView(ic);

        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(10);
        t.setTypeface(null, Typeface.BOLD);
        t.setLetterSpacing(0.08f);
        t.setTextColor(CYAN);
        t.setIncludeFontPadding(false);
        row.addView(t);
        return row;
    }

    private TextView fieldLabel(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(11);
        t.setTextColor(TEXT_MUTED);
        t.setPadding(0, 0, 0, dp(5));
        return t;
    }

    private TextView miniTag(LinearLayout parent, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(10);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(TEXT_MUTED);
        t.setGravity(Gravity.CENTER);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(t);
        return t;
    }

    private TextView metricCard(LinearLayout parent, int iconRes, String val, String label, int color, boolean gapRight, View.OnClickListener onClick) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setBackground(roundedBg(BG_SURFACE, BORDER_SUBTLE, 14));
        c.setPadding(dp(8), dp(9), dp(8), dp(9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (gapRight) lp.setMargins(0, 0, dp(8), 0);
        c.setLayoutParams(lp);
        if (onClick != null) c.setOnClickListener(onClick);

        LinearLayout iconWrap = new LinearLayout(this);
        iconWrap.setGravity(Gravity.CENTER);
        int softBg = Color.argb(34, Color.red(color), Color.green(color), Color.blue(color));
        int softBd = Color.argb(90, Color.red(color), Color.green(color), Color.blue(color));
        iconWrap.setBackground(roundedBg(softBg, softBd, 9));
        LinearLayout.LayoutParams iwp = new LinearLayout.LayoutParams(dp(28), dp(28));
        iwp.setMargins(0, 0, 0, dp(5));
        iconWrap.setLayoutParams(iwp);

        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        ic.setLayoutParams(new LinearLayout.LayoutParams(dp(16), dp(16)));
        iconWrap.addView(ic);
        c.addView(iconWrap);

        TextView v = new TextView(this);
        v.setText(val);
        v.setTextSize(19);
        v.setTypeface(null, Typeface.BOLD);
        v.setTextColor(TEXT_PRIMARY);
        v.setGravity(Gravity.CENTER);
        c.addView(v);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(11);
        l.setTextColor(TEXT_MUTED);
        l.setGravity(Gravity.CENTER);
        l.setIncludeFontPadding(false);
        l.setPadding(0, dp(2), 0, 0);
        c.addView(l);

        parent.addView(c);
        return v;
    }

    private TextView kvRowIcon(LinearLayout parent, int iconRes, int iconTint, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        LinearLayout iw = new LinearLayout(this);
        iw.setGravity(Gravity.CENTER);
        int softBg = Color.argb(28, Color.red(iconTint), Color.green(iconTint), Color.blue(iconTint));
        int softBd = Color.argb(72, Color.red(iconTint), Color.green(iconTint), Color.blue(iconTint));
        iw.setBackground(roundedBg(softBg, softBd, 8));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(26), dp(26));
        ilp.setMargins(0, 0, dp(9), 0);
        iw.setLayoutParams(ilp);

        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setColorFilter(iconTint, PorterDuff.Mode.SRC_IN);
        ic.setLayoutParams(new LinearLayout.LayoutParams(dp(15), dp(15)));
        iw.addView(ic);
        row.addView(iw);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(12);
        l.setTextColor(TEXT_MUTED);
        l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(l);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(12);
        v.setTypeface(null, Typeface.BOLD);
        v.setTextColor(TEXT_PRIMARY);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setGravity(Gravity.END);
        row.addView(v);

        parent.addView(row);
        return v;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor("#18243E"));
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return v;
    }

    private View spaceV(int heightDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return v;
    }

    private TextView pillButton(String text, int bgColor, int textColor, View.OnClickListener click) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(13);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(textColor);
        b.setGravity(Gravity.CENTER);
        b.setBackground(roundedBg(bgColor, bgColor, 12));
        b.setPadding(dp(14), dp(11), dp(14), dp(11));
        b.setOnClickListener(click);
        return b;
    }

    private LinearLayout pillIconButton(int iconRes, String text, int bgColor, int textColor, View.OnClickListener click) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(roundedBg(bgColor, BORDER_SUBTLE, 12));
        box.setPadding(dp(12), dp(11), dp(12), dp(11));

        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setColorFilter(textColor, PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(16), dp(16));
        ilp.setMargins(0, 0, dp(7), 0);
        ic.setLayoutParams(ilp);
        box.addView(ic);

        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(12);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(textColor);
        b.setSingleLine(true);
        b.setIncludeFontPadding(false);
        box.addView(b);

        box.setOnClickListener(click);
        return box;
    }

    private LinearLayout switchRow(int iconRes, String title, String desc, int which) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));

        LinearLayout iconWrap = new LinearLayout(this);
        iconWrap.setGravity(Gravity.CENTER);
        iconWrap.setBackground(roundedBg(Color.parseColor("#0D192E"), BORDER_SUBTLE, 9));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(dp(30), dp(30));
        wlp.setMargins(0, 0, dp(10), 0);
        iconWrap.setLayoutParams(wlp);

        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setColorFilter(CYAN, PorterDuff.Mode.SRC_IN);
        ic.setLayoutParams(new LinearLayout.LayoutParams(dp(16), dp(16)));
        iconWrap.addView(ic);
        row.addView(iconWrap);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        left.setPadding(0, 0, dp(10), 0);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(13);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(TEXT_PRIMARY);
        left.addView(t);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextSize(11);
        d.setTextColor(TEXT_MUTED);
        d.setPadding(0, dp(2), 0, 0);
        left.addView(d);

        row.addView(left);

        Switch s = new Switch(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int[][] states = { { android.R.attr.state_checked }, {} };
            s.setThumbTintList(new ColorStateList(states, new int[] { EMERALD, Color.parseColor("#879BC0") }));
            s.setTrackTintList(new ColorStateList(states, new int[] { Color.parseColor("#0D4A36"), Color.parseColor("#1D2B48") }));
        }
        row.addView(s);

        if (which == 0) swBlockAll = s;
        else if (which == 1) swSni = s;
        else if (which == 2) swMeta = s;
        else if (which == 3) swQuic = s;
        else if (which == 4) swDot = s;
        else if (which == 5) swNotify = s;
        else if (which == 6) swVideoAds = s;
        else if (which == 7) swHonorTelemetry = s;
        else swBatterySaver = s;

        final int w = which;
        s.setOnCheckedChangeListener((b, v) -> {
            if (loadingPrefs) return;
            SharedPreferences.Editor e = prefs.edit();
            if (w == 0) e.putBoolean(Blocklist.KEY_BLOCK_ALL, v);
            else if (w == 1) e.putBoolean(Blocklist.KEY_SNI_MODE, v);
            else if (w == 2) e.putBoolean(Blocklist.KEY_META_BLOCK, v);
            else if (w == 3) e.putBoolean(Blocklist.KEY_BLOCK_QUIC, v);
            else if (w == 4) e.putBoolean(Blocklist.KEY_BLOCK_DOT, v);
            else if (w == 5) {
                e.putBoolean(Blocklist.KEY_NOTIFY_BLOCKS, v);
                if (v && !areNotificationsReallyEnabled()) activateNotificationsFromAndroid();
            } else if (w == 6) e.putBoolean(Blocklist.KEY_VIDEO_BLOCK, v);
            else if (w == 7) e.putBoolean(Blocklist.KEY_HONOR_TELEMETRY, v);
            else e.putBoolean(Blocklist.KEY_BATTERY_SAVER, v);
            e.apply();
            if (w == 8) {
                styleAntiDisconnectButton();
                toast(v ? "Ahorro de batería activado" : "Ahorro de batería desactivado");
            }
            if (AdBlockVpnService.SERVICE_RUNNING.get()) {
                if (w == 1 || w == 2) reconnectVpn();
                else reloadRules();
            }
        });
        return row;
    }

    private EditText editor(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(12);
        e.setMinLines(2);
        e.setBackground(roundedBg(BG_DARK, BORDER_SUBTLE, 12));
        e.setTextColor(TEXT_PRIMARY);
        e.setHintTextColor(Color.parseColor("#52668A"));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        e.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return e;
    }

    private GradientDrawable roundedBg(int fill, int stroke, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radiusDp));
        if (stroke != fill) gd.setStroke(dp(1), stroke);
        return gd;
    }

    private void styleFilterChips() {
        for (int i = 0; i < 3; i++) {
            boolean sel = (i == activityFilter);
            filterPills[i].setBackground(roundedBg(
                    sel ? Color.parseColor("#132642") : BG_DARK,
                    sel ? CYAN : BORDER_SUBTLE, 999));
            filterPills[i].setTextColor(sel ? CYAN : TEXT_MUTED);
        }
    }

    private void styleScopeQuickButtons(int scope) {
        for (int i = 0; i < 3; i++) {
            if (scopeButtons[i] == null) continue;
            boolean sel = (i == scope);
            scopeButtons[i].setBackground(roundedBg(
                    sel ? Color.parseColor("#0D2F3B") : BG_DARK,
                    sel ? CYAN : BORDER_SUBTLE, 10));
            scopeButtons[i].setTextColor(sel ? CYAN : TEXT_MUTED);
        }
    }

    private void styleAntiDisconnectButton() {
        if (btnAntiDisconnect == null || tvAntiDisconnect == null) return;
        boolean on = prefs.getBoolean(Blocklist.KEY_ANTI_DISCONNECT, true);
        boolean saver = prefs.getBoolean(Blocklist.KEY_BATTERY_SAVER, true);
        btnAntiDisconnect.setBackground(roundedBg(
                on ? Color.parseColor("#0D291E") : BG_SURFACE_2,
                on ? Color.parseColor("#1D6B4B") : BORDER_SUBTLE, 12));
        if (on && saver) {
            tvAntiDisconnect.setText("Anti-desconexión · Ahorro");
        } else {
            tvAntiDisconnect.setText(on ? "Anti-desconexión 24/7: ON" : "Anti-desconexión: OFF");
        }
        tvAntiDisconnect.setTextColor(on ? EMERALD : TEXT_MUTED);
    }

    private void toggleAntiDisconnect() {
        boolean next = !prefs.getBoolean(Blocklist.KEY_ANTI_DISCONNECT, true);
        boolean saver = prefs.getBoolean(Blocklist.KEY_BATTERY_SAVER, true);
        prefs.edit().putBoolean(Blocklist.KEY_ANTI_DISCONNECT, next).apply();
        styleAntiDisconnectButton();
        if (AdBlockVpnService.SERVICE_RUNNING.get()) reloadRules();
        toast(next
                ? (saver ? "Anti-desconexión activa (ahorro batería)" : "Anti-desconexión 24/7 activada (WakeLock)")
                : "Anti-desconexión desactivada");
    }

    private void applyNetworkScope(int pos, boolean userInitiated) {
        if (pos < 0 || pos > 2) pos = 0;
        int cur = prefs.getInt(Blocklist.KEY_NETWORK_SCOPE, 0);
        styleScopeQuickButtons(pos);
        if (spScope != null && spScope.getSelectedItemPosition() != pos) {
            boolean prevLoading = loadingPrefs;
            loadingPrefs = true;
            spScope.setSelection(pos);
            loadingPrefs = prevLoading;
        }
        if (pos != cur) {
            prefs.edit().putInt(Blocklist.KEY_NETWORK_SCOPE, pos).apply();
            if (AdBlockVpnService.SERVICE_RUNNING.get()) reconnectVpn();
            if (userInitiated) {
                String[] names = { "Wi-Fi + Datos", "Solo Wi-Fi", "Datos 4G/5G" };
                toast("Cobertura: " + names[pos]);
            }
        }
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    // -------------------------------------------------------------- LÓGICA

    private void downloadBlocklistNow() {
        toast("Descargando HaGeZi Pro + StevenBlack...");
        new Thread(() -> {
            int n = Blocklist.download(this);
            handler.post(() -> {
                if (n > 0) {
                    cachedDomainCount = Blocklist.count(this);
                    reloadRules();
                    refresh();
                    if (tvRules != null) tvRules.setText(Blocklist.stats(this));
                    if (tvUpdateStatus != null) {
                        tvUpdateStatus.setText("Actualizada: " + String.format("%,d", cachedDomainCount) + " dominios");
                    }
                    toast("Lista actualizada: " + String.format("%,d", n) + " dominios");
                } else {
                    toast("No se pudo descargar. Revisa tu internet.");
                }
            });
        }, "UpdateList").start();
    }

    private void loadPrefs() {
        loadingPrefs = true;
        swBlockAll.setChecked(prefs.getBoolean(Blocklist.KEY_BLOCK_ALL, true));
        swVideoAds.setChecked(prefs.getBoolean(Blocklist.KEY_VIDEO_BLOCK, true));
        swHonorTelemetry.setChecked(prefs.getBoolean(Blocklist.KEY_HONOR_TELEMETRY, true));
        swSni.setChecked(prefs.getBoolean(Blocklist.KEY_SNI_MODE, true));
        swMeta.setChecked(prefs.getBoolean(Blocklist.KEY_META_BLOCK, true));
        swQuic.setChecked(prefs.getBoolean(Blocklist.KEY_BLOCK_QUIC, true));
        swDot.setChecked(prefs.getBoolean(Blocklist.KEY_BLOCK_DOT, true));
        swNotify.setChecked(prefs.getBoolean(Blocklist.KEY_NOTIFY_BLOCKS, true));
        if (swBatterySaver != null) swBatterySaver.setChecked(prefs.getBoolean(Blocklist.KEY_BATTERY_SAVER, true));
        etBlock.setText(prefs.getString(Blocklist.KEY_CUSTOM_BLOCK, ""));
        etAllow.setText(prefs.getString(Blocklist.KEY_CUSTOM_ALLOW, ""));
        int prov = prefs.getInt(Blocklist.KEY_DNS_PROVIDER, DnsProviders.DEFAULT);
        if (prov < 0 || prov >= DnsProviders.ALL.length) prov = DnsProviders.DEFAULT;
        lastSyncedDnsPos = prov;
        spProvider.setSelection(prov, false);
        if (tvDnsNote != null) tvDnsNote.setText(DnsProviders.get(prov).note);

        int scope = prefs.getInt(Blocklist.KEY_NETWORK_SCOPE, 0);
        if (scope < 0 || scope > 2) scope = 0;
        spScope.setSelection(scope, false);
        styleScopeQuickButtons(scope);
        styleAntiDisconnectButton();

        spProvider.setOnTouchListener((v, event) -> {
            dnsSpinnerUserTouch = true;
            return false;
        });
        spProvider.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> par, View v, int pos, long id) {
                if (tvDnsNote != null) tvDnsNote.setText(DnsProviders.get(pos).note);
                // Ignora el disparo automático de Android al abrir la pestaña Filtros por primera vez.
                if (loadingPrefs || !dnsSpinnerUserTouch) return;
                dnsSpinnerUserTouch = false;
                int cur = prefs.getInt(Blocklist.KEY_DNS_PROVIDER, DnsProviders.DEFAULT);
                if (pos != cur) {
                    lastSyncedDnsPos = pos;
                    prefs.edit().putInt(Blocklist.KEY_DNS_PROVIDER, pos).apply();
                    if (AdBlockVpnService.SERVICE_RUNNING.get()) reconnectVpn();
                    toast("DNS: " + DnsProviders.get(pos).name);
                }
            }
            @Override public void onNothingSelected(AdapterView<?> par) {}
        });

        spScope.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> par, View v, int pos, long id) {
                if (loadingPrefs) return;
                applyNetworkScope(pos, true);
            }
            @Override public void onNothingSelected(AdapterView<?> par) {}
        });

        // Liberar loadingPrefs tras el ciclo inicial del Spinner
        handler.post(() -> loadingPrefs = false);
        tvRules.setText(Blocklist.stats(this));
    }

    private GradientDrawable makeRadarSweepDrawable(int primaryColor, int secondaryColor) {
        int c1 = Color.argb(120, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor));
        int c2 = Color.argb(46, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor));
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setGradientType(GradientDrawable.SWEEP_GRADIENT);
        gd.setColors(new int[]{Color.TRANSPARENT, Color.TRANSPARENT, c2, c1, Color.TRANSPARENT});
        return gd;
    }

    private GradientDrawable makeCoreHaloDrawable(int color) {
        int inner = Color.argb(96, Color.red(color), Color.green(color), Color.blue(color));
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        gd.setGradientRadius(dp(93));
        gd.setColors(new int[]{inner, Color.TRANSPARENT});
        return gd;
    }

    private void triggerReactorBurst(int burstColor) {
        if (btnPower != null) {
            btnPower.animate().cancel();
            btnPower.animate().scaleX(0.90f).scaleY(0.90f).setDuration(90)
                    .withEndAction(() -> btnPower.animate().scaleX(1f).scaleY(1f)
                            .setDuration(420).setInterpolator(new OvershootInterpolator(2.1f)).start())
                    .start();
        }
        if (powerInnerPlate != null) {
            powerInnerPlate.animate().cancel();
            powerInnerPlate.animate().scaleX(0.86f).scaleY(0.86f).setDuration(90)
                    .withEndAction(() -> powerInnerPlate.animate().scaleX(1f).scaleY(1f)
                            .setDuration(450).setInterpolator(new OvershootInterpolator(2.4f)).start())
                    .start();
        }
        if (ivKey != null) {
            ivKey.animate().cancel();
            ivKey.setRotation(-18f);
            ivKey.animate().rotation(0f).setDuration(460)
                    .setInterpolator(new OvershootInterpolator(2.0f)).start();
        }
        if (vShockwave1 != null) {
            vShockwave1.animate().cancel();
            vShockwave1.setBackground(roundedBg(Color.TRANSPARENT, burstColor, 999));
            vShockwave1.setScaleX(0.72f);
            vShockwave1.setScaleY(0.72f);
            vShockwave1.setAlpha(0.95f);
            vShockwave1.animate().scaleX(1.30f).scaleY(1.30f).alpha(0f).setDuration(680).start();
        }
        if (vShockwave2 != null) {
            vShockwave2.animate().cancel();
            int secondary = burstColor == ROSE ? ROSE : CYAN;
            vShockwave2.setBackground(roundedBg(Color.TRANSPARENT, secondary, 999));
            vShockwave2.setScaleX(0.72f);
            vShockwave2.setScaleY(0.72f);
            vShockwave2.setAlpha(0.82f);
            vShockwave2.animate().scaleX(1.38f).scaleY(1.38f).alpha(0f)
                    .setStartDelay(110).setDuration(780).start();
        }
    }

    private void setReactorEffects(boolean pulse, long orbitDurationMs, int accentColor, int innerColor, boolean ecoMode) {
        boolean isActiveTone = accentColor == EMERALD;
        if (vPulseRing != null) {
            vPulseRing.setBackground(roundedBg(Color.TRANSPARENT, accentColor, 999));
            if (pulse) {
                long pulseDur = ecoMode ? 2400L : 1050L;
                float minA = ecoMode ? 0.30f : 0.20f;
                float maxA = ecoMode ? 0.68f : 0.92f;
                if (pulseAnim == null) {
                    pulseAnim = ObjectAnimator.ofFloat(vPulseRing, "alpha", minA, maxA);
                    pulseAnim.setRepeatMode(ValueAnimator.REVERSE);
                    pulseAnim.setRepeatCount(ValueAnimator.INFINITE);
                } else {
                    pulseAnim.setFloatValues(minA, maxA);
                }
                if (pulseAnim.getDuration() != pulseDur) pulseAnim.setDuration(pulseDur);
                if (!pulseAnim.isRunning()) pulseAnim.start();
            } else {
                if (pulseAnim != null && pulseAnim.isRunning()) pulseAnim.cancel();
                vPulseRing.setAlpha(isActiveTone ? 0.50f : 0.26f);
            }
        }
        if (vCoreHalo != null) {
            vCoreHalo.setBackground(makeCoreHaloDrawable(accentColor));
            if (pulse) {
                long haloDur = ecoMode ? 2200L : 1100L;
                float minH = ecoMode ? 0.28f : 0.38f;
                float maxH = ecoMode ? 0.56f : 0.88f;
                if (corePulseAnim == null) {
                    corePulseAnim = ObjectAnimator.ofFloat(vCoreHalo, "alpha", minH, maxH);
                    corePulseAnim.setRepeatMode(ValueAnimator.REVERSE);
                    corePulseAnim.setRepeatCount(ValueAnimator.INFINITE);
                } else {
                    corePulseAnim.setFloatValues(minH, maxH);
                }
                if (corePulseAnim.getDuration() != haloDur) corePulseAnim.setDuration(haloDur);
                if (!corePulseAnim.isRunning()) corePulseAnim.start();
            } else {
                if (corePulseAnim != null && corePulseAnim.isRunning()) corePulseAnim.cancel();
                vCoreHalo.setAlpha(0f);
            }
        }
        if (vRadarSweep != null) {
            if (orbitDurationMs > 0) {
                vRadarSweep.setBackground(makeRadarSweepDrawable(accentColor, innerColor));
                vRadarSweep.setAlpha(ecoMode ? 0.38f : 0.72f);
                long radarDur = ecoMode ? 9500L : 3400L;
                if (radarAnim == null) {
                    radarAnim = ObjectAnimator.ofFloat(vRadarSweep, "rotation", 0f, 360f);
                    radarAnim.setInterpolator(new LinearInterpolator());
                    radarAnim.setRepeatCount(ValueAnimator.INFINITE);
                }
                if (radarAnim.getDuration() != radarDur) radarAnim.setDuration(radarDur);
                if (!radarAnim.isRunning()) radarAnim.start();
            } else {
                if (radarAnim != null && radarAnim.isRunning()) radarAnim.cancel();
                vRadarSweep.setAlpha(0f);
            }
        }
        if (ivOrbitalRing != null) {
            if (isActiveTone) ivOrbitalRing.clearColorFilter();
            else ivOrbitalRing.setColorFilter(accentColor, PorterDuff.Mode.SRC_IN);
            if (orbitDurationMs > 0) {
                ivOrbitalRing.setAlpha(ecoMode ? 0.88f : 0.96f);
                if (orbitAnim == null) {
                    orbitAnim = ObjectAnimator.ofFloat(ivOrbitalRing, "rotation", 0f, 360f);
                    orbitAnim.setInterpolator(new LinearInterpolator());
                    orbitAnim.setRepeatCount(ValueAnimator.INFINITE);
                }
                if (orbitAnim.getDuration() != orbitDurationMs) {
                    orbitAnim.setDuration(orbitDurationMs);
                }
                if (!orbitAnim.isRunning()) orbitAnim.start();
            } else {
                if (orbitAnim != null && orbitAnim.isRunning()) orbitAnim.cancel();
                ivOrbitalRing.setAlpha(isActiveTone ? 0.86f : 0.35f);
            }
        }
        if (ivInnerOrbit != null) {
            if (isActiveTone) ivInnerOrbit.clearColorFilter();
            else ivInnerOrbit.setColorFilter(innerColor, PorterDuff.Mode.SRC_IN);
            if (orbitDurationMs > 0) {
                ivInnerOrbit.setAlpha(ecoMode ? 0.74f : 0.84f);
                long ccwDur = Math.max(2400L, (long) (orbitDurationMs * 1.38f));
                if (innerOrbitAnim == null) {
                    innerOrbitAnim = ObjectAnimator.ofFloat(ivInnerOrbit, "rotation", 360f, 0f);
                    innerOrbitAnim.setInterpolator(new LinearInterpolator());
                    innerOrbitAnim.setRepeatCount(ValueAnimator.INFINITE);
                }
                if (innerOrbitAnim.getDuration() != ccwDur) {
                    innerOrbitAnim.setDuration(ccwDur);
                }
                if (!innerOrbitAnim.isRunning()) innerOrbitAnim.start();
            } else {
                if (innerOrbitAnim != null && innerOrbitAnim.isRunning()) innerOrbitAnim.cancel();
                ivInnerOrbit.setAlpha(isActiveTone ? 0.72f : 0.25f);
            }
        }
        if (ivMicroRing != null) {
            if (isActiveTone) ivMicroRing.clearColorFilter();
            else ivMicroRing.setColorFilter(accentColor, PorterDuff.Mode.SRC_IN);
            if (orbitDurationMs > 0) {
                ivMicroRing.setAlpha(ecoMode ? 0.64f : 0.76f);
                long fastDur = Math.max(1800L, (long) (orbitDurationMs * 0.68f));
                if (microOrbitAnim == null) {
                    microOrbitAnim = ObjectAnimator.ofFloat(ivMicroRing, "rotation", 0f, 360f);
                    microOrbitAnim.setInterpolator(new LinearInterpolator());
                    microOrbitAnim.setRepeatCount(ValueAnimator.INFINITE);
                }
                if (microOrbitAnim.getDuration() != fastDur) {
                    microOrbitAnim.setDuration(fastDur);
                }
                if (!microOrbitAnim.isRunning()) microOrbitAnim.start();
            } else {
                if (microOrbitAnim != null && microOrbitAnim.isRunning()) microOrbitAnim.cancel();
                ivMicroRing.setAlpha(isActiveTone ? 0.62f : 0.22f);
            }
        }
        if (ivHarmonicRing != null) {
            if (isActiveTone) ivHarmonicRing.clearColorFilter();
            else ivHarmonicRing.setColorFilter(innerColor, PorterDuff.Mode.SRC_IN);
            if (orbitDurationMs > 0) {
                ivHarmonicRing.setAlpha(ecoMode ? 0.58f : 0.72f);
                long harmDur = Math.max(2600L, (long) (orbitDurationMs * 1.62f));
                if (harmonicOrbitAnim == null) {
                    harmonicOrbitAnim = ObjectAnimator.ofFloat(ivHarmonicRing, "rotation", 360f, 0f);
                    harmonicOrbitAnim.setInterpolator(new LinearInterpolator());
                    harmonicOrbitAnim.setRepeatCount(ValueAnimator.INFINITE);
                }
                if (harmonicOrbitAnim.getDuration() != harmDur) {
                    harmonicOrbitAnim.setDuration(harmDur);
                }
                if (!harmonicOrbitAnim.isRunning()) harmonicOrbitAnim.start();
            } else {
                if (harmonicOrbitAnim != null && harmonicOrbitAnim.isRunning()) harmonicOrbitAnim.cancel();
                ivHarmonicRing.setAlpha(isActiveTone ? 0.56f : 0.20f);
            }
        }
    }

    private String shortDnsName(String raw) {
        if (raw == null) return "Control D";
        int idx = raw.indexOf(" (");
        return idx > 0 ? raw.substring(0, idx) : raw;
    }

    private String formatUptime() {
        long start = AdBlockVpnService.STARTED_AT_MS;
        if (start <= 0L) return "00:00:00";
        long sec = Math.max(0L, (System.currentTimeMillis() - start) / 1000L);
        long h = sec / 3600L;
        long m = (sec % 3600L) / 60L;
        long s = sec % 60L;
        return String.format("%02d:%02d:%02d", h, m, s);
    }

    private void refresh() {
        boolean enabled = prefs.getBoolean(Blocklist.KEY_ENABLED, false);
        boolean real = AdBlockVpnService.SERVICE_RUNNING.get();

        if (!enabled) {
            tvState.setText("Protección desactivada");
            tvState.setTextColor(ROSE);
            tvSubState.setText("Pulsa el reactor para proteger WiFi y Datos 4G/5G");
            btnPower.setBackgroundResource(R.drawable.bg_gamer_off);
            powerOuterBezel.setBackground(roundedBg(Color.parseColor("#181122"), Color.parseColor("#54243B"), 999));
            powerInnerPlate.setBackground(roundedBg(Color.parseColor("#2A1524"), Color.parseColor("#6E2842"), 999));
            ivKey.setColorFilter(ROSE, PorterDuff.Mode.SRC_IN);
            tvKeyLabel.setText("ACTIVAR");
            tvKeyLabel.setTextColor(TEXT_PRIMARY);
            tvKeyLabel.setBackground(roundedBg(Color.parseColor("#241222"), Color.parseColor("#61253B"), 999));
            setReactorEffects(false, 0, ROSE, Color.parseColor("#7A2B45"), false);
            ivTopKey.setColorFilter(ROSE, PorterDuff.Mode.SRC_IN);
            tvTopKey.setText("SIN LLAVE");
            tvTopKey.setTextColor(ROSE);
            topKeyBox.setBackground(roundedBg(Color.parseColor("#24111B"), Color.parseColor("#5C2032"), 999));
            if (tvTopUptime != null) {
                tvTopUptime.setText("TUN0 DETENIDO · v7.8");
                tvTopUptime.setTextColor(ROSE);
            }
        } else if (!real) {
            if (enabledAt == 0) enabledAt = System.currentTimeMillis() - 7000;
            boolean timedOut = System.currentTimeMillis() - enabledAt > 6000;
            boolean saver = prefs.getBoolean(Blocklist.KEY_BATTERY_SAVER, true);
            tvState.setText(timedOut ? "VPN detenida · Toca para reconectar" : "Activando llave VPN...");
            tvState.setTextColor(AMBER);
            tvSubState.setText(timedOut
                    ? "Si HONOR/Android cerró el túnel, revisa Permisos > Batería manual"
                    : "Acepta el permiso VPN de Android si aparece en pantalla");
            btnPower.setBackgroundResource(R.drawable.bg_gamer_wait);
            powerOuterBezel.setBackground(roundedBg(Color.parseColor("#1D1912"), Color.parseColor("#664818"), 999));
            powerInnerPlate.setBackground(roundedBg(Color.parseColor("#2B2111"), Color.parseColor("#73531C"), 999));
            ivKey.setColorFilter(AMBER, PorterDuff.Mode.SRC_IN);
            tvKeyLabel.setText(timedOut ? "RECONECTAR" : "CONECTANDO");
            tvKeyLabel.setTextColor(AMBER);
            tvKeyLabel.setBackground(roundedBg(Color.parseColor("#241B0E"), Color.parseColor("#664818"), 999));
            setReactorEffects(!timedOut, timedOut ? 0 : (saver ? 12000 : 2400), AMBER, CYAN, saver);
            ivTopKey.setColorFilter(AMBER, PorterDuff.Mode.SRC_IN);
            tvTopKey.setText(timedOut ? "RECONECTAR" : "INICIANDO");
            tvTopKey.setTextColor(AMBER);
            topKeyBox.setBackground(roundedBg(Color.parseColor("#241B0E"), Color.parseColor("#664818"), 999));
            if (tvTopUptime != null) {
                tvTopUptime.setText("TUN0 SINCRONIZANDO · v7.8");
                tvTopUptime.setTextColor(AMBER);
            }
        } else {
            boolean saver = prefs.getBoolean(Blocklist.KEY_BATTERY_SAVER, true);
            tvState.setText("Protegido · Llave VPN activa");
            tvState.setTextColor(EMERALD);
            tvSubState.setText("Bloqueando publicidad en juegos y apps (WiFi + 4G/5G)");
            btnPower.setBackgroundResource(R.drawable.bg_gamer_on);
            powerOuterBezel.setBackground(roundedBg(Color.parseColor("#0B2330"), Color.parseColor("#2BF0B8"), 999));
            powerInnerPlate.setBackground(roundedBg(Color.parseColor("#061E24"), Color.parseColor("#00E68A"), 999));
            ivKey.clearColorFilter();
            tvKeyLabel.setText("ACTIVA");
            tvKeyLabel.setTextColor(EMERALD);
            tvKeyLabel.setBackground(roundedBg(Color.parseColor("#082B24"), Color.parseColor("#00E68A"), 999));
            setReactorEffects(true, saver ? 24000 : 8500, EMERALD, CYAN, saver);
            ivTopKey.clearColorFilter();
            tvTopKey.setText("LLAVE ACTIVA");
            tvTopKey.setTextColor(EMERALD);
            topKeyBox.setBackground(roundedBg(Color.parseColor("#082B24"), Color.parseColor("#00E68A"), 999));
            if (tvTopUptime != null) {
                tvTopUptime.setText("TUN0 EN LÍNEA · " + formatUptime() + " · v7.8");
                tvTopUptime.setTextColor(EMERALD);
            }
        }

        tvTopNet.setText(networkName());
        styleScopeQuickButtons(prefs.getInt(Blocklist.KEY_NETWORK_SCOPE, 0));
        styleAntiDisconnectButton();

        if (tvHeroNet != null) {
            tvHeroNet.setText(real ? "● Túnel activo" : "○ En espera");
            tvHeroNet.setTextColor(real ? EMERALD : TEXT_MUTED);
        }
        if (tvHeroQuic != null) {
            boolean q = prefs.getBoolean(Blocklist.KEY_BLOCK_QUIC, true);
            tvHeroQuic.setText(q ? "QUIC cortado" : "QUIC libre");
            tvHeroQuic.setTextColor(q && real ? CYAN : TEXT_MUTED);
        }
        if (tvHeroSni != null) {
            boolean s = prefs.getBoolean(Blocklist.KEY_SNI_MODE, true);
            tvHeroSni.setText(s ? "SNI activo" : "Solo DNS");
            tvHeroSni.setTextColor(s && real ? CYAN : TEXT_MUTED);
        }
        if (tvHeroVideo != null) {
            boolean vid = prefs.getBoolean(Blocklist.KEY_VIDEO_BLOCK, true);
            tvHeroVideo.setText(vid ? "Video-Ads: bloqueados" : "Video-Ads: libres");
            tvHeroVideo.setTextColor(vid && real ? EMERALD : TEXT_MUTED);
        }
        if (tvHeroHonor != null) {
            boolean hon = prefs.getBoolean(Blocklist.KEY_HONOR_TELEMETRY, true);
            tvHeroHonor.setText(hon ? "HONOR telemetría: cortada" : "HONOR telemetría: libre");
            tvHeroHonor.setTextColor(hon && real ? CYAN : TEXT_MUTED);
        }

        int blocked = AdBlockVpnService.DNS_BLOCKED.get() + AdBlockVpnService.SNI_BLOCKED.get();
        int queries = blocked + AdBlockVpnService.QUIC_DROPPED.get();
        if (cachedDomainCount < 0 || tickCount % 10 == 0) {
            cachedDomainCount = Blocklist.count(this);
        }
        tickCount++;
        int domains = cachedDomainCount;

        tvAds.setText(String.format("%,d", blocked));
        tvQueries.setText(String.format("%,d", queries));
        tvListCount.setText(domains >= 1000 ? (domains / 1000) + "k" : String.valueOf(domains));

        List<String> rec = AdBlockVpnService.recentBlocks();
        tvLast.setText(rec.isEmpty() ? "Ninguno aún — abre un juego o app" : rec.get(rec.size() - 1));

        tvRowPackets.setText(String.format("%,d", AdBlockVpnService.PACKETS_READ.get()));
        tvRowDoh.setText(String.valueOf(AdBlockVpnService.ENCRYPTED_CUT.get()));
        tvRowQuic.setText(String.valueOf(AdBlockVpnService.QUIC_DROPPED.get()));

        int prov = prefs.getInt(Blocklist.KEY_DNS_PROVIDER, DnsProviders.DEFAULT);
        if (prov < 0 || prov >= DnsProviders.ALL.length) prov = DnsProviders.DEFAULT;
        tvRowDns.setText(shortDnsName(DnsProviders.get(prov).name));
        if (spProvider != null && prov != lastSyncedDnsPos) {
            lastSyncedDnsPos = prov;
            dnsSpinnerUserTouch = false;
            spProvider.setSelection(prov, false);
        }
        if (tvDnsNote != null) tvDnsNote.setText(DnsProviders.get(prov).note);
        if (tvUpdateStatus != null) {
            tvUpdateStatus.setText("Dominios activos: " + String.format("%,d", domains)
                    + (domains >= 120000 ? " (AdGuard + HaGeZi Pro++ + 1Hosts + OISD + StevenBlack)" : " (lista base, pulsa para ampliar)"));
        }

        renderHistory();
        updatePermissions();
    }

    private String networkName() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return "Sin conexión";
            NetworkInfo n = cm.getActiveNetworkInfo();
            if (n == null || !n.isConnected()) return "Sin conexión a internet";
            if (n.getType() == ConnectivityManager.TYPE_WIFI) return "● WiFi conectado · Túnel listo";
            return "● Datos móviles 4G/5G · Túnel listo";
        } catch (Exception e) { return "Red activa"; }
    }

    private void renderHistory() {
        List<TrafficLog.Entry> all = TrafficLog.recent(50);
        int cAll = 0, cBlk = 0, cAllow = 0;
        List<TrafficLog.Entry> list = new ArrayList<>();
        for (TrafficLog.Entry e : all) {
            if (!activityQuery.isEmpty() && !e.domain.toLowerCase().contains(activityQuery)) continue;
            cAll++;
            if (e.blocked) cBlk++; else cAllow++;
            if (activityFilter == 1 && !e.blocked) continue;
            if (activityFilter == 2 && e.blocked) continue;
            if (list.size() < 25) list.add(e);
        }

        if (filterPills[0] != null) filterPills[0].setText("Todos (" + cAll + ")");
        if (filterPills[1] != null) filterPills[1].setText("Bloqueados (" + cBlk + ")");
        if (filterPills[2] != null) filterPills[2].setText("Permitidos (" + cAllow + ")");

        int blockPct = cAll > 0 ? Math.round((cBlk * 100f) / cAll) : 0;
        if (tvRatioDetail != null) {
            tvRatioDetail.setText("Bloqueados (" + cBlk + ") vs. Permitidos (" + cAllow + ")");
        }
        if (tvRatioPct != null) {
            tvRatioPct.setText(blockPct + "% bloqueado");
        }
        if (vRatioBlocked != null && vRatioAllowed != null) {
            float blkW = cAll > 0 ? Math.max(0f, cBlk) : 50f;
            float allowW = cAll > 0 ? Math.max(0f, cAllow) : 50f;
            if (blkW == 0f && allowW == 0f) { blkW = 1f; allowW = 1f; }
            vRatioBlocked.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, blkW));
            vRatioAllowed.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, allowW));
        }

        boxHistory.removeAllViews();
        if (list.isEmpty()) {
            TextView t = new TextView(this);
            t.setText("Sin actividad reciente en esta categoría.");
            t.setTextSize(12);
            t.setTextColor(TEXT_MUTED);
            t.setPadding(dp(8), dp(14), dp(8), dp(14));
            t.setGravity(Gravity.CENTER);
            boxHistory.addView(t);
        } else {
            for (int idx = 0; idx < list.size(); idx++) {
                TrafficLog.Entry e = list.get(idx);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(4), dp(8), dp(4), dp(8));

                LinearLayout badgeWrap = new LinearLayout(this);
                badgeWrap.setGravity(Gravity.CENTER);
                badgeWrap.setBackground(roundedBg(
                        e.blocked ? Color.parseColor("#28121D") : Color.parseColor("#0D291E"),
                        e.blocked ? Color.parseColor("#662238") : Color.parseColor("#1D6B4B"), 8));
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(24), dp(24));
                blp.setMargins(0, 0, dp(9), 0);
                badgeWrap.setLayoutParams(blp);

                ImageView bic = new ImageView(this);
                bic.setImageResource(e.blocked ? R.drawable.ic_block_small : R.drawable.ic_check_small);
                bic.setColorFilter(e.blocked ? ROSE : EMERALD, PorterDuff.Mode.SRC_IN);
                bic.setLayoutParams(new LinearLayout.LayoutParams(dp(13), dp(13)));
                badgeWrap.addView(bic);
                row.addView(badgeWrap);

                LinearLayout mid = new LinearLayout(this);
                mid.setOrientation(LinearLayout.VERTICAL);
                mid.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                mid.setPadding(0, 0, dp(8), 0);

                TextView dom = new TextView(this);
                dom.setText(e.domain);
                dom.setTextSize(12);
                dom.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
                dom.setTextColor(e.blocked ? Color.parseColor("#FFB3C1") : TEXT_PRIMARY);
                dom.setSingleLine(true);
                dom.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                mid.addView(dom);

                TextView meta = new TextView(this);
                meta.setText((e.blocked ? "Bloqueado" : "Permitido") + " · " + e.time);
                meta.setTextSize(10);
                meta.setTextColor(TEXT_MUTED);
                mid.addView(meta);

                row.addView(mid);

                TextView btn = new TextView(this);
                btn.setText(e.blocked ? "Permitir" : "Bloquear");
                btn.setTextSize(10);
                btn.setTypeface(null, Typeface.BOLD);
                btn.setTextColor(e.blocked ? TEXT_MUTED : ROSE);
                btn.setBackground(roundedBg(
                        e.blocked ? BG_DARK : Color.parseColor("#24111B"),
                        e.blocked ? BORDER_SUBTLE : Color.parseColor("#5C2032"), 999));
                btn.setPadding(dp(10), dp(5), dp(10), dp(5));
                final String d = e.domain;
                final boolean was = e.blocked;
                btn.setOnClickListener(v -> manualRule(d, !was));
                row.addView(btn);

                boxHistory.addView(row);
                if (idx < list.size() - 1) boxHistory.addView(divider());
            }
        }
        String cb = prefs.getString(Blocklist.KEY_CUSTOM_BLOCK, "");
        String ca = prefs.getString(Blocklist.KEY_CUSTOM_ALLOW, "");
        tvManual.setText("Bloqueados a mano: " + countLines(cb) + " | Permitidos: " + countLines(ca));
    }

    private int countLines(String s) {
        if (s == null || s.trim().isEmpty()) return 0;
        int n = 0;
        for (String x : s.split("[\n,; ]+")) if (!x.trim().isEmpty()) n++;
        return n;
    }

    private void manualRule(String domain, boolean block) {
        String key = block ? Blocklist.KEY_CUSTOM_BLOCK : Blocklist.KEY_CUSTOM_ALLOW;
        String other = block ? Blocklist.KEY_CUSTOM_ALLOW : Blocklist.KEY_CUSTOM_BLOCK;
        String cur = prefs.getString(key, "");
        if (!cur.contains(domain)) cur = (cur.isEmpty() ? "" : cur + "\n") + domain;
        String o = prefs.getString(other, "").replace(domain, "").replace("\n\n", "\n").trim();
        prefs.edit().putString(key, cur).putString(other, o).apply();
        etBlock.setText(prefs.getString(Blocklist.KEY_CUSTOM_BLOCK, ""));
        etAllow.setText(prefs.getString(Blocklist.KEY_CUSTOM_ALLOW, ""));
        TrafficLog.add(domain, block);
        reloadRules();
        toast(block ? "Bloqueado: " + domain : "Permitido: " + domain);
    }

    private void sendServiceAction(String action) {
        Intent i = new Intent(this, AdBlockVpnService.class).setAction(action);
        try {
            if ((AdBlockVpnService.ACTION_START.equals(action)
                    || AdBlockVpnService.ACTION_RECONNECT.equals(action))
                    && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(i);
            } else {
                startService(i);
            }
        } catch (Exception e) {
            CrashLogger.log(this, e);
            toast("Error al iniciar servicio VPN");
        }
    }

    private void toggleProtection() {
        boolean currentlyEnabled = prefs.getBoolean(Blocklist.KEY_ENABLED, false);
        if (currentlyEnabled) {
            prefs.edit().putBoolean(Blocklist.KEY_ENABLED, false).apply();
            enabledAt = 0;
            stopProtection();
            refresh();
        } else {
            startProtection();
        }
    }

    private void startProtection() {
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) {
            startActivityForResult(prepare, REQ_VPN);
            return;
        }
        prefs.edit().putBoolean(Blocklist.KEY_ENABLED, true).apply();
        enabledAt = System.currentTimeMillis();
        sendServiceAction(AdBlockVpnService.ACTION_START);
        refresh();
    }

    private void stopProtection() {
        sendServiceAction(AdBlockVpnService.ACTION_STOP);
    }

    /** Reconexión en caliente sin perder KEY_ENABLED ni soltar la llave VPN. */
    private void reconnectVpn() {
        if (VpnService.prepare(this) != null) {
            startProtection();
            return;
        }
        prefs.edit().putBoolean(Blocklist.KEY_ENABLED, true).apply();
        enabledAt = System.currentTimeMillis();
        sendServiceAction(AdBlockVpnService.ACTION_RECONNECT);
    }

    private void reloadRules() {
        cachedDomainCount = -1;
        sendServiceAction(AdBlockVpnService.ACTION_RELOAD);
    }

    private void resetSessionStats() {
        TrafficLog.clear();
        sendServiceAction(AdBlockVpnService.ACTION_RESET_STATS);
        refresh();
        toast("Contadores de sesión reiniciados");
    }

    private void saveAndApply() {
        prefs.edit()
                .putString(Blocklist.KEY_CUSTOM_BLOCK, etBlock.getText().toString())
                .putString(Blocklist.KEY_CUSTOM_ALLOW, etAllow.getText().toString())
                .apply();
        tvRules.setText(Blocklist.stats(this));
        reloadRules();
        toast("Reglas guardadas y aplicadas");
    }

    private void updatePermissions() {
        boolean vpn = VpnService.prepare(this) == null;
        boolean notif = areNotificationsReallyEnabled();
        boolean batt = isBatteryExempt();
        boolean dataOk = isBackgroundDataAllowed();

        int missing = (vpn ? 0 : 1) + (notif ? 0 : 1) + (batt ? 0 : 1) + (dataOk ? 0 : 1);
        if (alertBanner != null) {
            alertBanner.setVisibility(missing > 0 ? View.VISIBLE : View.GONE);
            tvAlertText.setText(missing == 1
                    ? "Falta 1 permiso para no cortar la VPN"
                    : "Faltan " + missing + " permisos recomendados");
        }

        if (missing == 0) {
            tvPermsSummary.setText("Todos los permisos de Android están concedidos y activos.");
            btnGrantPerms.setText("Todos los permisos están activos");
            btnGrantPerms.setTextColor(EMERALD);
            ivGrantPerms.setImageResource(R.drawable.ic_check_small);
            ivGrantPerms.setColorFilter(EMERALD, PorterDuff.Mode.SRC_IN);
            btnGrantPermsBox.setBackground(roundedBg(Color.parseColor("#0D291E"), Color.parseColor("#1D6B4B"), 12));
        } else {
            tvPermsSummary.setText("Pulsa Activar en los permisos pendientes para evitar cortes.");
            btnGrantPerms.setText("Conceder " + missing + (missing == 1 ? " permiso pendiente" : " permisos pendientes"));
            btnGrantPerms.setTextColor(Color.parseColor("#041A11"));
            ivGrantPerms.setImageResource(R.drawable.ic_nav_perms);
            ivGrantPerms.setColorFilter(Color.parseColor("#041A11"), PorterDuff.Mode.SRC_IN);
            btnGrantPermsBox.setBackground(roundedBg(EMERALD, EMERALD, 12));
        }

        boxPerms.removeAllViews();
        addPermRow(R.drawable.ic_perm_vpn, "VPN del sistema", "Muestra la llave superior y filtra WiFi + 4G/5G", vpn, v -> startProtection());
        boxPerms.addView(divider());
        addPermRow(R.drawable.ic_perm_notif, "Notificaciones Android", "Avisos en vivo al bloquear publicidad", notif, v -> activateNotificationsFromAndroid());
        boxPerms.addView(divider());
        addPermRow(R.drawable.ic_perm_battery, "Batería sin restricciones", "Evita que HONOR/Android cierre el bloqueo", batt, v -> requestBattery());
        boxPerms.addView(divider());
        addPermRow(R.drawable.ic_perm_data, "Datos 4G/5G sin restricción", "Mantiene el filtro activo en datos móviles", dataOk, v -> requestUnrestrictedData());
        boxPerms.addView(divider());
        addPermRow(R.drawable.ic_perm_boot, "Arranque automático", "Activa la protección al reiniciar el teléfono", true, null);
    }

    private void addPermRow(int iconRes, String title, String sub, boolean ok, View.OnClickListener onFix) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));

        LinearLayout iconWrap = new LinearLayout(this);
        iconWrap.setGravity(Gravity.CENTER);
        iconWrap.setBackground(roundedBg(
                ok ? Color.parseColor("#0D291E") : Color.parseColor("#24111B"),
                ok ? Color.parseColor("#1D6B4B") : Color.parseColor("#5C2032"), 10));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(dp(34), dp(34));
        wlp.setMargins(0, 0, dp(10), 0);
        iconWrap.setLayoutParams(wlp);

        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setColorFilter(ok ? EMERALD : ROSE, PorterDuff.Mode.SRC_IN);
        ic.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(18)));
        iconWrap.addView(ic);
        row.addView(iconWrap);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mid.setPadding(0, 0, dp(8), 0);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(13);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(TEXT_PRIMARY);
        mid.addView(t);

        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextSize(11);
        s.setTextColor(TEXT_MUTED);
        mid.addView(s);
        row.addView(mid);

        TextView action = new TextView(this);
        action.setText(ok ? "Listo" : "Activar");
        action.setTextSize(11);
        action.setTypeface(null, Typeface.BOLD);
        action.setTextColor(ok ? EMERALD : BG_DARK);
        action.setBackground(roundedBg(
                ok ? Color.parseColor("#0D291E") : CYAN,
                ok ? Color.parseColor("#1D6B4B") : CYAN, 999));
        action.setPadding(dp(11), dp(5), dp(11), dp(5));
        if (!ok && onFix != null) action.setOnClickListener(onFix);
        row.addView(action);

        boxPerms.addView(row);
    }

    private boolean areNotificationsReallyEnabled() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        return nm == null || nm.areNotificationsEnabled();
    }

    private boolean isBatteryExempt() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Exception e) { return false; }
    }

    private boolean isBackgroundDataAllowed() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            return cm.getRestrictBackgroundStatus()
                    != ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED;
        } catch (Exception e) { return true; }
    }

    private void grantNextMissingPermission() {
        if (VpnService.prepare(this) != null) {
            startProtection();
        } else if (!areNotificationsReallyEnabled()) {
            activateNotificationsFromAndroid();
        } else if (!isBatteryExempt()) {
            requestBattery();
        } else if (!isBackgroundDataAllowed()) {
            requestUnrestrictedData();
        } else {
            toast("Todos los permisos ya están concedidos");
        }
    }

    private void activateNotificationsFromAndroid() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, REQ_NOTIF);
            return;
        }
        openNotificationSettings();
    }

    private void sendTestNotification() {
        if (!areNotificationsReallyEnabled()) {
            toast("Primero activa el permiso de notificaciones");
            activateNotificationsFromAndroid();
            return;
        }
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            String chId = "bloqueo_alertas_channel";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(chId,
                        "Alertas de anuncios bloqueados", NotificationManager.IMPORTANCE_DEFAULT);
                nm.createNotificationChannel(ch);
            }
            Intent i = new Intent(this, MainActivity.class);
            int fl = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) fl |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(this, 2, i, fl);
            Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    ? new Notification.Builder(this, chId)
                    : new Notification.Builder(this);
            b.setSmallIcon(R.drawable.ic_stat_shield)
                    .setContentTitle("Adblock Gamer Pro v7.8")
                    .setContentText("Notificaciones Cyber-Reactor funcionando correctamente")
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(2002, b.build());
            toast("Notificación de prueba enviada");
        } catch (Exception e) {
            toast("No se pudo enviar notificación");
        }
    }

    private void requestBattery() {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) { openBatteryOptimizationList(); }
    }

    private void openBatteryOptimizationList() {
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } catch (Exception e) {
            openPackage(getPackageName());
        }
    }

    private void requestUnrestrictedData() {
        try {
            Intent i = new Intent(Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            openPackage(getPackageName());
        }
    }

    private void openNotificationSettings() {
        try {
            Intent i;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            } else {
                i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                i.setData(Uri.parse("package:" + getPackageName()));
            }
            startActivity(i);
        } catch (Exception e) { toast("No se pudo abrir"); }
    }

    private void openPackage(String pkg) {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + pkg));
            startActivity(i);
        } catch (Exception e) { toast("No se pudo abrir los ajustes"); }
    }

    private void requestNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, REQ_NOTIF);
            }
        }
    }

    @Override public void onRequestPermissionsResult(int req, String[] p, int[] r) {
        super.onRequestPermissionsResult(req, p, r);
        if (req == REQ_NOTIF && r.length > 0 && r[0] != PackageManager.PERMISSION_GRANTED) {
            toast("Actívalas en Ajustes > Notificaciones");
            openNotificationSettings();
        }
        refresh();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_VPN) {
            if (res == RESULT_OK) {
                prefs.edit().putBoolean(Blocklist.KEY_ENABLED, true).apply();
                enabledAt = System.currentTimeMillis();
                sendServiceAction(AdBlockVpnService.ACTION_START);
            } else {
                prefs.edit().putBoolean(Blocklist.KEY_ENABLED, false).apply();
                toast("Permiso VPN denegado");
            }
            refresh();
        }
    }
}
