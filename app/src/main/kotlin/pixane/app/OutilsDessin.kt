package pixane.app

import android.graphics.Bitmap
import android.graphics.Canvas as Toile2
import android.graphics.Matrix
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pixane.coeur.courbePar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin

enum class Forme(val nom: Int, val fermee: Boolean) {
    LIGNE(R.string.f_ligne, false), COURBE(R.string.f_courbe, false), FLECHE(R.string.f_fleche, false), RECTANGLE(R.string.f_rectangle, true), ELLIPSE(R.string.f_ellipse, true), TRIANGLE(R.string.f_triangle, true),
}

/** Les points de la forme, du toucher (x0, y0) au relâcher (x1, y1). regulier : carré, rond, ou ligne tous les 15 degrés. */
fun Forme.points(x0: Float, y0: Float, x1: Float, y1: Float, regulier: Boolean): List<Pair<Float, Float>> {
    var x = x1; var y = y1
    if (regulier) {
        if (fermee) { val c = max(abs(x - x0), abs(y - y0)); x = x0 + if (x < x0) -c else c; y = y0 + if (y < y0) -c else c }
        else {
            val pas = PI.toFloat() / 12
            val a = round(atan2(y - y0, x - x0) / pas) * pas; val l = hypot(x - x0, y - y0)
            x = x0 + l * cos(a); y = y0 + l * sin(a)
        }
    }
    return when (this) {
        Forme.LIGNE, Forme.COURBE -> listOf(x0 to y0, x to y) // la courbe commence droite, puis on la tire
        Forme.FLECHE -> {
            val a = atan2(y - y0, x - x0); val l = hypot(x - x0, y - y0) * 0.22f
            fun bord(d: Float) = (x - l * cos(a + d)) to (y - l * sin(a + d))
            listOf(x0 to y0, x to y, bord(0.5f), x to y, bord(-0.5f))
        }
        Forme.RECTANGLE -> listOf(x0 to y0, x to y0, x to y, x0 to y, x0 to y0)
        Forme.TRIANGLE -> listOf((x0 + x) / 2 to y0, x to y, x0 to y, (x0 + x) / 2 to y0)
        Forme.ELLIPSE -> (0..96).map { val t = it * 2 * PI.toFloat() / 96; (x0 + x) / 2 + (x - x0) / 2 * cos(t) to (y0 + y) / 2 + (y - y0) / 2 * sin(t) }
    }
}

/** Une courbe pas encore posée : départ, point au tiers, point aux deux tiers, arrivée (x, y), en points de la page. */
data class Courbe(val p: List<Float>) {
    constructor(a: Pair<Float, Float>, z: Pair<Float, Float>) : this((0..3).flatMap { listOf(a.first + (z.first - a.first) * it / 3, a.second + (z.second - a.second) * it / 3) })
    fun points() = courbePar(p, 160)
    /** n : le point tiré, 0 à 3 ; 4 : toute la courbe. */
    fun tirer(n: Int, x: Float, y: Float) = Courbe(p.mapIndexed { i, v -> if (n == 4 || i / 2 == n) v + (if (i % 2 == 0) x else y) else v })
}

enum class Symetrie(val nom: Int) {
    AUCUNE(R.string.s_aucune), GAUCHE_DROITE(R.string.s_gauche_droite), HAUT_BAS(R.string.s_haut_bas), QUATRE(R.string.s_quatre), ROSACE(R.string.s_rosace);

    /** Les copies du trait, autour du milieu de la page (voir Crayon). */
    fun copies(l: Int, h: Int): List<FloatArray> {
        val cx = l / 2f; val cy = h / 2f
        fun autour(a: Float, b: Float, c: Float, d: Float) = floatArrayOf(a, b, c, d, cx - a * cx - c * cy, cy - b * cx - d * cy)
        val moi = autour(1f, 0f, 0f, 1f); val gd = autour(-1f, 0f, 0f, 1f); val hb = autour(1f, 0f, 0f, -1f)
        return when (this) {
            AUCUNE -> listOf(moi)
            GAUCHE_DROITE -> listOf(moi, gd)
            HAUT_BAS -> listOf(moi, hb)
            QUATRE -> listOf(moi, gd, hb, autour(-1f, 0f, 0f, -1f))
            ROSACE -> (0 until 6).flatMap { val t = it * PI.toFloat() / 3; val c = cos(t); val s = sin(t); listOf(autour(c, s, -s, c), autour(-c, -s, -s, c)) }
        }
    }

    /** Directions des axes montrés à l'écran, en degrés. */
    val axes get() = when (this) { AUCUNE -> listOf(); GAUCHE_DROITE -> listOf(90f); HAUT_BAS -> listOf(0f); QUATRE -> listOf(0f, 90f); ROSACE -> (0 until 6).map { it * 30f } }
}

/** Un morceau de dessin ou une image, pas encore posé : (x, y) son centre, en points de la page. */
data class Flottant(val image: Bitmap, val x: Float, val y: Float, val echelle: Float = 1f, val angle: Float = 0f, val miroir: Boolean = false) {
    fun matrice() = Matrix().apply {
        setTranslate(-image.width / 2f, -image.height / 2f)
        postScale(if (miroir) -echelle else echelle, echelle)
        postRotate(angle)
        postTranslate(x, y)
    }
    fun dessiner(c: Toile2, p: Paint = Paint(Paint.FILTER_BITMAP_FLAG)) = c.drawBitmap(image, matrice(), p.apply { isAntiAlias = true })

    /** Un point par rapport au centre, en moitiés de l'image : (1, 1) = coin en bas à droite, l'image droite. */
    fun place(u: Float, v: Float): FloatArray {
        val a = angle * PI.toFloat() / 180; val px = u * image.width / 2 * echelle; val py = v * image.height / 2 * echelle
        return floatArrayOf(x + px * cos(a) - py * sin(a), y + px * sin(a) + py * cos(a))
    }
    fun dedans(px: Float, py: Float): Boolean {
        val a = angle * PI.toFloat() / 180; val dx = px - x; val dy = py - y
        return abs(dx * cos(a) + dy * sin(a)) <= image.width * echelle / 2 && abs(dy * cos(a) - dx * sin(a)) <= image.height * echelle / 2
    }
}

/** Les outils de la colonne, et dans « Outils » de la barre flottante. */
@Composable
fun BoutonsDessin(e: Etat, legende: Boolean) {
    val d = e.crayons
    val ici = e.outil == Outil.DESSIN
    Bouton(Traces.crayon, stringResource(R.string.dessiner), choisi = ici && !d.gomme && !d.pipette, legende = legende) { e.outil = Outil.DESSIN; d.gomme = false; d.pipette = false }
    Bouton(Traces.gomme, stringResource(R.string.gomme), choisi = ici && d.gomme, legende = legende) { e.outil = Outil.DESSIN; d.gomme = true; d.pipette = false }
    Bouton(Traces.estompe, stringResource(R.string.estompe), choisi = e.outil == Outil.ESTOMPE, legende = legende) { e.outil = Outil.ESTOMPE }
    Bouton(Traces.pot, stringResource(R.string.remplir), choisi = e.outil == Outil.REMPLIR, legende = legende) { e.outil = Outil.REMPLIR }
    Bouton(Traces.formes, stringResource(R.string.formes), choisi = e.outil == Outil.FORME, legende = legende) { e.outil = Outil.FORME }
    Bouton(Traces.lasso, stringResource(R.string.selection), choisi = e.outil == Outil.SELECTION, legende = legende) { e.outil = Outil.SELECTION }
    Bouton(Traces.pipette, stringResource(R.string.pipette), choisi = ici && d.pipette, legende = legende) { e.pipette() }
}

/** Ce qui ne concerne que l'outil en main. */
@Composable
fun OptionsOutil(e: Etat) {
    val d = e.crayons
    val k = LocalCouleurs.current
    when (e.outil) {
        Outil.REMPLIR -> {
            Text(stringResource(R.string.aide_remplir), fontSize = 14.sp)
            Text("${stringResource(R.string.tolerance)} : ${d.tolerance}", fontSize = 14.sp)
            Curseur(d.tolerance.toFloat(), { d.tolerance = it.roundToInt() }, valueRange = 0f..160f)
        }
        Outil.FORME -> {
            for (r in Forme.entries.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (f in r) Pastille(stringResource(f.nom), d.forme == f) { e.poserCourbe(); d.forme = f } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pastille(stringResource(R.string.regulier), d.regulier) { d.regulier = !d.regulier }
                Pastille(stringResource(R.string.pleine), d.pleine && d.forme.fermee, d.forme.fermee) { d.pleine = !d.pleine }
            }
            if (e.courbe != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pastille(stringResource(R.string.poser_ici), true) { e.poserCourbe() }
                Pastille(stringResource(R.string.supprimer), false) { e.courbe = null }
            }
            Text(stringResource(if (e.courbe != null) R.string.aide_courbe_tirer else if (d.forme == Forme.COURBE) R.string.aide_courbe else R.string.aide_forme), fontSize = 13.sp, color = k.discret)
        }
        Outil.ESTOMPE -> Text(stringResource(R.string.aide_estompe), fontSize = 14.sp)
        Outil.SELECTION -> {
            val inserer = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) e.insererImage(it) }
            val f = e.flottant
            Text(stringResource(if (f == null) R.string.aide_selection else R.string.aide_flottant), fontSize = 14.sp)
            if (f == null) {
                Pastille(stringResource(R.string.tout_calque), false, e.occupe == null && !e.dessin.vide()) { e.prendreTout() }
                Pastille(stringResource(R.string.inserer), false, e.occupe == null) { inserer.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            } else {
                Text("${(f.echelle * 100).roundToInt()} %, ${f.angle.roundToInt()}°", fontSize = 14.sp, color = k.discret)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pastille(stringResource(R.string.poser_ici), true) { e.poserFlottant() }
                    Pastille(stringResource(R.string.miroir), f.miroir) { e.flottant = f.copy(miroir = !f.miroir) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pastille(stringResource(R.string.copier), false) { e.copierFlottant() }
                    Pastille(stringResource(R.string.supprimer), false) { e.supprimerFlottant() }
                }
            }
        }
        else -> {}
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoixSymetrie(d: ReglagesDessin) {
    Text(stringResource(R.string.symetrie), fontSize = 14.sp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { for (s in Symetrie.entries) Pastille(stringResource(s.nom), d.symetrie == s) { d.symetrie = s } }
}

/** Réglages fins du crayon choisi, et ses propres crayons. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReglagesPointe(d: ReglagesDessin) {
    val p = d.pointe
    @Composable
    fun ligne(nom: Int, v: Float, f: (Float) -> Unit) { Text("${stringResource(nom)} : ${(v * 100).roundToInt()} %", fontSize = 14.sp); Curseur(v, f, 0f..1f) }
    ligne(R.string.p_taille, 1 - p.mini) { d.regler(p.copy(mini = 1 - it)) }
    ligne(R.string.p_force, p.force) { d.regler(p.copy(force = it)) }
    ligne(R.string.p_dur, p.dur) { d.regler(p.copy(dur = min(it, 1f))) }
    ligne(R.string.p_grain, p.grain) { d.regler(p.copy(grain = it)) }
    if (!p.unie) ligne(R.string.p_debit, p.debit) { d.regler(p.copy(debit = max(0.02f, it))) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Pastille(stringResource(R.string.p_garder), true) { d.garderPerso() }
        if (d.perso.any { it.cle == d.cle }) Pastille(stringResource(R.string.supprimer), false) { d.supprimerPerso() }
        else Pastille(stringResource(R.string.p_remettre), false, d.regle) { d.remettre() }
    }
    Text("${stringResource(R.string.p_stylet)} : ${(d.sensible * 100).roundToInt()} %", fontSize = 14.sp)
    Curseur(d.sensible, { d.sensible = it }, 0f..1f)
    Text(stringResource(R.string.aide_stylet_force), fontSize = 13.sp, color = LocalCouleurs.current.discret)
}
