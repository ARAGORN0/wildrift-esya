package com.wrbalon;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class Katalog {
    static class Item {
        String id, ad, icerik, tur;
        int fiyat;
        final List<String> kat = new ArrayList<>();
        Bitmap ikon;
    }

    private static List<Item> onbellek;

    static synchronized List<Item> yukle(Context c) {
        if (onbellek != null) return onbellek;
        List<Item> liste = new ArrayList<>();
        try {
            InputStream is = c.getAssets().open("items.json");
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String satir;
            while ((satir = br.readLine()) != null) sb.append(satir).append('\n');
            br.close();
            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.id = o.getString("id");
                it.ad = o.getString("ad");
                it.fiyat = o.optInt("fiyat");
                it.tur = o.optString("tur");
                it.icerik = o.optString("icerik").replace(" | ", "\n");
                JSONArray k = o.optJSONArray("kat");
                if (k != null) {
                    for (int q = 0; q < k.length(); q++) {
                        String kk = k.optString(q);
                        if (!kk.isEmpty() && !it.kat.contains(kk)) it.kat.add(kk);
                    }
                }
                try {
                    InputStream ii = c.getAssets().open("icons/" + it.id + ".png");
                    it.ikon = BitmapFactory.decodeStream(ii);
                    ii.close();
                } catch (Exception ignored) {
                }
                liste.add(it);
            }
        } catch (Exception ignored) {
        }
        if (!liste.isEmpty()) onbellek = liste;
        return liste;
    }

    static Item bul(Context c, String ad) {
        String n = norm(ad);
        if (n.length() < 3) return null;
        for (Item it : yukle(c)) {
            if (norm(it.ad).equals(n)) return it;
        }
        return null;
    }

    static String norm(String s) {
        if (s == null) return "";
        String t = s.replace('İ', 'i').replace('I', 'i').replace('ı', 'i')
                .replace('Ş', 's').replace('ş', 's').replace('Ğ', 'g').replace('ğ', 'g')
                .replace('Ü', 'u').replace('ü', 'u').replace('Ö', 'o').replace('ö', 'o')
                .replace('Ç', 'c').replace('ç', 'c').replace('Â', 'a').replace('â', 'a')
                .replace('Î', 'i').replace('î', 'i').replace('Û', 'u').replace('û', 'u');
        return t.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    static String turAdi(String t) {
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
}
