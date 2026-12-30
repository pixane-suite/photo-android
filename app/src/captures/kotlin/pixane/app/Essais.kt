package pixane.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.PixelCopy
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Provisoire (version d'essai seulement) : bouton « Capture » qui photographie l'application, puis la laisse annoter
 * (cadre, rond, flèche, trait, numéro, texte) avec une remarque. Images : dans la Galerie,
 * album « Pixane captures ».
 */
@Composable
fun Essais(contenu: @Composable () -> Unit) {
    val activite = LocalContext.current as Activity
    var image by remember { mutableStateOf<Bitmap?>(null) }
    var attente by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        contenu()
        val b = image
        if (attente) LaunchedEffect(Unit) {
            repeat(3) { withFrameNanos { } } // le temps que le bouton disparaisse de l'image
            photographier(activite) { image = it; attente = false }
        } else if (b == null) Box(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 52.dp)) {
            Pastille("Capture", true) { attente = true }
        } else Annoter(b) { image = null }
    }
}

private fun photographier(a: Activity, f: (Bitmap?) -> Unit) {
    val v = a.window.decorView
    val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
    PixelCopy.request(a.window, b, { f(if (it == PixelCopy.SUCCESS) b else null); if (it != PixelCopy.SUCCESS) Toast.makeText(a, "Capture ratée ($it)", Toast.LENGTH_LONG).show() }, Handler(Looper.getMainLooper()))
}

private enum class Genre(val nom: String) { CADRE("Cadre"), ROND("Rond"), FLECHE("Flèche"), TRAIT("Trait"), NUMERO("Numéro"), TEXTE("Texte") }

/** Points en pixels de la capture. */
private class Annotation(val genre: Genre, val points: List<Offset>, val couleur: Int, val texte: String = "")

private val COULEURS = listOf(0xFFFF2D55.toInt(), 0xFFFFC400.toInt(), 0xFF2ECC71.toInt(), 0xFF2F9BFF.toInt(), Color.WHITE)

private fun dessiner(c: Canvas, f: Annotation, e: Float) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 5 * e; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        color = f.couleur; setShadowLayer(3 * e, 0f, 0f, Color.BLACK)
    }
    val a = f.points.first()
    val z = f.points.last()
    val r = RectF(min(a.x, z.x), min(a.y, z.y), max(a.x, z.x), max(a.y, z.y))
    when (f.genre) {
        Genre.CADRE -> c.drawRoundRect(r, 6 * e, 6 * e, p)
        Genre.ROND -> c.drawOval(r, p)
        Genre.TRAIT -> c.drawPath(Path().apply { moveTo(a.x, a.y); f.points.forEach { lineTo(it.x, it.y) } }, p)
        Genre.FLECHE -> {
            c.drawLine(a.x, a.y, z.x, z.y, p)
            val angle = atan2(z.y - a.y, z.x - a.x)
            for (d in listOf(-0.45f, 0.45f)) c.drawLine(z.x, z.y, z.x - 26 * e * cos(angle + d), z.y - 26 * e * sin(angle + d), p)
        }
        Genre.NUMERO -> {
            p.style = Paint.Style.FILL
            c.drawCircle(a.x, a.y, 18 * e, p)
            val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 22 * e; textAlign = Paint.Align.CENTER; isFakeBoldText = true; color = Color.BLACK }
            c.drawText(f.texte, a.x, a.y + 8 * e, t)
        }
        Genre.TEXTE -> {
            p.style = Paint.Style.FILL; p.textSize = 24 * e; p.isFakeBoldText = true
            f.texte.lines().forEachIndexed { i, l -> c.drawText(l, a.x, a.y + i * 29 * e, p) }
        }
    }
}

@Composable
private fun Annoter(b: Bitmap, fermer: () -> Unit) {
    val k = LocalCouleurs.current
    val c = LocalContext.current
    val e = c.resources.displayMetrics.density // épaisseurs : en pixels de la capture
    val formes = remember { mutableStateListOf<Annotation>() }
    var enCours by remember { mutableStateOf<Annotation?>(null) }
    var genre by remember { mutableStateOf(Genre.CADRE) }
    var couleur by remember { mutableIntStateOf(COULEURS[0]) }
    var taille by remember { mutableStateOf(IntSize(1, 1)) }
    var texteEn by remember { mutableStateOf<Offset?>(null) }
    var remarque by remember { mutableStateOf("") }
    val reglages = remember { c.getSharedPreferences("captures", android.content.Context.MODE_PRIVATE) }
    var mail by remember { mutableStateOf(reglages.getString("mail", null) ?: c.getString(R.string.mail_captures)) } // gardée sur la tablette seulement, jamais dans le code
    var demander by remember { mutableStateOf(false) }
    fun envoyer() {
        val f = enregistrer(c, b, formes, e, remarque) ?: return
        envoyerMail(c, f, mail, remarque)
        fermer()
    }
    BackHandler { fermer() }

    val echelle = min(taille.width / b.width.toFloat(), taille.height / b.height.toFloat())
    val x0 = (taille.width - b.width * echelle) / 2
    val y0 = (taille.height - b.height * echelle) / 2
    fun versCapture(o: Offset) = Offset(((o.x - x0) / echelle).coerceIn(0f, b.width.toFloat()), ((o.y - y0) / echelle).coerceIn(0f, b.height.toFloat()))

    Column(Modifier.fillMaxSize().background(k.fond).clickable(enabled = false) {}.safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            for (g in Genre.entries) Pastille(g.nom, genre == g) { genre = g }
            for (v in COULEURS) Box(
                Modifier.size(40.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(v))
                    .border(if (v == couleur) 4.dp else 1.dp, if (v == couleur) k.accent else k.bordure, CircleShape).clickable { couleur = v },
            )
            Pastille("Annuler", false, formes.isNotEmpty()) { formes.removeAt(formes.lastIndex) }
        }
        androidx.compose.foundation.Canvas(
            Modifier.weight(1f).fillMaxWidth().onSizeChanged { taille = it }.pointerInput(genre, couleur, taille) {
                awaitEachGesture {
                    val d = awaitFirstDown()
                    d.consume()
                    val depart = versCapture(d.position)
                    if (genre == Genre.TEXTE) { texteEn = depart; return@awaitEachGesture }
                    if (genre == Genre.NUMERO) {
                        formes.add(Annotation(genre, listOf(depart), couleur, "${formes.count { it.genre == Genre.NUMERO } + 1}"))
                        return@awaitEachGesture
                    }
                    var points = listOf(depart)
                    while (true) {
                        val m = awaitPointerEvent().changes.firstOrNull { it.id == d.id } ?: break
                        m.consume()
                        points = if (genre == Genre.TRAIT) points + versCapture(m.position) else listOf(depart, versCapture(m.position))
                        enCours = Annotation(genre, points, couleur)
                        if (!m.pressed) break
                    }
                    enCours = null
                    if (points.any { hypot(it.x - depart.x, it.y - depart.y) > 8 * e }) formes.add(Annotation(genre, points, couleur))
                }
            },
        ) {
            val liste = formes.toList() + listOfNotNull(enCours)
            drawIntoCanvas {
                val n = it.nativeCanvas
                n.save()
                n.translate(x0, y0)
                n.scale(echelle, echelle)
                n.drawBitmap(b, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                for (f in liste) dessiner(n, f, e)
                n.restore()
            }
        }
        Row(Modifier.fillMaxWidth().imePadding().padding(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            OutlinedTextField(remarque, { remarque = it }, Modifier.weight(1f), placeholder = { Text("Remarque (facultatif)") })
            Pastille("Abandonner", false, f = fermer)
            Pastille("Enregistrer", false) { if (enregistrer(c, b, formes, e, remarque) != null) fermer() }
            if (mail.isNotEmpty()) Pastille("Adresse", false) { demander = true }
            Pastille("Enregistrer et envoyer", true) { if (mail.isEmpty()) demander = true else envoyer() }
        }
    }

    if (demander) {
        var t by remember { mutableStateOf(mail) }
        val bonne = android.util.Patterns.EMAIL_ADDRESS.matcher(t.trim()).matches()
        AlertDialog(
            { demander = false },
            { TextButton({ mail = t.trim(); reglages.edit().putString("mail", mail).apply(); demander = false }, enabled = bonne) { Text("Garder") } },
            title = { Text("Envoyer les captures à") },
            text = { OutlinedTextField(t, { t = it }, singleLine = true, placeholder = { Text("adresse mail") }) },
        )
    }

    texteEn?.let { o ->
        var t by remember(o) { mutableStateOf("") }
        AlertDialog(
            { texteEn = null },
            { TextButton({ if (t.isNotBlank()) formes.add(Annotation(Genre.TEXTE, listOf(o), couleur, t)); texteEn = null }) { Text("Mettre") } },
            text = { OutlinedTextField(t, { t = it }, placeholder = { Text("Texte") }) },
        )
    }
}

/** Une image de plus dans la Galerie (« Pixane captures ») ; la remarque est écrite dessous, elle reste avec l'image. */
private fun enregistrer(c: android.content.Context, b: Bitmap, formes: List<Annotation>, e: Float, remarque: String): Uri? = try {
    val nom = "capture-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())
    val marge = (16 * e).toInt()
    val texte = remarque.trim().takeIf { it.isNotEmpty() }?.let {
        android.text.StaticLayout.Builder.obtain(it, 0, it.length, android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 20 * e }, b.width - 2 * marge).build()
    }
    val s = Bitmap.createBitmap(b.width, b.height + if (texte == null) 0 else texte.height + 2 * marge, Bitmap.Config.ARGB_8888)
    Canvas(s).let { n ->
        n.drawColor(Color.WHITE)
        n.drawBitmap(b, 0f, 0f, null)
        n.save(); n.clipRect(0, 0, b.width, b.height); formes.forEach { dessiner(n, it, e) }; n.restore()
        if (texte != null) { n.translate(marge.toFloat(), (b.height + marge).toFloat()); texte.draw(n) }
    }
    enregistrerPhoto(c, s, nom, true, DOSSIER).also { Toast.makeText(c, "Dans la Galerie, album « Pixane captures » : $nom", Toast.LENGTH_LONG).show() }
} catch (x: Exception) {
    Log.e("Pixane", "capture", x)
    Toast.makeText(c, "Pas enregistrée : ${x.message}", Toast.LENGTH_LONG).show()
    null
}

private const val DOSSIER = "Pictures/Pixane captures"

/** Ouvre l'application de mail, tout rempli : il reste à toucher « Envoyer » (aucun mot de passe dans Pixane). */
private fun envoyerMail(c: android.content.Context, uri: Uri, adresse: String, remarque: String) {
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_EMAIL, arrayOf(adresse))
        putExtra(Intent.EXTRA_SUBJECT, "Pixane Photo, essai : capture")
        putExtra(Intent.EXTRA_TEXT, remarque + "\n\n${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}")
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("capture", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        selector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")) // seulement les applications de mail
    }
    try { c.startActivity(i) } catch (_: ActivityNotFoundException) {
        Toast.makeText(c, "Aucune application de mail ici : la capture est dans la Galerie, album « Pixane captures ».", Toast.LENGTH_LONG).show()
    }
}
