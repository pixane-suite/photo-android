package pixane.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

/** Ce qui est lu d'un dessin gardé. */
class Lu(val photo: Bitmap, val papier: Int?, val calques: List<Calque>, val actif: Int, val photoVue: Boolean = true, val photoOpacite: Float = 1f)

/** Un dessin gardé, pour la liste. */
class Projet(val dossier: File, val vue: Bitmap?, val l: Int, val h: Int, val date: Long)

/**
 * Garde le travail tout seul, sur la tablette : un dossier par dessin, un petit fichier par carreau. Seuls les carreaux
 * changés sont réécrits. La liste (dessin.json) est remplacée d'un coup à la fin : arrêté au milieu, l'état d'avant reste entier.
 */
class Sauvegarde(c: Context) {
    private val racine = File(c.filesDir, "dessins")
    private val fil = Executors.newSingleThreadExecutor { r -> Thread(r, "sauvegarde").apply { priority = Thread.MIN_PRIORITY } }
    private val noms = HashMap<String, String>() // carreau déjà gardé -> son fichier
    private var photoGardee = -1
    private var photoNom = ""
    var dossier: File? = null; private set

    /** Le prochain travail sera un autre dessin. */
    fun oublier() { noms.clear(); photoGardee = -1; photoNom = ""; dossier = null }

    fun attendre() { fil.submit {}.get() }

    private fun cle(d: Dessin, n: Int) = "${d.marques[n]}-$n" // la marque change à chaque écriture, et n'est jamais reprise

    /** À appeler sur le fil de l'écran, entre deux traits : copie ce qui a changé, puis écrit ailleurs. */
    fun garder(photo: Bitmap, marquePhoto: Int, papier: Int?, calques: List<Calque>, actif: Int, photoVue: Boolean, photoOpacite: Float, rate: (Throwable) -> Unit) {
        val d = dossier ?: File(racine, "${System.currentTimeMillis()}").also { dossier = it }
        val aEcrire = ArrayList<Pair<String, Bitmap>>()
        val liste = JSONArray()
        for (c in calques) {
            val tuiles = JSONObject()
            for (n in c.dessin.pleins()) tuiles.put("$n", noms.getOrPut(cle(c.dessin, n)) {
                "c${cle(c.dessin, n)}.png".also { aEcrire.add(it to c.dessin.copieCarreau(n)) }
            })
            liste.put(JSONObject().put("numero", c.numero).put("visible", c.visible).put("opacite", c.opacite.toDouble()).put("melange", c.melange.name)
                .put("verrou", c.verrou).put("carreaux", tuiles))
        }
        if (papier == null && marquePhoto != photoGardee) {
            photoNom = "photo-${System.nanoTime()}.png"
            aEcrire.add(photoNom to photo.copy(Bitmap.Config.ARGB_8888, false))
            photoGardee = marquePhoto
        }
        val j = JSONObject().put("version", 1).put("l", photo.width).put("h", photo.height).put("actif", actif).put("calques", liste)
        if (!photoVue) j.put("photoCachee", true)
        if (photoOpacite < 1f) j.put("photoOpacite", photoOpacite.toDouble())
        if (papier != null) j.put("papier", papier) else j.put("photo", photoNom)
        fil.execute {
            try {
                d.mkdirs()
                for ((n, b) in aEcrire) File(d, n).outputStream().use { check(b.compress(Bitmap.CompressFormat.PNG, 100, it)) { n } }
                val r = minOf(480f / photo.width, 480f / photo.height)
                val vue = Bitmap.createBitmap(maxOf(1, (photo.width * r).toInt()), maxOf(1, (photo.height * r).toInt()), Bitmap.Config.ARGB_8888)
                Canvas(vue).apply { scale(r, r); drawColor(android.graphics.Color.WHITE); if (photoVue) drawBitmap(photo, 0f, 0f, voilePhoto(photoOpacite)); peindre(calques, this) }
                File(d, "vue.jpg").outputStream().use { vue.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                val neuf = File(d, "dessin.neuf")
                neuf.outputStream().use { it.write(j.toString().toByteArray()); it.fd.sync() }
                check(neuf.renameTo(File(d, "dessin.json"))) { "dessin.json" }
                // ce qui ne sert plus, seulement après
                val servent = HashSet<String>().apply {
                    for (i in 0 until liste.length()) liste.getJSONObject(i).getJSONObject("carreaux").let { t -> t.keys().forEach { add(t.getString(it)) } }
                    add("vue.jpg"); add("dessin.json"); add(j.optString("photo"))
                }
                d.listFiles()?.filter { it.name !in servent }?.forEach { it.delete() }
            } catch (e: Throwable) {
                Log.e("Pixane", "sauvegarde", e)
                rate(e)
            }
        }
    }

    /** Après un échec (plus de place) : tout sera réécrit la fois suivante. */
    fun recommencer() { noms.clear(); photoGardee = -1 }

    fun lire(d: File): Lu {
        val j = JSONObject(File(d, "dessin.json").readText())
        val l = j.getInt("l"); val h = j.getInt("h")
        val papier = if (j.has("papier")) j.getInt("papier") else null
        val o = BitmapFactory.Options().apply { inMutable = true; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val photo = if (papier != null) Bitmap.createBitmap(l, h, Bitmap.Config.ARGB_8888).apply { eraseColor(papier or (0xFF shl 24)) }
            else BitmapFactory.decodeFile(File(d, j.getString("photo")).path, o) ?: error("photo")
        val a = j.getJSONArray("calques")
        val calques = (0 until a.length()).map { i ->
            val x = a.getJSONObject(i); val t = x.getJSONObject("carreaux"); val dessin = Dessin(l, h)
            for (n in t.keys()) dessin.poser(n.toInt(), BitmapFactory.decodeFile(File(d, t.getString(n)).path, o) ?: error("carreau $n"))
            Calque(x.getInt("numero"), dessin, x.getBoolean("visible"), x.getDouble("opacite").toFloat(), Melange.entries.find { it.name == x.getString("melange") } ?: Melange.NORMAL, x.getBoolean("verrou"))
        }
        return Lu(photo, papier, calques, j.getInt("actif").coerceIn(calques.indices), !j.optBoolean("photoCachee"), j.optDouble("photoOpacite", 1.0).toFloat())
    }

    /** Le dessin lu devient le dessin en cours : la suite s'écrit dans son dossier. */
    fun reprendre(d: File, lu: Lu, marquePhoto: Int) {
        oublier()
        dossier = d
        val j = JSONObject(File(d, "dessin.json").readText())
        val a = j.getJSONArray("calques")
        lu.calques.forEachIndexed { i, c -> a.getJSONObject(i).getJSONObject("carreaux").let { t -> for (n in t.keys()) noms[cle(c.dessin, n.toInt())] = t.getString(n) } }
        photoGardee = marquePhoto
        photoNom = j.optString("photo")
    }

    fun liste(): List<Projet> = racine.listFiles { f -> File(f, "dessin.json").exists() }.orEmpty().mapNotNull { d ->
        try {
            val j = JSONObject(File(d, "dessin.json").readText())
            Projet(d, BitmapFactory.decodeFile(File(d, "vue.jpg").path), j.getInt("l"), j.getInt("h"), File(d, "dessin.json").lastModified())
        } catch (e: Exception) { Log.e("Pixane", "liste", e); null }
    }.sortedByDescending { it.date }

    fun supprimer(d: File) { if (d == dossier) oublier(); fil.execute { d.deleteRecursively() } }

    fun dupliquer(d: File) { fil.execute { d.copyRecursively(File(racine, "${System.currentTimeMillis()}")) } }
}

/** Les calques visibles, du dessous au dessus. */
fun peindre(calques: List<Calque>, c: Canvas, pres: Boolean = false) { for (x in calques) if (x.visible) x.dessin.dessiner(c, x.pinceau(), pres) }

@Composable
fun GrilleDessins(e: Etat, modifier: Modifier, ouvert: () -> Unit) {
    val k = LocalCouleurs.current
    var tour by remember { mutableIntStateOf(0) }
    var liste by remember { mutableStateOf<List<Projet>?>(null) }
    var retirer by remember { mutableStateOf<Projet?>(null) }
    LaunchedEffect(tour) { liste = withContext(Dispatchers.IO) { e.sauvegarde.attendre(); e.sauvegarde.liste() } }
    val l = liste ?: return
    if (l.isEmpty()) { Text(stringResource(R.string.aucun_dessin), color = k.discret); return }
    LazyVerticalGrid(GridCells.Adaptive(190.dp), modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(l, key = { it.dossier.name }) { p ->
            Column(Modifier.clip(RoundedCornerShape(12.dp)).background(k.panneau).clickable(e.occupe == null) { ouvert(); e.ouvrirDessin(p.dossier) }.padding(8.dp), Arrangement.spacedBy(4.dp)) {
                Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(8.dp)).background(k.canevas), Alignment.Center) {
                    p.vue?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(p.date)), fontSize = 13.sp, maxLines = 1)
                        Text("${p.l} × ${p.h}", fontSize = 12.sp, color = k.discret)
                    }
                    Bouton(Traces.copie, stringResource(R.string.c_dupliquer)) { e.sauvegarde.dupliquer(p.dossier); tour++ }
                    Bouton(Traces.poubelle, stringResource(R.string.supprimer)) { retirer = p }
                }
            }
        }
    }
    retirer?.let { p ->
        AlertDialog(
            { retirer = null }, { TextButton({ retirer = null; e.sauvegarde.supprimer(p.dossier); tour++ }) { Text(stringResource(R.string.supprimer)) } },
            dismissButton = { TextButton({ retirer = null }) { Text(stringResource(R.string.renoncer)) } },
            title = { Text(stringResource(R.string.supprimer_titre)) }, text = { Text(stringResource(R.string.supprimer_texte)) },
        )
    }
}

@Composable
fun FenetreDessins(e: Etat, fermer: () -> Unit) = Dialog(fermer, DialogProperties(usePlatformDefaultWidth = false)) {
    val k = LocalCouleurs.current
    Column(Modifier.fillMaxSize(0.88f).clip(RoundedCornerShape(20.dp)).background(k.fond).padding(20.dp), Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.mes_dessins), fontSize = 22.sp)
                Text(stringResource(R.string.mes_dessins_aide), fontSize = 13.sp, color = k.discret)
            }
            Pastille(stringResource(R.string.fermer), false) { fermer() }
        }
        GrilleDessins(e, Modifier.fillMaxWidth().weight(1f), fermer)
    }
}
