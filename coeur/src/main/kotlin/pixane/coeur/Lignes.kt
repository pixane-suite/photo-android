package pixane.coeur

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** Une mesure du stylet, dans l'image (voir Trait.point). */
class Mesure(val x: Float, val y: Float, val pression: Float, val inclinaison: Float = 0f, val azimut: Float = 0f)

/** Courbe de (x0, y0) à (x3, y3) qui passe au tiers par (x1, y1) et aux deux tiers par (x2, y2) : ce sont les points que l'on tire. */
fun courbePar(p: List<Float>, n: Int): List<Pair<Float, Float>> {
    val (x0, y0, x1, y1) = p
    val x2 = p[4]; val y2 = p[5]; val x3 = p[6]; val y3 = p[7]
    return bezier(
        x0, y0, (-5 * x0 + 18 * x1 - 9 * x2 + 2 * x3) / 6, (-5 * y0 + 18 * y1 - 9 * y2 + 2 * y3) / 6,
        (2 * x0 - 9 * x1 + 18 * x2 - 5 * x3) / 6, (2 * y0 - 9 * y1 + 18 * y2 - 5 * y3) / 6, x3, y3, n,
    )
}

private fun b(a: Float, b: Float, c: Float, d: Float, t: Float): Float { val u = 1 - t; return u * u * u * a + 3 * u * u * t * b + 3 * u * t * t * c + t * t * t * d }

private fun bezier(x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, n: Int) =
    (0..n).map { val t = it / n.toFloat(); b(x0, x1, x2, x3, t) to b(y0, y1, y2, y3, t) }

/**
 * Un trait à main levée, remis au propre : droit s'il l'était presque, sinon une courbe lisse ; fermé s'il revenait à son
 * départ. Garde le départ, l'arrivée et la pression. Rien s'il est plus court que « court ».
 */
fun redresser(brut: List<Mesure>, court: Float): List<Mesure>? {
    if (brut.size < 3) return null
    // sans le tremblement d'une pointe presque immobile
    val fin = court / 30
    val p = ArrayList<Mesure>().apply { add(brut[0]) }
    for (m in brut) if (hypot(m.x - p.last().x, m.y - p.last().y) > fin) p.add(m)
    if (p.size < 3) return null
    val long = FloatArray(p.size)
    for (i in 1 until p.size) long[i] = long[i - 1] + hypot(p[i].x - p[i - 1].x, p[i].y - p[i - 1].y)
    val total = long.last()
    if (total < court) return null
    val n = (total / max(1f, fin * 2)).roundToInt().coerceIn(64, 400)
    var k = 1
    val r = (0..n).map { i -> // des points tous à la même distance
        val d = total * i / n
        while (k < p.size - 1 && long[k] < d) k++
        val a = p[k - 1]; val z = p[k]; val t = ((d - long[k - 1]) / max(1e-6f, long[k] - long[k - 1])).coerceIn(0f, 1f)
        fun m(u: Float, v: Float) = u + (v - u) * t
        Mesure(m(a.x, z.x), m(a.y, z.y), m(a.pression, z.pression), m(a.inclinaison, z.inclinaison), if (t < 0.5f) a.azimut else z.azimut)
    }
    val x0 = r[0].x; val y0 = r[0].y; val x3 = r[n].x; val y3 = r[n].y
    val corde = hypot(x3 - x0, y3 - y0)
    fun avec(q: List<Pair<Float, Float>>) = q.mapIndexed { i, (x, y) -> Mesure(x, y, r[i].pression, r[i].inclinaison, r[i].azimut) }
    if (corde < 0.12f * total) return avec(lisser(r, ferme = true))
    val ecart = r.maxOf { abs((x3 - x0) * (it.y - y0) - (y3 - y0) * (it.x - x0)) } / corde
    if (ecart < 0.045f * corde && total < 1.15f * corde) return avec((0..n).map { val t = it / n.toFloat(); x0 + (x3 - x0) * t to y0 + (y3 - y0) * t })
    return avec(arc(r, 0.03f * total) ?: lisser(r, ferme = false))
}

/** La courbe simple la plus proche ; rien si elle s'en écarte de plus de « permis » (un S serré, une spirale). */
private fun arc(r: List<Mesure>, permis: Float): List<Pair<Float, Float>>? {
    val n = r.size - 1
    val x0 = r[0].x; val y0 = r[0].y; val x3 = r[n].x; val y3 = r[n].y
    val t = FloatArray(n + 1) { it / n.toFloat() }
    var q = listOf<Pair<Float, Float>>()
    repeat(12) {
        var a = 0.0; var m = 0.0; var d = 0.0; var ux = 0.0; var uy = 0.0; var vx = 0.0; var vy = 0.0
        for (i in 0..n) {
            val s = t[i]; val u = 1 - s; val f = 3 * u * u * s; val g = 3 * u * s * s
            val dx = r[i].x - u * u * u * x0 - s * s * s * x3; val dy = r[i].y - u * u * u * y0 - s * s * s * y3
            a += f * f; m += f * g; d += g * g; ux += f * dx; uy += f * dy; vx += g * dx; vy += g * dy
        }
        val det = a * d - m * m
        if (abs(det) < 1e-9) return null
        val x1 = ((ux * d - vx * m) / det).toFloat(); val y1 = ((uy * d - vy * m) / det).toFloat()
        val x2 = ((vx * a - ux * m) / det).toFloat(); val y2 = ((vy * a - uy * m) / det).toFloat()
        q = bezier(x0, y0, x1, y1, x2, y2, x3, y3, n)
        // chaque mesure reprend la place la plus proche sur la courbe
        for (i in 1 until n) {
            val s = t[i]; val u = 1 - s
            val ex = b(x0, x1, x2, x3, s) - r[i].x; val ey = b(y0, y1, y2, y3, s) - r[i].y
            val px = 3 * (u * u * (x1 - x0) + 2 * u * s * (x2 - x1) + s * s * (x3 - x2)); val py = 3 * (u * u * (y1 - y0) + 2 * u * s * (y2 - y1) + s * s * (y3 - y2))
            val l = px * px + py * py
            if (l > 1e-6f) t[i] = (s - ((ex * px + ey * py) / l).coerceIn(-0.05f, 0.05f)).coerceIn(0f, 1f)
        }
    }
    val pire = r.maxOf { m -> q.minOf { (x, y) -> hypot(x - m.x, y - m.y) } }
    return q.takeIf { pire <= permis }
}

/** Moyenne avec les voisins : les petits tremblements disparaissent, l'allure reste. */
private fun lisser(r: List<Mesure>, ferme: Boolean): List<Pair<Float, Float>> {
    val n = r.size - 1
    val s = n * if (ferme) 0.05f else 0.03f
    val v = (3 * s).toInt() + 1
    val poids = FloatArray(v + 1) { exp(-it * it / (2 * s * s)) }
    fun pris(i: Int, f: (Mesure) -> Float): Float = when {
        ferme -> f(r[Math.floorMod(i, n)])
        i < 0 -> 2 * f(r[0]) - f(r[-i]) // le départ et l'arrivée ne bougent pas
        i > n -> 2 * f(r[n]) - f(r[2 * n - i])
        else -> f(r[i])
    }
    return (0..n).map { i ->
        var x = 0f; var y = 0f; var t = 0f
        for (d in -v..v) { val p = poids[abs(d)]; x += p * pris(i + d) { it.x }; y += p * pris(i + d) { it.y }; t += p }
        x / t to y / t
    }
}
