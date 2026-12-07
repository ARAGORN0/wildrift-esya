package com.wrbalon;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Ölüm özeti ekranı: hasar türü dağılımını okur, saklar ve yorumlar. */
final class OlumOku {
    private static final long GECERLI_MS = 90 * 60 * 1000L;
    private static final Pattern FIZ = Pattern.compile("fizik\\w{0,5}\\D{0,3}(\\d[\\d.,]*)");
    private static final Pattern BUYU = Pattern.compile("\\bb[a-z]{1,3}y[a-z]{1,3}\\D{0,3}(\\d[\\d.,]*)");
    private static final Pattern GERCEK = Pattern.compile("\\bger[a-z]{0,2}ek\\D{0,3}(\\d[\\d.,]*)");
    private static final Pattern TOPLAM = Pattern.compile("toplam\\s*hasar\\D{0,3}(\\d[\\d.,]*)");

    private OlumOku() {
    }

    static String katla(String s) {
        if (s == null) return "";
        String t = s.replace('İ', 'i').replace('I', 'i').replace('ı', 'i')
                .replace('Ş', 's').replace('ş', 's').replace('Ğ', 'g').replace('ğ', 'g')
                .replace('Ü', 'u').replace('ü', 'u').replace('Ö', 'o').replace('ö', 'o')
                .replace('Ç', 'c').replace('ç', 'c');
        return t.toLowerCase(Locale.ROOT);
    }

    static boolean baslikMi(String ocr) {
        String n = AdEslestir.norm(ocr);
        return (n.contains("olum") && n.contains("ozet")) || n.contains("umozeti");
    }

    private static int sayi(Pattern p, String t) {
        Matcher m = p.matcher(t);
        if (!m.find()) return -1;
        String d = m.group(1).replaceAll("[^0-9]", "");
        if (d.isEmpty() || d.length() > 6) return -1;
        return Integer.parseInt(d);
    }

    /** {fiziksel, büyü, gerçek, toplam}; okunamayan -1. En az iki hasar türü gerekir, yoksa null. */
    static int[] coz(String ocr) {
        String t = katla(ocr);
        int f = sayi(FIZ, t);
        int b = sayi(BUYU, t);
        int g = sayi(GERCEK, t);
        int top = sayi(TOPLAM, t);
        int bilinen = (f >= 0 ? 1 : 0) + (b >= 0 ? 1 : 0) + (g >= 0 ? 1 : 0);
        if (bilinen < 2 && !(bilinen == 1 && top > 0)) return null;
        if (top > 0) {
            int bos = (f < 0 ? 1 : 0) + (b < 0 ? 1 : 0) + (g < 0 ? 1 : 0);
            if (bos == 1) {
                int kalan = Math.max(0, top - Math.max(f, 0) - Math.max(b, 0) - Math.max(g, 0));
                if (f < 0) f = kalan;
                else if (b < 0) b = kalan;
                else g = kalan;
            }
        }
        if (f < 0) f = 0;
        if (b < 0) b = 0;
        if (g < 0) g = 0;
        int toplam = f + b + g;
        if (toplam <= 0) return null;
        if (top > 0 && Math.abs(top - toplam) * 10 > top) return null; // tutarsız okuma
        return new int[]{f, b, g, toplam};
    }

    static JSONArray oku(SharedPreferences sp) {
        JSONArray sonuc = new JSONArray();
        try {
            JSONArray a = new JSONArray(sp.getString("olum", "[]"));
            long simdi = System.currentTimeMillis();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                if (simdi - o.optLong("zaman") < GECERLI_MS) sonuc.put(o);
            }
        } catch (Exception ignored) {
        }
        return sonuc;
    }

    static void ekle(SharedPreferences sp, int[] v) {
        try {
            JSONArray a = oku(sp);
            JSONObject o = new JSONObject();
            o.put("fiz", v[0]);
            o.put("buyu", v[1]);
            o.put("gercek", v[2]);
            o.put("toplam", v[3]);
            o.put("zaman", System.currentTimeMillis());
            a.put(o);
            sp.edit().putString("olum", a.toString()).apply();
            Gecmis.olumYaz(sp, a);
        } catch (Exception ignored) {
        }
    }

    /** Tüm ölümlerin toplamına göre {fiziksel, büyü, gerçek} payı (0-1). Veri yoksa null. */
    static double[] pay(JSONArray a) {
        if (a == null || a.length() == 0) return null;
        double f = 0, b = 0, g = 0;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            f += o.optInt("fiz");
            b += o.optInt("buyu");
            g += o.optInt("gercek");
        }
        double t = f + b + g;
        if (t <= 0) return null;
        return new double[]{f / t, b / t, g / t};
    }

    static String yuzde(double x) {
        return "%" + Math.round(x * 100);
    }

    static String tavsiye(JSONArray a) {
        double[] p = pay(a);
        if (p == null) return "";
        StringBuilder sb = new StringBuilder();
        if (p[0] >= 0.6) sb.append("Çoğu hasar fiziksel: zırh eşyası al.");
        else if (p[1] >= 0.6) sb.append("Çoğu hasar büyü: büyü direnci al.");
        else sb.append("Hasar karışık: ana tehdide göre zırh veya büyü direnci seç.");
        if (p[2] >= 0.2) {
            sb.append(" Gerçek hasar ").append(yuzde(p[2]))
                    .append(": zırh ve büyü direnci bunu azaltmaz, can ve kalkan işe yarar.");
        }
        return sb.toString();
    }

    static String ozet(int[] v) {
        double t = v[3];
        return "Ölüm özeti okundu (" + v[3] + " hasar)\n"
                + "Fiziksel " + v[0] + " (" + yuzde(v[0] / t) + ")\n"
                + "Büyü " + v[1] + " (" + yuzde(v[1] / t) + ")\n"
                + "Gerçek " + v[2] + " (" + yuzde(v[2] / t) + ")";
    }

    /** Gemini istemine eklenen satır. */
    static String istem(SharedPreferences sp) {
        JSONArray a = oku(sp);
        double[] p = pay(a);
        if (p == null) return "";
        return "Oyuncunun bu oyundaki " + a.length() + " ölümünde aldığı hasar dağılımı: fiziksel "
                + yuzde(p[0]) + ", büyü " + yuzde(p[1]) + ", gerçek " + yuzde(p[2])
                + ". Eşya seçerken bunu dikkate al.\n";
    }
}
