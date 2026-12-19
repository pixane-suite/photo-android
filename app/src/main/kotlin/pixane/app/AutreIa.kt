package pixane.app

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File

/*
 * « Autre IA », éteinte d'office : remet une copie de la photo à l'application choisie par l'utilisateur (partage
 * Android). Pixane n'envoie rien lui-même, n'a pas accès à Internet et ne connaît ni compte ni clé.
 */

class PartageFichiers : FileProvider()

/** La copie remise : refaite à partir des points (ni position, ni date, ni appareil), 2048 points au plus. */
class Envoi(val fichier: File, val apercu: Bitmap)

fun preparerEnvoi(c: Context, b: Bitmap): Envoi {
    val d = File(c.cacheDir, "envoi").apply { deleteRecursively(); mkdirs() } // jamais plus d'une copie gardée
    val r = minOf(1f, 2048f / maxOf(b.width, b.height))
    val p = if (r < 1) Bitmap.createScaledBitmap(b, maxOf(1, (b.width * r).toInt()), maxOf(1, (b.height * r).toInt()), true) else b.copy(Bitmap.Config.ARGB_8888, false)
    val f = File(d, "photo.jpg")
    f.outputStream().use { check(p.compress(Bitmap.CompressFormat.JPEG, 94, it)) }
    return Envoi(f, p)
}

fun partager(c: Context, e: Envoi, titre: String) {
    val u = FileProvider.getUriForFile(c, c.packageName + ".partage", e.fichier)
    val i = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    i.clipData = ClipData.newRawUri("", u)
    c.startActivity(Intent.createChooser(i, titre).putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(c, Principale::class.java))))
}

@Composable
private fun Case(texte: String, oui: Boolean, f: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(oui, role = Role.Checkbox, onValueChange = f).heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Checkbox(oui, null)
        Text(texte, Modifier.weight(1f), fontSize = 14.sp, color = LocalCouleurs.current.texte)
    }
}

@Composable
private fun Avis(vararg t: Int) =
    Column(Modifier.fillMaxWidth().background(LocalCouleurs.current.pastille, RoundedCornerShape(10.dp)).padding(14.dp), Arrangement.spacedBy(8.dp)) {
        for (i in t) Text(stringResource(i), fontSize = 14.sp, color = LocalCouleurs.current.texte)
    }

/** Les conditions : le bouton Activer ne marche qu'une fois la case cochée. */
@Composable
fun FenetreActiver(activer: () -> Unit, fermer: () -> Unit) {
    var accepte by remember { mutableStateOf(false) }
    AlertDialog(
        fermer,
        { TextButton(activer, enabled = accepte) { Text(stringResource(R.string.activer)) } },
        dismissButton = { TextButton(fermer) { Text(stringResource(R.string.renoncer)) } },
        title = { Text(stringResource(R.string.autre_ia)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                Avis(R.string.cond_marche, R.string.cond_choix, R.string.cond_resp, R.string.cond_prix)
                Case(stringResource(R.string.case_accepte), accepte) { accepte = it }
            }
        },
    )
}

/** Avant chaque envoi : l'image exacte, l'avertissement, la confirmation. */
@Composable
fun FenetreEnvoi(e: Etat, envoi: Envoi, fermer: () -> Unit) {
    val c = LocalContext.current
    val jeton = remember { internetPermis(c) && CleGoogle(c).presente }
    var aide by remember { mutableStateOf(false) }
    if (aide) FenetreAide { aide = false }
    val titre = stringResource(R.string.envoyer_a)
    var droit by remember(envoi) { mutableStateOf(false) } // à recocher à chaque fois
    AlertDialog(
        fermer,
        {
            TextButton({ fermer(); partager(c, envoi, titre) }, enabled = droit) { Text(stringResource(R.string.choisir_appli)) }
            if (jeton) TextButton({ fermer(); e.demanderGoogle(envoi) }, enabled = droit && e.demande.isNotBlank()) { Text(stringResource(R.string.envoyer_google)) }
        },
        dismissButton = { TextButton(fermer) { Text(stringResource(R.string.renoncer)) } },
        title = { Text(stringResource(R.string.envoi_titre)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                Image(remember(envoi) { envoi.apercu.asImageBitmap() }, stringResource(R.string.image_envoyee), Modifier.fillMaxWidth().heightIn(max = 200.dp))
                Text(stringResource(R.string.image_detail, envoi.apercu.width, envoi.apercu.height), fontSize = 13.sp, color = LocalCouleurs.current.discret)
                if (jeton) {
                    OutlinedTextField(
                        e.demande, { e.demande = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.votre_demande)) },
                        placeholder = { Text(stringResource(R.string.demande_exemple)) }, maxLines = 4,
                    )
                    Text(stringResource(if (e.aChoix) R.string.google_choix else R.string.google_entiere), fontSize = 13.sp, color = LocalCouleurs.current.discret)
                }
                if (jeton) Avis(R.string.envoi_avis_google, R.string.cond_resp, R.string.envoi_retour) else Avis(R.string.envoi_avis, R.string.cond_resp, R.string.envoi_retour)
                Pastille(stringResource(R.string.comment), false) { aide = true }
                Case(stringResource(R.string.case_droit), droit) { droit = it }
            }
        },
    )
}

/** Le jeton de Google : facultatif, pour ceux qui paient à l'usage. */
@Composable
fun FenetreCle(change: () -> Unit, fermer: () -> Unit) {
    val c = LocalContext.current
    val compte = remember { CleGoogle(c) }
    var cle by remember { mutableStateOf("") }
    var accepte by remember { mutableStateOf(false) }
    val la = compte.presente
    AlertDialog(
        fermer,
        {
            if (la) TextButton({ compte.effacer(); change(); fermer() }) { Text(stringResource(R.string.effacer_cle)) }
            else TextButton({ compte.garder(cle); change(); fermer() }, enabled = accepte && cle.isNotBlank()) { Text(stringResource(R.string.garder_cle)) }
        },
        dismissButton = { TextButton(fermer) { Text(stringResource(if (la) R.string.fermer else R.string.renoncer)) } },
        title = { Text(stringResource(R.string.cle_titre)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                Avis(R.string.cle_quoi, R.string.cle_prix, R.string.cle_conditions, R.string.cond_resp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pastille(stringResource(R.string.voir_conditions), false) { voirPage(c, "https://ai.google.dev/gemini-api/terms") }
                    if (!la) Pastille(stringResource(R.string.obtenir_cle), false) { voirPage(c, "https://aistudio.google.com/api-keys") }
                }
                if (la) Text(stringResource(R.string.cle_la), color = LocalCouleurs.current.texte)
                else {
                    OutlinedTextField(
                        cle, { cle = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.votre_cle)) }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    Text(stringResource(R.string.cle_ou), fontSize = 13.sp, color = LocalCouleurs.current.discret)
                    Case(stringResource(R.string.case_cle), accepte) { accepte = it }
                }
            }
        },
    )
}

/** « Comment ça marche » : les deux façons, en mots simples. */
@Composable
fun FenetreAide(fermer: () -> Unit) {
    val c = LocalContext.current
    AlertDialog(
        fermer, { TextButton(fermer) { Text(stringResource(R.string.fermer)) } }, title = { Text(stringResource(R.string.comment)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                val parties = buildList {
                    add(R.string.aide_base_t to R.string.aide_base)
                    add(R.string.aide_appli_t to R.string.aide_appli)
                    if (internetPermis(c)) add(R.string.aide_jeton_t to R.string.aide_jeton)
                    add(R.string.aide_qui_t to R.string.aide_qui)
                    add(R.string.aide_fin_t to R.string.aide_fin)
                }
                for ((t, x) in parties) {
                    Text(stringResource(t), fontWeight = FontWeight.SemiBold, color = LocalCouleurs.current.texte)
                    Text(stringResource(x), fontSize = 14.sp, color = LocalCouleurs.current.texte)
                }
            }
        },
    )
}
