"""Écrit les tutoriels (docs/tutoriels), leurs listes dans les guides, puis recopie les guides dans les README. Vérifie chaque lien."""
import re
import sys
from pathlib import Path

R = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(R / "outils/tutos"))
import textes_en
import textes_fr


def entre(f, marque, corps):
    s = f.read_text(encoding="utf-8"); a, b = f"<!-- {marque} -->", f"<!-- /{marque} -->"
    i, j = s.index(a) + len(a), s.index(b)
    f.write_text(s[:i] + "\n" + corps.strip("\n") + "\n" + s[j:], encoding="utf-8", newline="\n")


for langue, T, guide, lisez in (("fr", textes_fr.T, "GUIDE.md", "README.md"), ("en", textes_en.T, "GUIDE_en.md", "README.en.md")):
    d = R / "docs/tutoriels" / langue; d.mkdir(parents=True, exist_ok=True)
    autre = textes_en.T if langue == "fr" else textes_fr.T
    for v in d.glob("*.md"): v.unlink()
    for n, (nom, titre, texte) in enumerate(T):
        bas = []
        if n: bas.append(f"← [{T[n - 1][1]}]({T[n - 1][0]}.md)")
        bas.append("[Guide](../../" + guide + ")")
        if n + 1 < len(T): bas.append(f"[{T[n + 1][1]}]({T[n + 1][0]}.md) →")
        lien = f"[{'English' if langue == 'fr' else 'Français'}](../{'en' if langue == 'fr' else 'fr'}/{autre[n][0]}.md)"
        (d / f"{nom}.md").write_text(f"# {n + 1}. {titre}\n\n{lien}\n\n{texte.strip()}\n\n---\n\n{' · '.join(bas)}\n", encoding="utf-8", newline="\n")
    liste = "\n".join(f"{n}. [{t}](tutoriels/{langue}/{f}.md)" for n, (f, t, _) in enumerate(T, 1))
    g = R / "docs" / guide; entre(g, "tutoriels", liste)
    corps = g.read_text(encoding="utf-8").split("\n", 1)[1].replace("](tutoriels/", "](docs/tutoriels/").replace("\n## ", "\n### ")
    entre(R / lisez, "guide", corps)

manque = 0
for f in [*R.glob("*.md"), *(R / "docs").rglob("*.md")]:
    if f.name in ("JOURNAL.md", "CLAUDE.md"): continue
    for lien in re.findall(r"\]\(([^)#\s]+)(?:#[^)]*)?\)", f.read_text(encoding="utf-8")):
        if not lien.startswith(("http", "../../")) or (lien.startswith("../../") and f.parent != R):
            if not (f.parent / lien).exists(): print("lien mort :", f.relative_to(R), lien); manque += 1
print("documents écrits ;", manque, "lien(s) mort(s)")
