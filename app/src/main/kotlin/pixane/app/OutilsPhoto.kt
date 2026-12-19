package pixane.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap as ImageEcran
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pixane.coeur.Reglage
import pixane.coeur.Retouche
import pixane.coeur.regler
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Le cadre à garder, en points de la page ; angle : pour redresser, l'image est un peu agrandie et couvre toujours la page. */
data class Recadrage(val x: Float, val y: Float, val l: Float, val h: Float, val angle: Float = 0f) {
    fun entier(pl: Int, ph: Int) = x <= 0.5f && y <= 0.5f && l >= pl - 0.5f && h >= ph - 0.5f && angle == 0f

    fun redresse(pl: Int, ph: Int) = Matrix().apply {
        val a = abs(angle) * PI.toFloat() / 180; val g = max(pl, ph) / min(pl, ph).toFloat()
        val e = cos(a) + sin(a) * g
        setRotate(angle, pl / 2f, ph / 2f)
        preScale(e, e, pl / 2f, ph / 2f)
    }

    fun deplacer(dx: Float, dy: Float, pl: Int, ph: Int) = copy(x = (x + dx).coerceIn(0f, max(0f, pl - l)), y = (y + dy).coerceIn(0f, max(0f, ph - h)))

    /** Tire un bord ou un coin (1 gauche, 2 droite, 4 haut, 8 bas, additionnés) jusqu'à (px, py) ; forme : largeur / hauteur imposée. */
    fun tirer(bords: Int, px: Float, py: Float, forme: Float?, pl: Int, ph: Int): Recadrage {
        val petit = max(16f, min(pl, ph) / 50f)
        var x0 = x; var x1 = x + l; var y0 = y; var y1 = y + h
        if (bords and 1 != 0) x0 = px.coerceIn(0f, x1 - petit)
        if (bords and 2 != 0) x1 = px.coerceIn(x0 + petit, pl.toFloat())
        if (bords and 4 != 0) y0 = py.coerceIn(0f, y1 - petit)
        if (bords and 8 != 0) y1 = py.coerceIn(y0 + petit, ph.toFloat())
        if (forme == null) return copy(x = x0, y = y0, l = x1 - x0, h = y1 - y0)
        val cx = (x0 + x1) / 2; val cy = (y0 + y1) / 2
        val dispoL = if (bords and 1 != 0) x1 else if (bords and 2 != 0) pl - x0 else 2 * min(cx, pl - cx)
        val dispoH = if (bords and 4 != 0) y1 else if (bords and 8 != 0) ph - y0 else 2 * min(cy, ph - cy)
        val voulu = if (bords and 3 != 0) x1 - x0 else (y1 - y0) * forme
        val nl = min(max(voulu, petit), min(dispoL, dispoH * forme)); val nh = nl / forme
        return copy(
            x = if (bords and 1 != 0) x1 - nl else if (bords and 2 != 0) x0 else cx - nl / 2,
            y = if (bords and 4 != 0) y1 - nh else if (bords and 8 != 0) y0 else cy - nh / 2, l = nl, h = nh,
        )
    }

    /** Le plus grand cadre de cette forme, au milieu. */
    fun forme(f: Float, pl: Int, ph: Int): Recadrage { val nl = min(pl.toFloat(), ph * f); val nh = nl / f; return copy(x = (pl - nl) / 2, y = (ph - nh) / 2, l = nl, h = nh) }
}

/** Une copie de l'image, transformée. */
fun Bitmap.transformee(m: Matrix, l: Int, h: Int): Bitmap =
    Bitmap.createBitmap(l, h, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(this, m, Paint(Paint.FILTER_BITMAP_FLAG)); it.setHasAlpha(hasAlpha()) }

fun Bitmap.reduite(cote: Int): Bitmap {
    val r = min(1f, cote / max(width, height).toFloat())
    return Bitmap.createScaledBitmap(this, max(1, (width * r).roundToInt()), max(1, (height * r).roundToInt()), true).let { if (it === this || it.config != Bitmap.Config.ARGB_8888) copy(Bitmap.Config.ARGB_8888, true) else it }
}

val FILTRES = listOf(
    R.string.fi_aucun to Reglage(),
    R.string.fi_eclat to Reglage(contraste = 0.3f, saturation = 0.3f, nettete = 0.3f, ombres = 0.15f),
    R.string.fi_doux to Reglage(lumiere = 0.15f, contraste = -0.3f, saturation = -0.1f, fane = 0.25f, nettete = -0.4f),
    R.string.fi_chaud to Reglage(chaleur = 0.6f, saturation = 0.12f, contraste = 0.1f),
    R.string.fi_froid to Reglage(chaleur = -0.6f, saturation = -0.05f, contraste = 0.15f),
    R.string.fi_film to Reglage(contraste = 0.4f, fane = 0.5f, saturation = -0.2f, teinte = -0.25f, chaleur = 0.15f),
    R.string.fi_ancien to Reglage(fane = 0.8f, chaleur = 0.45f, saturation = -0.4f, vignette = 0.5f),
    R.string.fi_sepia to Reglage(saturation = -1f, ton = 1f, contraste = 0.15f),
    R.string.fi_nb to Reglage(saturation = -1f, contraste = 0.2f),
    R.string.fi_nb_fort to Reglage(saturation = -1f, contraste = 1f, vignette = 0.35f, nettete = 0.3f),
)

private val FORMES = listOf(1 to 1, 4 to 3, 3 to 2, 16 to 9, 3 to 4, 2 to 3, 9 to 16)
val RETOUCHES = listOf(
    Triple(Retouche.TAMPON, R.string.r_tampon, R.string.r_tampon_aide), Triple(Retouche.FLOU, R.string.r_flou, R.string.r_flou_aide), Triple(Retouche.NETTETE, R.string.r_net, R.string.r_net_aide),
    Triple(Retouche.ECLAIRCIR, R.string.r_clair, R.string.r_clair_aide), Triple(Retouche.ASSOMBRIR, R.string.r_sombre, R.string.r_sombre_aide),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Rang(f: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { f() }

@Composable
fun PanneauPhoto(e: Etat) {
    val k = LocalCouleurs.current
    val libre = e.occupe == null
    if (e.photo == null) { Text(stringResource(R.string.aide_photo), fontSize = 14.sp, color = k.discret); return }
    if (e.papier != null && e.outil != Outil.RECADRER) { Text(stringResource(R.string.pas_photo), fontSize = 14.sp); return }
    when (e.outil) {
        Outil.RECADRER -> {
            val b = e.photo!!
            val r = e.recadre ?: return
            Text(stringResource(R.string.aide_recadrer), fontSize = 14.sp)
            Rang {
                Pastille(stringResource(R.string.f_libre), e.formeCadre == null) { e.formeCadre = null }
                for ((x, y) in FORMES) { val f = x / y.toFloat(); Pastille("$x:$y", e.formeCadre == f) { e.formeCadre = f; e.recadre = r.forme(f, b.width, b.height) } }
            }
            Text("${stringResource(R.string.redresser)} : %.1f°".format(r.angle), fontSize = 14.sp)
            Curseur(r.angle, { e.recadre = r.copy(angle = if (abs(it) < 0.3f) 0f else it) }, -20f..20f)
            Pastille("${stringResource(R.string.recadrer)} (${r.l.roundToInt()} × ${r.h.roundToInt()})", true, libre && !r.entier(b.width, b.height)) { e.recadrer() }
            Titre(stringResource(R.string.toute_image))
            Row {
                Bouton(Traces.tourner_g, stringResource(R.string.tourner_g), libre) { e.tourner(-90f) }
                Bouton(Traces.tourner_d, stringResource(R.string.tourner_d), libre) { e.tourner(90f) }
                Bouton(Traces.miroir_h, stringResource(R.string.miroir_h), libre) { e.miroir(true) }
                Bouton(Traces.miroir_v, stringResource(R.string.miroir_v), libre) { e.miroir(false) }
            }
        }
        Outil.LUMIERE -> {
            val r = e.reglage
            Rang { Pastille(stringResource(R.string.auto), false, libre) { e.regler(e.automatique()) }; Valider(e, libre) }
            @Composable
            fun ligne(nom: Int, v: Float, f: (Float) -> Reglage) {
                Text("${stringResource(nom)} : ${(v * 100).roundToInt()}", fontSize = 14.sp)
                Curseur(v, { if (libre) e.regler(f(if (abs(it) < 0.03f) 0f else it)) }, -1f..1f)
            }
            ligne(R.string.l_lumiere, r.lumiere) { r.copy(lumiere = it) }
            ligne(R.string.l_contraste, r.contraste) { r.copy(contraste = it) }
            ligne(R.string.l_hautes, r.hautes) { r.copy(hautes = it) }
            ligne(R.string.l_ombres, r.ombres) { r.copy(ombres = it) }
            ligne(R.string.l_chaleur, r.chaleur) { r.copy(chaleur = it) }
            ligne(R.string.l_teinte, r.teinte) { r.copy(teinte = it) }
            ligne(R.string.l_saturation, r.saturation) { r.copy(saturation = it) }
            ligne(R.string.l_nettete, r.nettete) { r.copy(nettete = it) }
            ligne(R.string.l_vignette, r.vignette) { r.copy(vignette = it) }
        }
        Outil.FILTRE -> {
            if (e.filtre > 0) { // au-dessus de la liste : toujours visible
                Text("${stringResource(R.string.force)} : ${(e.forceFiltre * 100).roundToInt()} %", fontSize = 14.sp)
                Curseur(e.forceFiltre, { if (libre) { e.forceFiltre = it; e.regler(FILTRES[e.filtre].second * it) } }, 0.05f..1f)
                Rang { Valider(e, libre) }
            }
            Vignettes(e, libre)
        }
        Outil.RETOUCHE -> {
            Rang { for ((r, n, _) in RETOUCHES) Pastille(stringResource(n), e.retouche == r) { e.retouche = r } }
            Text(stringResource(RETOUCHES.first { it.first == e.retouche }.third), fontSize = 14.sp)
            if (e.retouche == Retouche.TAMPON) Pastille(stringResource(R.string.source), e.chercheSource) { e.chercheSource = true }
            Text("${stringResource(R.string.taille)} : ${e.tailleRetouche.roundToInt()}", fontSize = 14.sp)
            Curseur(e.tailleRetouche, { e.tailleRetouche = it }, 8f..500f)
            Text("${stringResource(R.string.force)} : ${(e.forceRetouche * 100).roundToInt()} %", fontSize = 14.sp)
            Curseur(e.forceRetouche, { e.forceRetouche = it }, 0.05f..1f)
        }
        else -> {}
    }
}

@Composable
private fun Valider(e: Etat, libre: Boolean) {
    Pastille(stringResource(R.string.appliquer), true, libre && !e.reglage.neutre) { e.valider() }
    Pastille(stringResource(R.string.remettre), false, libre && !e.reglage.neutre) { e.regler(Reglage()) }
}

/** Chaque filtre, sur cette photo. */
@Composable
private fun Vignettes(e: Etat, libre: Boolean) {
    val k = LocalCouleurs.current
    val photo = e.photo
    val vues = remember(photo) { mutableStateListOf<ImageEcran>() }
    LaunchedEffect(photo) {
        if (photo == null) return@LaunchedEffect
        withContext(Dispatchers.Default) {
            val p = ImageBitmap(photo.reduite(220))
            for ((_, r) in FILTRES) { val b = Bitmap.createBitmap(p.l, p.h, Bitmap.Config.ARGB_8888); regler(p, ImageBitmap(b), r); withContext(Dispatchers.Main) { vues.add(b.asImageBitmap()) } }
        }
    }
    for (rang in FILTRES.indices.chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        for (i in rang) {
            val choisi = e.filtre == i; val nom = stringResource(FILTRES[i].first)
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (choisi) k.accentDoux else k.pastille).border(2.dp, if (choisi) k.trait else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable(enabled = libre) { e.filtre = i; e.regler(FILTRES[i].second * e.forceFiltre) }.semantics { contentDescription = nom; selected = choisi }.padding(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(70.dp).clip(RoundedCornerShape(6.dp))) { vues.getOrNull(i)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
                Text(nom, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}
