package pixane.coeur

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Les crayons et pinceaux du dessin.
 * mini : largeur sans appuyer (part de la taille) ; force : ce que la pression change à la densité ; debit : densité d'un
 * passage ; dur : bord net (1) ou très doux (0) ; grain : effet du papier ; plat : bec plat (calligraphie, feutre biseauté) ;
 * poils : stries d'un pinceau ; mouille : bord plus foncé (aquarelle) ; bruit : gouttelettes ; penche : s'élargit incliné.
 */
data class Pointe(
    val mini: Float, val force: Float, val debit: Float, val dur: Float, val grain: Float = 0f, val plat: Float = 1f,
    val poils: Float = 0f, val mouille: Boolean = false, val bruit: Float = 0f, val penche: Float = 0f, val plafond: Float = 1f,
    val unie: Boolean = false, val taille: Float = 12f, val contraste: Float = 3.2f,
    val courbe: Float = 1f,
)

enum class Brosse(val p: Pointe) {
    CRAYON(Pointe(mini = 0.7f, force = 0.85f, debit = 0.55f, dur = 0.75f, grain = 0.75f, penche = 7f, plafond = 0.92f, taille = 6f)),
    STYLO(Pointe(mini = 0.75f, force = 0f, debit = 1f, dur = 1f, unie = true, taille = 5f)),
    PLUME(Pointe(courbe = 1.4f, mini = 0.12f, force = 0f, debit = 1f, dur = 1f, unie = true, taille = 14f)),
    CALLIGRAPHIE(Pointe(mini = 0.8f, force = 0f, debit = 1f, dur = 1f, plat = 0.18f, unie = true, taille = 26f)),
    FEUTRE(Pointe(mini = 0.92f, force = 0f, debit = 1f, dur = 0.95f, plafond = 0.9f, unie = true, taille = 18f)),
    SURLIGNEUR(Pointe(mini = 1f, force = 0f, debit = 1f, dur = 0.97f, plat = 0.35f, plafond = 0.38f, unie = true, taille = 44f)),
    FUSAIN(Pointe(mini = 0.75f, force = 0.8f, debit = 0.45f, dur = 0.45f, grain = 1f, penche = 3f, plafond = 0.95f, taille = 34f, contraste = 1.7f)),
    PASTEL(Pointe(mini = 0.85f, force = 0.5f, debit = 0.7f, dur = 0.7f, grain = 0.6f, penche = 2f, taille = 40f)),
    GOUACHE(Pointe(mini = 0.35f, force = 0.2f, debit = 0.75f, dur = 0.85f, poils = 0.75f, taille = 44f)),
    AQUARELLE(Pointe(mini = 0.5f, force = 0.4f, debit = 0.45f, dur = 0.8f, grain = 0.1f, mouille = true, plafond = 0.42f, taille = 60f)),
    AEROGRAPHE(Pointe(mini = 1f, force = 0.9f, debit = 0.07f, dur = 0f, bruit = 0.35f, taille = 110f)),
}

/**
 * Un trait, du premier au dernier point. Le calque n'est modifié que par petits carrés de 128 points, gardés tels qu'ils
 * étaient : c'est ce qui permet de recalculer le trait au fur et à mesure, d'y renoncer, et de l'annuler ensuite.
 */
class Crayon(
    private val calque: Image, private val b: Pointe, private val taille: Float, private val couleur: Int, private val opacite: Float,
    private val gomme: Boolean, private val stable: Float = 0.3f, private val graine: Int = 1,
    private val verrou: Boolean = false, // ne colorer que ce qui est déjà peint
    copies: List<FloatArray> = SANS_COPIE,
) : Trait {
    private class Carre(val k: Cadre, val avant: IntArray) { val m = FloatArray(avant.size); var sale = false }

    private val large = (calque.l + COTE - 1) / COTE
    private val carres = HashMap<Int, Carre>()
    private var suite = graine * 7919

    private fun hasard(): Float { suite = suite * 1103515245 + 12345; return (suite ushr 16 and 0x7FFF) / 32767f }

    /** Le chemin de la pointe, ou d'une de ses copies symétriques. */
    private inner class Chemin(val t: FloatArray) {
        private var lx = 0f; private var ly = 0f // point lissé
        private var ax = 0f; private var ay = 0f // milieu du morceau précédent
        private var ap = 0f; private var ai = 0f; private var aa = 0f
        private var pp = 0f; private var pi = 0f; private var pa = 0f
        private var reste = 0f
        private var n = 0
        private var dx = 0f; private var dy = 0f // dernier point vrai
        private var angle = 0f
        /** Une direction vue par cette copie. */
        private fun tourner(a: Float) = kotlin.math.atan2(t[1] * cos(a) + t[3] * sin(a), t[0] * cos(a) + t[2] * sin(a))
        private val bec = tourner(-PI.toFloat() / 4)

        fun point(x0: Float, y0: Float, pression: Float, inclinaison: Float, azimut0: Float) {
            val x = t[0] * x0 + t[2] * y0 + t[4]; val y = t[1] * x0 + t[3] * y0 + t[5]
            val azimut = tourner(azimut0)
            val p = pression.coerceIn(0f, 1f); val i = inclinaison.coerceIn(0f, 1f)
            dx = x; dy = y
            if (n++ == 0) {
                lx = x; ly = y; ax = x; ay = y; pp = p; pi = i; pa = azimut; ap = p; ai = i; aa = azimut
                tampon(x, y, p, i, azimut, angle, bec)
                return
            }
            val s = 1 - stable * 0.85f
            val ox = lx; val oy = ly
            lx += (x - lx) * s; ly += (y - ly) * s
            pp += (p - pp) * 0.5f; pi += (i - pi) * 0.3f; pa = azimut
            courbe(ox, oy, (ox + lx) / 2, (oy + ly) / 2)
        }

        /** De « a » au nouveau milieu, en passant près de (cx, cy) : pas d'angle entre deux mesures du stylet. */
        private fun courbe(cx: Float, cy: Float, bx: Float, by: Float) {
            val long = hypot(cx - ax, cy - ay) + hypot(bx - cx, by - cy)
            if (long < 0.01f) return
            val sx = ax; val sy = ay
            val pas = max(0.5f, largeur(min(ap, pp), min(ai, pi)) * (if (b.unie) 0.06f * max(0.35f, b.plat) else if (b.poils > 0) 0.05f else 0.11f))
            var d = pas - reste
            while (d <= long) {
                val t = d / long
                val u = 1 - t
                val x = u * u * sx + 2 * u * t * cx + t * t * bx
                val y = u * u * sy + 2 * u * t * cy + t * t * by
                val vx = u * (cx - sx) + t * (bx - cx); val vy = u * (cy - sy) + t * (by - cy)
                if (abs(vx) + abs(vy) > 0.001f) angle = kotlin.math.atan2(vy, vx)
                tampon(x, y, ap + (pp - ap) * t, ai + (pi - ai) * t, pa, angle, bec)
                d += pas
            }
            reste = long - (d - pas)
            ax = bx; ay = by; ap = pp; ai = pi; aa = pa
        }

        fun finir() { if (n > 1) courbe(lx, ly, dx, dy) } // le trait lissé rejoint la pointe
    }

    private val chemins = copies.map { Chemin(it) }

    /** Position dans l'image ; pression 0 à 1 ; inclinaison 0 (droit) à 1 (couché) ; azimut : direction du stylet, en radians. */
    override fun point(x: Float, y: Float, pression: Float, inclinaison: Float, azimut: Float) { for (c in chemins) c.point(x, y, pression, inclinaison, azimut) }

    private fun largeur(p: Float, i: Float) =
        taille * (b.mini + (1 - b.mini) * p.pow(b.courbe)) * (1 + b.penche * max(0f, i - 0.3f) * 1.2f)

    private fun tampon(x0: Float, y0: Float, p: Float, i: Float, azimut: Float, angle: Float, bec0: Float) {
        val w = max(1f, largeur(p, i))
        val r = w / 2
        val penche = if (b.penche > 0) max(0f, i - 0.3f) else 0f
        // couché : plus large mais plus léger ; appuyé : plus dense
        val force = b.debit * (1 - b.force + b.force * (0.12f + 0.88f * p)) * (1 - 0.55f * penche)
        val x = x0 + if (b.grain > 0.5f) (hasard() - 0.5f) * w * 0.08f else 0f
        val y = y0 + if (b.grain > 0.5f) (hasard() - 0.5f) * w * 0.08f else 0f
        val bec = if (b.plat < 1) bec0 else if (penche > 0) azimut else angle
        val plat = if (b.plat < 1) b.plat else if (penche > 0) 1 - min(0.6f, penche) else 1f
        val ca = cos(bec); val sa = sin(bec)
        val rr = r + 1.5f
        val x1 = max(0, (x - rr).toInt()); val x2 = min(calque.l - 1, (x + rr).toInt() + 1)
        val y1 = max(0, (y - rr).toInt()); val y2 = min(calque.h - 1, (y + rr).toInt() + 1)
        if (x1 > x2 || y1 > y2) return
        val flou = max(1f, r * (1 - b.dur))
        for (cy in y1 / COTE..y2 / COTE) for (cx in x1 / COTE..x2 / COTE) {
            val c = carres.getOrPut(cy * large + cx) {
                val k = Cadre(cx * COTE, cy * COTE, min(COTE, calque.l - cx * COTE), min(COTE, calque.h - cy * COTE))
                val a = calque.lire(k.x, k.y, k.l, k.h)
                Carre(k, if (a.size == VIDE.size && a.all { it == 0 }) VIDE else a) // rien dessous : pas de mémoire prise
            }
            c.sale = true
            for (py in max(y1, c.k.y)..min(y2, c.k.y + c.k.h - 1)) {
                val dy = py + 0.5f - y
                var q = (py - c.k.y) * c.k.l + max(x1, c.k.x) - c.k.x
                for (px in max(x1, c.k.x)..min(x2, c.k.x + c.k.l - 1)) {
                    val dx = px + 0.5f - x
                    val u = dx * ca + dy * sa; val v = (-dx * sa + dy * ca) / plat
                    val d = sqrt(u * u + v * v)
                    // bord : en points de l'écran même pour un bec très plat
                    var s = if (b.dur == 0f) { val t = d / r; if (t >= 1) 0f else (1 - t * t).let { it * it } }
                        else { val large = if (plat < 1) flou * (1 + (1 / plat - 1) * abs(v) / max(d, 0.01f)) else flou; ((r - d) / large + 0.5f).coerceIn(0f, 1f) }
                    if (s > 0) {
                        if (b.poils > 0) {
                            // chaque poil laisse sa strie, plus sèche au bord et quand on n'appuie pas
                            val poil = BRUIT[((v / r * 1.1f + 2) * 23).toInt() and 255 or (graine and 255 shl 8)]
                            s *= (1 - b.poils * (1 - ((poil - 0.32f) * 2.2f + p * 0.7f).coerceIn(0f, 1f)))
                        }
                        if (b.grain > 0) {
                            val g = papier(px, py)
                            s *= 1 - b.grain + b.grain * ((g - 0.62f + 0.55f * p + (1 - d / rr) * 0.12f) * b.contraste).coerceIn(0f, 1f)
                        }
                        if (b.bruit > 0) s *= 1 - b.bruit + 2 * b.bruit * hasard()
                        val m = c.m[q]
                        c.m[q] = if (b.unie) max(m, s) else m + (1 - m) * s * force
                    }
                    q++
                }
            }
        }
    }

    override fun rafraichir() { for (c in carres.values) if (c.sale) { c.sale = false; calque.ecrire(c.k.x, c.k.y, c.k.l, c.k.h, rendu(c)) } }

    private fun masque(x: Int, y: Int): Float {
        if (x < 0 || y < 0 || x >= calque.l || y >= calque.h) return 0f
        val c = carres[y / COTE * large + x / COTE] ?: return 0f
        return c.m[(y - c.k.y) * c.k.l + x - c.k.x]
    }

    private fun rendu(c: Carre): IntArray {
        val s = IntArray(c.avant.size)
        val cr = couleur shr 16 and 255; val cg = couleur shr 8 and 255; val cb = couleur and 255
        val bord = if (b.mouille) (taille / 9).roundToInt().coerceIn(2, 24) else 0
        for (q in s.indices) {
            val a0 = c.avant[q]
            var m = c.m[q]
            if (m <= 0.002f) { s[q] = a0; continue }
            m = min(m, 1f)
            if (b.mouille && !gomme) {
                // l'eau pousse la couleur vers le bord : plus foncé là où le trait s'arrête
                val x = c.k.x + q % c.k.l; val y = c.k.y + q / c.k.l
                val autour = (masque(x - bord, y) + masque(x + bord, y) + masque(x, y - bord) + masque(x, y + bord)) / 4
                val nuage = 0.78f + 0.44f * nuage(x, y)
                m = min(1f, m) * nuage * (1 + 2.6f * max(0f, m - autour))
            }
            val a = (min(1f, m) * (if (gomme) 1f else b.plafond) * opacite).coerceIn(0f, 1f)
            val da = (a0 ushr 24) / 255f
            if (gomme) { s[q] = (((da * (1 - a)) * 255).roundToInt() shl 24) or (a0 and 0xFFFFFF); continue }
            val oa = if (verrou) da else a + da * (1 - a)
            if (oa <= 0f) continue
            val w = if (verrou) a else a / oa
            fun mel(n: Int, v: Int) = (n * w + v * (1 - w)).roundToInt()
            s[q] = ((oa * 255).roundToInt() shl 24) or (mel(cr, a0 shr 16 and 255) shl 16) or (mel(cg, a0 shr 8 and 255) shl 8) or mel(cb, a0 and 255)
        }
        return s
    }

    override fun finir(): List<Pair<Cadre, IntArray>> {
        for (c in chemins) c.finir()
        if (b.mouille) carres.values.forEach { it.sale = true }
        rafraichir()
        return carres.values.map { it.k to it.avant }
    }

    /** Renoncer (un deuxième doigt s'est posé) : tout redevient comme avant. */
    override fun renoncer() { for (c in carres.values) calque.ecrire(c.k.x, c.k.y, c.k.l, c.k.h, c.avant) }

    companion object {
        private const val COTE = 128
        private val VIDE = IntArray(COTE * COTE)
        private val BRUIT = FloatArray(65536).also { val r = java.util.Random(20261219); for (i in it.indices) it[i] = r.nextFloat() }

        private fun doux(a: FloatArray, cote: Int, echelle: Int, x: Int, y: Int): Float {
            val gx = x / echelle; val gy = y / echelle
            val fx = (x % echelle) / echelle.toFloat(); val fy = (y % echelle) / echelle.toFloat()
            fun v(i: Int, j: Int) = a[(j and cote - 1) * cote + (i and cote - 1)]
            return (v(gx, gy) * (1 - fx) + v(gx + 1, gy) * fx) * (1 - fy) + (v(gx, gy + 1) * (1 - fx) + v(gx + 1, gy + 1) * fx) * fy
        }

        /** Grain du papier (256 × 256, qui se répète) : creux et bosses de 2 à 4 points, répartis également de 0 à 1. */
        private val PAPIER = FloatArray(65536).also { g ->
            for (y in 0 until 256) for (x in 0 until 256) g[y * 256 + x] = 0.5f * doux(BRUIT, 128, 2, x, y) + 0.35f * doux(BRUIT, 64, 4, x, y + 1024) + 0.15f * BRUIT[y * 256 + x]
            val ordre = g.indices.sortedBy { g[it] }
            ordre.forEachIndexed { rang, i -> g[i] = rang / 65535f }
        }
        private fun papier(x: Int, y: Int) = PAPIER[(y and 255) * 256 + (x and 255)]
        private fun nuage(x: Int, y: Int) = 0.6f * doux(BRUIT, 256, 48, x, y) + 0.4f * doux(BRUIT, 256, 17, x + 300, y + 700)
    }
}
