package com.wrbalon;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BalonService extends Service {

    static class HttpHata extends Exception {
        final int kod;

        HttpHata(int kod, String govde) {
            super(govde);
            this.kod = kod;
        }
    }

    static class Oneri {
        String baslik = "";
        final List<String[]> build = new ArrayList<>();
        final List<String[]> alt = new ArrayList<>();
        final List<String> ipucu = new ArrayList<>();
    }

    private static final String ADRES = "https://generativelanguage.googleapis.com/v1beta/models";
    private static final int ALTIN = 0xFFC8AA6E;
    private static final int N = 20;
    private static final float ESIK = 0.55f;

    // anahtar:hasar(P fiziksel, M büyü, X karışık):sınıf(T tank, F dövüşçü, M büyücü, A suikastçı, C nişancı, S destek)
    private static final String TABLO =
            "chogath:M:T,zac:M:T,taliyah:M:M,taric:M:T,udyr:X:F,malzahar:M:M,neeko:M:M,quinn:P:C,sejuani:M:T,shaco:P:A,aatrox:P:F,ahri:M:M,akali:M:A,akshan:P:C,alistar:M:T,amumu:M:T,annie:M:M,ashe:P:C,"
            + "aurelionsol:M:M,belveth:P:F,blitzcrank:M:T,brand:M:M,braum:P:T,caitlyn:P:C,camille:P:F,"
            + "corki:X:C,darius:P:F,diana:M:A,drmundo:X:T,draven:P:C,ekko:M:A,elise:M:A,evelynn:M:A,"
            + "ezreal:X:C,fiddlesticks:M:M,fiora:P:F,fizz:M:A,galio:M:T,gangplank:P:F,garen:P:F,"
            + "gnar:P:T,gragas:M:F,graves:P:C,gwen:M:F,hecarim:P:F,heimerdinger:M:M,illaoi:P:F,"
            + "irelia:P:F,ivern:M:S,janna:M:S,jarvaniv:P:F,jax:X:F,jayce:P:F,jhin:P:C,jinx:P:C,"
            + "kaisa:X:C,kalista:P:C,karma:M:S,karthus:M:M,kassadin:M:A,katarina:M:A,kayle:X:F,"
            + "kayn:P:A,kennen:M:M,khazix:P:A,kindred:P:C,kled:P:F,kogmaw:X:C,leblanc:M:A,leesin:P:F,"
            + "leona:M:T,lillia:M:M,lissandra:M:M,lucian:P:C,lulu:M:S,lux:M:M,malphite:M:T,maokai:M:T,"
            + "masteryi:P:A,milio:M:S,missfortune:P:C,mordekaiser:M:F,morgana:M:M,naafiri:P:A,nami:M:S,"
            + "nasus:P:F,nautilus:M:T,nidalee:M:A,nilah:P:C,nocturne:P:A,norra:M:S,nunuwillump:M:T,"
            + "olaf:P:F,orianna:M:M,ornn:P:T,pantheon:P:F,poppy:P:T,pyke:P:A,qiyana:P:A,rakan:M:S,"
            + "rammus:M:T,reksai:P:A,renataglasc:M:S,renekton:P:F,rengar:P:A,riven:P:F,rumble:M:M,"
            + "ryze:M:M,samira:P:C,senna:P:C,seraphine:M:S,sett:P:F,shen:X:T,shyvana:X:F,singed:M:T,"
            + "sion:P:T,sivir:P:C,skarner:P:T,smolder:P:C,sona:M:S,soraka:M:S,swain:M:M,sylas:M:F,"
            + "syndra:M:M,tahmkench:M:T,talon:P:A,teemo:M:M,thresh:M:S,tristana:P:C,trundle:P:F,"
            + "tryndamere:P:F,twistedfate:M:M,twitch:P:C,urgot:P:F,varus:X:C,vayne:P:C,veigar:M:M,"
            + "velkoz:M:M,vex:M:M,vi:P:F,viego:P:A,viktor:M:M,vladimir:M:M,volibear:P:F,warwick:P:F,"
            + "wukong:P:F,xayah:P:C,xerath:M:M,xinzhao:P:F,yasuo:P:F,yone:P:A,yorick:P:F,yuumi:M:S,"
            + "zed:P:A,zeri:P:C,ziggs:M:M,zilean:M:S,zoe:M:M,zyra:M:S";

    private static final String IYILESTIREN =
            ",soraka,vladimir,warwick,aatrox,swain,drmundo,yuumi,sylas,";

    private static final String[][] NEDEN_TABLO = {
            {"Mercury's Treads", "Büyü direnci ve sersemletme azaltma"},
            {"Plated Steelcaps", "Fiziksel saldırı hasarını azaltır"},
            {"Sorcerer's Shoes", "Büyü delme"},
            {"Berserker's Greaves", "Saldırı hızı"},
            {"Ionian Boots of Lucidity", "Yetenek hızı"},
            {"Dynamism Boots", "Saldırı gücü ve zırh delme"},
            {"Sunfire Aegis", "Can, zırh ve yakında sürekli hasar"},
            {"Spirit Visage", "Büyü direnci ve iyileşme gücü"},
            {"Force of Nature", "Yüksek büyü direnci"},
            {"Abyssal Mask", "Büyü direnci, büyücülerin hasarını artırır"},
            {"Banshee's Veil", "Büyü kalkanı"},
            {"Randuin's Omen", "Zırh, saldırı yapanları yavaşlatır"},
            {"Frozen Heart", "Zırh, rakibin saldırı hızını düşürür"},
            {"Thornmail", "Zırh ve iyileşmeyi azaltma"},
            {"Gargoyle Stoneplate", "Savaşta zırh ve büyü direnci"},
            {"Warmog's Armor", "Yüksek can ve yenilenme"},
            {"Trinity Force", "Hasar, hız ve can"},
            {"Sterak's Gage", "Kalkan ve dayanıklılık"},
            {"Black Cleaver", "Zırh delme"},
            {"Death's Dance", "Hasarı geciktirir, can çalar"},
            {"Maw of Malmortius", "Büyü direnci ve kalkan"},
            {"Guardian Angel", "Ölünce yeniden doğma"},
            {"Duskblade of Draktharr", "Suikastçıya ani hasar"},
            {"Youmuu's Ghostblade", "Hareket hızı ve baskın"},
            {"Serylda's Grudge", "Zırh delme ve yavaşlatma"},
            {"Edge of Night", "Büyü kalkanı"},
            {"Luden's Tempest", "Ani büyü hasarı"},
            {"Rabadon's Deathcap", "Büyü gücünü çarpar"},
            {"Zhonya's Hourglass", "Zırh ve zaman durdurma"},
            {"Void Staff", "Büyü delme"},
            {"Morellonomicon", "Büyü gücü ve iyileşmeyi azaltma"},
            {"Infinity Edge", "Kritik hasarı artırır"},
            {"Phantom Dancer", "Saldırı hızı ve hareket hızı"},
            {"Bloodthirster", "Hasar ve can çalma"},
            {"Runaan's Hurricane", "Çoklu hedefe saldırı"},
            {"Lord Dominik's Regards", "Zırh delme"},
            {"Mortal Reminder", "Zırh delme ve iyileşmeyi azaltma"},
            {"Shurelya's Battlesong", "Takıma hız"},
            {"Redemption", "Takım iyileştirme"},
            {"Ardent Censer", "İyileşme ve saldırı hızı desteği"},
            {"Locket of the Iron Solari", "Takıma kalkan"},
            {"Mikael's Blessing", "Dost kontrol temizleme"},
            {"Knight's Vow", "Dostu koruma"}
    };
    private static final String GRUP_BUYU =
            ",Mercury's Treads,Spirit Visage,Force of Nature,Abyssal Mask,Banshee's Veil,Maw of Malmortius,";
    private static final String GRUP_ZIRH =
            ",Plated Steelcaps,Frozen Heart,Thornmail,Randuin's Omen,Gargoyle Stoneplate,";
    private static final String GRUP_TANK =
            ",Black Cleaver,Lord Dominik's Regards,Serylda's Grudge,Void Staff,";
    private static final String GRUP_IYILESME =
            ",Thornmail,Morellonomicon,Mortal Reminder,";

    static volatile boolean calisiyor = false;
    private WindowManager wm;
    private FrameLayout bubble;
    private View rozet;
    private LinearLayout panel;
    private LinearLayout icerik;
    private WindowManager.LayoutParams bp, pp;
    private final Handler h = new Handler(Looper.getMainLooper());

    private MediaProjection proj;
    private VirtualDisplay vd;
    private ImageReader reader;
    private int rw, rh, rdpi;
    private boolean mesgul = false;
    private boolean yuklemeModu = false;
    private volatile int nesil = 0;
    private Oneri sonAiOneri;
    private String sonAiOzet = "";
    private long sonAiZaman = 0;
    private double sonAp, sonAd;
    private int sonTank, sonSuik, sonIyi;
    private String sonSinif = "", sonHasar = "";
    private TextRecognizer rec;

    private final Map<String, String[]> tablo = new LinkedHashMap<>();
    private Bitmap sonBmp;
    private String[][] sonEnId;
    private float[][] sonSkor;
    private Thread taniIs;
    private String[][] rakipEsyaId = new String[5][6];
    private String[][] rakipZayifId;
    private String[] sonRakip;
    private long kotaBitis = 0;

    private HttpHata sonHata;
    private String sonModel;


    private final Runnable guvenlik = () -> {
        mesgul = false;
        if (bubble != null) bubble.setVisibility(View.VISIBLE);
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "DURDUR".equals(intent.getAction())) {
            kapat();
            return START_NOT_STICKY;
        }
        bildirimVeForeground();
        if (intent == null || !intent.hasExtra("code")) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (proj != null) return START_NOT_STICKY;

        try {
            int code = intent.getIntExtra("code", 0);
            Intent data = intent.getParcelableExtra("data");
            MediaProjectionManager mpm =
                    (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            proj = mpm.getMediaProjection(code, data);
            proj.registerCallback(new MediaProjection.Callback() {
                @Override
                public void onStop() {
                    h.post(() -> stopSelf());
                }
            }, h);
            DisplayMetrics dm = olcu();
            rw = dm.widthPixels;
            rh = dm.heightPixels;
            rdpi = dm.densityDpi;
            reader = ImageReader.newInstance(rw, rh, PixelFormat.RGBA_8888, 2);
            vd = proj.createVirtualDisplay("wr", rw, rh, rdpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    (Surface) null, null, h);
        } catch (Exception e) {
            proj = null;
        }

        if (bubble == null) kur();
        if (proj == null) {
            gosterMetin("Ekran yakalama başlatılamadı. Uygulamadan balonu yeniden başlat.");
        }
        return START_NOT_STICKY;
    }

    private void kapat() {
        try {
            stopForeground(true);
        } catch (Exception ignored) {
        }
        stopSelf();
    }

    private void bildirimVeForeground() {
        NotificationChannel ch = new NotificationChannel(
                "balon", "Balon", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "balon")
                .setContentTitle("WR Balon çalışıyor")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(1, n);
        }
    }

    private DisplayMetrics olcu() {
        DisplayMetrics dm = new DisplayMetrics();
        DisplayManager dmgr = (DisplayManager) getSystemService(DISPLAY_SERVICE);
        dmgr.getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(dm);
        return dm;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    // ---------------------------------------------------------------- arayüz

    private TextView metinView(String t, int renk, float sp, boolean kalin) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextColor(renk);
        v.setTextSize(sp);
        if (kalin) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private TextView dugme(String yazi, int renk, boolean dolu) {
        TextView v = metinView(yazi, dolu ? 0xFFCDFAFA : renk, 14, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(8), dp(11), dp(8), dp(11));
        v.setLetterSpacing(0.04f);
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(3));
        if (dolu) {
            d.setColor(0xFF0A323C);
            d.setStroke(dp(2), 0xFF0AC8B9);
        } else {
            d.setColor(0x00000000);
            d.setStroke(dp(2), renk);
        }
        v.setBackground(d);
        v.setClickable(true);
        return v;
    }

    private void kur() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        int tip = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        int bayrak = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_SPLIT_TOUCH
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

        bubble = new FrameLayout(this);
        TextView daire = new TextView(this);
        daire.setText("WR");
        daire.setTextColor(0xFFF0E6D2);
        daire.setTextSize(11);
        daire.setTypeface(Typeface.DEFAULT_BOLD);
        daire.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xF20A1428);
        g.setStroke(dp(2), ALTIN);
        daire.setBackground(g);
        bubble.addView(daire, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rozet = new View(this);
        GradientDrawable rg = new GradientDrawable();
        rg.setShape(GradientDrawable.OVAL);
        rg.setColor(0xFF2ECC71);
        rg.setStroke(dp(1), Color.WHITE);
        rozet.setBackground(rg);
        rozet.setVisibility(View.GONE);
        bubble.addView(rozet, new FrameLayout.LayoutParams(
                dp(11), dp(11), Gravity.TOP | Gravity.END));
        bubble.setAlpha(0.88f);

        int bs = dp(38);
        bp = new WindowManager.LayoutParams(bs, bs, tip, bayrak, PixelFormat.TRANSLUCENT);
        bp.gravity = Gravity.TOP | Gravity.START;
        bp.x = 20;
        bp.y = 300;

        bubble.setOnTouchListener(new View.OnTouchListener() {
            int sx, sy, ox, oy;
            float tx, ty;
            boolean moved, uzun;
            final Runnable uzunIs = new Runnable() {
                @Override
                public void run() {
                    if (!moved) {
                        uzun = true;
                        bubble.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        yakala();
                    }
                }
            };

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = bp.x;
                        sy = bp.y;
                        tx = e.getRawX();
                        ty = e.getRawY();
                        ox = pp.x - bp.x;
                        oy = pp.y - bp.y;
                        moved = false;
                        uzun = false;
                        h.postDelayed(uzunIs, 600);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - tx;
                        float dy = e.getRawY() - ty;
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true;
                        if (!moved) return true;
                        h.removeCallbacks(uzunIs);
                        bp.x = sx + (int) dx;
                        bp.y = sy + (int) dy;
                        birlikteGuncelle(ox, oy);
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        h.removeCallbacks(uzunIs);
                        if (e.getAction() == MotionEvent.ACTION_UP && !moved && !uzun) toggle();
                        return true;
                }
                return false;
            }
        });
        wm.addView(bubble, bp);

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(10), dp(14), dp(12));
        GradientDrawable pg = new GradientDrawable();
        pg.setColor(0xF2091428);
        pg.setCornerRadius(dp(8));
        pg.setStroke(dp(2), ALTIN);
        panel.setBackground(pg);

        LinearLayout ust = new LinearLayout(this);
        ust.setOrientation(LinearLayout.HORIZONTAL);
        ust.setGravity(Gravity.CENTER_VERTICAL);
        ust.setOnTouchListener(new View.OnTouchListener() {
            int sx, sy, ox, oy;
            float tx, ty;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = bp.x;
                        sy = bp.y;
                        tx = e.getRawX();
                        ty = e.getRawY();
                        ox = pp.x - bp.x;
                        oy = pp.y - bp.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        bp.x = sx + (int) (e.getRawX() - tx);
                        bp.y = sy + (int) (e.getRawY() - ty);
                        birlikteGuncelle(ox, oy);
                        return true;
                }
                return true;
            }
        });
        TextView baslik = metinView("WR BALON  ·  sürükleyerek taşı", ALTIN, 13, true);
        baslik.setLetterSpacing(0.06f);
        ust.addView(baslik, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView kontrol = metinView("kontrol", 0xFF6B7785, 11, false);
        kontrol.setPadding(dp(8), dp(2), dp(8), dp(2));
        kontrol.setOnClickListener(v -> kontrolGorseli());
        ust.addView(kontrol);
        TextView gizle = metinView("X", 0xFFB8C0CC, 16, true);
        gizle.setPadding(dp(12), dp(2), dp(4), dp(2));
        gizle.setOnClickListener(v -> panel.setVisibility(View.GONE));
        ust.addView(gizle);
        panel.addView(ust);

        icerik = new LinearLayout(this);
        icerik.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(this);
        sv.addView(icerik);
        int kayHeight = Math.min(dp(240), (int) (olcu().heightPixels * 0.48f));
        LinearLayout.LayoutParams svp = new LinearLayout.LayoutParams(dp(320), kayHeight);
        svp.topMargin = dp(6);
        panel.addView(sv, svp);

        LinearLayout butonlar = new LinearLayout(this);
        butonlar.setOrientation(LinearLayout.HORIZONTAL);
        TextView yak = dugme("Ekranı yakala", 0xFF1E6FD9, true);
        yak.setOnClickListener(v -> yakala());
        TextView sif = dugme("Sıfırla", 0xFFC8AA6E, false);
        sif.setOnClickListener(v -> sifirla(false));
        sif.setOnLongClickListener(v -> {
            sifirla(true);
            return true;
        });
        TextView kap = dugme("Kapat", 0xFFD9534F, false);
        kap.setOnClickListener(v -> stopSelf());
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 3f);
        l1.rightMargin = dp(6);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 2f);
        l2.rightMargin = dp(6);
        butonlar.addView(yak, l1);
        butonlar.addView(sif, l2);
        butonlar.addView(kap, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 2f));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bl.topMargin = dp(8);
        panel.addView(butonlar, bl);

        pp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                tip, bayrak, PixelFormat.TRANSLUCENT);
        pp.gravity = Gravity.TOP | Gravity.START;
        gosterMetin("Hazır. Balona uzun bas: ekranı yakalar. Kısa dokun: paneli açar.", 0);
        panel.setVisibility(View.GONE);
        wm.addView(panel, pp);
        calisiyor = true;
        new Thread(() -> {
            try {
                katalogYukle();
            } catch (Exception ignored) {
            }
        }).start();
    }

    private void birlikteGuncelle(int ox, int oy) {
        try {
            wm.updateViewLayout(bubble, bp);
            if (panel != null && panel.getVisibility() == View.VISIBLE) {
                DisplayMetrics dm = olcu();
                int pw = Math.max(1, panel.getWidth());
                int ph = Math.max(1, panel.getHeight());
                pp.x = Math.max(0, Math.min(bp.x + ox, dm.widthPixels - pw));
                pp.y = Math.max(0, Math.min(bp.y + oy, dm.heightPixels - ph));
                wm.updateViewLayout(panel, pp);
            }
        } catch (Exception ignored) {
        }
    }

    private void konumla() {
        if (panel == null || wm == null) return;
        DisplayMetrics dm = olcu();
        int pw = panel.getWidth() > 0 ? panel.getWidth() : dp(350);
        int ph = panel.getHeight() > 0 ? panel.getHeight() : dp(340);
        int x = bp.x + bp.width + dp(8);
        if (x + pw > dm.widthPixels) x = Math.max(0, bp.x - pw - dp(8));
        int y = Math.max(0, Math.min(bp.y - dp(10), dm.heightPixels - ph));
        pp.x = x;
        pp.y = y;
        try {
            wm.updateViewLayout(panel, pp);
        } catch (Exception ignored) {
        }
    }

    private void toggle() {
        if (panel.getVisibility() == View.VISIBLE) {
            panel.setVisibility(View.GONE);
        } else {
            gorunur();
        }
    }

    private void gorunur() {
        rozetAyarla(0);
        if (bubble != null) bubble.setVisibility(View.VISIBLE);
        if (panel != null) {
            panel.setVisibility(View.VISIBLE);
            konumla();
            panel.post(this::konumla);
        }
    }

    private void rozetAyarla(int renk) {
        if (rozet == null) return;
        if (renk == 0) {
            rozet.setVisibility(View.GONE);
        } else {
            ((GradientDrawable) rozet.getBackground()).setColor(renk);
            rozet.setVisibility(View.VISIBLE);
        }
    }

    private void guncellendi(int renk) {
        if (bubble != null) bubble.setVisibility(View.VISIBLE);
        if (panel != null && panel.getVisibility() == View.VISIBLE) {
            rozetAyarla(0);
            konumla();
            panel.post(this::konumla);
        } else {
            rozetAyarla(renk);
        }
    }

    private void gosterMetin(String mesaj, int rozetRenk) {
        if (icerik == null) return;
        icerik.removeAllViews();
        icerik.addView(metinView(mesaj, Color.WHITE, 13.5f, false));
        guncellendi(rozetRenk);
    }

    private void gosterMetin(String mesaj) {
        gosterMetin(mesaj, 0xFFE74C3C);
    }

    private void bitir(String mesaj) {
        mesgul = false;
        gosterMetin(mesaj);
    }

    private TextView bolum(String t) {
        TextView v = metinView(t, ALTIN, 11.5f, true);
        v.setPadding(0, dp(10), 0, dp(2));
        return v;
    }

    private View esyaSatiri(int sira, final String ad, String tr, String neden) {
        final Esya e = esyaBul(ad);
        LinearLayout satir = new LinearLayout(this);
        satir.setOrientation(LinearLayout.HORIZONTAL);
        satir.setGravity(Gravity.TOP);
        satir.setPadding(0, dp(6), 0, dp(6));

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(dp(2), dp(2), dp(2), dp(2));
        GradientDrawable kutu = new GradientDrawable();
        kutu.setColor(0xFF0B1118);
        kutu.setCornerRadius(dp(8));
        kutu.setStroke(dp(1), 0xFF5B4A2A);
        iv.setBackground(kutu);
        if (e != null && e.ikon != null) iv.setImageBitmap(e.ikon);
        satir.addView(iv, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout yazi = new LinearLayout(this);
        yazi.setOrientation(LinearLayout.VERTICAL);
        yazi.setPadding(dp(10), 0, 0, 0);
        String baslik = (sira > 0 ? sira + ". " : "") + (e != null ? e.ad : ad);
        yazi.addView(metinView(baslik, Color.WHITE, 14f, true));
        if (neden != null && !neden.trim().isEmpty()) {
            yazi.addView(metinView(neden.trim(), 0xFFB8C0CC, 12f, false));
        }
        if (tr != null && !tr.trim().isEmpty()) {
            yazi.addView(metinView("Karşı: " + tr.trim(), 0xFF0AC8B9, 11.5f, true));
        }
        if (e != null) {
            StringBuilder b = new StringBuilder();
            b.append(e.fiyat).append(" altın · Mağaza: ");
            if (e.tur.equals("C")) {
                b.append("Çizme");
            } else if (e.tur.equals("D")) {
                b.append("Destek başlangıç");
            } else {
                b.append(e.kat.isEmpty() ? "-" : String.join(", ", e.kat));
                b.append(" · ").append(turAdi(e.tur));
            }
            yazi.addView(metinView(b.toString(), ALTIN, 11f, false));
            String ic = e.icerik.replace(" | ", "\n");
            if (ic.length() > 230) ic = ic.substring(0, 230) + "…";
            if (!ic.isEmpty()) yazi.addView(metinView(ic, 0xFF8FA0B3, 11f, false));
        }
        satir.addView(yazi, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return satir;
    }

    private boolean yokMu(String ad) {
        Set<String> k = getSharedPreferences("ayar", MODE_PRIVATE).getStringSet("yok", null);
        return k != null && k.contains(norm(ad));
    }

    private void yokEkle(String ad) {
        if (ad == null || ad.isEmpty()) return;
        SharedPreferences p = getSharedPreferences("ayar", MODE_PRIVATE);
        Set<String> k = new HashSet<>();
        Set<String> eski = p.getStringSet("yok", null);
        if (eski != null) k.addAll(eski);
        k.add(norm(ad));
        p.edit().putStringSet("yok", k).apply();
    }

    private void oneriCiz(String ozet, Oneri o, String not) {
        oneriCiz(ozet, o, not, false);
    }

    private void oneriCiz(String ozet, Oneri o, String not, boolean bekliyor) {
        if (icerik == null) return;
        icerik.removeAllViews();
        icerik.addView(metinView(ozet, 0xFF8FA0B3, 11.5f, false));
        icerik.addView(bolum(o.baslik));
        if (not != null && !not.isEmpty()) {
            icerik.addView(metinView(not, 0xFFE0B64A, 11.5f, false));
        }
        icerik.addView(bolum("BUILD SIRASI"));
        for (int i = 0; i < o.build.size(); i++) {
            String[] e = o.build.get(i);
            icerik.addView(esyaSatiri(i + 1, e[0], e[1], e[2]));
        }
        if (!o.alt.isEmpty()) {
            icerik.addView(bolum("ALTERNATİF"));
            for (String[] e : o.alt) icerik.addView(esyaSatiri(0, e[0], e[1], e[2]));
        }
        if (!o.ipucu.isEmpty()) {
            icerik.addView(bolum("İPUÇLARI"));
            for (String t : o.ipucu) icerik.addView(metinView("• " + t, Color.WHITE, 12.5f, false));
        }
        rakipEsyaBolumu();
        guncellendi(bekliyor ? 0xFFF5A623 : 0xFF2ECC71);
    }

    // ------------------------------------------------------------ ekran yakalama

    private void yakala() {
        if (mesgul) return;
        if (proj == null || reader == null) {
            gosterMetin("Ekran izni yok. Uygulamadan balonu yeniden başlat.");
            return;
        }
        mesgul = true;
        h.removeCallbacks(guvenlik);
        h.postDelayed(guvenlik, 90000);
        panel.setVisibility(View.GONE);
        bubble.setVisibility(View.INVISIBLE);
        h.postDelayed(() -> {
            try {
                DisplayMetrics dm = olcu();
                if (dm.widthPixels != rw || dm.heightPixels != rh) {
                    boyutDegis(dm);
                } else {
                    vd.setSurface(reader.getSurface());
                }
                bekleVeAl(0);
            } catch (Exception e) {
                duraklat();
                bitir("Hata: " + e);
            }
        }, 300);
    }

    private void boyutDegis(DisplayMetrics dm) {
        ImageReader eski = reader;
        rw = dm.widthPixels;
        rh = dm.heightPixels;
        rdpi = dm.densityDpi;
        reader = ImageReader.newInstance(rw, rh, PixelFormat.RGBA_8888, 2);
        vd.resize(rw, rh, rdpi);
        vd.setSurface(reader.getSurface());
        if (eski != null) eski.close();
    }

    private void duraklat() {
        try {
            if (vd != null) vd.setSurface(null);
        } catch (Exception ignored) {
        }
    }

    private void bekleVeAl(int deneme) {
        Image img = null;
        try {
            img = reader.acquireLatestImage();
        } catch (Exception e) {
            img = null;
        }
        if (img == null) {
            if (deneme < 16) {
                h.postDelayed(() -> bekleVeAl(deneme + 1), 250);
            } else {
                duraklat();
                bitir("Kare alınamadı.");
            }
            return;
        }
        duraklat();

        final Bitmap bmp;
        try {
            Image.Plane p = img.getPlanes()[0];
            ByteBuffer buf = p.getBuffer();
            int ps = p.getPixelStride();
            int rs = p.getRowStride();
            int w = img.getWidth();
            int hh = img.getHeight();
            int pad = rs - ps * w;
            Bitmap tmp = Bitmap.createBitmap(w + pad / ps, hh, Bitmap.Config.ARGB_8888);
            tmp.copyPixelsFromBuffer(buf);
            Bitmap kes = Bitmap.createBitmap(tmp, 0, 0, w, hh);
            if (kes != tmp) tmp.recycle();
            bmp = kes;
        } catch (Exception e) {
            bitir("Görüntü işlenemedi: " + e);
            return;
        } finally {
            img.close();
        }

        if (siyahMi(bmp)) {
            bitir("Görüntü tamamen siyah geldi. Oyun ekran yakalamayı engelliyor olabilir.");
            return;
        }
        analiz(bmp);
    }

    private Bitmap kes(Bitmap b, float x0, float y0, float x1, float y1, float sx, float sy) {
        int x = Math.max(0, (int) (x0 * sx));
        int y = Math.max(0, (int) (y0 * sy));
        int w = (int) ((x1 - x0) * sx);
        int hh = (int) ((y1 - y0) * sy);
        if (x + w > b.getWidth()) w = b.getWidth() - x;
        if (y + hh > b.getHeight()) hh = b.getHeight() - y;
        if (w < 1) w = 1;
        if (hh < 1) hh = 1;
        return Bitmap.createBitmap(b, x, y, w, hh);
    }

    private int maviFark(Bitmap b) {
        int w = b.getWidth();
        int hh = b.getHeight();
        int[] px = new int[w * hh];
        b.getPixels(px, 0, w, 0, 0, w, hh);
        int[] d = new int[px.length];
        for (int i = 0; i < px.length; i++) {
            d[i] = Color.blue(px[i]) - Color.red(px[i]);
        }
        Arrays.sort(d);
        return d[d.length / 2];
    }

    private Bitmap onIsle(Bitmap b) {
        Bitmap o = Bitmap.createBitmap(b.getWidth() * 3 + 24, b.getHeight() * 3 + 24,
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(o);
        c.drawColor(Color.BLACK);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        p.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                3, 0, 0, 0, -100,
                0, 3, 0, 0, -100,
                0, 0, 3, 0, -100,
                0, 0, 0, 1, 0})));
        c.drawBitmap(b, null, new Rect(12, 12, 12 + b.getWidth() * 3, 12 + b.getHeight() * 3), p);
        return o;
    }

    private boolean siyahMi(Bitmap b) {
        for (int i = 1; i < 20; i++) {
            for (int j = 1; j < 10; j++) {
                int c = b.getPixel(b.getWidth() * i / 20, b.getHeight() * j / 10);
                if (Color.red(c) + Color.green(c) + Color.blue(c) > 30) return false;
            }
        }
        return true;
    }

    private void analiz(final Bitmap bmp) {
        try {
            if (bmp.getWidth() < bmp.getHeight()) {
                bitir("Ekran dikey görünüyor. Oyunda skor tablosu açıkken yakala.");
                return;
            }
            final float sx = bmp.getWidth() / 2400f;
            final float sy = bmp.getHeight() / 1080f;
            if (yuklemeEkraniMi(bmp, sx, sy)) {
                yuklemeAnaliz(bmp, sx, sy);
                return;
            }
            if (rec == null) {
                rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            }
            Bitmap bas = kes(bmp, 270f, 120f, 700f, 185f, sx, sy);
            rec.process(InputImage.fromBitmap(onIsle(bas), 0))
                    .addOnSuccessListener(r -> {
                        olumAnaliz(bmp, sx, sy, OlumOku.baslikMi(r.getText()));
                    })
                    .addOnFailureListener(hata -> olumAnaliz(bmp, sx, sy, false));
        } catch (Exception e) {
            bitir("Analiz hatası: " + e);
        }
    }

    private void olumAnaliz(final Bitmap bmp, final float sx, final float sy, final boolean kesin) {
        try {
            Bitmap pan = kes(bmp, 300f, 360f, 900f, 870f, sx, sy);
            Bitmap buyuk = Bitmap.createScaledBitmap(pan, pan.getWidth() * 2, pan.getHeight() * 2, true);
            rec.process(InputImage.fromBitmap(buyuk, 0))
                    .addOnSuccessListener(r -> {
                        String ham = r.getText();
                        int[] v = OlumOku.coz(ham);
                        boolean hasarYazisi = OlumOku.katla(ham).contains("hasar");
                        if (v == null || !(kesin || hasarYazisi)) {
                            if (kesin) {
                                bitir("Ölüm özeti göründü ama hasar değerleri okunamadı. Tekrar yakala.");
                            } else {
                                analizDevam(bmp, sx, sy);
                            }
                            return;
                        }
                        SharedPreferences sp = getSharedPreferences("ayar", MODE_PRIVATE);
                        OlumOku.ekle(sp, v);
                        String t = OlumOku.ozet(v);
                        String tv = OlumOku.tavsiye(OlumOku.oku(sp));
                        bitir(t + (tv.isEmpty() ? "" : "\n\n" + tv)
                                + "\n\nSonraki analiz bu ölümleri de hesaba katar.");
                    })
                    .addOnFailureListener(hata -> {
                        if (kesin) bitir("Ölüm özeti okunamadı: " + hata);
                        else analizDevam(bmp, sx, sy);
                    });
        } catch (Exception e) {
            bitir("Ölüm özeti hatası: " + e);
        }
    }

    private void analizDevam(final Bitmap bmp, final float sx, final float sy) {
        try {
            yuklemeModu = false;
            sonBmp = bmp;
            taniIs = new Thread(() -> {
                try {
                    esyaTani(bmp, sx, sy);
                } catch (Exception ignored) {
                }
            });
            taniIs.start();
            final Bitmap[] adlar = new Bitmap[10];
            int[] mavi = new int[5];

            for (int i = 0; i < 5; i++) {
                float cy = 298f + 147f * i;
                for (int takim = 0; takim < 2; takim++) {
                    int k = takim * 5 + i;
                    float nx0 = takim == 0 ? 445f : 1350f;
                    float nx1 = takim == 0 ? 650f : 1560f;
                    float ya = takim == 0 ? cy - 12f : cy - 15f;
                    adlar[k] = kes(bmp, nx0, ya, nx1, ya + 28f, sx, sy);
                    if (takim == 0) mavi[i] = maviFark(adlar[k]);
                }
            }

            int en = 0;
            for (int i = 1; i < 5; i++) if (mavi[i] > mavi[en]) en = i;
            int ikinci = -1000;
            for (int i = 0; i < 5; i++) if (i != en && mavi[i] > ikinci) ikinci = mavi[i];
            final int ben = (mavi[en] - ikinci >= 15) ? en : -1;

            if (rec == null) {
                rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            }
            final String[] ad = new String[10];
            final int[] kalan = {10};
            for (int k = 0; k < 10; k++) {
                final int kk = k;
                rec.process(InputImage.fromBitmap(onIsle(adlar[k]), 0))
                        .addOnSuccessListener(sonuc -> {
                            ad[kk] = sonuc.getText().replace("\n", " ").trim();
                        })
                        .addOnFailureListener(hata -> {
                            ad[kk] = "";
                        })
                        .addOnCompleteListener(bitti -> {
                            kalan[0]--;
                            if (kalan[0] == 0) {
                                try {
                                    if (taniIs != null) taniIs.join(2500);
                                } catch (InterruptedException ignored) {
                                }
                                analizBitti(ad, ben);
                            }
                        });
            }
        } catch (Exception e) {
            bitir("Analiz hatası: " + e);
        }
    }

    private String liste(String[] ad, int bas, int son, int ben) {
        StringBuilder sb = new StringBuilder();
        for (int i = bas; i < son; i++) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(ad[i]);
            if (i - bas == ben) sb.append(" (sen)");
        }
        return sb.toString();
    }

    private void analizBitti(final String[] ad, final int ben) {
        try {
            analizBitti2(ad, ben, yuklemeModu);
        } catch (Exception e) {
            bitir("Hata: " + e);
        }
    }

    private void analizBitti2(final String[] ad, final int ben, final boolean yukleme) {
        Pattern gecerli = Pattern.compile("[A-Za-z][A-Za-z' .&\\-]{1,}");
        int iyi = 0;
        for (int i = 0; i < 10; i++) {
            if (ad[i] == null) ad[i] = "";
            if (!yukleme) ad[i] = duzelt(ad[i]);
            if (gecerli.matcher(ad[i]).matches()) iyi++;
        }
        if (yukleme) {
            for (int i = 0; i < 10; i++) {
                if (ad[i].isEmpty()) ad[i] = "?";
            }
        }
        final String takim = liste(ad, 0, 5, ben);
        final String rakip = liste(ad, 5, 10, -1);
        final String ozet = "Takımın: " + takim + "\nRakipler: " + rakip;
        sonRakip = Arrays.copyOfRange(ad, 5, 10);

        if (iyi < (yukleme ? 6 : 8)) {
            bitir((yukleme ? "Yükleme ekranı net okunamadı. Kahramanlar görünürken tekrar yakala."
                    : "Skor tablosu net okunamadı. Skor tablosu açıkken tekrar yakala.")
                    + "\n\n" + ozet);
            return;
        }
        if (ben < 0 || !gecerli.matcher(ad[ben]).matches()) {
            bitir("Senin satırını bulamadım.\n\n" + ozet);
            return;
        }

        final String benim = ad[ben];
        if (!katalogHazir) katalogYukle();
        if (!katalogHazir) {
            bitir("Eşya verisi bulunamadı. wr_data.zip dosyasını GitHub deposuna yükleyip yeniden derle.\n\n"
                    + ozet + (katalogHata != null ? "\n(" + katalogHata + ")" : ""));
            return;
        }
        final Oneri yerel = yedekOneri(benim, Arrays.copyOfRange(ad, 5, 10));
        analizKaydet(yerel, "Yerel", ad, ben);

        SharedPreferences ayar = getSharedPreferences("ayar", MODE_PRIVATE);
        final String anahtar = ayar.getString("gemini_key", "").trim();
        if (anahtar.isEmpty()) {
            oneriCiz(ozet, yerel, "Gemini anahtarı girilmemiş, yerel öneri gösteriliyor.");
            mesgul = false;
            return;
        }
        if (System.currentTimeMillis() < kotaBitis) {
            long dk = (kotaBitis - System.currentTimeMillis()) / 60000 + 1;
            geriDonus(ozet, yerel, "Gemini ücretsiz kotası dolu görünüyor, yaklaşık " + dk
                    + " dk sonra tekrar denenecek.");
            mesgul = false;
            return;
        }
        if (sonAiOneri != null) {
            long dkEski = (System.currentTimeMillis() - sonAiZaman) / 60000;
            oneriCiz(sonAiOzet, sonAiOneri, "Önceki Gemini önerisi (" + dkEski
                    + " dk önce), yenisi bekleniyor…", true);
        } else {
            oneriCiz(ozet, yerel, "Gemini'ye soruluyor… (şimdilik yerel öneri)", true);
        }

        final String istem = "Sen Wild Rift (League of Legends mobil) uzmanısın. Oyuncunun kahramanı: "
                + benim + ". Takım arkadaşları: " + takim + ". Rakip takım: " + rakip + ".\n"
                + "Bu rakip kadroya karşı " + benim + " için build öner.\n"
                + (yukleme ? "Oyun henüz başlamadı (yükleme ekranı), oyunun ilk build'ini planla.\n" : "")
                + "Aşağıda oyunun güncel mağazasındaki eşyalar var (ad (fiyat; kategoriler): içerik). "
                + "SADECE bu listeden seç ve adı birebir aynı yaz.\n"
                + katalogMetni()
                + rakipEsyaMetni()
                + OlumOku.istem(getSharedPreferences("ayar", MODE_PRIVATE))
                + "Yanıtı SADECE şu JSON biçiminde ver, başka hiçbir şey yazma:\n"
                + "{\"build\":[{\"item\":\"listedeki eşya adı\",\"karsi\":[\"işe yaradığı rakip\"],"
                + "\"neden\":\"en çok 12 kelimelik Türkçe neden\"}],"
                + "\"alternatif\":[{\"item\":\"\",\"karsi\":[],\"neden\":\"\"}],\"ipucu\":[\"kısa Türkçe ipucu\"]}\n"
                + "build: bir çizme dahil 6 eşya, alınma sırasıyla. alternatif: 2 eşya. "
                + "karsi: eşyanın özellikle işe yaradığı rakip kahramanlar (rakip takım listesinden, "
                + "işe yaramıyorsa boş bırak). "
                + "ipucu: 2-3 madde (en tehlikeli rakip, nasıl oynanmalı).";

        final int n0 = nesil;
        new Thread(() -> {
            Oneri ai = null;
            String hata = null;
            try {
                ai = jsonOneri(gemini(anahtar, istem));
            } catch (HttpHata e) {
                if (e.kod == 0) {
                    hata = "Gemini zamanında yanıt vermedi";
                } else if (e.kod == 429) {
                    hata = "Gemini ücretsiz kotası dolu";
                } else {
                    hata = "Gemini hatası (" + e.kod + "): " + kisaMetin(e.getMessage());
                }
            } catch (Exception e) {
                hata = "Gemini cevabı kullanılamadı";
            }
            final Oneri aiF = ai;
            final String hataF = hata;
            h.post(() -> {
                if (n0 != nesil) return;
                if (aiF != null) {
                    aiF.baslik = "GEMINI ÖNERİSİ";
                    sonAiOneri = aiF;
                    sonAiOzet = ozet;
                    sonAiZaman = System.currentTimeMillis();
                    analizKaydet(aiF, "Gemini", ad, ben);
                    oneriCiz(ozet, aiF, "model: " + sonModel);
                } else {
                    geriDonus(ozet, yerel, hataF + ".");
                }
                mesgul = false;
            });
        }).start();
    }

    // ------------------------------------------------------------ yükleme ekranı

    private static final float[] YUK_X = {445f, 753f, 1062f, 1370f, 1678f};
    private static final String[][] ALIAS = {{"nunu", "nunuwillump"}, {"nunuvewillump", "nunuwillump"},
            {"willump", "nunuwillump"}, {"mundo", "drmundo"}, {"jarvan", "jarvaniv"},
            {"aurelion", "aurelionsol"}, {"tahm", "tahmkench"}, {"xin", "xinzhao"}};
    private static final String[][] GOSTERIM = {{"aurelionsol", "Aurelion Sol"}, {"chogath", "Cho'Gath"},
            {"drmundo", "Dr. Mundo"}, {"jarvaniv", "Jarvan IV"}, {"kaisa", "Kai'Sa"},
            {"khazix", "Kha'Zix"}, {"kogmaw", "Kog'Maw"}, {"leesin", "Lee Sin"},
            {"masteryi", "Master Yi"}, {"missfortune", "Miss Fortune"},
            {"nunuwillump", "Nunu & Willump"}, {"reksai", "Rek'Sai"},
            {"renataglasc", "Renata Glasc"}, {"tahmkench", "Tahm Kench"},
            {"twistedfate", "Twisted Fate"}, {"xinzhao", "Xin Zhao"}, {"velkoz", "Vel'Koz"},
            {"belveth", "Bel'Veth"}};

    private boolean yuklemeEkraniMi(Bitmap bmp, float sx, float sy) {
        int adet = 0;
        int y = Math.min(bmp.getHeight() - 1, (int) (800 * sy));
        for (float x : YUK_X) {
            boolean var = false;
            for (int dx = -4; dx <= 4 && !var; dx++) {
                int px = (int) ((x + 1f + dx) * sx);
                if (px < 0 || px >= bmp.getWidth()) continue;
                int c = bmp.getPixel(px, y);
                if (Color.red(c) > 130 && Color.green(c) < 90 && Color.blue(c) < 100) var = true;
            }
            if (var) adet++;
        }
        return adet >= 4;
    }

    private Bitmap beyazMetin(Bitmap b) {
        int w = b.getWidth();
        int hh = b.getHeight();
        Bitmap ol = Bitmap.createScaledBitmap(b, w * 3, hh * 3, true);
        int ow = ol.getWidth();
        int oh = ol.getHeight();
        int[] px = new int[ow * oh];
        ol.getPixels(px, 0, ow, 0, 0, ow, oh);
        for (int i = 0; i < px.length; i++) {
            int c = px[i];
            boolean beyaz = Color.red(c) > 190 && Color.green(c) > 190 && Color.blue(c) > 190;
            px[i] = beyaz ? Color.BLACK : Color.WHITE;
        }
        Bitmap out = Bitmap.createBitmap(ow + 24, oh + 24, Bitmap.Config.ARGB_8888);
        out.eraseColor(Color.WHITE);
        out.setPixels(px, 0, ow, 12, 12, ow, oh);
        return out;
    }

    private int altinSkoru(Bitmap b) {
        int w = b.getWidth();
        int hh = b.getHeight();
        int[] px = new int[w * hh];
        b.getPixels(px, 0, w, 0, 0, w, hh);
        int altin = 0;
        int kirmizi = 0;
        for (int c : px) {
            int r = Color.red(c);
            int g = Color.green(c);
            int bl = Color.blue(c);
            if (r > 170 && r < 225 && g > 130 && g < 190 && bl < 90 && (r - g) > 15 && (r - g) < 65) {
                altin++;
            }
            if (r > 150 && g < 100 && bl < 110) kirmizi++;
        }
        return altin - 3 * kirmizi;
    }

    private String tabloAnahtar(String a) {
        for (String[] p : ALIAS) {
            if (p[0].equals(a)) return p[1];
        }
        if (tablo.containsKey(a)) return a;
        if (a.length() < 5) return null;
        int sinir = a.length() >= 9 ? 2 : 1;
        String en = null;
        int ed = 100;
        for (String key : tablo.keySet()) {
            if (Math.abs(key.length() - a.length()) > sinir) continue;
            int d = uzaklik(a, key);
            if (d < ed) {
                ed = d;
                en = key;
            }
        }
        return (en != null && ed <= sinir) ? en : null;
    }

    private String gosterAd(String key) {
        for (String[] p : GOSTERIM) {
            if (p[0].equals(key)) return p[1];
        }
        return key.substring(0, 1).toUpperCase(Locale.ROOT) + key.substring(1);
    }

    private String sampiyonBul(String text) {
        if (text == null) return "";
        anahtarBul("x");
        String k = AdEslestir.bul(text, tablo.keySet(), ALIAS);
        return k == null ? "" : gosterAd(k);
    }

    private void yuklemeAnaliz(final Bitmap bmp, final float sx, final float sy) {
        yuklemeModu = true;
        getSharedPreferences("ayar", MODE_PRIVATE).edit().remove("olum").apply();
        rakipEsyaId = new String[5][6];
        rakipZayifId = null;
        sonEnId = null;
        sonSkor = null;
        sonBmp = bmp;
        final Bitmap[] kirp = new Bitmap[10];
        int[] skor = new int[5];
        for (int i = 0; i < 5; i++) {
            float x0 = YUK_X[i] + 2f;
            float x1 = YUK_X[i] + 274f;
            kirp[i] = kes(bmp, x0, 296f, x1, 372f, sx, sy);
            kirp[5 + i] = kes(bmp, x0, 846f, x1, 912f, sx, sy);
            skor[i] = altinSkoru(kes(bmp, x0 + 2f, 372f, x1, 398f, sx, sy));
        }
        int en = 0;
        for (int i = 1; i < 5; i++) {
            if (skor[i] > skor[en]) en = i;
        }
        final int ben = skor[en] >= 5 ? en : -1;

        if (rec == null) {
            rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        }
        final String[] ad = new String[10];
        final int[] kalan = {10};
        for (int k = 0; k < 10; k++) {
            final int kk = k;
            final Bitmap kr = kirp[k];
            rec.process(InputImage.fromBitmap(beyazMetin(kr), 0))
                    .addOnSuccessListener(sonuc -> {
                        ad[kk] = sampiyonBul(sonuc.getText());
                    })
                    .addOnFailureListener(hata -> {
                        ad[kk] = "";
                    })
                    .addOnCompleteListener(bitti -> {
                        if (ad[kk] != null && !ad[kk].isEmpty()) {
                            yukBitir(ad, kalan, ben);
                            return;
                        }
                        rec.process(InputImage.fromBitmap(onIsle(kr), 0))
                                .addOnSuccessListener(sonuc2 -> {
                                    ad[kk] = sampiyonBul(sonuc2.getText());
                                })
                                .addOnFailureListener(hata2 -> {
                                    ad[kk] = "";
                                })
                                .addOnCompleteListener(bitti2 -> yukBitir(ad, kalan, ben));
                    });
        }
    }

    private void yukBitir(String[] ad, int[] kalan, int ben) {
        kalan[0]--;
        if (kalan[0] == 0) analizBitti(ad, ben);
    }

    // ------------------------------------------------------------ sıfırlama ve kayıt

    private void sifirla(boolean tam) {
        h.removeCallbacksAndMessages(null);
        nesil++;
        mesgul = false;
        sonHata = null;
        kotaBitis = 0;
        try {
            if (rec != null) rec.close();
        } catch (Exception ignored) {
        }
        rec = null;
        if (tam) {
            tamYenidenBaslat();
            return;
        }
        try {
            if (vd != null) vd.setSurface(null);
            if (reader != null) reader.close();
            DisplayMetrics dm = olcu();
            rw = dm.widthPixels;
            rh = dm.heightPixels;
            rdpi = dm.densityDpi;
            reader = ImageReader.newInstance(rw, rh, PixelFormat.RGBA_8888, 2);
            if (vd != null) vd.resize(rw, rh, rdpi);
        } catch (Exception e) {
            Toast.makeText(this, "Sıfırlanamadı, tam yeniden başlatılıyor", Toast.LENGTH_LONG).show();
            tamYenidenBaslat();
            return;
        }
        if (bubble != null) bubble.setVisibility(View.VISIBLE);
        rozetAyarla(0);
        gosterMetin("Sıfırlandı. Yeniden yakalayabilirsin.", 0);
        Toast.makeText(this, "Sıfırlandı", Toast.LENGTH_SHORT).show();
    }

    private void tamYenidenBaslat() {
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.putExtra("otomatik", true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        } catch (Exception ignored) {
        }
        kapat();
    }

    private void geriDonus(String ozet, Oneri yerel, String not) {
        if (sonAiOneri != null) {
            oneriCiz(sonAiOzet, sonAiOneri, not + " Önceki Gemini önerisi gösteriliyor.");
        } else {
            oneriCiz(ozet, yerel, not + " Yerel öneri gösteriliyor.");
        }
    }

    private JSONArray oneriDizi(List<String[]> l) throws Exception {
        JSONArray a = new JSONArray();
        for (String[] e : l) {
            Esya x = esyaBul(e[0]);
            JSONObject o = new JSONObject();
            o.put("item", x != null ? x.ad : e[0]);
            o.put("karsi", e[1]);
            o.put("neden", e[2]);
            a.put(o);
        }
        return a;
    }

    private void analizKaydet(Oneri o, String kaynak, String[] ad, int ben) {
        try {
            JSONObject j = new JSONObject();
            j.put("zaman", System.currentTimeMillis());
            j.put("kaynak", kaynak);
            j.put("model", sonModel == null ? "" : sonModel);
            j.put("yukleme", yuklemeModu);
            j.put("ben", ben >= 0 ? ad[ben] : "");
            JSONArray t = new JSONArray();
            JSONArray r = new JSONArray();
            for (int i = 0; i < 5; i++) t.put(ad[i]);
            for (int i = 5; i < 10; i++) r.put(ad[i]);
            j.put("takim", t);
            j.put("rakip", r);
            JSONObject p = new JSONObject();
            p.put("ap", sonAp);
            p.put("ad", sonAd);
            p.put("tank", sonTank);
            p.put("suik", sonSuik);
            p.put("iyi", sonIyi);
            p.put("sinif", sonSinif);
            p.put("hasar", sonHasar);
            j.put("profil", p);
            j.put("build", oneriDizi(o.build));
            j.put("alt", oneriDizi(o.alt));
            JSONArray ip = new JSONArray();
            for (String s : o.ipucu) ip.put(s);
            j.put("ipucu", ip);
            SharedPreferences sp = getSharedPreferences("ayar", MODE_PRIVATE);
            JSONArray ol = OlumOku.oku(sp);
            if (ol.length() > 0) j.put("olum", ol);
            sp.edit().putString("son_analiz", j.toString()).apply();
            Gecmis.ekle(sp, j);
        } catch (Exception ignored) {
        }
    }

    private String kisaMetin(String govde) {
        if (govde == null) return "";
        String m = kisa(govde);
        return m.length() > 160 ? m.substring(0, 160) : m;
    }

    // ------------------------------------------------------------------ Gemini

    private String karsiOku(JSONObject x) {
        StringBuilder sb = new StringBuilder();
        JSONArray a = x.optJSONArray("karsi");
        if (a != null) {
            for (int i = 0; i < a.length(); i++) {
                String t = a.optString(i).trim();
                if (t.isEmpty()) continue;
                if (sb.length() > 0) sb.append(", ");
                sb.append(t);
            }
        } else {
            sb.append(x.optString("karsi").trim());
        }
        return sb.toString();
    }

    private Oneri jsonOneri(String ham) throws Exception {
        String t = ham.trim();
        int a = t.indexOf('{');
        int b = t.lastIndexOf('}');
        if (a < 0 || b < a) throw new Exception("JSON yok");
        JSONObject j = new JSONObject(t.substring(a, b + 1));
        Oneri o = new Oneri();
        Set<String> gorulen = new HashSet<>();
        JSONArray bl = j.optJSONArray("build");
        if (bl != null) {
            for (int i = 0; i < bl.length(); i++) {
                JSONObject x = bl.getJSONObject(i);
                Esya e = esyaBul(x.optString("item"));
                if (e == null || yokMu(e.ad) || !gorulen.add(e.id)) continue;
                o.build.add(new String[]{e.ad, karsiOku(x), x.optString("neden")});
            }
        }
        JSONArray al = j.optJSONArray("alternatif");
        if (al != null) {
            for (int i = 0; i < al.length(); i++) {
                JSONObject x = al.getJSONObject(i);
                Esya e = esyaBul(x.optString("item"));
                if (e == null || yokMu(e.ad) || !gorulen.add(e.id)) continue;
                o.alt.add(new String[]{e.ad, karsiOku(x), x.optString("neden")});
            }
        }
        JSONArray ip = j.optJSONArray("ipucu");
        if (ip != null) {
            for (int i = 0; i < ip.length(); i++) {
                String s2 = ip.optString(i).trim();
                if (!s2.isEmpty()) o.ipucu.add(s2);
            }
        }
        if (o.build.size() < 3) throw new Exception("Listede olmayan eşyalar önerildi");
        return o;
    }

    private String dene(String anahtar, String model, String istem) throws Exception {
        for (int deneme = 0; deneme < 2; deneme++) {
            try {
                return uret(anahtar, model, istem);
            } catch (HttpHata e) {
                sonHata = e;
                if (e.kod == 503 || e.kod == 500) {
                    if (deneme == 0) {
                        Thread.sleep(2000);
                        continue;
                    }
                    return null;
                }
                if (e.kod == 404 || e.kod == 403 || e.kod == 429) return null;
                throw e;
            } catch (java.net.SocketTimeoutException e) {
                sonHata = new HttpHata(0, "Zaman aşımı: " + model);
                return null;
            }
        }
        return null;
    }

    private String gemini(String anahtar, String istem) throws Exception {
        sonHata = null;
        sonModel = null;
        final long bitis = System.currentTimeMillis() + 85000;
        SharedPreferences ayar = getSharedPreferences("ayar", MODE_PRIVATE);
        String kayitli = ayar.getString("model", null);
        int denenen = 0;
        int kota = 0;
        if (kayitli != null) {
            denenen++;
            String c = dene(anahtar, kayitli, istem);
            if (c != null) {
                sonModel = kayitli;
                return c;
            }
            if (sonHata != null && sonHata.kod == 429) kota++;
        }
        int sayac = 0;
        for (String m : modelListesi(anahtar)) {
            if (m.equals(kayitli)) continue;
            if (sayac++ >= 6 || System.currentTimeMillis() > bitis) break;
            denenen++;
            String c = dene(anahtar, m, istem);
            if (c != null) {
                sonModel = m;
                ayar.edit().putString("model", m).apply();
                return c;
            }
            if (sonHata != null && sonHata.kod == 429) kota++;
        }
        if (denenen > 0 && kota == denenen) {
            kotaBitis = System.currentTimeMillis() + 10 * 60 * 1000L;
        }
        if (sonHata != null) throw sonHata;
        throw new Exception("Uygun Flash modeli bulunamadı");
    }

    private String kisa(String govde) {
        try {
            return new JSONObject(govde).getJSONObject("error").getString("message");
        } catch (Exception e) {
            return govde;
        }
    }

    private List<String> modelListesi(String anahtar) throws Exception {
        String yanit = http("GET", ADRES + "?pageSize=200", anahtar, null);
        JSONArray arr = new JSONObject(yanit).getJSONArray("models");
        Pattern p = Pattern.compile("^models/gemini-(\\d+)(?:\\.(\\d+))?-flash(-lite)?$");
        final List<int[]> surum = new ArrayList<>();
        final List<String> isim = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject m = arr.getJSONObject(i);
            String ad = m.optString("name");
            Matcher mm = p.matcher(ad);
            if (!mm.matches()) continue;
            JSONArray yontem = m.optJSONArray("supportedGenerationMethods");
            boolean tamam = false;
            if (yontem != null) {
                for (int j = 0; j < yontem.length(); j++) {
                    if ("generateContent".equals(yontem.optString(j))) tamam = true;
                }
            }
            if (!tamam) continue;
            int bas = Integer.parseInt(mm.group(1));
            int alt = mm.group(2) == null ? 0 : Integer.parseInt(mm.group(2));
            surum.add(new int[]{mm.group(3) == null ? 0 : 1, bas, alt});
            isim.add(ad.substring("models/".length()));
        }
        List<Integer> sira = new ArrayList<>();
        for (int i = 0; i < isim.size(); i++) sira.add(i);
        Collections.sort(sira, (a, b) -> {
            int[] x = surum.get(a);
            int[] y = surum.get(b);
            if (x[0] != y[0]) return x[0] - y[0];
            if (x[1] != y[1]) return y[1] - x[1];
            return y[2] - x[2];
        });
        List<String> sonuc = new ArrayList<>();
        for (int i : sira) sonuc.add(isim.get(i));
        return sonuc;
    }

    private String uret(String anahtar, String model, String istem) throws Exception {
        JSONObject parca = new JSONObject().put("text", istem);
        JSONObject icerikJ = new JSONObject().put("parts", new JSONArray().put(parca));
        JSONObject govde = new JSONObject()
                .put("contents", new JSONArray().put(icerikJ))
                .put("generationConfig", new JSONObject().put("responseMimeType", "application/json"));
        String yanit = http("POST", ADRES + "/" + model + ":generateContent", anahtar, govde.toString());
        JSONArray adaylar = new JSONObject(yanit).optJSONArray("candidates");
        if (adaylar == null || adaylar.length() == 0) {
            throw new Exception("Boş yanıt geldi (içerik engellenmiş olabilir).");
        }
        JSONArray parts = adaylar.getJSONObject(0).getJSONObject("content").getJSONArray("parts");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            sb.append(parts.getJSONObject(i).optString("text"));
        }
        return sb.toString();
    }

    private String http(String yontem, String adres, String anahtar, String govde) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(adres).openConnection();
        c.setRequestMethod(yontem);
        c.setConnectTimeout(10000);
        c.setReadTimeout(30000);
        if (anahtar != null) c.setRequestProperty("x-goog-api-key", anahtar);
        if (govde != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            OutputStream os = c.getOutputStream();
            os.write(govde.getBytes("UTF-8"));
            os.close();
        }
        int kod = c.getResponseCode();
        InputStream is = kod >= 400 ? c.getErrorStream() : c.getInputStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String satir;
            while ((satir = br.readLine()) != null) sb.append(satir).append('\n');
            br.close();
        }
        c.disconnect();
        if (kod >= 400) throw new HttpHata(kod, sb.toString());
        return sb.toString();
    }

    // ------------------------------------------------------------ Wild Rift eşya kataloğu

    private static final String[][] ENTR = {
            {"Mercury's Treads", "Merkür’ün Adımları"},
            {"Plated Steelcaps", "Çelik Kaplamalı Çizme"},
            {"Sorcerer's Shoes", "Mana Çizmesi"},
            {"Berserker's Greaves", "Savaşçı Çizmeleri"},
            {"Ionian Boots of Lucidity", "Ionia Çizmeleri"},
            {"Dynamism Boots", "Dinamiklik Çizmesi"},
            {"Sunfire Aegis", "Günateşi Kalkanı"},
            {"Frozen Heart", "Donmuş Yürek"},
            {"Thornmail", "Çivili Zırh"},
            {"Randuin's Omen", "Randuin’in Alameti"},
            {"Gargoyle Stoneplate", "Gargoyl Taşzırhı"},
            {"Warmog's Armor", "Warmog’un Zırhı"},
            {"Force of Nature", "Doğanın Kudreti"},
            {"Banshee's Veil", "Banshee’nin Duvağı"},
            {"Maw of Malmortius", "Malmortius’un Ağzı"},
            {"Trinity Force", "Üçlü Kuvvet"},
            {"Sterak's Gage", "Sterak’ın Güvencesi"},
            {"Black Cleaver", "Kara Balta"},
            {"Death's Dance", "Ölümün Dansı"},
            {"Guardian Angel", "Koruyucu Melek"},
            {"Duskblade of Draktharr", "Drakthar’ın Gece Kılıcı"},
            {"Youmuu's Ghostblade", "Youmuu’nun Hayaletkılıcı"},
            {"Serylda's Grudge", "Serylda’nın Garezi"},
            {"Edge of Night", "Gecenin Kıyısı"},
            {"Luden's Tempest", "Luden’in Feryadı"},
            {"Rabadon's Deathcap", "Rabadon’un Şapkası"},
            {"Zhonya's Hourglass", "Zhonya’nın Kumsaati"},
            {"Void Staff", "Hiçlik Değneği"},
            {"Morellonomicon", "Morellonomikon"},
            {"Infinity Edge", "Ebedi Kılıç"},
            {"Phantom Dancer", "Hayalet Dansçı"},
            {"Bloodthirster", "Kanasusamış"},
            {"Runaan's Hurricane", "Runaan’ın Kasırgası"},
            {"Lord Dominik's Regards", "Dominik Efendi’nin Hürmetleri"},
            {"Mortal Reminder", "Fani Hatıratı"},
            {"Shurelya's Battlesong", "Shurelya’nın Savaş Şarkısı"},
            {"Ardent Censer", "Kızgın Buhurdanlık"},
            {"Locket of the Iron Solari", "Demir Solari’nin Broşu"},
            {"Mikael's Blessing", "Mikael’in Lütfu"},
            {"Knight's Vow", "Şövalyenin Adağı"}
    };

    static class Esya {
        String id, ad, icerik, tur, nk;
        int fiyat, bay;
        final List<String> kat = new ArrayList<>();
        Bitmap ikon;
        float[] oz;
    }

    private final List<Esya> katalog = new ArrayList<>();
    private final Map<String, Esya> katalogAd = new HashMap<>();
    private final Map<String, Esya> katalogId = new HashMap<>();
    private volatile boolean katalogHazir = false;
    private volatile String katalogHata = null;

    private String norm(String s) {
        if (s == null) return "";
        String t = s.replace('İ', 'i').replace('I', 'i').replace('ı', 'i')
                .replace('Ş', 's').replace('ş', 's').replace('Ğ', 'g').replace('ğ', 'g')
                .replace('Ü', 'u').replace('ü', 'u').replace('Ö', 'o').replace('ö', 'o')
                .replace('Ç', 'c').replace('ç', 'c').replace('Â', 'a').replace('â', 'a')
                .replace('Î', 'i').replace('î', 'i').replace('Û', 'u').replace('û', 'u');
        return t.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private int uzaklik(String a, String b) {
        int[] p = new int[b.length() + 1];
        int[] c = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) p[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            c[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int m = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                c[j] = Math.min(Math.min(c[j - 1] + 1, p[j] + 1), p[j - 1] + m);
            }
            int[] t = p;
            p = c;
            c = t;
        }
        return p[b.length()];
    }

    private String akimOku(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
        String satir;
        while ((satir = br.readLine()) != null) sb.append(satir).append('\n');
        br.close();
        return sb.toString();
    }

    private synchronized void katalogYukle() {
        if (katalogHazir) return;
        try {
            InputStream is = getAssets().open("items.json");
            JSONArray arr = new JSONArray(akimOku(is));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Esya e = new Esya();
                e.id = o.getString("id");
                e.ad = o.getString("ad");
                e.fiyat = o.optInt("fiyat");
                e.tur = o.optString("tur");
                e.icerik = o.optString("icerik");
                e.bay = o.optInt("bay");
                JSONArray k = o.optJSONArray("kat");
                if (k != null) {
                    for (int q = 0; q < k.length(); q++) {
                        String kk = k.optString(q);
                        if (!kk.isEmpty() && !e.kat.contains(kk)) e.kat.add(kk);
                    }
                }
                try {
                    InputStream ii = getAssets().open("icons/" + e.id + ".png");
                    e.ikon = BitmapFactory.decodeStream(ii);
                    ii.close();
                } catch (Exception ignored) {
                }
                if (e.ikon != null) e.oz = ozellik(e.ikon, 0f, 0f, 1f, 1f, null);
                e.nk = norm(e.ad);
                katalog.add(e);
                katalogAd.put(e.nk, e);
                katalogId.put(e.id, e);
            }
            katalogHazir = !katalog.isEmpty();
        } catch (Exception ex) {
            katalogHata = String.valueOf(ex);
        }
    }

    private Esya esyaBul(String ad) {
        if (ad == null || !katalogHazir) return null;
        String k = norm(ad.replaceAll("\\(.*?\\)", "").trim());
        if (k.length() < 3) return null;
        Esya e = katalogAd.get(k);
        if (e != null) return e;
        for (String[] p : ENTR) {
            if (norm(p[0]).equals(k)) {
                e = katalogAd.get(norm(p[1]));
                if (e != null) return e;
            }
        }
        Esya en = null;
        int ed = 100;
        for (Esya x : katalog) {
            int d = uzaklik(k, x.nk);
            if (d < ed) {
                ed = d;
                en = x;
            }
        }
        if (en != null && ed <= Math.max(2, k.length() / 6)) return en;
        return null;
    }

    private String turAdi(String t) {
        switch (t) {
            case "T":
                return "Temel";
            case "O":
                return "Orta aşama";
            case "G":
                return "Geliştirilmiş";
            case "C":
                return "Çizme";
            default:
                return "Destek başlangıç";
        }
    }

    private String katalogMetni() {
        StringBuilder sb = new StringBuilder();
        for (Esya e : katalog) {
            if (!(e.tur.equals("G") || e.tur.equals("C"))) continue;
            if (yokMu(e.ad)) continue;
            sb.append("- ").append(e.ad).append(" (").append(e.fiyat).append("; ")
                    .append(String.join("/", e.kat)).append("): ");
            String ic = e.icerik;
            if (ic.length() > 90) ic = ic.substring(0, 90);
            sb.append(ic).append('\n');
        }
        return sb.toString();
    }

    // ----------------------------------------------- rakip eşyalarını ikonla tanıma

    private float[] ozellik(Bitmap src, float fx0, float fy0, float fx1, float fy1, float[] stdCikis) {
        int w = src.getWidth();
        int hh = src.getHeight();
        int x0 = Math.round(w * fx0);
        int y0 = Math.round(hh * fy0);
        int cw = Math.max(1, Math.round(w * (fx1 - fx0)));
        int ch = Math.max(1, Math.round(hh * (fy1 - fy0)));
        if (x0 + cw > w) cw = w - x0;
        if (y0 + ch > hh) ch = hh - y0;
        if (cw < 1 || ch < 1) return null;
        Bitmap k = Bitmap.createBitmap(src, x0, y0, cw, ch);
        Bitmap ks = Bitmap.createScaledBitmap(k, N, N, true);
        int[] px = new int[N * N];
        ks.getPixels(px, 0, N, 0, 0, N, N);
        float[] v = new float[N * N];
        float m = 0;
        for (int i = 0; i < v.length; i++) {
            int c = px[i];
            v[i] = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c);
            m += v[i];
        }
        m /= v.length;
        float ss = 0;
        for (int i = 0; i < v.length; i++) {
            v[i] -= m;
            ss += v[i] * v[i];
        }
        if (stdCikis != null) stdCikis[0] = (float) Math.sqrt(ss / v.length);
        float nrm = (float) Math.sqrt(ss);
        if (nrm < 1e-3f) return null;
        for (int i = 0; i < v.length; i++) v[i] /= nrm;
        return v;
    }

    /** Boş slotlar çok sönük ve düzgündür (en parlak %5 piksel < ~45, sapma < ~10). */
    private boolean slotDolu(Bitmap bmp, float cx, float cy, float sx, float sy) {
        Bitmap k = kes(bmp, cx - 17f, cy - 17f, cx + 17f, cy + 17f, sx, sy);
        int w = k.getWidth();
        int h = k.getHeight();
        int[] px = new int[w * h];
        k.getPixels(px, 0, w, 0, 0, w, h);
        int[] hist = new int[256];
        double m = 0;
        for (int c : px) {
            int l = Math.round(0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c));
            hist[Math.min(255, l)]++;
            m += l;
        }
        m /= px.length;
        double v = 0;
        for (int c : px) {
            double l = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c);
            v += (l - m) * (l - m);
        }
        double sd = Math.sqrt(v / px.length);
        int hedef = (int) (px.length * 0.05);
        int say = 0;
        int p95 = 0;
        for (int l = 255; l >= 0; l--) {
            say += hist[l];
            if (say >= hedef) {
                p95 = l;
                break;
            }
        }
        return p95 >= 60 && sd >= 12;
    }

    private void esyaTani(Bitmap bmp, float sx, float sy) {
        String[][] sonuc = new String[5][6];
        String[][] enIdler = new String[5][6];
        float[][] skorlar = new float[5][6];
        String[][] zayif = new String[5][6];
        if (katalogHazir && katalog.size() >= 30) {
            float[] sd = new float[1];
            int[] oft = {-4, 0, 4};
            for (int i = 0; i < 5; i++) {
                float icy = 326f + 146.5f * i;
                for (int s = 0; s < 6; s++) {
                    float icx = 1638f + 52f * s;
                    String enId = null;
                    float en = -1f;
                    boolean dolu = false;
                    if (!slotDolu(bmp, icx, icy, sx, sy)) continue;
                    for (int oy : oft) {
                        for (int ox : oft) {
                            Bitmap slot = kes(bmp, icx - 23f + ox, icy - 23f + oy,
                                    icx + 23f + ox, icy + 23f + oy, sx, sy);
                            float[] v = ozellik(slot, 0.164f, 0.026f, 0.836f, 0.71f, sd);
                            if (v == null || sd[0] < 6f) continue;
                            dolu = true;
                            for (Esya e : katalog) {
                                float[] t = e.oz;
                                if (t == null) continue;
                                float d = 0;
                                for (int k = 0; k < t.length; k++) d += t[k] * v[k];
                                if (d > en) {
                                    en = d;
                                    enId = e.id;
                                }
                            }
                        }
                    }
                    if (dolu && enId != null) {
                        enIdler[i][s] = enId;
                        skorlar[i][s] = en;
                        if (en >= ESIK) {
                            sonuc[i][s] = enId;
                        } else if (en >= 0.42f) {
                            zayif[i][s] = enId;
                        }
                    }
                }
            }
        }
        sonEnId = enIdler;
        sonSkor = skorlar;
        rakipZayifId = zayif;
        rakipEsyaId = sonuc;
    }

    private String kaydet(Bitmap b) throws Exception {
        String ad = "wr_kontrol_" + System.currentTimeMillis() + ".jpg";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, ad);
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/WRBalon");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            OutputStream os = getContentResolver().openOutputStream(uri);
            b.compress(Bitmap.CompressFormat.JPEG, 95, os);
            os.close();
            return "Pictures/WRBalon/" + ad;
        } else {
            File dir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            File f = new File(dir, ad);
            FileOutputStream os = new FileOutputStream(f);
            b.compress(Bitmap.CompressFormat.JPEG, 95, os);
            os.close();
            return f.getAbsolutePath();
        }
    }

    private void kontrolGorseli() {
        final Bitmap bmp = sonBmp;
        final String[][] idler = sonEnId;
        final float[][] skor = sonSkor;
        if (bmp == null || idler == null || skor == null) {
            Toast.makeText(this, "Önce bir yakalama yap", Toast.LENGTH_SHORT).show();
            return;
        }
        new Thread(() -> {
            String sonuc;
            try {
                float sx = bmp.getWidth() / 2400f;
                float sy = bmp.getHeight() / 1080f;
                Bitmap sayfa = Bitmap.createBitmap(640, 5 * 150, Bitmap.Config.ARGB_8888);
                Canvas cv = new Canvas(sayfa);
                cv.drawColor(Color.BLACK);
                Paint pt = new Paint(Paint.FILTER_BITMAP_FLAG);
                Paint yz = new Paint(Paint.ANTI_ALIAS_FLAG);
                yz.setColor(Color.WHITE);
                yz.setTextSize(18f);
                for (int i = 0; i < 5; i++) {
                    for (int s = 0; s < 6; s++) {
                        float icx = 1638f + 52f * s;
                        float icy = 326f + 146.5f * i;
                        Bitmap slot = kes(bmp, icx - 23f, icy - 23f, icx + 23f, icy + 23f, sx, sy);
                        cv.drawBitmap(slot, null,
                                new Rect(s * 105, i * 150, s * 105 + 96, i * 150 + 96), pt);
                        String id = idler[i][s];
                        Esya e = id == null ? null : katalogId.get(id);
                        if (e != null && e.ikon != null) {
                            cv.drawBitmap(e.ikon, null, new Rect(s * 105, i * 150 + 98,
                                    s * 105 + 46, i * 150 + 144), pt);
                            cv.drawText(String.format(Locale.US, "%.2f", skor[i][s]),
                                    s * 105 + 50, i * 150 + 126, yz);
                        }
                    }
                }
                sonuc = kaydet(sayfa);
            } catch (Exception e) {
                sonuc = "hata: " + e;
            }
            final String m = sonuc;
            h.post(() -> Toast.makeText(this, "Kontrol görseli: " + m, Toast.LENGTH_LONG).show());
        }).start();
    }

    private void rakipEsyaBolumu() {
        if (sonRakip == null || rakipEsyaId == null || yuklemeModu) return;
        icerik.addView(bolum("RAKİP EŞYALARI (DENEYSEL OKUMA)"));
        icerik.addView(metinView("İkona dokun: eşya bilgisi açılır. Soluk ikonlar emin olmadığı eşleşmeler.",
                0xFF6B7785, 10.5f, false));
        final LinearLayout detay = new LinearLayout(this);
        detay.setOrientation(LinearLayout.VERTICAL);
        detay.setPadding(dp(10), dp(8), dp(10), dp(8));
        GradientDrawable dg = new GradientDrawable();
        dg.setColor(0xFF0E1E36);
        dg.setCornerRadius(dp(4));
        dg.setStroke(dp(1), ALTIN);
        detay.setBackground(dg);
        detay.setVisibility(View.GONE);
        icerik.addView(detay);
        final int[] secilen = {-1};
        for (int i = 0; i < 5 && i < sonRakip.length; i++) {
            LinearLayout satir = new LinearLayout(this);
            satir.setOrientation(LinearLayout.HORIZONTAL);
            satir.setGravity(Gravity.CENTER_VERTICAL);
            satir.setPadding(0, dp(2), 0, dp(2));
            satir.addView(metinView(sonRakip[i], 0xFFB8C0CC, 11.5f, false),
                    new LinearLayout.LayoutParams(dp(82), ViewGroup.LayoutParams.WRAP_CONTENT));
            int adet = 0;
            if (rakipEsyaId[i] != null) {
                for (int sl = 0; sl < rakipEsyaId[i].length; sl++) {
                    String id = rakipEsyaId[i][sl];
                    boolean zayifMi = false;
                    if (id == null && rakipZayifId != null && rakipZayifId[i] != null) {
                        id = rakipZayifId[i][sl];
                        zayifMi = id != null;
                    }
                    if (id == null) continue;
                    Esya e = katalogId.get(id);
                    if (e == null || e.ikon == null) continue;
                    ImageView iv = new ImageView(this);
                    iv.setImageBitmap(e.ikon);
                    if (zayifMi) iv.setAlpha(0.4f);
                    final int satirNo = i;
                    final int slotNo = sl;
                    final boolean zf = zayifMi;
                    final Esya ef = e;
                    iv.setOnClickListener(v -> {
                        int anahtarNo = satirNo * 10 + slotNo;
                        if (detay.getVisibility() == View.VISIBLE && secilen[0] == anahtarNo) {
                            detay.setVisibility(View.GONE);
                            secilen[0] = -1;
                            return;
                        }
                        secilen[0] = anahtarNo;
                        detay.removeAllViews();
                        float sk = (sonSkor != null && sonSkor[satirNo] != null)
                                ? sonSkor[satirNo][slotNo] : 0f;
                        detay.addView(metinView(sonRakip[satirNo] + " · eşleşme %"
                                + Math.round(sk * 100) + (zf ? " (emin değil)" : ""),
                                0xFF8FA0B3, 10.5f, false));
                        detay.addView(esyaSatiri(0, ef.ad, "", ""));
                        detay.setVisibility(View.VISIBLE);
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(28), dp(28));
                    lp.rightMargin = dp(3);
                    satir.addView(iv, lp);
                    adet++;
                }
            }
            if (adet == 0) satir.addView(metinView("tanınamadı", 0xFF6B7785, 11f, false));
            icerik.addView(satir);
        }
    }

    private String rakipEsyaMetni() {
        if (rakipEsyaId == null || sonRakip == null || !katalogHazir) return "";
        StringBuilder sb = new StringBuilder();
        int toplam = 0;
        for (int i = 0; i < 5 && i < sonRakip.length; i++) {
            StringBuilder sx = new StringBuilder();
            if (rakipEsyaId[i] != null) {
                for (String id : rakipEsyaId[i]) {
                    if (id == null) continue;
                    Esya e = katalogId.get(id);
                    if (e == null) continue;
                    if (sx.length() > 0) sx.append(", ");
                    sx.append(e.ad);
                    toplam++;
                }
            }
            if (sx.length() > 0) sb.append(sonRakip[i]).append(": ").append(sx).append("; ");
        }
        if (toplam < 3) return "";
        return "Rakiplerin şu an ekranda okunan eşyaları (okuma hatalı olabilir): " + sb
                + "\nRakiplerin zaten aldığı eşyalara göre karşı önlem seç.\n";
    }

    private String duzelt(String ad) {
        String k = anahtarBul(ad);
        String n = norm(ad);
        if (k != null && n.length() == ad.length() && n.length() > k.length() && n.startsWith(k)) {
            return ad.substring(0, k.length());
        }
        return ad;
    }

    // ------------------------------------------------- yapay zekasız yerel öneri

    private String anahtarBul(String ad) {
        if (tablo.isEmpty()) {
            for (String s : TABLO.split(",")) {
                String[] x = s.split(":");
                if (x.length == 3) tablo.put(x[0], new String[]{x[1], x[2]});
            }
        }
        String k = norm(ad);
        if (k.isEmpty()) return null;
        if (tablo.containsKey(k)) return k;
        String enKey = null;
        int en = 100;
        for (String key : tablo.keySet()) {
            int d = uzaklik(k, key);
            if (d < en && d <= Math.max(1, key.length() / 5)) {
                en = d;
                enKey = key;
            }
        }
        return enKey;
    }

    private void oncele(List<String> l, String x, int idx) {
        l.remove(x);
        l.add(Math.min(idx, l.size()), x);
    }

    private String nedenYaz(String it, double ap, double ad, int tank, int iyi) {
        String t = "Genel olarak güçlü seçim";
        for (String[] e : NEDEN_TABLO) {
            if (e[0].equals(it)) {
                t = e[1];
                break;
            }
        }
        String k = "," + it + ",";
        if (GRUP_BUYU.contains(k)) t += " · rakipte " + Math.round(ap) + " büyü hasarlı";
        if (GRUP_ZIRH.contains(k)) t += " · rakipte " + Math.round(ad) + " fiziksel hasarlı";
        if (GRUP_TANK.contains(k) && tank > 0) t += " · rakipte " + tank + " tank";
        if (GRUP_IYILESME.contains(k) && iyi > 0) t += " · iyileşme azaltır";
        return t;
    }

    private void ekleTekil(List<String> hedef, List<String> kaynak) {
        for (String x : kaynak) {
            if (!hedef.contains(x)) hedef.add(x);
        }
    }

    private String karsiYaz(String it, List<String> apN, List<String> adN, List<String> tankN,
                            List<String> suikN, List<String> iyiN) {
        String k = "," + it + ",";
        List<String> sonuc = new ArrayList<>();
        if (GRUP_BUYU.contains(k)) ekleTekil(sonuc, apN);
        if (GRUP_ZIRH.contains(k)) ekleTekil(sonuc, adN);
        if (GRUP_TANK.contains(k)) ekleTekil(sonuc, tankN);
        if (GRUP_IYILESME.contains(k)) ekleTekil(sonuc, iyiN);
        if (",Zhonya's Hourglass,Guardian Angel,Edge of Night,".contains(k)) ekleTekil(sonuc, suikN);
        return String.join(", ", sonuc);
    }

    private Oneri yedekOneri(String benim, String[] rakip) {
        String bk = anahtarBul(benim);
        String[] bi = bk == null ? null : tablo.get(bk);
        String dmg = bi == null ? "P" : bi[0];
        String cls = bi == null ? "F" : bi[1];

        double ap = 0, ad = 0;
        int tank = 0, suik = 0, iyi = 0;
        int zirhEsya = 0, mrEsya = 0, vamp = 0, okunan = 0;
        List<String> apN = new ArrayList<>();
        List<String> adN = new ArrayList<>();
        List<String> tankN = new ArrayList<>();
        List<String> suikN = new ArrayList<>();
        List<String> iyiN = new ArrayList<>();
        for (int j = 0; j < rakip.length; j++) {
            String rk = anahtarBul(rakip[j]);
            String[] b = rk == null ? null : tablo.get(rk);
            int cad = 0, cap = 0;
            if (rakipEsyaId != null && j < rakipEsyaId.length && rakipEsyaId[j] != null) {
                for (String eid : rakipEsyaId[j]) {
                    if (eid == null) continue;
                    Esya ee = katalogId.get(eid);
                    if (ee == null) continue;
                    int bay = ee.bay;
                    okunan++;
                    if ((bay & 1) != 0) cad++;
                    if ((bay & 2) != 0) cap++;
                    if ((bay & 4) != 0) zirhEsya++;
                    if ((bay & 8) != 0) mrEsya++;
                    if ((bay & 32) != 0) vamp++;
                }
            }
            String tip = b == null ? "X" : b[0];
            if (cad + cap >= 2) tip = cap > cad ? "M" : (cad > cap ? "P" : "X");
            if (tip.equals("M")) {
                ap += 1;
            } else if (tip.equals("P")) {
                ad += 1;
            } else {
                ap += 0.5;
                ad += 0.5;
            }
            if (!tip.equals("P")) apN.add(rakip[j]);
            if (!tip.equals("M")) adN.add(rakip[j]);
            if (b != null) {
                if (b[1].equals("T")) {
                    tank++;
                    tankN.add(rakip[j]);
                }
                if (b[1].equals("A")) {
                    suik++;
                    suikN.add(rakip[j]);
                }
            }
            if (rk != null && IYILESTIREN.contains("," + rk + ",")) {
                iyi++;
                iyiN.add(rakip[j]);
            }
        }
        if (vamp >= 2) iyi++;

        double[] op = OlumOku.pay(OlumOku.oku(getSharedPreferences("ayar", MODE_PRIVATE)));
        if (op != null) {
            ap += 3 * op[1];
            ad += 3 * op[0];
        }
        boolean apAgir = ap >= ad;
        List<String> cek = new ArrayList<>();
        String bot;
        if (cls.equals("T")) {
            bot = apAgir ? "Mercury's Treads" : "Plated Steelcaps";
            if (apAgir) {
                Collections.addAll(cek, "Sunfire Aegis", "Spirit Visage", "Force of Nature",
                        "Abyssal Mask", "Banshee's Veil", "Warmog's Armor");
            } else {
                Collections.addAll(cek, "Sunfire Aegis", "Frozen Heart", "Thornmail",
                        "Randuin's Omen", "Gargoyle Stoneplate", "Warmog's Armor");
            }
            if (iyi > 0) oncele(cek, "Thornmail", 2);
        } else if (cls.equals("S")) {
            bot = "Ionian Boots of Lucidity";
            Collections.addAll(cek, "Shurelya's Battlesong", "Redemption", "Ardent Censer",
                    "Locket of the Iron Solari", "Mikael's Blessing", "Knight's Vow");
        } else if (dmg.equals("M")) {
            bot = "Sorcerer's Shoes";
            Collections.addAll(cek, "Luden's Tempest", "Rabadon's Deathcap", "Zhonya's Hourglass",
                    "Void Staff", "Morellonomicon", "Banshee's Veil");
            if (suik > 0 || ad >= 3) oncele(cek, "Zhonya's Hourglass", 1);
            if (tank >= 2) oncele(cek, "Void Staff", 2);
            if (iyi > 0) oncele(cek, "Morellonomicon", 2);
            if (ap >= 3) oncele(cek, "Banshee's Veil", 3);
        } else if (cls.equals("C")) {
            bot = "Berserker's Greaves";
            Collections.addAll(cek, "Infinity Edge", "Phantom Dancer", "Bloodthirster",
                    "Runaan's Hurricane", "Lord Dominik's Regards", "Guardian Angel");
            if (tank >= 2) oncele(cek, "Lord Dominik's Regards", 1);
            if (iyi > 0) oncele(cek, "Mortal Reminder", 2);
            if (suik >= 2) oncele(cek, "Guardian Angel", 3);
        } else if (cls.equals("A")) {
            bot = ad >= 3 ? "Plated Steelcaps" : (ap >= 3 ? "Mercury's Treads" : "Dynamism Boots");
            Collections.addAll(cek, "Duskblade of Draktharr", "Youmuu's Ghostblade",
                    "Serylda's Grudge", "Edge of Night", "Guardian Angel", "Death's Dance");
            if (tank >= 2) oncele(cek, "Black Cleaver", 2);
        } else {
            bot = ad >= 3 ? "Plated Steelcaps" : (ap >= 3 ? "Mercury's Treads" : "Ionian Boots of Lucidity");
            Collections.addAll(cek, "Trinity Force", "Sterak's Gage", "Black Cleaver",
                    "Death's Dance", apAgir ? "Maw of Malmortius" : "Randuin's Omen", "Guardian Angel");
        }

        if (zirhEsya >= 4 && !dmg.equals("M") && !cls.equals("T") && !cls.equals("S")) {
            if (cls.equals("C")) {
                oncele(cek, "Lord Dominik's Regards", 1);
            } else if (cls.equals("A")) {
                oncele(cek, "Serylda's Grudge", 1);
            } else {
                oncele(cek, "Black Cleaver", 1);
            }
        }
        if (mrEsya >= 4 && dmg.equals("M") && !cls.equals("S")) oncele(cek, "Void Staff", 1);

        cek.removeIf(x -> esyaBul(x) == null || yokMu(x));
        if (esyaBul(bot) == null || yokMu(bot)) bot = "Ionian Boots of Lucidity";
        if (esyaBul(bot) == null || yokMu(bot)) bot = null;

        sonAp = ap;
        sonAd = ad;
        sonTank = tank;
        sonSuik = suik;
        sonIyi = iyi;
        sonSinif = cls;
        sonHasar = dmg;

        Oneri o = new Oneri();
        o.baslik = "YEREL ÖNERİ (AI'SIZ)";
        if (bot != null) {
            o.build.add(new String[]{bot, karsiYaz(bot, apN, adN, tankN, suikN, iyiN),
                    nedenYaz(bot, ap, ad, tank, iyi)});
        }
        for (int i = 0; i < 5 && i < cek.size(); i++) {
            String it = cek.get(i);
            o.build.add(new String[]{it, karsiYaz(it, apN, adN, tankN, suikN, iyiN),
                    nedenYaz(it, ap, ad, tank, iyi)});
        }
        for (int i = 5; i < cek.size() && i < 7; i++) {
            String it = cek.get(i);
            o.alt.add(new String[]{it, karsiYaz(it, apN, adN, tankN, suikN, iyiN),
                    nedenYaz(it, ap, ad, tank, iyi)});
        }
        o.ipucu.add("Rakip hasarı tahminen " + Math.round(ap) + " büyü / " + Math.round(ad)
                + " fiziksel kahraman.");
        if (okunan >= 3) {
            o.ipucu.add("Rakip eşyaları (deneysel okuma): " + zirhEsya + " zırh, " + mrEsya
                    + " büyü direnci, " + vamp + " can çalma eşyası.");
        }
        if (zirhEsya >= 3) o.ipucu.add("UYARI: Rakipte çok zırh eşyası (" + zirhEsya + "), zırh delme al.");
        if (mrEsya >= 3) o.ipucu.add("UYARI: Rakipte çok büyü direnci (" + mrEsya + "), büyü delme al.");
        if (vamp >= 2) o.ipucu.add("UYARI: Rakipte can çalma eşyası (" + vamp + "), ağır yaralama al.");
        if (suik > 0) o.ipucu.add("Rakipte " + suik + " suikastçı var, tek başına dolaşma.");
        if (iyi > 0) o.ipucu.add("İyileşen rakip var, iyileşme azaltan eşya önemli.");
        if (bk == null) o.ipucu.add("Kahramanın tabloda yok, genel dövüşçü build'i gösterildi.");
        o.ipucu.add("Bu öneri genel kurallara dayanır, kahramana özel değildir.");
        return o;
    }

    @Override
    public void onDestroy() {
        calisiyor = false;
        h.removeCallbacks(guvenlik);
        sonBmp = null;
        try {
            SharedPreferences p = getSharedPreferences("ayar", MODE_PRIVATE);
            int onceki = p.getInt("dnd_onceki", -1);
            if (onceki >= 0) {
                NotificationManager nm = getSystemService(NotificationManager.class);
                if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                    nm.setInterruptionFilter(onceki);
                }
                p.edit().remove("dnd_onceki").apply();
            }
        } catch (Exception ignored) {
        }
        try {
            if (panel != null) wm.removeView(panel);
        } catch (Exception ignored) {
        }
        panel = null;
        try {
            if (bubble != null) wm.removeView(bubble);
        } catch (Exception ignored) {
        }
        bubble = null;
        try {
            if (rec != null) rec.close();
        } catch (Exception ignored) {
        }
        rec = null;
        try {
            if (vd != null) vd.release();
        } catch (Exception ignored) {
        }
        vd = null;
        try {
            if (reader != null) reader.close();
        } catch (Exception ignored) {
        }
        reader = null;
        try {
            if (proj != null) {
                MediaProjection p = proj;
                proj = null;
                p.stop();
            }
        } catch (Exception ignored) {
        }
        super.onDestroy();
    }
}
