package pixane.app

import android.graphics.Bitmap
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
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
        for ((nom, tout) in listOf("Lancer les mesures" to true, "Dessin seulement" to false, "Calques et main" to false)) Pastille(nom, tout, !enCours && toile != null) {
            fil.launch {
                enCours = true
                resultat = ""
                try { Banc(c, e, toile!!, { etape = it }) { resultat = it }.jouer(tout, nom == "Calques et main") }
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

    /** Plusieurs pointeurs à la fois : (outil, x, y à l'écran). « i » : celui qui arrive ou s'en va. */
    private fun ensemble(action: Int, d: Long, quand: Long, i: Int, vararg q: Triple<Int, Float, Float>) {
        val p = Array(q.size) { n -> MotionEvent.PointerProperties().apply { id = n; toolType = q[n].first } }
        val c = Array(q.size) { n -> MotionEvent.PointerCoords().apply { x = q[n].second; y = q[n].third; pressure = 0.5f; size = 0.1f } }
        val m = MotionEvent.obtain(d, quand, action or (i shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), q.size, p, c, 0, 0, 1f, 1f, 0, 0, 0x4002, 0)
        t.dispatchTouchEvent(m)
        m.recycle()
    }

    /** Vu de près : le dessin rangé en carreaux doit être le même que d'une seule pièce (pas de trait coupé aux raccords). */
    private fun raccords() {
        val g = 600; val z = 8f
        val trait = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = 4f; color = 0xFF2E7D32.toInt() }
        fun motif(n: android.graphics.Canvas) { for (i in -3..6) { n.drawLine(i * 60f, 200f, i * 60f + 210f, 560f, trait); n.drawLine(200f, i * 60f, 560f, i * 60f + 150f, trait) } }
        val d = Dessin(g, g); d.peindre(0, 0, g, g) { motif(it) }
        val entier = Bitmap.createBitmap(g, g, Bitmap.Config.ARGB_8888).also { d.dessiner(android.graphics.Canvas(it), null) } // les mêmes points, d'une pièce
        val lisse = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
        fun vue(angle: Float, f: (android.graphics.Canvas) -> Unit) = Bitmap.createBitmap(900, 900, Bitmap.Config.ARGB_8888).also {
            android.graphics.Canvas(it).apply { drawColor(-1); translate(450f, 450f); rotate(angle); scale(z, z); translate(-256f, -256f); f(this) }
        }
        fun ecart(a: Bitmap, b: Bitmap): Int {
            val p = IntArray(900 * 900); val q = IntArray(900 * 900); a.getPixels(p, 0, 900, 0, 0, 900, 900); b.getPixels(q, 0, 900, 0, 0, 900, 900)
            fun de(i: Int) = maxOf(abs((p[i] shr 16 and 255) - (q[i] shr 16 and 255)), abs((p[i] and 255) - (q[i] and 255)))
            val pire = p.indices.maxByOrNull { de(it) }!!
            Log.i("PixaneBanc", "  pire point (${pire % 900}, ${pire / 900}), plus de 6 : ${p.indices.count { de(it) > 6 }}")
            return de(pire)
        }
        for (angle in listOf(0f, 17f)) {
            val juste = vue(angle) { it.drawBitmap(entier, 0f, 0f, lisse) }
            val avant = ecart(juste, vue(angle) { d.dessiner(it, lisse) }); val apres = ecart(juste, vue(angle) { d.dessiner(it, lisse, true) })
            verifier("carreaux raccordés de près, page à %.0f° (écart %d, avant %d)".format(angle, apres, avant), apres <= 6 && avant > 40)
        }
        // un carreau change : son voisin le sait
        val rouge = android.graphics.Paint().apply { color = 0xFFFF0000.toInt() }
        d.peindre(250, 250, 20, 20) { it.drawRect(250f, 250f, 270f, 270f, rouge) }; android.graphics.Canvas(entier).drawRect(250f, 250f, 270f, 270f, rouge)
        verifier("carreaux raccordés après un nouveau trait", ecart(vue(0f) { it.drawBitmap(entier, 0f, 0f, lisse) }, vue(0f) { d.dessiner(it, lisse, true) }) <= 6)
        val n = vue(0f) { d.dessiner(it, lisse, true) }; val t0 = SystemClock.elapsedRealtimeNanos()
        repeat(20) { android.graphics.Canvas(n).apply { scale(1.3f, 1.3f); d.dessiner(this, lisse, true) } }
        noter("  raccord : %.1f ms par image".format((SystemClock.elapsedRealtimeNanos() - t0) / 20e6))
    }

    /** Page tournée par le bouton, puis la main posée un instant : la rotation reste. */
    private suspend fun rotationGardee() {
        val l = e.photo!!.width; val h = e.photo!!.height
        mesurer("Tourner la page") { e.tourner(90f) }
        val (x, y) = t.versEcran(0.5f, 0.5f).let { it[0] to it[1] }
        val p = arrayOf(Triple(MotionEvent.TOOL_TYPE_FINGER, x, y), Triple(MotionEvent.TOOL_TYPE_FINGER, x + 150 * c.resources.displayMetrics.density, y))
        val d = SystemClock.uptimeMillis() + 60000
        ensemble(MotionEvent.ACTION_DOWN, d, d, 0, p[0]); ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 15, 1, *p)
        ensemble(MotionEvent.ACTION_POINTER_UP, d, d + 90, 1, *p); ensemble(MotionEvent.ACTION_UP, d, d + 100, 0, p[0])
        delay(400)
        verifier("page tournée par le bouton, puis la main : rotation gardée", e.photo!!.width == h && e.photo!!.height == l)
        e.annuler(); delay(400)
        verifier("le bouton Annuler défait toujours la rotation", e.photo!!.width == l)
        e.onglet = Onglet.DESSIN; e.outil = Outil.DESSIN; delay(100)
        // page redressée une fois, puis tournée : la touche suivante (main ou pointe) ne rejoue pas l'ancien redressement
        val deg = PI.toFloat() / 180
        fun pose(a: Float) = arrayOf(-1, 1).map { k -> Triple(MotionEvent.TOOL_TYPE_FINGER, x + k * 300 * cos(a), y + k * 300 * sin(a)) }.toTypedArray()
        suspend fun tourner(de: Float, vers: Float) {
            val q = SystemClock.uptimeMillis() + 120000
            ensemble(MotionEvent.ACTION_DOWN, q, q, 0, pose(de)[0]); ensemble(MotionEvent.ACTION_POINTER_DOWN, q, q + 20, 1, *pose(de))
            for (k in 1..30) ensemble(MotionEvent.ACTION_MOVE, q, q + 20 + k * 16L, 0, *pose(de + (vers - de) * k / 30))
            ensemble(MotionEvent.ACTION_POINTER_UP, q, q + 520, 1, *pose(vers)); ensemble(MotionEvent.ACTION_UP, q, q + 530, 0, pose(vers)[0])
            delay(400)
        }
        fun droite() = abs(t.vue()[3] - 90 * kotlin.math.round(t.vue()[3] / 90))
        tourner(0f, 20 * deg)
        verifier("deux doigts tournent la page (%.0f°)".format(droite()), droite() > 10)
        tourner(0f, -droite() * deg)
        verifier("page presque droite : elle se redresse (%.1f°)".format(droite()), droite() < 0.01f)
        tourner(0f, 30 * deg)
        val libre = t.vue()
        val u = SystemClock.uptimeMillis() + 180000
        ensemble(MotionEvent.ACTION_DOWN, u, u, 0, Triple(MotionEvent.TOOL_TYPE_STYLUS, x, y)); ensemble(MotionEvent.ACTION_CANCEL, u, u + 10, 0, Triple(MotionEvent.TOOL_TYPE_STYLUS, x, y))
        verifier("redressée, tournée, puis la pointe : rotation gardée (%.0f° puis %.0f°)".format(libre[3], t.vue()[3]), droite() > 15 && t.vue() == libre)
    }

    /** La main posée ne déplace pas la page ; deux doigts, si. Heures données aux gestes : pas besoin d'attendre. */
    private fun paume() {
        val doigt = MotionEvent.TOOL_TYPE_FINGER; val stylet = MotionEvent.TOOL_TYPE_STYLUS
        raccords()
        e.onglet = Onglet.DESSIN; e.outil = Outil.DESSIN
        val (x, y) = t.versEcran(0.5f, 0.5f).let { it[0] to it[1] }
        var d = SystemClock.uptimeMillis()
        ensemble(MotionEvent.ACTION_DOWN, d, d, 0, Triple(stylet, x, y)); ensemble(MotionEvent.ACTION_UP, d, d + 5, 0, Triple(stylet, x, y)) // un stylet a servi
        val image = copie(); val vue = t.vue()
        d += 5000 // longtemps après : la main arrive avant la pointe
        ensemble(MotionEvent.ACTION_DOWN, d, d, 0, Triple(doigt, x + 200, y + 200))
        for (k in 1..5) ensemble(MotionEvent.ACTION_MOVE, d, d + 20L * k, 0, Triple(doigt, x + 200 + 30 * k, y + 200))
        verifier("main posée seule : la page ne bouge pas", t.vue() == vue && copie().sameAs(image))
        ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 120, 1, Triple(doigt, x + 350, y + 200), Triple(stylet, x, y))
        for (k in 1..5) ensemble(MotionEvent.ACTION_MOVE, d, d + 120 + 20L * k, 0, Triple(doigt, x + 350 + 10 * k, y + 200), Triple(stylet, x + 20 * k, y))
        ensemble(MotionEvent.ACTION_POINTER_UP, d, d + 240, 1, Triple(doigt, x + 400, y + 200), Triple(stylet, x + 100, y))
        for (k in 1..5) ensemble(MotionEvent.ACTION_MOVE, d, d + 240 + 20L * k, 0, Triple(doigt, x + 400 + 30 * k, y + 200))
        ensemble(MotionEvent.ACTION_UP, d, d + 360, 0, Triple(doigt, x + 550, y + 200))
        verifier("le stylet dessine, la page reste", t.vue() == vue && !copie().sameAs(image))
        e.annuler()
        fun deux(ecart: Int, retard: Long, pas: Int) { // deux contacts qui glissent ensemble
            ensemble(MotionEvent.ACTION_DOWN, d, d, 0, Triple(doigt, x, y + 200)); ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + retard, 1, Triple(doigt, x, y + 200), Triple(doigt, x + ecart, y + 200))
            for (k in 1..5) ensemble(MotionEvent.ACTION_MOVE, d, d + retard + 20L * k, 0, Triple(doigt, x + pas * k, y + 200), Triple(doigt, x + ecart + pas * k, y + 200))
        }
        fun lever(ecart: Int) { ensemble(MotionEvent.ACTION_POINTER_UP, d, d + 1400, 1, Triple(doigt, x, y + 200), Triple(doigt, x + ecart, y + 200)); ensemble(MotionEvent.ACTION_UP, d, d + 1410, 0, Triple(doigt, x, y + 200)) }
        val loin = (200 * c.resources.displayMetrics.density).toInt()
        for ((quoi, g) in listOf("serrés" to Triple(loin / 4, 10L, 20), "posés l'un après l'autre" to Triple(loin, 600L, 20), "qui tremblent" to Triple(loin, 10L, 2))) {
            d += 5000; deux(g.first, g.second, g.third)
            verifier("contacts $quoi : la page ne bouge pas", t.vue() == vue)
            lever(g.first)
        }
        val reglages = Reglages(c)
        d += 5000; reglages[Reglages.Entree.IMAGE] = true; deux(loin, 10, 40)
        verifier("image bloquée : deux doigts ne la déplacent pas", t.vue() == vue)
        lever(loin); reglages[Reglages.Entree.IMAGE] = false
        d += 5000 // deux points écartés qui bougent, puis la pointe : la page revient
        deux(loin, 10, 40)
        val partie = t.vue() != vue
        ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 150, 2, Triple(doigt, x + 100, y + 200), Triple(doigt, x + 250, y + 200), Triple(stylet, x, y))
        verifier("deux points de la main, puis la pointe : page remise", partie && t.vue() == vue)
        ensemble(MotionEvent.ACTION_CANCEL, d, d + 160, 0, Triple(doigt, x + 100, y + 200), Triple(doigt, x + 250, y + 200), Triple(stylet, x, y))
        d += 5000
        deux(loin, 10, 40); lever(loin)
        verifier("deux doigts déplacent toujours (%.0f)".format(t.vue()[0] - vue[0]), t.vue()[0] - vue[0] > 100)
        d += 5000 // tourner : le centre et l'écart ne changent pas
        val avantTour = angle()
        fun tour(a: Float) = arrayOf(Triple(doigt, x - 300 * cos(a), y - 300 * sin(a)), Triple(doigt, x + 300 * cos(a), y + 300 * sin(a)))
        ensemble(MotionEvent.ACTION_DOWN, d, d, 0, tour(0f)[0])
        ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 20, 1, *tour(0f))
        for (k in 1..30) ensemble(MotionEvent.ACTION_MOVE, d, d + 20 + k * 16L, 0, *tour(k / 30f * PI.toFloat() / 6))
        ensemble(MotionEvent.ACTION_POINTER_UP, d, d + 520, 1, *tour(PI.toFloat() / 6))
        ensemble(MotionEvent.ACTION_UP, d, d + 530, 0, tour(PI.toFloat() / 6)[0])
        verifier("deux doigts tournent la page (%.0f°)".format(angle() - avantTour), angle() - avantTour in 15f..32f)
        verifier("dessin intact", copie().sameAs(image))
        // après une rotation voulue, la main ou la pointe qui se pose ne la défait pas
        fun main(k: Int) = arrayOf(Triple(doigt, x + 40 + 30 * k, y + 250), Triple(doigt, x + 340 + 30 * k, y + 250))
        fun tourner(vers: Float) { // les doigts restent posés
            d += 5000
            ensemble(MotionEvent.ACTION_DOWN, d, d, 0, tour(0f)[0]); ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 20, 1, *tour(0f))
            for (k in 1..30) ensemble(MotionEvent.ACTION_MOVE, d, d + 20 + k * 16L, 0, *tour(vers * k / 30))
        }
        val r = PI.toFloat() / 6
        for ((n, quoi) in listOf("la pointe arrive", "Android annonce la main", "la main se pose et bouge").withIndex()) {
            val a0 = angle()
            tourner(-r)
            val tournee = t.vue()
            when (n) {
                0 -> { ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 540, 2, *tour(-r), Triple(stylet, x, y)); ensemble(MotionEvent.ACTION_CANCEL, d, d + 560, 0, *tour(-r), Triple(stylet, x, y)) }
                1 -> ensemble(MotionEvent.ACTION_CANCEL, d, d + 540, 0, *tour(-r))
                else -> {
                    ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 1000, 2, *tour(-r), main(0)[0]); ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 1020, 3, *tour(-r), *main(0))
                    for (k in 1..5) ensemble(MotionEvent.ACTION_MOVE, d, d + 1020 + 20L * k, 0, *tour(-r), *main(k))
                    ensemble(MotionEvent.ACTION_CANCEL, d, d + 1200, 0, *tour(-r), *main(5))
                }
            }
            verifier("rotation gardée quand $quoi (%.0f°)".format(angle() - a0), abs(angle() - a0) > 15 && t.vue().zip(tournee).all { (p, q) -> abs(p - q) < 0.5f })
        }
        tourner(-r); ensemble(MotionEvent.ACTION_POINTER_UP, d, d + 520, 1, *tour(-r)); ensemble(MotionEvent.ACTION_UP, d, d + 530, 0, tour(-r)[0])
        val posee = t.vue() // doigts levés, puis la main : la page revient comme après la rotation, pas avant
        d += 5000
        ensemble(MotionEvent.ACTION_DOWN, d, d, 0, main(0)[0]); ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 20, 1, *main(0))
        for (k in 1..5) ensemble(MotionEvent.ACTION_MOVE, d, d + 20 + 20L * k, 0, *main(k))
        val glissee = t.vue() != posee
        ensemble(MotionEvent.ACTION_CANCEL, d, d + 200, 0, *main(5))
        verifier("rotation finie, puis la main : rotation gardée", glissee && t.vue() == posee)
        // la main qui se pose et se relève vite n'annule pas la rotation de toute la page ; deux doigts annulent toujours un trait
        fun toucher(ecart: Float) { // deux contacts brefs
            d += 5000
            val p = arrayOf(Triple(doigt, x, y), Triple(doigt, x + ecart * c.resources.displayMetrics.density, y))
            ensemble(MotionEvent.ACTION_DOWN, d, d, 0, p[0]); ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 15, 1, *p)
            ensemble(MotionEvent.ACTION_POINTER_UP, d, d + 90, 1, *p); ensemble(MotionEvent.ACTION_UP, d, d + 100, 0, p[0])
        }
        val nette = copie()
        d += 5000; ensemble(MotionEvent.ACTION_DOWN, d, d, 0, Triple(stylet, x, y)); for (k in 1..5) ensemble(MotionEvent.ACTION_MOVE, d, d + 10L * k, 0, Triple(stylet, x + 30 * k, y)); ensemble(MotionEvent.ACTION_UP, d, d + 60, 0, Triple(stylet, x + 150, y))
        val tracee = !copie().sameAs(nette)
        toucher(25f); verifier("deux contacts collés : rien n'est annulé", tracee && !copie().sameAs(nette))
        toucher(150f); verifier("toucher à deux doigts : le trait est annulé", copie().sameAs(nette))
        // l'écran change de taille (une barre d'Android qui apparaît) : la page garde son angle et sa taille
        val haut = t.top; val bas = t.bottom; val feuille = Bitmap.createBitmap(t.width, t.height, Bitmap.Config.ARGB_8888)
        t.layout(t.left, haut, t.right, bas - 90); t.draw(android.graphics.Canvas(feuille))
        val petite = t.vue()
        t.layout(t.left, haut, t.right, bas); t.draw(android.graphics.Canvas(feuille))
        verifier("écran plus petit d'une barre : angle et taille gardés", petite[3] == posee[3] && petite[2] == posee[2] && t.vue().zip(posee).all { (p, q) -> abs(p - q) < 1f })
        // agrandir une page toute petite : deux doigts rapprochés qui s'écartent, comme sur la vraie tablette
        fun pincer(de: Float, vers: Float) {
            val dp = c.resources.displayMetrics.density
            fun a(r: Float) = arrayOf(Triple(doigt, x - r * dp / 2, y), Triple(doigt, x + r * dp / 2, y))
            d += 5000
            ensemble(MotionEvent.ACTION_DOWN, d, d, 0, a(de)[0]); ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 20, 1, *a(de))
            for (k in 1..20) ensemble(MotionEvent.ACTION_MOVE, d, d + 20 + k * 16L, 0, *a(de + (vers - de) * k / 20))
            ensemble(MotionEvent.ACTION_POINTER_UP, d, d + 360, 1, *a(vers)); ensemble(MotionEvent.ACTION_UP, d, d + 370, 0, a(vers)[0])
        }
        val penche = angle()
        repeat(4) { pincer(400f, 100f) }
        val petit = t.vue()[2]
        pincer(80f, 300f)
        verifier("page toute petite : deux doigts rapprochés l'agrandissent (×%.1f)".format(t.vue()[2] / petit), t.vue()[2] / petit > 1.8f)
        verifier("zoomer ne tourne pas la page (%.2f°)".format(angle() - penche), abs(angle() - penche) < 0.5f)
        // la page suit les doigts sans attendre ni sauter
        d += 5000
        val debut = angle(); var vuAvant = debut; var saut = 0f; var part = -1f
        ensemble(MotionEvent.ACTION_DOWN, d, d, 0, tour(0f)[0]); ensemble(MotionEvent.ACTION_POINTER_DOWN, d, d + 20, 1, *tour(0f))
        for (k in 1..60) {
            ensemble(MotionEvent.ACTION_MOVE, d, d + 20 + k * 16L, 0, *tour(-k * PI.toFloat() / 180))
            saut = maxOf(saut, abs(angle() - vuAvant)); if (part < 0 && abs(angle() - debut) > 0.2f) part = k.toFloat(); vuAvant = angle()
        }
        ensemble(MotionEvent.ACTION_POINTER_UP, d, d + 1000, 1, *tour(-PI.toFloat() / 3)); ensemble(MotionEvent.ACTION_UP, d, d + 1010, 0, tour(-PI.toFloat() / 3)[0])
        verifier("la page tourne dès %.0f°, sans saut (%.1f°)".format(part, saut), part in 1f..7f && saut < 1.6f)
        e.ajuster++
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
    private fun copie() = e.image().copy(e.photo!!.config!!, false).apply { setHasAlpha(false) } // toujours opaque : sameAs compare aussi cette marque

    /** Plusieurs doigts ; chaque image : la place de chaque doigt à l'écran. */
    private suspend fun doigts(images: List<List<Pair<Float, Float>>>, pause: Long) {
        val d = SystemClock.uptimeMillis()
        val n = images[0].size
        fun envoyer(action: Int, places: List<Pair<Float, Float>>) {
            val p = Array(places.size) { MotionEvent.PointerProperties().apply { id = it; toolType = MotionEvent.TOOL_TYPE_FINGER } }
            val q = Array(places.size) { MotionEvent.PointerCoords().apply { x = places[it].first; y = places[it].second; pressure = 0.5f; size = 0.1f } }
            val m = MotionEvent.obtain(d, SystemClock.uptimeMillis(), action, places.size, p, q, 0, 0, 1f, 1f, 0, 0, 0x1002, 0)
            t.dispatchTouchEvent(m); m.recycle()
        }
        for (k in 1..n) envoyer(if (k == 1) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_POINTER_DOWN or (k - 1 shl 8), images[0].take(k))
        for (i in images) { envoyer(MotionEvent.ACTION_MOVE, i); delay(pause) }
        for (k in n downTo 1) envoyer(if (k == 1) MotionEvent.ACTION_UP else MotionEvent.ACTION_POINTER_UP or (k - 1 shl 8), images.last().take(k))
    }

    private fun angle(): Float { val a = t.versEcran(0f, 0f); val b = t.versEcran(1f, 0f); return (atan2(b[1] - a[1], b[0] - a[0]) * 180 / PI).toFloat() }

    /** Les outils de l'onglet Photo, avec un trait de dessin qui doit suivre la photo. */
    private suspend fun photo(stylet: Int) {
        fun clair() = e.photo!!.reduite(64).let { b -> ImageBitmap(b).lire(0, 0, b.width, b.height).sumOf { (it shr 16 and 255) + (it shr 8 and 255) + (it and 255) } / (3f * b.width * b.height) }
        fun point(x: Float, y: Float) = e.image().getPixel((x * (e.photo!!.width - 1)).toInt(), (y * (e.photo!!.height - 1)).toInt())
        e.crayons.brosse = pixane.coeur.Brosse.FEUTRE
        e.crayons.couleur = 0xD9428C
        e.outil = Outil.DESSIN
        mesurer("Trait repère") { trait((0..10).map { 0.1f + 0.1f * it / 10 to 0.2f }, stylet, 200) }
        val depart = copie(); val l = e.photo!!.width; val h = e.photo!!.height
        fun rose(c: Int) = (c shr 16 and 255) > (c shr 8 and 255) + 70 && (c shr 16 and 255) > (c and 255) + 30 // le feutre laisse voir un peu la photo
        verifier("repère rose", rose(point(0.15f, 0.2f)))
        e.outil = Outil.LUMIERE
        val avant = clair()
        mesurer("Lumière, 12 réglages") { for (i in 1..12) { e.regler(pixane.coeur.Reglage(lumiere = i / 20f, nettete = 0.5f)); delay(16) }; delay(400) }
        verifier("montré sans toucher la photo", e.apercu != null && clair() == avant)
        mesurer("Appliquer la lumière") { e.valider() }
        verifier("plus clair (%.0f -> %.0f)".format(avant, clair()), clair() > avant + 15 && e.reglage.neutre)
        e.annuler()
        verifier("lumière annulée", copie().sameAs(depart))
        e.outil = Outil.FILTRE
        e.regler(FILTRES[8].second)
        mesurer("Filtre gardé en changeant d'outil") { e.outil = Outil.MAIN }
        verifier("noir et blanc, dessin en couleur", e.photo!!.getPixel(l / 2, h / 3).let { (it shr 16 and 255) == (it and 255) } && rose(point(0.15f, 0.2f)))
        e.annuler()
        verifier("filtre annulé", copie().sameAs(depart))
        mesurer("Tourner") { e.tourner(90f) }
        verifier("tournée, dessin avec", e.photo!!.width == h && e.photo!!.height == l && rose(point(0.8f, 0.15f)))
        mesurer("Tourner dans l'autre sens") { e.tourner(-90f) }
        verifier("revenue pareille", copie().sameAs(depart))
        mesurer("Miroir") { e.miroir(true) }
        verifier("retournée", rose(point(0.85f, 0.2f)))
        repeat(3) { e.annuler() }
        verifier("tout annulé", copie().sameAs(depart))
        e.outil = Outil.RECADRER
        delay(100)
        mesurer("Tirer un coin") { trait((0..10).map { 1f - 0.5f * it / 10 to 1f - 0.5f * it / 10 }, stylet, 300) }
        mesurer("Recadrer") { e.recadrer() }
        verifier("moitié (${e.photo!!.width} × ${e.photo!!.height})", kotlin.math.abs(e.photo!!.width - l / 2) < 8 && kotlin.math.abs(e.photo!!.height - h / 2) < 8 && rose(point(0.3f, 0.4f)))
        e.annuler()
        verifier("cadre annulé", copie().sameAs(depart))
        e.recadre = e.recadre!!.copy(angle = 6f)
        mesurer("Redresser") { e.recadrer() }
        verifier("couvre la page", listOf(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f).all { (x, y) -> e.photo!!.getPixel((x * (l - 1)).toInt(), (y * (h - 1)).toInt()) ushr 24 == 255 })
        e.annuler()
        e.outil = Outil.RETOUCHE
        e.tailleRetouche = 260f
        delay(100)
        mesurer("Source du tampon") { trait(listOf(0.44f to 0.5f), stylet, 50) }
        val modele = e.photo!!.getPixel((0.44f * l).toInt(), (0.5f * h).toInt())
        mesurer("Tampon") { trait((0..20).map { 0.75f to 0.5f + 0.1f * it / 20 }, stylet, 400) }
        val pose = e.photo!!.getPixel((0.75f * l).toInt(), (0.5f * h).toInt())
        verifier("copié (%06X -> %06X)".format(modele and 0xFFFFFF, pose and 0xFFFFFF), (0..16 step 8).all { kotlin.math.abs((pose shr it and 255) - (modele shr it and 255)) < 60 } && !copie().sameAs(depart))
        e.annuler()
        verifier("tampon annulé", copie().sameAs(depart))
        for (r in listOf(pixane.coeur.Retouche.FLOU, pixane.coeur.Retouche.NETTETE, pixane.coeur.Retouche.ECLAIRCIR, pixane.coeur.Retouche.ASSOMBRIR)) {
            e.retouche = r
            mesurer("Retouche ${r.name}") { trait((0..30).map { 0.3f + 0.3f * it / 30 to 0.6f }, stylet, 400) }
            verifier("photo changée", !copie().sameAs(depart))
            e.annuler()
        }
        verifier("retouches annulées", copie().sameAs(depart))
        e.retouche = pixane.coeur.Retouche.TAMPON
    }

    /** La main posée, la photo dans la liste des calques, le fond d'un calque et de la photo : essai court. */
    private suspend fun calquesEtMain(stylet: Int) {
        paume()
        e.crayons.brosse = pixane.coeur.Brosse.FEUTRE
        e.crayons.couleur = 0xD9428C
        mesurer("Trait") { trait((0..10).map { 0.1f + 0.3f * it / 10 to 0.2f }, stylet, 200) }
        val fini = copie()
        e.onglet = Onglet.DESSIN
        val couches = e.calques.size
        fun blanc(x: Float, y: Float) = e.image().getPixel((x * e.photo!!.width).toInt(), (y * e.photo!!.height).toInt()) == -1
        e.changerPhotoVue()
        verifier("photo cachée", !e.photoVue && blanc(0.02f, 0.02f) && !copie().sameAs(fini))
        e.sauver(); withContext(Dispatchers.IO) { e.sauvegarde.attendre() }
        mesurer("Rouvrir, photo cachée") { e.ouvrirDessin(e.sauvegarde.dossier!!) }
        verifier("toujours cachée", !e.photoVue && blanc(0.02f, 0.02f))
        e.changerPhotoVue()
        verifier("photo montrée", copie().sameAs(fini))
        // l'opacité : la photo, chaque calque, l'image pas encore posée
        fun ecran() = Bitmap.createBitmap(t.width, t.height, Bitmap.Config.ARGB_8888).also { t.draw(android.graphics.Canvas(it)) }
        fun clarte(x: Float, y: Float) = ecran().let { b -> val q = t.versEcran(x, y); b.getPixel(q[0].toInt(), q[1].toInt()).let { p -> ((p shr 16 and 255) + (p shr 8 and 255) + (p and 255)) / 3 } }
        val sombre = clarte(0.8f, 0.8f)
        e.photoOpaciteVue = 0.3f
        verifier("photo : le curseur se voit en glissant ($sombre, ${clarte(0.8f, 0.8f)})", clarte(0.8f, 0.8f) > sombre + 80)
        e.garderPhotoOpacite()
        val pale = copie()
        verifier("photo pâle dans l'image finale", e.photoOpacite == 0.3f && !pale.sameAs(fini))
        e.sauver(); withContext(Dispatchers.IO) { e.sauvegarde.attendre() }
        e.ouvrirDessin(e.sauvegarde.dossier!!); while (e.occupe != null) delay(20)
        verifier("opacité de la photo retrouvée", abs(e.photoOpacite - 0.3f) < 0.001f && copie().sameAs(pale))
        mesurer("Photo pâle en calque") { e.photoEnCalque() }
        verifier("le calque garde l'opacité", abs(e.calques[0].opacite - 0.3f) < 0.001f)
        e.annuler()
        e.photoOpaciteVue = 1f; e.garderPhotoOpacite()
        verifier("photo de nouveau entière", copie().sameAs(fini))
        mesurer("Insérer une image") { e.insererImage(Uri.fromFile(File(c.cacheDir, "banc.jpg"))) }
        val avantOp = clarte(0.5f, 0.75f); val pris = e.flottant!!
        e.actif.let { n -> verifier("image avec son cadre, sur son calque", e.calques.size == couches + 1 && n > 0) }
        e.flottant = pris.copy(image = Bitmap.createBitmap(pris.image.width, pris.image.height, Bitmap.Config.ARGB_8888).apply { eraseColor(-1) })
        val blanche = clarte(0.5f, 0.75f)
        e.opaciteVue = 0.2f
        val faible = clarte(0.5f, 0.75f)
        verifier("image insérée : le curseur se voit ($avantOp, $blanche, $faible)", blanche > 240 && faible < blanche - 60)
        e.garderOpacite()
        verifier("elle garde son cadre", e.flottant != null && abs(clarte(0.5f, 0.75f) - faible) < 3)
        e.poserFlottant()
        verifier("posée : pareil", e.flottant == null && abs(clarte(0.5f, 0.75f) - faible) < 3)
        e.opaciteVue = 0.6f; e.garderOpacite()
        verifier("calque : l'opacité change encore", clarte(0.5f, 0.75f) > faible + 40)
        repeat(4) { e.annuler() }
        verifier("tout annulé", e.calques.size == couches && copie().sameAs(fini))
        e.supprimerPhoto()
        verifier("photo supprimée, calques gardés", e.papier != null && e.calques.size == couches && blanc(0.02f, 0.02f))
        e.annuler()
        verifier("photo revenue", e.papier == null && copie().sameAs(fini))
        mesurer("Photo en calque") { e.photoEnCalque() }
        verifier("même image, un calque de plus", e.calques.size == couches + 1 && e.actif == 0 && e.papier != null && copie().sameAs(fini))
        val numero = e.calques[0].numero
        mesurer("Regarder ce calque") { e.commencerFond(numero) }
        verifier("onglet IA, ce calque", e.onglet == Onglet.IA && e.cible == numero)
        mesurer("Choisir le sujet") { e.choisir(listOf(pixane.coeur.Point(0.44f, 0.55f, 1)), false) }
        verifier("sujet choisi", e.aChoix)
        mesurer("Supprimer le fond (calque)") { e.supprimerFond() }
        fun plein() = e.calques[0].dessin.let { d -> d.lire(0, 0, d.l, d.h).count { it ushr 24 > 128 } / (d.l.toFloat() * d.h) }
        val reste = plein()
        verifier("fond parti, sujet gardé (%.0f %%)".format(reste * 100), reste > 0.005f && reste < 0.95f && e.onglet == Onglet.DESSIN && !e.aChoix)
        e.annuler()
        verifier("fond revenu", copie().sameAs(fini))
        e.annuler() // le choix
        e.annuler()
        verifier("photo de nouveau dessous", e.papier == null && e.calques.size == couches && copie().sameAs(fini))
        mesurer("Regarder la photo") { e.commencerFond(null) }
        mesurer("Choisir le sujet") { e.choisir(listOf(pixane.coeur.Point(0.44f, 0.55f, 1)), false) }
        mesurer("Supprimer le fond (photo)") { e.supprimerFond() }
        verifier("pareil depuis la photo (%.0f %%)".format(plein() * 100), e.papier != null && e.calques.size == couches + 1 && abs(plein() - reste) < 0.02f)
        e.annuler()
        verifier("tout revenu", e.papier == null && copie().sameAs(fini))
    }

    suspend fun jouer(tout: Boolean, court: Boolean = false) {
        val doigt = MotionEvent.TOOL_TYPE_FINGER
        val stylet = MotionEvent.TOOL_TYPE_STYLUS
        val m = ActivityManager.MemoryInfo().also { c.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
        noter("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}")
        noter("${if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL else Build.HARDWARE}, ${Runtime.getRuntime().availableProcessors()} cœurs, " +
            "%.1f Go, ${Build.SUPPORTED_ABIS[0]}".format(m.totalMem / 1e9))

        val fichier = File(c.cacheDir, "banc.jpg")
        c.assets.open("banc.jpg").use { i -> fichier.outputStream().use { i.copyTo(it) } }
        mesurer("Ouvrir") { e.ouvrir(Uri.fromFile(fichier)) }
        if (court) { rotationGardee(); calquesEtMain(stylet); noter(if (erreurs == 0) "FINI : 0 erreur" else "FINI : $erreurs ERREUR(S)"); return }
        photo(stylet)
        mesurer("Rouvrir la photo") { e.ouvrir(Uri.fromFile(fichier)) }
        if (tout) {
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

        }
        e.onglet = Onglet.DESSIN
        val sansDessin = copie()
        for (b in pixane.coeur.Brosse.entries) {
            e.crayons.brosse = b
            e.crayons.couleur = 0xC62828 + b.ordinal * 0x1B17
            val y = 0.05f + 0.065f * b.ordinal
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
        repeat(pixane.coeur.Brosse.entries.size + 1) { e.annuler() }
        verifier("tout annulé : photo intacte", copie().sameAs(sansDessin))
        repeat(pixane.coeur.Brosse.entries.size + 1) { e.retablir() }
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
        delay(700) // le stylet vient de servir : la paume ne doit rien annuler
        val w = t.width / 2f; val h = t.height / 2f
        mesurer("Toucher à 2 doigts") { doigts(listOf(listOf(w to h, w + 150 to h)), 60) }
        verifier("2 doigts annulent", !copie().sameAs(gomme))
        mesurer("Toucher à 3 doigts") { doigts(listOf(listOf(w to h, w + 150 to h, w + 300 to h)), 60) }
        verifier("3 doigts rétablissent", copie().sameAs(gomme))
        mesurer("Tourner la page") { doigts((0..30).map { val a = it / 30f * PI.toFloat() / 6; listOf(w - 300 * cos(a) to h - 300 * sin(a), w + 300 * cos(a) to h + 300 * sin(a)) }, 16) }
        verifier("page tournée (%.0f°)".format(angle()), angle() in 15f..32f && copie().sameAs(gomme))
        e.crayons.brosse = pixane.coeur.Brosse.STYLO
        mesurer("Dessiner page tournée") { trait(listOf(0.5f to 0.5f, 0.6f to 0.5f, 0.7f to 0.5f), stylet, 300) }
        val l0 = e.photo!!.width; val h0 = e.photo!!.height
        verifier("trait au bon endroit", e.dessin.lire((0.6f * l0).toInt(), h0 / 2 - 2, 1, 5).any { it ushr 24 > 100 })
        e.annuler()
        e.ajuster++
        delay(200)
        verifier("page redressée", angle() == 0f)
        val reglages = Reglages(c); val avantBlocage = reglages[Reglages.Entree.PAGE]
        reglages[Reglages.Entree.PAGE] = true
        val coin = t.versEcran(0f, 0f)
        doigts((0..30).map { val a = it / 30f * PI.toFloat() / 6; val r = 300 + 3 * it; listOf(w - r * cos(a) to h - r * sin(a), w + r * cos(a) to h + r * sin(a)) }, 16)
        verifier("rotation de la page bloquée, zoom gardé", angle() == 0f && t.versEcran(0f, 0f).let { abs(it[0] - coin[0]) > 20 })
        reglages[Reglages.Entree.PAGE] = avantBlocage
        e.ajuster++
        delay(200)
        // remplir, formes, symétrie, estompe, sélection, crayon personnel : sur un calque à part, retiré ensuite
        val avantOutils = copie()
        e.ajouterCalque()
        val l1 = e.photo!!.width; val h1 = e.photo!!.height
        fun peint(x: Float, y: Float) = e.dessin.lire((x * l1).toInt(), (y * h1).toInt(), 1, 1)[0] ushr 24 > 60
        e.crayons.brosse = pixane.coeur.Brosse.STYLO
        e.crayons.couleur = 0xFFC928
        e.outil = Outil.FORME
        e.crayons.forme = Forme.RECTANGLE
        mesurer("Forme : rectangle") { trait(listOf(0.6f to 0.5f, 0.7f to 0.6f, 0.8f to 0.7f), stylet, 200) }
        verifier("4 côtés", peint(0.6f, 0.6f) && peint(0.8f, 0.6f) && peint(0.7f, 0.5f) && peint(0.7f, 0.7f) && !peint(0.7f, 0.6f))
        e.outil = Outil.REMPLIR
        e.crayons.tolerance = 160
        mesurer("Remplir") { trait(listOf(0.65f to 0.66f), stylet, 50) } // sous le texte du banc complet : sur une lettre, seule la lettre se remplit
        fun part(x0: Float, y0: Float, x1: Float, y1: Float) = e.dessin.lire((x0 * l1).toInt(), (y0 * h1).toInt(), ((x1 - x0) * l1).toInt(), ((y1 - y0) * h1).toInt()).let { p -> p.count { it ushr 24 > 60 } * 100f / p.size }
        val dedans = part(0.61f, 0.52f, 0.79f, 0.68f); val dehors = part(0.5f, 0.5f, 0.59f, 0.7f)
        verifier("rempli : %.2f %% dedans, %.2f %% dehors".format(dedans, dehors), dedans > (if (tout) 80 else 98) && dehors == 0f) // banc complet : les lettres blanches restent
        e.outil = Outil.ESTOMPE
        mesurer("Estompe") { trait((0..20).map { 0.75f + 0.1f * it / 20 to 0.55f }, stylet, 300) }
        verifier("couleur étalée", e.dessin.lire((0.815f * l1).toInt(), (0.55f * h1).toInt(), 1, 1)[0] ushr 24 > 20)
        e.outil = Outil.SELECTION
        mesurer("Entourer") { trait(tour(0.7f, 0.6f, 0.18f, 0.16f), stylet, 500) }
        verifier("morceau pris", e.flottant != null && !peint(0.65f, 0.66f))
        mesurer("Le déplacer") { trait((0..20).map { 0.7f - 0.4f * it / 20 to 0.6f }, stylet, 400) }
        e.poserFlottant()
        verifier("posé ailleurs", peint(0.25f, 0.66f) && !peint(0.65f, 0.66f))
        e.annuler()
        verifier("revenu d'un seul Annuler", peint(0.65f, 0.66f) && !peint(0.25f, 0.66f))
        e.outil = Outil.DESSIN
        e.crayons.symetrie = Symetrie.ROSACE
        mesurer("Rosace") { trait((0..20).map { 0.5f + 0.1f * it / 20 to 0.45f - 0.2f * it / 20 }, stylet, 400) }
        verifier("symétrie", peint(0.55f, 0.35f) && peint(0.45f, 0.35f) && peint(0.55f, 0.65f) && peint(0.45f, 0.65f))
        e.crayons.symetrie = Symetrie.AUCUNE
        // courbe à tirer, trait remis au propre, vraie gomme
        e.ajouterCalque()
        fun rienDePeint() = e.dessin.lire(0, 0, l1, h1).all { it ushr 24 == 0 }
        fun reste(x: Float, y: Float) = e.dessin.lire((x * l1).toInt(), (y * h1).toInt(), 1, 1)[0] ushr 24
        e.outil = Outil.FORME
        e.crayons.forme = Forme.COURBE
        mesurer("Courbe : la ligne") { trait(listOf(0.2f to 0.5f, 0.3f to 0.5f, 0.5f to 0.5f), stylet, 200) }
        verifier("courbe en attente, rien de peint", e.courbe != null && e.dessin.vide())
        mesurer("Courbe : tirer un point") { trait(listOf(0.3f to 0.5f, 0.3f to 0.45f, 0.3f to 0.4f), stylet, 200) }
        verifier("point tiré", e.courbe!!.p.let { abs(it[2] / l1 - 0.3f) < 0.01f && abs(it[3] / h1 - 0.4f) < 0.01f })
        trait(listOf(0.8f to 0.8f), stylet, 50)
        verifier("posée en touchant à côté", e.courbe == null && e.dessin.lire((0.3f * l1).toInt(), (0.4f * h1).toInt() - 3, 1, 7).any { it ushr 24 > 60 } && !peint(0.3f, 0.5f))
        e.annuler()
        verifier("un seul Annuler", rienDePeint())
        e.crayons.forme = Forme.LIGNE
        e.outil = Outil.DESSIN
        e.crayons.redresser = true
        e.crayons.mettreTaille(5f)
        val tremble = (0..40).map { 0.2f + 0.3f * it / 40 to 0.5f + 0.012f * sin(it / 2f) }
        mesurer("Trait tenu") { trait(tremble + List(40) { tremble.last() }, stylet, 2400) }
        val droit = (0..20).count { i -> val x = 0.21f + 0.28f * i / 20; val y = 0.5f + (tremble.last().second - 0.5f) * (x - 0.2f) / 0.3f; e.dessin.lire((x * l1).toInt(), (y * h1).toInt() - 3, 1, 7).any { it ushr 24 > 60 } }
        verifier("tenu : droit ($droit sur 21)", droit == 21)
        e.annuler()
        verifier("un seul Annuler", rienDePeint())
        mesurer("Trait pas tenu") { trait(tremble, stylet, 400) }
        val libre = (0..20).count { i -> val x = 0.21f + 0.28f * i / 20; val y = 0.5f + (tremble.last().second - 0.5f) * (x - 0.2f) / 0.3f; e.dessin.lire((x * l1).toInt(), (y * h1).toInt() - 3, 1, 7).any { it ushr 24 > 60 } }
        verifier("pas tenu : reste à main levée ($libre sur 21)", libre < 18)
        e.annuler()
        e.crayons.mettreTaille(20f)
        trait((0..20).map { 0.2f + 0.3f * it / 20 to 0.5f }, stylet, 200)
        e.crayons.gomme = true
        e.crayons.mettreOpacite(0.5f)
        trait((0..20).map { 0.3f to 0.45f + 0.1f * it / 20 }, stylet, 200)
        trait((0..80).map { 0.4f to 0.45f + 0.1f * (if (it / 20 % 2 == 0) it % 20 else 20 - it % 20) / 20 }, stylet, 800)
        verifier("gomme à 50 %% : reste %d après un passage, %d après quatre sans lever (sur 255)".format(reste(0.3f, 0.5f), reste(0.4f, 0.5f)), reste(0.3f, 0.5f) in 60..200 && reste(0.4f, 0.5f) < 40)
        e.crayons.mettreOpacite(1f)
        e.crayons.gomme = false
        e.crayons.mettreTaille(5f)
        e.supprimerCalque()
        e.crayons.regler(e.crayons.pointe.copy(grain = 0.9f, dur = 0.2f))
        e.crayons.garderPerso()
        verifier("crayon personnel", e.crayons.perso.size > 0 && e.crayons.pointe.grain == 0.9f && ReglagesDessin(c).let { it.perso.size == e.crayons.perso.size && it.pointe.grain in 0.89f..0.91f })
        e.crayons.supprimerPerso()
        for (m in e.crayons.modeles().filter { it.cle == "STYLO_NEON" || it.cle == "CRAYON_6B" }) e.crayons.choisir(m)
        verifier("modèles : tous ont un nom", e.crayons.modeles().all { it.numero > 0 || it.cle == it.brosse.name || it.cle in NOMS_MODELES })
        e.crayons.garderPerso()
        verifier("crayon gardé depuis un modèle", ReglagesDessin(c).let { r -> r.perso.last().origine == "STYLO_NEON" && r.perso.last().pointe.neon && r.dernier(pixane.coeur.Brosse.CRAYON).cle == "CRAYON_6B" })
        e.crayons.supprimerPerso()
        verifier("retour au modèle", e.crayons.cle == "STYLO_NEON")
        e.supprimerCalque()
        verifier("calque retiré", copie().sameAs(avantOutils))
        val unCalque = copie()
        e.ajouterCalque()
        e.crayons.brosse = pixane.coeur.Brosse.GOUACHE
        mesurer("Dessiner, 2e calque") { trait((0..30).map { 0.55f + 0.35f * it / 30 to 0.3f + 0.05f * sin(it / 4f) }, stylet, 400) }
        verifier("2 calques", e.calques.size == 2 && !copie().sameAs(unCalque))
        e.changerCalque(1) { it.copy(visible = false) }
        verifier("calque masqué", copie().sameAs(unCalque))
        mesurer("Dessiner sur un masqué") { trait(listOf(0.5f to 0.5f, 0.6f to 0.6f), stylet, 200) }
        verifier("rien dessiné : ${e.message}", copie().sameAs(unCalque))
        e.annuler()
        val plein = copie()
        e.changerCalque(1) { it.copy(opacite = 0.5f, melange = Melange.MULTIPLIER) }
        val melange = copie()
        verifier("opacité et mélange", !melange.sameAs(plein))
        e.fusionnerCalque()
        verifier("fusionné", e.calques.size == 1)
        e.annuler()
        verifier("fusion annulée", e.calques.size == 2 && copie().sameAs(melange))
        e.sauver()
        mesurer("Garder") { withContext(Dispatchers.IO) { e.sauvegarde.attendre() } }
        val garde = e.sauvegarde.dossier!!
        noter("  %d fichiers, %.1f Mo".format(garde.listFiles()!!.size, garde.listFiles()!!.sumOf { it.length() } / 1e6))
        mesurer("Petit trait, garder") { trait(listOf(0.8f to 0.8f, 0.85f to 0.8f), stylet, 100); e.sauver(); withContext(Dispatchers.IO) { e.sauvegarde.attendre() } }
        val fini = copie()
        mesurer("Rouvrir") { e.ouvrirDessin(garde) }
        verifier("rouvert pareil, 2 calques", e.calques.size == 2 && e.sauvegarde.dossier == garde && copie().sameAs(fini))
        e.effacerDessin()
        verifier("dessin effacé", !copie().sameAs(fini))
        e.annuler()
        verifier("dessin retrouvé", copie().sameAs(fini))
        if (tout) calquesEtMain(stylet)
        if (tout) {
        e.onglet = Onglet.IA

        val l = e.photo!!.width
        mesurer("Upscale x2") { e.agrandir(2) }
        verifier("${e.photo!!.width} × ${e.photo!!.height}", e.photo!!.width == 2 * l)
        }
        mesurer("Enregistrer") { e.enregistrer(false) }
        if (Build.VERSION.SDK_INT >= 29) noter("chaleur : ${c.getSystemService(PowerManager::class.java).currentThermalStatus} (0 = normale, 6 = arrêt)")
        noter("--- détail\n" + e.mesures())
        noter(if (erreurs == 0) "FINI : 0 erreur" else "FINI : $erreurs ERREUR(S)")
        File(c.filesDir, "banc.txt").writeText(lignes.joinToString("\n"))
    }
}
