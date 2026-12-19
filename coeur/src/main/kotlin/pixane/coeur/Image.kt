package pixane.coeur

/** Une image dont on lit et écrit des morceaux (0xAARRGGBB) : Bitmap sur la tablette, BufferedImage sur le PC. */
interface Image {
    val l: Int
    val h: Int
    fun lire(x: Int, y: Int, l: Int, h: Int): IntArray
    fun ecrire(x: Int, y: Int, l: Int, h: Int, px: IntArray)
}

data class Cadre(val x: Int, val y: Int, val l: Int, val h: Int)

/** Ce qui est choisi, en plus petit que la photo (côté le plus grand : 2048 au plus) ; différent de 0 = choisi. */
class Masque(val l: Int, val h: Int, val v: ByteArray = ByteArray(l * h)) {
    fun vide() = v.none { it.toInt() != 0 }

    companion object {
        const val COTE_MAX = 2048
        fun taille(l: Int, h: Int): Pair<Int, Int> {
            val e = minOf(1f, COTE_MAX / maxOf(l, h).toFloat())
            return maxOf(1, Math.round(l * e)) to maxOf(1, Math.round(h * e))
        }
    }
}

/** Élargit le masque d'un rayon « r » (forme ronde, calcul en deux passes par distances). */
fun Masque.elargir(r: Int): Masque {
    if (r <= 0) return Masque(l, h, v.copyOf())
    // distance verticale au point choisi le plus proche, puis recherche horizontale
    val loin = r + 1
    val d = IntArray(l * h)
    for (x in 0 until l) {
        var n = loin
        for (y in 0 until h) { n = if (v[y * l + x].toInt() != 0) 0 else minOf(loin, n + 1); d[y * l + x] = n }
        n = loin
        for (y in h - 1 downTo 0) { n = if (v[y * l + x].toInt() != 0) 0 else minOf(loin, n + 1); d[y * l + x] = minOf(d[y * l + x], n) }
    }
    val s = Masque(l, h)
    val largeur = IntArray(loin + 1) { if (it > r) -1 else Math.sqrt((r * r - it * it).toDouble()).toInt() }
    for (y in 0 until h) {
        var plein = -1 // dernière colonne déjà remplie
        for (x in 0 until l) {
            val w = largeur[d[y * l + x]]
            if (w < 0) continue
            for (i in maxOf(plein + 1, x - w)..minOf(l - 1, x + w)) s.v[y * l + i] = 1
            plein = maxOf(plein, minOf(l - 1, x + w))
        }
    }
    return s
}

/** Bouche les petits trous entourés par le choix (un bout oublié entre deux jambes), pas les grands (l'intérieur d'un anneau). */
fun Masque.boucher(max: Int): Masque {
    val vu = BooleanArray(l * h); val pile = IntArray(l * h)
    for (i0 in v.indices) {
        if (v[i0].toInt() != 0 || vu[i0]) continue
        var n = 0; var fin = 0; var bord = false
        pile[fin++] = i0; vu[i0] = true
        while (n < fin) {
            val i = pile[n++]; val x = i % l; val y = i / l
            if (x == 0 || y == 0 || x == l - 1 || y == h - 1) bord = true
            fun voir(j: Int) { if (!vu[j] && v[j].toInt() == 0) { vu[j] = true; pile[fin++] = j } }
            if (x > 0) voir(i - 1); if (x < l - 1) voir(i + 1); if (y > 0) voir(i - l); if (y < h - 1) voir(i + l)
        }
        if (!bord && fin <= max) for (k in 0 until fin) v[pile[k]] = 1
    }
    return this
}

/** Les morceaux séparés du masque ; ceux dont les cadres (avec « marge ») se touchent sont réunis. */
fun Masque.morceaux(marge: Int): List<Cadre> {
    val vu = BooleanArray(l * h)
    val pile = IntArray(l * h)
    val c = ArrayList<IntArray>()
    for (i0 in v.indices) {
        if (v[i0].toInt() == 0 || vu[i0]) continue
        var n = 0
        pile[n++] = i0; vu[i0] = true
        var x0 = l; var y0 = h; var x1 = -1; var y1 = -1
        while (n > 0) {
            val i = pile[--n]; val x = i % l; val y = i / l
            if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
            fun voir(j: Int) { if (!vu[j] && v[j].toInt() != 0) { vu[j] = true; pile[n++] = j } }
            if (x > 0) voir(i - 1); if (x < l - 1) voir(i + 1); if (y > 0) voir(i - l); if (y < h - 1) voir(i + l)
        }
        c.add(intArrayOf(x0, y0, x1, y1))
    }
    var change = true
    while (change) {
        change = false
        boucle@ for (a in c.indices) for (b in a + 1 until c.size) {
            val p = c[a]; val q = c[b]
            if (p[0] - marge <= q[2] && q[0] - marge <= p[2] && p[1] - marge <= q[3] && q[1] - marge <= p[3]) {
                c[a] = intArrayOf(minOf(p[0], q[0]), minOf(p[1], q[1]), maxOf(p[2], q[2]), maxOf(p[3], q[3]))
                c.removeAt(b); change = true
                break@boucle
            }
        }
    }
    return c.map { Cadre(it[0], it[1], it[2] - it[0] + 1, it[3] - it[1] + 1) }
}

/** Trois plans R, V, B (0 à 255). */
class Plans(val l: Int, val h: Int, val v: FloatArray = FloatArray(3 * l * h))

/** Réduit par moyenne des points couverts, ou agrandit en bilinéaire : séparé en largeur puis en hauteur. */
fun reduire(s: Plans, l: Int, h: Int): Plans {
    val (dx, px) = poids(s.l, l); val (dy, py) = poids(s.h, h)
    val m = FloatArray(3 * l * s.h)
    for (c in 0 until 3) for (y in 0 until s.h) {
        val o = (c * s.h + y) * s.l; val d = (c * s.h + y) * l
        for (x in 0 until l) { var t = 0f; val p = px[x]; for (k in p.indices) t += s.v[o + dx[x] + k] * p[k]; m[d + x] = t }
    }
    val r = Plans(l, h)
    for (c in 0 until 3) for (y in 0 until h) {
        val p = py[y]; val d = (c * h + y) * l
        for (k in p.indices) { val o = (c * s.h + dy[y] + k) * l; val q = p[k]; for (x in 0 until l) r.v[d + x] += m[o + x] * q }
    }
    return r
}

private fun poids(a: Int, b: Int): Pair<IntArray, Array<FloatArray>> {
    val e = a / b.toDouble(); val rayon = maxOf(1.0, e)
    val debut = IntArray(b)
    val p = Array(b) { i ->
        val c = (i + 0.5) * e - 0.5
        val d = Math.ceil(c - rayon).toInt().coerceIn(0, a - 1); val f = Math.floor(c + rayon).toInt().coerceIn(d, a - 1)
        debut[i] = d
        val q = FloatArray(f - d + 1) { k -> maxOf(0.0, 1 - Math.abs(d + k - c) / rayon).toFloat() }
        val s = q.sum()
        if (s > 0) for (k in q.indices) q[k] /= s else q[0] = 1f
        q
    }
    return debut to p
}

fun plans(px: IntArray, l: Int, h: Int): Plans {
    val r = Plans(l, h); val n = l * h
    for (i in 0 until n) { val c = px[i]; r.v[i] = (c shr 16 and 255).toFloat(); r.v[n + i] = (c shr 8 and 255).toFloat(); r.v[2 * n + i] = (c and 255).toFloat() }
    return r
}

fun octet(v: Float) = Math.round(v).coerceIn(0, 255)
