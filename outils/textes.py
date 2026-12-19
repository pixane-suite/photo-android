"""Fabrique les textes (anglais par défaut, français) et les icônes de l'application. Usage : python outils/textes.py"""
import re
from pathlib import Path

APP = Path(__file__).resolve().parents[1] / "app/src/main"
TEXTES = [  # nom, anglais, français
    ("app", "Pixane Photo", "Pixane Photo"),
    ("ouvrir", "Open", "Ouvrir"),
    ("enregistrer", "Save", "Enregistrer"),
    ("annuler", "Undo", "Annuler"),
    ("retablir", "Redo", "Rétablir"),
    ("comparer", "Hold to see the photo before", "Maintenir pour voir la photo d'avant"),
    ("ajuster", "Fit to the screen", "Toute la photo"),
    ("toucher", "Touch", "Toucher"),
    ("entourer", "Outline", "Entourer"),
    ("pinceau", "Brush", "Pinceau"),
    ("main", "Hand", "Main"),
    ("texte", "Text", "Texte"),
    ("texte_titre", "TEXT", "TEXTE"),
    ("aide_texte", "Touch the photo where the text goes, then write. Drag to move it.",
     "Touchez la photo là où va le texte, puis écrivez. Glissez pour le déplacer."),
    ("votre_texte", "Your text", "Votre texte"),
    ("gras", "Bold", "Gras"),
    ("italique", "Italic", "Italique"),
    ("ombre", "Shadow", "Ombre"),
    ("angle", "Angle", "Angle"),
    ("poser", "Put on the photo", "Poser sur la photo"),
    ("enlever", "Discard", "Enlever"),
    ("aide_toucher", "Touch an object: the AI selects it whole. Touch another one to add it.",
     "Touchez un objet : l'IA le choisit en entier. Touchez-en un autre pour l'ajouter."),
    ("aide_entourer", "Draw around the object: the AI finds its exact outline.",
     "Entourez l'objet : l'IA trouve son contour exact."),
    ("aide_pinceau", "Paint over what must go (shadows and reflections too). With a pen, press harder for a wider stroke.",
     "Peignez ce qui doit partir (ombres et reflets aussi). Au stylet, appuyez plus fort pour un trait plus large."),
    ("aide_main", "Move the photo with a finger or the pen.", "Déplacez la photo au doigt ou au stylet."),
    ("aide_stylet", "Pen: its button or its eraser removes from the selection. Two fingers: move and zoom.",
     "Stylet : son bouton ou sa gomme retire du choix. Deux doigts : déplacer et zoomer."),
    ("ajouter", "Add", "Ajouter"),
    ("retirer", "Remove", "Retirer"),
    ("taille", "Size", "Taille"),
    ("vider", "Clear the selection", "Vider le choix"),
    ("effacer", "Erase", "Effacer"),
    ("effacer_aide", "Removes what is selected and rebuilds the background", "Enlève ce qui est choisi et refait le fond"),
    ("agrandir", "Upscale", "Upscale"),
    ("agrandir_aide", "More definition, recalculated by the AI", "Plus de définition, recalculée par l'IA"),
    ("trop_grand", "This photo is already too large for this upscale.", "Cette photo est déjà trop grande pour cet upscale."),
    ("ia", "ARTIFICIAL INTELLIGENCE", "INTELLIGENCE ARTIFICIELLE"),
    ("choix", "SELECTION", "CHOIX"),
    ("accueil", "Open a photo to begin", "Ouvrez une photo pour commencer"),
    ("accueil_aide", "Everything is computed on the tablet: your photos are never sent anywhere.",
     "Tout est calculé sur la tablette : vos photos ne partent nulle part."),
    ("pret", "Ready", "Prêt"),
    ("prepare", "Preparing the AI (first time only)…", "Préparation de l'IA (la première fois seulement)…"),
    ("ouverture", "Opening the photo…", "Ouverture de la photo…"),
    ("regarde", "The AI is looking at the photo…", "L'IA regarde la photo…"),
    ("cherche", "Looking for the object…", "Recherche de l'objet…"),
    ("efface", "Erasing…", "Effacement…"),
    ("agrandit", "Upscaling…", "Agrandissement…"),
    ("enregistre", "Saving…", "Enregistrement…"),
    ("enregistree", "Saved in Pictures/Pixane", "Enregistrée dans Pictures/Pixane"),
    ("rien", "Nothing found here: outline the object or use the brush.",
     "Rien trouvé ici : entourez l'objet ou prenez le pinceau."),
    ("erreur", "It did not work: %1$s", "Cela n'a pas marché : %1$s"),
    ("memoire", "Not enough memory for this photo.", "Pas assez de mémoire pour cette photo."),
    ("arreter", "Stop", "Arrêter"),
    ("quitter", "Leave without saving?", "Quitter sans enregistrer ?"),
    ("quitter_texte", "The changes to this photo will be lost.", "Les changements faits à cette photo seront perdus."),
    ("perdre", "Leave", "Quitter"),
    ("rester", "Stay", "Rester"),
    ("autre", "Open another photo?", "Ouvrir une autre photo ?"),
    ("continuer", "Open", "Ouvrir"),
    ("mesures", "Measured times", "Temps mesurés"),
    ("fermer", "Close", "Fermer"),
    ("affichage", "Display", "Affichage"),
    ("bordeaux", "Burgundy", "Bordeaux"),
    ("rouge", "Red", "Rouge"),
    ("orange", "Orange", "Orange"),
    ("vert", "Green", "Vert"),
    ("turquoise", "Teal", "Turquoise"),
    ("bleu", "Blue", "Bleu"),
    ("violet", "Purple", "Violet"),
    ("couleur", "Colour", "Couleur"),
    ("taille_interface", "Whole interface", "Toute l'interface"),
    ("taille_texte", "Text", "Texte"),
    ("taille_icones", "Icons", "Icônes"),
    ("tailles_normales", "Normal sizes", "Tailles normales"),
    ("aide_tailles", "Applied at once and kept. The photo itself does not change.",
     "Appliqué tout de suite et gardé. La photo, elle, ne change pas."),
    ("aucune", "Nothing measured yet.", "Rien de mesuré pour l'instant."),
    ("jpeg", "JPEG (small file)", "JPEG (fichier léger)"),
    ("png", "PNG (no loss)", "PNG (sans perte)"),
]
ICONES = ("ouvrir", "enregistrer", "annuler", "retablir", "ajuster", "baguette", "lasso", "pinceau", "texte", "main", "effacer", "upscale")


def textes():
    for dossier, i in (("values", 1), ("values-fr", 2)):
        d = APP / "res" / dossier
        d.mkdir(parents=True, exist_ok=True)
        lignes = [f'    <string name="{t[0]}">' + t[i].replace("&", "&amp;").replace("'", "\\'") + "</string>" for t in TEXTES]
        (d / "strings.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + "\n".join(lignes) + "\n</resources>\n",
                                       encoding="utf-8", newline="\n")


def icones():
    """Les dessins de Pixane Photo (PC), chaque forme changée en chemin."""
    source = Path("D:/retouche-ia/pixane/icones.py").read_text(encoding="utf-8")
    r_ = lambda v: f"{v:g}"
    sortie = ["package pixane.app", "", "/** Icônes de Pixane Photo (24 × 24, au trait) ; fabriqué par outils/textes.py. Deuxième texte : en couleur d'accent. */",
              "object Traces {"]
    for nom in ICONES:
        m = re.search(r'^    "' + nom + r'": ((?:\s*\'[^\n]*\',?\n)+)', source, re.M)
        brut = "".join(re.findall(r"'([^'\n]*)'", m.group(1)))
        noir, accent = [], []
        for balise, a in re.findall(r"<(\w+)([^>]*?)/?>", brut):
            def n(k):
                v = re.search(r"(?<![\w-])" + k + r'="([^"]*)"', a)
                return float(v[1]) if v else 0.0
            if balise == "path":
                d = re.search(r'(?<![\w-])d="([^"]*)"', a)[1]
            elif balise == "circle":
                x, y, r = n("cx"), n("cy"), n("r")
                d = f"M{r_(x - r)} {r_(y)}a{r_(r)} {r_(r)} 0 1 0 {r_(2 * r)} 0a{r_(r)} {r_(r)} 0 1 0 {r_(-2 * r)} 0z"
            elif balise == "rect":
                x, y, r = n("x"), n("y"), n("rx")
                w, h = n("width") - 2 * r, n("height") - 2 * r
                q = f"a{r_(r)} {r_(r)} 0 0 1 "
                d = (f"M{r_(x + r)} {r_(y)}h{r_(w)}{q}{r_(r)} {r_(r)}v{r_(h)}{q}{r_(-r)} {r_(r)}h{r_(-w)}{q}{r_(-r)} {r_(-r)}"
                     f"v{r_(-h)}{q}{r_(r)} {r_(-r)}z")
            else:
                raise SystemExit(f"{nom} : {balise} pas prévu")
            (accent if 'stroke="A"' in a else noir).append(d)
        sortie.append(f'    val {nom} = "{" ".join(noir)}" to\n        "{" ".join(accent)}"')
    sortie.append('    val oeil = "M2.5 12C4.5 7.8 8 5.5 12 5.5s7.5 2.3 9.5 6.5c-2 4.2-5.5 6.5-9.5 6.5S4.5 16.2 2.5 12z" to\n'
                  '        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z"')
    sortie.append('    val tailles = "M3 18.5 8.5 5 14 18.5M5 14h7" to "M18 7v11M15.3 9.7 18 7l2.7 2.7M15.3 15.3 18 18l2.7-2.7"')
    sortie.append('    val montre = "M4 13a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z M9.5 2.5h5" to "M12 8.5V13l3 2"')
    (APP / "kotlin/pixane/app/Traces.kt").write_text("\n".join(sortie + ["}"]) + "\n", encoding="utf-8", newline="\n")


textes()
icones()
print(len(TEXTES), "textes,", len(ICONES) + 2, "icônes")
