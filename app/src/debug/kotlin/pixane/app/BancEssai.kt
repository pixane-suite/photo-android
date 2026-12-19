package pixane.app

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Debug
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Banc d'essai, seulement dans la version d'essai (jamais dans la version finale) : fait les gestes tout seul, assez
 * lentement pour être suivis à l'écran, et mesure sur l'appareil lui-même (durées, mémoire, chaleur).
 * Résultat à l'écran, dans le journal (« PixaneBanc ») et dans le fichier banc.txt de l'application.
 */
@Composable
fun BancEssai(e: Etat, toile: Toile?) {
    val c = LocalContext.current
    val fil = rememberCoroutineScope()
    var etape by remember { mutableStateOf("") }
    var resultat by remember { mutableStateOf("") }
    var enCours by remember { mutableStateOf(false) }
    val k = LocalCouleurs.current
    LaunchedEffect(Unit) {
        // faux service Google sur le PC (outils/faux_google.py), et vérification que les autres adresses sont refusées
        val f = File(c.filesDir, "serveur.txt")
        if (f.exists()) {
            Google.adresse = f.readText().trim()
            Thread {
                for (a in listOf("https://generativelanguage.googleapis.com/", "https://example.com/", "http://example.com/")) {
                    val r = try { (java.net.URL(a).openConnection() as java.net.HttpURLConnection).responseCode.toString() } catch (x: Exception) { "refusé : ${x.javaClass.simpleName}" }
                    Log.i("PixaneBanc", "réseau $a -> $r")
                }
            }.start()
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp).background(k.pastille, RoundedCornerShape(10.dp)).padding(12.dp),
        Arrangement.spacedBy(8.dp),
    ) {
        Text("BANC D'ESSAI (provisoire)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Pastille("Lancer les mesures", true, !enCours && toile != null) {
            fil.launch {
                enCours = true
                resultat = ""
                try { Banc(c, e, toile!!, { etape = it }) { resultat = it }.jouer() }
                catch (x: Exception) { resultat += "\nARRÊT : ${x.message}"; Log.e("PixaneBanc", "arrêt", x) }
                etape = ""
                enCours = false
            }
        }
        if (etape.isNotEmpty()) Text("▶ $etape", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = k.accent)
        if (resultat.isNotEmpty()) Text(resultat, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}

private class Banc(val c: Context, val e: Etat, val t: Toile, val dire: (String) -> Unit, val montrer: (String) -> Unit) {
    private val lignes = ArrayList<String>()
    private var erreurs = 0

    private fun noter(s: String) { lignes.add(s); Log.i("PixaneBanc", s); montrer(lignes.joinToString("\n")) }
    private fun verifier(quoi: String, bon: Boolean) { if (!bon) erreurs++; noter((if (bon) "  bon    " else "  ERREUR ") + quoi) }

    private suspend fun mesurer(quoi: String, f: suspend () -> Unit): Long {
        dire(quoi)
        delay(700) // le temps de lire ce qui va se passer
        while (e.occupe != null) delay(30) // l'IA regarde quand on arrive dans son onglet
        val t0 = SystemClock.elapsedRealtime()
        f()
        delay(60)
        var pic = 0L
        while (e.occupe != null) { pic = maxOf(pic, Debug.getPss()); delay(30) }
        val ms = SystemClock.elapsedRealtime() - t0
        noter("%-22s %6.2f s%s".format(quoi, ms / 1000.0, if (pic > 0) "  %d Mo".format(pic / 1024) else ""))
        if (e.echec) verifier(e.message, false)
        delay(900) // voir le résultat
        return ms
    }

    private fun geste(action: Int, d: Long, x: Float, y: Float, pression: Float, outil: Int, boutons: Int = 0) {
        val source = if (outil == MotionEvent.TOOL_TYPE_MOUSE) 0x2002 else 0x4002
        val p = MotionEvent.PointerProperties().apply { id = 0; toolType = outil }
        val q = MotionEvent.PointerCoords().apply { this.x = x; this.y = y; pressure = pression; size = 0.1f }
        val m = MotionEvent.obtain(d, SystemClock.uptimeMillis(), action, 1, arrayOf(p), arrayOf(q), 0, boutons, 1f, 1f, 0, 0, source, 0)
        t.dispatchTouchEvent(m)
        m.recycle()
    }

    /** Un trait par ces points de la photo (0 à 1), avec une pression qui monte. */
    private suspend fun trait(points: List<Pair<Float, Float>>, outil: Int, duree: Long, boutons: Int = 0) {
        val d = SystemClock.uptimeMillis()
        points.forEachIndexed { i, (x, y) ->
            val (ex, ey) = t.versEcran(x, y).let { it[0] to it[1] }
            geste(if (i == 0) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_MOVE, d, ex, ey, 0.2f + 0.8f * i / points.size, outil, boutons)
            delay(duree / points.size)
        }
        val (ex, ey) = t.versEcran(points.last().first, points.last().second).let { it[0] to it[1] }
        geste(MotionEvent.ACTION_UP, d, ex, ey, 0f, outil, boutons)
    }

    private fun tour(x: Float, y: Float, rx: Float, ry: Float) =
        (0..48).map { val a = 2 * PI * it / 48; (x + rx * cos(a)).toFloat() to (y + ry * sin(a)).toFloat() }

    private fun choisis() = e.choix!!.octets().let { v -> v.count { it.toInt() != 0 } * 100f / v.size }
    private fun copie() = e.image().copy(e.photo!!.config!!, false)

    suspend fun jouer() {
        check(!e.modifie) { "photo modifiée pas enregistrée" }
        val doigt = MotionEvent.TOOL_TYPE_FINGER
        val stylet = MotionEvent.TOOL_TYPE_STYLUS
        val m = ActivityManager.MemoryInfo().also { c.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
        noter("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}")
        noter("${if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL else Build.HARDWARE}, ${Runtime.getRuntime().availableProcessors()} cœurs, " +
            "%.1f Go, ${Build.SUPPORTED_ABIS[0]}".format(m.totalMem / 1e9))

        val fichier = File(c.cacheDir, "banc.jpg")
        c.assets.open("banc.jpg").use { i -> fichier.outputStream().use { i.copyTo(it) } }
        mesurer("Ouvrir") { e.ouvrir(Uri.fromFile(fichier)) }
        mesurer("Onglet IA, regarder") { e.onglet = Onglet.IA }
        e.retirer = false
        val depart = copie()

        e.outil = Outil.TOUCHER
        mesurer("Toucher le voilier") { trait(listOf(0.44f to 0.55f), doigt, 80) }
        mesurer("Ajouter la coque") { trait(listOf(0.425f to 0.645f), doigt, 80) }
        verifier("voilier choisi (%.1f %%)".format(choisis()), choisis() in 1.6f..3f)
        mesurer("Annuler 2 fois") { e.annuler(); e.annuler() }
        verifier("choix vide", !e.aChoix)

        e.outil = Outil.ENTOURER
        mesurer("Entourer (stylet)") { trait(tour(0.44f, 0.46f, 0.09f, 0.26f), stylet, 1800) }
        verifier("voilier choisi (%.1f %%)".format(choisis()), choisis() in 1f..4f)

        e.outil = Outil.PINCEAU
        val avant = choisis()
        mesurer("Peindre le reflet") { trait((0..40).map { 0.385f + 0.11f * it / 40 to 0.70f }, stylet, 1200) }
        val apres = choisis()
        verifier("pinceau ajoute (%.1f %%)".format(apres), apres > avant)
        mesurer("Bouton du stylet") { trait((0..20).map { 0.47f + 0.02f * it / 20 to 0.72f }, stylet, 700, MotionEvent.BUTTON_STYLUS_PRIMARY) }
        verifier("bouton retire (%.1f %%)".format(choisis()), choisis() < apres)
        mesurer("Annuler") { e.annuler() }

        mesurer("Effacer") { e.effacer() }
        verifier("photo changée", !copie().sameAs(depart))
        val efface = copie()
        mesurer("Annuler") { e.annuler() }
        verifier("photo d'avant retrouvée", copie().sameAs(depart))
        mesurer("Rétablir") { e.retablir() }
        verifier("effacement retrouvé", copie().sameAs(efface))

        mesurer("Effacer un bateau (chaud)") {
            e.outil = Outil.ENTOURER
            trait(tour(0.257f, 0.134f, 0.015f, 0.016f), stylet, 600)
            while (e.occupe != null) delay(30)
            e.effacer()
        }
        e.outil = Outil.TEXTE
        mesurer("Poser un texte") {
            trait(listOf(0.5f to 0.3f), doigt, 80)
            for (i in 1.."Vacances en mer".length) { e.texteMis = e.texteMis!!.copy(texte = "Vacances en mer".take(i)); delay(60) }
            trait((0..20).map { 0.5f to 0.3f + 0.25f * it / 20 }, doigt, 800)
        }
        verifier("texte déplacé (%.2f)".format(e.texteMis!!.y / e.photo!!.height), e.texteMis!!.y / e.photo!!.height in 0.5f..0.6f)
        val sansTexte = copie()
        e.poserTexte()
        verifier("texte posé", !copie().sameAs(sansTexte) && e.texteMis == null)
        e.annuler()
        verifier("texte annulé", copie().sameAs(sansTexte))
        e.retablir()
        e.outil = Outil.TOUCHER

        e.onglet = Onglet.DESSIN
        val sansDessin = copie()
        for (b in pixane.coeur.Brosse.entries) {
            e.crayons.brosse = b
            e.crayons.couleur = 0xC62828 + b.ordinal * 0x1B17
            val y = 0.06f + 0.085f * b.ordinal
            mesurer("Dessiner " + b.name.lowercase()) { trait((0..40).map { 0.05f + 0.35f * it / 40 to y + 0.02f * sin(it / 5f) }, stylet, 500) }
        }
        val dessine = copie()
        verifier("dessin fait", !dessine.sameAs(sansDessin))
        e.crayons.gomme = true
        mesurer("Gomme") { trait((0..20).map { 0.2f to 0.03f + 0.9f * it / 20 }, stylet, 500) }
        val gomme = copie()
        verifier("gommé", !gomme.sameAs(dessine))
        e.crayons.gomme = false
        mesurer("Bouton du stylet") { trait((0..20).map { 0.3f to 0.03f + 0.9f * it / 20 }, stylet, 500, MotionEvent.BUTTON_STYLUS_PRIMARY) }
        verifier("bouton gomme", !copie().sameAs(gomme))
        e.annuler()
        verifier("annuler rend le trait", copie().sameAs(gomme))
        repeat(12) { e.annuler() }
        verifier("tout annulé : photo intacte", copie().sameAs(sansDessin))
        repeat(12) { e.retablir() }
        verifier("tout rétabli", copie().sameAs(gomme))
        val souris = MotionEvent.TOOL_TYPE_MOUSE
        val place = t.versEcran(0f, 0f)
        fun bouge() = t.versEcran(0f, 0f).let { it[0] - place[0] > 50 }
        mesurer("Bouton du milieu") { trait((0..10).map { 0.4f to 0.4f } + (0.6f to 0.4f), souris, 300, MotionEvent.BUTTON_TERTIARY) }
        verifier("milieu déplace sans dessiner", bouge() && copie().sameAs(gomme))
        e.ajuster++
        delay(200)
        mesurer("Espace tenu") { e.espace = true; trait(listOf(0.4f to 0.4f, 0.6f to 0.4f), souris, 300); e.espace = false }
        verifier("espace déplace sans dessiner", bouge() && copie().sameAs(gomme))
        e.ajuster++
        delay(200)
        mesurer("Clic droit") { trait((0..20).map { 0.25f to 0.03f + 0.9f * it / 20 }, souris, 400, MotionEvent.BUTTON_SECONDARY) }
        verifier("clic droit gomme", !copie().sameAs(gomme))
        e.annuler()
        verifier("gomme annulée", copie().sameAs(gomme))
        e.effacerDessin()
        verifier("dessin effacé", !copie().sameAs(gomme))
        e.annuler()
        verifier("dessin retrouvé", copie().sameAs(gomme))
        e.onglet = Onglet.IA

        val l = e.photo!!.width
        mesurer("Upscale x2") { e.agrandir(2) }
        verifier("${e.photo!!.width} × ${e.photo!!.height}", e.photo!!.width == 2 * l)
        mesurer("Enregistrer") { e.enregistrer(false) }
        if (Build.VERSION.SDK_INT >= 29) noter("chaleur : ${c.getSystemService(PowerManager::class.java).currentThermalStatus} (0 = normale, 6 = arrêt)")
        noter("--- détail\n" + e.mesures())
        noter(if (erreurs == 0) "FINI : 0 erreur" else "FINI : $erreurs ERREUR(S)")
        File(c.filesDir, "banc.txt").writeText(lignes.joinToString("\n"))
    }
}
