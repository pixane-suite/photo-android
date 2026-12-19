"""Faux service Google sur le PC, pour les essais : rien ne part sur Internet. Lancé avec « adb reverse tcp:8099 tcp:8099 ».
Répond selon la demande : « refus », « quota », « texte » (pas d'image), « lent » ; sinon l'image reçue, teintée en rouge."""
import base64
import io
import json
import sys
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

from PIL import Image


class Faux(BaseHTTPRequestHandler):
    def log_message(self, *a): pass

    def do_POST(self):
        d = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        mots, image = d["input"][0]["text"], d["input"][1]
        octets = base64.b64decode(image["data"])
        x = Image.open(io.BytesIO(octets)).convert("RGB")
        print(json.dumps(dict(chemin=self.path, modele=d["model"], store=d["store"], demande=mots, sortie=d["response_format"], image=x.size, octets=len(octets),
                              cle_bonne=self.headers["x-goog-api-key"] == "cle-d-essai"), ensure_ascii=False), flush=True)
        if "lent" in mots: time.sleep(25)
        if "refus" in mots: return self.rendre(403, {"error": {"code": 403, "message": "API key not valid."}})
        if "quota" in mots: return self.rendre(429, {"error": {"code": 429, "message": "Quota exceeded."}})
        if "texte" in mots: return self.rendre(200, {"steps": [{"type": "model_output", "content": [{"type": "text", "text": "Je ne peux pas."}]}]})
        s = io.BytesIO()
        Image.blend(x, Image.new("RGB", x.size, (255, 0, 0)), 0.6).save(s, "JPEG", quality=95)
        self.rendre(200, {"steps": [{"type": "thought"}, {"type": "model_output", "content": [{"type": "image", "mime_type": "image/jpeg", "data": base64.b64encode(s.getvalue()).decode()}]}]})

    def rendre(self, code, d):
        b = json.dumps(d).encode()
        try:
            self.send_response(code); self.send_header("Content-Type", "application/json"); self.send_header("Content-Length", str(len(b))); self.end_headers(); self.wfile.write(b)
        except OSError: print("coupé par l'application", flush=True)


ThreadingHTTPServer(("127.0.0.1", int(sys.argv[1]) if len(sys.argv) > 1 else 8099), Faux).serve_forever()
