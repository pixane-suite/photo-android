package pixane.coeur

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.FloatBuffer
import java.nio.IntBuffer
import kotlin.math.ceil
import kotlin.math.sqrt

/** Un point montré à l'IA, de 0 à 1 ; genre : 1 = l'objet, 0 = pas l'objet, 2 et 3 = coins d'un cadre. */
class Point(val x: Float, val y: Float, val genre: Int)

class Interrompu : RuntimeException()

/** Les modèles, chargés quand il faut. Un seul fil à la fois (appels déjà mis en file par l'application). */
class Ia(private val dossier: File, private val fils: Int, private val econome: Boolean, private val garderPrets: Boolean = false) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val ouvertes = HashMap<String, OrtSession>()
    private var traits: OrtSession.Result? = null

    /** Durées mesurées (ms), pour juger la vitesse sur une vraie tablette. */
    val durees = LinkedHashMap<String, Long>()

    /** Reprendre les détails ailleurs dans la photo ; faux : seulement ce qu'invente LaMa (pour comparer). */
    var details = true

    private fun session(nom: String): OrtSession {
        ouvertes[nom]?.let { return it }
        if (econome) { ouvertes.values.forEach { it.close() }; ouvertes.clear() } // peu de mémoire : un modèle à la fois
        val brut = File(dossier, "$nom.onnx"); val pret = File(dossier, "$nom.pret.onnx")
        return mesurer("charger $nom") {
            OrtSession.SessionOptions().use { o ->
                o.setIntraOpNumThreads(fils)
                if (garderPrets && pret.exists()) {
                    o.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.NO_OPT) // déjà fait la première fois
                    env.createSession(pret.path, o)
                } else {
                    o.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                    val part = File(dossier, "$nom.pret.part")
                    if (garderPrets) o.setOptimizedModelFilePath(part.path)
                    env.createSession(brut.path, o).also { if (garderPrets && part.renameTo(pret)) brut.delete() }
                }
            }
        }.also { ouvertes[nom] = it }
    }

    private inline fun <T> mesurer(quoi: String, f: () -> T): T {
        val t = System.nanoTime()
        return f().also { durees[quoi] = (System.nanoTime() - t) / 1_000_000 }
    }

    private fun tenseur(v: FloatArray, vararg forme: Long) = OnnxTensor.createTensor(env, FloatBuffer.wrap(v), forme)

    // ---------- choisir un objet (SAM 2.1)

    /** À refaire quand la photo change : ce que l'IA voit dans toute l'image (la partie longue). */
    fun regarder(photo: Image) {
        oublier()
        val n = COTE * COTE
        val moy = floatArrayOf(0.485f, 0.456f, 0.406f); val ect = floatArrayOf(0.229f, 0.224f, 0.225f)
        val p = reduireImage(photo, COTE, COTE).v
        for (c in 0 until 3) for (i in 0 until n) p[c * n + i] = (p[c * n + i] / 255f - moy[c]) / ect[c]
        val s = session("suivi-vision")
        mesurer("regarder") { tenseur(p, 1, 3, COTE.toLong(), COTE.toLong()).use { x -> traits = s.run(mapOf("pixel_values" to x)) } }
        ouvertes.remove("suivi-vision")?.close() // ne sert qu'une fois par photo : rendre sa mémoire
        // sans souvenir d'autres images : même correction que Pixane Video
        val f2 = (traits!!.get("feats2").get() as OnnxTensor).floatBuffer
        val t = FloatArray(f2.remaining()); f2.get(t)
        val sans = Constantes.SANS_MEMOIRE; val parCanal = t.size / sans.size
        for (c in sans.indices) for (i in 0 until parCanal) t[c * parCanal + i] += sans[c]
        corriges = t
    }

    private var corriges: FloatArray? = null
    val pret get() = corriges != null

    fun oublier() { traits?.close(); traits = null; corriges = null }

    /** L'objet montré par ces points, à la taille (l, h) ; null : rien trouvé. */
    fun choisir(points: List<Point>, l: Int, h: Int): Masque? {
        val vu = traits ?: return null; val t = corriges ?: return null
        val pts = FloatArray(points.size * 2) { (if (it % 2 == 0) points[it / 2].x else points[it / 2].y) * COTE }
        val genres = IntArray(points.size) { points[it].genre }
        val s = session("suivi-decodeur")
        return mesurer("choisir") {
            tenseur(t, 1, 256, 64, 64).use { f2 -> tenseur(pts, 1, 1, points.size.toLong(), 2).use { pp ->
                OnnxTensor.createTensor(env, IntBuffer.wrap(genres), longArrayOf(1, 1, points.size.toLong())).use { gg ->
                    s.run(mapOf("feats0" to vu.get("feats0").get() as OnnxTensor, "feats1" to vu.get("feats1").get() as OnnxTensor,
                        "feats2" to f2, "input_points" to pp, "input_labels" to gg)).use { r ->
                        if ((r.get("object_score_logits").get() as OnnxTensor).floatBuffer.get(0) <= 0) return null
                        val b = (r.get("high_res_masks").get() as OnnxTensor).floatBuffer
                        val m = FloatArray(b.remaining()); b.get(m)
                        enMasque(m, l, h)
                    }
                }
            } }
        }
    }

    private fun enMasque(m: FloatArray, l: Int, h: Int): Masque? {
        val s = Masque(l, h); var n = 0
        for (y in 0 until h) {
            val fy = ((y + 0.5f) * COTE / h - 0.5f).coerceIn(0f, COTE - 1.001f); val y0 = fy.toInt(); val ky = fy - y0
            for (x in 0 until l) {
                val fx = ((x + 0.5f) * COTE / l - 0.5f).coerceIn(0f, COTE - 1.001f); val x0 = fx.toInt(); val kx = fx - x0
                val i = y0 * COTE + x0
                val a = m[i] * (1 - kx) + m[i + 1] * kx; val b = m[i + COTE] * (1 - kx) + m[i + COTE + 1] * kx
                if (a * (1 - ky) + b * ky > 0) { s.v[y * l + x] = 1; n++ }
            }
        }
        return if (n == 0) null else s
    }

    // ---------- effacer (LaMa)


    /** Efface ce qui est choisi. « avant » reçoit chaque morceau juste avant qu'il change. */
    fun effacer(photo: Image, choix: Masque, avant: (Cadre, IntArray) -> Unit, continuer: () -> Boolean = { true }) {
        val surface = choix.v.count { it.toInt() != 0 }
        if (surface == 0) return
        val e = photo.l / choix.l.toFloat()
        // un peu plus large que l'objet : son contour flou et le début de son ombre partent avec lui
        val large = choix.elargir(ceil(3 + sqrt(surface.toFloat()) * 0.05f).toInt().coerceAtMost(28)).boucher(surface / 50)
        val s = session("lama-pixane")
        mesurer("effacer") {
            for (m in large.morceaux(24)) {
                if (!continuer()) throw Interrompu()
                remplir(s, photo, large, m, e, avant)
            }
        }
    }

    private fun remplir(s: OrtSession, photo: Image, masque: Masque, m: Cadre, e: Float, avant: (Cadre, IntArray) -> Unit) {
        // carré autour du trou, assez grand pour que l'IA voie ce qui l'entoure
        val cote = maxOf(512f, maxOf(m.l, m.h) * e * 1.9f)
        val cx = (m.x + m.l / 2f) * e; val cy = (m.y + m.h / 2f) * e
        val l = minOf(cote.toInt(), photo.l); val h = minOf(cote.toInt(), photo.h)
        val x0 = (cx - l / 2f).toInt().coerceIn(0, photo.l - l); val y0 = (cy - h / 2f).toInt().coerceIn(0, photo.h - h)
        val c = Cadre(x0, y0, l, h)
        val px = photo.lire(x0, y0, l, h)
        val n = LAMA * LAMA
        val reference = reduire(plans(px, l, h), LAMA, LAMA).v
        val x = reference.copyOf()
        // tout point qui touche un peu le trou est dans le trou
        val trou = FloatArray(n)
        for (y in 0 until LAMA) for (xx in 0 until LAMA) {
            val ax = ((x0 + xx * l / LAMA.toFloat()) / e).toInt() - 1; val bx = ((x0 + (xx + 1) * l / LAMA.toFloat()) / e).toInt() + 1
            val ay = ((y0 + y * h / LAMA.toFloat()) / e).toInt() - 1; val by = ((y0 + (y + 1) * h / LAMA.toFloat()) / e).toInt() + 1
            var t = false
            for (j in maxOf(0, ay)..minOf(masque.h - 1, by)) for (i in maxOf(0, ax)..minOf(masque.l - 1, bx)) t = t || masque.v[j * masque.l + i].toInt() != 0
            if (t) trou[y * LAMA + xx] = 1f
        }
        for (i in 0 until n) for (k in 0 until 3) x[k * n + i] = if (trou[i] > 0) 0f else x[k * n + i] / 255f
        val noms = s.inputNames.toList()
        val r = tenseur(x, 1, 3, LAMA.toLong(), LAMA.toLong()).use { a -> tenseur(trou, 1, 1, LAMA.toLong(), LAMA.toLong()).use { b ->
            s.run(mapOf(noms[0] to a, noms[1] to b)).use { z ->
                val f = (z.get(0) as OnnxTensor).floatBuffer; val v = FloatArray(3 * n); f.get(v); v
            }
        } }
        val neuf = reduire(Plans(LAMA, LAMA, r), l, h).v
        val ou = if (details) Texture.chercher(reference, trou, r, LAMA) else null
        if (ou != null) Texture.poser(px, l, h, neuf, reference, r, trou, ou, LAMA)
        val grain = if (ou != null) 0f else grain(px, l, h, x0, y0, masque, e) // les détails copiés ont déjà le grain
        avant(c, px.copyOf())
        val hasard = java.util.Random(7)
        val np = l * h
        for (y in 0 until h) for (xx in 0 until l) {
            val a = bord(masque, (x0 + xx + 0.5f) / e - 0.5f, (y0 + y + 0.5f) / e - 0.5f)
            if (a <= 0) continue
            val i = y * l + xx; val g = (hasard.nextGaussian() * grain).toFloat(); val o = px[i]
            fun mele(v: Int, k: Int) = octet(v + (neuf[k * np + i] + g - v) * a)
            px[i] = (o and (0xFF shl 24)) or (mele(o shr 16 and 255, 0) shl 16) or (mele(o shr 8 and 255, 1) shl 8) or mele(o and 255, 2)
        }
        photo.ecrire(x0, y0, l, h, px)
    }

    /** Le masque lu entre ses points : bord doux, sans escalier. */
    private fun bord(m: Masque, x: Float, y: Float): Float {
        val fx = x.coerceIn(0f, m.l - 1f); val fy = y.coerceIn(0f, m.h - 1f)
        val x0 = fx.toInt(); val y0 = fy.toInt(); val x1 = minOf(x0 + 1, m.l - 1); val y1 = minOf(y0 + 1, m.h - 1)
        val kx = fx - x0; val ky = fy - y0
        return (m.v[y0 * m.l + x0] * (1 - kx) + m.v[y0 * m.l + x1] * kx) * (1 - ky) + (m.v[y1 * m.l + x0] * (1 - kx) + m.v[y1 * m.l + x1] * kx) * ky
    }

    /** Le grain de la photo autour du trou (écart type), à remettre sur ce que l'IA invente, trop lisse. */
    private fun grain(px: IntArray, l: Int, h: Int, x0: Int, y0: Int, m: Masque, e: Float): Float {
        val d = ArrayList<Float>()
        val pas = maxOf(1, sqrt(l.toFloat() * h / 20000f).toInt())
        fun lum(i: Int) = (px[i] shr 16 and 255) * 0.3f + (px[i] shr 8 and 255) * 0.59f + (px[i] and 255) * 0.11f
        for (y in 1 until h - 1 step pas) for (x in 1 until l - 1 step pas) {
            if (bord(m, (x0 + x) / e, (y0 + y) / e) > 0) continue
            val i = y * l + x
            d.add(Math.abs(lum(i) - (lum(i - 1) + lum(i + 1) + lum(i - l) + lum(i + l)) / 4))
        }
        if (d.size < 50) return 0f
        d.sort()
        return (d[d.size / 4] * 2.8f).coerceAtMost(6f) // quart le plus calme : le grain, pas les détails du décor
    }

    // ---------- agrandir (Real-ESRGAN)

    /** Agrandit × 2 ou × 4 par carreaux, écrits au fur et à mesure dans « sortie ». */
    fun agrandir(photo: Image, facteur: Int, sortie: Image, avance: (Float) -> Boolean) {
        val s = session("agrandir-x4"); val t = TUILE + 2 * MARGE; val div = 4 / facteur
        var fait = 0; val total = ((photo.h + TUILE - 1) / TUILE) * ((photo.l + TUILE - 1) / TUILE)
        mesurer("agrandir ×$facteur") {
            for (y in 0 until photo.h step TUILE) for (x in 0 until photo.l step TUILE) {
                if (!avance(fait++ / total.toFloat())) throw Interrompu()
                val v = carreau(photo, x - MARGE, y - MARGE, t); for (i in v.indices) v[i] /= 255f
                val ll = minOf(TUILE, photo.l - x); val hh = minOf(TUILE, photo.h - y)
                val px = IntArray(ll * facteur * hh * facteur)
                tenseur(v, 1, 3, t.toLong(), t.toLong()).use { a -> s.run(mapOf("image" to a)).use { r ->
                    val f = (r.get(0) as OnnxTensor).floatBuffer; val g = FloatArray(f.remaining()); f.get(g)
                    val gl = t * 4; val n = gl * gl
                    for (j in 0 until hh * facteur) for (i in 0 until ll * facteur) {
                        var c = 0xFF
                        for (k in 0 until 3) {
                            var q = 0f
                            for (b in 0 until div) for (aa in 0 until div) q += g[k * n + (MARGE * 4 + j * div + b) * gl + MARGE * 4 + i * div + aa]
                            c = (c shl 8) or octet(q / (div * div) * 255f)
                        }
                        px[j * ll * facteur + i] = c
                    }
                } }
                sortie.ecrire(x * facteur, y * facteur, ll * facteur, hh * facteur, px)
            }
        }
    }

    /** Un carreau, bords de la photo reflétés. */
    private fun carreau(p: Image, x0: Int, y0: Int, t: Int): FloatArray {
        fun miroir(i: Int, n: Int): Int { if (n == 1) return 0; val k = Math.floorMod(i, 2 * n - 2); return if (k < n) k else 2 * n - 2 - k }
        val ax = maxOf(0, x0); val ay = maxOf(0, y0); val bx = minOf(p.l, x0 + t); val by = minOf(p.h, y0 + t)
        // le reflet peut demander des points plus loin dans une toute petite photo
        val petit = p.l < t || p.h < t
        val rx = if (petit) 0 else ax; val ry = if (petit) 0 else ay
        val rl = if (petit) p.l else bx - ax; val rh = if (petit) p.h else by - ay
        val px = p.lire(rx, ry, rl, rh); val n = t * t; val v = FloatArray(3 * n)
        for (y in 0 until t) for (x in 0 until t) {
            val c = px[(miroir(y0 + y, p.h) - ry).coerceIn(0, rh - 1) * rl + (miroir(x0 + x, p.l) - rx).coerceIn(0, rl - 1)]; val i = y * t + x
            v[i] = (c shr 16 and 255).toFloat(); v[n + i] = (c shr 8 and 255).toFloat(); v[2 * n + i] = (c and 255).toFloat()
        }
        return v
    }

    /** Toute la photo réduite, lue par bandes : pas besoin de la copier entière en mémoire. */
    private fun reduireImage(p: Image, l: Int, h: Int): Plans {
        val petite = FloatArray(3 * l * p.h); val bande = 256
        for (y in 0 until p.h step bande) {
            val hh = minOf(bande, p.h - y)
            val r = reduire(plans(p.lire(0, y, p.l, hh), p.l, hh), l, hh)
            for (c in 0 until 3) System.arraycopy(r.v, c * l * hh, petite, (c * p.h + y) * l, l * hh)
        }
        return reduire(Plans(l, p.h, petite), l, h)
    }

    override fun close() { oublier(); ouvertes.values.forEach { it.close() }; ouvertes.clear() }

    companion object { const val COTE = 1024; const val LAMA = 512; const val TUILE = 192; const val MARGE = 16 }
}
