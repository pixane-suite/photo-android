package pixane.app

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PointerIcon
import android.view.View
import pixane.coeur.Point
import pixane.coeur.Crayon
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * La photo, le choix et les gestes. Stylet : l'outil (la pression règle la largeur ; bouton ou gomme = retirer).
 * Souris : gauche = l'outil, droit = retirer, milieu ou espace = déplacer, molette = zoomer. Pavé tactile : deux doigts = déplacer,
 * pincer = zoomer. Chacun peut être éteint dans les Réglages.
 * Doigts : deux pour déplacer et zoomer. Un seul : toucher un objet et placer le texte, toujours ; dessiner, peindre et entourer,
 * tant qu'aucun stylet n'a servi, ensuite il déplace (la paume ne peint donc jamais).
 */
@SuppressLint("ViewConstructor")
class Toile(c: Context, private val e: Etat) : View(c) {
    private val dp = resources.displayMetrics.density
    private val reglages = Reglages(c)
    private var zoom = 1f
    private var dx = 0f
    private var dy = 0f
    private var mini = 1f
    private var ajusteVu = -1
    private var lv = 0
    private var hv = 0
    var accent = Color.WHITE
    var voirAvant = false
        set(v) { field = v; invalidate() }

    private val lisse = Paint(Paint.FILTER_BITMAP_FLAG)
    private val voile = Paint(Paint.FILTER_BITMAP_FLAG)
    private val trait = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2 * dp; pathEffect = DashPathEffect(floatArrayOf(8 * dp, 5 * dp), 0f)
    }
    private val rond = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 1.5f * dp; color = Color.WHITE; setShadowLayer(2 * dp, 0f, 0f, Color.BLACK)
    }
    private val peint = Paint().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = Color.BLACK }
    private val m = Matrix()

    init { e.zoomer = { f -> if (e.photo != null) zoomer(width / 2f, height / 2f, width / 2f, height / 2f, f) } }

    private var styletVu = false
    private var actif = -1 // le pointeur qui tient l'outil
    private var enlever = false
    private var px = 0f
    private var py = 0f
    private var largeur = 0f
    private var departX = 0f
    private var departY = 0f
    private var bouge = false
    private var crayon: Crayon? = null
    private var feuille: Dessin? = null // là où le trait en cours se dessine
    private var prend = false // pipette en cours
    private var graine = 0
    private val plein = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tour = Path()
    private val points = ArrayList<FloatArray>()
    private var survol: FloatArray? = null // stylet au-dessus de l'écran, sans le toucher
    private var gommeSurvol = false
    private var avantPeinture: ByteArray? = null
    private var deplace = false
    private var fx = 0f
    private var fy = 0f
    private var ecart = 0f
    private var nb = 0

    private fun versPhoto(x: Float, y: Float) = floatArrayOf((x - dx) / zoom, (y - dy) / zoom)

    /** Où se trouve à l'écran un point de la photo (0 à 1) : pour le banc d'essai. */
    fun versEcran(x: Float, y: Float) = e.photo!!.let { floatArrayOf(dx + x * it.width * zoom, dy + y * it.height * zoom) }

    private fun toute() {
        val b = e.photo ?: return
        val marge = 24 * dp
        mini = min((width - 2 * marge) / b.width, (height - 2 * marge) / b.height)
        zoom = mini
        dx = (width - b.width * zoom) / 2
        dy = (height - b.height * zoom) / 2
    }

    /** La photo ne peut pas sortir entièrement de l'écran. */
    private fun retenir() {
        val b = e.photo ?: return
        val bord = 80 * dp
        dx = dx.coerceIn(bord - b.width * zoom, max(bord - b.width * zoom, width - bord))
        dy = dy.coerceIn(bord - b.height * zoom, max(bord - b.height * zoom, height - bord))
    }

    override fun onDraw(c: Canvas) {
        val b = e.photo ?: return
        if (ajusteVu != e.ajuster || lv != width || hv != height) { ajusteVu = e.ajuster; lv = width; hv = height; toute() }
        val v = if (voirAvant) e.origine ?: b else b
        lisse.isFilterBitmap = zoom < 4 // très près : voir les vrais points
        m.setScale(b.width * zoom / v.width, b.height * zoom / v.height)
        m.postTranslate(dx, dy)
        c.drawBitmap(v, m, lisse)
        if (!voirAvant && (crayon != null || e.aDessin)) {
            c.save()
            c.translate(dx, dy)
            c.scale(zoom, zoom)
            c.clipRect(0, 0, b.width, b.height)
            e.dessin.dessiner(c, lisse)
            c.restore()
        }
        val k = e.choix
        if (k != null && !voirAvant && e.onglet == Onglet.IA && (e.aChoix || avantPeinture != null)) {
            voile.color = accent
            voile.alpha = 130
            m.setScale(b.width * zoom / k.width, b.height * zoom / k.height)
            m.postTranslate(dx, dy)
            c.drawBitmap(k, m, voile)
        }
        e.texteMis?.let {
            c.save()
            c.translate(dx, dy)
            c.scale(zoom, zoom)
            it.dessiner(c)
            val r = it.place()
            c.restore()
            trait.color = accent
            c.drawRect(dx + r.left * zoom, dy + r.top * zoom, dx + r.right * zoom, dy + r.bottom * zoom, trait)
        }
        if (!tour.isEmpty) { trait.color = accent; c.drawPath(tour, trait) }
        if (prend) {
            // la couleur prise, au-dessus du doigt ou de la pointe
            plein.color = e.crayons.couleur or (0xFF shl 24)
            c.drawCircle(px, py - 60 * dp, 28 * dp, plein)
            c.drawCircle(px, py - 60 * dp, 28 * dp, rond)
            c.drawCircle(px, py, 4 * dp, rond)
        }
        survol?.let {
            val r = when {
                e.outil == Outil.PINCEAU -> e.taille * dp / 2
                e.outil == Outil.DESSIN && !e.crayons.pipette -> max(2 * dp, e.crayons.points(e.dessin, e.crayons.gomme || gommeSurvol) * zoom / 2)
                else -> 5 * dp
            }
            c.drawCircle(it[0], it[1], r, rond)
        }
    }

    override fun onHoverEvent(ev: MotionEvent): Boolean {
        val s = souris(ev, 0)
        val fini = ev.actionMasked == MotionEvent.ACTION_HOVER_EXIT || (if (s) !permise(ev) else !stylet(ev.getToolType(0)))
        gommeSurvol = ev.getToolType(0) == MotionEvent.TOOL_TYPE_ERASER || ev.buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY != 0
        survol = if (fini) null else floatArrayOf(ev.x, ev.y)
        invalidate()
        return true
    }

    /** Souris ou pavé tactile (Android annonce le pavé comme un doigt qui tient une souris). */
    private fun souris(ev: MotionEvent, i: Int) = ev.getToolType(i).let { t -> !stylet(t) && (t == MotionEvent.TOOL_TYPE_MOUSE || ev.isFromSource(InputDevice.SOURCE_MOUSE)) }
    private fun pave(ev: MotionEvent) = ev.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER || ev.device?.supportsSource(InputDevice.SOURCE_TOUCHPAD) == true
    private fun permise(ev: MotionEvent) = reglages[if (pave(ev)) Reglages.Entree.PAVE else Reglages.Entree.SOURIS]

    /** Glisser à deux doigts, à plusieurs, ou pincer sur un pavé tactile (numéros d'Android 14). */
    private fun gestePave(ev: MotionEvent) = ev.classification in 3..5

    override fun onResolvePointerIcon(ev: MotionEvent, i: Int): PointerIcon? = when {
        e.photo == null || !souris(ev, i) || !permise(ev) -> super.onResolvePointerIcon(ev, i)
        e.espace || e.outil == Outil.MAIN -> PointerIcon.getSystemIcon(context, if (deplace) PointerIcon.TYPE_GRABBING else PointerIcon.TYPE_GRAB)
        e.outil == Outil.TEXTE -> super.onResolvePointerIcon(ev, i)
        else -> PointerIcon.getSystemIcon(context, PointerIcon.TYPE_CROSSHAIR)
    }

    private fun stylet(t: Int) = t == MotionEvent.TOOL_TYPE_STYLUS || t == MotionEvent.TOOL_TYPE_ERASER

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (e.photo == null) return false
        // certains stylets, bouton appuyé, envoient leurs propres numéros d'action
        val action = when (ev.actionMasked) {
            211 -> MotionEvent.ACTION_DOWN
            212 -> MotionEvent.ACTION_UP
            213 -> MotionEvent.ACTION_MOVE
            else -> ev.actionMasked
        }
        val i = ev.actionIndex
        if (action == MotionEvent.ACTION_DOWN && souris(ev, 0)) {
            if (!permise(ev)) return false
            if (gestePave(ev) || e.espace || ev.buttonState and MotionEvent.BUTTON_TERTIARY != 0) { commencerDeplacement(ev, -1); return true }
        }
        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val t = ev.getToolType(i)
                val tient = ev.findPointerIndex(actif)
                if (stylet(t)) {
                    styletVu = true
                    if (actif >= 0) lacher(false)
                    deplace = false
                    prendre(ev, i, t)
                } else if (tient >= 0 && stylet(ev.getToolType(tient))) {
                    // la paume pendant que le stylet travaille : ignorée
                } else if (action == MotionEvent.ACTION_DOWN && (souris(ev, i) || (!styletVu && reglages[Reglages.Entree.DOIGT]) || e.outil == Outil.TEXTE || e.outil == Outil.TOUCHER)) {
                    prendre(ev, i, t)
                } else {
                    if (actif >= 0) lacher(false) // un deuxième doigt : c'était pour zoomer
                    commencerDeplacement(ev, -1)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val k = ev.findPointerIndex(actif)
                if (k >= 0 && e.outil == Outil.TOUCHER && !stylet(ev.getToolType(k))) {
                    // un doigt qui glisse avec l'outil Toucher : déplacer la photo
                    if (hypot(ev.getX(k) - departX, ev.getY(k) - departY) > 10 * dp) { lacher(false); commencerDeplacement(ev, -1) }
                } else if (k >= 0 && (crayon != null || prend)) {
                    for (n in 0 until ev.historySize) dessiner(
                        ev.getHistoricalX(k, n), ev.getHistoricalY(k, n), ev.getHistoricalPressure(k, n), ev.getToolType(k),
                        ev.getHistoricalAxisValue(MotionEvent.AXIS_TILT, k, n), ev.getHistoricalAxisValue(MotionEvent.AXIS_ORIENTATION, k, n),
                    )
                    dessiner(ev, k)
                    crayon?.rafraichir() // une seule fois pour toutes les mesures reçues
                    invalidate()
                } else if (k >= 0) {
                    for (n in 0 until ev.historySize)
                        suivre(ev.getHistoricalX(k, n), ev.getHistoricalY(k, n), ev.getHistoricalPressure(k, n), ev.getToolType(k))
                    suivre(ev.getX(k), ev.getY(k), ev.getPressure(k), ev.getToolType(k))
                    invalidate()
                } else if (deplace) deplacer(ev)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (actif >= 0 && ev.getPointerId(i) == actif) lacher(ev.flags and MotionEvent.FLAG_CANCELED == 0)
                else if (deplace) { if (action == MotionEvent.ACTION_UP) deplace = false else commencerDeplacement(ev, i) }
            }
            MotionEvent.ACTION_CANCEL -> { if (actif >= 0) lacher(false); deplace = false }
        }
        return true
    }

    // ---------- déplacer et zoomer

    private fun centre(ev: MotionEvent, sans: Int) {
        fx = 0f; fy = 0f; nb = 0; ecart = 0f
        for (k in 0 until ev.pointerCount) if (k != sans) { fx += ev.getX(k); fy += ev.getY(k); nb++ }
        if (nb == 0) return
        fx /= nb; fy /= nb
        for (k in 0 until ev.pointerCount) if (k != sans) ecart += hypot(ev.getX(k) - fx, ev.getY(k) - fy)
    }

    private fun commencerDeplacement(ev: MotionEvent, sans: Int) { deplace = true; centre(ev, sans) }

    private fun zoomer(x: Float, y: Float, ax: Float, ay: Float, facteur: Float) {
        val z = (zoom * facteur).coerceIn(min(mini, 1f) * 0.5f, 24f)
        dx = x - (ax - dx) * z / zoom
        dy = y - (ay - dy) * z / zoom
        zoom = z
        retenir()
        invalidate()
    }

    private fun deplacer(ev: MotionEvent) {
        val ax = fx; val ay = fy; val ae = ecart; val an = nb
        centre(ev, -1)
        if (an == nb) zoomer(fx, fy, ax, ay, if (nb > 1 && ae > 10 * dp && ecart > 10 * dp) ecart / ae else 1f)
    }

    override fun onGenericMotionEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked != MotionEvent.ACTION_SCROLL || e.photo == null) return super.onGenericMotionEvent(ev)
        if (!permise(ev)) return true
        val v = ev.getAxisValue(MotionEvent.AXIS_VSCROLL); val h = ev.getAxisValue(MotionEvent.AXIS_HSCROLL)
        when {
            ev.metaState and KeyEvent.META_SHIFT_ON != 0 -> e.grossir(1.12f.pow(if (v != 0f) v else h))
            // pavé d'avant Android 14 : deux doigts déplacent, avec Ctrl ils zooment
            (pave(ev) || v == 0f) && ev.metaState and KeyEvent.META_CTRL_ON == 0 -> zoomer(ev.x - h * 48 * dp, ev.y + v * 48 * dp, ev.x, ev.y, 1f)
            else -> zoomer(ev.x, ev.y, ev.x, ev.y, 1.15f.pow(v.coerceIn(-4f, 4f)))
        }
        return true
    }

    // ---------- l'outil

    private fun prendre(ev: MotionEvent, i: Int, t: Int) {
        survol = null
        if (e.outil == Outil.MAIN) { commencerDeplacement(ev, -1); return }
        if (e.occupe != null) return
        actif = ev.getPointerId(i)
        requestUnbufferedDispatch(ev) // le trait suit la pointe au plus près
        val bouton = ev.buttonState and (MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_SECONDARY) != 0
        enlever = e.retirer || t == MotionEvent.TOOL_TYPE_ERASER || bouton
        px = ev.getX(i); py = ev.getY(i)
        departX = px; departY = py
        bouge = false
        largeur = 0f
        when (e.outil) {
            Outil.DESSIN -> {
                val efface = e.crayons.gomme || t == MotionEvent.TOOL_TYPE_ERASER || bouton
                if (e.crayons.pipette) prend = true
                else { feuille = e.dessin; crayon = e.crayons.crayon(e.dessin, efface, ++graine); e.enTrait = true }
                dessiner(ev, i)
                crayon?.rafraichir()
            }
            Outil.PINCEAU -> { avantPeinture = e.choix!!.octets(); suivre(px, py, ev.getPressure(i), t) }
            Outil.ENTOURER -> { tour.reset(); tour.moveTo(px, py); points.clear(); points.add(versPhoto(px, py)) }
            else -> {}
        }
        invalidate()
    }

    private fun dessiner(ev: MotionEvent, k: Int) =
        dessiner(ev.getX(k), ev.getY(k), ev.getPressure(k), ev.getToolType(k), ev.getAxisValue(MotionEvent.AXIS_TILT, k), ev.getAxisValue(MotionEvent.AXIS_ORIENTATION, k))

    /** Une mesure du stylet ; un doigt ou une souris n'ont pas de vraie pression. */
    private fun dessiner(x: Float, y: Float, pression: Float, t: Int, penche: Float, sens: Float) {
        px = x; py = y
        val p = versPhoto(x, y)
        val s = crayon
        if (s != null) {
            // tenu normalement (moins de 35° de la verticale) : droit ; presque couché (75°) : à plat
            val incline = if (stylet(t)) ((penche * 180 / PI.toFloat() - 35) / 40).coerceIn(0f, 1f) else 0f
            s.point(p[0], p[1], if (stylet(t)) pression else 0.6f, incline, sens - PI.toFloat() / 2)
        } else if (p[0] >= 0 && p[1] >= 0 && p[0] < e.dessin.l && p[1] < e.dessin.h) {
            val ix = p[0].toInt(); val iy = p[1].toInt()
            val d = e.dessin.lire(ix, iy, 1, 1)[0]; val f = e.photo!!.getPixel(ix, iy)
            val a = d ushr 24
            fun mel(n: Int) = (((d shr n and 255) * a + (f shr n and 255) * (255 - a) + 127) / 255) shl n
            e.crayons.couleur = mel(16) or mel(8) or mel(0)
        }
    }

    private fun suivre(x: Float, y: Float, pression: Float, t: Int) {
        if (hypot(x - departX, y - departY) > 10 * dp) bouge = true
        when (e.outil) {
            Outil.PINCEAU -> {
                val k = e.choix!!
                val r = k.width / e.photo!!.width.toFloat() / zoom
                val w = e.taille * dp * r * if (stylet(t)) 0.35f + 0.95f * pression.coerceIn(0f, 1f) else 1f
                largeur = if (largeur == 0f) w else largeur * 0.7f + w * 0.3f
                peint.strokeWidth = max(1f, largeur)
                peint.xfermode = if (enlever) PorterDuffXfermode(PorterDuff.Mode.CLEAR) else null
                // + 0,01 : un simple point se dessine aussi
                Canvas(k).drawLine((px - dx) * r, (py - dy) * r, (x - dx) * r + 0.01f, (y - dy) * r, peint)
            }
            Outil.ENTOURER -> { tour.lineTo(x, y); points.add(versPhoto(x, y)) }
            Outil.TEXTE -> if (bouge) e.texteMis?.let { e.texteMis = it.copy(x = it.x + (x - px) / zoom, y = it.y + (y - py) / zoom) }
            else -> {}
        }
        if (e.outil == Outil.TEXTE && !bouge) return // petit tremblement : on part du premier point
        px = x; py = y
    }

    private fun lacher(bon: Boolean) {
        actif = -1
        val s = crayon
        if (s != null || prend) { // même si l'on a changé d'outil entre-temps
            crayon = null
            e.enTrait = false
            if (s == null) { if (bon) e.crayons.pipette = false }
            else if (bon) e.traitFini(feuille!!, s.finir())
            else s.renoncer()
            prend = false
            invalidate()
            return
        }
        val b = e.photo!!
        val k = e.choix!!
        when (e.outil) {
            Outil.TOUCHER -> if (bon && !bouge) {
                val p = versPhoto(departX, departY)
                if (p[0] >= 0 && p[1] >= 0 && p[0] < b.width && p[1] < b.height)
                    e.choisir(listOf(Point(p[0] / b.width, p[1] / b.height, 1)), enlever)
            }
            Outil.ENTOURER -> { tour.reset(); if (bon && bouge) entourer(b, k) }
            Outil.PINCEAU -> {
                avantPeinture?.let { if (bon) e.garderChoix(it) else k.mettre(it) }
                avantPeinture = null
                e.choixPeint()
            }
            Outil.TEXTE -> if (bon && !bouge) {
                val p = versPhoto(departX, departY)
                val t = e.texteMis
                // toucher : mettre un texte, ou amener ici celui en cours
                if (p[0] in 0f..b.width.toFloat() && p[1] in 0f..b.height.toFloat())
                    e.texteMis = t?.copy(x = p[0], y = p[1]) ?: TexteMis("", p[0], p[1], max(b.width, b.height) / 16f)
            }
            Outil.DESSIN, Outil.MAIN -> {}
        }
        invalidate()
    }

    private fun entourer(b: Bitmap, k: Bitmap) {
        val l = b.width.toFloat()
        val h = b.height.toFloat()
        val x0 = points.minOf { it[0] }.coerceIn(0f, l); val x1 = points.maxOf { it[0] }.coerceIn(0f, l)
        val y0 = points.minOf { it[1] }.coerceIn(0f, h); val y1 = points.maxOf { it[1] }.coerceIn(0f, h)
        if (x1 - x0 < 4 || y1 - y0 < 4) return
        val plein = Bitmap.createBitmap(k.width, k.height, Bitmap.Config.ALPHA_8)
        val r = k.width / l
        val f = Path()
        points.forEachIndexed { i, p -> if (i == 0) f.moveTo(p[0] * r, p[1] * r) else f.lineTo(p[0] * r, p[1] * r) }
        f.close()
        Canvas(plein).drawPath(f, Paint().apply { color = Color.BLACK })
        e.choisir(listOf(Point(x0 / l, y0 / h, 2), Point(x1 / l, y1 / h, 3)), enlever, plein.masque())
    }
}
