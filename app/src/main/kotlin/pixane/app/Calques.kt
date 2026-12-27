package pixane.app

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas as Toile2
import android.graphics.Paint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.roundToInt

/** Comment un calque se mélange à ce qui est dessous. */
enum class Melange(val nom: Int, val mode: BlendMode?) {
    NORMAL(R.string.m_normal, null), MULTIPLIER(R.string.m_multiplier, BlendMode.MULTIPLY),
    ECLAIRCIR(R.string.m_eclaircir, BlendMode.SCREEN), INCRUSTER(R.string.m_incruster, BlendMode.OVERLAY),
}

/** Jamais modifié sur place (sauf les points de son dessin) : Annuler n'a qu'à remettre la liste d'avant. */
data class Calque(
    val numero: Int, val dessin: Dessin, val visible: Boolean = true, val opacite: Float = 1f,
    val melange: Melange = Melange.NORMAL, val verrou: Boolean = false, // verrou : ne peindre que sur ce qui est déjà peint
) {
    fun pinceau() = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (opacite * 255).roundToInt(); blendMode = melange.mode }
}

fun voilePhoto(o: Float) = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (o * 255).roundToInt() }

val PAPIERS = listOf(0xFFFFFF, 0xFBF6E9, 0xF1E3C6, 0xD9C3A0, 0xC9CED6, 0x2A2F38, 0x000000)

@Composable
fun PanneauCalques(e: Etat) {
    val k = LocalCouleurs.current
    val libre = e.occupe == null
    val liste = e.calques
    val i = e.actif
    val c = liste.getOrNull(i) ?: return
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(2.dp)) {
        Bouton(Traces.plus, stringResource(R.string.c_ajouter), libre && liste.size < e.calquesMax) { e.ajouterCalque() }
        Bouton(Traces.copie, stringResource(R.string.c_dupliquer), libre && liste.size < e.calquesMax) { e.dupliquerCalque() }
        Bouton(Traces.fusion, stringResource(R.string.c_fusionner), libre && i > 0) { e.fusionnerCalque() }
        Bouton(Traces.monter, stringResource(R.string.c_monter), libre && i < liste.size - 1) { e.bougerCalque(1) }
        Bouton(Traces.descendre, stringResource(R.string.c_descendre), libre && i > 0) { e.bougerCalque(-1) }
    }
    for (n in liste.indices.reversed()) {
        val x = liste[n]
        val choisi = n == i
        val nom = stringResource(R.string.calque_n, x.numero)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (choisi) k.accentDoux else k.pastille)
                .border(2.dp, if (choisi) k.trait else Color.Transparent, RoundedCornerShape(10.dp))
                .clickable { e.prendreCalque(n) }.semantics { selected = choisi }.padding(horizontal = 6.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            val v = e.version
            val vue = remember(v, x.dessin) { vueCalque(x.dessin) }
            Image(vue, null, Modifier.size(56.dp, 40.dp).clip(RoundedCornerShape(6.dp)).background(Color.White))
            Text(nom, Modifier.weight(1f), fontWeight = if (choisi) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            if (choisi) Bouton(Traces.poubelle, stringResource(R.string.c_supprimer), libre) { e.supprimerCalque() }
            Box(Modifier.alpha(if (x.visible) 1f else 0.55f)) {
                Bouton(if (x.visible) Traces.oeil else Traces.oeil_barre, "${stringResource(if (x.visible) R.string.c_masquer else R.string.c_montrer)} : $nom", libre) { e.changerCalque(n) { it.copy(visible = !it.visible) } }
            }
        }
    }
    val papier = e.papier
    if (papier == null) {
        val nom = stringResource(R.string.c_photo)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(k.pastille).padding(horizontal = 6.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            val v = e.version // lu : la marque n'est pas suivie par l'écran
            val marque = v.let { e.marquePhoto }
            val vue = remember(marque) { vuePhoto(e.photo!!) }
            Image(vue, null, Modifier.size(56.dp, 40.dp).clip(RoundedCornerShape(6.dp)).background(Color.White))
            Text(nom, Modifier.weight(1f), maxLines = 1)
            Bouton(Traces.poubelle, stringResource(R.string.photo_supprimer), libre) { e.supprimerPhoto() }
            Box(Modifier.alpha(if (e.photoVue) 1f else 0.55f)) {
                Bouton(if (e.photoVue) Traces.oeil else Traces.oeil_barre, "${stringResource(if (e.photoVue) R.string.c_masquer else R.string.c_montrer)} : $nom", libre) { e.changerPhotoVue() }
            }
        }
        val o = e.photoOpaciteVue ?: e.photoOpacite
        DisposableEffect(e) { onDispose { e.photoOpaciteVue = null } }
        Text("${stringResource(R.string.photo_opacite)} : ${(o * 100).roundToInt()} %", fontSize = 14.sp)
        Slider(o, { if (libre) e.photoOpaciteVue = it }, valueRange = 0.05f..1f, onValueChangeFinished = { e.garderPhotoOpacite() },
            colors = SliderDefaults.colors(thumbColor = k.accent, activeTrackColor = k.accent))
        Pastille(stringResource(R.string.photo_en_calque), false, libre && liste.size < e.calquesMax) { e.photoEnCalque() }
        Pastille(stringResource(R.string.fond_photo), false, libre && liste.size < e.calquesMax) { e.commencerFond(null) }
    }
    else {
        Text(stringResource(R.string.papier), fontSize = 14.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(5.dp)) {
            for (p in PAPIERS) {
                val code = "#%06X".format(p)
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color(p or (0xFF shl 24))).border(if (p == papier) 4.dp else 1.dp, if (p == papier) k.trait else k.discret, CircleShape)
                        .clickable(libre) { e.changerPapier(p) }.semantics { contentDescription = code; selected = p == papier },
                )
            }
        }
    }
    Pastille(stringResource(R.string.fond_calque), false, libre && !c.dessin.vide() && c.visible) { e.commencerFond(c.numero) }
    val opacite = e.opaciteVue ?: c.opacite // pendant qu'on glisse : le dessin suit tout de suite ; une seule étape pour Annuler, au lâcher
    DisposableEffect(e.calques, i) { onDispose { e.opaciteVue = null } }
    Text("${stringResource(R.string.c_opacite)} ${c.numero} : ${(opacite * 100).roundToInt()} %", fontSize = 14.sp)
    Slider(opacite, { if (libre) e.opaciteVue = it }, valueRange = 0.05f..1f, onValueChangeFinished = { e.garderOpacite() },
        colors = SliderDefaults.colors(thumbColor = k.accent, activeTrackColor = k.accent))
    Text(stringResource(R.string.melange), fontSize = 14.sp)
    for (deux in Melange.entries.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (m in deux) Pastille(stringResource(m.nom), c.melange == m) { e.changerCalque(i) { it.copy(melange = m) } }
    }
    Pastille(stringResource(R.string.verrou), c.verrou) { e.changerCalque(i) { it.copy(verrou = !it.verrou) } }
    Pastille(stringResource(R.string.tout_effacer), false, libre && e.aDessin) { e.effacerDessin() }
    Text(stringResource(R.string.aide_calques), fontSize = 13.sp, color = k.discret)
}

private fun vuePhoto(b: Bitmap) = Bitmap.createBitmap(112, 80, Bitmap.Config.ARGB_8888).also {
    val r = minOf(112f / b.width, 80f / b.height)
    val c = Toile2(it)
    c.translate((112 - b.width * r) / 2, (80 - b.height * r) / 2)
    c.scale(r, r)
    c.drawBitmap(b, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
}.asImageBitmap()

private fun vueCalque(d: Dessin) = Bitmap.createBitmap(112, 80, Bitmap.Config.ARGB_8888).also {
    val r = minOf(112f / d.l, 80f / d.h)
    val c = Toile2(it)
    c.translate((112 - d.l * r) / 2, (80 - d.h * r) / 2)
    c.scale(r, r)
    d.dessiner(c, Paint(Paint.FILTER_BITMAP_FLAG))
}.asImageBitmap()

/** Nombre de calques permis : selon la mémoire de la tablette et la grandeur de l'image. */
fun calquesPermis(memoire: Long, l: Int, h: Int) = (memoire / 12 / (max(1, l * h) * 4L)).toInt().coerceIn(3, 40)
