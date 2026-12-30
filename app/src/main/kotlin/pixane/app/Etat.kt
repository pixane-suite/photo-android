package pixane.app

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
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
import pixane.coeur.Pinceau
import pixane.coeur.Point
import pixane.coeur.Reglage
import pixane.coeur.Retouche
import pixane.coeur.Trait
import pixane.coeur.automatique
import pixane.coeur.elargir
import pixane.coeur.regler
import pixane.coeur.remplir
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask

/** Les trois parties de l'application, sur la même image ; chacune retrouve son dernier outil. */
enum class Onglet { PHOTO, DESSIN, IA }

enum class Outil(val onglet: Onglet?) {
    TOUCHER(Onglet.IA), ENTOURER(Onglet.IA), PINCEAU(Onglet.IA), DESSIN(Onglet.DESSIN), ESTOMPE(Onglet.DESSIN), REMPLIR(Onglet.DESSIN),
    FORME(Onglet.DESSIN), SELECTION(Onglet.DESSIN), TEXTE(Onglet.PHOTO),
    RECADRER(Onglet.PHOTO), LUMIERE(Onglet.PHOTO), FILTRE(Onglet.PHOTO), RETOUCHE(Onglet.PHOTO), MAIN(null) // la main est partout
}

/** Un pas de l'historique : l'appliquer rend le pas inverse. change : la photo change ; poids : mémoire Java prise, en octets ; images : celle d'une photo entière. */
private class Pas(val change: Boolean, val poids: Long = 0, val modifie: Boolean = change, val images: Long = 0, val faire: () -> Pas)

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
    var calques by mutableStateOf(listOf<Calque>()); private set // par-dessus la photo, sans jamais la changer ; le premier est le plus bas
    var actif by mutableIntStateOf(0); private set
    var opaciteVue by mutableStateOf<Float?>(null) // opacité du calque choisi pendant que son curseur glisse
    private val rien = Dessin(1, 1)
    val dessin get() = calques.getOrNull(actif)?.dessin ?: rien // celui du calque choisi
    var aDessin by mutableStateOf(false); private set
    var papier by mutableStateOf<Int?>(null); private set // couleur de la page ; null : une photo
    var marquePhoto = 0; private set // change avec les points de la photo
    var photoOpacite by mutableStateOf(1f); private set
    var photoOpaciteVue by mutableStateOf<Float?>(null) // pendant que son curseur glisse
    var photoVue by mutableStateOf(true); private set // l'œil de la photo, dans la liste des calques ; cachée : une feuille blanche
    var cible by mutableStateOf<Int?>(null); private set // calque (son numéro) dont on supprime le fond ; null : la photo
    var fondVoulu by mutableStateOf(false); private set // « Supprimer le fond… » a été demandé : la consigne reste à l'écran
    @Volatile private var regardee = -1 // ce que l'IA a regardé : 0 la photo, sinon le numéro du calque
    val sauvegarde = Sauvegarde(c)
    private var aGarder = false
    private var gardePrevue = false
    var plein by mutableStateOf(false) // plein écran
    var volet by mutableStateOf<Volet?>(null) // ouvert à côté de la barre flottante
    var espace = false // barre d'espace tenue : la souris déplace
    var commande by mutableStateOf<Commande?>(null)
    var zoomer: ((Float) -> Unit)? = null // donné par la toile
    var enTrait = false // un trait est en cours : Annuler attend
    val crayons = ReglagesDessin(c)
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
            quitterPhoto()
            volet = null
            ongletActuel = v
            if (v != Onglet.IA) { cible = null; fondVoulu = false }
            if (v != Onglet.DESSIN && cible == null && !photoVue) { changerPhotoVue(); message = texte(R.string.photo_revue) } // ces outils changent la photo : la voir
            outilActuel = derniers[v]!!
            crayons.estompe = outilActuel == Outil.ESTOMPE
            cadrer()
            if (v == Onglet.IA && photo != null && (papier == null || cible != null) && (!ia.pret || regardee != (cible ?: 0))) lancer(R.string.regarde) { regarder(); if (fondVoulu) texte(R.string.fond_aide) else null }
        }
    var outil: Outil
        get() = outilActuel
        set(v) {
            if (v == Outil.TEXTE) poserFlottant() else if (v != Outil.MAIN) poserTexte()
            if (v != outilActuel) quitterPhoto()
            v.onglet?.let { onglet = it }
            outilActuel = v
            cadrer()
            derniers[onglet] = v
            avantPipette = null
            crayons.estompe = v == Outil.ESTOMPE
            if (v != Outil.DESSIN) { crayons.gomme = false; crayons.pipette = false }
        }
    private var avantPipette: Outil? = null // l'outil à retrouver une fois la couleur prise

    /** Prendre une couleur dans l'image, puis retrouver l'outil que l'on avait ; une 2e fois : y renoncer. */
    fun pipette() {
        if (crayons.pipette) { finPipette(); return }
        val avant = outil
        outil = Outil.DESSIN
        crayons.gomme = false
        crayons.pipette = true
        avantPipette = avant.takeIf { it == Outil.REMPLIR || it == Outil.FORME }
        volet = null
    }
    fun finPipette() {
        crayons.pipette = false
        avantPipette?.let { outil = it }
    }
    var texteMis by mutableStateOf<TexteMis?>(null) // texte pas encore posé : se modifie et se déplace
    var flottant by mutableStateOf<Flottant?>(null) // morceau ou image pas encore posé
    private var coupe: Map<Int, Bitmap?> = emptyMap() // les carreaux d'avant, là où il a été pris
    var courbe by mutableStateOf<Courbe?>(null) // courbe pas encore posée
    val enAttente get() = texteMis != null || flottant != null || courbe != null || !reglage.neutre || recadre?.entier(photo!!.width, photo!!.height) == false
    val peutRevenir get() = occupe == null && (peutAnnuler || enAttente)

    var recadre by mutableStateOf<Recadrage?>(null) // l'outil Recadrer est en main
    var formeCadre by mutableStateOf<Float?>(null) // largeur / hauteur imposée
    var reglage by mutableStateOf(Reglage()); private set // lumière, couleurs ou filtre montrés, pas encore appliqués
    var filtre by mutableIntStateOf(0)
    var forceFiltre by mutableFloatStateOf(1f)
    var apercu: Bitmap? = null; private set // la photo réduite, avec ce réglage
    var retouche by mutableStateOf(Retouche.TAMPON)
    var tailleRetouche by mutableFloatStateOf(90f) // pour une photo de 2560 points
    var forceRetouche by mutableFloatStateOf(1f)
    var source by mutableStateOf<FloatArray?>(null); private set // d'où copie le tampon
    var decalage: FloatArray? = null; private set
    var chercheSource by mutableStateOf(true)
    var voile: Dessin? = null; private set // la retouche en cours, sur la photo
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
    fun image(): Bitmap = photo!!.let {
        if (photoVue && photoOpacite == 1f && calques.all { x -> x.dessin.vide() }) it
        else (if (photoVue && photoOpacite == 1f) it.copy(Bitmap.Config.ARGB_8888, true) else feuille(it.width, it.height)).also { b -> Canvas(b).let { t -> if (photoOpacite < 1f) poserPhoto(t); peindre(calques, t) } }
    }

    /** La photo, plus ou moins transparente. */
    private fun poserPhoto(t: Canvas) { if (photoVue) t.drawBitmap(photo!!, 0f, 0f, voilePhoto(photoOpacite)) }

    private fun feuille(l: Int, h: Int) = Bitmap.createBitmap(l, h, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }

    /** La couleur que l'on voit en un point. */
    fun couleurA(x: Int, y: Int): Int {
        val b = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val t = Canvas(b)
        t.translate(-x.toFloat(), -y.toFloat())
        t.drawColor(android.graphics.Color.WHITE)
        poserPhoto(t)
        peindre(calques, t)
        return b.getPixel(0, 0) and 0xFFFFFF
    }

    /** Un calque masqué ne se dessine pas : le dire plutôt que ne rien faire. */
    fun peutDessiner(): Boolean = (calques.getOrNull(actif)?.visible == true).also { if (!it) message = texte(R.string.calque_masque) }

    // ---------- garder le travail

    /** Une photo entière est plus longue à garder que quelques carreaux de dessin : moins souvent. */
    private fun change(photo: Boolean = false) {
        modifie = true
        aGarder = true
        if (!gardePrevue) { gardePrevue = true; ecran.postDelayed(::garderBientot, if (photo) 15000 else 5000) }
    }

    private fun garderBientot() {
        if (enTrait || occupe != null || enAttente) ecran.postDelayed(::garderBientot, 1000)
        else { gardePrevue = false; sauver() }
    }

    /** Tout de suite : l'application passe derrière une autre, ou un autre dessin s'ouvre. */
    fun sauver() { if (occupe == null) sauverIci() }

    private fun sauverIci() {
        val b = photo
        if (!aGarder || b == null) return
        aGarder = false
        sauvegarde.garder(b, marquePhoto, papier, calques, actif, photoVue, photoOpacite) { ecran.post { sauvegarde.recommencer(); aGarder = true; message = texte(R.string.pas_garde) } }
    }

    fun ouvrirDessin(d: File) = lancer(R.string.ouverture) {
        surEcran { sauverIci() } // peut-être ce même dessin
        sauvegarde.attendre()
        val lu = sauvegarde.lire(d)
        commencer(lu.photo, lu.papier, lu, d)
        null
    }

    /** Taille de l'outil en main : crayon, gomme ou pinceau du choix. */
    fun grossir(f: Float) {
        if (outil == Outil.RETOUCHE) tailleRetouche = (tailleRetouche * f).coerceIn(8f, 500f)
        else if (onglet == Onglet.DESSIN) crayons.mettreTaille((crayons.taille() * f).coerceIn(0.1f, 400f))
        else taille = (taille * f).coerceIn(8f, 160f)
        version++
    }

    private fun lancer(quoi: Int, travail: () -> String?) {
        if (occupe != null) return
        poserTexte() // un texte en cours fait partie de la photo, un réglage montré aussi
        val montre = reglage
        occupe = texte(quoi)
        avance = -1f
        stop = false
        calcul.execute {
            val t0 = System.nanoTime()
            var rate = false
            val m = try {
                if (!montre.neutre) poserReglage(montre)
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
        val n = cible
        if (ia.pret && regardee == (n ?: 0)) return
        ia.oublier()
        preparer()
        dire(R.string.regarde)
        val x = calques.find { it.numero == n }
        ia.regarder(ImageBitmap(if (x == null) photo!! else photo!!.let { feuille(it.width, it.height) }.also { b -> x.dessin.dessiner(Canvas(b), null) }))
        regardee = n ?: 0
    }

    // ---------- actions

    fun ouvrir(uri: Uri) = lancer(R.string.ouverture) {
        commencer(ouvrirPhoto(c, uri, pointsMax), null)
        null
    }

    fun nouvellePage(l: Int, h: Int) = lancer(R.string.nouvelle_page) {
        commencer(Bitmap.createBitmap(l, h, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }, 0xFFFFFF)
        null
    }

    private fun commencer(b: Bitmap, feuille: Int?, lu: Lu? = null, d: File? = null) {
        val copie = b.copy(Bitmap.Config.ARGB_8888, false)
        val (l, h) = Masque.taille(b.width, b.height)
        val m = Bitmap.createBitmap(l, h, Bitmap.Config.ALPHA_8)
        ia.oublier()
        surEcran {
            sauverIci()
            avant.clear(); apres.clear(); historique()
            texteMis = null; oublierReglage(); source = null; chercheSource = true
            photo = b; origine = copie; choix = m; aChoix = false; modifie = false
            papier = feuille
            photoVue = lu?.photoVue ?: true; photoOpacite = lu?.photoOpacite ?: 1f; cible = null; fondVoulu = false
            marquePhoto++
            aGarder = false
            if (lu != null) { mettreCalques(lu.calques, lu.actif); sauvegarde.reprendre(d!!, lu, marquePhoto) }
            else { calqueNeuf(b); sauvegarde.oublier() }
            val dessiner = feuille != null || lu != null
            onglet = if (dessiner) Onglet.DESSIN else Onglet.PHOTO // l'IA ne regarde la photo que si l'on va dans son onglet
            if (dessiner) outil = Outil.DESSIN
            cadrer()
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
                surEcran { garder(pasMorceaux(morceaux, v)); papier = null; marquePhoto++; mettreChoix(ByteArray(v.size)); change() }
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
        surEcran { garder(pasEntier(photo!!, choix!!, aChoix)); photo = g; choix = m; aChoix = false; papier = null; photoVue = true; photoOpacite = 1f; marquePhoto++; calqueNeuf(g); change(); ajuster++ }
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
                if (b === photo) { garder(pasMorceaux(listOf(k to dessous), v)); papier = null; marquePhoto++ }
                else {
                    garder(pasEntier(photo!!, m, aChoix))
                    photo = b; choix = Bitmap.createBitmap(m.width, m.height, Bitmap.Config.ALPHA_8); papier = null; marquePhoto++; calqueNeuf(b)
                }
                mettreChoix(ByteArray(v.size)); change()
            }
        } else {
            val n = g.copy(Bitmap.Config.ARGB_8888, true)
            val (l, h) = Masque.taille(n.width, n.height)
            val vide = Bitmap.createBitmap(l, h, Bitmap.Config.ALPHA_8)
            surEcran { garder(pasEntier(photo!!, m, aChoix)); photo = n; choix = vide; aChoix = false; papier = null; marquePhoto++; calqueNeuf(n); change(); ajuster++ }
        }
        ia.oublier()
        null
    }

    fun enregistrer(png: Boolean, sansPapier: Boolean = false) = lancer(R.string.enregistre) {
        val nom = "Pixane_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
        val b = if (sansPapier) photo!!.let { Bitmap.createBitmap(it.width, it.height, Bitmap.Config.ARGB_8888) }.also { Canvas(it).let { t -> if (papier == null) poserPhoto(t); peindre(calques, t) } } else image()
        enregistrerPhoto(c, b, nom, png)
        ecran.post { modifie = false }
        texte(R.string.enregistree)
    }

    /** Copie des polices dans l'application ; la première sert tout de suite. Pas « lancer » : le texte en cours serait posé. */
    fun ajouterPolices(l: List<Uri>) {
        message = texte(R.string.lecture_polices)
        calcul.execute {
            val a = Polices.lire(c, l)
            ecran.post {
                Polices.montrer(a.polices)
                a.polices.firstOrNull()?.let { p -> texteMis = texteMis?.copy(police = p.cle, gras = false, italique = false) }
                message = listOfNotNull(
                    if (a.polices.isEmpty()) null else texte(R.string.polices_ajoutees, a.polices.size),
                    if (a.refuses == 0) null else texte(R.string.polices_refusees, a.refuses),
                ).joinToString(" ")
                echec = a.polices.isEmpty()
                version++
            }
        }
    }

    fun retirerPolice(p: Police) {
        Polices.retirer(p)
        texteMis?.let { if (it.police == p.cle) texteMis = it.copy(police = Polices.systeme[0].cle) }
        version++
    }

    /** Dessine le texte en cours par-dessus la photo, avec le dessin (un pas d'Annuler). */
    fun poserTexte() {
        poserFlottant()
        val t = texteMis ?: return
        val b = photo
        texteMis = null
        if (t.texte.isBlank() || b == null || occupe != null) return
        val r = t.place()
        val x0 = r.left.toInt().coerceIn(0, b.width); val x1 = (r.right + 1).toInt().coerceIn(0, b.width)
        val y0 = r.top.toInt().coerceIn(0, b.height); val y1 = (r.bottom + 1).toInt().coerceIn(0, b.height)
        if (x1 <= x0 || y1 <= y0) return
        garder(pasCarreaux(dessin, dessin.peindre(x0, y0, x1 - x0, y1 - y0) { t.dessiner(it) }))
        dessine()
    }

    /** Un trait vient d'être fini : ce qu'il y avait dessous, pour Annuler. */
    fun traitFini(d: Dessin, avant: List<Pair<Cadre, IntArray>>) { if (avant.isNotEmpty() && calques.any { it.dessin === d }) { garder(pasTrait(d, avant)); dessine() } }

    fun effacerDessin() { poserTexte(); if (libre() && !dessin.vide()) { garder(pasCarreaux(dessin, dessin.toutEffacer())); dessine() } }

    private fun dessine() { aDessin = calques.any { !it.dessin.vide() }; change(); version++ }

    // ---------- calques

    private fun libre() = occupe == null && !enTrait && calques.isNotEmpty()
    val calquesMax get() = photo?.let { calquesPermis(memoire, it.width, it.height) } ?: 1
    private fun mettreCalques(l: List<Calque>, n: Int) { calques = l; actif = n.coerceIn(l.indices); aDessin = l.any { !it.dessin.vide() } }
    private fun calqueNeuf(b: Bitmap) = mettreCalques(listOf(Calque(1, Dessin(b.width, b.height))), 0)
    private fun numeroLibre() = (calques.maxOfOrNull { it.numero } ?: 0) + 1

    private fun remplacer(l: List<Calque>, n: Int) { poserTexte(); garder(pasCalques(calques, actif)); mettreCalques(l, n); dessine() }

    fun prendreCalque(n: Int) { if (libre() && n != actif) { poserTexte(); actif = n; version++ } }
    fun ajouterCalque() { if (libre() && calques.size < calquesMax) remplacer(calques.toMutableList().apply { add(actif + 1, Calque(numeroLibre(), Dessin(dessin.l, dessin.h))) }, actif + 1) }
    fun dupliquerCalque() { if (libre() && calques.size < calquesMax) remplacer(calques.toMutableList().apply { add(actif + 1, this[actif].copy(numero = numeroLibre(), dessin = dessin.copie())) }, actif + 1) }
    fun bougerCalque(pas: Int) {
        val n = actif + pas
        if (libre() && n in calques.indices) remplacer(calques.toMutableList().apply { add(n, removeAt(actif)) }, n)
    }
    fun supprimerCalque() {
        if (!libre()) return
        if (calques.size == 1) remplacer(listOf(Calque(1, Dessin(dessin.l, dessin.h))), 0)
        else remplacer(calques.toMutableList().apply { removeAt(actif) }, maxOf(0, actif - 1))
    }
    /** Le calque choisi se pose sur celui de dessous, tel qu'on le voit. */
    fun fusionnerCalque() {
        if (!libre() || actif == 0) return
        val haut = calques[actif]; val bas = calques[actif - 1]
        val d = bas.dessin.copie()
        if (haut.visible) d.ajouter(haut.dessin, haut.pinceau())
        remplacer(calques.toMutableList().apply { removeAt(actif); set(actif - 1, bas.copy(dessin = d)) }, actif - 1)
    }
    /** Le curseur d'opacité est lâché. */
    fun garderOpacite() {
        val v = opaciteVue ?: return
        opaciteVue = null
        if (!libre() || calques[actif].opacite == v) return
        if (flottant == null) changerCalque(actif) { it.copy(opacite = v) }
        else { garder(pasCalques(calques, actif)); mettreCalques(calques.toMutableList().apply { set(actif, this[actif].copy(opacite = v)) }, actif); dessine() } // l'image pas encore posée garde son cadre
    }
    fun garderPhotoOpacite() {
        val v = photoOpaciteVue ?: return
        photoOpaciteVue = null
        if (libre() && papier == null && v != photoOpacite) { garder(pasPhotoOpacite(photoOpacite)); photoOpacite = v; change(); version++ }
    }
    private fun pasPhotoOpacite(v: Float): Pas = Pas(false, 1, true) { val ici = photoOpacite; photoOpacite = v; pasPhotoOpacite(ici) }

    /** Les calques tels que vus à l'écran. */
    fun calquesVus() = opaciteVue.let { v -> if (v == null) calques else calques.mapIndexed { n, c -> if (n == actif) c.copy(opacite = v) else c } }

    fun changerCalque(n: Int, f: (Calque) -> Calque) { if (libre()) remplacer(calques.toMutableList().apply { set(n, f(this[n])) }, actif) }

    // ---------- la photo, dans la liste des calques

    fun changerPhotoVue() { if (libre() && papier == null) { poserTexte(); garder(pasPhotoVue()); photoVue = !photoVue; change(); version++ } }
    private fun pasPhotoVue(): Pas = Pas(false, 1, true) { photoVue = !photoVue; pasPhotoVue() }

    /** La photo laisse la place à une page blanche ; les calques restent. « autres » : la liste des calques qui va avec. */
    private fun sansPhoto(autres: List<Calque>, n: Int) {
        val p = photo!!; val m = choix!!
        garder(pasEntier(p, m, aChoix))
        photo = feuille(p.width, p.height); choix = Bitmap.createBitmap(m.width, m.height, Bitmap.Config.ALPHA_8); aChoix = false
        papier = 0xFFFFFF; photoVue = true; photoOpacite = 1f; source = null; chercheSource = true
        mettreCalques(autres, n)
        marquePhoto++; regardee = -1
        change(true); version++
    }

    fun supprimerPhoto() { if (!libre() || papier != null) return; poserTexte(); sansPhoto(calques, actif); message = texte(R.string.photo_supprimee) }

    /** La photo devient le calque du dessous : elle se déplace, s'efface et se mélange comme les autres. */
    fun photoEnCalque() {
        if (!libre() || papier != null || calques.size >= calquesMax) return
        lancer(R.string.applique) {
            val p = photo!!
            val d = Dessin(p.width, p.height).apply { peindre(0, 0, l, h) { it.drawBitmap(p, 0f, 0f, null) } }
            surEcran { sansPhoto(listOf(Calque(numeroLibre(), d, photoVue, photoOpacite)) + calques, 0) }
            texte(R.string.photo_calque)
        }
    }

    /** Le fond de la photo (null) ou de ce calque : choisir d'abord ce que l'on garde, avec l'IA. */
    fun commencerFond(numero: Int?) {
        if (!libre()) return
        poserTexte()
        if (numero == null && !photoVue) changerPhotoVue()
        if (aChoix) vider()
        cible = numero
        fondVoulu = true
        regardee = -1 // le calque a pu changer
        volet = null; plein = false
        outil = Outil.TOUCHER
        retirer = false
        message = texte(R.string.fond_aide)
    }

    /** Ne garde que ce qui est choisi ; le reste devient transparent. */
    fun supprimerFond() {
        val n = cible
        if (!libre() || !aChoix || (n == null && (papier != null || calques.size >= calquesMax))) return
        lancer(R.string.fond_retire) {
            val m = choix!!; val p = photo!!
            val (l, h) = p.width to p.height
            val net = Bitmap.createBitmap(m.width, m.height, Bitmap.Config.ALPHA_8).apply { mettre(adoucir(m.octets(), m.width, m.height)) }
            val ote = Paint(Paint.FILTER_BITMAP_FLAG).apply { blendMode = BlendMode.DST_OUT }
            fun decouper(t: Canvas) = t.drawBitmap(net, null, RectF(0f, 0f, l.toFloat(), h.toFloat()), ote)
            val d = if (n == null) Dessin(l, h).apply { peindre(0, 0, l, h) { it.drawBitmap(p, 0f, 0f, null); decouper(it) } }
                else calques.first { it.numero == n }.dessin.copie().apply { cadre()?.let { k -> peindre(k.x, k.y, k.l, k.h, ::decouper) } }
            d.alleger()
            ia.oublier()
            surEcran {
                if (n == null) sansPhoto(listOf(Calque(numeroLibre(), d, opacite = photoOpacite)) + calques, 0)
                else {
                    val i = calques.indexOfFirst { it.numero == n }
                    remplacer(calques.toMutableList().apply { set(i, this[i].copy(dessin = d)) }, i)
                    mettreChoix(ByteArray(m.width * m.height))
                }
                onglet = Onglet.DESSIN
            }
            texte(R.string.fond_supprime)
        }
    }

    /** Ce qu'il faut ôter (Android se sert d'une image ALPHA_8 comme d'un pochoir), avec un bord d'un point de large au lieu d'un escalier. */
    private fun adoucir(v: ByteArray, l: Int, h: Int): ByteArray {
        val s = ByteArray(v.size)
        for (y in 0 until h) for (x in 0 until l) {
            var t = 0
            for (j in -1..1) for (i in -1..1) if (v[(y + j).coerceIn(0, h - 1) * l + (x + i).coerceIn(0, l - 1)].toInt() != 0) t++
            s[y * l + x] = (255 - t * 255 / 9).toByte()
        }
        return s
    }

    fun changerPapier(v: Int) { val ici = papier; if (libre() && ici != null && v != ici) { garder(pasPapier(ici)); peindrePapier(v); change() } }
    private fun peindrePapier(v: Int) { papier = v; photo!!.eraseColor(v or (0xFF shl 24)); version++ }

    fun annuler() {
        if (courbe != null) courbe = null
        else if (flottant != null) { dessin.remettre(coupe); flottant = null; version++ }
        else if (texteMis != null) texteMis = null
        else if (!reglage.neutre) oublierReglage()
        else if (enAttente) cadrer()
        else deplacer(avant, apres)
    }
    fun retablir() { if (!enAttente) deplacer(apres, avant) }

    /** Par un toucher à plusieurs doigts : jamais un changement de toute la page (rotation, recadrage…), une main posée peut y ressembler. */
    fun annulerDuBout() { if (enAttente || avant.lastOrNull()?.change == true) return; annuler() }
    fun retablirDuBout() { if (apres.lastOrNull()?.change != true) retablir() }

    // ---------- remplir, formes, sélection

    fun remplirIci(x: Int, y: Int) {
        if (!libre() || !peutDessiner()) return
        val d = dessin; val c = crayons; val verrou = calques[actif].verrou
        c.couleurUtilisee()
        lancer(R.string.remplit) {
            val a = remplir(ImageBitmap(image()), d, x, y, c.tolerance, c.couleur, c.opacite(false), verrou)
            surEcran { traitFini(d, a) }
            null
        }
    }

    fun poserCourbe() { val k = courbe ?: return; if (!libre()) return; courbe = null; tracerForme(k.points(), courbe = true) }

    fun tracerForme(p: List<Pair<Float, Float>>, courbe: Boolean = false) {
        if (!libre() || p.size < 2) return
        val d = dessin; val verrou = calques[actif].verrou
        if (!courbe && crayons.pleine && crayons.forme.fermee) {
            crayons.couleurUtilisee()
            val tout = Path()
            for (t in crayons.symetrie.copies(d.l, d.h)) p.forEachIndexed { i, (x, y) ->
                val ex = t[0] * x + t[2] * y + t[4]; val ey = t[1] * x + t[3] * y + t[5]
                if (i == 0) tout.moveTo(ex, ey) else tout.lineTo(ex, ey)
            }
            val r = RectF().also { tout.computeBounds(it, true) }
            val encre = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = crayons.couleur or (0xFF shl 24); alpha = (crayons.opacite(false) * 255).toInt()
                if (verrou) blendMode = BlendMode.SRC_ATOP
            }
            poserSur(d, r, emptyMap()) { it.drawPath(tout, encre) }
        } else {
            val t = crayons.trait(d, false, 1, verrou, droit = true)
            for ((x, y) in p) repeat(if (courbe) 1 else 2) { t.point(x, y, 0.6f, 0f, 0f) } // deux fois : les coins restent nets
            traitFini(d, t.finir())
        }
    }

    /** Dessine dans ce cadre ; « deja » : des carreaux changés juste avant, à rendre par le même Annuler. */
    private fun poserSur(d: Dessin, r: RectF, deja: Map<Int, Bitmap?>, f: (Canvas) -> Unit) {
        val x0 = (r.left - 2).toInt().coerceIn(0, d.l); val x1 = (r.right + 2).toInt().coerceIn(0, d.l)
        val y0 = (r.top - 2).toInt().coerceIn(0, d.h); val y1 = (r.bottom + 2).toInt().coerceIn(0, d.h)
        val neuf = if (x1 > x0 && y1 > y0) d.peindre(x0, y0, x1 - x0, y1 - y0, f) else emptyMap()
        val avant = neuf + deja
        if (avant.isNotEmpty()) { garder(pasCarreaux(d, avant)); dessine() }
    }

    /** Prend ce qui est entouré dans le calque : il se déplace ensuite. */
    fun couper(p: List<FloatArray>) {
        if (!libre() || !peutDessiner()) return
        val d = dessin
        val tour = Path().apply { p.forEachIndexed { i, q -> if (i == 0) moveTo(q[0], q[1]) else lineTo(q[0], q[1]) }; close() }
        val r = RectF().also { tour.computeBounds(it, true) }
        val x0 = r.left.toInt().coerceIn(0, d.l); val x1 = (r.right + 1).toInt().coerceIn(0, d.l)
        val y0 = r.top.toInt().coerceIn(0, d.h); val y1 = (r.bottom + 1).toInt().coerceIn(0, d.h)
        if (x1 - x0 < 3 || y1 - y0 < 3) return
        val b = Bitmap.createBitmap(x1 - x0, y1 - y0, Bitmap.Config.ARGB_8888)
        Canvas(b).apply { translate(-x0.toFloat(), -y0.toFloat()); clipPath(tour); d.dessiner(this, null) }
        if (ImageBitmap(b).lire(0, 0, b.width, b.height).all { it ushr 24 == 0 }) { message = texte(R.string.rien_ici); return }
        coupe = d.peindre(x0, y0, x1 - x0, y1 - y0) { it.clipPath(tour); it.drawColor(0, PorterDuff.Mode.CLEAR) }
        flottant = Flottant(b, (x0 + x1) / 2f, (y0 + y1) / 2f)
        version++
    }

    fun prendreTout() {
        if (!libre() || !peutDessiner()) return
        val k = dessin.cadre() ?: return
        val b = Bitmap.createBitmap(dessin.lire(k.x, k.y, k.l, k.h), k.l, k.h, Bitmap.Config.ARGB_8888)
        coupe = dessin.toutEffacer()
        flottant = Flottant(b, k.x + k.l / 2f, k.y + k.h / 2f)
        version++
    }

    fun poserFlottant() {
        poserCourbe()
        val f = flottant ?: return
        val c = coupe
        flottant = null
        coupe = emptyMap()
        val r = RectF(0f, 0f, f.image.width.toFloat(), f.image.height.toFloat()).also { f.matrice().mapRect(it) }
        poserSur(dessin, r, c) { f.dessiner(it) }
    }
    fun copierFlottant() { val f = flottant ?: return; poserFlottant(); flottant = f.copy(x = f.x + dessin.l / 40f, y = f.y + dessin.l / 40f) }
    fun supprimerFlottant() { if (flottant == null) return; flottant = null; val c = coupe; coupe = emptyMap(); if (c.isNotEmpty()) garder(pasCarreaux(dessin, c)); dessine() }

    /** Une image de la tablette, sur un nouveau calque, à placer. */
    fun insererImage(u: Uri) = lancer(R.string.ouverture) {
        val b = ouvrirPhoto(c, u, minOf(pointsMax, 8_000_000))
        surEcran {
            if (calques.size < calquesMax) remplacer(calques.toMutableList().apply { add(actif + 1, Calque(numeroLibre(), Dessin(dessin.l, dessin.h))) }, actif + 1)
            outil = Outil.SELECTION
            flottant = Flottant(b, dessin.l / 2f, dessin.h / 2f, minOf(0.7f * dessin.l / b.width, 0.7f * dessin.h / b.height))
        }
        null
    }

    // ---------- outils photo

    /** Le cadre de l'outil Recadrer repart de toute l'image. */
    private fun cadrer() { recadre = photo?.takeIf { outilActuel == Outil.RECADRER }?.let { Recadrage(0f, 0f, it.width.toFloat(), it.height.toFloat()) }; formeCadre = null }

    private fun oublierReglage() { reglage = Reglage(); filtre = 0; apercu = null; version++ }

    /** Un autre outil : ce qui est montré est gardé, comme un texte en cours. */
    private fun quitterPhoto() { recadre = null; if (!reglage.neutre) valider() }
    fun valider() { if (!reglage.neutre) lancer(R.string.applique) { null } }

    /** L'application passe derrière une autre. */
    var choisitPolice = false // le choix des fichiers est devant : le texte en cours attend, il n'est pas posé
    fun partir() { if (choisitPolice) { sauver(); return }; poserTexte(); if (reglage.neutre) sauver() else lancer(R.string.applique) { surEcran { sauverIci() }; null } }

    private val vues = Executors.newSingleThreadExecutor { Thread(it, "apercu") }
    private var vueEnCours = false
    private var petite: Bitmap? = null
    private var petiteDe = -1

    /** Montre ce réglage sur une copie réduite ; le calcul suivant attend le précédent, et saute ceux du milieu. */
    fun regler(r: Reglage) {
        if (occupe != null || photo == null || papier != null) return
        if (r.neutre) { oublierReglage(); return }
        reglage = r
        if (!vueEnCours) { vueEnCours = true; vueSuivante(null) }
    }

    private fun vueSuivante(libre: Bitmap?) {
        val r = reglage; val b = photo; val marque = marquePhoto
        if (r.neutre || b == null) { vueEnCours = false; return }
        vues.execute {
            val p = petite?.takeIf { petiteDe == marque } ?: b.reduite(1600).also { petite = it; petiteDe = marque }
            val a = libre?.takeIf { it.width == p.width && it.height == p.height } ?: Bitmap.createBitmap(p.width, p.height, Bitmap.Config.ARGB_8888)
            regler(ImageBitmap(p), ImageBitmap(a), r)
            ecran.post {
                val avant = apercu
                val bon = !reglage.neutre && marquePhoto == marque
                if (bon) { apercu = a; version++ }
                if (bon && reglage == r) vueEnCours = false else vueSuivante(if (bon) avant else a)
            }
        }
    }

    fun automatique(): Reglage = automatique(ImageBitmap(photo!!.reduite(400)))

    /** Sur le fil de calcul. */
    private fun poserReglage(r: Reglage) {
        dire(R.string.applique)
        val b = photo!!
        val n = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        regler(ImageBitmap(b), ImageBitmap(n), r)
        n.setHasAlpha(b.hasAlpha())
        ia.oublier()
        surEcran { garder(pasEntier(b, choix!!, aChoix)); photo = n; oublierReglage(); papier = null; marquePhoto++; change(true) }
    }

    /** Photo, calques et original : tout bouge ensemble. */
    private fun transformer(quoi: Int, m: Matrix, l: Int, h: Int) = lancer(quoi) {
        val p = photo!!
        val b = p.transformee(m, l, h)
        val o = origine!!.let { x -> x.transformee(Matrix(m).apply { preScale(p.width / x.width.toFloat(), p.height / x.height.toFloat()) }, l, h) }
        val c = calques.map { it.copy(dessin = it.dessin.transforme(m, l, h)) }
        val (ml, mh) = Masque.taille(l, h)
        val vide = Bitmap.createBitmap(ml, mh, Bitmap.Config.ALPHA_8)
        ia.oublier()
        surEcran {
            garder(pasEntier(p, choix!!, aChoix))
            photo = b; origine = o; choix = vide; aChoix = false; marquePhoto++; source = null; chercheSource = true
            mettreCalques(c, actif); cadrer(); change(true); ajuster++
        }
        null
    }

    fun recadrer() {
        val r = recadre ?: return; val b = photo ?: return
        val x = r.x.toInt(); val y = r.y.toInt()
        val l = Math.round(r.l).coerceIn(1, b.width - x); val h = Math.round(r.h).coerceIn(1, b.height - y)
        transformer(R.string.recadre, (if (r.angle == 0f) Matrix() else r.redresse(b.width, b.height)).apply { postTranslate(-x.toFloat(), -y.toFloat()) }, l, h)
    }

    fun tourner(a: Float) {
        val b = photo ?: return
        transformer(R.string.applique, Matrix().apply { setRotate(a); if (a > 0) postTranslate(b.height.toFloat(), 0f) else postTranslate(0f, b.width.toFloat()) }, b.height, b.width)
    }

    fun miroir(cote: Boolean) {
        val b = photo ?: return
        val m = Matrix()
        if (cote) { m.setScale(-1f, 1f); m.postTranslate(b.width.toFloat(), 0f) } else { m.setScale(1f, -1f); m.postTranslate(0f, b.height.toFloat()) }
        transformer(R.string.applique, m, b.width, b.height)
    }

    fun prendreSource(x: Float, y: Float) { source = floatArrayOf(x, y); decalage = null; chercheSource = false; message = texte(R.string.source_prise); version++ }

    fun taillePinceau() = tailleRetouche * (photo?.let { maxOf(it.width, it.height) } ?: 2560) / 2560f

    /** Commence une retouche de la photo en (x, y) ; null : impossible, la raison est dite en bas de l'écran. */
    fun retoucher(x: Float, y: Float): Trait? {
        val b = photo
        if (b == null || papier != null) { message = texte(R.string.pas_photo); return null }
        if (retouche == Retouche.TAMPON && decalage == null) decalage = (source ?: return null).let { floatArrayOf(it[0] - x, it[1] - y) }
        val d = decalage ?: floatArrayOf(0f, 0f)
        val v = Dessin(b.width, b.height)
        voile = v
        return Pinceau(ImageBitmap(b), v, retouche, taillePinceau(), forceRetouche, Math.round(d[0]), Math.round(d[1]))
    }

    fun renoncerRetouche() { voile = null }

    fun retoucheFinie(avant: List<Pair<Cadre, IntArray>>) {
        voile = null
        if (avant.isEmpty()) return
        garder(pasMorceaux(avant.map { (k, p) -> k to Bitmap.createBitmap(p, k.l, k.h, Bitmap.Config.ARGB_8888) }, null))
        marquePhoto++
        calcul.execute { ia.oublier() }
        change(true); version++
    }

    // ---------- historique

    private fun deplacer(de: ArrayDeque<Pas>, vers: ArrayDeque<Pas>) {
        if (occupe != null || enTrait || de.isEmpty()) return
        val p = de.removeLast()
        vers.addLast(p.faire())
        if (p.modifie) { aDessin = calques.any { !it.dessin.vide() }; change() }
        if (p.change) calcul.execute { ia.oublier() }
        regardee = -1
        historique()
        version++
    }

    private fun garder(p: Pas) {
        avant.addLast(p)
        apres.clear()
        // beaucoup de traits, mais pas toute la mémoire ; au plus 30 pas qui gardent des images
        while (avant.size > 1 && (avant.size > 200 || avant.sumOf { it.poids } > reserve || avant.sumOf { it.images } > memoire / 12 || avant.count { it.poids == 0L } > 30)) avant.removeFirst()
        historique()
    }

    private fun historique() { peutAnnuler = avant.isNotEmpty(); peutRetablir = apres.isNotEmpty() }

    /** Garde le choix d'avant un changement (celui donné, ou celui du moment). */
    fun garderChoix(v: ByteArray = choix!!.octets()) = garder(pasChoix(v))

    /** Le pinceau vient de peindre directement sur le choix. */
    fun choixPeint() { aChoix = !choix!!.masque().vide(); version++ }

    private fun mettreChoix(v: ByteArray) { choix!!.mettre(v); aChoix = v.any { it.toInt() != 0 }; version++ }

    private fun pasChoix(v: ByteArray): Pas = Pas(false, v.size.toLong()) { val ici = choix!!.octets(); mettreChoix(v); pasChoix(ici) }

    private fun pasPapier(v: Int): Pas = Pas(true) { val ici = papier!!; peindrePapier(v); pasPapier(ici) }

    private fun pasCalques(l: List<Calque>, n: Int): Pas = Pas(false, 1, true) { val ici = pasCalques(calques, actif); mettreCalques(l, n); ici }

    private fun pasMorceaux(m: List<Pair<Cadre, Bitmap>>, v: ByteArray?, feuille: Int? = papier): Pas = Pas(true) {
        val b = ImageBitmap(photo!!)
        val inverse = ArrayList<Pair<Cadre, Bitmap>>()
        for ((k, p) in m.asReversed()) {
            inverse.add(k to Bitmap.createBitmap(b.lire(k.x, k.y, k.l, k.h), k.l, k.h, Bitmap.Config.ARGB_8888))
            b.ecrire(k.x, k.y, k.l, k.h, ImageBitmap(p).lire(0, 0, k.l, k.h))
        }
        val ici = v?.let { choix!!.octets() }
        if (v != null) mettreChoix(v)
        val f = papier
        papier = feuille
        marquePhoto++
        pasMorceaux(inverse, ici, f)
    }

    private fun pasTrait(d: Dessin, t: List<Pair<Cadre, IntArray>>): Pas = Pas(false, t.sumOf { it.second.size * 4L }, true) {
        val ici = t.map { (k, _) -> k to d.lire(k.x, k.y, k.l, k.h) }
        for ((k, p) in t) d.ecrire(k.x, k.y, k.l, k.h, p)
        pasTrait(d, ici)
    }

    private fun pasCarreaux(d: Dessin, m: Map<Int, Bitmap?>): Pas = Pas(false, modifie = true) { pasCarreaux(d, d.remettre(m)) }

    private fun pasEntier(b: Bitmap, m: Bitmap, a: Boolean, l: List<Calque> = calques, n: Int = actif, feuille: Int? = papier, o: Bitmap? = origine, vue: Boolean = photoVue, op: Float = photoOpacite): Pas = Pas(true, images = b.allocationByteCount.toLong()) {
        val inverse = pasEntier(photo!!, choix!!, aChoix)
        val forme = b.width != photo!!.width || b.height != photo!!.height
        photo = b; origine = o; choix = m; aChoix = a; papier = feuille; photoVue = vue; photoOpacite = op; mettreCalques(l, n); marquePhoto++; cadrer(); if (forme) ajuster++
        inverse
    }

    private fun surEcran(f: () -> Unit) { val t = FutureTask(f, Unit); ecran.post(t); t.get() }
}
