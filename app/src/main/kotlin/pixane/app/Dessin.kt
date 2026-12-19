package pixane.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import pixane.coeur.Brosse
import pixane.coeur.Crayon
import pixane.coeur.Image
import kotlin.math.max
import kotlin.math.min

/**
 * Le dessin : un calque transparent posé sur la photo, en carreaux créés seulement là où l'on dessine (une page presque
 * vide ne prend presque pas de mémoire, et l'écran ne recharge que ce qui vient de changer).
 */
class Dessin(override val l: Int, override val h: Int) : Image {
    private val nx = (l + COTE - 1) / COTE
    private val carreaux = arrayOfNulls<Bitmap>(nx * ((h + COTE - 1) / COTE))

    val marques = LongArray(carreaux.size) // change à chaque écriture d'un carreau : ce qui reste à garder

    fun pleins() = carreaux.indices.filter { carreaux[it] != null }
    fun copieCarreau(n: Int): Bitmap = carreaux[n]!!.copy(Bitmap.Config.ARGB_8888, false)
    fun poser(n: Int, b: Bitmap) { b.setHasMipMap(true); carreaux[n] = b; marques[n] = ++compteur }
    fun copie() = Dessin(l, h).also { d -> for (n in pleins()) d.poser(n, carreaux[n]!!.copy(Bitmap.Config.ARGB_8888, true)) }

    /** Pose un autre dessin de même grandeur sur celui-ci. */
    fun ajouter(d: Dessin, p: Paint) { for (n in d.pleins()) { if (carreaux[n] == null) poser(n, neuf()); Canvas(carreaux[n]!!).drawBitmap(d.carreaux[n]!!, 0f, 0f, p); marques[n] = ++compteur } }

    fun vide() = carreaux.all { it == null }

    private fun neuf() = Bitmap.createBitmap(COTE, COTE, Bitmap.Config.ARGB_8888).also { it.setHasMipMap(true) } // net aussi vu de loin

    private inline fun chaque(x: Int, y: Int, l: Int, h: Int, f: (n: Int, x0: Int, y0: Int, x1: Int, y1: Int) -> Unit) {
        for (cy in y / COTE..(y + h - 1) / COTE) for (cx in x / COTE..(x + l - 1) / COTE)
            f(cy * nx + cx, max(x, cx * COTE), max(y, cy * COTE), min(x + l, (cx + 1) * COTE), min(y + h, (cy + 1) * COTE))
    }

    override fun lire(x: Int, y: Int, l: Int, h: Int): IntArray {
        val s = IntArray(l * h)
        chaque(x, y, l, h) { n, x0, y0, x1, y1 -> carreaux[n]?.getPixels(s, (y0 - y) * l + x0 - x, l, x0 % COTE, y0 % COTE, x1 - x0, y1 - y0) }
        return s
    }

    override fun ecrire(x: Int, y: Int, l: Int, h: Int, px: IntArray) = chaque(x, y, l, h) { n, x0, y0, x1, y1 ->
        (carreaux[n] ?: neuf().also { carreaux[n] = it }).setPixels(px, (y0 - y) * l + x0 - x, l, x0 % COTE, y0 % COTE, x1 - x0, y1 - y0)
        marques[n] = ++compteur
    }

    /** Dans les mesures de la photo. */
    fun dessiner(c: Canvas, p: Paint?) {
        for (n in carreaux.indices) c.drawBitmap(carreaux[n] ?: continue, (n % nx * COTE).toFloat(), (n / nx * COTE).toFloat(), p)
    }

    /** Dessine autre chose (un texte) sur des carreaux neufs ; rend ceux d'avant, pour Annuler. */
    fun peindre(x: Int, y: Int, l: Int, h: Int, f: (Canvas) -> Unit): Map<Int, Bitmap?> {
        val avant = HashMap<Int, Bitmap?>()
        chaque(x, y, l, h) { n, x0, y0, x1, y1 ->
            avant[n] = carreaux[n]
            val b = neuf()
            val c = Canvas(b)
            carreaux[n]?.let { c.drawBitmap(it, 0f, 0f, null) }
            c.translate(-(n % nx * COTE).toFloat(), -(n / nx * COTE).toFloat())
            c.clipRect(x0, y0, x1, y1)
            f(c)
            poser(n, b)
        }
        return avant
    }

    fun toutEffacer(): Map<Int, Bitmap?> = remettre(carreaux.indices.filter { carreaux[it] != null }.associateWith { null })

    /** Remet ces carreaux ; rend ceux qui étaient là. */
    fun remettre(m: Map<Int, Bitmap?>): Map<Int, Bitmap?> = m.keys.associateWith { carreaux[it] }.also { for ((n, b) in m) { carreaux[n] = b; marques[n] = ++compteur } }

    companion object {
        const val COTE = 256
        @Volatile private var compteur = System.currentTimeMillis() * 1000 // jamais deux fois la même marque, même un autre jour
    }
}

/** Les réglages du dessin ; chaque crayon garde sa taille et son opacité, même après avoir fermé l'application. */
class ReglagesDessin(c: Context) {
    private val p = c.getSharedPreferences("dessin", Context.MODE_PRIVATE)

    private var choisie by mutableStateOf(Brosse.entries.find { it.name == p.getString("crayon", null) } ?: Brosse.CRAYON)
    var brosse: Brosse
        get() = choisie
        set(v) { choisie = v; gomme = false; pipette = false }
    var gomme by mutableStateOf(false)
    var pipette by mutableStateOf(false) // le prochain toucher prend la couleur de l'image
    var couleur by mutableIntStateOf(p.getInt("couleur", 0x1F2328)) // 0xRRGGBB
    var stable by mutableFloatStateOf(p.getFloat("stable", 0.3f))
    val recentes = mutableStateListOf<Int>().apply { p.getString("recentes", "")!!.split(',').mapNotNullTo(this) { it.toIntOrNull() } }
    private val tailles = mutableStateMapOf<String, Float>()
    private val opacites = mutableStateMapOf<String, Float>()

    private fun nom(efface: Boolean) = if (efface) "GOMME" else brosse.name
    private fun normale(efface: Boolean) = if (efface) 40f else brosse.taille

    /** Taille pour une page de 2560 points de large ; suit la grandeur de la photo. */
    fun taille(efface: Boolean = gomme) = nom(efface).let { n -> tailles[n] ?: p.getFloat("taille_$n", normale(efface)) }
    fun opacite(efface: Boolean = gomme) = nom(efface).let { n -> opacites[n] ?: p.getFloat("opacite_$n", 1f) }
    fun mettreTaille(v: Float) { tailles[nom(gomme)] = v }
    fun mettreOpacite(v: Float) { opacites[nom(gomme)] = v }
    fun points(d: Image, efface: Boolean) = taille(efface) * max(d.l, d.h) / 2560f

    /** Un nouveau trait : c'est le moment de garder les réglages et la couleur. */
    fun crayon(d: Image, efface: Boolean, graine: Int, verrou: Boolean): Crayon {
        if (!efface && couleur !in recentes) { recentes.add(0, couleur); while (recentes.size > 6) recentes.removeAt(recentes.size - 1) }
        p.edit().apply {
            putString("crayon", brosse.name); putInt("couleur", couleur); putFloat("stable", stable); putString("recentes", recentes.joinToString(","))
            for ((n, v) in tailles) putFloat("taille_$n", v)
            for ((n, v) in opacites) putFloat("opacite_$n", v)
        }.apply()
        // la gomme a toujours un bord net, quel que soit le crayon
        return Crayon(d, if (efface) Brosse.FEUTRE else brosse, max(1f, points(d, efface)), couleur, opacite(efface), efface, stable, graine, verrou)
    }
}
