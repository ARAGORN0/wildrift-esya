package com.wrbalon;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Panelin altındaki sayaç şeridi: Ejder, Baron, Buff, Flash geri sayımı + yakalama hatırlatıcısı. */
final class Sayac {
    // ---- Süreler (saniye). Oyun yamasıyla değişirse sadece bu satırları düzelt ----
    static final String[] AD = {"Ejder", "Baron", "Buff", "Flash"};
    static final int[] SURE = {300, 180, 300, 300};
    // Hatırlatma aralıkları (dakika), 0 = kapalı
    static final int[] ARALIK = {0, 2, 3, 5};

    interface Haber {
        void uyar(String mesaj);
    }

    private final Context c;
    private final Handler h;
    private final Haber haber;
    private final long[] bitis = new long[AD.length];
    private final TextView[] dg = new TextView[AD.length];
    private TextView zil;
    private LinearLayout satir;
    private int aralikSira = 0;
    private boolean dongu = false;
    private long sonrakiHatirlat = 0;

    Sayac(Context c, Handler h, Haber haber) {
        this.c = c;
        this.h = h;
        this.haber = haber;
        try {
            SharedPreferences p = c.getSharedPreferences("ayar", Context.MODE_PRIVATE);
            int dk = p.getInt("hatirlat_dk", 0);
            for (int i = 0; i < ARALIK.length; i++) if (ARALIK[i] == dk) aralikSira = i;
        } catch (Exception ignored) {
        }
        kur();
        zilYaz();
        if (ARALIK[aralikSira] > 0) {
            sonrakiHatirlat = System.currentTimeMillis() + ARALIK[aralikSira] * 60000L;
            baslatDongu();
        }
    }

    View gorunum() {
        return satir;
    }

    void durdur() {
        dongu = false;
        h.removeCallbacks(adim);
    }

    private int dp(int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    private TextView dugme(String yazi) {
        TextView v = new TextView(c);
        v.setText(yazi);
        v.setTextColor(0xFFC8AA6E);
        v.setTextSize(12f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        v.setSingleLine(true);
        v.setPadding(dp(2), dp(8), dp(2), dp(8));
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(3));
        d.setColor(0x00000000);
        d.setStroke(dp(1), 0xFF785A28);
        v.setBackground(d);
        v.setClickable(true);
        return v;
    }

    private void kur() {
        satir = new LinearLayout(c);
        satir.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams ust = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ust.topMargin = dp(6);
        satir.setLayoutParams(ust);
        for (int i = 0; i < AD.length; i++) {
            final int k = i;
            TextView v = dugme(AD[i]);
            v.setOnClickListener(x -> baslat(k));
            v.setOnLongClickListener(x -> {
                bitis[k] = 0;
                yaz(k);
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.rightMargin = dp(4);
            satir.addView(v, lp);
            dg[i] = v;
        }
        zil = dugme("🔕");
        zil.setOnClickListener(x -> zilDegis());
        satir.addView(zil, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
    }

    private void baslat(int k) {
        bitis[k] = System.currentTimeMillis() + SURE[k] * 1000L;
        yaz(k);
        baslatDongu();
    }

    private void zilDegis() {
        aralikSira = (aralikSira + 1) % ARALIK.length;
        try {
            c.getSharedPreferences("ayar", Context.MODE_PRIVATE).edit()
                    .putInt("hatirlat_dk", ARALIK[aralikSira]).apply();
        } catch (Exception ignored) {
        }
        zilYaz();
        if (ARALIK[aralikSira] > 0) {
            sonrakiHatirlat = System.currentTimeMillis() + ARALIK[aralikSira] * 60000L;
            baslatDongu();
        }
    }

    private void zilYaz() {
        if (ARALIK[aralikSira] == 0) {
            zil.setText("🔕");
            zil.setTextColor(0xFF6B7785);
        } else {
            zil.setText("🔔" + ARALIK[aralikSira]);
            zil.setTextColor(0xFF0AC8B9);
        }
    }

    private void yaz(int k) {
        long kalan = bitis[k] - System.currentTimeMillis();
        if (bitis[k] == 0 || kalan <= 0) {
            dg[k].setText(AD[k]);
            dg[k].setTextColor(0xFFC8AA6E);
        } else {
            long s = (kalan + 999) / 1000;
            dg[k].setText(String.format("%d:%02d", s / 60, s % 60));
            dg[k].setTextColor(s <= 30 ? 0xFFE74C3C : 0xFF0AC8B9);
        }
    }

    private void baslatDongu() {
        if (dongu) return;
        dongu = true;
        h.postDelayed(adim, 1000);
    }

    private final Runnable adim = new Runnable() {
        @Override
        public void run() {
            long simdi = System.currentTimeMillis();
            boolean isVar = false;
            for (int i = 0; i < AD.length; i++) {
                if (bitis[i] == 0) continue;
                if (simdi >= bitis[i]) {
                    bitis[i] = 0;
                    yaz(i);
                    uyar(AD[i] + " süresi doldu!");
                } else {
                    yaz(i);
                    isVar = true;
                }
            }
            if (ARALIK[aralikSira] > 0) {
                isVar = true;
                if (simdi >= sonrakiHatirlat) {
                    sonrakiHatirlat = simdi + ARALIK[aralikSira] * 60000L;
                    uyar("Ekranı yakalamayı unutma (ölüm özeti / skor tablosu)");
                }
            }
            if (isVar && dongu) {
                h.postDelayed(this, 1000);
            } else {
                dongu = false;
            }
        }
    };

    private void uyar(String mesaj) {
        try {
            Vibrator v = c.getSystemService(Vibrator.class);
            if (v != null) {
                v.vibrate(VibrationEffect.createWaveform(new long[]{0, 250, 120, 250}, -1));
            }
        } catch (Exception ignored) {
        }
        if (haber != null) haber.uyar(mesaj);
    }
}
