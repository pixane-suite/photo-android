import pixane.coeur.*
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.sin

/** Planche de tous les crayons : pression croissante, stylet incliné, hachures, traits croisés, gomme. Usage : banc planche sortie.png */
fun planche(sortie: String) {
    val h = 170; val l = 1900; val n = Brosse.entries.size
    val calque = BufferedImage(l, h * n, BufferedImage.TYPE_INT_ARGB); val img = ImagePc(calque)
    for ((i, b) in Brosse.entries.withIndex()) {
        val y = h * i + h / 2f; val t0 = System.nanoTime(); var points = 0
        fun trait(c: Int, gomme: Boolean = false, taille: Float = b.p.taille, f: (Float) -> FloatArray, pas: Int = 60) {
            val t = Crayon(img, b.p, taille, c, 1f, gomme, 0.3f, i + 1)
            for (k in 0..pas) { val p = f(k / pas.toFloat()); t.point(p[0], p[1], p[2], p[3], p[4]); t.rafraichir(); points++ }
            t.finir()
        }
        val bleu = 0x1F3A8A; val rouge = 0xB3261E
        trait(bleu, f = { t -> floatArrayOf(190 + 480 * t, y + 38 * sin(t * 2 * PI.toFloat()), t, 0f, 0f) })
        trait(bleu, f = { t -> floatArrayOf(720 + 230 * t, y - 20 + 30 * t, 0.6f, 0.9f, 0.7f) })
        trait(bleu, f = { t -> val z = t * 14; val u = z - z.toInt(); floatArrayOf(1000 + 260 * t + (if (z.toInt() % 2 == 0) u else 1 - u) * 60, y - 55 + 110 * (if (z.toInt() % 2 == 0) u else 1 - u), 0.5f, 0f, 0f) }, pas = 220)
        trait(rouge, f = { t -> floatArrayOf(1370 + 200 * t, y - 45 + 90 * t, 0.7f, 0f, 0f) }); trait(0x2E7D32, f = { t -> floatArrayOf(1370 + 200 * t, y + 45 - 90 * t, 0.7f, 0f, 0f) })
        trait(rouge, f = { t -> floatArrayOf(1640 + 220 * t, y, 0.7f, 0f, 0f) }, taille = b.p.taille * 1.5f); trait(0, true, f = { t -> floatArrayOf(1750f, y - 60 + 120 * t, 0.8f, 0f, 0f) })
        println("%-13s %.2f ms par mesure du stylet".format(b.name, (System.nanoTime() - t0) / 1e6 / points))
    }
    val r = BufferedImage(l, h * n, BufferedImage.TYPE_INT_RGB); val g = r.createGraphics(); g.color = Color.WHITE; g.fillRect(0, 0, l, h * n); g.drawImage(calque, 0, 0, null)
    g.color = Color.GRAY; g.font = g.font.deriveFont(20f); Brosse.entries.forEachIndexed { i, b -> g.drawString(b.name, 8, h * i + h / 2) }
    ImageIO.write(r, "png", File(sortie))
}

/** Tous les modèles, pour les juger d'un coup d'œil : pression qui monte, puis un aller-retour qui se recouvre. */
fun modeles(sortie: String) {
    val h = 120; val l = 620; val col = 4; val v = VARIANTES; val n = (v.size + col - 1) / col
    val calque = BufferedImage(l * col, h * n, BufferedImage.TYPE_INT_ARGB); val img = ImagePc(calque)
    val lent = ArrayList<Pair<Double, String>>()
    v.forEachIndexed { i, m ->
        val x = l * (i % col).toFloat(); val y = h * (i / col) + h / 2f + 8; val t0 = System.nanoTime(); val taille = minOf(m.p.taille, 80f)
        val t = Crayon(img, m.p, taille, 0x1F3A8A, 1f, false, 0.3f, i + 1)
        for (k in 0..60) { val u = k / 60f; t.point(x + 40 + 330 * u, y + 24 * sin(u * 2 * PI.toFloat()), 0.1f + 0.9f * u, 0f, 0f); t.rafraichir() }
        t.finir()
        val z = Crayon(img, m.p, minOf(taille, 46f), 0xB3261E, 1f, false, 0.3f, i + 1)
        for (k in 0..60) { val u = k / 60f; val w = u * 4 % 1f; z.point(x + 420 + 140 * (if ((u * 4).toInt() % 2 == 0) w else 1 - w), y - 26 + 52 * u, 0.6f, 0f, 0f) }
        z.finir()
        lent.add((System.nanoTime() - t0) / 1e6 / 122 to m.cle)
    }
    val r = BufferedImage(l * col, h * n, BufferedImage.TYPE_INT_RGB); val g = r.createGraphics(); g.color = Color.WHITE; g.fillRect(0, 0, l * col, h * n); g.drawImage(calque, 0, 0, null)
    g.color = Color.GRAY; g.font = g.font.deriveFont(15f); v.forEachIndexed { i, m -> g.drawString(m.cle, l * (i % col) + 6, h * (i / col) + 14) }
    ImageIO.write(r, "png", File(sortie))
    println("${v.size} modèles ; les plus lents (ms par mesure) : " + lent.sortedByDescending { it.first }.take(5).joinToString { "%s %.2f".format(it.second, it.first) })
}

/** Un trait par modèle, sur fond transparent, l'un sous l'autre : la matière de outils/planche_crayons.py. */
fun cases(sortie: String) {
    val l = 440; val h = 150
    val b = BufferedImage(l, h * VARIANTES.size, BufferedImage.TYPE_INT_ARGB)
    val encres = intArrayOf(0x30343B, 0x1F3A8A, 0x111827, 0x8E1F3B, 0x00897B, 0xE0A800, 0x2B2B2B, 0xD9428C, 0xC62828, 0x2F7FD0, 0x6D4BC3, 0xC2571A, 0x2E7D32, 0xE0451F)
    VARIANTES.forEachIndexed { i, m ->
        val c = BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB)
        val t = Crayon(ImagePc(c), m.p, (m.p.taille * 1.5f).coerceIn(4f, 66f), encres[m.famille.ordinal], 1f, false, 0.2f, i + 1)
        for (k in 0..80) { val u = k / 80f; t.point(50 + 340 * u, h / 2f + 24 * sin(u * 2 * PI.toFloat()), 0.12f + 0.88f * u, 0f, 0f) }
        t.finir()
        b.createGraphics().drawImage(c, 0, h * i, null)
    }
    ImageIO.write(b, "png", File(sortie))
}
