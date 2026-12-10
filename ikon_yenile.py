# Derleme sırasında çalışır: ikon_url.json'daki bağlantılardan yüksek kaliteli ikonları indirir,
# app/src/main/assets/icons/<id>.png dosyalarının üzerine yazar. İndirilemeyen eski ikonda kalır.
import difflib
import io
import json
import re
import sys
import urllib.request
from concurrent.futures import ThreadPoolExecutor

from PIL import Image

ASSETS = "app/src/main/assets"
BOYUT = 96
UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124 Safari/537.36"


def katla(s):
    t = (s or "").translate(str.maketrans("İIıŞşĞğÜüÖöÇçÂâÎîÛû", "iiissggu" "uoo" "ccaaiiuu"))
    return re.sub(r"[^a-z0-9]", "", t.lower())


def aday_urller(url):
    temiz = url.split("?")[0]
    liste = []
    if "/thumb/" in temiz:
        liste.append(re.sub(r"/thumb/(.*)/[^/]+$", r"/\1", temiz))
    liste.append(temiz)
    if url != temiz:
        liste.append(url)
    gorulen = []
    for u in liste:
        if u not in gorulen:
            gorulen.append(u)
    return gorulen


def indir(url):
    for u in aday_urller(url):
        for _ in range(2):
            try:
                istek = urllib.request.Request(u, headers={"User-Agent": UA, "Accept": "image/*,*/*"})
                with urllib.request.urlopen(istek, timeout=25) as r:
                    veri = r.read()
                im = Image.open(io.BytesIO(veri))
                im.load()
                if min(im.size) >= 32:
                    return im.convert("RGBA")
            except Exception:
                pass
    return None


def kare(im):
    w, h = im.size
    k = min(w, h)
    sol, ust = (w - k) // 2, (h - k) // 2
    return im.crop((sol, ust, sol + k, ust + k)).resize((BOYUT, BOYUT), Image.LANCZOS)


def main():
    items = json.load(open(f"{ASSETS}/items.json", encoding="utf-8"))
    kaynak = json.load(open("ikon_url.json", encoding="utf-8"))
    tr = {katla(k["tr"]): k for k in kaynak}
    anahtarlar = list(tr.keys())
    isler = []
    eslesmeyen = []
    for it in items:
        n = katla(it["ad"])
        k = tr.get(n)
        if k is None:
            y = difflib.get_close_matches(n, anahtarlar, n=1, cutoff=0.88)
            k = tr[y[0]] if y else None
        if k is None:
            eslesmeyen.append(it["ad"])
        else:
            isler.append((it, k))

    def is_yap(a):
        it, k = a
        im = indir(k["url"])
        if im is None:
            return it["ad"], False
        kare(im).save(f"{ASSETS}/icons/{it['id']}.png", "PNG")
        return it["ad"], True

    with ThreadPoolExecutor(6) as ex:
        sonuc = list(ex.map(is_yap, isler))
    basarili = sum(1 for _, ok in sonuc if ok)
    print(f"Katalogda {len(items)} eşya, eşleşen {len(isler)}, yenilenen ikon {basarili}")
    print("İndirilemeyen:", [a for a, ok in sonuc if not ok])
    print("Eşleşmeyen (eski ikon kaldı):", eslesmeyen)


if __name__ == "__main__":
    try:
        main()
    except Exception as e:
        print("İkon yenileme atlandı:", e)
        sys.exit(0)
