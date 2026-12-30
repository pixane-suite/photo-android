package pixane.app

import android.animation.ValueAnimator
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
import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PointerIcon
import android.view.View
import pixane.coeur.Mesure
import pixane.coeur.Point
import pixane.coeur.Pinceau
import pixane.coeur.Retouche
import pixane.coeur.Trait
import pixane.coeur.redresser
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * La photo, le choix et les gestes. Stylet : l'outil (la pression règle la largeur ; bouton ou gomme = retirer).
 * Souris : gauche = l'outil, droit = retirer, milieu ou espace = déplacer, molette = zoomer. Pavé tactile : deux doigts = déplacer,
 * pincer = zoomer. Chacun peut être éteint dans les Réglages.
 * Dans Dessin, deux doigts tournent aussi la page ; toucher à deux doigts annule, à trois rétablit.
 * Doigts : deux pour déplacer et zoomer. Un seul : toucher un objet et placer le texte, toujours ; dessiner, peindre et entourer,
 * tant qu'aucun stylet n'a servi. Ensuite un doigt seul ne fait plus rien, sauf avec Main et Toucher : la main qui se pose pour
 * écrire arrive souvent avant la pointe, et ne doit ni peindre ni déplacer la page.
 */
@SuppressLint("ViewConstructor")
class Toile(c: Context, private val e: Etat) : View(c) {
    private val dp = resources.displayMetrics.density
    private val reglages = Reglages(c)
    private var zoom = 1f
    private var dx = 0f
    private var dy = 0f
    private var mini = 1f
    private var angle = 0f // page tournée, en degrés
        set(v) { field = v; val r = v * PI.toFloat() / 180; ca = cos(r); sa = sin(r) }
    private var ca = 1f
    private var sa = 0f
    private var direction = 0f // des deux doigts
    private var tourne = 0f // depuis le début du geste
    private var enTour = false // le geste tourne la page, jusqu'à ce que les doigts se lèvent
    private var ecartDepart = 0f
    private var refuse = false // la main vient d'être reconnue : ces contacts ne déplacent plus rien
    private var redresse: ValueAnimator? = null
    private var dernierStylet = 0L
    private var styletProche = false // au-dessus de l'écran, sans le toucher
    private val paumes = HashSet<Int>() // ces pointeurs sont la main posée : ignorés jusqu'à ce qu'elle se lève
    private var vueAvant: FloatArray? = null // avant le déplacement en cours
    private var deplaceDepuis = 0L
    private var voulu = false // la page a nettement tourné ou changé de taille : un vrai geste, jamais annulé par la main qui se pose
    private var entiere: List<Float>? = null // la vue de la page entière, tant que personne n'y a touché
    private val heures = HashMap<Int, Long>() // quand chaque doigt s'est posé
    private var entame = false // les deux doigts ont assez bougé pour que ce soit voulu
    private val touches = HashMap<Int, FloatArray>() // où chaque doigt s'est posé
    private var toucheDebut = 0L
    private var toucheNombre = 0
    private var toucheBonne = false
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

    // touches + et − : à l'endroit de la souris ou du stylet s'il est au-dessus, sinon au milieu
    init { e.zoomer = { f -> if (e.photo != null) { val x = survol?.get(0) ?: (width / 2f); val y = survol?.get(1) ?: (height / 2f); zoomer(x, y, x, y, f) } } }

    init { isFocusable = true; isFocusableInTouchMode = true; defaultFocusHighlightEnabled = false }

    /** Sans rien qui tienne le clavier, Android garde pour lui la première touche Entrée, Espace ou Page haut / bas. */
    fun prendreClavier() { if (e.photo != null && rootView.findFocus() == null) requestFocus() }

    private var styletVu = false
    private var actif = -1 // le pointeur qui tient l'outil
    private var enlever = false
    private var px = 0f
    private var py = 0f
    private var largeur = 0f
    private var departX = 0f
    private var departY = 0f
    private var bouge = false
    private var crayon: Trait? = null
    private var maj = false // touche Maj tenue : formes régulières
    private var prise = 0 // morceau flottant : 1 déplacer, 2 agrandir, 3 tourner, 4 à côté
    private val plein2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; setShadowLayer(3 * resources.displayMetrics.density, 0f, 0f, Color.BLACK) }
    private var feuille: Dessin? = null // là où le trait en cours se dessine
    private var prend = false // pipette en cours
    private var graine = 0
    private val suivi = ArrayList<Mesure>() // le trait en cours, pour le remettre au propre
    private var suit = false
    private var remis = false // déjà fait : le reste du geste ne compte plus
    private var immobX = 0f
    private var immobY = 0f
    private val tenu = Runnable { remettreAuPropre() }
    private val encre = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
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

    private fun versPhoto(x: Float, y: Float): FloatArray {
        val qx = (x - dx) / zoom; val qy = (y - dy) / zoom
        return floatArrayOf(qx * ca + qy * sa, qy * ca - qx * sa)
    }
    private fun ecran(x: Float, y: Float) = floatArrayOf(dx + (x * ca - y * sa) * zoom, dy + (x * sa + y * ca) * zoom)

    /** Où se trouve à l'écran un point de la photo (0 à 1) : pour le banc d'essai. */
    fun vue() = listOf(dx, dy, zoom, angle)
    fun versEcran(x: Float, y: Float) = e.photo!!.let { ecran(x * it.width, y * it.height) }

    private fun toute() {
        val b = e.photo ?: return
        val marge = if (e.plein) 0f else 24 * dp
        angle = 0f
        mini = min((width - 2 * marge) / b.width, (height - 2 * marge) / b.height)
        zoom = mini
        dx = (width - b.width * zoom) / 2
        dy = (height - b.height * zoom) / 2
        entiere = vue()
    }

    /** L'écran a changé de taille (barres d'Android, clavier, tablette tournée) : la page garde sa place, sa taille et son angle. */
    private fun suivreTaille(l: Int, h: Int) {
        val b = e.photo ?: return
        if (l == 0 || h == 0 || entiere == vue()) return toute()
        val marge = if (e.plein) 0f else 24 * dp
        mini = min((width - 2 * marge) / b.width, (height - 2 * marge) / b.height)
        dx += (width - l) / 2f; dy += (height - h) / 2f
        retenir()
    }

    /** La photo ne peut pas sortir entièrement de l'écran. */
    private fun retenir() {
        val b = e.photo ?: return
        val bord = 80 * dp
        val l = b.width.toFloat(); val h = b.height.toFloat()
        val coins = listOf(ecran(0f, 0f), ecran(l, 0f), ecran(0f, h), ecran(l, h))
        val x0 = coins.minOf { it[0] }; val x1 = coins.maxOf { it[0] }; val y0 = coins.minOf { it[1] }; val y1 = coins.maxOf { it[1] }
        dx += if (x1 < bord) bord - x1 else if (x0 > width - bord) width - bord - x0 else 0f
        dy += if (y1 < bord) bord - y1 else if (y0 > height - bord) height - bord - y0 else 0f
    }

    override fun onDraw(c: Canvas) {
        val b = e.photo ?: return
        if (ajusteVu != e.ajuster) toute() else if (lv != width || hv != height) suivreTaille(lv, hv)
        ajusteVu = e.ajuster; lv = width; hv = height
        val v = if (voirAvant) e.origine ?: b else e.apercu ?: b
        lisse.isFilterBitmap = zoom < 4 // très près : voir les vrais points
        val pres = zoom > 1.2f // agrandi : les carreaux du dessin se raccordent sans couture
        c.save() // à partir d'ici : en points de la photo
        c.translate(dx, dy)
        c.rotate(angle)
        c.scale(zoom, zoom)
        e.recadre?.let { c.clipRect(0, 0, b.width, b.height); if (it.angle != 0f) { lisse.isFilterBitmap = true; c.concat(it.redresse(b.width, b.height)) } }
        m.setScale(b.width / v.width.toFloat(), b.height / v.height.toFloat())
        val fort = if (voirAvant) 1f else if (e.photoVue) e.photoOpaciteVue ?: e.photoOpacite else 0f
        if (fort < 1f) { plein.color = Color.WHITE; plein.alpha = 255; c.drawRect(0f, 0f, b.width.toFloat(), b.height.toFloat(), plein) }
        if (fort > 0f) {
            if (fort < 1f) c.saveLayerAlpha(0f, 0f, b.width.toFloat(), b.height.toFloat(), (fort * 255).roundToInt()) else c.save()
            c.drawBitmap(v, m, lisse)
            if (!voirAvant) e.voile?.dessiner(c, lisse, pres && zoom < 4) // la retouche en cours fait partie de la photo
            c.restore()
        }
        if (!voirAvant && ((crayon != null && e.voile == null) || e.aDessin || e.flottant != null)) { // le trait en cours est déjà dans son calque
            c.save()
            c.clipRect(0, 0, b.width, b.height)
            val tous = e.calquesVus()
            val f = e.flottant
            if (f == null) peindre(tous, c, pres)
            else { // l'image pas encore posée se voit déjà comme son calque : même place, même opacité, même mélange
                peindre(tous.take(e.actif + 1), c, pres); f.dessiner(c, tous[e.actif].pinceau()); peindre(tous.drop(e.actif + 1), c, pres)
            }
            c.restore()
        }
        val k = e.choix
        if (k != null && !voirAvant && e.onglet == Onglet.IA && (e.aChoix || avantPeinture != null)) {
            voile.color = accent
            voile.alpha = 130
            m.setScale(b.width / k.width.toFloat(), b.height / k.height.toFloat())
            c.drawBitmap(k, m, voile)
        }
        e.texteMis?.dessiner(c)
        c.restore() // à partir d'ici : en points de l'écran
        e.recadre?.let { r ->
            val cadre = contour(r.x, r.y, r.x + r.l, r.y + r.h)
            plein.color = Color.BLACK; plein.alpha = 140
            c.drawPath(Path(cadre).apply { addPath(contour(0f, 0f, b.width.toFloat(), b.height.toFloat())); fillType = Path.FillType.EVEN_ODD }, plein)
            plein.alpha = 255
            rond.alpha = 110
            for (i in 1..2) {
                val a = ecran(r.x + r.l * i / 3, r.y); val z = ecran(r.x + r.l * i / 3, r.y + r.h); c.drawLine(a[0], a[1], z[0], z[1], rond)
                val d = ecran(r.x, r.y + r.h * i / 3); val f = ecran(r.x + r.l, r.y + r.h * i / 3); c.drawLine(d[0], d[1], f[0], f[1], rond)
            }
            rond.alpha = 255
            c.drawPath(cadre, rond)
            for ((_, p) in poignees(r)) { c.drawCircle(p[0], p[1], 10 * dp, plein2); plein.color = accent; c.drawCircle(p[0], p[1], 6 * dp, plein) }
        }
        if (e.outil == Outil.RETOUCHE && e.retouche == Retouche.TAMPON && !voirAvant) {
            val d = e.decalage; val vu = survol
            val ici = if (e.voile != null) versPhoto(px, py) else if (vu != null) versPhoto(vu[0], vu[1]) else null
            val s = if (d != null && ici != null) floatArrayOf(ici[0] + d[0], ici[1] + d[1]) else e.source
            if (s != null) ecran(s[0], s[1]).let { c.drawCircle(it[0], it[1], 12 * dp, rond); c.drawLine(it[0] - 18 * dp, it[1], it[0] + 18 * dp, it[1], rond); c.drawLine(it[0], it[1] - 18 * dp, it[0], it[1] + 18 * dp, rond) }
        }
        e.courbe?.takeIf { !voirAvant }?.let { k ->
            encre.color = e.crayons.couleur or (0xFF shl 24); encre.alpha = (e.crayons.opacite(false) * 255).toInt()
            encre.strokeWidth = max(2 * dp, e.crayons.points(e.dessin, false) * zoom)
            c.drawPath(Path().apply { k.points().forEachIndexed { i, (x, y) -> val q = ecran(x, y); if (i == 0) moveTo(q[0], q[1]) else lineTo(q[0], q[1]) } }, encre)
            for (n in 0..3) { val q = ecran(k.p[2 * n], k.p[2 * n + 1]); val r = if (n == 0 || n == 3) 8 * dp else 11 * dp; c.drawCircle(q[0], q[1], r, plein2); plein.color = accent; c.drawCircle(q[0], q[1], r - 4 * dp, plein) }
        }
        e.texteMis?.let {
            val r = it.place()
            trait.color = accent
            c.drawPath(contour(r.left, r.top, r.right, r.bottom), trait)
        }
        e.flottant?.let { f ->
            trait.color = accent
            c.drawPath(Path().apply {
                for ((i, p) in listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f).withIndex()) { val q = ici(f, p.first, p.second); if (i == 0) moveTo(q[0], q[1]) else lineTo(q[0], q[1]) }
                close()
            }, trait)
            val t = poigneeTour(f)
            val coin = ici(f, 1f, 1f)
            for (p in listOf(coin, t)) { c.drawCircle(p[0], p[1], 11 * dp, plein2); plein.color = accent; c.drawCircle(p[0], p[1], if (p === t) 4 * dp else 7 * dp, plein) }
        }
        if (e.onglet == Onglet.DESSIN && !voirAvant) for (a in e.crayons.symetrie.axes) {
            val r = a * PI.toFloat() / 180; val g = hypot(b.width.toFloat(), b.height.toFloat())
            val p = ecran(b.width / 2f - g * cos(r), b.height / 2f - g * sin(r)); val q = ecran(b.width / 2f + g * cos(r), b.height / 2f + g * sin(r))
            trait.color = accent; trait.alpha = 110
            c.drawLine(p[0], p[1], q[0], q[1], trait)
            trait.alpha = 255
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
                e.outil == Outil.RETOUCHE && !(e.retouche == Retouche.TAMPON && e.chercheSource) -> max(2 * dp, e.taillePinceau() * zoom / 2)
                (e.outil == Outil.DESSIN && !e.crayons.pipette) || e.outil == Outil.ESTOMPE -> max(2 * dp, e.crayons.points(e.dessin, e.crayons.gomme || gommeSurvol) * zoom / 2)
                else -> 5 * dp
            }
            c.drawCircle(it[0], it[1], r, rond)
        }
    }

    /** Un point du morceau flottant, à l'écran (voir Flottant.place). */
    private fun ici(f: Flottant, u: Float, v: Float) = f.place(u, v).let { ecran(it[0], it[1]) }
    private fun poigneeTour(f: Flottant): FloatArray {
        val h = ici(f, 0f, -1f); val m = ecran(f.x, f.y)
        val l = max(1f, hypot(h[0] - m[0], h[1] - m[1]))
        return floatArrayOf(h[0] + (h[0] - m[0]) / l * 40 * dp, h[1] + (h[1] - m[1]) / l * 40 * dp)
    }

    /** Les bords et les coins du cadre (voir Recadrage.tirer), à l'écran. */
    private fun poignees(r: Recadrage) = listOf(5 to (0f to 0f), 4 to (.5f to 0f), 6 to (1f to 0f), 2 to (1f to .5f), 10 to (1f to 1f), 8 to (.5f to 1f), 9 to (0f to 1f), 1 to (0f to .5f))
        .map { (n, p) -> n to ecran(r.x + r.l * p.first, r.y + r.h * p.second) }

    /** Un cadre de la photo, à l'écran (la page peut être tournée). */
    private fun contour(x0: Float, y0: Float, x1: Float, y1: Float) = Path().apply {
        for ((i, p) in listOf(ecran(x0, y0), ecran(x1, y0), ecran(x1, y1), ecran(x0, y1)).withIndex()) if (i == 0) moveTo(p[0], p[1]) else lineTo(p[0], p[1])
        close()
    }

    override fun onHoverEvent(ev: MotionEvent): Boolean {
        val s = souris(ev, 0)
        val fini = ev.actionMasked == MotionEvent.ACTION_HOVER_EXIT || (if (s) !permise(ev) else !stylet(ev.getToolType(0)))
        if (stylet(ev.getToolType(0))) {
            dernierStylet = ev.eventTime; styletVu = true
            styletProche = ev.actionMasked != MotionEvent.ACTION_HOVER_EXIT
            if (styletProche && deplace) mainPosee(ev.eventTime)
        }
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
        e.espace || deplaceur() -> PointerIcon.getSystemIcon(context, if (deplace) PointerIcon.TYPE_GRABBING else PointerIcon.TYPE_GRAB)
        e.outil == Outil.TEXTE -> super.onResolvePointerIcon(ev, i)
        else -> PointerIcon.getSystemIcon(context, PointerIcon.TYPE_CROSSHAIR)
    }

    /** Ces outils ne touchent pas la page : elle se déplace. */
    private fun deplaceur() = e.outil == Outil.MAIN || e.outil == Outil.LUMIERE || e.outil == Outil.FILTRE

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
        maj = ev.metaState and KeyEvent.META_SHIFT_ON != 0
        if (action == MotionEvent.ACTION_DOWN && souris(ev, 0)) {
            if (!permise(ev)) return false
            if (gestePave(ev) || e.espace || ev.buttonState and MotionEvent.BUTTON_TERTIARY != 0) { commencerDeplacement(ev, -1); return true }
        }
        if (action == MotionEvent.ACTION_DOWN) { paumes.clear(); refuse = false; finirRedresser() }
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) { heures[ev.getPointerId(i)] = ev.eventTime; if (paume(ev, i)) paumes.add(ev.getPointerId(i)) }
        noterTouches(ev, action, i)
        if (action == MotionEvent.ACTION_DOWN) prendreClavier()
        if (action == MotionEvent.ACTION_DOWN) e.volet = null // toucher la page referme ce qui est ouvert
        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val t = ev.getToolType(i)
                val tient = ev.findPointerIndex(actif)
                if (stylet(t)) {
                    styletVu = true
                    if (actif >= 0) lacher(false)
                    mainPosee(ev.eventTime)
                    prendre(ev, i, t)
                } else if (tient >= 0 && stylet(ev.getToolType(tient))) {
                    // la paume pendant que le stylet travaille : ignorée
                } else if (ev.getPointerId(i) in paumes) {
                    // la main se pose avant la pointe, ou reste posée entre deux traits
                } else if (action == MotionEvent.ACTION_DOWN && (souris(ev, i) || (!styletVu && reglages[Reglages.Entree.DOIGT]) || e.outil == Outil.TEXTE || e.outil == Outil.TOUCHER || e.flottant != null || e.recadre != null)) {
                    prendre(ev, i, t)
                } else {
                    if (actif >= 0) lacher(false) // un deuxième doigt : c'était pour zoomer
                    if (assez(ev, -1)) commencerDeplacement(ev, -1)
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
                else if (actif < 0 && ecartes(ev)) { commencerDeplacement(ev, -1); entame = true }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (actif >= 0 && ev.getPointerId(i) == actif) lacher(ev.flags and MotionEvent.FLAG_CANCELED == 0)
                else if (deplace) { if (ev.flags and MotionEvent.FLAG_CANCELED != 0) mainPosee(ev.eventTime, true) // Android a reconnu la paume
                    else if (action == MotionEvent.ACTION_UP || !assez(ev, i)) { deplace = false; redresser() } else commencerDeplacement(ev, i) }
                paumes.remove(ev.getPointerId(i))
            }
            MotionEvent.ACTION_CANCEL -> { if (actif >= 0) lacher(false); mainPosee(ev.eventTime, true) }
        }
        if (action == MotionEvent.ACTION_UP && toucheBonne && toucheNombre in 2..3 && ev.eventTime - toucheDebut < 300 && reglages[Reglages.Entree.GESTES]) {
            if (toucheNombre == 2) e.annulerDuBout() else e.retablirDuBout()
        }
        return true
    }

    /** La main posée, et non un doigt : le stylet est là ou vient de servir, ou la surface est trop large. */
    private fun paume(ev: MotionEvent, i: Int): Boolean {
        if (stylet(ev.getToolType(i)) || souris(ev, i)) return false
        val depuis = ev.eventTime - dernierStylet
        return styletVu && (depuis < 500 || (styletProche && depuis < 3000) || ev.getTouchMajor(i) > 130 * dp)
    }

    /** Un doigt seul déplace : aucun stylet n'a servi, ou c'est le travail de l'outil. */
    private fun unDoigt(ev: MotionEvent) = !styletVu || souris(ev, 0) || deplaceur() || e.outil == Outil.TOUCHER

    /**
     * Assez de doigts pour déplacer. Dès qu'un stylet a servi, il en faut deux, posés presque ensemble et écartés d'au moins
     * 1,7 cm : les points de contact d'une main posée arrivent l'un après l'autre et se touchent presque.
     */
    private fun assez(ev: MotionEvent, sans: Int): Boolean {
        fun bons() = bons(ev, sans)
        if (e.onglet == Onglet.DESSIN && !deplaceur() && !souris(ev, 0) && reglages[Reglages.Entree.IMAGE]) return false
        if (unDoigt(ev)) return bons().isNotEmpty()
        if (deplace && sans >= 0) return bons().size >= 2 // un troisième doigt se lève
        val recent = bons().maxOfOrNull { heures[ev.getPointerId(it)] ?: 0L } ?: return false
        for (k in bons()) if (recent - (heures[ev.getPointerId(k)] ?: 0L) > 300) paumes.add(ev.getPointerId(k))
        val b = bons()
        return b.size in 2..3 && hypot(ev.getX(b[0]) - ev.getX(b[1]), ev.getY(b[0]) - ev.getY(b[1])) > 110 * dp
    }

    private fun bons(ev: MotionEvent, sans: Int) = (0 until ev.pointerCount).filter { it != sans && ev.getPointerId(it) !in paumes && !stylet(ev.getToolType(it)) }

    /** Pour agrandir, on pose deux doigts rapprochés puis on les écarte ; les contacts d'une main posée, eux, ne s'écartent pas. */
    private fun ecartes(ev: MotionEvent): Boolean {
        if (refuse || styletProche || ev.eventTime - dernierStylet < 500 || souris(ev, 0)) return false
        if (e.onglet == Onglet.DESSIN && !deplaceur() && reglages[Reglages.Entree.IMAGE]) return false
        val b = bons(ev, -1).map { ev.getPointerId(it) }
        if (b.size != 2 || abs((heures[b[0]] ?: 0L) - (heures[b[1]] ?: 0L)) > 300) return false
        val p = touches[b[0]] ?: return false; val q = touches[b[1]] ?: return false
        val i = ev.findPointerIndex(b[0]); val j = ev.findPointerIndex(b[1])
        val avant = hypot(p[0] - q[0], p[1] - q[1])
        return avant > 40 * dp && hypot(ev.getX(i) - ev.getX(j), ev.getY(i) - ev.getY(j)) - avant > 28 * dp
    }

    /** Page presque droite quand les doigts se lèvent : elle finit de se redresser toute seule, en douceur. */
    private fun redresser() {
        val droit = 90 * round(angle / 90)
        if (angle == droit || abs(angle - droit) > 4) return
        val x = fx; val y = fy
        redresse = ValueAnimator.ofFloat(angle, droit).apply {
            duration = 140
            addUpdateListener { zoomer(x, y, x, y, 1f, it.animatedValue as Float) }
            start()
        }
    }

    /** Une touche finit le redressement en cours. Jamais end() sur une animation déjà finie : Android la rejoue, et la page tournée depuis revenait droite. */
    private fun finirRedresser() { redresse?.let { if (it.isRunning) it.end() }; redresse = null }

    /** Ce déplacement venait de la main, pas d'un geste voulu : l'image revient où elle était. */
    private fun mainPosee(quand: Long, sur: Boolean = false) {
        val v = vueAvant
        if (deplace && v != null && !voulu && (sur || quand - deplaceDepuis < 1500)) { dx = v[0]; dy = v[1]; zoom = v[2]; angle = v[3]; invalidate() }
        deplace = false; refuse = true
    }

    /** Suit les doigts pour reconnaître un toucher bref à deux ou trois ; jamais la paume à côté d'un stylet. */
    private fun noterTouches(ev: MotionEvent, action: Int, i: Int) {
        for (k in 0 until ev.pointerCount) if (stylet(ev.getToolType(k))) { dernierStylet = ev.eventTime; toucheBonne = false }
        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (action == MotionEvent.ACTION_DOWN) {
                    touches.clear()
                    toucheDebut = ev.eventTime
                    toucheBonne = !souris(ev, 0) && !stylet(ev.getToolType(0)) && (dernierStylet == 0L || ev.eventTime - dernierStylet > 600)
                }
                // des bouts de doigts : petits, posés ensemble, ni collés ni loin l'un de l'autre, et pas de stylet dans les parages
                if (ev.getPointerId(i) in paumes || ev.getTouchMajor(i) > 95 * dp || ev.eventTime - toucheDebut > 120 || (dernierStylet != 0L && ev.eventTime - dernierStylet < 2000)) toucheBonne = false
                if (touches.values.any { hypot(ev.getX(i) - it[0], ev.getY(i) - it[1]) !in 45 * dp..420 * dp }) toucheBonne = false
                touches[ev.getPointerId(i)] = floatArrayOf(ev.getX(i), ev.getY(i))
                toucheNombre = ev.pointerCount
            }
            MotionEvent.ACTION_MOVE -> for (k in 0 until ev.pointerCount) {
                val p = touches[ev.getPointerId(k)] ?: continue
                if (hypot(ev.getX(k) - p[0], ev.getY(k) - p[1]) > 14 * dp) toucheBonne = false
            }
            else -> if (ev.flags and MotionEvent.FLAG_CANCELED != 0 || action == MotionEvent.ACTION_CANCEL) toucheBonne = false
        }
    }

    // ---------- déplacer, zoomer et tourner

    private fun centre(ev: MotionEvent, sans: Int) {
        fx = 0f; fy = 0f; nb = 0; ecart = 0f
        for (k in 0 until ev.pointerCount) if (k != sans && ev.getPointerId(k) !in paumes) { fx += ev.getX(k); fy += ev.getY(k); nb++ }
        if (nb == 0) return
        fx /= nb; fy /= nb
        for (k in 0 until ev.pointerCount) if (k != sans && ev.getPointerId(k) !in paumes) ecart += hypot(ev.getX(k) - fx, ev.getY(k) - fy)
        val deux = (0 until ev.pointerCount).filter { it != sans && ev.getPointerId(it) !in paumes }.take(2)
        if (deux.size == 2) direction = atan2(ev.getY(deux[1]) - ev.getY(deux[0]), ev.getX(deux[1]) - ev.getX(deux[0])) * 180 / PI.toFloat()
    }

    private fun commencerDeplacement(ev: MotionEvent, sans: Int) {
        // après un vrai geste, d'autres contacts (la main qui se pose) : seul ce qu'ils bougent, eux, pourra être annulé
        if (!deplace || (sans < 0 && voulu)) { vueAvant = floatArrayOf(dx, dy, zoom, angle); deplaceDepuis = ev.eventTime; entame = unDoigt(ev); voulu = false }
        deplace = true; tourne = 0f; enTour = false; centre(ev, sans); ecartDepart = ecart
    }

    private fun zoomer(x: Float, y: Float, ax: Float, ay: Float, facteur: Float, nouvelAngle: Float = angle) {
        val p = versPhoto(ax, ay)
        val z = (zoom * facteur).coerceIn(min(mini * 0.5f, 12f), 24f) // jamais plus petit que la moitié de la page entière
        zoom = z
        angle = nouvelAngle
        dx = x - (p[0] * ca - p[1] * sa) * z
        dy = y - (p[0] * sa + p[1] * ca) * z
        retenir()
        invalidate()
    }

    private fun deplacer(ev: MotionEvent) {
        val ax = fx; val ay = fy; val ae = ecart; val an = nb; val ad = direction
        centre(ev, -1)
        if (!entame) { // une main qui s'installe tremble un peu : rien tant que le geste n'est pas net
            var d = direction - ad
            d -= 360 * round(d / 360)
            val arc = abs(d) * PI.toFloat() / 180 * ecart / 2 // tourner ne change ni le centre ni l'écart
            if (hypot(fx - ax, fy - ay) > 14 * dp || abs(ecart - ae) > 14 * dp || (nb == 2 && arc > 14 * dp)) { entame = true; tourne = d } // ces degrés comptent déjà
            else { fx = ax; fy = ay; ecart = ae; direction = ad }
            return
        }
        var a = angle
        if (an == nb && nb >= 2 && e.onglet == Onglet.DESSIN && !reglages[Reglages.Entree.PAGE]) {
            var d = direction - ad
            d -= 360 * round(d / 360)
            tourne += d
            // zoomer ne doit pas faire tourner un peu la page : les doigts doivent tourner nettement plus qu'ils ne s'écartent
            val arc = abs(tourne) * PI.toFloat() / 180 * ecart / 2
            if (!enTour) enTour = abs(tourne) > 10 || (abs(tourne) > 2 && arc > 6 * dp && arc > 1.5f * abs(ecart - ecartDepart) / 2)
            if (enTour) a = angle + d
        }
        if (an == nb) zoomer(fx, fy, ax, ay, if (nb > 1 && ae > 10 * dp && ecart > 10 * dp) ecart / ae else 1f, a)
        vueAvant?.let { if ((enTour && abs(tourne) > 8) || zoom / it[2] !in 0.87f..1.15f) voulu = true }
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
        if (deplaceur()) { commencerDeplacement(ev, -1); return }
        if (e.occupe != null || (e.outil.onglet == Onglet.DESSIN && !e.crayons.pipette && !e.peutDessiner())) return
        actif = ev.getPointerId(i)
        requestUnbufferedDispatch(ev) // le trait suit la pointe au plus près
        val bouton = ev.buttonState and (MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_SECONDARY) != 0
        enlever = e.retirer || t == MotionEvent.TOOL_TYPE_ERASER || bouton
        px = ev.getX(i); py = ev.getY(i)
        departX = px; departY = py
        bouge = false
        largeur = 0f
        when (e.outil) {
            Outil.DESSIN, Outil.ESTOMPE -> {
                val efface = e.crayons.gomme || t == MotionEvent.TOOL_TYPE_ERASER || bouton
                if (e.crayons.pipette) prend = true
                else { suit = e.outil == Outil.DESSIN && !efface && e.crayons.redresser; remis = false; suivi.clear(); immobX = -1e6f; feuille = e.dessin; crayon = e.crayons.trait(e.dessin, efface, ++graine, e.calques[e.actif].verrou); e.enTrait = true }
                dessiner(ev, i)
                crayon?.rafraichir()
            }
            Outil.RETOUCHE -> {
                val p = versPhoto(px, py)
                if (e.retouche == Retouche.TAMPON && (e.source == null || e.chercheSource || bouton)) { e.prendreSource(p[0], p[1]); actif = -1 }
                else {
                    crayon = e.retoucher(p[0], p[1])
                    if (crayon == null) actif = -1 else { e.enTrait = true; dessiner(ev, i); crayon?.rafraichir() }
                }
            }
            Outil.RECADRER -> e.recadre?.let { r -> prise = poignees(r).minBy { (_, q) -> hypot(q[0] - px, q[1] - py) }.let { (n, q) -> if (hypot(q[0] - px, q[1] - py) < 30 * dp) n else 16 } }
            Outil.PINCEAU -> { avantPeinture = e.choix!!.octets(); suivre(px, py, ev.getPressure(i), t) }
            Outil.SELECTION -> {
                val f = e.flottant
                if (f == null) { tour.reset(); tour.moveTo(px, py); points.clear(); points.add(versPhoto(px, py)) }
                else {
                    val c = ici(f, 1f, 1f); val r = poigneeTour(f); val p = versPhoto(px, py)
                    prise = when {
                        hypot(px - r[0], py - r[1]) < 28 * dp -> 3
                        hypot(px - c[0], py - c[1]) < 28 * dp -> 2
                        f.dedans(p[0], p[1]) -> 1
                        else -> 4
                    }
                }
            }
            Outil.ENTOURER -> { tour.reset(); tour.moveTo(px, py); points.clear(); points.add(versPhoto(px, py)) }
            Outil.FORME -> prise = e.courbe?.let { k -> // un point, toute la courbe, ou à côté
                val (n, d) = (0..3).map { i -> val q = ecran(k.p[2 * i], k.p[2 * i + 1]); i to hypot(q[0] - px, q[1] - py) }.minBy { it.second }
                if (d < 28 * dp) n else if (k.points().any { (x, y) -> val q = ecran(x, y); hypot(q[0] - px, q[1] - py) < 20 * dp }) 4 else 5
            } ?: 5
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
        if (s != null && remis) return
        if (s != null) {
            // tenu normalement (moins de 35° de la verticale) : droit ; presque couché (75°) : à plat
            val incline = if (stylet(t)) ((penche * 180 / PI.toFloat() - 35) / 40).coerceIn(0f, 1f) else 0f
            val m = Mesure(p[0], p[1], if (stylet(t)) e.crayons.pression(pression) else 0.6f, incline, sens - (90 + angle) * PI.toFloat() / 180)
            s.point(m.x, m.y, m.pression, m.inclinaison, m.azimut)
            if (suit) {
                suivi.add(m)
                if (hypot(x - immobX, y - immobY) > 4 * dp) { immobX = x; immobY = y; removeCallbacks(tenu); postDelayed(tenu, 600) }
            }
        } else if (p[0] >= 0 && p[1] >= 0 && p[0] < e.dessin.l && p[1] < e.dessin.h) {
            e.crayons.couleur = e.couleurA(p[0].toInt(), p[1].toInt())
        }
    }

    /** La pointe est restée immobile à la fin du trait : droit s'il l'était presque, sinon une courbe lisse. */
    private fun remettreAuPropre() {
        val s = crayon ?: return
        if (!suit || remis || e.outil != Outil.DESSIN) return
        val propre = redresser(suivi, 40 * dp / zoom) ?: return
        s.renoncer()
        remis = true
        crayon = e.crayons.trait(feuille!!, false, graine, e.calques[e.actif].verrou, droit = true).also { n ->
            for (m in propre) n.point(m.x, m.y, m.pression, m.inclinaison, m.azimut)
            n.rafraichir()
        }
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        invalidate()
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
                val q = k.width / e.photo!!.width.toFloat()
                val a = versPhoto(px, py); val b = versPhoto(x, y)
                Canvas(k).drawLine(a[0] * q, a[1] * q, b[0] * q + 0.01f, b[1] * q, peint)
            }
            Outil.ENTOURER -> { tour.lineTo(x, y); points.add(versPhoto(x, y)) }
            Outil.FORME -> if (prise < 5) {
                val a = versPhoto(px, py); val b = versPhoto(x, y)
                e.courbe = e.courbe?.tirer(prise, b[0] - a[0], b[1] - a[1])
            } else if (bouge) {
                tour.reset()
                forme(x, y).forEachIndexed { i, (a, b) -> val q = ecran(a, b); if (i == 0) tour.moveTo(q[0], q[1]) else tour.lineTo(q[0], q[1]) }
            }
            Outil.SELECTION -> {
                val f = e.flottant
                if (f == null) { tour.lineTo(x, y); points.add(versPhoto(x, y)) }
                else {
                    val a = versPhoto(px, py); val b = versPhoto(x, y)
                    when (prise) {
                        1 -> e.flottant = f.copy(x = f.x + b[0] - a[0], y = f.y + b[1] - a[1])
                        2 -> e.flottant = f.copy(echelle = (f.echelle * hypot(b[0] - f.x, b[1] - f.y) / max(1f, hypot(a[0] - f.x, a[1] - f.y))).coerceIn(0.02f, 20f))
                        3 -> {
                            val t = f.angle + (atan2(b[1] - f.y, b[0] - f.x) - atan2(a[1] - f.y, a[0] - f.x)) * 180 / PI.toFloat()
                            e.flottant = f.copy(angle = t - 360 * round(t / 360))
                        }
                    }
                }
            }
            Outil.RECADRER -> e.recadre?.let { r ->
                val a = versPhoto(px, py); val b = versPhoto(x, y); val p = e.photo!!
                e.recadre = if (prise == 16) r.deplacer(b[0] - a[0], b[1] - a[1], p.width, p.height) else r.tirer(prise, b[0], b[1], e.formeCadre, p.width, p.height)
            }
            Outil.TEXTE -> if (bouge) e.texteMis?.let {
                val a = versPhoto(px, py); val b = versPhoto(x, y)
                e.texteMis = it.copy(x = it.x + b[0] - a[0], y = it.y + b[1] - a[1])
            }
            else -> {}
        }
        if (e.outil == Outil.TEXTE && !bouge) return // petit tremblement : on part du premier point
        px = x; py = y
    }

    private fun forme(x: Float, y: Float): List<Pair<Float, Float>> {
        val a = versPhoto(departX, departY); val b = versPhoto(x, y)
        return e.crayons.forme.points(a[0], a[1], b[0], b[1], e.crayons.regulier || maj)
    }

    private fun lacher(bon: Boolean) {
        actif = -1
        removeCallbacks(tenu); suit = false
        val s = crayon
        if (s != null || prend) { // même si l'on a changé d'outil entre-temps
            crayon = null
            e.enTrait = false
            if (s == null) { if (bon) e.finPipette() }
            else if (s is Pinceau) { if (bon) e.retoucheFinie(s.finir()) else e.renoncerRetouche() }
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
            Outil.REMPLIR -> if (bon && !bouge) {
                val p = versPhoto(departX, departY)
                if (p[0] >= 0 && p[1] >= 0 && p[0] < b.width && p[1] < b.height) e.remplirIci(p[0].toInt(), p[1].toInt())
            }
            Outil.FORME -> {
                tour.reset()
                if (prise == 5 && bon) {
                    e.poserCourbe() // à côté : celle d'avant est finie
                    if (bouge && e.crayons.forme == Forme.COURBE) { if (e.courbe == null && e.occupe == null) forme(px, py).let { e.courbe = Courbe(it.first(), it.last()) } }
                    else if (bouge) e.tracerForme(forme(px, py))
                }
                prise = 0
            }
            Outil.SELECTION -> {
                tour.reset()
                if (e.flottant == null) { if (bon && bouge) e.couper(points) } else if (prise == 4 && bon && !bouge) e.poserFlottant()
                prise = 0
            }
            Outil.RECADRER -> prise = 0
            Outil.DESSIN, Outil.ESTOMPE, Outil.MAIN, Outil.LUMIERE, Outil.FILTRE, Outil.RETOUCHE -> {}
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
