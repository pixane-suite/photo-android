package pixane.app

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Taille des icônes, en dp. */
val LocalIcones = staticCompositionLocalOf { 26 }

/** Couleur et tailles de l'affichage, gardées sur la tablette. */
class Reglages(c: Context) {
    private val p = c.getSharedPreferences("reglages", Context.MODE_PRIVATE)

    enum class Taille(val cle: String, val valeurs: List<Int>, val normale: Int) {
        INTERFACE("echelle_interface", listOf(75, 85, 100, 115, 125, 150, 175, 200), 100),
        TEXTE("echelle_texte", listOf(80, 90, 100, 115, 130, 150), 100),
        ICONES("taille_icones", listOf(20, 26, 32, 40), 26),
    }

    /** Les façons de travailler ; toutes permises d'office, aucune rotation bloquée. Le stylet et les boutons de l'application marchent toujours. */
    enum class Entree(val nom: Int, val aide: Int, val normale: Boolean = true) {
        DOIGT(R.string.e_doigt, R.string.e_doigt_aide), SOURIS(R.string.e_souris, R.string.e_souris_aide),
        PAVE(R.string.e_pave, R.string.e_pave_aide), CLAVIER(R.string.e_clavier, R.string.e_clavier_aide),
        GESTES(R.string.e_gestes, R.string.e_gestes_aide),
        IMAGE(R.string.e_image, R.string.e_image_aide, false), PAGE(R.string.e_page, R.string.e_page_aide, false), ECRAN(R.string.e_ecran, R.string.e_ecran_aide, false),
    }

    /** Couleurs au choix, pour le thème clair puis sombre : la surface des boutons, et le trait (icônes, petits textes) qui doit rester lisible. */
    enum class Teinte(val nom: Int, val clair: Long, val sombre: Long, val traitClair: Long = clair, val traitSombre: Long = sombre) {
        BORDEAUX(R.string.bordeaux, 0xFF8E1F3B, 0xFF8E1F3B, traitSombre = 0xFFCF6A82),
        ROUGE(R.string.rouge, 0xFFC62828, 0xFFD32F2F, traitSombre = 0xFFFF7F74),
        ORANGE(R.string.orange, 0xFFFF7010, 0xFFFF7010, traitClair = 0xFFC24E00), // orange choisi par Christophe
        VERT(R.string.vert, 0xFF2E7D32, 0xFF6CC070),
        TURQUOISE(R.string.turquoise, 0xFF00796B, 0xFF4DC0B1),
        BLEU(R.string.bleu, 0xFF0F6CBD, 0xFF4A9FE8),
        VIOLET(R.string.violet, 0xFF6D4BC3, 0xFFB39DF0),
    }

    /** Bouton « Autre IA » montré dans le panneau : seulement si l'utilisateur a accepté les conditions (numéro à augmenter si leur texte change). */
    var autreIa: Boolean
        get() = p.getInt("autre_ia", 0) == 1
        set(v) = p.edit().putInt("autre_ia", if (v) 1 else 0).apply()

    /** Main qui dessine : les outils se mettent du côté de l'autre. */
    var gaucher: Boolean
        get() = p.getBoolean("gaucher", false)
        set(v) { if (v != gaucher) p.edit().putBoolean("gaucher", v).remove("barre_x").remove("barre_y").apply() } // la barre passe de l'autre côté

    /** Place de la barre du plein écran, de 0 à 1 : là où l'utilisateur l'a laissée. */
    var barre: Pair<Float, Float>
        get() = Pair(p.getFloat("barre_x", if (gaucher) 1f else 0f), p.getFloat("barre_y", 0.5f))
        set(v) = p.edit().putFloat("barre_x", v.first).putFloat("barre_y", v.second).apply()

    var teinte: Teinte
        get() = Teinte.entries.find { it.name == p.getString("teinte", null) } ?: Teinte.BORDEAUX
        set(v) = p.edit().putString("teinte", v.name).apply()

    operator fun get(t: Entree) = p.getBoolean("entree_" + t.name, t.normale)
    operator fun set(t: Entree, v: Boolean) = p.edit().putBoolean("entree_" + t.name, v).apply()

    operator fun get(t: Taille) = p.getInt(t.cle, t.normale).let { v -> if (v in t.valeurs) v else t.normale }
    operator fun set(t: Taille, v: Int) = p.edit().putInt(t.cle, v).apply()
    fun normal() = p.edit().apply { Taille.entries.forEach { remove(it.cle) } }.apply()
    val changes get() = Taille.entries.any { this[it] != it.normale }

    /** Ce que l'écran doit croire : points plus gros ou plus petits, en plus de la taille de texte choisie dans Android. */
    fun configuration(base: Configuration) = Configuration().apply {
        densityDpi = (base.densityDpi * this@Reglages[Taille.INTERFACE] / 100f).roundToInt()
        fontScale = base.fontScale * this@Reglages[Taille.TEXTE] / 100f
    }
}

@Composable
private fun Ligne(nom: String, valeur: String, moins: (() -> Unit)?, plus: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Text(nom, Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Pastille("−", false, moins != null) { moins?.invoke() }
        Text(valeur, Modifier.widthIn(min = 64.dp), textAlign = TextAlign.Center)
        Pastille("+", false, plus != null) { plus?.invoke() }
    }
}

/** changer : appelé après chaque changement, pour redessiner tout l'écran à la nouvelle taille. */
@Composable
fun FenetreTailles(r: Reglages, changer: () -> Unit, fermer: () -> Unit) {
    var activer by remember { mutableStateOf(false) }
    var cle by remember { mutableStateOf(false) }
    var aide by remember { mutableStateOf(false) }
    var propos by remember { mutableStateOf(false) }
    val contexte = LocalContext.current
    if (cle) FenetreCle(changer) { cle = false }
    if (aide) FenetreAide { aide = false }
    if (propos) FenetreAPropos { propos = false }
    if (activer) FenetreActiver({ r.autreIa = true; activer = false; changer() }) { activer = false }
    AlertDialog(
        fermer,
        { TextButton(fermer) { Text(stringResource(R.string.fermer)) } },
        dismissButton = if (!r.changes) null else ({ TextButton({ r.normal(); changer() }) { Text(stringResource(R.string.tailles_normales)) } }),
        title = { Text(stringResource(R.string.affichage)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.couleur), fontWeight = FontWeight.Medium)
                Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                    val sombre = isSystemInDarkTheme()
                    for (c in Reglages.Teinte.entries) {
                        val nom = stringResource(c.nom); val choisie = c == r.teinte; val k = LocalCouleurs.current
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).border(if (choisie) 3.dp else 0.dp, if (choisie) k.texte else Color.Transparent, CircleShape)
                                .clickable { r.teinte = c; changer() }.semantics { contentDescription = nom; selected = choisie }
                                .padding(6.dp).background(Color(if (sombre) c.sombre else c.clair), CircleShape),
                        )
                    }
                }
                for ((t, nom) in listOf(Reglages.Taille.INTERFACE to R.string.taille_interface, Reglages.Taille.TEXTE to R.string.taille_texte, Reglages.Taille.ICONES to R.string.taille_icones)) {
                    val i = t.valeurs.indexOf(r[t])
                    fun aller(k: Int): (() -> Unit)? = t.valeurs.getOrNull(k)?.let { v -> { r[t] = v; changer() } }
                    Ligne(stringResource(nom), if (t == Reglages.Taille.ICONES) "${i + 1} / ${t.valeurs.size}" else "${r[t]} %", aller(i - 1), aller(i + 1))
                }
                Text(stringResource(R.string.aide_tailles), fontSize = 13.sp, color = LocalCouleurs.current.discret)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Text(stringResource(R.string.main_dessine), Modifier.weight(1f), fontWeight = FontWeight.Medium)
                    Pastille(stringResource(R.string.gaucher), r.gaucher) { r.gaucher = true; changer() }
                    Pastille(stringResource(R.string.droitier), !r.gaucher) { r.gaucher = false; changer() }
                }
                Entrees(r)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.autre_ia), fontWeight = FontWeight.Medium)
                        Text(stringResource(if (r.autreIa) R.string.autre_ia_oui else R.string.autre_ia_non), fontSize = 13.sp, color = LocalCouleurs.current.discret)
                    }
                    if (r.autreIa) Pastille(stringResource(R.string.desactiver), false) { r.autreIa = false; CleGoogle(contexte).effacer(); changer() }
                    else Pastille(stringResource(R.string.activer_suite), false) { activer = true }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                    Pastille(stringResource(R.string.guide_tutos), false) { voirGuide(contexte) }
                    Pastille(stringResource(R.string.comment), false) { aide = true }
                    if (r.autreIa && internetPermis(contexte)) Pastille(stringResource(R.string.cle_bouton), false) { cle = true }
                    Pastille(stringResource(R.string.a_propos), false) { propos = true }
                }
            }
        },
    )
}
