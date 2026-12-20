import pixane.coeur.*
import java.awt.BasicStroke
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.util.Random
import javax.imageio.ImageIO
import kotlin.math.*
import kotlin.system.exitProcess

/** Essai de « Tenir pour redresser » et de la courbe, sur des traits tremblés : banc lignes [image.png] */
fun lignes(sortie: String? = null) {
    val h = Random(7); var faux = 0
    val img = BufferedImage(1500, 1000, BufferedImage.TYPE_INT_RGB); val g = img.createGraphics()
    g.color = Color.WHITE; g.fillRect(0, 0, 1500, 1000); g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON)
    fun verifier(nom: String, bon: Boolean) { println((if (bon) "ok      " else "ERREUR  ") + nom); if (!bon) faux++ }
    var case = 0
    /** Un trait de la main : tremblement lent et rapide, puis la pointe presque immobile. */
    fun main(f: (Float) -> Pair<Float, Float>, tremble: Float = 4f): Pair<List<Mesure>, List<Mesure>?> {
        val a = h.nextFloat() * 6; val b = h.nextFloat() * 6
        val p = (0..120).map { val t = it / 120f; val (x, y) = f(t); Mesure(x + tremble * sin(a + 21 * t) + h.nextFloat() - 0.5f, y + tremble * cos(b + 17 * t) + h.nextFloat() - 0.5f, 0.2f + 0.6f * t) }
        val fin = p + (0..40).map { Mesure(p.last().x + h.nextFloat() - 0.5f, p.last().y + h.nextFloat() - 0.5f, 0.8f) }
        val r = redresser(fin, 60f)
        val ox = case % 3 * 500; val oy = case / 3 * 500; case++
        for ((l, c, e) in listOf(Triple(fin, Color(0xBBBBBB), 5f), Triple(r ?: listOf(), Color(0xC62828), 2f))) { g.color = c; g.stroke = BasicStroke(e); l.zipWithNext { u, v -> g.drawLine(ox + u.x.toInt(), oy + u.y.toInt(), ox + v.x.toInt(), oy + v.y.toInt()) } }
        return fin to r
    }
    fun ecart(r: List<Mesure>, f: (Float) -> Pair<Float, Float>) = r.maxOf { m -> (0..400).minOf { val (x, y) = f(it / 400f); hypot(x - m.x, y - m.y) } }
    fun virage(r: List<Mesure>) = (1 until r.size - 1).maxOf { i ->
        val a = atan2(r[i].y - r[i - 1].y, r[i].x - r[i - 1].x); val b = atan2(r[i + 1].y - r[i].y, r[i + 1].x - r[i].x); abs(atan2(sin(b - a), cos(b - a))) } * 180 / PI.toFloat()

    val droite = { t: Float -> 60f + 380 * t to 400f - 290 * t }
    main(droite).let { (p, r) ->
        val a = r!!.first(); val z = r.last(); val l = hypot(z.x - a.x, z.y - a.y)
        verifier("presque droit : droit", r.all { abs((z.x - a.x) * (it.y - a.y) - (z.y - a.y) * (it.x - a.x)) / l < 0.01f })
        verifier("départ et arrivée gardés", hypot(a.x - p[0].x, a.y - p[0].y) < 0.01f && hypot(z.x - p.last().x, z.y - p.last().y) < 3)
        verifier("pression gardée : %.2f à %.2f".format(a.pression, z.pression), a.pression < 0.25f && z.pression > 0.7f)
    }
    val arc = { t: Float -> 250 + 180 * cos(PI.toFloat() * (1 + t)) to 350 + 220 * sin(PI.toFloat() * (1 + t)) }
    val vague = { t: Float -> 50 + 400 * t to 250 + 90 * sin(4 * PI.toFloat() * t) }
    val leger = { t: Float -> 50 + 400 * t to 300 - 45 * sin(PI.toFloat() * t) }
    val rond = { t: Float -> 250 + 170 * cos(2 * PI.toFloat() * t) to 250 + 170 * sin(2 * PI.toFloat() * t) }
    for ((nom, f) in listOf("arc" to arc, "vague" to vague, "courbe légère, pas aplatie" to leger, "rond" to rond)) main(f).let { (p, r) ->
        verifier("%s : écart %.1f point, virage %.1f° au lieu de %.1f°".format(nom, ecart(r!!, f), virage(r), virage(p.take(121))), ecart(r, f) < 14 && virage(r) < 12)
    }
    main(rond).second!!.let { verifier("rond fermé", hypot(it[0].x - it.last().x, it[0].y - it.last().y) < 0.01f) }
    verifier("trop court : rien", redresser(listOf(Mesure(0f, 0f, 1f), Mesure(10f, 0f, 1f), Mesure(20f, 0f, 1f)), 60f) == null)
    verifier("un point : rien", redresser(List(50) { Mesure(5f, 5f, 1f) }, 60f) == null)
    val k = listOf(0f, 0f, 100f, -80f, 200f, 60f, 300f, 0f); val c = courbePar(k, 150)
    verifier("courbe : passe par les 4 points", listOf(0, 50, 100, 150).withIndex().all { (i, n) -> hypot(c[n].first - k[2 * i], c[n].second - k[2 * i + 1]) < 0.01f })
    val d = courbePar(listOf(0f, 0f, 100f, 50f, 200f, 100f, 300f, 150f), 60)
    verifier("courbe pas encore tirée : droite", d.all { (x, y) -> abs(y - x / 2) < 0.01f })
    // la gomme : reste, au milieu, d'une couleur pleine après n passages sans lever
    fun gomme(opacite: Float, passages: Int, pression: Float = 0.6f, taille: Float = 40f, toucher: Boolean = false): Float {
        val b = BufferedImage(300, 200, BufferedImage.TYPE_INT_ARGB).also { i -> for (y in 0 until 200) for (x in 0 until 300) i.setRGB(x, y, 0xFF203040.toInt()) }
        val t = Crayon(ImagePc(b), Brosse.FEUTRE.p, taille, 0, opacite, true, 0.3f)
        if (toucher) t.point(150f, 100f, pression, 0f, 0f)
        else for (n in 0 until passages) for (i in 0..40) { val u = if (n % 2 == 0) i else 40 - i; t.point(50f + 5 * u, 100f, pression, 0f, 0f) }
        t.finir()
        return (b.getRGB(150, 100) ushr 24) / 255f
    }
    for (taille in listOf(8f, 40f, 120f)) {
        val r = listOf(1, 2, 3, 5).map { gomme(0.5f, it, taille = taille) }
        verifier("gomme à 50 %%, taille %.0f, reste après 1, 2, 3 et 5 passages : %s".format(taille, r.joinToString { "%.0f %%".format(it * 100) }), r[0] in 0.4f..0.6f && r[1] in 0.17f..0.33f && r[2] < 0.2f && r[3] < 0.06f)
    }
    verifier("gomme à 100 % : tout, d'un passage", gomme(1f, 1) == 0f)
    val doux = gomme(0.5f, 1, 0.2f); val fort = gomme(0.5f, 1, 1f)
    verifier("appuyer efface plus : reste %.0f %% doucement, %.0f %% fort".format(doux * 100, fort * 100), doux > fort + 0.2f)
    gomme(0.5f, 1, toucher = true).let { verifier("un simple toucher vaut un passage : reste %.0f %%".format(it * 100), it in 0.4f..0.6f) }
    sortie?.let { ImageIO.write(img, "png", File(it)) }
    println(if (faux == 0) "TOUT EST BON" else "$faux ERREUR(S)")
    if (faux > 0) exitProcess(1)
}
