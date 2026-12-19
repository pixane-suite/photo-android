package pixane.coeur

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Ce que la pointe fait au calque : dessiner, gommer, estomper. */
interface Trait {
    fun point(x: Float, y: Float, pression: Float, inclinaison: Float, azimut: Float)
    /** Recalcule le calque là où le trait vient de passer. */
    fun rafraichir()
    /** Fin du trait : rend les carrés d'avant, pour Annuler. */
    fun finir(): List<Pair<Cadre, IntArray>>
    /** Tout redevient comme avant. */
    fun renoncer()
}

/** Une copie symétrique : x' = t0 x + t2 y + t4 ; y' = t1 x + t3 y + t5. */
val SANS_COPIE = listOf(floatArrayOf(1f, 0f, 0f, 1f, 0f, 0f))

/**
 * L'estompe : la pointe ramasse la couleur et l'étale, comme un doigt sur du fusain. Les calculs sont faits en couleurs
 * déjà multipliées par leur opacité, pour que le vide n'apporte pas de noir.
 */
class Estompe(private val calque: Image, taille: Float, private val force: Float, copies: List<FloatArray> = SANS_COPIE) : Trait {
    private class Carre(val k: Cadre, val avant: IntArray) { val px = avant.copyOf(); var sale = false }

    private val r = max(1.5f, min(taille, 320f) / 2)
    private val ri = r.toInt() + 1
    private val cote = 2 * ri + 1
    private val large = (calque.l + COTE - 1) / COTE
    private val carres = HashMap<Int, Carre>()
    private val bouts = copies.map { Bout(it) }

    private inner class Bout(val t: FloatArray) {
        val prise = FloatArray(cote * cote * 4)
        var x = 0f; var y = 0f; var p = 0f; var reste = 0f; var pose = false

        fun point(x0: Float, y0: Float, p1: Float) {
            val x1 = t[0] * x0 + t[2] * y0 + t[4]; val y1 = t[1] * x0 + t[3] * y0 + t[5]
            if (!pose) { pose = true; x = x1; y = y1; p = p1; tampon(x, y, 0f); return }
            val long = hypot(x1 - x, y1 - y)
            if (long < 0.01f) return
            val pas = max(1f, r * 0.12f)
            var d = pas - reste
            while (d <= long) { val u = d / long; tampon(x + (x1 - x) * u, y + (y1 - y) * u, p + (p1 - p) * u); d += pas }
            reste = long - (d - pas)
            x = x1; y = y1; p = p1
        }

        /** appui 0 : seulement ramasser. */
        private fun tampon(cx: Float, cy: Float, appui: Float) {
            val ix = cx.roundToInt(); val iy = cy.roundToInt()
            val x1 = max(0, ix - ri); val x2 = min(calque.l - 1, ix + ri); val y1 = max(0, iy - ri); val y2 = min(calque.h - 1, iy + ri)
            if (x1 > x2 || y1 > y2) return
            val f = force * (0.45f + 0.55f * appui)
            for (by in y1 / COTE..y2 / COTE) for (bx in x1 / COTE..x2 / COTE) {
                val c = carres.getOrPut(by * large + bx) {
                    val k = Cadre(bx * COTE, by * COTE, min(COTE, calque.l - bx * COTE), min(COTE, calque.h - by * COTE))
                    Carre(k, calque.lire(k.x, k.y, k.l, k.h))
                }
                if (appui > 0) c.sale = true
                for (py in max(y1, c.k.y)..min(y2, c.k.y + c.k.h - 1)) for (px in max(x1, c.k.x)..min(x2, c.k.x + c.k.l - 1)) {
                    val ox = px - ix; val oy = py - iy
                    val q = (py - c.k.y) * c.k.l + px - c.k.x
                    val b = ((oy + ri) * cote + ox + ri) * 4
                    val v = c.px[q]
                    val a = (v ushr 24) / 255f
                    val cr = (v shr 16 and 255) * a; val cg = (v shr 8 and 255) * a; val cb = (v and 255) * a
                    if (appui == 0f) { prise[b] = a; prise[b + 1] = cr; prise[b + 2] = cg; prise[b + 3] = cb; continue }
                    val d2 = (ox * ox + oy * oy) / (r * r)
                    val w = if (d2 >= 1) 0f else (1 - d2 * d2) * f
                    val na = a + (prise[b] - a) * w
                    val nr = cr + (prise[b + 1] - cr) * w; val ng = cg + (prise[b + 2] - cg) * w; val nb = cb + (prise[b + 3] - cb) * w
                    prise[b] = na; prise[b + 1] = nr; prise[b + 2] = ng; prise[b + 3] = nb
                    if (w <= 0f) continue
                    c.px[q] = if (na < 0.002f) 0 else {
                        fun n(x: Float) = (x / na).roundToInt().coerceIn(0, 255)
                        ((na * 255).roundToInt() shl 24) or (n(nr) shl 16) or (n(ng) shl 8) or n(nb)
                    }
                }
            }
        }
    }

    override fun point(x: Float, y: Float, pression: Float, inclinaison: Float, azimut: Float) { for (b in bouts) b.point(x, y, pression.coerceIn(0.05f, 1f)) }
    override fun rafraichir() { for (c in carres.values) if (c.sale) { c.sale = false; calque.ecrire(c.k.x, c.k.y, c.k.l, c.k.h, c.px) } }
    override fun finir(): List<Pair<Cadre, IntArray>> { rafraichir(); return carres.values.filter { !it.px.contentEquals(it.avant) }.map { it.k to it.avant } }
    override fun renoncer() { for (c in carres.values) calque.ecrire(c.k.x, c.k.y, c.k.l, c.k.h, c.avant) }

    private companion object { const val COTE = 128 }
}

/**
 * Pot de peinture : part de (x, y) dans l'image vue, s'arrête où la couleur change de plus de « tolerance » (0 à 255),
 * passe un peu sous les traits pour ne pas laisser de liseré, et peint dans le calque. Rend les carrés d'avant.
 */
fun remplir(vu: Image, calque: Image, x: Int, y: Int, tolerance: Int, couleur: Int, opacite: Float, verrou: Boolean): List<Pair<Cadre, IntArray>> {
    val l = vu.l; val h = vu.h
    val px = vu.lire(0, 0, l, h)
    val depart = px[y * l + x]
    val r0 = depart shr 16 and 255; val g0 = depart shr 8 and 255; val b0 = depart and 255
    fun bon(i: Int): Boolean { val v = px[i]; return abs((v shr 16 and 255) - r0) <= tolerance && abs((v shr 8 and 255) - g0) <= tolerance && abs((v and 255) - b0) <= tolerance }
    val m = ByteArray(l * h)
    var pile = IntArray(4096); var n = 0
    fun empiler(i: Int) { if (n == pile.size) pile = pile.copyOf(n * 2); pile[n++] = i }
    empiler(y * l + x)
    while (n > 0) {
        val i = pile[--n]
        if (m[i].toInt() != 0) continue
        val ligne = i / l * l
        var a = i; while (a > ligne && m[a - 1].toInt() == 0 && bon(a - 1)) a--
        var b = i; while (b < ligne + l - 1 && m[b + 1].toInt() == 0 && bon(b + 1)) b++
        for (k in a..b) m[k] = 4
        for (dy in intArrayOf(-l, l)) {
            if (a + dy < 0 || a + dy >= m.size) continue
            var dedans = false
            for (k in a + dy..b + dy) { val ok = m[k].toInt() == 0 && bon(k); if (ok && !dedans) empiler(k); dedans = ok }
        }
    }
    // deux points de plus tout autour, le dernier à moitié
    for (tour in 3 downTo 2) for (i in m.indices) if (m[i].toInt() == 0) {
        val c = i % l
        if ((c > 0 && m[i - 1] > tour) || (c < l - 1 && m[i + 1] > tour) || (i >= l && m[i - l] > tour) || (i < m.size - l && m[i + l] > tour)) m[i] = tour.toByte()
    }
    val avant = ArrayList<Pair<Cadre, IntArray>>()
    val cr = couleur shr 16 and 255; val cg = couleur shr 8 and 255; val cb = couleur and 255
    for (y0 in 0 until h step 128) for (x0 in 0 until l step 128) {
        val k = Cadre(x0, y0, min(128, l - x0), min(128, h - y0))
        if ((0 until k.h).none { j -> (0 until k.l).any { m[(y0 + j) * l + x0 + it].toInt() != 0 } }) continue
        val a = calque.lire(k.x, k.y, k.l, k.h)
        val s = a.copyOf()
        for (q in s.indices) {
            val v = m[(y0 + q / k.l) * l + x0 + q % k.l].toInt()
            if (v == 0) continue
            val w = opacite * if (v == 2) 0.5f else 1f
            val da = (a[q] ushr 24) / 255f
            val oa = if (verrou) da else w + da * (1 - w)
            if (oa <= 0f) continue
            val f = if (verrou) w else w / oa
            fun mel(c: Int, d: Int) = (c * f + d * (1 - f)).roundToInt()
            s[q] = ((oa * 255).roundToInt() shl 24) or (mel(cr, a[q] shr 16 and 255) shl 16) or (mel(cg, a[q] shr 8 and 255) shl 8) or mel(cb, a[q] and 255)
        }
        calque.ecrire(k.x, k.y, k.l, k.h, s)
        avant.add(k to a)
    }
    return avant
}
