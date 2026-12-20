"""L'image de tous les crayons, en français et en anglais, pour la page GitHub et les guides.

D'abord : gradle :banc:run --args="cases <traits.png>" (les vrais traits de l'application), puis : python outils/planche_crayons.py <traits.png>
"""
import re
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

R = Path(__file__).resolve().parent.parent
s = (R / "outils/textes.py").read_text(encoding="utf-8")
noms = {c: (en, fr) for c, en, fr in re.findall(r'^    \("([^"]+)", "([^"]*)", "([^"]*)"\),', s, re.M)}
k = (R / "coeur/src/main/kotlin/pixane/coeur/Variantes.kt").read_text(encoding="utf-8")
familles = []
for f, m in re.findall(r'    famille\(Brosse\.(\w+)\)|modele\("(\w+)"', k):
    if f: familles.append((f, [(f, "v_classique")]))
    else: familles[-1][1].append((f"{familles[-1][0]}_{m}",) * 2)
traits = Image.open(sys.argv[1]); H = 150; L = traits.width
assert traits.height == H * sum(len(m) for _, m in familles)

COL, PAS, HAUT, BORD = 8, 224, 112, 28
police = lambda t, gras=False: ImageFont.truetype(f"C:/Windows/Fonts/segoeui{'b' if gras else ''}.ttf", t)
lignes = sum((len(m) + COL - 1) // COL for _, m in familles)
for n, (langue, titre) in enumerate((("en", "Pixane Photo for Android: {} pencils and brushes"), ("fr", "Pixane Photo pour Android : {} crayons et pinceaux"))):
    total = sum(len(m) for _, m in familles)
    i = Image.new("RGB", (2 * BORD + COL * PAS, 120 + len(familles) * 58 + lignes * (HAUT + 10) + BORD), "#EEF1F6"); d = ImageDraw.Draw(i)
    d.text((BORD, 34), titre.format(total), fill="#8E1F3B", font=police(44, True))
    y = 120; rang = 0
    for f, modeles in familles:
        nom = noms["b_" + f.lower()][n]
        d.text((BORD + 4, y + 8), nom, fill="#1F2328", font=police(30, True))
        d.text((BORD + 18 + d.textlength(nom, font=police(30, True)), y + 16), str(len(modeles)), fill="#6B7280", font=police(23)); y += 54
        for j, (cle, texte) in enumerate(modeles):
            if j and j % COL == 0: y += HAUT + 10
            x = BORD + j % COL * PAS
            d.rounded_rectangle((x + 4, y, x + PAS - 5, y + HAUT), 14, fill="white")
            t = traits.crop((0, rang * H, L, rang * H + H)).resize((L * 72 // H, 72), Image.LANCZOS); rang += 1
            i.paste(t, (x + (PAS - t.width) // 2, y + 4), t)
            e = noms.get(texte) or noms[texte]
            p = 21
            while d.textlength(e[n], font=police(p)) > PAS - 18: p -= 1
            d.text((x + PAS / 2, y + HAUT - 19), e[n], fill="#3F4754", font=police(p), anchor="mm")
        y += HAUT + 14
    i = i.crop((0, 0, i.width, y + BORD - 10))
    (R / "docs/images").mkdir(exist_ok=True)
    i.save(R / f"docs/images/crayons-{langue}.webp", quality=88, method=6); print(langue, total, "modèles", i.size)
