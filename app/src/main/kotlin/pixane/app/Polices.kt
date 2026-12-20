package pixane.app

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/** Une police : d'Android (fichier = null) ou ajoutée. « cle » : gardée dans le texte en cours. */
class Police(val cle: String, val nom: String, val base: Typeface, val fichier: File? = null)

/**
 * Polices au choix : celles de toutes les tablettes Android, puis celles ajoutées (TrueType, OpenType), copiées dans
 * l'application. Aucune n'est livrée : chacun ajoute les siennes, selon leur licence.
 */
object Polices {
    private const val MAXI = 60 shl 20 // octets par police (les polices chinoises ou japonaises sont grosses)
    private const val MAXI_LOT = 100
    val systeme = listOf("Sans" to "sans-serif", "Serif" to "serif", "Condensed" to "sans-serif-condensed", "Mono" to "monospace", "Casual" to "casual", "Cursive" to "cursive")
        .map { (nom, cle) -> Police(cle, nom, Typeface.create(cle, Typeface.NORMAL)) }
    val ajoutees = mutableStateListOf<Police>()
    private var lues = false

    fun trouver(cle: String): Police = ajoutees.firstOrNull { it.cle == cle } ?: systeme.firstOrNull { it.cle == cle } ?: systeme[0]

    private fun dossier(c: Context) = File(c.filesDir, "polices")

    /** Les polices déjà ajoutées, lues une seule fois, hors du fil de l'écran. */
    suspend fun charger(c: Context) {
        if (lues) return
        lues = true
        montrer(withContext(Dispatchers.IO) {
            dossier(c).listFiles { f -> f.extension == "partiel" }?.forEach { it.delete() } // copie interrompue
            dossier(c).listFiles { f -> f.extension == "police" }.orEmpty().mapNotNull(::ouvrir)
        })
    }

    private fun ouvrir(f: File): Police? = runCatching {
        Typeface.Builder(f).build()?.let { Police(f.name, nom(f.readBytes()) ?: f.nameWithoutExtension, it, f) }
    }.getOrNull()

    /** Ce qu'a donné un ajout : les polices lues (nouvelles ou déjà là) et le nombre de fichiers refusés. */
    class Ajout(val polices: List<Police>, val refuses: Int)

    /** Lit et copie des fichiers .ttf, .otf, .ttc, ou des .zip qui en contiennent. Hors du fil de l'écran. */
    fun lire(c: Context, choisis: List<Uri>): Ajout {
        val l = LinkedHashMap<String, Police>()
        var refuses = 0
        fun une(octets: ByteArray?) {
            val p = octets?.takeIf(::estPolice)?.let { copier(c, it) }
            if (p != null) l[p.cle] = p else refuses++
        }
        for (u in choisis) {
            val ok = runCatching {
                c.contentResolver.openInputStream(u)!!.buffered().use { flux ->
                    flux.mark(4)
                    val zip = flux.read() == 'P'.code && flux.read() == 'K'.code
                    flux.reset()
                    if (!zip) une(borner(flux))
                    else ZipInputStream(flux).let { z ->
                        var n = 0
                        while (n < MAXI_LOT) {
                            val e = z.nextEntry ?: break
                            val nom = e.name.substringAfterLast('/')
                            // « ._x.ttf » : fichiers cachés des archives faites sur Mac
                            if (e.isDirectory || nom.startsWith(".") || nom.substringAfterLast('.').lowercase() !in listOf("ttf", "otf", "ttc")) continue
                            une(borner(z)); n++
                        }
                        if (n == 0) refuses++
                    }
                }
            }.isSuccess
            if (!ok) refuses++
        }
        return Ajout(l.values.toList(), refuses)
    }

    private fun borner(f: InputStream): ByteArray? {
        val sortie = java.io.ByteArrayOutputStream()
        val bloc = ByteArray(1 shl 16)
        while (true) {
            val n = f.read(bloc)
            if (n < 0) return sortie.toByteArray()
            sortie.write(bloc, 0, n)
            if (sortie.size() > MAXI) return null
        }
    }

    private fun copier(c: Context, octets: ByteArray): Police? {
        // nom tiré du contenu : la même police ajoutée deux fois ne compte qu'une fois
        val cle = MessageDigest.getInstance("SHA-256").digest(octets).take(10).joinToString("") { "%02x".format(it) } + ".police"
        val f = File(dossier(c).apply { mkdirs() }, cle)
        if (!f.exists()) {
            val partiel = File(f.path + ".partiel")
            partiel.writeBytes(octets)
            if (!partiel.renameTo(f)) { partiel.delete(); return null }
        }
        return ouvrir(f) ?: run { f.delete(); null }
    }

    /** Montre les polices lues (fil de l'écran). */
    fun montrer(l: List<Police>) {
        val toutes = (ajoutees + l.filter { p -> ajoutees.none { it.cle == p.cle } }).sortedBy { it.nom.lowercase() }
        ajoutees.clear(); ajoutees.addAll(toutes)
    }

    fun retirer(p: Police) { ajoutees.removeAll { it.cle == p.cle }; p.fichier?.delete() }

    private fun estPolice(o: ByteArray) = o.size > 100 && u32(o, 0) in listOf(0x00010000L, 0x4F54544FL /* OTTO */, 0x74727565L /* true */, 0x74746366L /* ttcf */)

    private fun u16(o: ByteArray, i: Int) = (o[i].toInt() and 255 shl 8) or (o[i + 1].toInt() and 255)
    private fun u32(o: ByteArray, i: Int) = (u16(o, i).toLong() shl 16) or u16(o, i + 2).toLong()

    /** Nom complet écrit dans la police (table « name »), par exemple « Lobster Two Bold Italic » ; null s'il n'y en a pas. */
    fun nom(o: ByteArray): String? = runCatching {
        val debut = if (u32(o, 0) == 0x74746366L) u32(o, 12).toInt() else 0
        val table = (0 until u16(o, debut + 4)).map { debut + 12 + it * 16 }.first { u32(o, it) == 0x6E616D65L }
        val base = u32(o, table + 8).toInt()
        val textes = base + u16(o, base + 4)
        var mieux: Pair<Int, String>? = null
        for (i in 0 until u16(o, base + 2)) {
            val e = base + 6 + i * 12
            val genre = u16(o, e + 6)
            if (genre != 4 && genre != 1) continue
            val systeme = u16(o, e)
            val anglais = systeme == 3 && u16(o, e + 4) == 0x409
            val t = String(o, textes + u16(o, e + 10), u16(o, e + 8), if (systeme == 1) Charsets.ISO_8859_1 else Charsets.UTF_16BE).trim()
            val note = (if (genre == 4) 4 else 0) + (if (anglais) 2 else if (systeme == 3) 1 else 0)
            if (t.isNotEmpty() && note > (mieux?.first ?: -1)) mieux = note to t
        }
        mieux?.second?.filter { !it.isISOControl() }?.take(60)
    }.getOrNull()?.ifBlank { null }
}
