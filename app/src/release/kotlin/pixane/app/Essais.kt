package pixane.app

import androidx.compose.runtime.Composable

/** Les captures annotées n'existent que dans la version d'essai (src/debug). */
@Composable
fun Essais(contenu: @Composable () -> Unit) = contenu()
