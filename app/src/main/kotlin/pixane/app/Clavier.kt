package pixane.app

import android.view.KeyEvent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Ce que le clavier demande à l'écran : des fenêtres et des menus. */
enum class Commande { OUVRIR, PAGE, ENREGISTRER }

/** Un raccourci ; lettre : sa touche avec Ctrl, pour la liste d'Android (touche Recherche + /). */
class Raccourci(val touches: String, val nom: Int, val lettre: Int = 0)

val RACCOURCIS = listOf(
    Raccourci("Ctrl + O", R.string.ouvrir, KeyEvent.KEYCODE_O), Raccourci("Ctrl + N", R.string.page_blanche, KeyEvent.KEYCODE_N),
    Raccourci("Ctrl + S", R.string.enregistrer, KeyEvent.KEYCODE_S), Raccourci("Ctrl + Z", R.string.annuler, KeyEvent.KEYCODE_Z),
    Raccourci("Ctrl + Y", R.string.retablir, KeyEvent.KEYCODE_Y), Raccourci("Ctrl + 1", R.string.onglet_photo, KeyEvent.KEYCODE_1),
    Raccourci("Ctrl + 2", R.string.onglet_dessin, KeyEvent.KEYCODE_2), Raccourci("Ctrl + 3", R.string.onglet_ia, KeyEvent.KEYCODE_3),
    Raccourci("Ctrl + 0", R.string.ajuster, KeyEvent.KEYCODE_0), Raccourci("+  −", R.string.zoom),
    Raccourci("B", R.string.dessiner), Raccourci("E", R.string.gomme), Raccourci("I", R.string.pipette),
    Raccourci("U", R.string.estompe), Raccourci("G", R.string.remplir), Raccourci("F", R.string.formes), Raccourci("L", R.string.selection),
    Raccourci("C", R.string.recadrer), Raccourci("M", R.string.lumiere), Raccourci("S", R.string.retouche), Raccourci("T", R.string.texte), Raccourci("H", R.string.main), Raccourci("[  ]", R.string.taille), Raccourci("F11", R.string.plein),
)

/**
 * Un appui ou un relâchement ; vrai si la touche a servi. ecrit : un champ de texte attend des lettres, elles sont pour lui.
 */
fun touche(e: Etat, ev: KeyEvent, ecrit: Boolean): Boolean {
    val code = ev.keyCode
    if (ev.action == KeyEvent.ACTION_UP) {
        if (code == KeyEvent.KEYCODE_SPACE && e.espace) { e.espace = false; return true }
        return false
    }
    if (ev.action != KeyEvent.ACTION_DOWN || ev.isAltPressed || ev.isMetaPressed) return false
    val premier = ev.repeatCount == 0
    if (ev.isCtrlPressed) {
        when (code) {
            KeyEvent.KEYCODE_O -> if (premier) e.commande = Commande.OUVRIR
            KeyEvent.KEYCODE_N -> if (premier) e.commande = Commande.PAGE
            KeyEvent.KEYCODE_S -> if (premier && e.photo != null) e.commande = Commande.ENREGISTRER
            KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> e.onglet = Onglet.PHOTO
            KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> e.onglet = Onglet.DESSIN
            KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> e.onglet = Onglet.IA
            KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_NUMPAD_0 -> e.ajuster++
            KeyEvent.KEYCODE_Z -> if (ecrit) return false else if (ev.isShiftPressed) e.retablir() else e.annuler()
            KeyEvent.KEYCODE_Y -> if (ecrit) return false else e.retablir()
            else -> return false
        }
        return true
    }
    if (code == KeyEvent.KEYCODE_ESCAPE) { // jamais « quitter » : seulement renoncer à ce qui est en cours
        when {
            e.enAttente -> e.annuler()
            e.crayons.pipette -> e.finPipette()
            e.volet != null -> e.volet = null
            else -> e.plein = false
        }
        return true
    }
    if (code == KeyEvent.KEYCODE_F11) { if (premier) e.plein = !e.plein; return true }
    if (ecrit) return false
    when (ev.unicodeChar.toChar()) {
        '[' -> { e.grossir(1 / 1.12f); return true }
        ']' -> { e.grossir(1.12f); return true }
        '+', '=' -> { e.zoomer?.invoke(1.15f); return true }
        '-' -> { e.zoomer?.invoke(1 / 1.15f); return true }
        else -> {}
    }
    val d = e.crayons
    when (code) {
        KeyEvent.KEYCODE_SPACE -> e.espace = true
        KeyEvent.KEYCODE_PAGE_UP -> e.grossir(1.12f)
        KeyEvent.KEYCODE_PAGE_DOWN -> e.grossir(1 / 1.12f)
        KeyEvent.KEYCODE_B -> { e.outil = Outil.DESSIN; d.gomme = false; d.pipette = false }
        KeyEvent.KEYCODE_E -> { e.outil = Outil.DESSIN; d.gomme = true; d.pipette = false }
        KeyEvent.KEYCODE_I -> if (premier) e.pipette()
        KeyEvent.KEYCODE_U -> e.outil = Outil.ESTOMPE
        KeyEvent.KEYCODE_G -> e.outil = Outil.REMPLIR
        KeyEvent.KEYCODE_F -> e.outil = Outil.FORME
        KeyEvent.KEYCODE_L -> e.outil = Outil.SELECTION
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> when {
            e.flottant != null -> e.poserFlottant()
            !e.reglage.neutre -> e.valider()
            e.recadre != null && e.enAttente -> e.recadrer()
            else -> return false
        }
        KeyEvent.KEYCODE_FORWARD_DEL, KeyEvent.KEYCODE_DEL -> if (e.flottant == null) return false else e.supprimerFlottant()
        KeyEvent.KEYCODE_C -> e.outil = Outil.RECADRER
        KeyEvent.KEYCODE_M -> e.outil = Outil.LUMIERE
        KeyEvent.KEYCODE_S -> e.outil = Outil.RETOUCHE
        KeyEvent.KEYCODE_T -> e.outil = Outil.TEXTE
        KeyEvent.KEYCODE_H -> e.outil = Outil.MAIN
        else -> return false
    }
    return true
}

/** Un interrupteur par façon de travailler. */
@Composable
fun Entrees(r: Reglages) {
    val k = LocalCouleurs.current
    var liste by remember { mutableStateOf(false) }
    if (liste) FenetreRaccourcis { liste = false }
    Text(stringResource(R.string.entrees), fontWeight = FontWeight.Medium)
    val contexte = LocalContext.current
    for (t in Reglages.Entree.entries) {
        var oui by remember { mutableStateOf(r[t]) }
        Row(
            Modifier.fillMaxWidth().toggleable(oui, role = Role.Switch) { oui = it; r[t] = it; if (t == Reglages.Entree.ECRAN) contexte.activite()?.tenirEcran(it) }.heightIn(min = 48.dp),
            Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(t.nom))
                Text(stringResource(t.aide), fontSize = 13.sp, color = k.discret)
            }
            Switch(oui, null)
        }
    }
    Text(stringResource(R.string.aide_entrees), fontSize = 13.sp, color = k.discret)
    Pastille(stringResource(R.string.raccourcis), false) { liste = true }
}

@Composable
private fun FenetreRaccourcis(fermer: () -> Unit) = AlertDialog(
    fermer, { TextButton(fermer) { Text(stringResource(R.string.fermer)) } },
    title = { Text(stringResource(R.string.raccourcis)) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            for (x in RACCOURCIS) Row {
                Text(x.touches, Modifier.width(110.dp), fontWeight = FontWeight.SemiBold)
                Text(stringResource(x.nom), Modifier.weight(1f))
            }
            Text(stringResource(R.string.raccourcis_suite), fontSize = 14.sp)
        }
    },
)
