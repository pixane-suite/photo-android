package pixane.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Ce qui s'ouvre à côté de la barre ; se referme dès que l'on recommence à dessiner. */
enum class Volet { CRAYONS, TAILLE, COULEUR, CALQUES, OUTILS }

@OptIn(ExperimentalLayoutApi::class)
/** En plein écran : le nécessaire seulement, déplaçable, du côté de la main qui ne dessine pas. */
@Composable
fun BoxScope.BarreFlottante(e: Etat) = BoxWithConstraints(Modifier.matchParentSize()) {
    val k = LocalCouleurs.current
    val reglages = Reglages(LocalContext.current)
    val d = e.crayons
    val large = constraints.maxWidth; val haut = constraints.maxHeight
    val marge = with(LocalDensity.current) { 10.dp.roundToPx() }
    var barre by remember { mutableStateOf(IntSize.Zero) }
    var part by remember { mutableStateOf(reglages.barre) } // place dans l'écran, de 0 à 1 : suit la rotation
    val libreX = (large - barre.width - 2 * marge).coerceAtLeast(1); val libreY = (haut - barre.height - 2 * marge).coerceAtLeast(1)
    val x = marge + (part.first * libreX).roundToInt(); val y = marge + (part.second * libreY).roundToInt()
    val tailles by rememberUpdatedState(libreX to libreY)
    val dessine = e.onglet == Onglet.DESSIN && e.photo != null

    Column(
        Modifier.offset { IntOffset(x, y) }.onSizeChanged { barre = it }.heightIn(max = maxHeight - 20.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp)).background(k.panneau).border(1.dp, k.bordure, RoundedCornerShape(16.dp)).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val nom = stringResource(R.string.deplacer_barre)
        Box(
            Modifier.size(52.dp, 30.dp).semantics { contentDescription = nom }.pointerInput(Unit) {
                detectDragGestures(onDragEnd = { reglages.barre = part }, onDragCancel = { reglages.barre = part }) { c, v ->
                    c.consume()
                    part = Pair((part.first + v.x / tailles.first).coerceIn(0f, 1f), (part.second + v.y / tailles.second).coerceIn(0f, 1f))
                }
            },
            Alignment.Center,
        ) { Box(Modifier.size(28.dp, 5.dp).clip(CircleShape).background(k.discret)) }
        Column(Modifier.weight(1f, false).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            fun ouvrir(v: Volet) { e.volet = if (e.volet == v) null else v }
            if (dessine) {
                val ici = e.outil == Outil.DESSIN
                Bouton(Traces.crayon, stringResource(R.string.crayons), choisi = ici && !d.gomme && !d.pipette) {
                    if (ici && !d.gomme && !d.pipette) ouvrir(Volet.CRAYONS) else { e.outil = Outil.DESSIN; d.gomme = false; d.pipette = false }
                }
                Bouton(Traces.gomme, stringResource(R.string.gomme), choisi = ici && d.gomme) { val g = !(ici && d.gomme); e.outil = Outil.DESSIN; d.gomme = g; d.pipette = false }
                val autre = when { e.outil == Outil.ESTOMPE -> Traces.estompe; e.outil == Outil.REMPLIR -> Traces.pot; e.outil == Outil.FORME -> Traces.formes; e.outil == Outil.SELECTION -> Traces.lasso; ici && d.pipette -> Traces.pipette; else -> null }
                Bouton(autre ?: Traces.boite, stringResource(R.string.outils), choisi = autre != null || e.volet == Volet.OUTILS) { ouvrir(Volet.OUTILS) }
                val couleur = stringResource(R.string.couleur)
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(if (e.volet == Volet.COULEUR) k.accentDoux else Color.Transparent)
                        .clickable { ouvrir(Volet.COULEUR) }.semantics { contentDescription = couleur },
                    Alignment.Center,
                ) { Box(Modifier.size(30.dp).clip(CircleShape).background(Color(d.couleur or (0xFF shl 24))).border(1.dp, k.discret, CircleShape)) }
                Bouton(Traces.reglage, stringResource(R.string.taille_opacite), choisi = e.volet == Volet.TAILLE) { ouvrir(Volet.TAILLE) }
                Bouton(Traces.calques, stringResource(R.string.calques), choisi = e.volet == Volet.CALQUES) { ouvrir(Volet.CALQUES) }
            }
            Bouton(Traces.annuler, stringResource(R.string.annuler), e.peutRevenir) { e.annuler() }
            Bouton(Traces.retablir, stringResource(R.string.retablir), e.occupe == null && e.peutRetablir) { e.retablir() }
            Bouton(Traces.ajuster, stringResource(R.string.ajuster), e.photo != null) { e.ajuster++ }
            Bouton(Traces.reduire, stringResource(R.string.plein_sortir)) { e.plein = false }
        }
    }

    val v = e.volet
    if (v != null && dessine) {
        val l = with(LocalDensity.current) { 300.dp.roundToPx() }
        val aDroite = x + barre.width + marge + l <= large
        Column(
            Modifier.offset { IntOffset(if (aDroite) x + barre.width + marge else (x - l - marge).coerceAtLeast(0), marge) }.width(300.dp).heightIn(max = maxHeight - 20.dp)
                .shadow(6.dp, RoundedCornerShape(16.dp)).background(k.panneau).border(1.dp, k.bordure, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState()).padding(14.dp),
            Arrangement.spacedBy(10.dp),
        ) {
            when (v) {
                Volet.CRAYONS -> ListeCrayons(e)
                Volet.TAILLE -> { TailleOpacite(d); Stabilite(d) }
                Volet.COULEUR -> ChoixCouleur(e)
                Volet.CALQUES -> PanneauCalques(e)
                Volet.OUTILS -> {
                    FlowRow { BoutonsDessin(e, true) }
                    OptionsOutil(e)
                    ChoixSymetrie(d)
                }
            }
        }
    }
}
