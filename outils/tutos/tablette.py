"""Captures des tutoriels, sur la tablette simulée (version publique compilée avec -Psimulee). Les boutons sont trouvés par leur
texte, dans la langue demandée ; les numéros sont ajoutés après coup, là où se trouve le bouton."""
import io
import re
import subprocess
import time
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ADB = "D:/dev-pixane/android/sdk/platform-tools/adb.exe"
PAQUET = "be.chrypox.pixanephoto"
RACINE = Path(__file__).resolve().parents[2]


def adb(*a):
    return subprocess.run([ADB, "-s", "emulator-5554", *a], capture_output=True, timeout=120).stdout


def sh(c):
    return adb("shell", c).decode("utf-8", "replace")


class Tablette:
    def __init__(self, langue):
        self.langue = langue
        s = (RACINE / f"app/src/main/res/values{'-fr' if langue == 'fr' else ''}/strings.xml").read_text(encoding="utf-8")
        self.textes = {n: t.replace("\\'", "'").replace("&amp;", "&") for n, t in re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>', s, re.S)}
        self.sortie = RACINE / f"docs/tutoriels/{langue}/images"
        self.sortie.mkdir(parents=True, exist_ok=True)

    def elements(self):
        s = adb("exec-out", "uiautomator dump /dev/tty").decode("utf-8", "replace")
        for m in re.finditer(r'<node [^>]*?>', s):
            n = m.group(0)
            b = list(map(int, re.search(r'bounds="\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]"', n).groups()))
            import html
            for a in ("text", "content-desc"):
                t = html.unescape(re.search(f' {a}="([^"]*)"', n).group(1))
                if t:
                    yield t, b

    def ou(self, cle, lequel=0, delai=20):
        """cle : nom d'un texte de l'application, ou « =texte exact », ou « ^début du texte »."""
        fin = time.time() + delai
        while True:
            if cle[0] == "=":
                trouves = [b for t, b in self.elements() if t == cle[1:]]
            elif cle[0] == "^":
                trouves = [b for t, b in self.elements() if t.startswith(self.textes.get(cle[1:], cle[1:]))]
            else:
                trouves = [b for t, b in self.elements() if t == self.textes[cle]]
            trouves = [b for b in trouves if b[2] > b[0] and b[3] > b[1]]
            if len(trouves) > (lequel if lequel >= 0 else -lequel - 1):
                return trouves[lequel]
            if time.time() > fin:
                raise SystemExit(f"{self.langue} : pas trouvé « {cle} »")
            time.sleep(0.3)

    def toucher(self, *cles, lequel=0):
        for c in cles:
            x0, y0, x1, y1 = self.ou(c, lequel)
            sh(f"input tap {(x0 + x1) // 2} {(y0 + y1) // 2}")
            time.sleep(0.8)

    def voir(self, cle, x=1982):
        """Fait défiler le panneau de droite jusqu'à ce texte."""
        for _ in range(8):
            try:
                b = self.ou(cle, delai=0)
                if b[3] < 1330:
                    return b
            except SystemExit:
                pass
            sh(f"input swipe {x} 1150 {x} 750 400")
            time.sleep(0.8)
        raise SystemExit(f"{self.langue} : pas vu « {cle} »")

    def trait(self, points, outil="stylus"):
        """Un trait à la main (points de l'écran)."""
        c = [f"input {outil} motionevent DOWN {points[0][0]:.0f} {points[0][1]:.0f}"]
        c += [f"input {outil} motionevent MOVE {x:.0f} {y:.0f}" for x, y in points[1:]]
        c.append(f"input {outil} motionevent UP {points[-1][0]:.0f} {points[-1][1]:.0f}")
        sh("; ".join(c))
        time.sleep(0.4)

    def relancer(self, vider=True):
        if vider:
            sh(f"pm clear {PAQUET}")
        sh(f"cmd locale set-app-locales {PAQUET} --locales {'fr-FR' if self.langue == 'fr' else 'en-GB'}")
        sh(f"am force-stop {PAQUET}; am start -W -n {PAQUET}/pixane.app.Principale")
        self.ou("ouvrir")
        time.sleep(1)

    def photo(self, nom="voiture.jpg"):
        """Ouvre la photo d'exemple, par « Ouvrir avec »."""
        s = sh(f"content query --uri content://media/external/images/media --projection _id:_display_name")
        i = re.search(r"_id=(\d+), _display_name=" + re.escape(nom), s).group(1)
        sh(f"am start -W -a android.intent.action.VIEW -d content://media/external/images/media/{i} -t image/jpeg --grant-read-uri-permission -n {PAQUET}/pixane.app.Principale")
        time.sleep(3)
        self.pret()

    def pret(self, delai=180):
        self.ou("^pret", delai=delai)
        time.sleep(0.6)

    def capture(self, nom, reperes=(), cadre=None):
        """reperes : (cle ou (x, y), [lequel]) numérotés dans l'ordre ; cadre : (x0, y0, x1, y1) à garder."""
        places = []
        for r in reperes:
            if isinstance(r, tuple) and isinstance(r[0], (int, float)):
                places.append(r)
            else:
                cle, n = r if isinstance(r, tuple) else (r, 0)
                b = self.ou(cle, n)
                # sans cacher le bouton : sous la barre du haut, à droite dans la colonne, sinon à gauche du texte
                if b[3] < 175: places.append(((b[0] + b[2]) / 2, b[3] + 24))
                elif b[2] < 170: places.append((b[2] + 8, b[1] + 30))
                else: places.append((b[0] - (112 if cle.startswith('case_') else 38), (b[1] + b[3]) / 2))  # à gauche de la case à cocher
        i = Image.open(io.BytesIO(adb("exec-out", "screencap -p"))).convert("RGB")
        d = ImageDraw.Draw(i)
        f = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 38)
        for n, (x, y) in enumerate(places, 1):
            x, y = max(x, 36), max(y, 36)
            d.ellipse((x - 30, y - 30, x + 30, y + 30), fill="white")
            d.ellipse((x - 26, y - 26, x + 26, y + 26), fill=(198, 40, 40))
            d.text((x, y - 2), str(n), fill="white", font=f, anchor="mm")
        i = i.crop(cadre or (0, 0, 2560, 1488))  # sans la barre d'Android
        i.thumbnail((1500, 1500), Image.LANCZOS)
        i.save(self.sortie / f"{nom}.webp", quality=84, method=6)
        print(self.langue, nom, i.size, flush=True)
