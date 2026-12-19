package pixane.coeur

/** Une petite image en mémoire, sans Android : aperçu des crayons. */
class ImageTableau(override val l: Int, override val h: Int) : Image {
    val px = IntArray(l * h)
    override fun lire(x: Int, y: Int, l: Int, h: Int) = IntArray(l * h).also { for (j in 0 until h) System.arraycopy(px, (y + j) * this.l + x, it, j * l, l) }
    override fun ecrire(x: Int, y: Int, l: Int, h: Int, px: IntArray) { for (j in 0 until h) System.arraycopy(px, j * l, this.px, (y + j) * this.l + x, l) }
}
