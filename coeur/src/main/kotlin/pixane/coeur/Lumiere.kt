package pixane.coeur

import java.util.stream.IntStream
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Lumière et couleurs : tout de -1 à 1 (0 : rien ne change) ; fane et ton de 0 à 1. */
data class Reglage(
    val lumiere: Float = 0f, val contraste: Float = 0f, val hautes: Float = 0f, val ombres: Float = 0f, val chaleur: Float = 0f, val teinte: Float = 0f,
    val saturation: Float = 0f, val nettete: Float = 0f, val vignette: Float = 0f, val fane: Float = 0f, val ton: Float = 0f,
) {
    val neutre get() = this == Reglage()
    operator fun times(f: Float) = Reglage(lumiere * f, contraste * f, hautes * f, ombres * f, chaleur * f, teinte * f, saturation * f, nettete * f, vignette * f, fane * f, ton * f)

    /** La courbe commune aux trois couleurs, de 0 à 1 ; elle monte toujours. */
    fun courbe(v0: Float): Float {
        var v = v0.pow(2f.pow(-1.2f * lumiere)) // le noir reste noir, le blanc reste blanc
        val bas = v * (1 - v).pow(3) / 0.1055f; val haut = (1 - v) * v.pow(3) / 0.1055f
        v += ombres * (if (ombres > 0) 0.25f else 0.1f) * bas + hautes * (if (hautes > 0) 0.1f else 0.25f) * haut
        v += contraste * (if (contraste > 0) 0.5f else 0.7f) * (v - 0.5f) * 4 * v * (1 - v)
        return (v * (1 - 0.18f * fane) + 0.11f * fane).coerceIn(0f, 1f)
    }
}

/** Applique le réglage à toute l'image, par bandes, sur tous les cœurs. s et d : même grandeur. */
fun regler(s: Image, d: Image, r: Reglage) {
    val l = s.l; val h = s.h
    fun table(gain: Float) = FloatArray(256) { min(255f, r.courbe(it / 255f) * 255 * gain) }
    val tr = table(1 + 0.18f * r.chaleur + 0.05f * r.teinte); val tv = table(1 - 0.12f * r.teinte); val tb = table(1 - 0.18f * r.chaleur + 0.05f * r.teinte)
    val sat = 1 + r.saturation
    val rayon = max(1, (max(l, h) / 1600f).roundToInt())
    val net = r.nettete * if (r.nettete > 0) 1.8f else 0.95f
    val vig = r.vignette * 0.85f
    IntStream.range(0, (h + 63) / 64).parallel().forEach { bande ->
        val y0 = bande * 64; val n = min(64, h - y0)
        val m0 = if (net != 0f) max(0, y0 - rayon) else y0; val m1 = if (net != 0f) min(h, y0 + n + rayon) else y0 + n
        val px = s.lire(0, m0, l, m1 - m0)
        val sortie = IntArray(l * n)
        val lum = if (net != 0f) FloatArray(px.size) { val c = px[it]; 0.299f * (c shr 16 and 255) + 0.587f * (c shr 8 and 255) + 0.114f * (c and 255) } else null
        val colonne = FloatArray(l)
        for (y in 0 until n) {
            val o = (y0 - m0 + y) * l
            var somme = 0f; var nb = 0
            if (lum != null) {
                val a = max(0, y0 - m0 + y - rayon); val b = min(m1 - m0 - 1, y0 - m0 + y + rayon)
                colonne.fill(0f)
                for (j in a..b) for (x in 0 until l) colonne[x] += lum[j * l + x]
                for (x in 0 until l) colonne[x] /= (b - a + 1).toFloat()
                for (x in 0 until min(rayon, l)) { somme += colonne[x]; nb++ }
            }
            val vy = (y0 + y - h / 2f) / (h / 2f)
            for (x in 0 until l) {
                val c = px[o + x]
                var cr = c shr 16 and 255; var cv = c shr 8 and 255; var cb = c and 255
                if (lum != null) {
                    if (x + rayon < l) { somme += colonne[x + rayon]; nb++ }
                    if (x - rayon - 1 >= 0) { somme -= colonne[x - rayon - 1]; nb-- }
                    val e = (net * (lum[o + x] - somme / nb)).roundToInt()
                    cr = (cr + e).coerceIn(0, 255); cv = (cv + e).coerceIn(0, 255); cb = (cb + e).coerceIn(0, 255)
                }
                var a = tr[cr]; var g = tv[cv]; var b = tb[cb]
                val gris = 0.299f * a + 0.587f * g + 0.114f * b
                a = gris + (a - gris) * sat; g = gris + (g - gris) * sat; b = gris + (b - gris) * sat
                if (r.ton != 0f) { a += (gris * 1.08f + 6 - a) * r.ton; g += (gris * 0.94f + 2 - g) * r.ton; b += (gris * 0.74f - b) * r.ton }
                if (vig != 0f) { val vx = (x - l / 2f) / (l / 2f); val t = (vx * vx + vy * vy) / 2; val f = 1 - vig * t * t.coerceAtMost(1f); a *= f; g *= f; b *= f }
                sortie[y * l + x] = (c and (0xFF shl 24)) or (octet(a) shl 16) or (octet(g) shl 8) or octet(b)
            }
        }
        synchronized(d) { d.ecrire(0, y0, l, n, sortie) }
    }
}

/** Un réglage raisonnable pour cette photo, d'après la répartition de sa lumière. */
fun automatique(s: Image): Reglage {
    val nb = IntArray(256)
    for (c in s.lire(0, 0, s.l, s.h)) nb[((c shr 16 and 255) * 299 + (c shr 8 and 255) * 587 + (c and 255) * 114) / 1000]++
    fun rang(p: Float): Int { var n = (s.l.toLong() * s.h * p).toLong(); for (i in 0..255) { n -= nb[i]; if (n < 0) return i }; return 255 }
    val milieu = rang(0.5f).coerceIn(8, 247) / 255f
    val lumiere = (-ln(ln(0.45f) / ln(milieu)) / ln(2f) / 1.2f * 0.45f).coerceIn(-0.4f, 0.45f)
    val contraste = ((225 - (rang(0.99f) - rang(0.01f))) / 170f).coerceIn(0f, 0.6f)
    return Reglage(lumiere = lumiere, contraste = contraste, ombres = if (rang(0.15f) < 35) 0.25f else 0f, hautes = if (rang(0.9f) > 235) -0.3f else 0f, saturation = 0.08f, nettete = 0.15f)
}

enum class Retouche { TAMPON, FLOU, NETTETE, ECLAIRCIR, ASSOMBRIR }

/**
 * Un coup de pinceau sur la photo elle-même. L'effet est préparé carré par carré, là où la pointe arrive ; « voile » le
 * montre pendant le trait, et la photo n'est écrite qu'à la fin. dx, dy : d'où copie le tampon.
 */
class Pinceau(private val photo: Image, private val voile: Image, private val quoi: Retouche, taille: Float, private val force: Float, private val dx: Int, private val dy: Int) : Trait {
    private class Carre(val k: Cadre, val avant: IntArray, val effet: IntArray) { val m = FloatArray(avant.size); var sale = false }

    private val r = max(1.5f, taille / 2)
    private val large = (photo.l + COTE - 1) / COTE
    private val carres = HashMap<Int, Carre>()
    private var x = 0f; private var y = 0f; private var p = 0f; private var pose = false

    override fun point(x: Float, y: Float, pression: Float, inclinaison: Float, azimut: Float) {
        if (!pose) { pose = true; this.x = x; this.y = y; p = pression; tampon(x, y, p); return }
        val long = hypot(x - this.x, y - this.y); val pas = max(1f, r * 0.2f)
        if (long < pas) return
        val n = (long / pas).toInt()
        for (i in 1..n) { val u = i / n.toFloat(); tampon(this.x + (x - this.x) * u, this.y + (y - this.y) * u, p + (pression - p) * u) }
        this.x = x; this.y = y; p = pression
    }

    private fun tampon(cx: Float, cy: Float, appui: Float) {
        val x1 = max(0, (cx - r).toInt()); val x2 = min(photo.l - 1, (cx + r).toInt() + 1); val y1 = max(0, (cy - r).toInt()); val y2 = min(photo.h - 1, (cy + r).toInt() + 1)
        if (x1 > x2 || y1 > y2) return
        val f = force * (0.4f + 0.6f * appui.coerceIn(0f, 1f)).let { if (quoi == Retouche.TAMPON) min(1f, it * 1.4f) else it }
        for (by in y1 / COTE..y2 / COTE) for (bx in x1 / COTE..x2 / COTE) {
            val c = carres.getOrPut(by * large + bx) {
                val k = Cadre(bx * COTE, by * COTE, min(COTE, photo.l - bx * COTE), min(COTE, photo.h - by * COTE))
                photo.lire(k.x, k.y, k.l, k.h).let { Carre(k, it, effet(k, it)) }
            }
            c.sale = true
            for (py in max(y1, c.k.y)..min(y2, c.k.y + c.k.h - 1)) for (px in max(x1, c.k.x)..min(x2, c.k.x + c.k.l - 1)) {
                val d = hypot(px - cx, py - cy) / r
                if (d >= 1) continue
                val t = if (d < 0.5f) 1f else (1 - d) * 2 // plein au milieu, doux au bord
                val w = t * t * (3 - 2 * t) * f
                val q = (py - c.k.y) * c.k.l + px - c.k.x
                if (w > c.m[q]) c.m[q] = w
            }
        }
    }

    private fun effet(k: Cadre, px: IntArray): IntArray = when (quoi) {
        Retouche.TAMPON -> px.copyOf().also { s ->
            val x0 = max(0, k.x + dx); val x1 = min(photo.l, k.x + k.l + dx); val y0 = max(0, k.y + dy); val y1 = min(photo.h, k.y + k.h + dy)
            if (x1 > x0 && y1 > y0) {
                val v = photo.lire(x0, y0, x1 - x0, y1 - y0)
                for (j in 0 until y1 - y0) System.arraycopy(v, j * (x1 - x0), s, (y0 + j - dy - k.y) * k.l + x0 - dx - k.x, x1 - x0)
            }
        }
        Retouche.FLOU -> flou(k, (r / 6).roundToInt().coerceIn(2, 24))
        Retouche.NETTETE -> { val f = flou(k, max(1, (max(photo.l, photo.h) / 2400f).roundToInt())); melanger(px, f, -1.6f) }
        Retouche.ECLAIRCIR -> courbe(px, 0.62f)
        Retouche.ASSOMBRIR -> courbe(px, 1.6f)
    }

    private fun courbe(px: IntArray, g: Float): IntArray {
        val t = IntArray(256) { ((it / 255f).pow(g) * 255).roundToInt() }
        return IntArray(px.size) { val c = px[it]; (c and (0xFF shl 24)) or (t[c shr 16 and 255] shl 16) or (t[c shr 8 and 255] shl 8) or t[c and 255] }
    }

    /** Flou doux d'un carré (deux moyennes de suite), avec ce qu'il y a autour. */
    private fun flou(k: Cadre, n: Int): IntArray {
        val x0 = max(0, k.x - 2 * n); val y0 = max(0, k.y - 2 * n); val l = min(photo.l, k.x + k.l + 2 * n) - x0; val h = min(photo.h, k.y + k.h + 2 * n) - y0
        val px = photo.lire(x0, y0, l, h)
        val s = IntArray(k.l * k.h) { 0xFF shl 24 }
        var a = FloatArray(l * h); var b = FloatArray(l * h)
        for (dec in intArrayOf(16, 8, 0)) {
            for (i in px.indices) a[i] = (px[i] shr dec and 255).toFloat()
            repeat(2) {
                moyenne(a, b, l, h, 1, l, n); moyenne(b, a, h, l, l, 1, n)
            }
            for (j in 0 until k.h) for (i in 0 until k.l) s[j * k.l + i] = s[j * k.l + i] or (octet(a[(k.y - y0 + j) * l + k.x - x0 + i]) shl dec)
        }
        return s
    }

    private fun moyenne(a: FloatArray, b: FloatArray, long: Int, nb: Int, pas: Int, saut: Int, n: Int) {
        for (j in 0 until nb) {
            val o = j * saut
            var t = 0f; var c = 0
            for (i in 0 until min(n, long)) { t += a[o + i * pas]; c++ }
            for (i in 0 until long) {
                if (i + n < long) { t += a[o + (i + n) * pas]; c++ }
                if (i - n - 1 >= 0) { t -= a[o + (i - n - 1) * pas]; c-- }
                b[o + i * pas] = t / c
            }
        }
    }

    /** a + (b - a) * f, couleur par couleur. */
    private fun melanger(a: IntArray, b: IntArray, f: Float) = IntArray(a.size) { i ->
        fun c(d: Int): Int { val u = a[i] shr d and 255; return octet(u + ((b[i] shr d and 255) - u) * f) shl d }
        (a[i] and (0xFF shl 24)) or c(16) or c(8) or c(0)
    }

    private fun rendu(c: Carre) = IntArray(c.avant.size) { i ->
        val w = c.m[i]; val a = c.avant[i]; val b = c.effet[i]
        if (w == 0f) a else {
            fun m(d: Int): Int { val u = a shr d and 255; return octet(u + ((b shr d and 255) - u) * w) shl d }
            (a and (0xFF shl 24)) or m(16) or m(8) or m(0)
        }
    }

    override fun rafraichir() { for (c in carres.values) if (c.sale) { c.sale = false; voile.ecrire(c.k.x, c.k.y, c.k.l, c.k.h, rendu(c)) } }
    override fun finir() = carres.values.mapNotNull { c -> val s = rendu(c); if (s.contentEquals(c.avant)) null else { photo.ecrire(c.k.x, c.k.y, c.k.l, c.k.h, s); c.k to c.avant } }
    override fun renoncer() {} // la photo n'a pas été touchée

    private companion object { const val COTE = 128 }
}
