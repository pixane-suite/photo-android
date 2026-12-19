package pixane.coeur

import java.util.Random
import java.util.stream.IntStream
import kotlin.math.max
import kotlin.math.min

/**
 * Rend ses détails à ce que LaMa invente, trop flou : pour chaque point du trou, on cherche ailleurs dans la photo un
 * endroit qui ressemble à ce que LaMa propose (PatchMatch), et on en reprend les détails. Les grandes formes et les
 * couleurs restent celles de LaMa.
 */
internal object Texture {
    private const val R = 3 // carrés comparés : 7 × 7
    private const val FLOU = 1 // rayon du flou qui sépare formes et détails (2, 3, 5 essayés : les formes de LaMa se perdent)

    /**
     * reference : la photo réduite (n × n) ; trou : 1 = à remplir ; lama : ce que propose l'IA.
     * Rend, pour chaque point, l'endroit (indice n × n) d'où prendre les détails, ou -1.
     */
    fun chercher(reference: FloatArray, trou: FloatArray, lama: FloatArray, n: Int): IntArray? {
        val nn = n * n
        // carrés entièrement dans la photo connue
        val somme = IntArray((n + 1) * (n + 1))
        for (y in 0 until n) for (x in 0 until n)
            somme[(y + 1) * (n + 1) + x + 1] = (if (trou[y * n + x] > 0) 1 else 0) + somme[y * (n + 1) + x + 1] + somme[(y + 1) * (n + 1) + x] - somme[y * (n + 1) + x]
        fun dans(x: Int, y: Int): Int {
            val x0 = max(0, x - R); val y0 = max(0, y - R); val x1 = min(n, x + R + 1); val y1 = min(n, y + R + 1)
            return somme[y1 * (n + 1) + x1] - somme[y0 * (n + 1) + x1] - somme[y1 * (n + 1) + x0] + somme[y0 * (n + 1) + x0]
        }
        val bon = BooleanArray(nn) { val x = it % n; val y = it / n; x in R until n - R && y in R until n - R && dans(x, y) == 0 }
        val sources = (0 until nn).filter { bon[it] }.toIntArray()
        if (sources.size < 2000) return null // pas assez de décor à copier
        val cibles = (0 until nn).filter { trou[it] > 0 }.toIntArray()

        val image = FloatArray(3 * nn) { if (trou[it % nn] > 0) lama[it] else reference[it] }
        val refDouce = flou(reference, n, 1)
        val ou = IntArray(nn) { -1 }
        val cout = FloatArray(nn)
        val hasard = Random(5)
        for (c in cibles) ou[c] = sources[hasard.nextInt(sources.size)]

        fun distance(a: FloatArray, b: FloatArray, p: Int, q: Int, max: Float): Float {
            val px = p % n; val py = p / n
            var d = 0f
            for (dy in -R..R) {
                val y = py + dy
                if (y < 0 || y >= n) continue
                for (dx in -R..R) {
                    if (px + dx < 0 || px + dx >= n) continue
                    val i = y * n + px + dx; val j = q + dy * n + dx
                    val r = a[i] - b[j]; val v = a[nn + i] - b[nn + j]; val u = a[2 * nn + i] - b[2 * nn + j]
                    d += r * r + v * v + u * u
                }
                if (d > max) return d
            }
            return d
        }

        // LaMa est flou : comparer avec la photo adoucie
        val a = flou(image, n, 1)
        IntStream.range(0, cibles.size).parallel().forEach { k -> cout[cibles[k]] = distance(a, refDouce, cibles[k], ou[cibles[k]], Float.MAX_VALUE) }
        for (tour in 0 until 4) {
            val sens = if (tour % 2 == 0) 1 else -1
            for (k0 in cibles.indices) {
                val p = cibles[if (sens > 0) k0 else cibles.size - 1 - k0]
                val x = p % n; val y = p / n
                fun essayer(q: Int) {
                    if (q < 0 || q >= nn || !bon[q] || q == ou[p]) return
                    val d = distance(a, refDouce, p, q, cout[p])
                    if (d < cout[p]) { cout[p] = d; ou[p] = q }
                }
                if (x - sens in 0 until n && ou[p - sens] >= 0) essayer(ou[p - sens] + sens)
                if (y - sens in 0 until n && ou[p - sens * n] >= 0) essayer(ou[p - sens * n] + sens * n)
                var rayon = if (tour == 0) n / 2 else n / 8
                while (rayon >= 1) {
                    val qx = ou[p] % n + hasard.nextInt(2 * rayon + 1) - rayon; val qy = ou[p] / n + hasard.nextInt(2 * rayon + 1) - rayon
                    if (qx in 0 until n && qy in 0 until n) essayer(qy * n + qx)
                    rayon /= 2
                }
            }
        }
        return ou
    }

    /**
     * Pose le résultat à la taille de la photo. px : le morceau (l × h) ; neuf : LaMa agrandi (3 plans), modifié sur place.
     */
    fun poser(px: IntArray, l: Int, h: Int, neuf: FloatArray, reference: FloatArray, lama: FloatArray, trou: FloatArray, ou: IntArray, n: Int) {
        val nn = n * n; val np = l * h
        val melange = FloatArray(3 * nn) { if (trou[it % nn] > 0) lama[it] else reference[it] }
        val bas = reduire(Plans(n, n, flou(melange, n, FLOU)), l, h).v
        val refBas = reduire(Plans(n, n, flou(reference, n, FLOU)), l, h).v
        val ex = l / n.toFloat(); val ey = h / n.toFloat()
        IntStream.range(0, h).parallel().forEach { y ->
            for (x in 0 until l) {
                val cx = min(n - 1, (x / ex).toInt()); val cy = min(n - 1, (y / ey).toInt())
                if (ou[cy * n + cx] < 0) continue
                var r = 0f; var v = 0f; var b = 0f; var t = 0
                for (dy in -1..1) for (dx in -1..1) {
                    val ux = cx + dx; val uy = cy + dy
                    if (ux !in 0 until n || uy !in 0 until n) continue
                    val q = ou[uy * n + ux]
                    if (q < 0) continue
                    val sx = (x + (q % n - ux) * ex).toInt(); val sy = (y + (q / n - uy) * ey).toInt()
                    if (sx !in 0 until l || sy !in 0 until h) continue
                    val j = sy * l + sx; val o = px[j]
                    r += (o shr 16 and 255) - refBas[j]; v += (o shr 8 and 255) - refBas[np + j]; b += (o and 255) - refBas[2 * np + j]; t++
                }
                if (t == 0) continue
                val i = y * l + x
                neuf[i] = bas[i] + r / t; neuf[np + i] = bas[np + i] + v / t; neuf[2 * np + i] = bas[2 * np + i] + b / t
            }
        }
    }

    /** Flou carré passé deux fois, par plan. */
    private fun flou(s: FloatArray, n: Int, r: Int): FloatArray {
        var a = s
        repeat(2) { a = colonnes(lignes(a, n, r), n, r) }
        return a
    }

    private fun lignes(s: FloatArray, n: Int, r: Int): FloatArray {
        val d = FloatArray(s.size)
        for (y in 0 until 3 * n) {
            val o = y * n; var t = 0f
            for (x in -r..r) t += s[o + x.coerceIn(0, n - 1)]
            for (x in 0 until n) { d[o + x] = t / (2 * r + 1); t += s[o + min(n - 1, x + r + 1)] - s[o + max(0, x - r)] }
        }
        return d
    }

    private fun colonnes(s: FloatArray, n: Int, r: Int): FloatArray {
        val d = FloatArray(s.size); val t = FloatArray(n)
        for (c in 0 until 3) {
            val o = c * n * n
            t.fill(0f)
            for (y in -r..r) { val l = o + y.coerceIn(0, n - 1) * n; for (x in 0 until n) t[x] += s[l + x] }
            for (y in 0 until n) {
                val l = o + y * n; val plus = o + min(n - 1, y + r + 1) * n; val moins = o + max(0, y - r) * n
                for (x in 0 until n) { d[l + x] = t[x] / (2 * r + 1); t[x] += s[plus + x] - s[moins + x] }
            }
        }
        return d
    }
}
