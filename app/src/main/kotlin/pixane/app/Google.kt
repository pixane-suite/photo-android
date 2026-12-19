package pixane.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import pixane.coeur.Cadre
import pixane.coeur.Interrompu
import pixane.coeur.Masque
import pixane.coeur.elargir
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/*
 * Deuxième façon d'utiliser une autre IA : directement, avec la clé API (jeton) de l'utilisateur, qui paie à l'usage.
 * Seule adresse acceptée par l'application : celle de Google (res/xml/reseau.xml).
 */

/** Faux dans une version sans accès à Internet : la clé n'y est même pas proposée. */
fun internetPermis(c: Context) = c.checkSelfPermission(Manifest.permission.INTERNET) == PackageManager.PERMISSION_GRANTED

/** La clé de l'utilisateur, chiffrée par la tablette (Android Keystore) ; jamais affichée ni écrite dans un journal. */
class CleGoogle(c: Context) {
    private val p = c.getSharedPreferences("cle_google", Context.MODE_PRIVATE)
    val presente get() = p.contains("cle")

    private fun coffre(): SecretKey {
        val k = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (k.getKey(NOM, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(NOM, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build(),
            )
        }.generateKey()
    }

    fun garder(cle: String) {
        val x = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, coffre()) }
        p.edit().putString("cle", Base64.encodeToString(x.iv + x.doFinal(cle.trim().toByteArray()), Base64.NO_WRAP)).apply()
    }

    fun lire(): String? = try {
        val b = Base64.decode(p.getString("cle", null)!!, Base64.NO_WRAP)
        val x = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, coffre(), GCMParameterSpec(128, b, 0, 12)) }
        String(x.doFinal(b, 12, b.size - 12))
    } catch (_: Exception) { null }

    fun effacer() {
        p.edit().clear().apply()
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(NOM)
    }

    private companion object { const val NOM = "pixane-cle-google" }
}

class ErreurService(val quoi: Int, val detail: String = "") : IOException(detail)

object Google {
    private const val MODELE = "gemini-nano-banana-3"
    var adresse = "https://generativelanguage.googleapis.com" // changée seulement par la version d'essai (faux service sur le PC)
    @Volatile private var enCours: HttpURLConnection? = null

    fun couper() { enCours?.disconnect() }

    /** Un seul envoi, jamais recommencé tout seul : chaque demande est facturée à l'utilisateur. */
    fun demander(cle: String, demande: String, e: Envoi, continuer: () -> Boolean): Bitmap {
        val image = JSONObject().put("type", "image").put("mime_type", "image/jpeg").put("data", Base64.encodeToString(e.fichier.readBytes(), Base64.NO_WRAP))
        val grande = maxOf(e.apercu.width, e.apercu.height) > 1400
        val corps = JSONObject().put("model", MODELE)
            .put("store", false) // sinon Google garde la demande et la photo dans le compte
            .put("input", JSONArray().put(JSONObject().put("type", "text").put("text", demande)).put(image))
            .put("response_format", JSONObject().put("type", "image").put("mime_type", "image/jpeg").put("image_size", if (grande) "2K" else "1K"))
            .toString().toByteArray()
        val u = URL("$adresse/v1beta/interactions").openConnection() as HttpURLConnection
        enCours = u
        try {
            if (!continuer()) throw Interrompu()
            u.requestMethod = "POST"
            u.instanceFollowRedirects = false
            u.connectTimeout = 20_000; u.readTimeout = 300_000
            u.doOutput = true
            u.setFixedLengthStreamingMode(corps.size)
            u.setRequestProperty("Content-Type", "application/json")
            u.setRequestProperty("Api-Revision", "2026-05-20")
            u.setRequestProperty("x-goog-api-key", cle)
            u.outputStream.use { it.write(corps) }
            val code = u.responseCode
            if (code != 200) throw refus(code, u.errorStream?.use { it.readBytes().decodeToString() }.orEmpty())
            return lire(u.inputStream.use { it.readBytes().decodeToString() })
        } catch (x: ErreurService) {
            throw x
        } catch (x: IOException) {
            throw if (continuer()) ErreurService(R.string.hors_ligne) else Interrompu()
        } finally {
            enCours = null
            u.disconnect()
        }
    }

    private fun refus(code: Int, brut: String): ErreurService {
        val m = try { JSONObject(brut).getJSONObject("error").optString("message") } catch (_: JSONException) { "" }
        val quoi = when {
            code == 401 || code == 403 || m.contains("API key", true) -> R.string.cle_refusee
            code == 402 || code == 429 -> R.string.quota
            else -> R.string.service_refuse
        }
        return ErreurService(quoi, "$code ${m.take(200)}".trim())
    }

    private fun lire(brut: String): Bitmap {
        val dits = StringBuilder()
        var trouvee: String? = null
        try {
            val s = JSONObject(brut).optJSONArray("steps") ?: JSONArray()
            for (i in 0 until s.length()) {
                val t = s.getJSONObject(i)
                if (t.optString("type") != "model_output") continue
                val c = t.optJSONArray("content") ?: continue
                for (j in 0 until c.length()) {
                    val o = c.getJSONObject(j)
                    if (o.optString("type") == "image" && o.has("data")) trouvee = o.getString("data")
                    if (o.optString("type") == "text") dits.append(o.optString("text")).append(' ')
                }
            }
        } catch (_: JSONException) { throw ErreurService(R.string.sans_image) }
        val b = trouvee?.let { try { Base64.decode(it, Base64.DEFAULT) } catch (_: IllegalArgumentException) { null } }
        return b?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } ?: throw ErreurService(R.string.sans_image, dits.toString().trim().take(200))
    }
}

/** Le résultat posé seulement là où c'est choisi, bord adouci : le reste de la photo ne change pas d'un point. */
fun poserResultat(b: Bitmap, choix: Masque, resultat: Bitmap): Pair<Cadre, Bitmap> {
    val r = maxOf(2, maxOf(choix.l, choix.h) / 250) // largeur du bord adouci
    val m = choix.elargir(2 * r)
    var x0 = m.l; var y0 = m.h; var x1 = 0; var y1 = 0
    for (i in m.v.indices) if (m.v[i].toInt() != 0) {
        val x = i % m.l; val y = i / m.l
        x0 = minOf(x0, x); x1 = maxOf(x1, x); y0 = minOf(y0, y); y1 = maxOf(y1, y)
    }
    val ex = b.width / m.l.toFloat(); val ey = b.height / m.h.toFloat()
    val gx = (x0 * ex).toInt(); val gy = (y0 * ey).toInt()
    val k = Cadre(gx, gy, minOf(b.width, ((x1 + 1) * ex).toInt() + 1) - gx, minOf(b.height, ((y1 + 1) * ey).toInt() + 1) - gy)
    val neuf = Bitmap.createBitmap(k.l, k.h, Bitmap.Config.ARGB_8888)
    Canvas(neuf).drawBitmap(
        resultat, Matrix().apply { setScale(b.width / resultat.width.toFloat(), b.height / resultat.height.toFloat()); postTranslate(-k.x.toFloat(), -k.y.toFloat()) },
        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
    )
    fun dedans(x: Int, y: Int) = x in 0 until m.l && y in 0 until m.h && m.v[y * m.l + x].toInt() != 0
    val v = IntArray(k.l); val w = IntArray(k.l)
    for (y in 0 until k.h) {
        b.getPixels(v, 0, k.l, k.x, k.y + y, k.l, 1)
        neuf.getPixels(w, 0, k.l, 0, y, k.l, 1)
        val cy = ((k.y + y) / ey).toInt()
        for (x in 0 until k.l) {
            val cx = ((k.x + x) / ex).toInt()
            if (!dedans(cx, cy)) continue
            // part de « choisi » tout autour : 1 au milieu, 0 au bord
            var n = 0; var t = 0
            for (j in -r..r step (r + 1) / 2) for (i in -r..r step (r + 1) / 2) { t++; if (dedans(cx + i, cy + j)) n++ }
            val p = ((n / t.toFloat() - 0.5f) * 510).toInt().coerceIn(0, 255)
            fun c(d: Int) = (((v[x] shr d and 255) * (255 - p) + (w[x] shr d and 255) * p + 127) / 255) shl d
            v[x] = 0xFF000000.toInt() or c(16) or c(8) or c(0)
        }
        neuf.setPixels(v, 0, k.l, 0, y, k.l, 1)
    }
    return k to neuf
}
