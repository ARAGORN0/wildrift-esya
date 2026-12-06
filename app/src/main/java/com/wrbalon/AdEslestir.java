package com.wrbalon;

import java.util.Collection;
import java.util.Locale;

/** OCR metninden kahraman anahtarını bulur (bozuk boşluk ve harflere dayanıklı). */
final class AdEslestir {
    private AdEslestir() {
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

    static int uzaklik(String a, String b) {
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

    /** Bulunan tablo anahtarını döndürür, yoksa null. */
    static String bul(String metin, Collection<String> anahtarlar, String[][] alias) {
        String n = norm(metin);
        if (n.length() < 2) return null;
        String enAnahtar = null;
        int enSon = -1;
        int enUzun = 0;
        // 0) İki harflik adlar (Vi): metindeki bir kelimenin tamamı olmalı
        for (String key : anahtarlar) {
            if (key.length() != 2) continue;
            for (String t : metin.split("[^\\p{L}0-9]+")) {
                if (norm(t).equals(key)) return key;
            }
        }
        // 1) Tam eşleşme: metnin içinde geçen en sondaki (en uzun) ad
        for (int pas = 0; pas < 2; pas++) {
            int sayi = pas == 0 ? anahtarlar.size() : alias.length;
            java.util.Iterator<String> it = anahtarlar.iterator();
            for (int q = 0; q < sayi; q++) {
                String ara;
                String sonuc;
                if (pas == 0) {
                    ara = it.next();
                    sonuc = ara;
                } else {
                    ara = alias[q][0];
                    sonuc = alias[q][1];
                }
                int len = ara.length();
                if (len < 3 || len > n.length()) continue;
                int son = n.lastIndexOf(ara);
                if (son < 0) continue;
                int bitis = son + len;
                // kısa adlar (<=4 harf) sadece metnin sonunda sayılır, kelime içi yanlış eşleşmesin
                if (len <= 4 && bitis < n.length() - 1) continue;
                if (bitis > enSon || (bitis == enSon && len > enUzun)) {
                    enSon = bitis;
                    enUzun = len;
                    enAnahtar = sonuc;
                }
            }
        }
        if (enAnahtar != null) return enAnahtar;
        // 2) Bulanık eşleşme: bozuk okunmuş adlar (ör. "kalsta")
        int enFark = 99;
        for (String key : anahtarlar) {
            int len = key.length();
            if (len < 5) continue;
            int sinir = len >= 9 ? 2 : 1;
            for (int w = len - sinir; w <= len + sinir; w++) {
                if (w < 3 || w > n.length()) continue;
                for (int b = 0; b + w <= n.length(); b++) {
                    int d = uzaklik(n.substring(b, b + w), key);
                    if (d <= sinir && (d < enFark || (d == enFark && len > enUzun))) {
                        enFark = d;
                        enUzun = len;
                        enAnahtar = key;
                    }
                }
            }
        }
        return enAnahtar;
    }
}
