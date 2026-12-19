package pixane.app

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import pixane.coeur.Cadre
import pixane.coeur.Ia
import pixane.coeur.Interrompu
import pixane.coeur.Masque
import pixane.coeur.Point
import pixane.coeur.elargir
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask

/** Les trois parties de l'application, sur la même image ; chacune retrouve son dernier outil. */
enum class Onglet { PHOTO, DESSIN, IA }

enum class Outil(val onglet: Onglet?) {
    TOUCHER(Onglet.IA), ENTOURER(Onglet.IA), PINCEAU(Onglet.IA), DESSIN(Onglet.DESSIN), TEXTE(Onglet.PHOTO), MAIN(null) // la main est partout
}

/** Un pas de l'historique : l'appliquer rend le pas inverse. change : la photo change ; poids : mémoire Java prise, en octets. */
private class Pas(val change: Boolean, val poids: Long = 0, val modifie: Boolean = change, val faire: () -> Pas)

/**
 * Tout ce que fait l'application, sans rien de l'écran : les boutons, la toile et plus tard un assistant IA appellent
 * les mêmes actions. Les calculs passent un par un sur un seul fil ; l'écran reste libre.
 */
class Etat(private val c: Context) {
    private val ecran = Handler(Looper.getMainLooper())
    private val calcul = Executors.newSingleThreadExecutor { Thread(it, "calcul") }
    private val memoire = ActivityManager.MemoryInfo().also { c.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }.totalMem
    private val econome = memoire <= 5_500_000_000L
    private val pointsMax = if (econome) 12_000_000 else 24_000_000
    private val dossierModeles = File(c.filesDir, "modeles-1") // changer le numéro quand un modèle ou ONNX Runtime change
    private val ia = Ia(dossierModeles, Runtime.getRuntime().availableProcessors().coerceIn(2, 4), econome, garderPrets = true)

    var photo by mutableStateOf<Bitmap?>(null); private set
    var origine: Bitmap? = null; private set
    var choix: Bitmap? = null; private set
    var dessin = Dessin(1, 1); private set // par-dessus la photo, sans jamais la changer
    var aDessin by mutableStateOf(false); private set
    var plein by mutableStateOf(false) // plein écran
    var volet by mutableStateOf<Volet?>(null) // ouvert à côté de la barre flottante
    var espace = false // barre d'espace tenue : la souris déplace
    var commande by mutableStateOf<Commande?>(null)
    var zoomer: ((Float) -> Unit)? = null // donné par la toile
    var enTrait = false // un trait est en cours : Annuler attend
    val crayons = ReglagesDessin(c)
    private var page = false // page blanche : rien à regarder pour l'IA
    var version by mutableIntStateOf(0); private set // la photo ou le choix a changé : redessiner
    var aChoix by mutableStateOf(false); private set
    private var outilActuel by mutableStateOf(Outil.MAIN)
    private var ongletActuel by mutableStateOf(Onglet.PHOTO)
    private val derniers = mutableMapOf(Onglet.PHOTO to Outil.MAIN, Onglet.DESSIN to Outil.DESSIN, Onglet.IA to Outil.TOUCHER)
    var onglet: Onglet
        get() = ongletActuel
        set(v) {
            if (v == ongletActuel) return
            poserTexte()
            volet = null
            ongletActuel = v
            outilActuel = derniers[v]!!
            if (v == Onglet.IA && photo != null && !page && !ia.pret) lancer(R.string.regarde) { regarder(); null }
        }
    var outil: Outil
        get() = outilActuel
        set(v) { if (v != Outil.TEXTE && v != Outil.MAIN) poserTexte(); v.onglet?.let { onglet = it }; outilActuel = v; derniers[onglet] = v }
    var texteMis by mutableStateOf<TexteMis?>(null) // texte pas encore posé : se modifie et se déplace
    var retirer by mutableStateOf(false)
    var taille by mutableFloatStateOf(48f) // pinceau, en dp à l'écran
    var occupe by mutableStateOf<String?>(null); private set
    var avance by mutableFloatStateOf(-1f); private set
    var message by mutableStateOf(""); private set
    var echec = false; private set // la dernière action a échoué
    var modifie by mutableStateOf(false); private set
    var peutAnnuler by mutableStateOf(false); private set
    var peutRetablir by mutableStateOf(false); private set
    var ajuster by mutableIntStateOf(0) // demande « toute la photo »
    var envoi by mutableStateOf<Envoi?>(null) // copie prête pour une autre IA : à confirmer
    var demande by mutableStateOf("") // ce qui est demandé à Google
    var arretable by mutableStateOf(false); private set
    var recue by mutableStateOf<Uri?>(null) // photo reçue d'une autre application alors que celle-ci est modifiée : demander
    @Volatile private var stop = false

    private val reserve = minOf(Runtime.getRuntime().maxMemory() / 3, 160_000_000L)
    private val avant = ArrayDeque<Pas>()
    private val apres = ArrayDeque<Pas>()

    fun texte(id: Int, vararg a: Any): String = c.getString(id, *a)
    fun mesures() = ia.durees.entries.joinToString("\n") { "${it.key} : ${it.value} ms" }

    /** Ce que l'on voit : la photo avec son dessin. Sans dessin, la photo elle-même. */
    fun image(): Bitmap = photo!!.let { if (dessin.vide()) it else dessin.surPhoto(it) }

    /** Taille de l'outil en main : crayon, gomme ou pinceau du choix. */
    fun grossir(f: Float) {
        if (onglet == Onglet.DESSIN) crayons.mettreTaille((crayons.taille() * f).coerceIn(1f, 400f))
        else taille = (taille * f).coerceIn(8f, 160f)
        version++
    }

    private fun lancer(quoi: Int, travail: () -> String?) {
        if (occupe != null) return
        poserTexte() // un texte en cours fait partie de la photo
        occupe = texte(quoi)
        avance = -1f
        stop = false
        calcul.execute {
            val t0 = System.nanoTime()
            var rate = false
            val m = try {
                travail() ?: "${texte(R.string.pret)} (%.1f s)".format((System.nanoTime() - t0) / 1e9)
            } catch (_: Interrompu) {
                texte(R.string.pret)
            } catch (e: ErreurService) {
                rate = true
                "${texte(e.quoi)} ${e.detail}".trim()
            } catch (e: OutOfMemoryError) {
                Log.e("Pixane", "calcul", e); rate = true
                texte(R.string.memoire)
            } catch (e: Throwable) {
                Log.e("Pixane", "calcul", e); rate = true
                texte(R.string.erreur, e.message ?: e.javaClass.simpleName)
            }
            ecran.post { occupe = null; arretable = false; message = m; echec = rate; version++ }
        }
    }

    private fun dire(quoi: Int) = ecran.post { if (occupe != null) occupe = texte(quoi) }

    fun arreter() { stop = true; Thread { Google.couper() }.start() }

    /** Les modèles livrés avec l'application, copiés une fois là où le moteur IA peut les lire. */
    private fun preparer() {
        val d = dossierModeles
        if (!d.exists()) c.filesDir.listFiles { f -> f.name.startsWith("modeles") }?.forEach { it.deleteRecursively() }
        d.mkdirs()
        for (n in listOf("suivi-vision", "suivi-decodeur", "lama-pixane", "agrandir-x4")) {
            val f = File(d, "$n.onnx")
            if (File(d, "$n.pret.onnx").exists() || f.length() == c.assets.openFd("$n.onnx").use { it.length }) continue
            dire(R.string.prepare)
            val part = File(d, "$n.part")
            c.assets.open("$n.onnx").use { e -> part.outputStream().use { e.copyTo(it, 1 shl 20) } }
            check(part.renameTo(f)) { n }
        }
    }

    private fun regarder() {
        if (ia.pret) return
        preparer()
        dire(R.string.regarde)
        ia.regarder(ImageBitmap(photo!!))
    }

    // ---------- actions

    fun ouvrir(uri: Uri) = lancer(R.string.ouverture) {
        commencer(ouvrirPhoto(c, uri, pointsMax), false)
        null
    }

    fun nouvellePage(l: Int, h: Int) = lancer(R.string.nouvelle_page) {
        commencer(Bitmap.createBitmap(l, h, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }, true)
        null
    }

    private fun commencer(b: Bitmap, blanche: Boolean) {
        val copie = b.copy(Bitmap.Config.ARGB_8888, false)
        val (l, h) = Masque.taille(b.width, b.height)
        val m = Bitmap.createBitmap(l, h, Bitmap.Config.ALPHA_8)
        ia.oublier()
        surEcran {
            avant.clear(); apres.clear(); historique()
            texteMis = null
            photo = b; origine = copie; choix = m; aChoix = false; modifie = false
            mettreDessin(Dessin(b.width, b.height))
            page = blanche
            onglet = if (blanche) Onglet.DESSIN else Onglet.PHOTO // l'IA ne regarde la photo que si l'on va dans son onglet
            if (blanche) outil = Outil.DESSIN
            ajuster++; version++
        }
    }

    /** Choisit l'objet montré : un point, ou les deux coins d'un cadre avec le tour dessiné. */
    fun choisir(points: List<Point>, enlever: Boolean, tour: Masque? = null) = lancer(R.string.cherche) {
        val m = choix!!
        regarder()
        dire(R.string.cherche)
        var trouve = ia.choisir(points, m.width, m.height)
        if (tour != null) {
            // l'IA a-t-elle trouvé ce qui est entouré ? Sinon, le tour dessiné lui-même
            val large = tour.elargir(maxOf(m.width, m.height) / 100)
            var dans = 0
            trouve?.let { t ->
                for (i in t.v.indices) if (t.v[i].toInt() != 0) { if (large.v[i].toInt() == 0) t.v[i] = 0 else dans++ }
            }
            if (dans < tour.v.count { it.toInt() != 0 } / 8) trouve = tour
        }
        val t = trouve
        if (t == null) texte(R.string.rien)
        else {
            surEcran {
                val v = m.octets()
                garderChoix(v.copyOf())
                for (i in v.indices) if (t.v[i].toInt() != 0) v[i] = if (enlever) 0 else -1
                mettreChoix(v)
            }
            null
        }
    }

    fun vider() {
        if (occupe != null || !aChoix) return
        val m = choix!!
        garderChoix()
        mettreChoix(ByteArray(m.width * m.height))
    }

    fun effacer() = lancer(R.string.efface) {
        preparer()
        dire(R.string.efface)
        val m = choix!!
        val v = m.octets()
        val morceaux = ArrayList<Pair<Cadre, Bitmap>>()
        try {
            ia.effacer(
                ImageBitmap(photo!!), Masque(m.width, m.height, v.copyOf()),
                { k, px -> morceaux.add(k to Bitmap.createBitmap(px, k.l, k.h, Bitmap.Config.ARGB_8888)) },
            ) { !stop }
        } finally {
            if (morceaux.isNotEmpty()) {
                ia.oublier() // la photo a changé
                surEcran { garder(pasMorceaux(morceaux, v)); mettreChoix(ByteArray(v.size)); modifie = true }
            }
        }
        null
    }

    fun peutAgrandir(f: Int) = photo?.let { it.width.toLong() * it.height * f * f <= pointsMax } ?: false

    fun agrandir(f: Int) = lancer(R.string.agrandit) {
        preparer()
        dire(R.string.agrandit)
        val b = image() // le dessin est agrandi avec la photo, et n'en est plus séparé ensuite
        val g = Bitmap.createBitmap(b.width * f, b.height * f, Bitmap.Config.ARGB_8888)
        ia.agrandir(ImageBitmap(b), f, ImageBitmap(g)) { p -> ecran.post { avance = p }; !stop }
        val (l, h) = Masque.taille(g.width, g.height)
        val m = Bitmap.createBitmap(l, h, Bitmap.Config.ALPHA_8)
        ia.oublier()
        surEcran { garder(pasEntier(photo!!, choix!!, aChoix, dessin)); photo = g; choix = m; aChoix = false; mettreDessin(Dessin(g.width, g.height)); modifie = true; ajuster++ }
        null
    }

    fun preparerEnvoi() = lancer(R.string.prepare_envoi) {
        val p = preparerEnvoi(c, image())
        ecran.post { envoi = p }
        null
    }

    /** Envoie la copie confirmée par l'utilisateur ; avec un choix, seul cet endroit de la photo change. */
    fun demanderGoogle(envoi: Envoi) = lancer(R.string.google_attend) {
        val cle = CleGoogle(c).lire() ?: throw ErreurService(R.string.cle_illisible)
        val b = image()
        val m = choix!!
        val v = m.octets()
        ecran.post { arretable = true }
        val g = try { Google.demander(cle, demande.trim(), envoi) { !stop } } catch (_: Interrompu) { return@lancer texte(R.string.google_arrete) }
        if (v.any { it.toInt() != 0 }) {
            val (k, neuf) = poserResultat(b, Masque(m.width, m.height, v.copyOf()), g)
            val dessous = Bitmap.createBitmap(b, k.x, k.y, k.l, k.h)
            surEcran {
                ImageBitmap(b).ecrire(k.x, k.y, k.l, k.h, ImageBitmap(neuf).lire(0, 0, k.l, k.h))
                if (b === photo) garder(pasMorceaux(listOf(k to dessous), v))
                else {
                    garder(pasEntier(photo!!, m, aChoix, dessin))
                    photo = b; choix = Bitmap.createBitmap(m.width, m.height, Bitmap.Config.ALPHA_8); mettreDessin(Dessin(b.width, b.height))
                }
                mettreChoix(ByteArray(v.size)); modifie = true
            }
        } else {
            val n = g.copy(Bitmap.Config.ARGB_8888, true)
            val (l, h) = Masque.taille(n.width, n.height)
            val vide = Bitmap.createBitmap(l, h, Bitmap.Config.ALPHA_8)
            surEcran { garder(pasEntier(photo!!, m, aChoix, dessin)); photo = n; choix = vide; aChoix = false; mettreDessin(Dessin(n.width, n.height)); modifie = true; ajuster++ }
        }
        ia.oublier()
        null
    }

    fun enregistrer(png: Boolean) = lancer(R.string.enregistre) {
        val nom = "Pixane_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
        enregistrerPhoto(c, image(), nom, png)
        ecran.post { modifie = false }
        texte(R.string.enregistree)
    }

    /** Dessine le texte en cours par-dessus la photo, avec le dessin (un pas d'Annuler). */
    fun poserTexte() {
        val t = texteMis ?: return
        val b = photo
        texteMis = null
        if (t.texte.isBlank() || b == null || occupe != null) return
        val r = t.place()
        val x0 = r.left.toInt().coerceIn(0, b.width); val x1 = (r.right + 1).toInt().coerceIn(0, b.width)
        val y0 = r.top.toInt().coerceIn(0, b.height); val y1 = (r.bottom + 1).toInt().coerceIn(0, b.height)
        if (x1 <= x0 || y1 <= y0) return
        garder(pasCarreaux(dessin.peindre(x0, y0, x1 - x0, y1 - y0) { t.dessiner(it) }))
        dessine()
    }

    /** Un trait vient d'être fini : ce qu'il y avait dessous, pour Annuler. */
    fun traitFini(d: Dessin, avant: List<Pair<Cadre, IntArray>>) { if (d === dessin && avant.isNotEmpty()) { garder(pasTrait(avant)); dessine() } }

    fun effacerDessin() { if (occupe == null && aDessin && !enTrait) { garder(pasCarreaux(dessin.toutEffacer())); dessine() } }

    private fun dessine() { aDessin = !dessin.vide(); modifie = true; version++ }
    private fun mettreDessin(d: Dessin) { dessin = d; aDessin = !d.vide() }

    fun annuler() { if (texteMis != null) texteMis = null else deplacer(avant, apres) }
    fun retablir() = deplacer(apres, avant)

    // ---------- historique

    private fun deplacer(de: ArrayDeque<Pas>, vers: ArrayDeque<Pas>) {
        if (occupe != null || enTrait || de.isEmpty()) return
        val p = de.removeLast()
        vers.addLast(p.faire())
        if (p.modifie) modifie = true
        if (p.change) calcul.execute { ia.oublier() }
        historique()
        version++
    }

    private fun garder(p: Pas) {
        avant.addLast(p)
        apres.clear()
        // beaucoup de traits, mais pas toute la mémoire ; au plus 30 pas qui gardent des images
        while (avant.size > 1 && (avant.size > 200 || avant.sumOf { it.poids } > reserve || avant.count { it.poids == 0L } > 30)) avant.removeFirst()
        historique()
    }

    private fun historique() { peutAnnuler = avant.isNotEmpty(); peutRetablir = apres.isNotEmpty() }

    /** Garde le choix d'avant un changement (celui donné, ou celui du moment). */
    fun garderChoix(v: ByteArray = choix!!.octets()) = garder(pasChoix(v))

    /** Le pinceau vient de peindre directement sur le choix. */
    fun choixPeint() { aChoix = !choix!!.masque().vide(); version++ }

    private fun mettreChoix(v: ByteArray) { choix!!.mettre(v); aChoix = v.any { it.toInt() != 0 }; version++ }

    private fun pasChoix(v: ByteArray): Pas = Pas(false, v.size.toLong()) { val ici = choix!!.octets(); mettreChoix(v); pasChoix(ici) }

    private fun pasMorceaux(m: List<Pair<Cadre, Bitmap>>, v: ByteArray): Pas = Pas(true) {
        val b = ImageBitmap(photo!!)
        val inverse = ArrayList<Pair<Cadre, Bitmap>>()
        for ((k, p) in m.asReversed()) {
            inverse.add(k to Bitmap.createBitmap(b.lire(k.x, k.y, k.l, k.h), k.l, k.h, Bitmap.Config.ARGB_8888))
            b.ecrire(k.x, k.y, k.l, k.h, ImageBitmap(p).lire(0, 0, k.l, k.h))
        }
        val ici = choix!!.octets()
        mettreChoix(v)
        pasMorceaux(inverse, ici)
    }

    private fun pasTrait(t: List<Pair<Cadre, IntArray>>): Pas = Pas(false, t.sumOf { it.second.size * 4L }, true) {
        val ici = t.map { (k, _) -> k to dessin.lire(k.x, k.y, k.l, k.h) }
        for ((k, p) in t) dessin.ecrire(k.x, k.y, k.l, k.h, p)
        aDessin = !dessin.vide()
        pasTrait(ici)
    }

    private fun pasCarreaux(m: Map<Int, Bitmap?>): Pas = Pas(false, modifie = true) { val ici = dessin.remettre(m); aDessin = !dessin.vide(); pasCarreaux(ici) }

    private fun pasEntier(b: Bitmap, m: Bitmap, a: Boolean, d: Dessin): Pas = Pas(true) {
        val inverse = pasEntier(photo!!, choix!!, aChoix, dessin)
        photo = b; choix = m; aChoix = a; mettreDessin(d); ajuster++
        inverse
    }

    private fun surEcran(f: () -> Unit) { val t = FutureTask(f, Unit); ecran.post(t); t.get() }
}
