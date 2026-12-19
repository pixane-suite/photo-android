package pixane.app

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.AndroidViewModel

/** Garde la photo en cours quand l'écran tourne ou change de thème. */
class Garde(a: Application) : AndroidViewModel(a) { val etat = Etat(a) }

class Principale : ComponentActivity() {
    private val garde: Garde by viewModels()

    /** Tailles choisies : pour toute l'application, petites fenêtres et menus compris. */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        applyOverrideConfiguration(Reglages(base).configuration(base.resources.configuration))
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        enableEdgeToEdge()
        setContent { Theme { Essais { Ecran(garde.etat) } } }
        if (s == null) recevoir(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        recevoir(intent)
    }

    /** « Ouvrir avec » ou « Partager » ; demande avant de remplacer une photo modifiée. */
    private fun recevoir(i: Intent) {
        val u = i.data ?: when {
            i.action != Intent.ACTION_SEND -> null
            Build.VERSION.SDK_INT >= 33 -> i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else -> @Suppress("DEPRECATION") i.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        if (u != null) if (garde.etat.modifie || garde.etat.occupe != null) garde.etat.recue = u else garde.etat.ouvrir(u)
    }
}
