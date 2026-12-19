package pixane.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.util.Log
import android.view.MotionEvent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pixane.coeur.Brosse
import pixane.coeur.Crayon

/**
 * Pour filmer la démonstration du voilier (outils/demo/filmer.py), seulement compilé avec -Pdemo : rejoue dans la vraie
 * application les traits d'une liste (même format que banc/Tracer.kt). Jamais dans la version publiée.
 * Ordre : am broadcast -a pixane.demo --es f ciel --ei de 0 --ei a 20 --ei par 0   (par 0 : au stylet, à vitesse réelle)
 */
@Composable
fun BancEssai(e: Etat, toile: Toile?) {
    val c = LocalContext.current; val fil = rememberCoroutineScope()
    DisposableEffect(toile) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(x: Context, i: Intent) {
                val t = toile ?: return
                fil.launch {
                    try { jouer(c, e, t, i.getStringExtra("f")!!, i.getIntExtra("de", 0), i.getIntExtra("a", 0), i.getIntExtra("par", 0)) }
                    catch (x: Exception) { Log.e("PixaneDemo", "arrêt", x) }
                    Log.i("PixaneDemo", "fini ${i.getStringExtra("f")} ${i.getIntExtra("de", 0)} ${i.getIntExtra("a", 0)}.")
                }
            }
        }
        ContextCompat.registerReceiver(c, r, IntentFilter("pixane.demo"), ContextCompat.RECEIVER_EXPORTED)
        onDispose { c.unregisterReceiver(r) }
    }
}

private val listes = HashMap<String, List<String>>()

/** Le stylet, dessiné par-dessus la toile : on voit où le trait se pose. */
private class Stylet : Drawable() {
    var x = 0f; var y = 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    override fun draw(c: Canvas) {
        fun ligne(a: Float, b: Float, l: Float, t: Int) { p.strokeWidth = l; p.color = t; c.drawLine(x + a * 0.62f, y - a * 0.78f, x + b * 0.62f, y - b * 0.78f, p) }
        ligne(6f, 330f, 34f, 0xFFFFFFFF.toInt()); ligne(40f, 330f, 26f, 0xFF30343B.toInt()); ligne(6f, 34f, 9f, 0xFF30343B.toInt()); ligne(110f, 160f, 12f, 0xFF8A93A0.toInt())
    }
    override fun setAlpha(a: Int) {}
    override fun setColorFilter(f: ColorFilter?) {}
    @Deprecated("") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

private suspend fun jouer(c: Context, e: Etat, t: Toile, f: String, de: Int, a: Int, par: Int) {
    val l = listes.getOrPut(f) { withContext(Dispatchers.IO) { c.assets.open("$f.txt").bufferedReader().readLines().drop(1).filter { it.isNotBlank() } } }
    val stylet = Stylet().apply { setBounds(0, 0, t.width, t.height) }
    fun regler(m: List<String>) {
        val b = Brosse.valueOf(m[0]); if (e.crayons.brosse != b) e.crayons.brosse = b
        e.crayons.mettreTaille(m[1].toFloat()); e.crayons.mettreOpacite(m[2].toFloat()); e.crayons.couleur = m[5].toInt(16)
    }
    fun place(m: List<String>, i: Int) = t.versEcran(m[i].toFloat() / e.dessin.l, m[i + 1].toFloat() / e.dessin.h).also { stylet.x = it[0]; stylet.y = it[1]; stylet.invalidateSelf(); t.invalidate() }
    if (par < 40) t.overlay.add(stylet)
    if (par == 0) for (n in de until a) {
        val m = l[n].trim().split(' '); regler(m); place(m, 6); delay(140)
        val d = SystemClock.uptimeMillis()
        fun geste(action: Int, i: Int, pression: Float) {
            val q = place(m, i)
            val p = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_STYLUS }
            val k = MotionEvent.PointerCoords().apply { x = q[0]; y = q[1]; pressure = pression; size = 0.1f }
            MotionEvent.obtain(d, SystemClock.uptimeMillis(), action, 1, arrayOf(p), arrayOf(k), 0, 0, 1f, 1f, 0, 0, 0x4002, 0).let { t.dispatchTouchEvent(it); it.recycle() }
        }
        for (i in 6..m.size - 3 step 3) { geste(if (i == 6) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_MOVE, i, m[i + 2].toFloat()); delay(if (m.size > 60) 12 else 30) }
        geste(MotionEvent.ACTION_UP, m.size - 3, 0f)
    } else {
        var n = de
        while (n < a) {
            val t0 = SystemClock.uptimeMillis(); var k = 0; var m = emptyList<String>()
            while (n < a && k < par && (k == 0 || SystemClock.uptimeMillis() - t0 < if (par < 100) 14 else 150)) {
                m = l[n].trim().split(' ')
                val s = Crayon(e.dessin, Brosse.valueOf(m[0]).p, m[1].toFloat(), m[5].toInt(16), m[2].toFloat(), false, 0.3f, n + 1)
                for (i in 6..m.size - 3 step 3) s.point(m[i].toFloat(), m[i + 1].toFloat(), m[i + 2].toFloat(), m[3].toFloat(), m[4].toFloat())
                val avant = s.finir(); n++; k++
                if (n == a) e.traitFini(e.dessin, avant)
            }
            regler(m); place(m, m.size - 3); t.invalidate()
            withFrameNanos { }
        }
    }
    t.overlay.remove(stylet); t.invalidate()
}
