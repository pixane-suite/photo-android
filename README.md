# Pixane Photo pour tablette Android

**Français** · [English](README.en.md)

Fait partie de la **[Suite Pixane](https://github.com/pixane-suite)** : des logiciels gratuits qui se ressemblent. C'est la version tablette, plus légère, de [Pixane Photo pour Windows](https://github.com/pixane-suite/photo).

> [!WARNING]
> **Version 0.2.2, en cours de développement.** Elle retouche, dessine et efface des objets, mais des fonctions manquent encore et il reste sûrement des défauts. Essayée sur une seule tablette pour l'instant : [vos retours](../../issues) sont les bienvenus.

![Une voiture de course, moitié photo, moitié dessin au crayon](docs/presentation.jpg)

**Retouche photo et dessin** pour tablette Android, avec une intelligence artificielle **calculée sur la tablette elle-même**. Interface en français et en anglais.

> **Rien n'est envoyé.** Pas de compte, pas de publicité, pas de statistiques, et **pas d'accès à Internet** : l'autorisation n'existe même pas dans l'application.

**[Télécharger](../../releases)** · **[13 tutoriels illustrés](#par-où-commencer)** · **[Guide](#guide)**

## Un tableau peint avec ses pinceaux

![Le tableau se peint dans l'application : pinceaux, couleurs, calques](docs/voilier.webp)

*Filmé dans l'application. Ce voilier est entièrement imaginaire : aucune photo n'a servi. Un programme a donné les coups de pinceau (166 000) aux vrais pinceaux de Pixane Photo, sur trois calques ; les longs passages sont accélérés, et c'est indiqué. [Voir la vidéo en grand](https://github.com/pixane-suite/photo-android/releases/download/v0.1.0/Pixane-Photo-Android-voilier.mp4) · [le tableau fini](docs/voilier.jpg)*

## Un dessin à la main, au stylet

![Un lotus dans un croissant de lune, entouré de ronces : le croquis en cours, avec la barre du plein écran](docs/lotus-croquis.webp)

*Dessin en cours, entièrement réalisé par ma femme dans Pixane Photo, sur la tablette : d'abord le croquis sur un calque (en clair), puis les traits définitifs sur un autre, par-dessus. L'image terminée viendra s'ajouter ici.*

## 145 crayons et pinceaux

![Le trait de chacun des 145 crayons et pinceaux, par famille](docs/images/crayons-fr.webp)

*Tracés par le vrai calcul de l'application. Toucher l'image pour la voir en grand.*

## Ce que l'application sait faire

Trois onglets, sur la même image :

**Photo**
- Recadrer, redresser, tourner, miroir
- Lumière et couleurs : neuf réglages, et **Auto**
- Neuf filtres, montrés sur votre propre photo, avec une force réglable
- Retouche au pinceau : **tampon**, flou, netteté, éclaircir, assombrir
- Texte

**Dessin**
- **145 crayons et pinceaux** : crayon, stylo, plume, calligraphie, feutre, surligneur, fusain, pastel, gouache, aquarelle, aérographe, craie, huile, bombe ; et les vôtres
- **Pression et inclinaison du stylet**, sa gomme et son bouton ; la main posée sur l'écran ne dessine pas
- **Calques**, opacité et mélanges ; vraie gomme, estompe, remplissage, formes, lignes droites et courbes, symétrie et rosace, sélection à déplacer, image insérée, pipette
- Sur une photo ou une page blanche, aussi en **plein écran** ; pour droitier ou **gaucher**

**IA, sur la tablette**
- Choisir un objet d'un toucher, l'entourer ou le peindre, puis l'**effacer** : le fond est refait
- **Agrandir** une image ×2 ou ×4 (upscale)

**Confort**
- Le travail est **gardé tout seul** dans « Mes dessins » ; la photo d'origine n'est jamais remplacée
- Stylet, doigt, **souris, pavé tactile et clavier**
- Sept couleurs, thème clair ou sombre, taille de l'interface de 75 à 200 %

| Effacer un objet : avant | après |
|---|---|
| ![Deux pneus choisis](docs/tutoriels/fr/images/06-1.webp) | ![Les pneus ont disparu](docs/tutoriels/fr/images/06-2.webp) |

## Télécharger

**[Pixane Photo pour Android](../../releases)** (`Pixane-Photo-Android-<version>.apk`, environ 400 Mo : les modèles d'IA sont dedans, rien d'autre n'est à télécharger).

| | Minimum |
|---|---|
| **Appareil** | Tablette (écran de 600 dp et plus, environ 7 pouces) ; pas encore pour téléphone |
| **Système** | Android 10 |
| **Processeur** | 64 bits (arm64) : presque toutes les tablettes depuis 2017 |
| **Mémoire** | 6 Go conseillés pour l'IA |
| **Place libre** | 1 Go |

Essayé sur une **Lenovo Idea Tab 11″ (8 Go, Android 17)** avec son stylet ; la mémoire conseillée est une estimation.

### Installer

1. Sur la tablette, ouvrir [la page de téléchargement](../../releases) et toucher le fichier `.apk`.
2. Ouvrir le fichier téléchargé. Android demande d'autoriser cette source : **Paramètres**, puis **Autoriser cette source**, et revenir.
3. Toucher **Installer**.

> **Pourquoi cet avertissement ?** Android l'affiche pour toute application qui ne vient pas du Play Store. Vérifiez que le fichier vient bien de cette page ; son empreinte SHA-256 est donnée avec chaque version. Une fois l'installation finie, vous pouvez retirer l'autorisation.

Pour une **mise à jour**, installer le nouveau fichier par-dessus l'ancien : les dessins et les réglages restent. Ne pas désinstaller avant, cela les effacerait.

Pour demander une fonction ou signaler un problème : ouvrez une [« Issue »](../../issues) ; pour une question, les [Discussions](../../discussions). Voir [`CONTRIBUTING.md`](CONTRIBUTING.md).

## À l'origine de ce projet (Pourquoi et comment ?)

Après **Pixane Photo** et **Pixane Video** pour Windows, je voulais retrouver l'essentiel sur une tablette, avec un stylet : retoucher une photo, effacer ce qui gêne, et dessiner, sans abonnement et sans envoyer ses images sur Internet.

### Une totale transparence avec vous :

Je tiens à être 100 % honnête avec tout le monde : **je ne suis pas programmeur et je ne parle pas d'autre langue que le français**.

> **« Je ne suis pas développeur : c'est une IA qui a tapé l'essentiel du code, moi j'ai donné les idées. Si ça ne vous convient pas, à vous de vibe coder la vôtre ! »**

Je me suis fait aider par l'intelligence artificielle **Claude Code** : elle m'a accompagné tout au long du projet, pour transformer mes idées en programme et pour préparer la version anglaise, afin que l'application soit accessible au plus grand nombre.

Elle est partagée ici telle quelle, de bon cœur, dans le seul but d'être utile. Elle est entièrement gratuite, mais comme vous pourrez le lire dans la section Licence ci-dessous, elle reste protégée pour garantir qu'elle ne soit jamais commercialisée.

Bienvenue à tous les futurs utilisateurs !

## Guide

<!-- guide -->
*Version 0.2.2 — **en cours de développement** : des fonctions manquent, d'autres peuvent encore changer ou
avoir des défauts.*

### Par où commencer

13 tutoriels pas à pas, avec des images :

<!-- tutoriels -->
1. [Premiers pas](docs/tutoriels/fr/01-premiers-pas.md)
2. [Recadrer et redresser](docs/tutoriels/fr/02-recadrer.md)
3. [Lumière, couleurs et filtres](docs/tutoriels/fr/03-lumiere-filtres.md)
4. [Retoucher au pinceau](docs/tutoriels/fr/04-retoucher.md)
5. [Écrire sur une photo](docs/tutoriels/fr/05-texte.md)
6. [Effacer un objet avec l'IA](docs/tutoriels/fr/06-effacer-objet.md)
7. [Agrandir une image (upscale)](docs/tutoriels/fr/07-agrandir.md)
8. [Dessiner au stylet](docs/tutoriels/fr/08-dessiner.md)
9. [Les calques](docs/tutoriels/fr/09-calques.md)
10. [Formes, remplissage, symétrie](docs/tutoriels/fr/10-formes-remplir-symetrie.md)
11. [Déplacer une partie, insérer une image](docs/tutoriels/fr/11-selection-image.md)
12. [Plein écran et réglages](docs/tutoriels/fr/12-plein-ecran-reglages.md)
13. [Passer une photo à une autre IA (facultatif)](docs/tutoriels/fr/13-autre-ia.md)
<!-- /tutoriels -->

### L'écran

- **En haut à gauche** : Ouvrir, Page blanche, Mes dessins, Enregistrer, Annuler, Rétablir.
- **En haut au milieu** : les trois onglets, **Photo**, **Dessin** et **IA**. Ils travaillent sur la même image ; changer
  d'onglet ne perd rien.
- **En haut à droite** : l'œil (garder le doigt dessus pour voir la photo d'avant), Toute la photo, Plein écran, Réglages,
  Temps mesurés (la durée des derniers calculs sur votre tablette).
- **À gauche** : les outils de l'onglet. **À droite** : leurs réglages. Pour un gaucher, les deux côtés s'inversent.
- **En bas** : ce que fait l'application, et la taille de l'image.

Le nom d'un bouton s'affiche en gardant le doigt dessus, ou en passant la souris.

### Ouvrir et enregistrer

- **Ouvrir** montre les photos de la tablette : l'application ne voit que celle que vous choisissez. Pixane Photo est aussi
  proposé dans **Partager** et **Ouvrir avec** des autres applications.
- **Page blanche** : paysage 2560 × 1600, portrait 1600 × 2560, carré 2048 × 2048, A4 debout ou couché (à 300 points par pouce).
- **Enregistrer** crée une nouvelle image dans **Pictures/Pixane**, en **JPEG** ou en **PNG**. La photo d'origine n'est jamais
  remplacée. Une page blanche peut s'enregistrer en PNG **sans le papier** (fond transparent).
- **Mes dessins** garde le travail tout seul, avec ses calques ; on peut le reprendre, le copier ou le supprimer. Il reste sur
  cette tablette et disparaît si l'application est désinstallée.

### Onglet Photo

- **Recadrer** : cadre libre ou 1:1, 4:3, 3:2, 16:9, 3:4, 2:3, 9:16 ; redresser ; quart de tour ; miroir.
- **Lumière** : Auto, luminosité, contraste, parties claires, ombres, chaleur, teinte, saturation, netteté, coins sombres.
- **Filtres** : Éclat, Doux, Chaud, Froid, Film, Ancien, Sépia, Noir et blanc, N & B fort, avec une force réglable.
- **Retouche** : Tampon, Flou, Netteté, Éclaircir, Assombrir, au pinceau.
- **Texte** : police, gras, italique, ombre, couleur, taille, angle ; modifiable tant qu'il n'est pas posé ; **vos polices** : **Ajouter une police…** (fichiers .ttf, .otf, .ttc ou .zip), appui long pour en retirer une.

### Onglet Dessin

- **145 crayons et pinceaux** en 14 familles : crayon, stylo, plume, calligraphie, feutre, surligneur, fusain, pastel, gouache, aquarelle,
  aérographe, craie, huile, bombe. Toucher une famille montre ses modèles. Chacun garde sa taille (dès 0,1) et son opacité ; il se règle et se garde comme **votre crayon**.
- **Gomme** comme une vraie (opacité sous 100 %) : chaque passage enlève un peu plus, sans lever. **Tenir pour redresser** : la
  pointe immobile à la fin d'un trait le rend droit, ou en fait une courbe lisse.
- **Stylet** : la pression et l'inclinaison changent le trait ; son bouton ou sa gomme efface ; la main posée ne dessine pas et ne déplace pas l'image.
- **Gomme**, **Estompe**, **Remplir** (avec tolérance), **Formes** (ligne, courbe à tirer, flèche, rectangle, ovale, triangle), **Sélection**
  (déplacer, agrandir, tourner, copier, retourner), **Insérer une image**, **Pipette**.
- **Symétrie** : gauche / droite, haut / bas, quatre, rosace.
- **Calques** : opacité (de chaque calque et de la photo), mélanges Normal, Multiplier, Éclaircir et Incruster, « Ne peindre que sur le déjà peint ».
- **La photo** est dans la liste des calques : la cacher, la supprimer, en faire un calque. Le dessin ne la change jamais.

### Onglet IA

- **Choisir** un objet : le toucher, l'entourer ou le peindre. **Ajouter** et **Retirer** corrigent le choix.
- **Effacer** : l'objet disparaît et l'IA refait le fond.
- **Supprimer le fond** de la photo ou d'une image insérée : garder ce qui est choisi, le reste devient transparent.
- **Upscale ×2 / ×4** : plus de définition. C'est le calcul le plus long.
- **Autre IA** (facultatif, éteint au départ) : remet une copie de la photo à l'application d'IA que vous choisissez.

Tout, sauf « Autre IA », est calculé **sur la tablette**, sans Internet.

| Mesuré sur une Lenovo Idea Tab 11″ (8 Go de mémoire) | Durée |
|---|---|
| Préparer l'IA après l'ouverture d'une photo | environ 7 secondes |
| Effacer un objet | environ 25 secondes |
| Upscale ×2 d'une image 1920 × 1080 | environ 2 min 40 s |

Une autre tablette ira plus vite ou plus lentement.

### Les gestes

| Geste | Effet |
|---|---|
| Deux doigts écartés | déplacer, zoomer ; en dessin, tourner la page |
| Toucher bref à deux doigts | annuler (sauf un changement de toute la page, comme une rotation : bouton Annuler) |
| Toucher bref à trois doigts | rétablir |
| Un doigt, dans le dessin | dessine tant qu'aucun stylet n'a servi ; ensuite, plus rien : la main posée ne doit pas bouger l'image (outil **Main** : un doigt suffit) |

### Clavier, souris et pavé tactile

- **Souris** : bouton gauche = l'outil, bouton droit = gommer, bouton du milieu = déplacer, molette = zoomer, **Maj** + molette =
  taille du crayon.
- **Pavé tactile** : un doigt = l'outil, deux doigts = déplacer, pincer = zoomer.
- **Clavier** : **Ctrl + O** ouvrir, **Ctrl + N** page blanche, **Ctrl + S** enregistrer, **Ctrl + Z** annuler,
  **Ctrl + Maj + Z** ou **Ctrl + Y** rétablir, **B** dessiner, **E** gomme, **I** pipette, **U** estompe, **G** remplir,
  **F** formes, **[** et **]** taille, **+** et **−** zoom, **Espace** tenu = déplacer, **F11** plein écran. La liste complète
  est dans **Réglages > Raccourcis…**

### Réglages

- **Couleur** : bordeaux, rouge, orange, vert, turquoise, bleu, violet. Le thème clair ou sombre suit la tablette.
- **Toute l'interface** (75 à 200 %), **Texte** (80 à 150 %), **Icônes** (quatre tailles).
- **Main qui dessine** : gauche ou droite.
- **Façons de travailler** : doigt, souris, pavé tactile, clavier, gestes, chacun avec son interrupteur ; et de quoi **bloquer la rotation** de la
  page ou de l'écran.
- **Autre IA**, **Guide et tutoriels**, **À propos** (licence, éléments tiers, nouvelles versions, signaler un problème).

### Mettre à jour

L'application ne va pas sur Internet : elle ne peut donc pas prévenir d'une nouvelle version. **À propos > Nouvelles versions**
ouvre la page dans le navigateur. Installer le nouveau fichier **par-dessus** l'ancien garde les dessins et les réglages ; ne pas
désinstaller avant.

### Si quelque chose ne va pas

- **« Application non installée »** : la tablette n'est pas en 64 bits (arm64), son Android est plus ancien que 10, ou la place
  manque (prévoir 1 Go).
- **L'application n'apparaît pas ou refuse de s'installer sur un téléphone** : cette version est faite pour les tablettes.
- **« Pas assez de mémoire pour cette photo »** : fermer les autres applications ou recadrer la photo.
- **Le stylet ne dessine pas** : le calque choisi est peut-être caché ; un message le dit en bas.
- **Le doigt ne dessine plus** : c'est voulu dès que le stylet a servi.
- **L'image bouge en dessinant** : Réglages, **Bloquer l'image pendant le dessin**.
- **L'effacement laisse une trace** : voir la fin du [tutoriel 6](docs/tutoriels/fr/06-effacer-objet.md).

### Vie privée

Pas de compte, pas de publicité, pas de statistiques, **pas d'accès à Internet** : l'autorisation n'existe même pas dans
l'application publiée. Vos photos ne quittent la tablette que si vous activez « Autre IA » et confirmez chaque envoi.
<!-- /guide -->

## « Autre IA » (facultatif, éteint au départ)

Celui qui le veut peut activer « Autre IA » dans les Réglages : Pixane Photo remet alors une copie de la photo à l'application d'une autre IA (Gemini, ChatGPT…), déjà installée sur la tablette, par le partage d'Android. Avant chaque envoi, l'image exacte est montrée et il faut confirmer.

**Responsabilité** : c'est l'utilisateur qui décide d'envoyer une photo, laquelle et à qui. Pixane ne reçoit rien, ne contrôle pas ces sociétés, n'a aucun lien avec elles et n'est pas responsable des informations qui leur sont envoyées ni de ce qu'elles en font. Leurs conditions, leurs tarifs et leur âge minimum s'appliquent. N'envoyez pas la photo d'une personne sans son accord.

## Pour les développeurs

Kotlin et Jetpack Compose. `coeur` : les calculs, sans Android ; `banc` : essai des calculs sur PC ; `app` : l'application. `compiler-version.cmd` montre comment compiler la version publiée. Les modèles d'IA ne sont pas dans le dépôt (trop lourds) ; leurs noms sont dans `app/build.gradle.kts`, et ils se trouvent dans le fichier `.apk`.

## Merci

À **Alf van Beem** pour la photo de la voiture ([« Maserati 250F pic1 »](https://commons.wikimedia.org/wiki/File:Maserati_250F_pic1.jpg), Wikimedia Commons, domaine public), qui sert à l'image de présentation et aux tutoriels. Fond, insignes et inscriptions ont été retirés de l'image de présentation ; sa moitié droite est tracée par un programme, avec le crayon de Pixane Photo. Aucun lien avec la marque de la voiture.

## Licence

![Licence Pixane : gratuit, non commercial, modifiable](docs/licence-pixane.png)

Pixane Photo est publié sous la **Licence Pixane 1.3**, commune à tous les logiciels de la Suite Pixane — © 2026 Georges Christophe (chrypox). Le texte complet, seul à faire foi, est dans le fichier [`LICENSE`](LICENSE) (traduction anglaise : [`LICENSE.en.txt`](LICENSE.en.txt)). En résumé :

- **Gratuit** : utilisation libre et gratuite, aussi en entreprise et en interne ; interdit de le vendre, le louer ou l'intégrer dans une offre payante.
- **Partage** : copie et partage gratuits, avec la licence et le nom de l'auteur.
- **Modifications permises** : chacun peut modifier Pixane Photo, publier sa version modifiée (« fork ») ou réutiliser son code, à condition de garder le nom de l'auteur, d'indiquer que la version est modifiée, et de la publier sous la même licence.
- **Droits d'autrui** : un élément qui ne respecterait pas une licence ou vos droits ? Écrivez à admin@chrypox.be.

Composants : ONNX Runtime (MIT), Jetpack Compose et Kotlin (Apache-2.0) ; modèles SAM 2.1 et LaMa (Apache-2.0), Real-ESRGAN (BSD-3-Clause). Textes : [`LICENCES_TIERS.md`](LICENCES_TIERS.md).

**Règle de conduite** : [CODE_OF_CONDUCT.md](https://github.com/pixane-suite/.github/blob/main/CODE_OF_CONDUCT.md) · **Sécurité** (signaler une faille) : [SECURITY.md](https://github.com/pixane-suite/.github/blob/main/SECURITY.md) — communes à toute la Suite Pixane.
