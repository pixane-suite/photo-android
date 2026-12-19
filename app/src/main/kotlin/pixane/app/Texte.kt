package pixane.app

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Un texte posé sur la photo, encore modifiable ; mesures en points de la photo, (x, y) = son centre. */
data class TexteMis(
    val texte: String, val x: Float, val y: Float, val taille: Float, val couleur: Int = Color.WHITE, val police: Int = 0,
    val gras: Boolean = true, val italique: Boolean = false, val ombre: Boolean = true, val angle: Float = 0f,
)

/** Polices présentes sur toutes les tablettes Android : rien à livrer. */
val POLICES = listOf("Sans" to "sans-serif", "Serif" to "serif", "Condensed" to "sans-serif-condensed", "Mono" to "monospace", "Casual" to "casual", "Cursive" to "cursive")
private val ENCRES = listOf(Color.WHITE, Color.BLACK, 0xFFFFD27A.toInt(), 0xFFFF8A3D.toInt(), 0xFFE8366F.toInt(), 0xFF4F7CFF.toInt(), 0xFF2ECC71.toInt())

private fun pinceau(t: TexteMis) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
    val style = (if (t.gras) Typeface.BOLD else 0) or (if (t.italique) Typeface.ITALIC else 0)
    typeface = Typeface.create(POLICES[t.police].second, style)
    textSize = t.taille
    textAlign = Paint.Align.CENTER
    color = t.couleur
    if (t.ombre) setShadowLayer(t.taille * 0.08f, t.taille * 0.04f, t.taille * 0.05f, if (Color.luminance(t.couleur) > 0.2f) 0xB4000000.toInt() else 0xB4FFFFFF.toInt())
}

/** Largeur et hauteur du bloc, sans l'angle. */
private fun bloc(t: TexteMis, p: Paint): Pair<Float, Float> {
    val l = t.texte.lines()
    return l.maxOf { p.measureText(it) } to l.size * p.fontSpacing
}

/** Ce que le texte couvre sur la photo, ombre comprise. */
fun TexteMis.place(): RectF {
    val (l, h) = bloc(this, pinceau(this))
    val a = Math.toRadians(angle.toDouble())
    val c = abs(cos(a)).toFloat(); val s = abs(sin(a)).toFloat(); val m = taille * 0.5f
    val dx = (l * c + h * s) / 2 + m; val dy = (l * s + h * c) / 2 + m
    return RectF(x - dx, y - dy, x + dx, y + dy)
}

fun TexteMis.dessiner(c: Canvas) {
    val p = pinceau(this)
    val (_, h) = bloc(this, p)
    c.save()
    c.translate(x, y)
    c.rotate(angle)
    texte.lines().forEachIndexed { i, l -> c.drawText(l, 0f, -h / 2 - p.fontMetrics.top + i * p.fontSpacing, p) }
    c.restore()
}

@Composable
fun PanneauTexte(e: Etat) {
    val k = LocalCouleurs.current
    val t = e.texteMis ?: return
    val photo = e.photo ?: return
    OutlinedTextField(t.texte, { e.texteMis = t.copy(texte = it) }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.votre_texte)) })
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        POLICES.forEachIndexed { i, (nom, _) -> Pastille(nom, t.police == i) { e.texteMis = t.copy(police = i) } }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pastille(stringResource(R.string.gras), t.gras) { e.texteMis = t.copy(gras = !t.gras) }
        Pastille(stringResource(R.string.italique), t.italique) { e.texteMis = t.copy(italique = !t.italique) }
        Pastille(stringResource(R.string.ombre), t.ombre) { e.texteMis = t.copy(ombre = !t.ombre) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
        for (v in ENCRES) androidx.compose.foundation.layout.Box(
            Modifier.size(44.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(v))
                .border(if (v == t.couleur) 4.dp else 1.dp, if (v == t.couleur) k.accent else k.bordure, CircleShape)
                .clickable { e.texteMis = t.copy(couleur = v) },
        )
    }
    val grand = max(photo.width, photo.height)
    Text("${stringResource(R.string.taille)} : ${t.taille.toInt()} px", fontSize = 14.sp)
    Slider(t.taille, { e.texteMis = t.copy(taille = it) }, valueRange = grand / 100f..grand / 4f)
    Text("${stringResource(R.string.angle)} : ${t.angle.toInt()}°", fontSize = 14.sp)
    Slider(t.angle, { e.texteMis = t.copy(angle = if (abs(it) < 3) 0f else it) }, valueRange = -180f..180f)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pastille(stringResource(R.string.poser), true, t.texte.isNotBlank()) { e.poserTexte() }
        Pastille(stringResource(R.string.enlever), false) { e.texteMis = null }
    }
}
