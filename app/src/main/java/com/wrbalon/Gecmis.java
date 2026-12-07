package com.wrbalon;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/** Son 10 oyunun analizini saklar. Aynı oyunun yeni analizi eskisinin yerine geçer. */
final class Gecmis {
    static final int MAX = 10;
    private static final long AYNI_OYUN_MS = 45 * 60 * 1000L;

    private Gecmis() {
    }

    static JSONArray oku(SharedPreferences sp) {
        try {
            return new JSONArray(sp.getString("gecmis", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    static synchronized void ekle(SharedPreferences sp, JSONObject yeni) {
        try {
            JSONArray eski = oku(sp);
            JSONArray sonuc = new JSONArray();
            sonuc.put(yeni);
            int basla = 0;
            if (eski.length() > 0 && ayniOyun(eski.getJSONObject(0), yeni)) basla = 1;
            for (int i = basla; i < eski.length() && sonuc.length() < MAX; i++) {
                sonuc.put(eski.getJSONObject(i));
            }
            sp.edit().putString("gecmis", sonuc.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private static boolean ayniOyun(JSONObject a, JSONObject b) {
        try {
            if (Math.abs(b.optLong("zaman") - a.optLong("zaman")) > AYNI_OYUN_MS) return false;
            JSONArray ra = a.optJSONArray("rakip");
            JSONArray rb = b.optJSONArray("rakip");
            if (ra == null || rb == null) return false;
            int ortak = 0;
            for (int i = 0; i < ra.length(); i++) {
                String x = ra.optString(i);
                if (x.isEmpty() || x.equals("?")) continue;
                for (int k = 0; k < rb.length(); k++) {
                    if (x.equalsIgnoreCase(rb.optString(k))) {
                        ortak++;
                        break;
                    }
                }
            }
            return ortak >= 3;
        } catch (Exception e) {
            return false;
        }
    }

    /** Ölüm özetlerini son analize ve geçmişteki ilk kayda işler. */
    static synchronized void olumYaz(SharedPreferences sp, JSONArray olum) {
        try {
            SharedPreferences.Editor ed = sp.edit();
            String son = sp.getString("son_analiz", "");
            if (!son.isEmpty()) {
                JSONObject j = new JSONObject(son);
                j.put("olum", olum);
                ed.putString("son_analiz", j.toString());
            }
            JSONArray g = oku(sp);
            if (g.length() > 0) {
                g.getJSONObject(0).put("olum", olum);
                ed.putString("gecmis", g.toString());
            }
            ed.apply();
        } catch (Exception ignored) {
        }
    }
}
