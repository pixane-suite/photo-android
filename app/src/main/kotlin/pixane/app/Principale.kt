package pixane.app

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.AndroidViewModel

/** Garde la photo en cours quand l'écran tourne ou change de thème. */
class Garde(a: Application) : AndroidViewModel(a) { val etat = Etat(a) }

/** L'écran garde son sens, même si la tablette tourne ; sinon il suit la tablette, comme Android le permet. */
fun Activity.tenirEcran(oui: Boolean) { requestedOrientation = if (oui) ActivityInfo.SCREEN_ORIENTATION_LOCKED else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }

tailrec fun Context.activite(): Activity? = this as? Activity ?: (this as? ContextWrapper)?.baseContext?.activite()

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
        if (Reglages(this)[Reglages.Entree.ECRAN]) tenirEcran(true)
        setContent { Theme { Essais { Ecran(garde.etat) } } }
        if (s == null) recevoir(intent)
    }

    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(ev: KeyEvent): Boolean {
        if (Reglages(this)[Reglages.Entree.CLAVIER] && touche(garde.etat, ev, getSystemService(InputMethodManager::class.java).isAcceptingText)) return true
        return super.dispatchKeyEvent(ev)
    }

    override fun onWindowFocusChanged(la: Boolean) {
        super.onWindowFocusChanged(la)
        if (!la) garde.etat.espace = false // la touche peut être relâchée ailleurs
    }

    override fun onProvideKeyboardShortcuts(data: MutableList<KeyboardShortcutGroup>, menu: Menu?, deviceId: Int) {
        super.onProvideKeyboardShortcuts(data, menu, deviceId)
        if (Reglages(this)[Reglages.Entree.CLAVIER]) data.add(KeyboardShortcutGroup(
            getString(R.string.app), RACCOURCIS.filter { it.lettre != 0 }.map { KeyboardShortcutInfo(getString(it.nom), it.lettre, KeyEvent.META_CTRL_ON) },
        ))
    }

    override fun onStop() {
        super.onStop()
        garde.etat.partir()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        recevoir(intent)
    }

    /** « Ouvrir avec » ou « Partager » ; le travail en cours est gardé dans « Mes dessins ». */
    private fun recevoir(i: Intent) {
        val u = i.data ?: when {
            i.action != Intent.ACTION_SEND -> null
            Build.VERSION.SDK_INT >= 33 -> i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else -> @Suppress("DEPRECATION") i.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        if (u != null) if (garde.etat.occupe != null) garde.etat.recue = u else garde.etat.ouvrir(u)
    }
}
