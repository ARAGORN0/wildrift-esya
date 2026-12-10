# Derleme sırasında çalışır: yüksek kaliteli ikonları indirip app/src/main/assets/icons/<id>.png üzerine yazar.
# İndirilemeyen / eşleşmeyen eşyada eski ikon kalır.
import difflib
import hashlib
import io
import json
import os
import re
import sys
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor

from PIL import Image

ASSETS = "app/src/main/assets"
BOYUT = 96
UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124 Safari/537.36"
HATALAR = []
DD = {"ver": None, "harita": {}}


# Oyundaki Türkçe ad -> ikon listesindeki Türkçe ad (adlar farklı çevrildiği için elle eşleştirildi)
ALIAS = {
    "Siyahateş Meşalesi": "Kara Alev Meşalesi",
    "Deneysel Hexzırh": "Deneysel Hextech Zırhı",
    "Zırhezen Çizmeler": "Zırhkıran Çizmeler",
    "Makber Çiçeği": "Mezarçiçeği",
    "Yarık Gökyüzü": "Bölünmüş Gök",
    "Okyanus Zıpkını": "Okyanusya Üç Dişlisi",
    "Şafakperdesi": "Şafakörtüsü",
    "Zaun Zincirkılıcı": "Kimyapunk Testere Kılıcı",
    "Maceracının Pazubendi": "Arayıcı'nın Pazubendi",
    "Savaş Beyinin Kanzırhı": "Derebeyi'nin Kanlı Zırhı",
    "Kararma": "Tutulma",
    "Habaset": "Kötülük",
}


def katla(s):
    t = (s or "").translate(str.maketrans("İIıŞşĞğÜüÖöÇçÂâÎîÛû", "iiissgguuoo" "ccaaiiuu"))
    return re.sub(r"[^a-z0-9]", "", t.lower())


def al(url, sure=25):
    istek = urllib.request.Request(url, headers={"User-Agent": UA, "Accept": "*/*"})
    with urllib.request.urlopen(istek, timeout=sure) as r:
        return r.read()


def thumbsiz(url):
    temiz = url.split("?")[0]
    if "/thumb/" in temiz:
        return re.sub(r"/thumb/(.*)/[^/]+$", r"/\1", temiz)
    return temiz


def aday_urller(k):
    url = k["url"]
    temiz = url.split("?")[0]
    liste = [thumbsiz(url), temiz, url]
    if "wiki.leagueoflegends.com" in url:
        ad = urllib.parse.unquote(thumbsiz(url).rsplit("/", 1)[-1])
        h = hashlib.md5(ad.encode()).hexdigest()
        q = urllib.parse.quote(ad, safe="_.-()")
        liste.append(f"https://static.wikia.nocookie.net/leagueoflegends/images/{h[0]}/{h[:2]}/{q}")
        liste.append(f"https://leagueoflegends.fandom.com/wiki/Special:FilePath/{q}")
    if DD["ver"]:
        i = DD["harita"].get(katla(k.get("en", "")))
        if i:
            liste.append(f"https://ddragon.leagueoflegends.com/cdn/{DD['ver']}/img/item/{i}.png")
    sonuc = []
    for u in liste:
        if u not in sonuc:
            sonuc.append(u)
    return sonuc


def indir(k):
    for u in aday_urller(k):
        try:
            im = Image.open(io.BytesIO(al(u)))
            im.load()
            if min(im.size) >= 32:
                return im.convert("RGBA")
            HATALAR.append(f"{u} -> çok küçük {im.size}")
        except Exception as e:
            HATALAR.append(f"{u} -> {type(e).__name__}: {e}")
    return None


def kare(im):
    w, h = im.size
    k = min(w, h)
    sol, ust = (w - k) // 2, (h - k) // 2
    return im.crop((sol, ust, sol + k, ust + k)).resize((BOYUT, BOYUT), Image.LANCZOS)


def sayilar(t):
    return set(re.findall(r"\d+(?:[.,]\d+)?", t or ""))


def ddragon_yukle():
    try:
        ver = json.loads(al("https://ddragon.leagueoflegends.com/api/versions.json"))[0]
        veri = json.loads(al(f"https://ddragon.leagueoflegends.com/cdn/{ver}/data/en_US/item.json"))["data"]
        DD["ver"] = ver
        DD["harita"] = {katla(v["name"]): i for i, v in veri.items()}
        print("Data Dragon yedek kaynağı hazır:", ver, len(DD["harita"]), "eşya")
    except Exception as e:
        print("Data Dragon yok:", type(e).__name__, e)


def eslestir(items, kaynak):
    tr = {katla(k["tr"]): k for k in kaynak}
    anahtar = list(tr.keys())
    kullanilan = set()
    sonuc = {}
    kalan = []
    for it in items:
        n = katla(it["ad"])
        k = tr.get(n)
        if k is None:
            hedef = {katla(a): b for a, b in ALIAS.items()}.get(n)
            h = tr.get(katla(hedef)) if hedef else None
            if h is not None and h["tr"] not in kullanilan:
                k = h
        if k is None:
            y = difflib.get_close_matches(n, anahtar, n=1, cutoff=0.88)
            k = tr[y[0]] if y else None
        if k is None:
            kalan.append(it)
        else:
            sonuc[it["id"]] = k
            kullanilan.add(k["tr"])
    tahmin, bulunamadi = [], []
    for it in kalan:
        fiyat = it.get("fiyat") or 0
        say = sayilar(it.get("icerik"))
        adaylar = []
        for k in kaynak:
            if k["tr"] in kullanilan or not fiyat or k.get("fiyat") != fiyat:
                continue
            b = sayilar(k.get("nit"))
            if not b or not say:
                continue
            adaylar.append((len(say & b) / len(say | b), k))
        adaylar.sort(key=lambda x: -x[0])
        if adaylar and adaylar[0][0] >= 0.75 and (len(adaylar) == 1 or adaylar[0][0] - adaylar[1][0] >= 0.2):
            k = adaylar[0][1]
            sonuc[it["id"]] = k
            kullanilan.add(k["tr"])
            tahmin.append(f"{it['ad']} -> {k['tr']} ({adaylar[0][0]:.2f})")
        else:
            bulunamadi.append(it["ad"])
    return sonuc, tahmin, bulunamadi


def main():
    print("items.json var mı:", os.path.exists(f"{ASSETS}/items.json"),
          "| icons klasörü:", os.path.isdir(f"{ASSETS}/icons"))
    items = json.load(open(f"{ASSETS}/items.json", encoding="utf-8"))
    kaynak = json.load(open("ikon_url.json", encoding="utf-8"))
    ddragon_yukle()
    sonuc, tahmin, bulunamadi = eslestir(items, kaynak)
    byid = {it["id"]: it for it in items}

    def is_yap(a):
        iid, k = a
        im = indir(k)
        if im is None:
            return byid[iid]["ad"], False
        kare(im).save(f"{ASSETS}/icons/{iid}.png", "PNG")
        return byid[iid]["ad"], True

    with ThreadPoolExecutor(6) as ex:
        res = list(ex.map(is_yap, sonuc.items()))
    ok = sum(1 for _, o in res if o)
    print(f"Katalogda {len(items)} eşya, eşleşen {len(sonuc)}, yenilenen ikon {ok}")
    print("Nitelik/fiyat ile tahmini eşleşenler:", tahmin)
    print("İndirilemeyen:", [a for a, o in res if not o])
    print("Eşleşmeyen (eski ikon kaldı):", bulunamadi)
    for h in HATALAR[:6]:
        print("Hata örneği:", h)


if __name__ == "__main__":
    try:
        main()
    except Exception as e:
        print("İkon yenileme atlandı (hata):", type(e).__name__, e)
        sys.exit(0)
