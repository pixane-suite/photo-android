package pixane.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Ouvre le navigateur de la tablette ; l'application elle-même ne charge aucune page. */
fun voirPage(c: Context, adresse: String) = try {
    c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adresse)))
} catch (_: ActivityNotFoundException) {}

const val DEPOT = "https://github.com/pixane-suite/photo-android"

/** Le guide et ses tutoriels, dans la langue de la tablette. */
fun voirGuide(c: Context) = voirPage(c, c.getString(R.string.page_guide).let { if (it.startsWith("#")) DEPOT + it else "$DEPOT/blob/main/$it" })

/** La même image que Pixane Photo et Pixane Video sur PC (française ou anglaise). */
@Composable
private fun ImageLicence() = Box(Modifier.fillMaxWidth(), Alignment.Center) {
    Image(painterResource(R.drawable.licence_pixane), stringResource(R.string.licence), Modifier.width(220.dp), contentScale = ContentScale.FillWidth)
}

/** Un texte livré avec l'application (licences). */
@Composable
private fun FenetreTexte(titre: String, fichier: String, fermer: () -> Unit) {
    val c = LocalContext.current
    val licence = fichier.startsWith("LICENSE")
    val parties = remember(fichier) { c.assets.open(fichier).use { it.readBytes().decodeToString() }.removePrefix("\uFEFF").replace("\r", "").split("\n\n") }
    AlertDialog(
        fermer, { TextButton(fermer) { Text(stringResource(R.string.fermer)) } }, title = { Text(titre) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                if (licence) ImageLicence()
                for (p in parties) if (p.isNotBlank()) Text(p.trim('\n'), fontSize = 13.sp, color = LocalCouleurs.current.texte)
            }
        },
    )
}

@Composable
fun FenetreAPropos(fermer: () -> Unit) {
    val c = LocalContext.current
    val k = LocalCouleurs.current
    var texte by remember { mutableStateOf<Pair<Int, String>?>(null) }
    val version = remember { c.packageManager.getPackageInfo(c.packageName, 0).versionName }
    texte?.let { (t, f) -> FenetreTexte(stringResource(t), f) { texte = null } }
    AlertDialog(
        fermer, { TextButton(fermer) { Text(stringResource(R.string.fermer)) } },
        title = { Text("Pixane Photo $version") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.ap_suite), fontWeight = FontWeight.SemiBold, color = k.texte)
                Text(stringResource(R.string.ap_quoi), fontSize = 14.sp, color = k.texte)
                Text(stringResource(R.string.ap_auteur), fontSize = 14.sp, color = k.texte)
                Text(stringResource(R.string.ap_ia), fontSize = 14.sp, fontStyle = FontStyle.Italic, color = k.texte)
                Text(stringResource(R.string.ap_vie_privee), fontSize = 14.sp, color = k.texte)
                ImageLicence()
                Text(stringResource(R.string.ap_composants), fontSize = 13.sp, color = k.discret)
                Image(painterResource(R.drawable.presentation), stringResource(R.string.image_presentation), Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.FillWidth)
                Text(stringResource(R.string.ap_image), fontSize = 13.sp, color = k.texte)
                Pastille(stringResource(R.string.voir_photo_origine), false) { voirPage(c, "https://commons.wikimedia.org/wiki/File:Maserati_250F_pic1.jpg") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pastille(stringResource(R.string.licence), false) { texte = R.string.licence to c.getString(R.string.fichier_licence) }
                    Pastille(stringResource(R.string.elements_tiers), false) { texte = R.string.elements_tiers to "LICENCES_TIERS.md" }
                    Pastille(stringResource(R.string.page_github), false) { voirPage(c, DEPOT) }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                    Pastille(stringResource(R.string.guide_tutos), false) { voirGuide(c) }
                    Pastille(stringResource(R.string.nouvelles_versions), false) { voirPage(c, "$DEPOT/releases") }
                    Pastille(stringResource(R.string.signaler), false) { voirPage(c, "$DEPOT/issues/new/choose") }
                }
                Text(stringResource(R.string.aide_liens), fontSize = 13.sp, color = k.discret)
            }
        },
    )
}
