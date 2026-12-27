"""Les tutoriels en français : (fichier, titre, texte). Les images viennent de faire.py."""
T = [
("01-premiers-pas", "Premiers pas", """
**But :** ouvrir une photo ou une page blanche, se repérer, puis enregistrer. **Durée :** environ 5 minutes.

> Une erreur ? La flèche **Annuler**, en haut, revient en arrière. La photo d'origine n'est jamais remplacée.

## Étape 1 : commencer

- **Ouvrir** (**1**) : choisir une photo de la tablette.
- **Page blanche** (**2**) : choisir un format pour dessiner (paysage, portrait, carré, A4).
- **Mes dessins** (**3**) : reprendre un travail gardé.

![L'écran d'accueil](images/01-1.webp)

Autre façon : dans l'application de photos de la tablette, **Partager** ou **Ouvrir avec**, puis **Pixane Photo**.

## Étape 2 : se repérer

![Une photo ouverte](images/01-2.webp)

- Les trois onglets (**1**) travaillent sur la même image : **Photo** la retouche, **Dessin** dessine par-dessus, **IA** efface
  un objet ou agrandit.
- Les outils de l'onglet sont à gauche (**2**), leurs réglages à droite (**3**).
- **Annuler** et **Rétablir** (**4**), puis **Enregistrer** (**5**), sont en haut.
- L'**œil**, en haut à droite, montre la photo d'avant tant que l'on garde le doigt dessus.

Deux doigts déplacent l'image et zooment. L'outil **Main** la déplace avec un seul doigt.

## Étape 3 : enregistrer

- Toucher **Enregistrer**, puis **JPEG** (**1**) pour une photo, ou **PNG** (**2**) pour garder chaque détail.

![Le choix du format](images/01-3.webp)

L'image va dans **Pictures/Pixane**, parmi les photos de la tablette.

## À savoir

Le travail est aussi gardé tout seul dans **Mes dessins**, avec ses calques. Il reste sur cette tablette : désinstaller
l'application l'efface. **Enregistrer** met une copie à l'abri dans les photos.
"""),
("02-recadrer", "Recadrer et redresser", """
**But :** garder la bonne partie d'une photo et remettre l'horizon droit. **Durée :** 2 minutes.

## Étape 1 : choisir le cadre

- Onglet **Photo**, outil **Recadrer**.
- Tirer un coin ou un bord du cadre (**1**). À l'intérieur, le cadre se déplace.
- Pour un format précis, toucher **1:1**, **4:3**, **3:2** (**2**), **16:9**…

![Le cadre de recadrage](images/02-1.webp)

## Étape 2 : redresser

- Glisser **Redresser** (**3**) jusqu'à ce que l'horizon soit droit. Les bords vides sont écartés tout seuls.

## Étape 3 : valider

- Toucher **Recadrer** (**4**) : la taille finale est écrite sur le bouton.

Pour toute l'image, les quatre boutons du bas (**5**) la tournent d'un quart de tour ou la retournent comme dans un miroir.

> Les calques du dessin suivent la photo. **Annuler** rend l'image entière.
"""),
("03-lumiere-filtres", "Lumière, couleurs et filtres", """
**But :** rattraper une photo trop sombre ou terne, ou lui donner un style. **Durée :** 3 minutes.

## La lumière

- Onglet **Photo**, outil **Lumière**.
- Toucher **Auto** (**1**) : c'est un bon point de départ.
- Ajuster les réglages (**2**) : luminosité, contraste, parties claires, ombres, chaleur, teinte, saturation, netteté, coins
  sombres.
- Toucher **Appliquer** (**3**).

![Les réglages de lumière](images/03-1.webp)

Garder le doigt sur l'**œil** (**4**) pour comparer avec la photo d'avant. **Remettre** ramène tout à zéro.

**Quel réglage choisir ?** Un ciel trop blanc : baisser **Parties claires**. Un visage dans l'ombre : monter **Ombres**. Une
photo jaune, prise sous une lampe : baisser **Chaleur**.

## Les filtres

- Outil **Filtres**, puis toucher une vignette (**1**) : elle montre votre propre photo.
- Baisser **Force** pour un effet plus léger, puis toucher **Appliquer**.

![Les filtres](images/03-2.webp)
"""),
("04-retoucher", "Retoucher au pinceau", """
**But :** cacher un défaut, éclaircir ou assombrir un endroit précis. **Durée :** 5 minutes.

## Le tampon : copier un endroit sur un autre

- Onglet **Photo**, outil **Retouche**, puis **Tampon** (**1**).
- Toucher l'endroit à copier (**4**) : un mur, un ciel, de l'herbe, près du défaut et de la même lumière.
- Frotter là où il doit aller (**5**).

![Le tampon](images/04-1.webp)

- **Choisir l'endroit à copier** (**2**) permet d'en prendre un autre.
- Régler la **Taille** (**3**) un peu au-dessus de celle du défaut.

## Les autres pinceaux

- **Flou** : adoucir un fond.
- **Netteté** : faire ressortir un détail, des yeux par exemple.
- **Éclaircir** et **Assombrir** : changer la lumière à un seul endroit. Baisser **Force** et passer plusieurs fois.

> Pour enlever un objet entier, l'onglet **IA** est plus simple : voir le [tutoriel 6](06-effacer-objet.md).
"""),
("05-texte", "Écrire sur une photo", """
**But :** ajouter un titre, une date ou un prénom. **Durée :** 2 minutes.

- Onglet **Photo**, outil **Texte**.
- Toucher la photo à l'endroit du texte, puis écrire (**1**).
- Choisir la police, **Gras**, *Italique*, **Ombre** et la couleur.
- Régler la **Taille** (**2**) et l'**Angle**. Glisser le texte pour le déplacer.
- Toucher **Poser sur la photo** (**3**).

![Un texte sur la photo](images/05-1.webp)

> Tant qu'il n'est pas posé, le texte se modifie. Une fois posé, il fait partie de la photo : **Annuler** l'enlève.

**Avec votre propre police**

- Télécharger une police : un fichier `.ttf`, `.otf` ou `.zip`.
- Toucher **Ajouter une police…** (**2**), puis choisir un ou plusieurs fichiers.
- La police sert tout de suite et reste dans la liste (**1**). Appui long sur son nom pour la retirer.

![Une police ajoutée](images/05-2.webp)

> Certaines polices sont gratuites seulement pour un usage personnel : regarder leur licence.
"""),
("06-effacer-objet", "Effacer un objet avec l'IA", """
**But :** faire disparaître un objet ou une personne ; l'IA refait le fond. **Durée :** 2 minutes, calcul compris.

Tout est calculé sur la tablette. La toute première fois, l'IA demande un moment pour se préparer.

## Étape 1 : choisir l'objet

- Onglet **IA**, outil **Toucher** (**2**).
- Toucher l'objet (**1**) : il se colore en entier. Toucher un autre objet l'ajoute.

![Deux pneus choisis](images/06-1.webp)

- S'il en prend trop : **Retirer** (**3**), puis toucher la partie en trop.
- S'il ne trouve pas : **Entourer** l'objet, ou le peindre avec **Pinceau**.

## Étape 2 : effacer

- Toucher **Effacer** (**4**) et attendre : environ 25 secondes sur notre tablette d'essai.

![Les pneus ont disparu](images/06-2.webp)

- **Annuler** (**1**) rend l'objet ; l'**œil** (**2**) compare avec la photo d'avant.

## S'il reste une trace

- **Une ombre ou un reflet**, comme sur cette image : les peindre avec **Pinceau**, puis **Effacer** encore.
- **Une tache** : la peindre un peu plus large que le défaut et recommencer, ou finir au **tampon**
  ([tutoriel 4](04-retoucher.md)).

Un fond simple (mur, ciel, mer, herbe) donne les meilleurs résultats. Derrière un objet très grand, l'IA invente : le
résultat peut être flou.
"""),
("07-agrandir", "Agrandir une image (upscale)", """
**But :** donner plus de définition à une petite image, pour l'imprimer par exemple. **Durée :** quelques minutes de calcul.

- Onglet **IA**, puis **Upscale ×2** (**1**) ou **Upscale ×4** (**2**).
- Attendre. **Arrêter** abandonne le calcul sans rien changer.

![Les deux boutons Upscale](images/07-1.webp)

**×2** double la largeur et la hauteur ; **×4** les multiplie par quatre. Un bouton grisé veut dire que l'image est déjà trop
grande pour la mémoire de la tablette.

> C'est le calcul le plus long : environ 2 min 40 s pour passer une image de 1920 × 1080 en ×2 sur notre tablette d'essai.
> Mieux vaut **recadrer avant d'agrandir**.
"""),
("08-dessiner", "Dessiner au stylet", """
**But :** choisir un crayon, une couleur, et dessiner. **Il faut :** un stylet de préférence ; le doigt et la souris marchent
aussi. **Durée :** 10 minutes.

## Étape 1 : choisir un crayon

- Ouvrir une page blanche ou une photo, puis l'onglet **Dessin**. L'outil **Dessiner** (**1**) est choisi.
- Toucher une des 14 familles de crayons (**2**) et régler sa **Taille** (**3**).

![Les crayons](images/08-1.webp)

| Pour | Essayer |
|---|---|
| un croquis | Crayon, Fusain |
| un trait net, une encre | Stylo, Plume, Calligraphie |
| des couleurs pleines | Feutre, Gouache |
| des couleurs douces | Pastel, Aquarelle, Aérographe |

## Étape 2 : dessiner

- **Appuyer** plus ou moins fort change le trait ; **pencher** le stylet élargit le crayon et le fusain.
- Dès que le stylet sert, la main peut se poser sur l'écran : elle ne dessine pas.
- **Gomme** (**4**), le bouton du stylet ou sa gomme effacent. Avec une **Opacité** sous 100 %, elle frotte comme une vraie
  gomme : chaque passage enlève un peu plus, sans lever le stylet, et appuyer enlève plus vite.
- La **main posée** ne fait rien dès que le stylet a servi. **Deux doigts** écartés déplacent, zooment et tournent la page. Un toucher bref à deux doigts annule, à trois doigts rétablit.

## Étape 3 : les couleurs

- Plus bas dans le panneau : les couleurs prêtes (**2**), toutes les autres dans le carré et la bande, et les **Récentes**
  (**3**).
- **Pipette** (**1**) : toucher ensuite l'image pour prendre sa couleur.

![Les couleurs et la pipette](images/08-2.webp)

## Choisir un modèle

Chaque famille a ses modèles : 20 crayons (du 4H très sec au 8B très gras, hachures, ombrage…), 22 stylos (bille, gel, pointillé,
néon…), et 103 autres, soit 145 en tout.

![Les modèles d'une famille](images/08-3.webp)

Tous les traits d'un coup d'œil : [la planche des 145 crayons](../../images/crayons-fr.webp).

- Toucher une famille (**1**) : ses modèles s'ouvrent dessous. La retoucher, ou toucher **Modèles** (**2**), les range.
- Toucher un modèle (**3**) pour le prendre. Chacun garde sa taille et son opacité, et la famille se souvient du dernier pris.
- La **Taille** descend jusqu'à 0,1 : sous 1, le trait devient de plus en plus léger.

## Régler un crayon à sa main

- Tout en bas : **Trait plus stable** lisse les tremblements.
- **Tenir pour redresser** : à la fin d'un trait, garder la pointe immobile un instant. Un trait presque droit devient droit,
  une courbe devient lisse. Se coupe au même endroit.
- **Régler ce crayon…** change la pression, le grain et le bord ; **Garder comme mon crayon** l'ajoute à sa famille.

---

*Le tableau a été peint trait par trait par un programme, avec les pinceaux de l'application. Le décor est imaginaire.*
"""),
("09-calques", "Les calques", """
**But :** séparer le croquis, les couleurs et les détails pour les corriger l'un sans l'autre. **Durée :** 5 minutes.

Un **calque** est une feuille transparente posée sur l'image. On dessine sur celui qui est choisi.

![Les calques](images/09-1.webp)

- Toucher **Calques** (**1**), puis **+** (**2**) pour en ajouter un.
- Toucher un calque pour y travailler. L'**œil** (**3**) le cache ou le montre.
- Les flèches le montent ou le descendent ; les autres boutons le copient ou le fusionnent avec celui du dessous.
- **Opacité du calque** (**4**) le rend plus ou moins transparent, même une image insérée qui a encore son cadre. **Opacité de la photo** fait pareil pour la photo ouverte : pâle, elle sert de modèle à décalquer.

## Une bonne habitude

1. Croquis sur le **calque 1**.
2. Encre sur un calque **au-dessus**.
3. Couleur sur un calque **entre les deux**.
4. Cacher le croquis à la fin.

## Deux réglages utiles

- **Mélange** (**5**) : avec **Multiplier**, la couleur laisse voir le trait en dessous.
- **Ne peindre que sur le déjà peint** : pour ombrer une forme sans déborder.

## La photo ouverte

Elle est en bas de la liste, sous le nom **Photo**.

- L'**œil** la cache ou la montre ; la **poubelle** la supprime et garde les calques.
- **Faire de la photo un calque** : elle se déplace, se gomme et se mélange comme les autres.

## Supprimer le fond

1. **Supprimer le fond de la photo…**, ou **de ce calque…** pour une image insérée.
2. Toucher ce qu'il faut **garder** ; **Ajouter** et **Retirer** corrigent le choix.
3. Toucher **Supprimer le fond** : le reste devient transparent.

Pour garder la transparence : **Enregistrer**, **PNG sans le papier**.

> Le dessin ne change jamais la photo, et **Annuler** la fait revenir si elle a été supprimée. Sur une page blanche, la **couleur du papier** se
> choisit ici ; **PNG sans le papier** enregistre un dessin transparent.
"""),
("10-formes-remplir-symetrie", "Formes, remplissage, symétrie", """
**But :** tracer des formes nettes, les colorier, dessiner une rosace. **Durée :** 5 minutes.

## Des formes, puis de la couleur

- Outil **Formes** (**1**), puis choisir ligne, courbe, flèche, rectangle (**2**), ovale ou triangle.
- Glisser d'un coin à l'autre. Le trait est celui du crayon choisi.
- **Régulière** (**3**) donne un vrai carré ou un vrai rond ; **Pleine** remplit la forme.
- Outil **Remplir** (**4**) : choisir une couleur, puis toucher l'intérieur d'une zone fermée.

![Une maison faite avec les formes](images/10-1.webp)

Si la couleur déborde, il reste un trou dans le trait : le fermer, ou baisser la **Tolérance**.

## Lignes droites et courbes

- **Ligne** : glisser d'un bout à l'autre. Avec **Régulière**, elle se cale tous les 15 degrés (horizontale, verticale…).
- **Courbe** (**1**) : glisser du début à la fin, puis tirer les points blancs (**2**) pour plier la ligne. Tirer la ligne
  elle-même la déplace.
- Toucher à côté, ou **Poser** (**3**) : la courbe est peinte avec le crayon choisi. **Annuler** y renonce.

![Une courbe à tirer](images/10-3.webp)

## La symétrie

- Avec l'outil **Dessiner**, descendre jusqu'à **Symétrie** et choisir **Gauche / droite**, **Haut / bas**, **Quatre** ou
  **Rosace** (**1**).
- Dessiner d'un côté : les autres se font tout seuls.

![Une rosace](images/10-2.webp)

Toucher **Aucune** pour revenir au dessin normal.

## L'estompe

L'outil **Estompe** étale la couleur du calque, comme un doigt sur du fusain ou du pastel.
"""),
("11-selection-image", "Déplacer une partie, insérer une image", """
**But :** déplacer, agrandir ou tourner un morceau du dessin, ou poser une autre image dessus. **Durée :** 3 minutes.

- Onglet **Dessin**, choisir le calque, puis l'outil **Sélection** (**1**).
- Entourer la partie voulue : elle se détache.

![Un morceau détaché](images/11-1.webp)

- Glisser à l'intérieur pour déplacer, le coin pour agrandir, la poignée du haut pour tourner.
- **Copier** (**2**) en laisse une copie ; **Miroir** la retourne.
- **Poser** (**3**), ou toucher à côté, la fixe.

**Prendre tout le calque** évite d'entourer. **Insérer une image…** ajoute une photo ou un dessin sur un nouveau calque : un
logo, un modèle à suivre…

> « Rien de peint à cet endroit » : la partie est sur un autre calque. La sélection ne prend que le calque choisi.
"""),
("12-plein-ecran-reglages", "Plein écran et réglages", """
**But :** adapter l'application à sa main, à ses yeux et à son matériel. **Durée :** 3 minutes.

## Le plein écran

- En haut à droite, le bouton aux quatre flèches. Il ne reste que l'image et une petite barre.

![Le plein écran](images/12-1.webp)

- Glisser la barre par sa poignée (**1**) : elle reste là où on la laisse.
- **Outils** (**2**) et **Couleur** (**3**) ouvrent un panneau, qui se referme dès que l'on dessine.
- Le dernier bouton (**4**) quitte le plein écran.

## Les réglages

- En haut à droite, la **roue dentée**.

![Les réglages](images/12-2.webp)

- **Couleur** (**1**) : sept couleurs au choix. Le thème clair ou sombre suit celui de la tablette.
- **Toute l'interface** (**2**), **Texte** et **Icônes** : plus grands ou plus petits.
- **Main qui dessine** (**3**) : pour un gaucher, les outils passent de l'autre côté.
- **Façons de travailler** (**4**) : doigt, souris, pavé tactile, clavier et gestes s'allument ou s'éteignent un par un. Le
  stylet marche toujours.
- **Bloquer l'image pendant le dessin** : seul l'outil **Main** la déplace.
- **Bloquer la rotation de la page** : deux doigts ne la tournent plus. **Bloquer la rotation de l'écran** : l'image reste dans
  le même sens quand on tourne la tablette.

Avec un clavier, **Raccourcis…** donne la liste : **B** dessiner, **E** gomme, **I** pipette, **Ctrl + Z** annuler…
"""),
("13-autre-ia", "Passer une photo à une autre IA (facultatif)", """
**But :** remettre une copie de sa photo à l'application d'une autre IA (Gemini, ChatGPT…). **Il faut :** cette application
installée, avec son propre compte. **Durée :** 5 minutes.

> **Éteint au départ.** Sans cela, rien ne sort de la tablette. Pixane n'a aucun lien avec ces sociétés, ne reçoit rien et
> n'est pas responsable de ce que vous leur envoyez.

## Étape 1 : activer, une seule fois

- **Réglages**, tout en bas : **Autre IA**, puis **Activer…**
- Lire le texte, cocher la case (**1**), toucher **Activer** (**2**).

![Activer Autre IA](images/13-1.webp)

## Étape 2 : envoyer

- Onglet **IA**, tout en bas : **Autre IA**.
- Regarder l'image : c'est exactement la copie qui sera envoyée, sans position, date ni nom d'appareil.
- Cocher la case (**1**), puis **Choisir l'application** (**2**).

![L'image à envoyer](images/13-2.webp)

## Étape 3 : reprendre le résultat

- Dans l'autre application, écrire sa demande, puis enregistrer l'image obtenue.
- L'ouvrir dans Pixane Photo avec **Ouvrir**, ou la **partager** vers Pixane Photo.

N'envoyez pas la photo d'une personne sans son accord. Pour arrêter : **Réglages > Désactiver**.
"""),
]
