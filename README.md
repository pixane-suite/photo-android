# Pixane Photo pour tablette Android

![Une voiture de course, moitié photo, moitié dessin au crayon](docs/presentation.jpg)

*Merci à **Alf van Beem** pour la photo ([« Maserati 250F pic1 »](https://commons.wikimedia.org/wiki/File:Maserati_250F_pic1.jpg), Wikimedia Commons, domaine public). La moitié droite est tracée par un programme, avec le crayon de Pixane Photo. Aucun lien avec la marque de la voiture. / Thank you to **Alf van Beem** for the photo (public domain). The right half is drawn by a script, with the Pixane Photo pencil. No link with the maker of the car.*

Version allégée de Pixane Photo (Suite Pixane), en trois onglets sur la même image :

- **Photo** : recadrer, redresser, tourner, miroir ; lumière et couleurs (neuf réglages et « Auto ») ; filtres ; retouche au pinceau (tampon, flou, netteté, éclaircir, assombrir) ; texte ;
- **Dessin** : 11 crayons et pinceaux (crayon, stylo, plume, calligraphie, feutre, surligneur, fusain, pastel, gouache, aquarelle, aérographe) et ses propres crayons ; pression et inclinaison du stylet ; calques, opacité et mélanges ; gomme, estompe, remplissage, formes, sélection à déplacer, agrandir ou tourner, image insérée, symétrie, pipette ; sur une photo ou une page blanche, aussi en plein écran, pour droitier ou gaucher ; le dessin reste par-dessus la photo, qui ne change pas ;
- **IA** : choisir un objet d'un toucher, l'entourer ou le peindre, l'effacer, agrandir l'image. L'IA tourne sur la tablette.

Le travail est gardé tout seul sur la tablette et se retrouve dans « Mes dessins ». La photo d'origine n'est jamais remplacée.

Au stylet, au doigt, à la souris, au pavé tactile et au clavier ; chacun (sauf le stylet) s'éteint dans les Réglages, où se trouve aussi la liste des raccourcis.

*A light version of Pixane Photo, with three tabs on the same image: **Photo** (crop, straighten, turn, mirror, light and colours, filters, retouching brushes, text), **Drawing** (11 pencils and brushes plus your own, pen pressure and tilt, layers and blend modes, eraser, smudge, fill, shapes, selection, inserted image, symmetry, colour picker, on a photo or a blank page, also full screen, right- or left-handed; the drawing stays above the photo) and **AI** (select an object, erase it, upscale, computed on the tablet). Work is saved automatically and found again in “My drawings”; the original photo is never replaced. Works with a pen, fingers, a mouse, a touchpad and a keyboard; each one except the pen can be turned off in the Settings, which also list the shortcuts.*

En cours, pas publiée. Licence Pixane 1.3 (voir LICENSE).

- `coeur` : les calculs, sans Android ; `banc` : essai des calculs sur PC ; `app` : l'application.
- Provisoire, version d'essai seulement (`app/src/debug`) : banc d'essai et captures annotées.
- Composants : ONNX Runtime (MIT), Jetpack Compose et Kotlin (Apache 2.0) ; modèles SAM 2.1 tiny (Apache 2.0), LaMa (Apache 2.0), Real-ESRGAN (BSD-3) ; textes dans LICENCES_TIERS.md.

Réglages (bouton « A » en haut à droite) : 7 couleurs au choix (bordeaux d'office), toute l'interface de 75 à 200 %, texte de 80 à 150 %, quatre tailles d'icônes.

## Autre IA (facultatif, éteint d'office)

Sans rien faire, tout est calculé sur la tablette et rien n'est envoyé. Celui qui le veut peut activer « Autre IA » dans les Réglages :

- **Avec un abonnement** (Gemini, ChatGPT… au choix) : Pixane Photo remet une copie de la photo à l'application de cette IA, déjà installée sur la tablette, par le partage d'Android.
- **Avec un jeton (clé API) de Google**, payé à l'usage et différent d'un abonnement : la demande s'écrit dans Pixane Photo et le résultat revient dans la photo. Pour l'instant dans la version d'essai seulement ; la version publiée n'a pas accès à Internet.

Avant chaque envoi, l'image exacte est montrée (sans position, date ni nom d'appareil) et il faut confirmer. La clé est chiffrée sur la tablette.

**Responsabilité** : c'est l'utilisateur qui décide d'envoyer une photo, laquelle et à qui. Pixane ne reçoit rien, ne contrôle pas ces sociétés, n'a aucun lien avec elles et n'est pas responsable des informations qui leur sont envoyées ni de ce qu'elles en font. Leurs conditions, leurs tarifs et leur âge minimum s'appliquent. N'envoyez pas la photo d'une personne sans son accord.

## Another AI (optional, off by default)

Out of the box, everything is computed on the tablet and nothing is sent. Those who want to can turn on “Another AI” in the Settings:

- **With a subscription** (Gemini, ChatGPT… your choice): Pixane Photo hands a copy of the photo to that AI's app, already installed on the tablet, through Android sharing.
- **With a Google token (API key)**, billed per use and separate from a subscription: the request is written in Pixane Photo and the result comes back into the photo. For now in the test version only; the published version has no Internet access.

Before each photo is sent, the exact image is shown (no location, date or device name) and must be confirmed. The key is encrypted on the tablet.

**Responsibility**: the user alone decides to send a photo, which one and to whom. Pixane receives nothing, does not control these companies, has no link with them and is not responsible for the information sent to them or for what they do with it. Their terms, prices and age limits apply. Do not send a photo of someone without their consent.
