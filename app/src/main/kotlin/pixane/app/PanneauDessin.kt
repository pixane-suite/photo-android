package pixane.app

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap as ImageEcran
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pixane.coeur.Brosse
import pixane.coeur.Crayon
import pixane.coeur.ImageTableau
import pixane.coeur.Pointe
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private fun nomDe(b: Brosse) = when (b) {
    Brosse.CRAYON -> R.string.b_crayon
    Brosse.STYLO -> R.string.b_stylo
    Brosse.PLUME -> R.string.b_plume
    Brosse.CALLIGRAPHIE -> R.string.b_calligraphie
    Brosse.FEUTRE -> R.string.b_feutre
    Brosse.SURLIGNEUR -> R.string.b_surligneur
    Brosse.FUSAIN -> R.string.b_fusain
    Brosse.PASTEL -> R.string.b_pastel
    Brosse.GOUACHE -> R.string.b_gouache
    Brosse.AQUARELLE -> R.string.b_aquarelle
    Brosse.AEROGRAPHE -> R.string.b_aerographe
    Brosse.CRAIE -> R.string.b_craie
    Brosse.HUILE -> R.string.b_huile
    Brosse.BOMBE -> R.string.b_bombe
}

private const val OPAQUE = 0xFF shl 24
private val PALETTE = listOf(
    0x1F2328, 0x6B7280, 0xC9CED6, 0xFFFFFF, 0x6B3F22, 0xE0AC7E,
    0xC62828, 0xFF7010, 0xFFC928, 0x2E7D32, 0x00897B, 0x1F3A8A,
    0x4A9FE8, 0x6D4BC3, 0xD9428C, 0x8E1F3B, 0x9CCC65, 0xFFCDD2,
)

/** Un vrai trait de ce crayon, avec le même calcul que sur la page. */
private fun apercu(b: Pointe, n: Int, l: Int, h: Int, couleur: Int): ImageEcran {
    val i = ImageTableau(l, h)
    val t = Crayon(i, b, min(b.taille * h / 60f, h * 0.5f).coerceAtLeast(3f), couleur, 1f, false, 0f, n + 1)
    for (k in 0..40) { val u = k / 40f; t.point(l * (0.12f + 0.76f * u), h / 2f + h * 0.2f * sin(u * 2 * PI).toFloat(), 0.15f + 0.85f * u, 0f, 0f) }
    t.finir()
    return Bitmap.createBitmap(i.px, l, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
fun PanneauDessin(e: Etat) {
    val d = e.crayons
    val k = LocalCouleurs.current
    var calques by rememberSaveable { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pastille(stringResource(R.string.crayons), !calques) { calques = false }
        Pastille("${stringResource(R.string.calques)} (${e.calques.size})", calques) { calques = true }
    }
    if (calques) { PanneauCalques(e); return }
    if (e.outil == Outil.SELECTION) { OptionsOutil(e); return }
    OptionsOutil(e)
    if (e.outil != Outil.REMPLIR && e.outil != Outil.ESTOMPE) ListeCrayons(e)
    TailleOpacite(d, e.outil != Outil.REMPLIR)
    if (!d.gomme && e.outil != Outil.ESTOMPE) { Titre(stringResource(R.string.couleur_titre)); ChoixCouleur(e) }
    if (e.outil != Outil.REMPLIR) ChoixSymetrie(d)
    if (e.outil == Outil.DESSIN && !d.gomme) {
        Stabilite(d)
        var fins by rememberSaveable { mutableStateOf(false) }
        Pastille(stringResource(R.string.p_titre), fins) { fins = !fins }
        if (fins) ReglagesPointe(d)
    }
    Text(stringResource(R.string.aide_dessin), fontSize = 13.sp, color = k.discret)
}

@Composable
fun TailleOpacite(d: ReglagesDessin, taille: Boolean = true) {
    if (taille) {
        val n = d.taille()
        Text("${stringResource(R.string.taille)} : ${if (n < 10) "%.1f".format(n) else n.roundToInt()}", fontSize = 14.sp)
        Curseur(sqrt(n), { d.mettreTaille(it * it) }, valueRange = 0.3163f..20f) // au carré : précis pour les petites tailles
    }
    Text("${stringResource(if (d.estompe) R.string.force else R.string.opacite)} : ${(d.opacite() * 100).roundToInt()} %", fontSize = 14.sp)
    Curseur(d.opacite(), { d.mettreOpacite(it) }, valueRange = 0.05f..1f)
}

@Composable
fun Stabilite(d: ReglagesDessin) {
    Text("${stringResource(R.string.stable)} : ${(d.stable * 100).roundToInt()} %", fontSize = 14.sp)
    Curseur(d.stable, { d.stable = it }, valueRange = 0f..1f)
    Pastille(stringResource(R.string.redresser_trait), d.redresser) { d.mettreRedresser(!d.redresser) }
    Text(stringResource(R.string.aide_redresser), fontSize = 13.sp, color = LocalCouleurs.current.discret)
}

/** Les familles de crayons, et sous celle qui est choisie, tous ses modèles avec un vrai trait. */
@Composable
fun ListeCrayons(e: Etat) {
    val d = e.crayons
    val k = LocalCouleurs.current
    val points = with(LocalDensity.current) { 80.dp.roundToPx() to 32.dp.roundToPx() }
    val vues = remember { mutableStateMapOf<String, ImageEcran>() }
    var ouvert by rememberSaveable { mutableStateOf(false) }
    val famille = d.brosse
    val modeles = d.modelesDe(famille)
    val vus = Brosse.entries.map { d.dernier(it) } + if (ouvert) modeles else emptyList()
    val pointes = vus.map { d.pointeDe(it) }
    val faites = remember { HashMap<String, Any>() } // ne refaire que l'aperçu qui change
    val encre = k.texte.toArgb() and 0xFFFFFF
    LaunchedEffect(encre, points, pointes) {
        vus.forEachIndexed { i, b ->
            val quoi = Triple(encre, points, pointes[i])
            if (faites[b.cle] != quoi) { vues[b.cle] = withContext(Dispatchers.Default) { apercu(pointes[i], i, points.first, points.second, encre) }; faites[b.cle] = quoi }
        }
    }
    @Composable
    fun RowScope.Case(m: Modele, nom: String, choisi: Boolean, f: () -> Unit) = Column(
        Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (choisi) k.accentDoux else k.pastille)
            .border(2.dp, if (choisi) k.trait else Color.Transparent, RoundedCornerShape(10.dp))
            .clickable { if (e.outil != Outil.FORME) e.outil = Outil.DESSIN; f() }.semantics { contentDescription = nom; selected = choisi }.padding(vertical = 6.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(32.dp)) { vues[m.cle]?.let { Image(it, null, Modifier.fillMaxSize()) } }
        Text(nom, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    for (rang in Brosse.entries.chunked(3)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            // toucher une autre famille ouvre ses modèles ; retoucher la même les range ou les ressort
            for (b in rang) Case(d.dernier(b), stringResource(nomDe(b)), b == famille && !d.gomme) { ouvert = b != famille || d.gomme || !ouvert; d.choisir(d.dernier(b)) }
            repeat(3 - rang.size) { Spacer(Modifier.weight(1f)) }
        }
        if (famille in rang && !d.gomme) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, k.trait, RoundedCornerShape(12.dp)).padding(6.dp), Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { ouvert = !ouvert }.heightIn(min = 44.dp).padding(horizontal = 8.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
            ) {
                Text("${stringResource(nomDe(famille))} : ${nomDe(d.dernier(famille))}", Modifier.weight(1f), fontSize = 14.sp)
                Text("${stringResource(R.string.modeles_voir)} (${modeles.size}) ${if (ouvert) "▴" else "▾"}", fontSize = 13.sp, color = k.trait)
            }
            if (ouvert) for (r in modeles.chunked(3)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                for (m in r) Case(m, nomDe(m), m.cle == d.cle) { d.choisir(m) }
                repeat(3 - r.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun nomDe(m: Modele) = if (m.numero > 0) stringResource(R.string.mon_crayon, m.numero) else stringResource(NOMS_MODELES[m.cle] ?: R.string.v_classique)

@Composable
private fun Rond(v: Int, choisi: Boolean, f: () -> Unit) {
    val k = LocalCouleurs.current
    val code = "#%06X".format(v)
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(Color(v or OPAQUE))
            .border(if (choisi) 4.dp else 1.dp, if (choisi) k.trait else k.discret, CircleShape)
            .clickable(onClick = f).semantics { contentDescription = code; selected = choisi },
    )
}

@Composable
fun ChoixCouleur(e: Etat) {
    val d = e.crayons
    val k = LocalCouleurs.current
    val nom = stringResource(R.string.pipette)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Color(d.couleur or OPAQUE)).border(1.dp, k.discret, RoundedCornerShape(10.dp)))
        Row(
            Modifier.clip(RoundedCornerShape(22.dp)).background(if (d.pipette) k.accentDoux else k.pastille)
                .border(2.dp, if (d.pipette) k.trait else Color.Transparent, RoundedCornerShape(22.dp))
                .clickable { e.pipette() }.semantics { selected = d.pipette }.heightIn(min = 44.dp).padding(horizontal = 14.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) { Icone(Traces.pipette); Text(nom, fontSize = 14.sp) }
    }
    if (d.pipette) Text(stringResource(R.string.aide_pipette), fontSize = 14.sp)
    for (ligne in PALETTE.chunked(6)) Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { for (v in ligne) Rond(v, v == d.couleur) { d.couleur = v } }
    // teinte gardée à part : un gris n'en a pas, et elle ne doit pas sauter au rouge
    var hsv by remember { mutableStateOf(FloatArray(3).also { android.graphics.Color.colorToHSV(d.couleur or OPAQUE, it) }) }
    LaunchedEffect(d.couleur) {
        if (android.graphics.Color.HSVToColor(hsv) and 0xFFFFFF != d.couleur) {
            val n = FloatArray(3).also { android.graphics.Color.colorToHSV(d.couleur or OPAQUE, it) }
            if (n[1] < 0.02f) n[0] = hsv[0]
            hsv = n
        }
    }
    fun mettre(t: Float, s: Float, v: Float) { hsv = floatArrayOf(t, s, v); d.couleur = android.graphics.Color.HSVToColor(hsv) and 0xFFFFFF }
    val vive = Color.hsv(hsv[0].coerceIn(0f, 360f), 1f, 1f)
    Canvas(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp)).glisser { x, y -> mettre(hsv[0], x, 1 - y) }) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, vive)))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val o = Offset(hsv[1] * size.width, (1 - hsv[2]) * size.height)
        drawCircle(Color.Black, 9.dp.toPx(), o, style = Stroke(4.dp.toPx()))
        drawCircle(Color.White, 9.dp.toPx(), o, style = Stroke(2.dp.toPx()))
    }
    Canvas(Modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(10.dp)).glisser { x, _ -> mettre(x * 359.9f, hsv[1], hsv[2]) }) {
        drawRect(Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) }))
        val o = Offset(hsv[0] / 360f * size.width, size.height / 2)
        drawCircle(Color.Black, 10.dp.toPx(), o, style = Stroke(4.dp.toPx()))
        drawCircle(Color.White, 10.dp.toPx(), o, style = Stroke(2.dp.toPx()))
    }
    if (d.recentes.isNotEmpty()) {
        Text(stringResource(R.string.recentes), fontSize = 13.sp, color = LocalCouleurs.current.discret)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (v in d.recentes) Rond(v, v == d.couleur) { d.couleur = v } }
    }
}

/** Toucher ou glisser : donne la place, de 0 à 1 ; le panneau ne défile pas pendant ce temps. */
@Composable
private fun Modifier.glisser(f: (Float, Float) -> Unit): Modifier {
    val dernier by rememberUpdatedState(f)
    return pointerInput(Unit) {
        awaitEachGesture {
            var p = awaitFirstDown()
            while (true) {
                p.consume()
                dernier((p.position.x / size.width).coerceIn(0f, 1f), (p.position.y / size.height).coerceIn(0f, 1f))
                val id = p.id
                p = awaitPointerEvent().changes.find { it.id == id } ?: break
                if (!p.pressed) break
            }
        }
    }
}
