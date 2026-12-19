"""Essais visibles : touche un bouton de l'application par son texte, en attendant qu'il apparaisse.
Usage : python outils/toucher.py "Texte" ["Texte suivant"…]   (« ?Texte » : attendre seulement qu'il soit là)"""
import re
import subprocess
import sys
import time

ADB = "D:/dev-pixane/android/sdk/platform-tools/adb.exe"


def adb(*a):
    return subprocess.run([ADB, *a], capture_output=True, timeout=60).stdout


def trouver(texte, delai=30):
    fin = time.time() + delai
    while time.time() < fin:
        s = adb("exec-out", "uiautomator dump /dev/tty").decode("utf-8", "replace")
        for attribut in ("text", "content-desc"):
            m = re.search(attribut + '="' + re.escape(texte) + r'"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', s)
            if m:
                return tuple(map(int, m.groups()))
    raise SystemExit(f"pas trouvé : {texte}")


if __name__ == "__main__":
    for t in sys.argv[1:]:
        x0, y0, x1, y1 = trouver(t.lstrip("?"))
        print(t, (x0, y0, x1, y1))
        if not t.startswith("?"):
            adb("shell", f"input tap {(x0 + x1) // 2} {(y0 + y1) // 2}")
