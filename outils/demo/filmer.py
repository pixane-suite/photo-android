"""Filme le voilier peint dans la vraie application, sur la tablette simulée (version compilée avec -Psimulee -Pdemo=<dossier>).
python outils/demo/filmer.py <dossier de sortie> : écrit brut.mp4 et plan.json (moments, vitesse voulue, légendes), lus par monter.py."""
import json
import subprocess
import sys
import time
from itertools import groupby

sys.path.insert(0, str(__import__("pathlib").Path(__file__).resolve().parents[1] / "tutos"))
from tablette import *

D = sys.argv[1]
ESSAI = "essai" in sys.argv  # un trait sur cent : pour vérifier le déroulement
t = Tablette("fr")
plan = []


def groupes(f):
    l = [x.split(" ")[:2] for x in open(f"{D}/{f}.txt").read().split("\n")[1:] if x]
    i = 0; r = []
    for k, g in groupby(l):
        n = len(list(g)); r.append((i, i + n, k[0], float(k[1]))); i += n
    return r


def moment(duree, fr, en, f):
    """duree : secondes voulues dans la vidéo (None : vitesse réelle)."""
    a = time.time(); f(); plan.append((a - debut, time.time() - debut, duree, fr, en)); print(f"{time.time() - debut:7.1f} s  {fr}", flush=True)


def jouer(f, de, a, par=0):
    if ESSAI and par: de = max(de, a - max(5, (a - de) // 100))
    sh("logcat -c")
    sh(f"am broadcast -a pixane.demo -p {PAQUET} --es f {f} --ei de {de} --ei a {a} --ei par {par}")
    fin = time.time() + 3000
    while time.time() < fin:
        s = sh("logcat -d -s PixaneDemo")
        if " E PixaneDemo" in s: raise SystemExit(s)
        if f"fini {f} {de} {a}." in s: return
        time.sleep(0.15)
    raise SystemExit("trop long")


def doigt(cle, lequel=0):
    """La place est cherchée avant : seul l'appui est filmé."""
    b = t.ou(cle, lequel); x, y = (b[0] + b[2]) // 2, (b[1] + b[3]) // 2
    return lambda: (time.sleep(0.5), sh(f"input tap {x} {y}"), time.sleep(0.9))


def taille(vers):
    b = t.ou("^taille"); y = b[3] + 34; x0, x1 = b[0] + 8, 2530; u = lambda v: x0 + (x1 - x0) * (v ** .5 - 1) / 19
    return lambda: (time.sleep(0.3), sh(f"input swipe {u(26):.0f} {y} {u(vers):.0f} {y} 700"), time.sleep(0.5))


def couche(f, nom, en, lents, durees):
    """Des traits à vitesse réelle, quelques-uns un peu plus vite, puis le reste accéléré."""
    for k, ((de, a, b, n), d) in enumerate(zip(groupes(f), durees)):
        o, oe = ("Pastel", "Pastel") if b == "PASTEL" else ("Gouache", "Gouache")
        if b == "PASTEL": moment(None, "Changer d'outil : le pastel", "Changing tool: pastel", doigt("b_pastel"))
        elif k and f == "ciel" and n == 15: moment(None, "Retour à la gouache, plus fine", "Back to gouache, finer", doigt("b_gouache"))
        v = lents[k] if k < len(lents) else 0
        fr, e2 = f"{nom} · {o}, taille {n:.0f}", f"{en} · {oe}, size {n:.0f}"
        if v: moment(None, fr, e2, lambda: jouer(f, de, de + v))
        m = min(a, de + v + (160 if v else 0))
        if v: moment(3, fr, e2, lambda: jouer(f, de + v, m, 2))
        moment(d, fr, e2, lambda: jouer(f, m, a, 400))


sh("settings put system show_touches 1; wm density 250")  # interface un peu plus petite : la couleur en cours se voit
time.sleep(3)
t.relancer(); t.toucher("page_blanche", lequel=0)
paysage = doigt("^page_paysage")
sh("rm -f /sdcard/demo.mp4")
film = subprocess.Popen([ADB, "-s", "emulator-5554", "shell", "screenrecord --time-limit 0 --size 1920x1200 --bit-rate 16000000 /sdcard/demo.mp4"])
debut = time.time(); time.sleep(2)
try:
    moment(None, "Une page blanche", "A blank page", paysage); t.pret()
    moment(None, "Onglet Dessin", "Drawing tab", doigt("onglet_dessin"))
    moment(None, "Choisir la gouache", "Choosing gouache", doigt("b_gouache"))
    moment(None, "Régler la taille", "Setting the size", taille(110))
    couche("ciel", "Calque 1, le ciel", "Layer 1, the sky", [7, 0, 4, 0, 0], [4, 5, 5, 5, 5])
    for f, nom, en, lents, durees in (("mer", "Calque 2, la mer", "Layer 2, the sea", [5, 4], [4, 5, 5, 5]), ("bateau", "", "", [], [])):
        n = 2 if f == "mer" else 3
        moment(None, "Les calques", "The layers", doigt("^calques"))
        moment(None, f"Un nouveau calque pour {'la mer' if n == 2 else 'le bateau'}", f"A new layer for the {'sea' if n == 2 else 'boat'}", doigt("c_ajouter"))
        moment(None, "Retour aux crayons", "Back to the pencils", doigt("crayons"))
        if n == 2: couche(f, nom, en, lents, durees)
    parties = [("la grande voile", "the mainsail", 0, 17104, 7), ("le foc", "the jib", 17104, 26587, 5), ("le mât et la bôme", "the mast and the boom", 26587, 32270, 4),
               ("la cabine", "the cabin", 32270, 35157, 3), ("la coque", "the hull", 35157, 45319, 6)]
    for nom, en, de, a, d in parties:
        fr, e2 = f"Calque 3, {nom} · Gouache", f"Layer 3, {en} · Gouache"
        moment(None, fr, e2, lambda: jouer("bateau", de, de + 4))
        moment(2.5, fr, e2, lambda: jouer("bateau", de + 4, de + 120, 2))
        moment(d, fr, e2, lambda: jouer("bateau", de + 120, a, 400))
    moment(None, "Choisir la plume", "Choosing the ink pen", doigt("b_plume"))
    moment(9, "Calque 3, les cordages · Plume", "Layer 3, the rigging · Ink pen", lambda: jouer("bateau", 45319, 45341))
    moment(None, "Le pavillon · Gouache", "The flag · Gouache", lambda: jouer("bateau", 45341, 45343))
    moment(None, "Les trois calques", "The three layers", doigt("^calques"))
    moment(None, "Masquer le bateau…", "Hiding the boat…", doigt("^c_masquer"))
    t.ou("^c_montrer")
    moment(None, "… et le remontrer", "… and showing it again", doigt("^c_montrer"))
    moment(None, "Plein écran", "Full screen", doigt("plein")); time.sleep(1)
    moment(None, "Le tableau fini", "The finished painting", lambda: time.sleep(4))
finally:
    sh("pkill -INT screenrecord"); film.wait(60); sh("settings put system show_touches 0; wm density reset")
    json.dump(plan, open(f"{D}/plan.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    adb("pull", "/sdcard/demo.mp4", f"{D}/brut.mp4")
print("termine")
