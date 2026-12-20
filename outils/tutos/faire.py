"""Toutes les captures des tutoriels : python outils/tutos/faire.py fr|en [numéros]. Photo d'exemple : Pictures/voiture.jpg
sur la tablette simulée (photo d'Alf van Beem, domaine public)."""
import math
import sys

from tablette import *

t = Tablette(sys.argv[1])
voulus = sys.argv[2:]


def haut():
    for _ in range(3):
        sh("input swipe 1982 500 1982 1250 250")
    time.sleep(0.6)


def couleur(code):
    t.voir("=" + code)
    t.toucher("=" + code)
    haut()


def courbe(f, n=28):
    return [f(k / n) for k in range(n + 1)]


def t01():
    t.relancer()
    t.capture("01-1", [("ouvrir", 1), ("page_blanche", 1), "mes_dessins"])
    t.photo()
    t.capture("01-2", ["onglet_photo", "recadrer", "photo_titre", "annuler", "enregistrer"])
    t.toucher("enregistrer")
    t.capture("01-3", ["jpeg", "png"], (0, 0, 1280, 744))


def t02():
    t.relancer(); t.photo(); t.toucher("recadrer", "=3:2")
    t.capture("02-1", [(326, 290), "=3:2", "^redresser", ("^recadrer", -1), "tourner_g"])


def t03():
    t.relancer(); t.photo(); t.toucher("lumiere", "auto")
    time.sleep(1.5)
    t.capture("03-1", ["auto", "^l_lumiere", "appliquer", "comparer"])
    t.toucher("remettre", "filtres", "fi_film")
    time.sleep(1.5)
    t.capture("03-2", ["fi_film"])


def t04():
    t.relancer(); t.photo(); t.toucher("retouche")
    sh("input stylus tap 440 380"); time.sleep(1)
    for y in range(380, 545, 32):
        t.trait([(800 + k * 9, y) for k in range(20)])
    t.capture("04-1", ["r_tampon", "source", "^taille", (440, 380), (1010, 400)])


def t05():
    t.relancer(); t.photo(); t.toucher("texte")
    sh("input stylus tap 1000 1180"); time.sleep(1)
    x0, y0, x1, y1 = t.ou("votre_texte")
    sh(f"input tap {(x0 + x1) // 2} {(y0 + y1) // 2}"); time.sleep(1)
    sh("input text 'Grand%sPrix'"); time.sleep(1)
    t.capture("05-1", [("=Grand Prix", 0), "^taille", "poser"])
    # avec sa propre police : Download/Lobster.ttf (licence OFL) sur la tablette simulée
    t.toucher("ajouter_police"); time.sleep(2)
    if not any(x == "Lobster.ttf" for x, _ in t.elements()):
        t.toucher("=Show roots"); x0, y0, x1, y1 = t.ou("^Download"); sh(f"input tap {(x0 + x1) // 2} {(y0 + y1) // 2}"); time.sleep(1.5)
    t.toucher("=Lobster.ttf"); time.sleep(2)
    t.capture("05-2", ["=Lobster Regular", "ajouter_police"])


def t06():
    t.relancer(); t.photo(); t.toucher("onglet_ia", "toucher"); t.pret()
    sh("input tap 845 400"); time.sleep(3); t.pret()
    sh("input tap 900 565"); time.sleep(3); t.pret()
    t.capture("06-1", [(1000, 400), "toucher", "retirer", "effacer"])
    t.toucher("effacer"); t.pret()
    t.capture("06-2", ["annuler", "comparer"])
    t.capture("07-1", [("^agrandir", 0), ("^agrandir", 1)])


def tableau():
    """Page blanche, puis les trois calques du voilier (ciel, mer, bateau : D:/dev-pixane/android/dessin), insérés à la taille de la page."""
    sh("content delete --uri content://media/external/images/media --where \"_display_name LIKE 'Pixane_%'\"")  # images du banc d'essai : elles passeraient devant
    t.toucher("page_blanche", lequel=0); t.toucher("^page_paysage"); t.pret(); t.toucher("onglet_dessin")
    for n in ("ciel", "mer", "bateau"):
        sh(f"rm -f /sdcard/Pictures/calque-*.png")
        adb("push", f"D:/dev-pixane/android/dessin/{n}.png", f"/sdcard/Pictures/calque-{n}.png")
        sh(f"am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/calque-{n}.png"); time.sleep(2)
        t.toucher("selection", "inserer"); time.sleep(3)
        b = t.ou("^Photo taken")  # la plus récente d'abord ; ce choix est dans la langue de la tablette
        sh(f"input tap {(b[0] + b[2]) // 2} {(b[1] + b[3]) // 2}"); time.sleep(3)
        t.ou("poser_ici")
        t.trait([(1675 + 13.05 * k, 1155 + 8.15 * k) for k in range(21)])
        t.toucher("poser_ici"); t.pret()
    t.toucher("dessiner", "b_gouache", "b_gouache"); couleur("#C62828")  # deux fois : ouvrir puis ranger les modèles
    t.trait([(864 + 4 * k, 424) for k in range(10)])  # le pavillon : la couleur entre dans « Récentes »


def t08():
    t.relancer(); tableau()
    t.capture("08-1", ["dessiner", "b_gouache", "^taille", "gomme"])
    t.voir("recentes")
    t.capture("08-2", [("pipette", -1), "=#C62828", "recentes"])
    haut(); t.toucher("^calques")
    t.capture("09-1", ["^calques", "c_ajouter", ("^c_masquer", 0), "^c_opacite", "melange"])
    t.toucher("plein"); t.toucher("couleur")
    t.capture("12-1", ["deplacer_barre", "outils", "couleur", "plein_sortir"], (0, 0, 2560, 1600))
    t.toucher("couleur", "plein_sortir", "^crayons", "b_stylo"); time.sleep(2)
    t.capture("08-3", ["b_stylo", "^modeles_voir", "v_stylo_bille"])


def t10():
    t.relancer(); t.toucher("page_blanche", lequel=0); t.toucher("^page_carree"); t.pret(); t.toucher("onglet_dessin", "b_plume")
    t.voir("s_rosace"); t.toucher("s_rosace"); haut()
    cx, cy = 1073, 779
    for code, r0, r1, a0, a1 in (("#8E1F3B", 60, 420, 0, .9), ("#00897B", 420, 130, .25, .6), ("#FF7010", 470, 300, -.3, .5), ("#1F3A8A", 180, 190, 0, .78)):
        couleur(code)
        t.trait(courbe(lambda u: (cx + (r0 + (r1 - r0) * u) * math.cos(a0 + (a1 - a0) * u), cy + (r0 + (r1 - r0) * u) * math.sin(a0 + (a1 - a0) * u))))
    t.voir("s_rosace")
    t.capture("10-2", ["s_rosace"])
    haut(); t.toucher("selection")
    t.trait(courbe(lambda u: (1073 + 260 * math.cos(6.4 * u), 540 + 210 * math.sin(6.4 * u)), 40)); time.sleep(1.5)
    t.trait([(1073, 540), (1200, 620), (1330, 700)])
    t.capture("11-1", ["selection", "copier", "poser_ici"])
    t.toucher("poser_ici")


def t10b():
    t.relancer(); t.toucher("page_blanche", lequel=0); t.toucher("^page_paysage"); t.pret(); t.toucher("onglet_dessin", "b_feutre"); couleur("#1F2328")
    t.toucher("formes", "f_rectangle"); t.trait([(500, 800), (800, 950), (1050, 1200)])
    t.toucher("f_triangle"); t.trait([(430, 480), (800, 650), (1120, 800)])
    t.toucher("f_ellipse", "regulier"); t.trait([(1400, 380), (1500, 480), (1620, 600)])
    t.toucher("remplir")
    for code, x, y in (("#FFC928", 1510, 490), ("#C62828", 775, 700)):
        couleur(code); sh(f"input stylus tap {x} {y}"); time.sleep(1.2); t.pret()
    t.toucher("formes"); t.capture("10-1", ["formes", "f_rectangle", "regulier", "remplir"])


def t10c():
    t.relancer(); t.toucher("page_blanche", lequel=0); t.toucher("^page_paysage"); t.pret(); t.toucher("onglet_dessin", "b_plume"); couleur("#8E1F3B")
    t.toucher("formes", "f_courbe")
    t.trait([(350 + 60 * k, 1000) for k in range(21)]); t.trait([(750, 1000 - 40 * k) for k in range(11)]); t.trait([(1150, 1000 - 12 * k) for k in range(11)])
    t.toucher("poser_ici")
    t.trait([(350 + 60 * k, 700) for k in range(21)]); t.trait([(750, 700 - 34 * k) for k in range(11)]); t.trait([(1150, 700 + 24 * k) for k in range(11)])
    t.capture("10-3", ["f_courbe", (690, 360), "poser_ici"])


def t12():
    t.relancer(); t.toucher("affichage")
    t.capture("12-2", ["couleur", "taille_interface", "main_dessine", "entrees"])


def t13():
    t.relancer(); t.photo(); t.toucher("affichage")
    for _ in range(4):
        sh("input swipe 1280 1050 1280 500 300"); time.sleep(.5)
    t.toucher("activer_suite"); t.capture("13-1", ["case_accepte", "activer"])
    t.toucher("case_accepte", "activer"); t.toucher("fermer"); t.toucher("onglet_ia"); time.sleep(1); t.pret()
    t.voir("autre_ia"); t.toucher("autre_ia"); time.sleep(3)
    t.capture("13-2", ["case_droit", "choisir_appli"])


for nom, f in list(globals().items()):
    if re.fullmatch(r"t\d\d\w?", nom) and (not voulus or nom[1:] in voulus):
        try:
            f()
        except SystemExit as x:
            adb("exec-out", "true"); Image.open(io.BytesIO(adb("exec-out", "screencap -p"))).convert("RGB").resize((1280, 800)).save(f"D:/dev-pixane/android/echec-{t.langue}-{nom}.jpg")
            print("ECHEC", nom, x, flush=True)
