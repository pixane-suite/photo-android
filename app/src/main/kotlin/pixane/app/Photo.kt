package pixane.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.MediaStore
import pixane.coeur.Image
import pixane.coeur.Masque
import java.nio.ByteBuffer
import kotlin.math.sqrt

class ImageBitmap(val b: Bitmap) : Image {
    override val l get() = b.width
    override val h get() = b.height
    override fun lire(x: Int, y: Int, l: Int, h: Int) = IntArray(l * h).also { b.getPixels(it, 0, l, x, y, l, h) }
    override fun ecrire(x: Int, y: Int, l: Int, h: Int, px: IntArray) = b.setPixels(px, 0, l, x, y, l, h)
}

/** Ouvre une photo, droite (l'orientation de l'appareil est appliquée), réduite si elle dépasse « pointsMax ». */
fun ouvrirPhoto(c: Context, uri: Uri, pointsMax: Int): Bitmap {
    val b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.contentResolver, uri)) { d, info, _ ->
        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        d.isMutableRequired = true
        d.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        val n = info.size.width.toLong() * info.size.height
        if (n > pointsMax) {
            val e = sqrt(pointsMax / n.toDouble())
            d.setTargetSize((info.size.width * e).toInt(), (info.size.height * e).toInt())
        }
    }
    return if (b.config == Bitmap.Config.ARGB_8888) b else b.copy(Bitmap.Config.ARGB_8888, true)
}

/** Toujours un nouveau fichier : la photo d'origine n'est jamais remplacée. */
fun enregistrerPhoto(c: Context, b: Bitmap, nom: String, png: Boolean, dossier: String = "Pictures/Pixane"): Uri {
    val v = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, nom + if (png) ".png" else ".jpg")
        put(MediaStore.Images.Media.MIME_TYPE, if (png) "image/png" else "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, dossier)
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val r = c.contentResolver
    val uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: error("MediaStore")
    try {
        r.openOutputStream(uri)!!.use { check(b.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 95, it)) }
        r.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
    } catch (e: Throwable) {
        r.delete(uri, null, null)
        throw e
    }
    return uri
}

/** Les octets d'une image ALPHA_8, sans les bouts de ligne inutiles. */
fun Bitmap.octets(): ByteArray {
    val brut = ByteArray(rowBytes * height)
    copyPixelsToBuffer(ByteBuffer.wrap(brut))
    if (rowBytes == width) return brut
    return ByteArray(width * height).also { for (y in 0 until height) System.arraycopy(brut, y * rowBytes, it, y * width, width) }
}

fun Bitmap.mettre(v: ByteArray) {
    val brut = if (rowBytes == width) v
    else ByteArray(rowBytes * height).also { for (y in 0 until height) System.arraycopy(v, y * width, it, y * rowBytes, width) }
    copyPixelsFromBuffer(ByteBuffer.wrap(brut))
}

fun Bitmap.masque() = Masque(width, height, octets())
