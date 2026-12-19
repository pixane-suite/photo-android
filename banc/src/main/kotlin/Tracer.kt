import pixane.coeur.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Rejoue une liste de traits avec les crayons de l'application (image de présentation). Usage : banc tracer traits.txt sortie.png
 * 1re ligne : largeur hauteur ; puis un trait par ligne : crayon taille opacité inclinaison azimut couleur(hexa) x y pression x y pression…
 */
fun tracer(traits: String, sortie: String) {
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
        }
        ImageIO.write(calque, "png", File(sortie))
        println("$n traits")
    }
}
