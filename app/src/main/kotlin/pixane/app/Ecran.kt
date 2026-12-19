package pixane.app

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

class Couleurs(
    val fond: Color, val panneau: Color, val bordure: Color, val texte: Color, val discret: Color, val pastille: Color,
    val canevas: Color, val accent: Color, val accentTexte: Color, val accentDoux: Color, val trait: Color = accent,
)

private val Clair = Couleurs(
    Color(0xFFEEF1F5), Color.White, Color(0xFFDDE2EA), Color(0xFF1F2328), Color(0xFF6B7280), Color(0xFFE6EAF0),
    Color(0xFFDCE1E8), Color(0xFF0F6CBD), Color.White, Color(0xFFD6E6F7),
)
private val Sombre = Couleurs(
    Color(0xFF16181D), Color(0xFF1E2128), Color(0xFF2C313A), Color(0xFFE6E8EB), Color(0xFF9AA3AF), Color(0xFF2A2F38),
    Color(0xFF111317), Color(0xFF4A9FE8), Color(0xFF0B1220), Color(0xFF203A57),
)
val LocalCouleurs = staticCompositionLocalOf { Sombre }

/** Mêmes couleurs que Pixane Photo sur PC ; accent : la couleur choisie dans « Affichage ». */
@Composable
fun Theme(f: @Composable () -> Unit) {
    val sombre = isSystemInDarkTheme()
    val b = if (sombre) Sombre else Clair
    val c = LocalContext.current
    val teinte = Reglages(c).teinte
    val accent = Color(if (sombre) teinte.sombre else teinte.clair)
    val k = Couleurs(
        b.fond, b.panneau, b.bordure, b.texte, b.discret, b.pastille, b.canevas,
        accent, if (accent.luminance() < 0.2f) Color.White else Sombre.accentTexte, lerp(b.panneau, accent, if (sombre) 0.4f else 0.16f),
        Color(if (sombre) teinte.traitSombre else teinte.traitClair),
    )
    val m = (if (sombre) darkColorScheme() else lightColorScheme()).copy(
        primary = k.trait, onPrimary = if (k.trait.luminance() < 0.2f) Color.White else Sombre.accentTexte, surface = k.panneau, onSurface = k.texte,
        secondaryContainer = k.accentDoux, onSecondaryContainer = k.texte, surfaceTint = k.accent, // sinon le mauve de Material (curseurs)
        surfaceContainerHigh = k.panneau, surfaceContainer = k.panneau, onSurfaceVariant = k.discret,
    )
    MaterialTheme(colorScheme = m) {
        CompositionLocalProvider(LocalIcones provides Reglages(c)[Reglages.Taille.ICONES], LocalCouleurs provides k, LocalContentColor provides k.texte, content = f)
    }
}

@Composable
fun Icone(t: Pair<String, String>, cote: Int = LocalIcones.current) {
    val k = LocalCouleurs.current
    val a = remember(t) { PathParser().parsePathString(t.first).toPath() }
    val b = remember(t) { if (t.second.isEmpty()) null else PathParser().parsePathString(t.second).toPath() }
    Canvas(Modifier.size(cote.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val s = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(a, k.texte, style = s)
            b?.let { drawPath(it, k.trait, style = s) }
        }
    }
}

@Composable
fun Bouton(t: Pair<String, String>, nom: String, actif: Boolean = true, choisi: Boolean = false, legende: Boolean = false, f: () -> Unit) {
    val k = LocalCouleurs.current
    Column(
        Modifier.alpha(if (actif) 1f else 0.35f).clip(RoundedCornerShape(10.dp))
            .background(if (choisi) k.accentDoux else Color.Transparent)
            .clickable(enabled = actif, onClick = f).semantics { contentDescription = nom }
            .sizeIn(minWidth = 52.dp, minHeight = 52.dp).padding(8.dp),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        Icone(t)
        if (legende) Text(nom, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Action(t: Pair<String, String>, titre: String, aide: String, actif: Boolean, f: () -> Unit) {
    val k = LocalCouleurs.current
    Row(
        Modifier.fillMaxWidth().alpha(if (actif) 1f else 0.4f).clip(RoundedCornerShape(10.dp)).background(k.pastille)
            .clickable(enabled = actif, onClick = f).padding(14.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Icone(t)
        Column { Text(titre, fontWeight = FontWeight.SemiBold); Text(aide, fontSize = 13.sp, color = k.discret) }
    }
}

@Composable
fun Pastille(t: String, choisi: Boolean, actif: Boolean = true, f: () -> Unit) {
    val k = LocalCouleurs.current
    Box(
        Modifier.alpha(if (actif) 1f else 0.4f).clip(RoundedCornerShape(22.dp)).background(if (choisi) k.accent else k.pastille)
            .clickable(enabled = actif, onClick = f).heightIn(min = 44.dp).padding(horizontal = 16.dp),
        Alignment.Center,
    ) { Text(t, color = if (choisi) k.accentTexte else k.texte, fontWeight = FontWeight.Medium, fontSize = 14.sp) }
}

@Composable
fun Curseur(v: Float, f: (Float) -> Unit, valueRange: ClosedFloatingPointRange<Float>) {
    val k = LocalCouleurs.current
    Slider(v, f, valueRange = valueRange, colors = SliderDefaults.colors(thumbColor = k.accent, activeTrackColor = k.accent))
}

@Composable
private fun Titre(t: String) =
    Text(t, color = LocalCouleurs.current.discret, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))

@Composable
fun Ecran(e: Etat) {
    val k = LocalCouleurs.current
    val contexte = LocalContext.current
    val activite = contexte as? ComponentActivity
    var question by remember { mutableStateOf<(() -> Unit)?>(null) }
    var quitter by remember { mutableStateOf(false) }
    var mesures by remember { mutableStateOf(false) }
    var tailles by rememberSaveable { mutableStateOf(false) } // reste ouverte quand l'écran est redessiné
    val reglages = remember { Reglages(contexte) }
    var toile by remember { mutableStateOf<Toile?>(null) }
    val choisir = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) e.ouvrir(it) }
    val ouvrir = { choisir.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val demander = { if (e.modifie) { quitter = false; question = ouvrir } else ouvrir() }
    LaunchedEffect(e.recue, e.occupe) {
        val u = e.recue
        if (u != null && e.occupe == null) { e.recue = null; if (e.modifie) { quitter = false; question = { e.ouvrir(u) } } else e.ouvrir(u) }
    }
    BackHandler(e.modifie) { quitter = true; question = { activite?.finish() } }

    Column(Modifier.fillMaxSize().background(k.fond).safeDrawingPadding()) {
        Barre(e, demander, { toile?.voirAvant = it }, { tailles = true }) { mesures = true }
        Row(Modifier.weight(1f)) {
            Outils(e)
            Box(Modifier.weight(1f).fillMaxHeight().background(k.canevas).clipToBounds(), Alignment.Center) {
                // lire version, ajuster et outil ici : la toile se redessine quand ils changent
                AndroidView({ Toile(it, e).also { t -> toile = t } }, Modifier.fillMaxSize()) {
                    it.accent = k.trait.toArgb()
                    it.contentDescription = "${e.version} ${e.ajuster} ${e.outil} ${e.texteMis}".let { _ -> "photo" }
                    it.invalidate()
                }
                if (e.photo == null) Column(Modifier.padding(32.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.accueil), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.accueil_aide), color = k.discret)
                    Pastille(stringResource(R.string.ouvrir), true, e.occupe == null, demander)
                }
            }
            Panneau(e) { BancEssai(e, toile) }
        }
        Etat_(e)
    }

    question?.let { q ->
        AlertDialog(
            { question = null },
            { TextButton({ question = null; q() }) { Text(stringResource(if (quitter) R.string.perdre else R.string.continuer)) } },
            dismissButton = { TextButton({ question = null }) { Text(stringResource(R.string.rester)) } },
            title = { Text(stringResource(if (quitter) R.string.quitter else R.string.autre)) },
            text = { Text(stringResource(R.string.quitter_texte)) },
        )
    }
    e.envoi?.let { FenetreEnvoi(e, it) { e.envoi = null } }
    if (tailles) FenetreTailles(reglages, { activite?.recreate() }) { tailles = false }
    if (mesures) AlertDialog(
        { mesures = false }, { TextButton({ mesures = false }) { Text(stringResource(R.string.fermer)) } },
        title = { Text(stringResource(R.string.mesures)) },
        text = { Text(e.mesures().ifEmpty { stringResource(R.string.aucune) }) },
    )
}

@Composable
private fun Barre(e: Etat, ouvrir: () -> Unit, voirAvant: (Boolean) -> Unit, tailles: () -> Unit, mesures: () -> Unit) {
    var format by remember { mutableStateOf(false) }
    val libre = e.occupe == null
    val photo = e.photo != null
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Bouton(Traces.ouvrir, stringResource(R.string.ouvrir), libre, f = ouvrir)
        Box {
            Bouton(Traces.enregistrer, stringResource(R.string.enregistrer), libre && photo) { format = true }
            DropdownMenu(format, { format = false }) {
                DropdownMenuItem({ Text(stringResource(R.string.jpeg)) }, { format = false; e.enregistrer(false) })
                DropdownMenuItem({ Text(stringResource(R.string.png)) }, { format = false; e.enregistrer(true) })
            }
        }
        Spacer(Modifier.width(16.dp))
        Bouton(Traces.annuler, stringResource(R.string.annuler), libre && (e.peutAnnuler || e.texteMis != null)) { e.annuler() }
        Bouton(Traces.retablir, stringResource(R.string.retablir), libre && e.peutRetablir) { e.retablir() }
        Spacer(Modifier.weight(1f))
        val nom = stringResource(R.string.comparer)
        Box(
            Modifier.size((LocalIcones.current + 26).dp).alpha(if (photo) 1f else 0.35f).semantics { contentDescription = nom }.pointerInput(Unit) {
                detectTapGestures(onPress = { voirAvant(true); tryAwaitRelease(); voirAvant(false) })
            },
            Alignment.Center,
        ) { Icone(Traces.oeil) }
        Bouton(Traces.ajuster, stringResource(R.string.ajuster), photo) { e.ajuster++ }
        Bouton(Traces.tailles, stringResource(R.string.affichage), f = tailles)
        Bouton(Traces.montre, stringResource(R.string.mesures), f = mesures)
    }
}

@Composable
private fun Outils(e: Etat) {
    val liste = listOf(
        Triple(Outil.TOUCHER, Traces.baguette, R.string.toucher), Triple(Outil.ENTOURER, Traces.lasso, R.string.entourer),
        Triple(Outil.PINCEAU, Traces.pinceau, R.string.pinceau),
        Triple(Outil.TEXTE, Traces.texte, R.string.texte), Triple(Outil.MAIN, Traces.main, R.string.main),
    )
    Column(Modifier.widthIn(min = 84.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        for ((o, t, n) in liste) Bouton(t, stringResource(n), choisi = e.outil == o, legende = true) { e.outil = o }
    }
}

@Composable
private fun Panneau(e: Etat, essai: @Composable () -> Unit) {
    val libre = e.occupe == null
    Column(
        Modifier.width(minOf(290, LocalConfiguration.current.screenWidthDp * 100 / (Reglages(LocalContext.current)[Reglages.Taille.INTERFACE]) * 2 / 5).dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(14.dp), Arrangement.spacedBy(10.dp),
    ) {
        essai() // en haut : toujours visible
        Titre(stringResource(if (e.outil == Outil.TEXTE) R.string.texte_titre else R.string.choix))
        val aide = when (e.outil) {
            Outil.TOUCHER -> R.string.aide_toucher
            Outil.ENTOURER -> R.string.aide_entourer
            Outil.PINCEAU -> R.string.aide_pinceau
            Outil.TEXTE -> R.string.aide_texte
            Outil.MAIN -> R.string.aide_main
        }
        Text(stringResource(aide), fontSize = 14.sp)
        if (e.outil == Outil.TEXTE) PanneauTexte(e) else Choix(e, libre)
        Titre(stringResource(R.string.ia))
        Action(Traces.effacer, stringResource(R.string.effacer), stringResource(R.string.effacer_aide), libre && e.aChoix) { e.effacer() }
        for (f in listOf(2, 4)) {
            val possible = e.peutAgrandir(f)
            val mot = stringResource(if (e.photo == null || possible) R.string.agrandir_aide else R.string.trop_grand)
            Action(Traces.upscale, "${stringResource(R.string.agrandir)} ×$f", mot, libre && possible) { e.agrandir(f) }
        }
        if (Reglages(LocalContext.current).autreIa) Action(Traces.envoi, stringResource(R.string.autre_ia), stringResource(R.string.autre_ia_aide), libre && e.photo != null) { e.preparerEnvoi() }
    }
}

@Composable
private fun Choix(e: Etat, libre: Boolean) {
    Text(stringResource(R.string.aide_stylet), fontSize = 13.sp, color = LocalCouleurs.current.discret)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pastille(stringResource(R.string.ajouter), !e.retirer) { e.retirer = false }
        Pastille(stringResource(R.string.retirer), e.retirer) { e.retirer = true }
    }
    if (e.outil == Outil.PINCEAU) {
        Text("${stringResource(R.string.taille)} : ${e.taille.toInt()}", fontSize = 14.sp)
        Curseur(e.taille, { e.taille = it }, valueRange = 8f..160f)
    }
    Pastille(stringResource(R.string.vider), false, libre && e.aChoix) { e.vider() }
}

@Composable
private fun Etat_(e: Etat) {
    val k = LocalCouleurs.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        val o = e.occupe
        if (o == null) Text(e.message, fontSize = 14.sp, color = k.discret)
        else {
            if (e.avance >= 0) LinearProgressIndicator({ e.avance }, Modifier.width(160.dp))
            else CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(o, fontSize = 14.sp)
            if (e.avance >= 0 || e.arretable) Pastille(stringResource(R.string.arreter), false) { e.arreter() }
        }
        Spacer(Modifier.weight(1f))
        e.photo?.let { Text("${it.width} × ${it.height}", fontSize = 13.sp, color = k.discret) }
    }
}
