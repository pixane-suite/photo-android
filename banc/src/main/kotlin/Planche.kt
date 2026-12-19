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
