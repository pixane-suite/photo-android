import pixane.coeur.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Rejoue une liste de traits avec les crayons de l'application (image de présentation). Usage : banc tracer traits.txt sortie.png
 * 1re ligne : largeur hauteur ; puis un trait par ligne : crayon taille opacité inclinaison azimut couleur(hexa) x y pression x y pression…
 * Avec un dossier en plus : 150 images intermédiaires, à moitié grandeur, pour montrer le dessin qui se fait.
 */
fun tracer(traits: String, sortie: String, etapes: String? = null) {
    val total = if (etapes == null) 0 else File(traits).useLines { it.count() } - 1; var etape = 0
    etapes?.let { File(it).mkdirs() }
    File(traits).bufferedReader().use { f ->
        val (l, h) = f.readLine().trim().split(' ').map { it.toInt() }
        val calque = BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB); val img = ImagePc(calque)
        var n = 0
        f.forEachLine { ligne ->
            val m = ligne.trim().split(' ')
            if (m.size < 12) return@forEachLine
            val t = Crayon(img, Brosse.valueOf(m[0]).p, m[1].toFloat(), m[5].toInt(16), m[2].toFloat(), false, 0.3f, ++n)
            for (i in 6..m.size - 3 step 3) t.point(m[i].toFloat(), m[i + 1].toFloat(), m[i + 2].toFloat(), m[3].toFloat(), m[4].toFloat())
            t.finir()
            // plus serrées au début : les grands coups de pinceau se voient un par un
            if (etapes != null && n >= total * (etape / 149.0).let { it * it }) {
                val p = BufferedImage(l / 2, h / 2, BufferedImage.TYPE_INT_ARGB)
                p.createGraphics().apply { setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR); drawImage(calque, 0, 0, l / 2, h / 2, null); dispose() }
                ImageIO.write(p, "png", File(etapes, "%03d.png".format(etape++)))
            }
        }
        ImageIO.write(calque, "png", File(sortie))
        println("$n traits")
    }
}
