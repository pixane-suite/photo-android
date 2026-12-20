import pixane.coeur.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

class ImagePc(val b: BufferedImage) : Image {
    override val l get() = b.width
    override val h get() = b.height
    override fun lire(x: Int, y: Int, l: Int, h: Int): IntArray = b.getRGB(x, y, l, h, null, 0, l)
    override fun ecrire(x: Int, y: Int, l: Int, h: Int, px: IntArray) = b.setRGB(x, y, l, h, px, 0, l)
}

// effacer photo dossier x y [x y…]   (points en pixels, « x0 y0 x1 y1 cadre » : un cadre)  |  agrandir photo dossier 2|4
fun main(a: Array<String>) {
    if (a[0] == "planche") return planche(a[1])
    if (a[0] == "modeles") return modeles(a[1])
    if (a[0] == "cases") return cases(a[1])
    if (a[0] == "lignes") return lignes(a.getOrNull(1))
    if (a[0] == "tracer") return tracer(a[1], a[2], a.getOrNull(3))
    val lue = ImageIO.read(File(a[1]))
    val img = BufferedImage(lue.width, lue.height, BufferedImage.TYPE_INT_ARGB).also { it.graphics.drawImage(lue, 0, 0, null) }
    val photo = ImagePc(img); val d = File(a[2]); d.mkdirs(); val nom = File(a[1]).nameWithoutExtension
    fun sauver(b: BufferedImage, s: String) {
        val r = BufferedImage(b.width, b.height, BufferedImage.TYPE_INT_RGB); r.graphics.drawImage(b, 0, 0, null); ImageIO.write(r, "png", File(d, "$nom-$s.png"))
    }
    val ia = Ia(File(System.getenv("LOCALAPPDATA"), "Pixane/modeles"), System.getenv("FILS")?.toInt() ?: 4, false)
    ia.details = System.getenv("SANS_DETAILS") == null
    if (a[0] == "agrandir") {
        val f = a[3].toInt(); val s = BufferedImage(photo.l * f, photo.h * f, BufferedImage.TYPE_INT_ARGB)
        ia.agrandir(photo, f, ImagePc(s)) { true }; sauver(s, "x$f")
    } else {
        val cadre = a.last() == "cadre"; val n = a.drop(3).filter { it != "cadre" }.map { it.toFloat() }
        val pts = n.chunked(2).mapIndexed { i, p -> Point(p[0] / photo.l, p[1] / photo.h, if (cadre) 2 + i else 1) }
        ia.regarder(photo); val (ml, mh) = Masque.taille(photo.l, photo.h)
        val m = ia.choisir(pts, ml, mh)
        if (m == null) { println("rien trouve"); return }
        println("choisi : %.2f %% de la photo".format(m.v.count { it.toInt() != 0 } * 100.0 / m.v.size))
        val vue = BufferedImage(photo.l, photo.h, BufferedImage.TYPE_INT_ARGB); vue.graphics.drawImage(img, 0, 0, null)
        for (y in 0 until photo.h) for (x in 0 until photo.l) if (m.v[y * mh / photo.h * ml + x * ml / photo.l].toInt() != 0) vue.setRGB(x, y, (vue.getRGB(x, y) shr 1 and 0x7F7F7F) + 0xFF7F2000.toInt())
        sauver(vue, "choix")
        ia.effacer(photo, m, { _, _ -> }); sauver(img, "efface")
    }
    println(ia.durees.entries.joinToString("\n") { "${it.key} : ${it.value} ms" }); ia.close()
}
