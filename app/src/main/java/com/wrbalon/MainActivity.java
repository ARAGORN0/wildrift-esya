package com.wrbalon;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int ISTEK = 100;
    private static final int ARKA = 0xFF010A13;
    private static final int PANEL = 0xFF091428;
    private static final int PANEL2 = 0xFF0E1E36;
    private static final int ALTIN = 0xFFC8AA6E;
    private static final int ALTIN_ACIK = 0xFFF0E6D2;
    private static final int ALTIN_KOYU = 0xFF785A28;
    private static final int TEAL = 0xFF0AC8B9;
    private static final int GRI = 0xFF8FA0B3;
    private static final int KIRMIZI = 0xFFE74C3C;
    private static final String[] KATEGORILER = {"Tümü", "Favoriler", "Dövüşçü", "Suikastçı",
            "Nişancı", "Büyü", "Savunma", "Destek", "Çizme"};

    private SharedPreferences ayar;
    private FrameLayout govde;
    private final TextView[] sekme = new TextView[5];
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean oyunuAc = false;
    private static final String[] OYUN_PAKETLERI = {"com.riotgames.league.wildrift",
            "com.riotgames.league.wildrifttw", "com.riotgames.league.wildriftvn",
            "com.tencent.lolm"};
    private int secili = 0;

    private List<Katalog.Item> tum = new ArrayList<>();
    private final List<Katalog.Item> gorunen = new ArrayList<>();
    private final Set<String> acik = new HashSet<>();
    private final List<TextView> cipler = new ArrayList<>();
    private String arama = "";
    private String kategori = "Tümü";
    private BaseAdapter adaptor;
    private TextView sayac;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ayar = getSharedPreferences("ayar", MODE_PRIVATE);
        getWindow().setStatusBarColor(ARKA);
        getWindow().setNavigationBarColor(ARKA);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }

        LinearLayout kok = new LinearLayout(this);
        kok.setOrientation(LinearLayout.VERTICAL);
        kok.setBackgroundColor(ARKA);
        kok.addView(ustBaslik());
        govde = new FrameLayout(this);
        kok.addView(govde, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        kok.addView(altCubuk());
        setContentView(kok);
        goster(0);
        otomatikKontrol();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ayar.contains("dnd_onceki") && !BalonService.calisiyor) dndGeriAl();
        if (govde != null && (secili == 0 || secili == 2 || secili == 3)) goster(secili);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        otomatikKontrol();
    }

    private void otomatikKontrol() {
        if (getIntent().getBooleanExtra("otomatik", false)) {
            getIntent().removeExtra("otomatik");
            baslat(true);
        }
    }

    // ------------------------------------------------------------ yardımcılar

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView yazi(String t, int renk, float sp, boolean kalin) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextColor(renk);
        v.setTextSize(sp);
        if (kalin) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private GradientDrawable cerceve(int dolgu, int cizgi, int yaricap, int kalinlik) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(dolgu);
        d.setCornerRadius(dp(yaricap));
        if (kalinlik > 0) d.setStroke(dp(kalinlik), cizgi);
        return d;
    }

    private LinearLayout dikey() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout kart() {
        LinearLayout l = dikey();
        l.setPadding(dp(14), dp(12), dp(14), dp(14));
        l.setBackground(cerceve(PANEL, ALTIN_KOYU, 4, 1));
        return l;
    }

    private LinearLayout.LayoutParams ustBosluk(int dpDeger) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(dpDeger);
        return lp;
    }

    private TextView dugme(String t, boolean birincil) {
        TextView v = yazi(t, birincil ? ARKA : ALTIN, 15, true);
        v.setGravity(Gravity.CENTER);
        v.setLetterSpacing(0.08f);
        v.setPadding(dp(12), dp(13), dp(12), dp(13));
        if (birincil) {
            v.setBackground(cerceve(ALTIN, ALTIN_ACIK, 3, 1));
        } else {
            v.setBackground(cerceve(0x00000000, ALTIN, 3, 1));
        }
        v.setClickable(true);
        return v;
    }

    private View ustBaslik() {
        LinearLayout l = dikey();
        l.setPadding(dp(18), dp(14), dp(18), dp(10));
        l.setBackgroundColor(PANEL);
        TextView t = yazi("WR BALON", ALTIN, 24, true);
        t.setLetterSpacing(0.18f);
        l.addView(t);
        l.addView(yazi("Wild Rift eşya asistanı", GRI, 12, false));
        LinearLayout kap = dikey();
        kap.addView(l);
        View cizgi = new View(this);
        cizgi.setBackgroundColor(ALTIN_KOYU);
        kap.addView(cizgi, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return kap;
    }

    private View altCubuk() {
        LinearLayout kap = dikey();
        View cizgi = new View(this);
        cizgi.setBackgroundColor(ALTIN_KOYU);
        kap.addView(cizgi, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        LinearLayout satir = new LinearLayout(this);
        satir.setOrientation(LinearLayout.HORIZONTAL);
        satir.setBackgroundColor(PANEL);
        String[] adlar = {"BAŞLAT", "EŞYALAR", "REHBER", "OPTİMİZE", "AYARLAR"};
        for (int i = 0; i < 5; i++) {
            final int k = i;
            TextView t = yazi(adlar[i], GRI, 10.5f, true);
            t.setGravity(Gravity.CENTER);
            t.setLetterSpacing(0.05f);
            t.setPadding(0, dp(14), 0, dp(14));
            t.setOnClickListener(v -> goster(k));
            sekme[i] = t;
            satir.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        kap.addView(satir);
        return kap;
    }

    private void goster(int i) {
        secili = i;
        for (int k = 0; k < 5; k++) {
            sekme[k].setTextColor(k == i ? ALTIN : GRI);
            sekme[k].setBackgroundColor(k == i ? PANEL2 : PANEL);
        }
        govde.removeAllViews();
        View v = i == 0 ? baslatSayfasi() : (i == 1 ? esyaSayfasi()
                : (i == 2 ? rehberSayfasi() : (i == 3 ? optimizeSayfasi() : ayarSayfasi())));
        govde.addView(v, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    // ------------------------------------------------------------ BAŞLAT

    private View durumSatiri(String etiket, String durum, boolean tamam, String butonYazi,
                             View.OnClickListener tik) {
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.HORIZONTAL);
        s.setGravity(Gravity.CENTER_VERTICAL);
        s.setPadding(0, dp(8), 0, dp(4));
        View nokta = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(tamam ? TEAL : KIRMIZI);
        nokta.setBackground(g);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(dp(10), dp(10));
        np.rightMargin = dp(10);
        s.addView(nokta, np);
        LinearLayout metin = dikey();
        metin.addView(yazi(etiket, ALTIN_ACIK, 14, true));
        metin.addView(yazi(durum, GRI, 12, false));
        s.addView(metin, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (butonYazi != null) {
            TextView b = yazi(butonYazi, ALTIN, 12, true);
            b.setPadding(dp(12), dp(7), dp(12), dp(7));
            b.setBackground(cerceve(0x00000000, ALTIN, 3, 1));
            b.setOnClickListener(tik);
            s.addView(b);
        }
        return s;
    }

    private View baslatSayfasi() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = dikey();
        l.setPadding(dp(16), dp(14), dp(16), dp(20));
        sv.addView(l);

        LinearLayout k1 = kart();
        k1.addView(yazi("HAZIRLIK", ALTIN, 12, true));
        boolean izin = Settings.canDrawOverlays(this);
        k1.addView(durumSatiri("Üstte gösterme izni", izin ? "Verildi" : "Gerekli", izin,
                izin ? null : "VER", v -> startActivity(new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())))));
        boolean anahtar = !ayar.getString("gemini_key", "").trim().isEmpty();
        k1.addView(durumSatiri("Gemini anahtarı",
                anahtar ? "Kayıtlı" : "Yok (isteğe bağlı, yerel öneri çalışır)", anahtar,
                anahtar ? null : "EKLE", v -> goster(4)));
        int adet = Katalog.yukle(this).size();
        k1.addView(durumSatiri("Eşya verisi",
                adet > 0 ? adet + " eşya yüklü" : "Yok (wr_data.zip'i depoya yükle)", adet > 0,
                null, null));
        l.addView(k1);

        TextView basla = dugme("BALONU BAŞLAT", true);
        basla.setOnClickListener(v -> baslat());
        l.addView(basla, ustBosluk(16));
        TextView kapat = dugme("BALONU KAPAT", false);
        kapat.setOnClickListener(v -> balonuDurdur());
        l.addView(kapat, ustBosluk(10));

        LinearLayout k2 = kart();
        k2.addView(yazi("NASIL KULLANILIR", ALTIN, 12, true));
        k2.addView(yazi("1. Maç yüklenirken kahramanlar görününce balona uzun bas: "
                + "seni tanır ve ilk build'i hemen önerir.\n"
                + "2. Oyunda skor tablosunu açıp balona uzun bas: rakip eşyalarına göre günceller.\n"
                + "3. Balonun köşesinde nokta çıkınca dokun: turuncu bekliyor, yeşil hazır.\n"
                + "4. Rakip eşya ikonlarına dokununca bilgisi açılır, tekrar dokununca kapanır.\n"
                + "5. Bir şey takılırsa panelde Sıfırla'ya bas (uzun basarsan tam yeniden başlatır).\n"
                + "6. REHBER sekmesi her önerinin nedenini ve kime karşı olduğunu anlatır.\n\n"
                + "İpucu: Hızlı ayarlar panelinde kalem simgesinden \"WR Balon\" "
                + "kutucuğunu ekleyerek oyundan çıkmadan başlatabilirsin.", ALTIN_ACIK, 13, false));
        l.addView(k2, ustBosluk(16));
        return sv;
    }

    private void baslat() {
        baslat(false);
    }

    private void baslat(boolean hizli) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Önce üstte gösterme iznini ver", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        if (ayar.getBoolean("oto_temizle", true) || oyunuAc) {
            temizleBaslat(this::projeksiyonIste, hizli);
        } else {
            projeksiyonIste();
        }
    }

    private void projeksiyonIste() {
        try {
            MediaProjectionManager m =
                    (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(m.createScreenCaptureIntent(), ISTEK);
        } catch (Exception e) {
            Toast.makeText(this, "Ekran yakalama başlatılamadı", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != ISTEK) return;
        if (resultCode == RESULT_OK && data != null) {
            if (ayar.getBoolean("dnd_oyun", false)) dndAc();
            Intent i = new Intent(this, BalonService.class);
            i.putExtra("code", resultCode);
            i.putExtra("data", data);
            startForegroundService(i);
            if (oyunuAc) {
                oyunuAc = false;
                oyunuBaslat();
            }
            finish();
        } else {
            oyunuAc = false;
            Toast.makeText(this, "Ekran yakalama izni verilmedi", Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------ REHBER

    private TextView chip(String t, int bg, int fg) {
        TextView c = yazi(t, fg, 12, true);
        c.setPadding(dp(10), dp(5), dp(10), dp(5));
        c.setBackground(cerceve(bg, bg, 12, 1));
        return c;
    }

    private View chipSatiri(List<String> adlar, String sen) {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        for (String a : adlar) {
            boolean ben = a.equals(sen);
            TextView c = chip(a, ben ? ALTIN : PANEL2, ben ? ARKA : ALTIN_ACIK);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(6);
            l.addView(c, lp);
        }
        hs.addView(l);
        return hs;
    }

    private int vurguRengi(Katalog.Item it) {
        if (it == null) return ALTIN;
        if (it.kat.contains("Çizme")) return 0xFF8FA0B3;
        if (it.kat.contains("Savunma")) return 0xFF4A90E2;
        if (it.kat.contains("Büyü")) return 0xFF9B59B6;
        if (it.kat.contains("Nişancı") || it.kat.contains("Dövüşçü")
                || it.kat.contains("Suikastçı")) {
            return 0xFFE67E22;
        }
        return ALTIN;
    }

    private String magazaYeri(Katalog.Item it) {
        if (it.tur.equals("C")) return "Çizme";
        if (it.tur.equals("D")) return "Destek başlangıç";
        return String.join(", ", it.kat) + " · " + Katalog.turAdi(it.tur);
    }

    private View planKarti(int sira, String ad, String karsi, String neden) {
        Katalog.Item it = Katalog.bul(this, ad);
        int renk = vurguRengi(it);
        LinearLayout kart = new LinearLayout(this);
        kart.setOrientation(LinearLayout.HORIZONTAL);
        kart.setPadding(dp(10), dp(10), dp(10), dp(10));
        kart.setBackground(cerceve(PANEL, renk, 4, 1));

        TextView no = yazi(sira > 0 ? String.valueOf(sira) : "•", renk, 22, true);
        no.setGravity(Gravity.CENTER);
        kart.addView(no, new LinearLayout.LayoutParams(dp(26), ViewGroup.LayoutParams.WRAP_CONTENT));

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(dp(2), dp(2), dp(2), dp(2));
        iv.setBackground(cerceve(0xFF0B1118, renk, 4, 1));
        if (it != null && it.ikon != null) iv.setImageBitmap(it.ikon);
        kart.addView(iv, new LinearLayout.LayoutParams(dp(54), dp(54)));

        LinearLayout metin = dikey();
        metin.setPadding(dp(10), 0, 0, 0);
        metin.addView(yazi(it != null ? it.ad : ad, ALTIN_ACIK, 15, true));
        if (it != null) {
            metin.addView(yazi(it.fiyat + " altın · Mağaza: " + magazaYeri(it), ALTIN, 11.5f, false));
        }
        if (it != null && it.icerik != null && !it.icerik.trim().isEmpty()) {
            TextView v = yazi(it.icerik.trim(), GRI, 11.5f, false);
            v.setPadding(0, dp(4), 0, 0);
            metin.addView(v);
        }
        if (neden != null && !neden.trim().isEmpty()) {
            TextView n = yazi("Neden: " + neden.trim(), ALTIN_ACIK, 12.5f, false);
            n.setPadding(0, dp(4), 0, 0);
            metin.addView(n);
        }
        if (karsi != null && !karsi.trim().isEmpty()) {
            TextView k = yazi("Kime karşı: " + karsi.trim(), TEAL, 12.5f, true);
            k.setPadding(0, dp(3), 0, 0);
            metin.addView(k);
        }
        kart.addView(metin, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return kart;
    }

    private View hasarCubugu(double ap, double ad) {
        LinearLayout kap = dikey();
        double toplam = Math.max(0.1, ap + ad);
        int yuzde = (int) Math.round(ap * 100.0 / toplam);
        LinearLayout cubuk = new LinearLayout(this);
        cubuk.setOrientation(LinearLayout.HORIZONTAL);
        View a = new View(this);
        a.setBackgroundColor(0xFF9B59B6);
        View b = new View(this);
        b.setBackgroundColor(0xFFE67E22);
        cubuk.addView(a, new LinearLayout.LayoutParams(0, dp(12), (float) Math.max(0.05, ap)));
        cubuk.addView(b, new LinearLayout.LayoutParams(0, dp(12), (float) Math.max(0.05, ad)));
        kap.addView(cubuk);
        TextView t = yazi("Büyü hasarı ≈ %" + yuzde + "   ·   Fiziksel hasar ≈ %" + (100 - yuzde),
                GRI, 12, false);
        t.setPadding(0, dp(4), 0, 0);
        kap.addView(t);
        return kap;
    }

    private String mantikMetni(JSONObject p) {
        double ap = p.optDouble("ap");
        double ad = p.optDouble("ad");
        int tank = p.optInt("tank");
        int suik = p.optInt("suik");
        int iyi = p.optInt("iyi");
        String sinif = p.optString("sinif");
        StringBuilder sb = new StringBuilder();
        if (ap >= ad * 1.5 && ap >= 2) {
            sb.append("• Rakipte büyü hasarı ağır basıyor: büyü direnci öncelikli, çizmeyi de buna göre seç.\n");
        } else if (ad >= ap * 1.5 && ad >= 2) {
            sb.append("• Rakipte fiziksel hasar ağır basıyor: zırh öncelikli, çizmeyi de buna göre seç.\n");
        } else {
            sb.append("• Hasar karışık: tek bir direnç yerine ikisini dengeli tut, önce en çok vuran rakibe odaklan.\n");
        }
        if (tank >= 2) {
            sb.append("• Rakipte " + tank + " tank var: zırh/büyü delme ve yüzde hasar eşyaları değerli.\n");
        }
        if (suik >= 1) {
            sb.append("• Rakipte " + suik + " suikastçı var: kısa süre koruyan veya ölümden döndüren eşyalar işe yarar.\n");
        }
        if (iyi >= 1) {
            sb.append("• İyileşen rakip var: iyileşme azaltan eşya bir noktada şart.\n");
        }
        switch (sinif) {
            case "T":
                sb.append("• Tank olarak önce can ve direnç, hasar eşyaları sonra gelir.\n");
                break;
            case "F":
                sb.append("• Dövüşçü hem hasar hem dayanıklılık ister: çekirdek hasar eşyası + rakibe göre savunma.\n");
                break;
            case "A":
                sb.append("• Suikastçı hızlı hasar ve delme ister; yakalanırsan kurtarıcı eşya al.\n");
                break;
            case "C":
                sb.append("• Nişancı saldırı hızı ve kritik ister, ama ölmemek için bir kurtarıcı eşya şart.\n");
                break;
            case "S":
                sb.append("• Destek takıma fayda sağlayan eşyalar alır, hasarı önceliklendirme.\n");
                break;
            default:
                sb.append("• Büyücü büyü gücü ve yetenek hızı ister; yakalanma riskine karşı kurtarıcı eşya ekle.\n");
        }
        return sb.toString().trim();
    }

    private View dersKarti(String baslik, String metin, String ornek, int renk) {
        LinearLayout k = dikey();
        k.setPadding(dp(14), dp(12), dp(14), dp(14));
        k.setBackground(cerceve(PANEL, ALTIN_KOYU, 4, 1));
        LinearLayout ust = new LinearLayout(this);
        ust.setOrientation(LinearLayout.HORIZONTAL);
        ust.setGravity(Gravity.CENTER_VERTICAL);
        View bar = new View(this);
        bar.setBackgroundColor(renk);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(4), dp(22));
        bp.rightMargin = dp(10);
        ust.addView(bar, bp);
        ust.addView(yazi(baslik, ALTIN_ACIK, 15, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Katalog.Item it = ornek == null ? null : Katalog.bul(this, ornek);
        if (it != null && it.ikon != null) {
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(it.ikon);
            ust.addView(iv, new LinearLayout.LayoutParams(dp(34), dp(34)));
        }
        k.addView(ust);
        TextView m = yazi(metin, GRI, 12.5f, false);
        m.setPadding(0, dp(8), 0, 0);
        k.addView(m);
        if (it != null) {
            TextView o = yazi("Örnek eşya: " + it.ad, ALTIN, 11.5f, true);
            o.setPadding(0, dp(6), 0, 0);
            k.addView(o);
        }
        return k;
    }

    private void analizCiz(LinearLayout l, JSONObject j) throws Exception {
        long dk = (System.currentTimeMillis() - j.optLong("zaman")) / 60000;
        LinearLayout k0 = kart();
        k0.addView(yazi("SON ANALİZ", ALTIN, 12, true));
        String model = j.optString("model");
        k0.addView(yazi(j.optString("kaynak") + (model.isEmpty() ? "" : " · " + model)
                + " · " + (dk < 1 ? "az önce" : dk + " dk önce")
                + (j.optBoolean("yukleme") ? " · yükleme ekranı" : ""), GRI, 12, false));
        l.addView(k0);

        String sen = j.optString("ben");
        List<String> takim = new ArrayList<>();
        List<String> rakip = new ArrayList<>();
        JSONArray ta = j.optJSONArray("takim");
        JSONArray ra = j.optJSONArray("rakip");
        for (int i = 0; ta != null && i < ta.length(); i++) takim.add(ta.optString(i));
        for (int i = 0; ra != null && i < ra.length(); i++) rakip.add(ra.optString(i));
        LinearLayout k1 = kart();
        k1.addView(yazi("TAKIMLAR", ALTIN, 12, true));
        TextView t1 = yazi("Senin takımın" + (sen.isEmpty() ? "" : " (sen: " + sen + ")"),
                GRI, 12, false);
        t1.setPadding(0, dp(6), 0, dp(4));
        k1.addView(t1);
        k1.addView(chipSatiri(takim, sen));
        TextView t2 = yazi("Rakipler", GRI, 12, false);
        t2.setPadding(0, dp(10), 0, dp(4));
        k1.addView(t2);
        k1.addView(chipSatiri(rakip, ""));
        l.addView(k1, ustBosluk(12));

        JSONObject p = j.optJSONObject("profil");
        if (p != null) {
            LinearLayout k2 = kart();
            k2.addView(yazi("RAKİP PROFİLİ", ALTIN, 12, true));
            View bar = hasarCubugu(p.optDouble("ap"), p.optDouble("ad"));
            k2.addView(bar, ustBosluk(8));
            LinearLayout cs = new LinearLayout(this);
            cs.setOrientation(LinearLayout.HORIZONTAL);
            cs.setPadding(0, dp(8), 0, 0);
            String[][] cipVeri = {{"Tank", String.valueOf(p.optInt("tank"))},
                    {"Suikastçı", String.valueOf(p.optInt("suik"))},
                    {"İyileşen", String.valueOf(p.optInt("iyi"))}};
            for (String[] c : cipVeri) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = dp(6);
                cs.addView(chip(c[0] + ": " + c[1], PANEL2, ALTIN_ACIK), lp);
            }
            k2.addView(cs);
            l.addView(k2, ustBosluk(12));

            LinearLayout k3 = kart();
            k3.addView(yazi("NEDEN BU PLAN?", ALTIN, 12, true));
            TextView mt = yazi(mantikMetni(p), ALTIN_ACIK, 13, false);
            mt.setPadding(0, dp(6), 0, 0);
            k3.addView(mt);
            l.addView(k3, ustBosluk(12));
        }

        JSONArray b = j.optJSONArray("build");
        if (b != null && b.length() > 0) {
            TextView bh = yazi("ÖNERİLEN BUILD (SIRASIYLA)", ALTIN, 12, true);
            bh.setPadding(dp(2), dp(16), 0, dp(6));
            l.addView(bh);
            for (int i = 0; i < b.length(); i++) {
                JSONObject o = b.getJSONObject(i);
                l.addView(planKarti(i + 1, o.optString("item"), o.optString("karsi"),
                        o.optString("neden")), ustBosluk(8));
            }
        }
        JSONArray alt = j.optJSONArray("alt");
        if (alt != null && alt.length() > 0) {
            TextView ah = yazi("ALTERNATİFLER", ALTIN, 12, true);
            ah.setPadding(dp(2), dp(16), 0, dp(6));
            l.addView(ah);
            for (int i = 0; i < alt.length(); i++) {
                JSONObject o = alt.getJSONObject(i);
                l.addView(planKarti(0, o.optString("item"), o.optString("karsi"),
                        o.optString("neden")), ustBosluk(8));
            }
        }
        JSONArray ip = j.optJSONArray("ipucu");
        if (ip != null && ip.length() > 0) {
            LinearLayout k4 = kart();
            k4.addView(yazi("İPUÇLARI", ALTIN, 12, true));
            for (int i = 0; i < ip.length(); i++) {
                TextView t = yazi("• " + ip.optString(i), ALTIN_ACIK, 13, false);
                t.setPadding(0, dp(6), 0, 0);
                k4.addView(t);
            }
            l.addView(k4, ustBosluk(12));
        }
    
        JSONArray ol = j.optJSONArray("olum");
        if (ol != null && ol.length() > 0) {
            TextView oh = yazi("ÖLÜM ÖZETLERİ (" + ol.length() + ")", ALTIN, 12, true);
            oh.setPadding(dp(2), dp(18), 0, dp(6));
            l.addView(oh);
            LinearLayout ok = kart();
            double f = 0, bu = 0, g = 0;
            for (int i = 0; i < ol.length(); i++) {
                JSONObject o = ol.optJSONObject(i);
                if (o == null) continue;
                f += o.optInt("fiz");
                bu += o.optInt("buyu");
                g += o.optInt("gercek");
                TextView t = yazi((i + 1) + ". ölüm: fiziksel " + o.optInt("fiz") + " · büyü "
                        + o.optInt("buyu") + " · gerçek " + o.optInt("gercek")
                        + " (toplam " + o.optInt("toplam") + ")", GRI, 12.5f, false);
                t.setPadding(0, dp(2), 0, dp(2));
                ok.addView(t);
            }
            double top = f + bu + g;
            if (top > 0) {
                TextView t = yazi("Toplam dağılım: fiziksel %" + Math.round(100 * f / top)
                        + " · büyü %" + Math.round(100 * bu / top)
                        + " · gerçek %" + Math.round(100 * g / top), ALTIN_ACIK, 13, true);
                t.setPadding(0, dp(6), 0, 0);
                ok.addView(t);
                TextView tv = yazi(OlumOku.tavsiye(ol), TEAL, 12.5f, false);
                tv.setPadding(0, dp(4), 0, 0);
                ok.addView(tv);
            }
            l.addView(ok, ustBosluk(8));
        }
    }

    private void gecmisBolumu(LinearLayout l) {
        JSONArray g = Gecmis.oku(ayar);
        if (g.length() == 0) return;
        TextView gh = yazi("SON " + g.length() + " OYUN", ALTIN, 12, true);
        gh.setPadding(dp(2), dp(22), 0, dp(6));
        l.addView(gh);
        for (int i = 0; i < g.length(); i++) {
            final JSONObject o = g.optJSONObject(i);
            if (o == null) continue;
            long dk = (System.currentTimeMillis() - o.optLong("zaman")) / 60000;
            String zaman = dk < 1 ? "az önce" : dk < 60 ? dk + " dk önce"
                    : dk < 1440 ? (dk / 60) + " sa önce" : (dk / 1440) + " gün önce";
            String sen = o.optString("ben");
            StringBuilder rk = new StringBuilder();
            JSONArray ra = o.optJSONArray("rakip");
            for (int q = 0; ra != null && q < ra.length(); q++) {
                if (q > 0) rk.append(", ");
                rk.append(ra.optString(q));
            }
            LinearLayout satir = dikey();
            satir.setPadding(dp(12), dp(10), dp(12), dp(10));
            satir.setBackground(cerceve(PANEL, ALTIN_KOYU, 4, 1));
            satir.addView(yazi((sen.isEmpty() ? "Oyun" : sen) + " · " + zaman
                    + (o.optBoolean("yukleme") ? " · yükleme" : ""), ALTIN_ACIK, 14, true));
            TextView rt = yazi("Rakip: " + rk, GRI, 12, false);
            rt.setPadding(0, dp(3), 0, 0);
            satir.addView(rt);
            JSONArray b = o.optJSONArray("build");
            if (b != null && b.length() > 0) {
                StringBuilder bs = new StringBuilder();
                for (int q = 0; q < b.length(); q++) {
                    if (q > 0) bs.append(" › ");
                    bs.append(b.optJSONObject(q).optString("item"));
                }
                TextView bt = yazi(bs.toString(), TEAL, 12, false);
                bt.setPadding(0, dp(3), 0, 0);
                satir.addView(bt);
            }
            satir.setOnClickListener(v -> {
                try {
                    ScrollView sv2 = new ScrollView(this);
                    sv2.setBackgroundColor(ARKA);
                    LinearLayout l2 = dikey();
                    l2.setPadding(dp(14), dp(12), dp(14), dp(16));
                    sv2.addView(l2);
                    analizCiz(l2, o);
                    new AlertDialog.Builder(this).setView(sv2)
                            .setPositiveButton("Kapat", null).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Kayıt açılamadı", Toast.LENGTH_SHORT).show();
                }
            });
            l.addView(satir, ustBosluk(8));
        }
    }

    private View rehberSayfasi() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = dikey();
        l.setPadding(dp(16), dp(14), dp(16), dp(24));
        sv.addView(l);

        JSONObject j = null;
        try {
            String ham = ayar.getString("son_analiz", "");
            if (!ham.isEmpty()) j = new JSONObject(ham);
        } catch (Exception ignored) {
        }

        if (j == null) {
            LinearLayout k = kart();
            k.addView(yazi("HENÜZ ANALİZ YOK", ALTIN, 12, true));
            k.addView(yazi("Oyunda (yükleme ekranında ya da skor tablosunda) balona uzun bas. "
                    + "Öneri gelince burada neden bu eşyaları aldığını ve kime karşı işe "
                    + "yaradığını görsel olarak anlatırım.", ALTIN_ACIK, 13, false));
            l.addView(k);
        } else {
            try {
                analizCiz(l, j);
            } catch (Exception e) {
                LinearLayout k = kart();
                k.addView(yazi("Analiz okunamadı, yeni bir yakalama yap.", ALTIN_ACIK, 13, false));
                l.addView(k, ustBosluk(12));
            }
        }

        gecmisBolumu(l);

        TextView dh = yazi("KISA DERS: EŞYA MANTIĞI", ALTIN, 12, true);
        dh.setPadding(dp(2), dp(22), 0, dp(6));
        l.addView(dh);
        l.addView(yazi("Genel oyun bilgisi. Sayılar Wild Rift'te biraz farklı olabilir, mantık aynıdır.",
                GRI, 11.5f, false));
        l.addView(dersKarti("Zırh ve büyü direnci",
                "Zırh fiziksel hasarı, büyü direnci büyü hasarını azaltır. Gelen hasar kabaca "
                        + "100 / (100 + direnç) ile çarpılır: 100 direnç yaklaşık yarı hasar demektir. "
                        + "Rakip ağırlıklı hangi hasarı veriyorsa o direnci al.",
                "Donmuş Yürek", 0xFF4A90E2), ustBosluk(8));
        l.addView(dersKarti("Delme: zırh ve büyü azaltma",
                "Rakibin direncinin bir kısmını yok sayar. Rakipte çok tank ve direnç varsa hasarını "
                        + "çok artırır, direnç yoksa boşa gider. Önce rakiplerin ne aldığına bak.",
                "Kara Balta", 0xFFE67E22), ustBosluk(8));
        l.addView(dersKarti("İyileşme azaltma",
                "Rakibin iyileşmesini ve can çalmasını azaltır. Soraka, Vladimir, Warwick gibi "
                        + "iyileşen kahramanlara karşı ya da rakip eşyalarında can çalma görünce al.",
                "Çivili Zırh", 0xFFE74C3C), ustBosluk(8));
        l.addView(dersKarti("Can çalma",
                "Vurdukça can kazandırır. Uzun dövüşlerde ve birebirde güçlü, kısa patlama "
                        + "savaşlarında etkisi azdır.",
                "Kanasusamış", 0xFFC0392B), ustBosluk(8));
        l.addView(dersKarti("Yetenek hızı",
                "Yeteneklerinin bekleme süresini kısaltır. Yeteneğe dayalı kahramanlarda (büyücü, "
                        + "tank, destek) hasar ve kontrol sıklığını artırır.",
                "İlham Çemberi", 0xFF0AC8B9), ustBosluk(8));
        l.addView(dersKarti("Kurtarıcı eşyalar",
                "Kısa süre dokunulmaz yapar ya da ölünce yeniden doğurur. Rakipte suikastçı veya "
                        + "patlama hasarı varsa ve sen kolay yakalanıyorsan değerli.",
                "Zhonya’nın Kumsaati", 0xFF9B59B6), ustBosluk(8));
        l.addView(dersKarti("Çizme seçimi",
                "Çizmeyi rakibin hasar türüne göre seç: fiziksel ağırsa zırh çizmesi, büyü ağırsa "
                        + "büyü direnci çizmesi. Hasar odaklı kahramanlarda saldırı çizmeleri de olur.",
                "Merkür’ün Adımları", 0xFF8FA0B3), ustBosluk(8));
        l.addView(dersKarti("Build sırası nasıl düşünülür?",
                "1) Kahramanını güçlendiren çekirdek eşya. 2) Çizme. 3) Rakibe göre savunma ya da "
                        + "delme. 4) Durumuna göre kurtarıcı veya iyileşme azaltma. Geride kalıyorsan "
                        + "önce savunmayı öne al, öndeysen hasarı.",
                null, ALTIN), ustBosluk(8));
        return sv;
    }

    // ------------------------------------------------------------ OPTİMİZE

    private long[] ramBilgisi() {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return new long[]{mi.availMem, mi.totalMem};
    }

    private String isiAdi(int t) {
        switch (t) {
            case 0:
                return "Normal";
            case 1:
                return "Hafif ısınma";
            case 2:
                return "Orta ısınma";
            case 3:
                return "Yüksek (FPS düşer)";
            default:
                return "Çok yüksek (FPS düşer)";
        }
    }

    private String durumMetni() {
        long[] r = ramBilgisi();
        StringBuilder sb = new StringBuilder();
        sb.append("Boş RAM: ").append(r[0] / 1048576).append(" / ").append(r[1] / 1048576)
                .append(" MB\n");
        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bat != null) {
            int sev = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int olc = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            float sic = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
            sb.append("Pil: %").append(sev * 100 / Math.max(1, olc)).append("  ·  Sıcaklık: ")
                    .append(sic).append(" °C\n");
        }
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        sb.append("Güç tasarrufu: ")
                .append(pm.isPowerSaveMode() ? "AÇIK (FPS düşürür, kapat)" : "Kapalı").append("\n");
        if (Build.VERSION.SDK_INT >= 29) {
            sb.append("Isı durumu: ").append(isiAdi(pm.getCurrentThermalStatus())).append("\n");
        }
        sb.append("Ekran yenileme hızı: ")
                .append(Math.round(getWindowManager().getDefaultDisplay().getRefreshRate()))
                .append(" Hz");
        return sb.toString();
    }

    private boolean korunmali(String p, Set<String> koru) {
        return koru.contains(p) || p.equals("android") || p.startsWith("com.android.")
                || p.startsWith("com.miui.") || p.startsWith("com.xiaomi.")
                || p.startsWith("com.google.android.gms") || p.startsWith("com.google.android.gsf")
                || p.startsWith("com.qualcomm") || p.startsWith("com.mediatek");
    }

    private Set<String> koruSeti() {
        PackageManager pm = getPackageManager();
        Set<String> koru = new HashSet<>();
        Set<String> kayit = ayar.getStringSet("koru", null);
        if (kayit != null) koru.addAll(kayit);
        koru.add(getPackageName());
        Collections.addAll(koru, OYUN_PAKETLERI);
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = pm.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null) koru.add(ri.activityInfo.packageName);
            String ime = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.DEFAULT_INPUT_METHOD);
            if (ime != null && ime.contains("/")) koru.add(ime.substring(0, ime.indexOf('/')));
        } catch (Exception ignored) {
        }
        return koru;
    }

    private List<String> temizlenecekler() {
        PackageManager pm = getPackageManager();
        Set<String> koru = koruSeti();
        List<String> l = new ArrayList<>();
        try {
            for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
                if (korunmali(ai.packageName, koru)) continue;
                boolean sistem = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                        && (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0;
                if (sistem) continue;
                if ((ai.flags & ApplicationInfo.FLAG_STOPPED) != 0) continue;
                if (pm.getLaunchIntentForPackage(ai.packageName) == null) continue;
                l.add(ai.packageName);
            }
        } catch (Exception ignored) {
        }
        return l;
    }

    private int killBackground(List<String> paketler) {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        int sayi = 0;
        for (String p : paketler) {
            try {
                am.killBackgroundProcesses(p);
                sayi++;
            } catch (Exception ignored) {
            }
        }
        return sayi;
    }

    private int temizle() {
        return killBackground(temizlenecekler());
    }

    private boolean gelismisHazir() {
        return ayar.getBoolean("gelismis", true) && HizlandirServisi.ornek != null
                && !HizlandirServisi.ornek.mesgul();
    }

    private boolean erisilebilirlikAcik() {
        try {
            String s = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return s != null && s.contains(getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private void temizleBaslat(final Runnable sonra, boolean hizli) {
        List<String> adaylar = temizlenecekler();
        if (!hizli && gelismisHazir() && !adaylar.isEmpty()) {
            if (adaylar.size() > 40) adaylar = new ArrayList<>(adaylar.subList(0, 40));
            HizlandirServisi.ornek.durdur(adaylar, sonra);
            return;
        }
        killBackground(adaylar);
        if (sonra != null) sonra.run();
    }

    private void temizleVeGoster(final TextView sonuc, final TextView durum) {
        if (gelismisHazir()) {
            List<String> adaylar = temizlenecekler();
            if (adaylar.isEmpty()) {
                sonuc.setText("Durdurulacak uygulama kalmadı.");
                return;
            }
            if (adaylar.size() > 40) adaylar = new ArrayList<>(adaylar.subList(0, 40));
            sonuc.setText("Gelişmiş temizlik başladı, ekrana dokunma…");
            HizlandirServisi.ornek.durdur(adaylar, null);
            return;
        }
        final long once = ramBilgisi()[0];
        final int n = temizle();
        sonuc.setText(n + " uygulamaya kapatma isteği gönderildi…");
        h.postDelayed(() -> {
            long sonra = ramBilgisi()[0];
            sonuc.setText(n + " uygulama temizlendi. Boş RAM: " + once / 1048576 + " MB → "
                    + sonra / 1048576 + " MB");
            durum.setText(durumMetni());
        }, 1800);
    }

    private void korumaDialog() {
        final PackageManager pm = getPackageManager();
        final List<ApplicationInfo> liste = new ArrayList<>();
        try {
            for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
                boolean sistem = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                        && (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0;
                if (sistem || ai.packageName.equals(getPackageName())) continue;
                if (pm.getLaunchIntentForPackage(ai.packageName) == null) continue;
                liste.add(ai);
            }
        } catch (Exception ignored) {
        }
        Collections.sort(liste, (a, b) -> pm.getApplicationLabel(a).toString()
                .compareToIgnoreCase(pm.getApplicationLabel(b).toString()));
        Set<String> kayit = ayar.getStringSet("koru", null);
        String[] etiket = new String[liste.size()];
        final boolean[] isaret = new boolean[liste.size()];
        for (int i = 0; i < liste.size(); i++) {
            etiket[i] = pm.getApplicationLabel(liste.get(i)).toString();
            isaret[i] = kayit != null && kayit.contains(liste.get(i).packageName);
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Kapatılmayacak uygulamalar")
                .setMultiChoiceItems(etiket, isaret, (d, i, c) -> isaret[i] = c)
                .setPositiveButton("Kaydet", (d, w) -> {
                    Set<String> yeni = new HashSet<>();
                    for (int i = 0; i < isaret.length; i++) {
                        if (isaret[i]) yeni.add(liste.get(i).packageName);
                    }
                    ayar.edit().putStringSet("koru", yeni).apply();
                    Toast.makeText(this, yeni.size() + " uygulama korunacak", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void dndAc() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                if (!ayar.contains("dnd_onceki")) {
                    ayar.edit().putInt("dnd_onceki", nm.getCurrentInterruptionFilter()).apply();
                }
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
            }
        } catch (Exception ignored) {
        }
    }

    private void balonuDurdur() {
        try {
            Intent i = new Intent(this, BalonService.class);
            i.setAction("DURDUR");
            startService(i);
        } catch (Exception e) {
            try {
                stopService(new Intent(this, BalonService.class));
            } catch (Exception ignored) {
            }
        }
        dndGeriAl();
        Toast.makeText(this, "Balon kapatıldı", Toast.LENGTH_SHORT).show();
    }

    private void dndGeriAl() {
        try {
            int onceki = ayar.getInt("dnd_onceki", -1);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                nm.setInterruptionFilter(onceki >= 0 ? onceki
                        : NotificationManager.INTERRUPTION_FILTER_ALL);
            }
            ayar.edit().remove("dnd_onceki").apply();
        } catch (Exception ignored) {
        }
    }

    private void dndKapat() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
                ayar.edit().remove("dnd_onceki").apply();
                Toast.makeText(this, "Rahatsız etme kapatıldı", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Erişim yok: bildirim panelinden Rahatsız Etmeyin'i kapat",
                        Toast.LENGTH_LONG).show();
            }
        } catch (Exception ignored) {
        }
    }

    private void oyunuBaslat() {
        for (String p : OYUN_PAKETLERI) {
            Intent li = getPackageManager().getLaunchIntentForPackage(p);
            if (li != null) {
                startActivity(li);
                return;
            }
        }
        Toast.makeText(this, "Wild Rift bulunamadı", Toast.LENGTH_LONG).show();
    }

    private void anahtarRenk(TextView d, boolean a) {
        d.setText(a ? "AÇIK" : "KAPALI");
        d.setTextColor(a ? ARKA : GRI);
        d.setBackground(cerceve(a ? TEAL : PANEL2, a ? TEAL : ALTIN_KOYU, 3, 1));
    }

    private View anahtarSatiri(String etiket, String acik, final String key, final boolean vars) {
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.HORIZONTAL);
        s.setGravity(Gravity.CENTER_VERTICAL);
        s.setPadding(0, dp(8), 0, dp(4));
        LinearLayout metin = dikey();
        metin.addView(yazi(etiket, ALTIN_ACIK, 14, true));
        metin.addView(yazi(acik, GRI, 12, false));
        s.addView(metin, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView d = yazi("", ARKA, 12, true);
        d.setGravity(Gravity.CENTER);
        d.setPadding(dp(12), dp(7), dp(12), dp(7));
        anahtarRenk(d, ayar.getBoolean(key, vars));
        d.setOnClickListener(v -> {
            boolean y = !ayar.getBoolean(key, vars);
            ayar.edit().putBoolean(key, y).apply();
            anahtarRenk(d, y);
            if (key.equals("dnd_oyun") && !y) dndGeriAl();
            if (key.equals("dnd_oyun") && y) {
                NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (nm != null && !nm.isNotificationPolicyAccessGranted()) {
                    Toast.makeText(this, "Rahatsız etme erişimini ver, sonra geri dön",
                            Toast.LENGTH_LONG).show();
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                }
            }
        });
        s.addView(d);
        return s;
    }

    private TextView kisayol(String t, final Intent intent) {
        TextView v = yazi(t, ALTIN_ACIK, 13, true);
        v.setPadding(dp(12), dp(11), dp(12), dp(11));
        v.setBackground(cerceve(PANEL2, ALTIN_KOYU, 3, 1));
        v.setOnClickListener(x -> {
            try {
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, "Bu ayar sayfası bu telefonda açılamadı", Toast.LENGTH_SHORT).show();
            }
        });
        return v;
    }

    private View optimizeSayfasi() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = dikey();
        l.setPadding(dp(16), dp(14), dp(16), dp(20));
        sv.addView(l);

        LinearLayout k0 = kart();
        k0.addView(yazi("CİHAZ DURUMU", ALTIN, 12, true));
        final TextView durum = yazi(durumMetni(), ALTIN_ACIK, 13, false);
        durum.setPadding(0, dp(6), 0, 0);
        k0.addView(durum);
        l.addView(k0);

        LinearLayout kp = kart();
        kp.addView(yazi("İZİNLER", ALTIN, 12, true));
        boolean ea = erisilebilirlikAcik();
        kp.addView(durumSatiri("Gelişmiş temizlik (erişilebilirlik)",
                ea ? "Açık" : "Kapalı, Durmaya zorla için gerekli", ea, ea ? null : "AÇ",
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        kp.addView(durumSatiri("İzin düğmesi gri mi?",
                "Uygulama bilgisi → ⋮ menü → Kısıtlanmış ayarlara izin ver", true, "BİLGİ",
                v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())))));
        NotificationManager nm0 = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        boolean dnd = nm0 != null && nm0.isNotificationPolicyAccessGranted();
        kp.addView(durumSatiri("Rahatsız etme erişimi", dnd ? "Verildi" : "Verilmedi", dnd,
                dnd ? null : "VER",
                v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))));
        PowerManager pm0 = (PowerManager) getSystemService(POWER_SERVICE);
        boolean pil = pm0 != null && pm0.isIgnoringBatteryOptimizations(getPackageName());
        kp.addView(durumSatiri("Pil optimizasyonu", pil ? "Serbest" : "Kısıtlı olabilir", pil,
                pil ? null : "AÇ",
                v -> startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))));
        kp.addView(durumSatiri("MIUI izinleri", "Arka planda açılır pencere + otomatik başlatma",
                true, "AÇ", v -> {
                    try {
                        Intent mi = new Intent("miui.intent.action.APP_PERM_EDITOR");
                        mi.setClassName("com.miui.securitycenter",
                                "com.miui.permcenter.permissions.PermissionsEditorActivity");
                        mi.putExtra("extra_pkgname", getPackageName());
                        startActivity(mi);
                    } catch (Exception e) {
                        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:" + getPackageName())));
                    }
                }));
        l.addView(kp, ustBosluk(14));

        final TextView sonuc = yazi(HizlandirServisi.sonSonuc, TEAL, 13, true);
        sonuc.setPadding(0, dp(8), 0, 0);
        TextView temizleBtn = dugme("ARKA PLANI TEMİZLE", true);
        temizleBtn.setOnClickListener(v -> temizleVeGoster(sonuc, durum));
        l.addView(temizleBtn, ustBosluk(14));
        l.addView(sonuc);

        TextView oyunBtn = dugme("TEMİZLE + BALON + OYUNU AÇ", false);
        oyunBtn.setOnClickListener(v -> {
            oyunuAc = true;
            baslat();
        });
        l.addView(oyunBtn, ustBosluk(10));
        TextView koruBtn = dugme("KAPATILMAYACAK UYGULAMALAR", false);
        koruBtn.setOnClickListener(v -> korumaDialog());
        l.addView(koruBtn, ustBosluk(10));
        TextView dndBtn = dugme("RAHATSIZ ETMEYİ ŞİMDİ KAPAT", false);
        dndBtn.setOnClickListener(v -> dndKapat());
        l.addView(dndBtn, ustBosluk(10));

        LinearLayout k1 = kart();
        k1.addView(yazi("OTOMATİK", ALTIN, 12, true));
        k1.addView(anahtarSatiri("Balonu başlatırken temizle",
                "Balon her açıldığında arka plan temizlenir", "oto_temizle", true));
        k1.addView(anahtarSatiri("Gelişmiş temizlik",
                "Erişilebilirlikle Ayarlar'dan Durmaya zorla'ya basar (yavaş ama etkili)",
                "gelismis", true));
        k1.addView(anahtarSatiri("Oyun sırasında rahatsız etme",
                "Önemsiz bildirimleri susturur, oyun sesi açık kalır; balon kapanınca geri alınır", "dnd_oyun", false));
        l.addView(k1, ustBosluk(14));

        LinearLayout k2 = kart();
        k2.addView(yazi("AYAR KISAYOLLARI", ALTIN, 12, true));
        k2.addView(yazi("Bu ayarları uygulama kendi değiştiremez, buradan açıp elle ayarla.",
                GRI, 12, false));
        k2.addView(kisayol("Güç tasarrufunu kapat", new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)),
                ustBosluk(8));
        k2.addView(kisayol("Pil optimizasyonu (WR Balon'u serbest bırak)",
                new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)), ustBosluk(6));
        k2.addView(kisayol("Geliştirici seçenekleri (animasyonları 0.5x yap)",
                new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)), ustBosluk(6));
        k2.addView(kisayol("Rahatsız etme erişimi",
                new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)), ustBosluk(6));
        Intent gt = new Intent();
        gt.setComponent(new ComponentName("com.miui.securitycenter",
                "com.miui.gamebooster.ui.GameBoosterRealMainActivity"));
        k2.addView(kisayol("Xiaomi Game Turbo", gt), ustBosluk(6));
        l.addView(k2, ustBosluk(14));

        LinearLayout k3 = kart();
        k3.addView(yazi("DÜRÜST NOT", ALTIN, 12, true));
        k3.addView(yazi("Normalde Android bir uygulamanın diğerlerini kapatmasına izin vermez. "
                + "Erişilebilirlik iznini verirsen uygulama, senin yerine Ayarlar'da \"Durmaya "
                + "zorla\" düğmesine basar (yalnızca Ayarlar ekranlarında çalışır). İzin yoksa "
                + "sadece arka plandakilere kapatma isteği gönderir, sistem bazılarını geri "
                + "açabilir. FPS'i asıl etkileyenler genelde ısınma, güç tasarrufu ve çok açık "
                + "uygulamadır.", ALTIN_ACIK, 12.5f, false));
        l.addView(k3, ustBosluk(14));
        return sv;
    }

    // ------------------------------------------------------------ EŞYALAR

    private Set<String> favoriler() {
        Set<String> k = ayar.getStringSet("fav", null);
        return k == null ? new HashSet<String>() : new HashSet<>(k);
    }

    private void favDegis(String id) {
        Set<String> k = favoriler();
        if (!k.remove(id)) k.add(id);
        ayar.edit().putStringSet("fav", k).apply();
    }

    private void filtrele() {
        gorunen.clear();
        String q = Katalog.norm(arama);
        Set<String> fav = favoriler();
        for (Katalog.Item it : tum) {
            if (kategori.equals("Favoriler")) {
                if (!fav.contains(it.id)) continue;
            } else if (!kategori.equals("Tümü") && !it.kat.contains(kategori)) {
                continue;
            }
            if (!q.isEmpty() && !(Katalog.norm(it.ad).contains(q)
                    || Katalog.norm(it.icerik).contains(q))) {
                continue;
            }
            gorunen.add(it);
        }
        if (sayac != null) sayac.setText(gorunen.size() + " eşya");
        if (adaptor != null) adaptor.notifyDataSetChanged();
    }

    private void cipRenkleri() {
        for (TextView c : cipler) {
            boolean s = c.getText().toString().equals(kategori);
            c.setTextColor(s ? ARKA : ALTIN_ACIK);
            c.setBackground(s ? cerceve(ALTIN, ALTIN, 3, 1) : cerceve(PANEL, ALTIN_KOYU, 3, 1));
        }
    }

    private View esyaSayfasi() {
        tum = Katalog.yukle(this);
        if (tum.isEmpty()) {
            LinearLayout l = dikey();
            l.setPadding(dp(16), dp(16), dp(16), dp(16));
            LinearLayout k = kart();
            k.addView(yazi("Eşya verisi bulunamadı", ALTIN_ACIK, 15, true));
            k.addView(yazi("wr_data.zip dosyasını GitHub deposuna yükleyip uygulamayı yeniden "
                    + "derle.", GRI, 13, false));
            l.addView(k);
            return l;
        }
        LinearLayout l = dikey();
        l.setPadding(dp(12), dp(10), dp(12), 0);

        EditText ara = new EditText(this);
        ara.setHint("Eşya ara (ad veya içerik)");
        ara.setHintTextColor(GRI);
        ara.setTextColor(ALTIN_ACIK);
        ara.setTextSize(14);
        ara.setSingleLine(true);
        ara.setInputType(InputType.TYPE_CLASS_TEXT);
        ara.setPadding(dp(12), dp(10), dp(12), dp(10));
        ara.setBackground(cerceve(PANEL, ALTIN_KOYU, 3, 1));
        ara.setText(arama);
        ara.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                arama = s.toString();
                filtrele();
            }
        });
        l.addView(ara);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout sira = new LinearLayout(this);
        sira.setOrientation(LinearLayout.HORIZONTAL);
        sira.setPadding(0, dp(8), 0, dp(4));
        cipler.clear();
        for (String ad : KATEGORILER) {
            TextView c = yazi(ad, ALTIN_ACIK, 12.5f, true);
            c.setPadding(dp(14), dp(7), dp(14), dp(7));
            c.setOnClickListener(v -> {
                kategori = ad;
                cipRenkleri();
                filtrele();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(6);
            sira.addView(c, lp);
            cipler.add(c);
        }
        hs.addView(sira);
        l.addView(hs);
        cipRenkleri();

        sayac = yazi("", GRI, 11.5f, false);
        sayac.setPadding(dp(2), dp(2), 0, dp(6));
        l.addView(sayac);

        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setDividerHeight(dp(6));
        lv.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        lv.setVerticalScrollBarEnabled(false);
        lv.setClipToPadding(false);
        lv.setPadding(0, 0, 0, dp(12));
        adaptor = new BaseAdapter() {
            @Override
            public int getCount() {
                return gorunen.size();
            }

            @Override
            public Object getItem(int p) {
                return gorunen.get(p);
            }

            @Override
            public long getItemId(int p) {
                return p;
            }

            @Override
            public View getView(int p, View cv, ViewGroup parent) {
                return esyaSatiri(gorunen.get(p));
            }
        };
        lv.setAdapter(adaptor);
        l.addView(lv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        filtrele();
        return l;
    }

    private View esyaSatiri(final Katalog.Item it) {
        LinearLayout satir = new LinearLayout(this);
        satir.setOrientation(LinearLayout.HORIZONTAL);
        satir.setPadding(dp(10), dp(10), dp(10), dp(10));
        satir.setBackground(cerceve(PANEL, 0xFF3C3223, 4, 1));

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(dp(2), dp(2), dp(2), dp(2));
        iv.setBackground(cerceve(0xFF0B1118, ALTIN_KOYU, 4, 1));
        if (it.ikon != null) iv.setImageBitmap(it.ikon);
        satir.addView(iv, new LinearLayout.LayoutParams(dp(56), dp(56)));

        LinearLayout metin = dikey();
        metin.setPadding(dp(12), 0, dp(6), 0);
        metin.addView(yazi(it.ad, ALTIN_ACIK, 15, true));
        String kat = it.tur.equals("C") ? "Çizme" : (it.tur.equals("D") ? "Destek başlangıç"
                : String.join(", ", it.kat) + " · " + Katalog.turAdi(it.tur));
        metin.addView(yazi(it.fiyat + " altın · " + kat, ALTIN, 11.5f, false));
        TextView ic = yazi(it.icerik, GRI, 12.5f, false);
        boolean a = acik.contains(it.id);
        if (!a) {
            ic.setMaxLines(2);
            ic.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        ic.setPadding(0, dp(3), 0, 0);
        metin.addView(ic);
        satir.addView(metin, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        boolean fav = favoriler().contains(it.id);
        TextView yildiz = yazi(fav ? "★" : "☆", fav ? ALTIN : GRI, 22, false);
        yildiz.setPadding(dp(6), 0, dp(2), 0);
        yildiz.setOnClickListener(v -> {
            favDegis(it.id);
            filtrele();
        });
        satir.addView(yildiz, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        satir.setOnClickListener(v -> {
            if (!acik.remove(it.id)) acik.add(it.id);
            adaptor.notifyDataSetChanged();
        });
        return satir;
    }

    // ------------------------------------------------------------ AYARLAR

    private View ayarSayfasi() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = dikey();
        l.setPadding(dp(16), dp(14), dp(16), dp(20));
        sv.addView(l);

        LinearLayout k1 = kart();
        k1.addView(yazi("GEMINI (İSTEĞE BAĞLI)", ALTIN, 12, true));
        k1.addView(yazi("Yapay zeka önerisi için aistudio.google.com/apikey adresinden ücretsiz "
                + "anahtar al. Anahtar yalnızca bu telefonda saklanır.", GRI, 12.5f, false));
        final EditText anahtar = new EditText(this);
        anahtar.setHint("API anahtarı");
        anahtar.setHintTextColor(GRI);
        anahtar.setTextColor(ALTIN_ACIK);
        anahtar.setTextSize(14);
        anahtar.setSingleLine(true);
        anahtar.setPadding(dp(12), dp(10), dp(12), dp(10));
        anahtar.setBackground(cerceve(ARKA, ALTIN_KOYU, 3, 1));
        anahtar.setText(ayar.getString("gemini_key", ""));
        k1.addView(anahtar, ustBosluk(10));
        TextView kaydet = dugme("ANAHTARI KAYDET", true);
        kaydet.setOnClickListener(v -> {
            ayar.edit().putString("gemini_key", anahtar.getText().toString().trim())
                    .remove("model").apply();
            Toast.makeText(this, "Anahtar kaydedildi", Toast.LENGTH_SHORT).show();
        });
        k1.addView(kaydet, ustBosluk(10));
        l.addView(k1);

        LinearLayout k2 = kart();
        k2.addView(yazi("ARKA PLAN", ALTIN, 12, true));
        k2.addView(yazi("Telefon balonu kapatıyorsa: Ayarlar'dan WR Balon için pil tasarrufunu "
                + "\"Kısıtlama yok\" yap, uygulamayı son uygulamalarda kilitle. Ekran paylaşımı "
                + "sorulunca \"Tüm ekran\" seç.", ALTIN_ACIK, 13, false));
        l.addView(k2, ustBosluk(14));

        LinearLayout k3 = kart();
        k3.addView(yazi("HAKKINDA", ALTIN, 12, true));
        k3.addView(yazi("WR Balon 2.4\nEşya verisi: " + Katalog.yukle(this).size()
                + " Wild Rift eşyası", ALTIN_ACIK, 13, false));
        l.addView(k3, ustBosluk(14));
        return sv;
    }
}
