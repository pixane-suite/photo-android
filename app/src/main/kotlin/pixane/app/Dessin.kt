package pixane.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import pixane.coeur.Brosse
import org.json.JSONArray
import org.json.JSONObject
import pixane.coeur.Cadre
import pixane.coeur.Crayon
import pixane.coeur.Estompe
import pixane.coeur.Image
import pixane.coeur.Pointe
import pixane.coeur.Trait
import pixane.coeur.VARIANTES
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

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

    /** Le plus petit cadre qui contient tout ce qui est peint ; null : rien. */
    fun cadre(): Cadre? {
        var x0 = l; var y0 = h; var x1 = -1; var y1 = -1
        val px = IntArray(COTE * COTE)
        for (n in pleins()) {
            carreaux[n]!!.getPixels(px, 0, COTE, 0, 0, COTE, COTE)
            for (i in px.indices) if (px[i] ushr 24 > 2) {
                val x = n % nx * COTE + i % COTE; val y = n / nx * COTE + i / COTE
                x0 = min(x0, x); x1 = max(x1, x); y0 = min(y0, y); y1 = max(y1, y)
            }
        }
        return if (x1 < 0) null else Cadre(x0, y0, x1 - x0 + 1, y1 - y0 + 1)
    }

    /** Pose un autre dessin de même grandeur sur celui-ci. */
    fun ajouter(d: Dessin, p: Paint) { for (n in d.pleins()) { if (carreaux[n] == null) poser(n, neuf()); Canvas(carreaux[n]!!).drawBitmap(d.carreaux[n]!!, 0f, 0f, p); marques[n] = ++compteur } }

    fun vide() = carreaux.all { it == null }

    /** Oublie les carreaux où il ne reste rien. */
    fun alleger() {
        val px = IntArray(COTE * COTE)
        for (n in pleins()) { carreaux[n]!!.getPixels(px, 0, COTE, 0, 0, COTE, COTE); if (px.all { it ushr 24 == 0 }) { carreaux[n] = null; marques[n] = ++compteur } }
    }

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

    // Vu de près : chaque carreau avec un point de ses voisins tout autour. Sans lui, l'agrandissement lissé s'arrête au bord du
    // carreau et les traits y paraissent coupés. Refait seulement quand le carreau ou un voisin a changé.
    private class Borde(val s: BitmapShader, val marque: Long)
    private val bordes = HashMap<Int, Borde>()
    private val aire = Rect()

    private fun borde(n: Int): Borde? {
        val cx = n % nx; val cy = n / nx; val ny = carreaux.size / nx
        var marque = 0L; var utile = false
        for (y in max(0, cy - 1)..min(ny - 1, cy + 1)) for (x in max(0, cx - 1)..min(nx - 1, cx + 1)) { val i = y * nx + x; marque = max(marque, marques[i]); utile = utile || carreaux[i] != null }
        if (!utile) { bordes.remove(n); return null }
        bordes[n]?.let { if (it.marque == marque) return it }
        val g = COTE + 2
        val tout = Bitmap.createBitmap(g, g, Bitmap.Config.ARGB_8888) // neuf : l'écran lit peut-être encore l'ancien
        val c = Canvas(tout)
        for (y in cy - 1..cy + 1) for (x in cx - 1..cx + 1) {
            // hors de la page : le bord du carreau est répété, la page ne pâlit pas
            val vx = x in 0 until nx; val vy = y in 0 until ny
            val b = carreaux[(if (vy) y else cy) * nx + (if (vx) x else cx)] ?: continue
            val ox = if (x < cx) 0 else if (x > cx) g - 1 else 1; val oy = if (y < cy) 0 else if (y > cy) g - 1 else 1
            val lx = if (x == cx) COTE else 1; val ly = if (y == cy) COTE else 1
            val sx = if (x == cx || (x > cx) == vx) 0 else COTE - 1; val sy = if (y == cy || (y > cy) == vy) 0 else COTE - 1
            c.drawBitmap(b, Rect(sx, sy, sx + lx, sy + ly), Rect(ox, oy, ox + lx, oy + ly), null)
        }
        return Borde(BitmapShader(tout, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP), marque).also { bordes[n] = it }
    }

    /** Agrandi à l'écran : les carreaux se raccordent sans couture. */
    private fun dessinerPres(c: Canvas, p: Paint?) {
        if (!c.getClipBounds(aire)) return
        val q = Paint(p ?: Paint(Paint.FILTER_BITMAP_FLAG)).apply { isAntiAlias = false; isFilterBitmap = true }
        val ny = carreaux.size / nx
        val vus = HashSet<Int>()
        for (cy in max(0, aire.top / COTE)..min(ny - 1, aire.bottom / COTE)) for (cx in max(0, aire.left / COTE)..min(nx - 1, aire.right / COTE)) {
            val n = cy * nx + cx
            vus.add(n)
            val k = borde(n) ?: continue
            val x = (cx * COTE).toFloat(); val y = (cy * COTE).toFloat()
            k.s.setLocalMatrix(Matrix().apply { setTranslate(x - 1, y - 1) })
            q.shader = k.s
            c.drawRect(x, y, x + COTE, y + COTE, q)
        }
        bordes.keys.retainAll(vus) // la mémoire ne garde que ce qui est à l'écran
    }

    /** Dans les mesures de la photo ; « pres » : agrandi à l'écran. */
    fun dessiner(c: Canvas, p: Paint?, pres: Boolean = false) {
        if (pres) return dessinerPres(c, p)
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

    /** Une copie tournée, retournée ou recadrée. */
    fun transforme(m: Matrix, l2: Int, h2: Int): Dessin {
        val d = Dessin(l2, h2)
        val p = Paint(Paint.FILTER_BITMAP_FLAG)
        val places = pleins().associateWith { n -> RectF(0f, 0f, COTE.toFloat(), COTE.toFloat()).apply { offset((n % nx * COTE).toFloat(), (n / nx * COTE).toFloat()) }.also { m.mapRect(it) } }
        for (n in d.carreaux.indices) {
            val x = (n % d.nx * COTE).toFloat(); val y = (n / d.nx * COTE).toFloat()
            val ici = places.filter { (_, r) -> r.left < x + COTE && r.right > x && r.top < y + COTE && r.bottom > y }.keys
            if (ici.isEmpty()) continue
            val b = neuf()
            Canvas(b).apply { translate(-x, -y); clipRect(0, 0, l2, h2); concat(m); for (i in ici) drawBitmap(carreaux[i]!!, (i % nx * COTE).toFloat(), (i / nx * COTE).toFloat(), p) }
            d.poser(n, b)
        }
        return d
    }

    fun toutEffacer(): Map<Int, Bitmap?> = remettre(carreaux.indices.filter { carreaux[it] != null }.associateWith { null })

    /** Remet ces carreaux ; rend ceux qui étaient là. */
    fun remettre(m: Map<Int, Bitmap?>): Map<Int, Bitmap?> = m.keys.associateWith { carreaux[it] }.also { for ((n, b) in m) { carreaux[n] = b; marques[n] = ++compteur } }

    companion object {
        const val COTE = 256
        @Volatile private var compteur = System.currentTimeMillis() * 1000 // jamais deux fois la même marque, même un autre jour
    }
}

/** Un crayon de la liste ; numero : ceux que l'utilisateur a gardés (« Mon crayon 1 »). */
class Modele(val cle: String, val brosse: Brosse, val pointe: Pointe, val numero: Int = 0, val origine: String = cle)

/** Les réglages du dessin ; chaque crayon garde les siens, même après avoir fermé l'application. */
class ReglagesDessin(c: Context) {
    private val p = c.getSharedPreferences("dessin", Context.MODE_PRIVATE)

    val perso = mutableStateListOf<Modele>()
    private val regles = mutableStateMapOf<String, Pointe>() // crayons d'origine changés par l'utilisateur
    private val origines = VARIANTES.map { Modele(it.cle, it.famille, it.p) }
    private val parCle = origines.associateBy { it.cle }
    private val derniers = mutableStateMapOf<Brosse, String>() // le dernier modèle pris dans chaque famille
    private var choisi by mutableStateOf(origines[0])
    init {
        try {
            val a = JSONArray(p.getString("perso", "[]"))
            for (i in 0 until a.length()) a.getJSONObject(i).let { j -> val o = parCle[j.optString("modele")] ?: parCle.getValue(j.getString("base")); perso.add(Modele(j.getString("cle"), o.brosse, lirePointe(j, o.pointe), j.getInt("numero"), o.cle)) }
            val r = JSONObject(p.getString("regles", "{}")!!)
            for (n in r.keys()) parCle[n]?.let { regles[n] = lirePointe(r.getJSONObject(n), it.pointe) }
            for (b in Brosse.entries) p.getString("famille_${b.name}", null)?.let { derniers[b] = it }
        } catch (e: Exception) { android.util.Log.e("Pixane", "crayons", e) }
        modeles().find { it.cle == p.getString("crayon", null) }?.let { choisi = it }
    }

    fun modeles() = origines + perso
    fun modelesDe(b: Brosse) = modeles().filter { it.brosse == b }
    /** Le modèle montré pour cette famille : le dernier pris. */
    fun dernier(b: Brosse) = if (choisi.brosse == b) choisi else perso.find { it.cle == derniers[b] } ?: parCle[derniers[b]]?.takeIf { it.brosse == b } ?: parCle.getValue(b.name)
    val cle get() = choisi.cle
    val pointe get() = regles[cle] ?: choisi.pointe
    fun pointeDe(m: Modele) = regles[m.cle] ?: m.pointe
    val regle get() = cle in regles
    fun choisir(m: Modele) { choisi = m; derniers[m.brosse] = m.cle; gomme = false; pipette = false }
    var brosse: Brosse
        get() = choisi.brosse
        set(v) = choisir(parCle.getValue(v.name))

    fun regler(v: Pointe) {
        val i = perso.indexOfFirst { it.cle == cle }
        if (i < 0) regles[cle] = v else { perso[i] = Modele(cle, choisi.brosse, v, perso[i].numero, perso[i].origine); choisi = perso[i] }
    }
    fun remettre() { regles.remove(cle); garder() }
    fun garderPerso() {
        val t = taille(false); val o = opacite(false)
        val m = Modele("P${System.currentTimeMillis()}", brosse, pointe, (perso.maxOfOrNull { it.numero } ?: 0) + 1, choisi.origine)
        regles.remove(cle) // l'original redevient comme avant
        perso.add(m)
        choisir(m)
        tailles[m.cle] = t; opacites[m.cle] = o
        garder()
    }
    fun supprimerPerso() { val o = parCle.getValue(choisi.origine); perso.removeAll { it.cle == cle }; choisir(o); garder() }

    private fun lirePointe(j: JSONObject, b: Pointe): Pointe {
        fun n(k: String) = j.getDouble(k).toFloat().coerceIn(0f, 1f)
        return b.copy(mini = n("mini"), force = n("force"), dur = n("dur"), grain = n("grain"), debit = n("debit"))
    }
    private fun ecrire(v: Pointe) = JSONObject().put("mini", v.mini.toDouble()).put("force", v.force.toDouble()).put("dur", v.dur.toDouble()).put("grain", v.grain.toDouble()).put("debit", v.debit.toDouble())

    var gomme by mutableStateOf(false)
    var estompe by mutableStateOf(false) // l'outil en main est l'estompe
    var pipette by mutableStateOf(false) // le prochain toucher prend la couleur de l'image
    var couleur by mutableIntStateOf(p.getInt("couleur", 0x1F2328)) // 0xRRGGBB
    var stable by mutableFloatStateOf(p.getFloat("stable", 0.3f))
    var redresser by mutableStateOf(p.getBoolean("redresser", true)) // stylet tenu immobile à la fin : trait remis au propre
    var sensible by mutableFloatStateOf(p.getFloat("sensible", 0.5f)) // plus haut : appuyer moins fort suffit
    var tolerance by mutableIntStateOf(p.getInt("tolerance", 48))
    var forme by mutableStateOf(Forme.LIGNE)
    var regulier by mutableStateOf(false)
    var pleine by mutableStateOf(false)
    var symetrie by mutableStateOf(Symetrie.AUCUNE)
    val recentes = mutableStateListOf<Int>().apply { p.getString("recentes", "")!!.split(',').mapNotNullTo(this) { it.toIntOrNull() } }
    private val tailles = mutableStateMapOf<String, Float>()
    private val opacites = mutableStateMapOf<String, Float>()

    private fun nom(efface: Boolean) = if (efface) "GOMME" else if (estompe) "ESTOMPE" else cle
    private fun normale(efface: Boolean) = if (efface) 40f else if (estompe) 60f else pointe.taille

    /** Taille pour une page de 2560 points de large ; suit la grandeur de la photo. */
    fun taille(efface: Boolean = gomme) = nom(efface).let { n -> tailles[n] ?: p.getFloat("taille_$n", normale(efface)) }
    fun opacite(efface: Boolean = gomme) = nom(efface).let { n -> opacites[n] ?: p.getFloat("opacite_$n", if (n == "ESTOMPE") 0.8f else 1f) }
    fun mettreTaille(v: Float) { tailles[nom(gomme)] = v }
    fun mettreOpacite(v: Float) { opacites[nom(gomme)] = v }
    fun points(d: Image, efface: Boolean) = taille(efface) * max(d.l, d.h) / 2560f

    /** La pression ressentie par cette main. */
    fun pression(v: Float) = v.coerceIn(0f, 1f).pow(2f.pow((0.5f - sensible) * 2.4f))

    fun couleurUtilisee() { if (couleur !in recentes) { recentes.add(0, couleur); while (recentes.size > 6) recentes.removeAt(recentes.size - 1) } }

    fun mettreRedresser(v: Boolean) { redresser = v; garder() }

    private fun garder() = p.edit().apply {
        putString("crayon", cle); putInt("couleur", couleur); putFloat("stable", stable); putBoolean("redresser", redresser); putFloat("sensible", sensible); putInt("tolerance", tolerance)
        putString("recentes", recentes.joinToString(","))
        putString("perso", JSONArray(perso.map { ecrire(it.pointe).put("cle", it.cle).put("base", it.brosse.name).put("modele", it.origine).put("numero", it.numero) }).toString())
        putString("regles", JSONObject().also { j -> for ((n, v) in regles) j.put(n, ecrire(v)) }.toString())
        for ((b, n) in derniers) putString("famille_${b.name}", n)
        for ((n, v) in tailles) putFloat("taille_$n", v)
        for ((n, v) in opacites) putFloat("opacite_$n", v)
    }.apply()

    /** Un nouveau trait : c'est le moment de garder les réglages et la couleur. droit : une forme, sans lissage. */
    fun trait(d: Image, efface: Boolean, graine: Int, verrou: Boolean, droit: Boolean = false): Trait {
        if (!efface && !estompe) couleurUtilisee()
        garder()
        val copies = symetrie.copies(d.l, d.h)
        val t = max(0.05f, points(d, efface))
        if (estompe && !efface) return Estompe(d, t, opacite(false), copies)
        // la gomme a toujours un bord net, quel que soit le crayon
        return Crayon(d, if (efface) Brosse.FEUTRE.p else pointe, t, couleur, opacite(efface), efface, if (droit) 0f else stable, graine, verrou, copies)
    }
}
