"""Monte brut.mp4 d'après plan.json : moments gardés, longs passages accélérés (c'est écrit), légendes. Python avec PyAV et Pillow.
monter.py <dossier> <sortie.mp4> <sortie.webp>"""
import json
import sys

import av
from PIL import Image, ImageDraw, ImageFont

D, mp4, webp = sys.argv[1:4]
L, H, BANDE, IPS = 1600, 1000, 70, 30
plan = json.load(open(f"{D}/plan.json", encoding="utf-8"))
F = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 30); G = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 24)
DECALAGE = float(sys.argv[4]) if len(sys.argv) > 4 else 0.0  # retard du début du film

# chaque image de la sortie : (instant du film, légende)
voulu = []
for a, b, duree, fr, en in plan:
    v = 1.0 if duree is None else max(1.0, (b - a) / duree)
    n = max(1, round((b - a) / v * IPS))
    note = (f"accéléré × {v:.0f}", f"sped up × {v:.0f}") if v >= 1.5 else ("vitesse réelle", "real speed")
    voulu += [(max(0, a - DECALAGE) + k * v / IPS, fr, en, note) for k in range(n)]

src = av.open(f"{D}/brut.mp4"); flux = src.streams.video[0]; flux.thread_type = "AUTO"
out = av.open(mp4, "w", options={"movflags": "+faststart"})
s = out.add_stream("h264_nvenc", rate=IPS); s.width, s.height, s.pix_fmt = L, H, "yuv420p"; s.bit_rate = 3_500_000
bandes = {}


def bande(fr, en, note):
    if (fr, en, note) not in bandes:
        b = Image.new("RGB", (L, BANDE), (28, 31, 38)); d = ImageDraw.Draw(b)
        d.text((24, 24), fr, font=F, fill="white", anchor="lm"); d.text((24, 53), en, font=G, fill=(170, 178, 190), anchor="lm")
        d.text((L - 24, 24), note[0], font=F, fill=(255, 201, 40), anchor="rm"); d.text((L - 24, 53), note[1], font=G, fill=(170, 178, 190), anchor="rm")
        bandes[fr, en, note] = b
    return bandes[fr, en, note]


images = src.decode(flux); cour = suiv = next(images); petite = []; vue = None; vn = -1; n = 0
fin = False
for inst, fr, en, note in voulu:
    while not fin and float(suiv.pts * flux.time_base) <= inst:
        cour = suiv
        try: suiv = next(images)
        except StopIteration: fin = True
    if vn != cour.pts:
        i = cour.to_image(); h = i.height * 1488 // 1600 if fr not in ("Le tableau fini",) else i.height
        i = i.crop((0, 0, i.width, h)); i.thumbnail((L, H - BANDE), Image.LANCZOS)
        vue = Image.new("RGB", (L, H), (28, 31, 38)); vue.paste(i, ((L - i.width) // 2, 0)); vn = cour.pts
    vue.paste(bande(fr, en, note), (0, H - BANDE))
    for p in s.encode(av.VideoFrame.from_image(vue)): out.mux(p)
    if n % 9 == 0: petite.append(vue.resize((960, 600), Image.LANCZOS))
    n += 1
for p in s.encode(): out.mux(p)
out.close(); print(n / IPS, "secondes")
petite[0].save(webp, save_all=True, append_images=petite[1:], duration=[150] * (len(petite) - 1) + [3000], loop=0, quality=55, method=4)
