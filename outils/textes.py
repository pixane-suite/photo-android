"""Fabrique les textes (anglais par défaut, français) et les icônes de l'application. Usage : python outils/textes.py"""
import re
from pathlib import Path

APP = Path(__file__).resolve().parents[1] / "app/src/main"
TEXTES = [  # nom, anglais, français
    ("app", "Pixane Photo", "Pixane Photo"),
    ("ouvrir", "Open", "Ouvrir"),
    ("enregistrer", "Save", "Enregistrer"),
    ("annuler", "Undo", "Annuler"),
    ("retablir", "Redo", "Rétablir"),
    ("comparer", "Hold to see the photo before", "Maintenir pour voir la photo d'avant"),
    ("ajuster", "Fit to the screen", "Toute la photo"),
    ("toucher", "Touch", "Toucher"),
    ("entourer", "Outline", "Entourer"),
    ("pinceau", "Brush", "Pinceau"),
    ("main", "Hand", "Main"),
    ("texte", "Text", "Texte"),
    ("texte_titre", "TEXT", "TEXTE"),
    ("aide_texte", "Touch the photo where the text goes, then write. Drag to move it.",
     "Touchez la photo là où va le texte, puis écrivez. Glissez pour le déplacer."),
    ("votre_texte", "Your text", "Votre texte"),
    ("gras", "Bold", "Gras"),
    ("italique", "Italic", "Italique"),
    ("ombre", "Shadow", "Ombre"),
    ("angle", "Angle", "Angle"),
    ("poser", "Put on the photo", "Poser sur la photo"),
    ("enlever", "Discard", "Enlever"),
    ("aide_toucher", "Touch an object: the AI selects it whole. Touch another one to add it.",
     "Touchez un objet : l'IA le choisit en entier. Touchez-en un autre pour l'ajouter."),
    ("aide_entourer", "Draw around the object: the AI finds its exact outline.",
     "Entourez l'objet : l'IA trouve son contour exact."),
    ("aide_pinceau", "Paint over what must go (shadows and reflections too). With a pen, press harder for a wider stroke.",
     "Peignez ce qui doit partir (ombres et reflets aussi). Au stylet, appuyez plus fort pour un trait plus large."),
    ("aide_main", "Move the photo with a finger or the pen.", "Déplacez la photo au doigt ou au stylet."),
    ("aide_stylet", "Pen: its button or its eraser removes from the selection. Two fingers: move and zoom.",
     "Stylet : son bouton ou sa gomme retire du choix. Deux doigts : déplacer et zoomer."),
    ("ajouter", "Add", "Ajouter"),
    ("retirer", "Remove", "Retirer"),
    ("taille", "Size", "Taille"),
    ("vider", "Clear the selection", "Vider le choix"),
    ("effacer", "Erase", "Effacer"),
    ("effacer_aide", "Removes what is selected and rebuilds the background", "Enlève ce qui est choisi et refait le fond"),
    ("agrandir", "Upscale", "Upscale"),
    ("agrandir_aide", "More definition, recalculated by the AI", "Plus de définition, recalculée par l'IA"),
    ("trop_grand", "This photo is already too large for this upscale.", "Cette photo est déjà trop grande pour cet upscale."),
    ("ia", "ARTIFICIAL INTELLIGENCE", "INTELLIGENCE ARTIFICIELLE"),
    ("choix", "SELECTION", "CHOIX"),
    ("accueil", "Open a photo or a blank page", "Ouvrez une photo ou une page blanche"),
    ("accueil_aide", "Everything is computed on the tablet: Pixane never sends your photos anywhere.",
     "Tout est calculé sur la tablette : Pixane n'envoie vos photos nulle part."),
    ("pret", "Ready", "Prêt"),
    ("prepare", "Preparing the AI (first time only)…", "Préparation de l'IA (la première fois seulement)…"),
    ("ouverture", "Opening the photo…", "Ouverture de la photo…"),
    ("regarde", "The AI is looking at the photo…", "L'IA regarde la photo…"),
    ("cherche", "Looking for the object…", "Recherche de l'objet…"),
    ("efface", "Erasing…", "Effacement…"),
    ("agrandit", "Upscaling…", "Agrandissement…"),
    ("enregistre", "Saving…", "Enregistrement…"),
    ("enregistree", "Saved in Pictures/Pixane", "Enregistrée dans Pictures/Pixane"),
    ("rien", "Nothing found here: outline the object or use the brush.",
     "Rien trouvé ici : entourez l'objet ou prenez le pinceau."),
    ("erreur", "It did not work: %1$s", "Cela n'a pas marché : %1$s"),
    ("memoire", "Not enough memory for this photo.", "Pas assez de mémoire pour cette photo."),
    ("arreter", "Stop", "Arrêter"),
    ("mesures", "Measured times", "Temps mesurés"),
    ("fermer", "Close", "Fermer"),
    ("affichage", "Settings", "Réglages"),
    ('a_propos', 'About', 'À propos'),
    ('licence', 'Licence', 'Licence'),
    ('fichier_licence', 'LICENSE.en.txt', 'LICENSE'),
    ('elements_tiers', 'Third-party components', 'Éléments tiers'),
    ('page_github', 'GitHub page', 'Page GitHub'),
    ('guide_tutos', 'Guide and tutorials', 'Guide et tutoriels'),
    ('nouvelles_versions', 'New versions', 'Nouvelles versions'),
    ('signaler', 'Report a problem', 'Signaler un problème'),
    ('page_guide', 'README.en.md#guide', '#guide'),
    ('aide_liens', 'These pages open in the browser of the tablet. Pixane Photo itself never goes on the Internet.', 'Ces pages s’ouvrent dans le navigateur de la tablette. Pixane Photo, lui, ne va jamais sur Internet.'),
    ('ap_suite', 'Part of the Pixane Suite.', 'Fait partie de la Suite Pixane.'),
    ('ap_quoi', 'Photo retouching and drawing for tablets, with AI computed on the tablet itself: select an object, erase it, upscale.', "Retouche photo et dessin pour tablette, avec une IA calculée sur la tablette elle-même : choisir un objet, l'effacer, agrandir."),
    ('ap_auteur', "© 2026 Georges Christophe (chrypox). Pixane Licence 1.3: free of charge, source code available, non-commercial. Changes allowed if the author's name and the same licence are kept.", "© 2026 Georges Christophe (chrypox). Licence Pixane 1.3 : gratuit, code source disponible, non commercial. Modifications permises en gardant le nom de l'auteur et la même licence."),
    ('ap_vie_privee', 'Privacy: no account, no advertising, no statistics. Your photos stay on the tablet, unless you turn on “Another AI” yourself and confirm each photo you send.', 'Vie privée : pas de compte, pas de publicité, pas de statistiques. Vos photos restent sur la tablette, sauf si vous activez vous-même « Autre IA » et confirmez chaque photo envoyée.'),
    ('ap_composants', 'Built with ONNX Runtime (MIT), Jetpack Compose and Kotlin (Apache-2.0). AI models: SAM 2.1 and LaMa (Apache-2.0), Real-ESRGAN (BSD-3-Clause).', "Construit avec ONNX Runtime (MIT), Jetpack Compose et Kotlin (Apache-2.0). Modèles d'IA : SAM 2.1 et LaMa (Apache-2.0), Real-ESRGAN (BSD-3-Clause)."),
    ('ap_image', 'Thank you to Alf van Beem for the photo of the racing car (“Maserati 250F pic1”, Wikimedia Commons, public domain). Background, badges and lettering removed for Pixane; the pencil half was drawn by a script, with the pencil of this application. Pixane has no link with the maker of this car.', "Merci à Alf van Beem pour la photo de la voiture de course (« Maserati 250F pic1 », Wikimedia Commons, domaine public). Fond, insignes et inscriptions retirés pour Pixane ; la moitié dessinée a été tracée par un programme, avec le crayon de cette application. Pixane n'a aucun lien avec la marque de cette voiture."),
    ('voir_photo_origine', 'See the original photo', "Voir la photo d'origine"),
    ('image_presentation', 'A racing car, half photo, half pencil drawing', 'Une voiture de course, moitié photo, moitié dessin au crayon'),
    ('comment', 'How it works', 'Comment ça marche'),
    ('aide_base_t', 'Without doing anything', 'Sans rien faire'),
    ('aide_base', 'Selecting, erasing and upscaling are computed on the tablet. Nothing is sent. “Another AI” is optional and off until you turn it on.', "Choisir, effacer et agrandir sont calculés sur la tablette. Rien n'est envoyé. « Autre IA » est facultatif et éteint tant que vous ne l'activez pas."),
    ('aide_appli_t', 'With your subscription', 'Avec votre abonnement'),
    ('aide_appli', 'Install the app of your AI (Gemini, ChatGPT…). In Pixane Photo, touch “Another AI”, check the photo, confirm, then choose that app. Write your request there. Save the result, then open it in Pixane Photo.', "Installez l'application de votre IA (Gemini, ChatGPT…). Dans Pixane Photo, touchez « Autre IA », regardez la photo, confirmez, puis choisissez cette application. Écrivez-y votre demande. Enregistrez le résultat, puis ouvrez-le dans Pixane Photo."),
    ('aide_jeton_t', 'With a token (API key)', 'Avec un jeton (clé API)'),
    ('aide_jeton', 'A token is not included in a subscription: Google bills each image to you. Put it in Settings > Google key. The request is then written in Pixane Photo and the result comes back directly. Select an area first to change only that area.', "Un jeton n'est pas compris dans un abonnement : Google vous facture chaque image. Mettez-le dans Réglages > Clé Google. La demande s'écrit alors dans Pixane Photo et le résultat revient tout seul. Choisissez d'abord un endroit pour ne changer que celui-là."),
    ('aide_qui_t', 'Who is responsible', 'Qui est responsable'),
    ('aide_qui', 'You decide what you send and to whom. Pixane receives nothing, does not control these companies and is not responsible for what you send them or what they do with it. Do not send a photo of someone without their consent.', "C'est vous qui décidez de ce que vous envoyez et à qui. Pixane ne reçoit rien, ne contrôle pas ces sociétés et n'est pas responsable de ce que vous leur envoyez ni de ce qu'elles en font. N'envoyez pas la photo d'une personne sans son accord."),
    ('aide_fin_t', 'To stop', 'Pour arrêter'),
    ('aide_fin', 'Settings > Turn off removes the button and erases the key. What was already sent is managed with the company concerned.', 'Réglages > Désactiver enlève le bouton et efface la clé. Ce qui a déjà été envoyé se gère auprès de la société concernée.'),
    ('cle_bouton', 'Google key…', 'Clé Google…'),
    ('cle_titre', 'Google key (token)', 'Clé Google (jeton)'),
    ('cle_quoi', 'For those who pay Google per use. Your key stays on this tablet, encrypted, and is only sent to Google with your requests.', "Pour ceux qui paient Google à l'usage. Votre clé reste sur cette tablette, chiffrée, et n'est envoyée qu'à Google, avec vos demandes."),
    ('cle_prix', 'Google bills you directly: about 0.03 to 0.05 $ per image in December 2026, price to check with Google. A refused or stopped request may be billed too.', 'Google vous facture directement : environ 0,03 à 0,05 $ par image en décembre 2026, prix à vérifier chez Google. Une demande refusée ou arrêtée peut aussi être facturée.'),
    ('cle_conditions', "Google's terms require you to be 18 or older, to use a paid service in Europe, and reserve this access for developers and professional use, not consumer use. It is up to you to check that you comply.", "Les conditions de Google demandent d'avoir 18 ans ou plus, d'utiliser un service payant en Europe, et réservent cet accès aux développeurs et à un usage professionnel, pas au grand public. C'est à vous de vérifier que vous les respectez."),
    ('voir_conditions', "Google's terms", 'Conditions de Google'),
    ('obtenir_cle', 'Get a key', 'Obtenir une clé'),
    ('votre_cle', 'Your key', 'Votre clé'),
    ('cle_la', 'A key is saved on this tablet.', 'Une clé est enregistrée sur cette tablette.'),
    ('cle_ou', 'Never give your key to anyone.', 'Ne donnez jamais votre clé à personne.'),
    ('case_cle', "I am 18 or older, this key is mine, and I have read and accept Google's terms and the text above.", "J'ai 18 ans ou plus, cette clé est la mienne, et j'ai lu et j'accepte les conditions de Google et le texte ci-dessus."),
    ('garder_cle', 'Save the key', 'Enregistrer la clé'),
    ('effacer_cle', 'Erase the key', 'Effacer la clé'),
    ('votre_demande', 'Your request to Google', 'Votre demande à Google'),
    ('demande_exemple', 'For example: replace the sky with a sunset', 'Par exemple : remplace le ciel par un coucher de soleil'),
    ('google_choix', 'Google receives the whole copy, but only the selected area of your photo will change.', "Google reçoit toute la copie, mais seul l'endroit choisi de votre photo changera."),
    ('google_entiere', 'The whole photo will be replaced by the result (about 2700 pixels wide at most). Undo brings yours back.', 'Toute la photo sera remplacée par le résultat (environ 2700 points de large au plus). Annuler rend la vôtre.'),
    ('envoi_avis_google', 'It will be handed over, at your request, to Google or to the app you choose, over the Internet.', "Elle sera remise, à votre demande, à Google ou à l'application que vous choisissez, par Internet."),
    ('envoyer_google', 'Send to Google', 'Envoyer à Google'),
    ('google_attend', 'Sent to Google, waiting for the result…', 'Envoyée à Google, attente du résultat…'),
    ('google_arrete', 'Stopped. The photo may already have been sent.', 'Arrêté. La photo était peut-être déjà partie.'),
    ('hors_ligne', 'No answer from Google: check the connection. The photo may have been sent.', 'Pas de réponse de Google : vérifiez la connexion. La photo a peut-être été envoyée.'),
    ('cle_refusee', 'Google refuses this key.', 'Google refuse cette clé.'),
    ('cle_illisible', 'The key can no longer be read: enter it again in Settings.', "La clé n'est plus lisible : remettez-la dans les Réglages."),
    ('quota', 'Google: limit reached or payment needed on your account.', 'Google : limite atteinte ou paiement nécessaire sur votre compte.'),
    ('service_refuse', 'Google did not accept the request.', "Google n'a pas accepté la demande."),
    ('sans_image', 'Google sent back no image.', "Google n'a pas renvoyé d'image."),
    ('autre_ia', 'Another AI', 'Autre IA'),
    ('autre_ia_non', 'Off. For those who already use another AI app (Gemini, ChatGPT…).', "Éteint. Pour ceux qui utilisent déjà l'application d'une autre IA (Gemini, ChatGPT…)."),
    ('autre_ia_oui', 'On: the button is in the panel on the right.', 'Activé : le bouton est dans le panneau de droite.'),
    ('autre_ia_aide', 'Hands a copy of the photo to the AI app you choose', "Remet une copie de la photo à l'application d'IA que vous choisissez"),
    ('activer_suite', 'Turn on…', 'Activer…'),
    ('activer', 'Turn on', 'Activer'),
    ('desactiver', 'Turn off', 'Désactiver'),
    ('renoncer', 'Cancel', 'Renoncer'),
    ('cond_marche', 'Pixane Photo can hand a copy of your photo to another AI app already installed on this tablet, which you use with your own account.', "Pixane Photo peut remettre une copie de votre photo à l'application d'une autre IA, déjà installée sur cette tablette et utilisée avec votre propre compte."),
    ('cond_choix', 'You alone decide to send a photo, which one, and to whom. Pixane never sends anything by itself and receives nothing.', "C'est vous seul qui décidez d'envoyer une photo, laquelle, et à qui. Pixane n'envoie jamais rien de lui-même et ne reçoit rien."),
    ('cond_resp', 'Pixane has no control over the app you choose and is not responsible for the information you send to it, nor for what it does with it: its own terms apply.', "Pixane ne contrôle pas l'application choisie et n'est pas responsable des informations que vous lui envoyez, ni de ce qu'elle en fait : ses propres conditions s'appliquent."),
    ('cond_prix', 'Its subscription, prices and age limit are between you and that company, which has no link with Pixane.', "Son abonnement, ses tarifs et son âge minimum se règlent entre vous et cette société, qui n'a aucun lien avec Pixane."),
    ('case_accepte', 'I have read this and I accept it.', "J'ai lu et j'accepte."),
    ('prepare_envoi', 'Preparing the copy…', 'Préparation de la copie…'),
    ('envoi_titre', 'This photo is about to leave Pixane', 'Cette photo va sortir de Pixane'),
    ('envoyer_a', 'Send the photo to…', 'Envoyer la photo à…'),
    ('image_envoyee', 'Image that will be sent', 'Image qui sera envoyée'),
    ('image_detail', 'Exact copy that will be sent: %1$d × %2$d, without location, date or device name.', "Copie exacte qui sera envoyée : %1$d × %2$d, sans position, date ni nom d'appareil."),
    ('envoi_avis', 'It will be handed over at your request to the app you choose next, which may send it over the Internet.', "Elle sera remise, à votre demande, à l'application que vous allez choisir, qui pourra l'envoyer sur Internet."),
    ('envoi_retour', 'To bring the result back: save it, then Open; or share it to Pixane Photo.', 'Pour reprendre le résultat : enregistrez-le puis Ouvrir, ou partagez-le vers Pixane Photo.'),
    ('case_droit', 'I choose to send this photo, and I have the right to (people who can be recognised have agreed).', "Je choisis d'envoyer cette photo et j'en ai le droit (les personnes reconnaissables sont d'accord)."),
    ('choisir_appli', 'Choose the app', "Choisir l'application"),
    ("bordeaux", "Burgundy", "Bordeaux"),
    ("rouge", "Red", "Rouge"),
    ("orange", "Orange", "Orange"),
    ("vert", "Green", "Vert"),
    ("turquoise", "Teal", "Turquoise"),
    ("bleu", "Blue", "Bleu"),
    ("violet", "Purple", "Violet"),
    ("couleur", "Colour", "Couleur"),
    ("taille_interface", "Whole interface", "Toute l'interface"),
    ("taille_texte", "Text", "Texte"),
    ("taille_icones", "Icons", "Icônes"),
    ("tailles_normales", "Normal sizes", "Tailles normales"),
    ("aide_tailles", "Applied at once and kept. The photo itself does not change.",
     "Appliqué tout de suite et gardé. La photo, elle, ne change pas."),
    ("aucune", "Nothing measured yet.", "Rien de mesuré pour l'instant."),
    ("jpeg", "JPEG (small file)", "JPEG (fichier léger)"),
    ("png", "PNG (no loss)", "PNG (sans perte)"),
    ("recadrer", "Crop", "Recadrer"),
    ("lumiere", "Light", "Lumière"),
    ("lumiere_titre", "Light and colours", "Lumière et couleurs"),
    ("filtres", "Filters", "Filtres"),
    ("retouche", "Retouch", "Retouche"),
    ("recadre", "Cropping…", "Recadrage…"),
    ("applique", "Applying…", "Application…"),
    ("appliquer", "Apply", "Appliquer"),
    ("remettre", "Reset", "Remettre"),
    ("auto", "Auto", "Auto"),
    ("pas_photo", "These tools change a photo; this page has none.", "Ces outils changent une photo ; cette page n'en a pas."),
    ("aide_recadrer", "Pull a corner or an edge; inside, the frame moves. Layers follow the photo.", "Tirez un coin ou un bord ; à l'intérieur, le cadre se déplace. Les calques suivent la photo."),
    ("f_libre", "Free", "Libre"),
    ("redresser", "Straighten", "Redresser"),
    ("toute_image", "Whole image", "Toute l'image"),
    ("tourner_g", "Turn left", "Tourner à gauche"),
    ("tourner_d", "Turn right", "Tourner à droite"),
    ("miroir_h", "Mirror left / right", "Miroir gauche / droite"),
    ("miroir_v", "Mirror top / bottom", "Miroir haut / bas"),
    ("l_lumiere", "Brightness", "Luminosité"),
    ("l_contraste", "Contrast", "Contraste"),
    ("l_hautes", "Highlights", "Parties claires"),
    ("l_ombres", "Shadows", "Ombres"),
    ("l_chaleur", "Warmth", "Chaleur"),
    ("l_teinte", "Tint (green / pink)", "Teinte (vert / rose)"),
    ("l_saturation", "Saturation", "Saturation"),
    ("l_nettete", "Sharpness", "Netteté"),
    ("l_vignette", "Dark corners", "Coins sombres"),
    ("fi_aucun", "None", "Aucun"),
    ("fi_eclat", "Vivid", "Éclat"),
    ("fi_doux", "Soft", "Doux"),
    ("fi_chaud", "Warm", "Chaud"),
    ("fi_froid", "Cold", "Froid"),
    ("fi_film", "Film", "Film"),
    ("fi_ancien", "Old", "Ancien"),
    ("fi_sepia", "Sepia", "Sépia"),
    ("fi_nb", "Black and white", "Noir et blanc"),
    ("fi_nb_fort", "Strong B&W", "N & B fort"),
    ("r_tampon", "Clone", "Tampon"),
    ("r_flou", "Blur", "Flou"),
    ("r_net", "Sharpen", "Netteté"),
    ("r_clair", "Lighten", "Éclaircir"),
    ("r_sombre", "Darken", "Assombrir"),
    ("r_tampon_aide", "Touch the place to copy from, then rub where it must go.", "Touchez l'endroit à copier, puis frottez là où il doit aller."),
    ("r_flou_aide", "Rub to soften: a background, a face in the distance.", "Frottez pour adoucir : un fond, un visage au loin."),
    ("r_net_aide", "Rub to bring out the details.", "Frottez pour faire ressortir les détails."),
    ("r_clair_aide", "Rub a dark area to brighten it.", "Frottez une zone sombre pour l'éclaircir."),
    ("r_sombre_aide", "Rub an area that is too bright.", "Frottez une zone trop claire."),
    ("source", "Choose where to copy from", "Choisir l'endroit à copier"),
    ("source_prise", "Copying from here. Now rub where it must go.", "L'endroit à copier est choisi. Frottez maintenant là où il doit aller."),
    ("estompe", "Smudge", "Estompe"),
    ("remplir", "Fill", "Remplir"),
    ("formes", "Shapes", "Formes"),
    ("selection", "Select", "Sélection"),
    ("outils", "Tools", "Outils"),
    ("force", "Strength", "Force"),
    ("remplit", "Filling…", "Remplissage…"),
    ("tolerance", "Tolerance", "Tolérance"),
    ("aide_remplir", "Touch a closed area: it fills with the colour. If the colour spills over, lower the tolerance or close the line.", "Touchez une zone fermée : elle se remplit de la couleur. Si ça déborde, baissez la tolérance ou fermez le trait."),
    ("aide_estompe", "Rub: the paint of this layer spreads like charcoal under a finger.", "Frottez : la couleur de ce calque s'étale, comme du fusain sous le doigt."),
    ("aide_forme", "Drag from one corner to the other. The line uses the chosen pencil.", "Glissez d'un coin à l'autre. Le trait est celui du crayon choisi."),
    ("f_ligne", "Line", "Ligne"),
    ("f_fleche", "Arrow", "Flèche"),
    ("f_rectangle", "Rectangle", "Rectangle"),
    ("f_ellipse", "Ellipse", "Ovale"),
    ("f_triangle", "Triangle", "Triangle"),
    ("regulier", "Regular (Shift)", "Régulière (Maj)"),
    ("pleine", "Filled", "Pleine"),
    ("aide_selection", "Draw around a part of this layer to move it, resize it or turn it.", "Entourez une partie de ce calque pour la déplacer, l'agrandir ou la tourner."),
    ("aide_flottant", "Drag to move. Corner: resize. Top handle: turn. Touch beside it to put it down.", "Glissez pour déplacer. Coin : agrandir. Poignée du haut : tourner. Touchez à côté pour poser."),
    ("tout_calque", "Take the whole layer", "Prendre tout le calque"),
    ("inserer", "Insert an image…", "Insérer une image…"),
    ("poser_ici", "Put down", "Poser"),
    ("miroir", "Mirror", "Miroir"),
    ("copier", "Copy", "Copier"),
    ("rien_ici", "Nothing painted there on this layer.", "Rien de peint à cet endroit dans ce calque."),
    ("symetrie", "Symmetry", "Symétrie"),
    ("s_aucune", "None", "Aucune"),
    ("s_gauche_droite", "Left / right", "Gauche / droite"),
    ("s_haut_bas", "Top / bottom", "Haut / bas"),
    ("s_quatre", "Four", "Quatre"),
    ("s_rosace", "Rosette", "Rosace"),
    ("p_titre", "Adjust this pencil…", "Régler ce crayon…"),
    ("p_taille", "Pressure: width", "Pression : largeur"),
    ("p_force", "Pressure: density", "Pression : densité"),
    ("p_dur", "Sharp edge", "Bord net"),
    ("p_grain", "Paper grain", "Grain du papier"),
    ("p_debit", "Flow", "Débit"),
    ("p_garder", "Keep as my pencil", "Garder comme mon crayon"),
    ("p_remettre", "As before", "Comme avant"),
    ("mon_crayon", "Mine %1$d", "Le mien %1$d"),
    ("p_stylet", "Pen sensitivity", "Sensibilité du stylet"),
    ("aide_stylet_force", "Higher: a light touch is enough. Applies to all pencils.", "Plus haut : il suffit d'appuyer doucement. Vaut pour tous les crayons."),
    ("calques", "Layers", "Calques"),
    ("calque_n", "Layer %1$d", "Calque %1$d"),
    ("calque_masque", "This layer is hidden: show it to draw on it.", "Ce calque est masqué : montrez-le pour y dessiner."),
    ("c_ajouter", "New layer", "Nouveau calque"),
    ("c_dupliquer", "Duplicate", "Dupliquer"),
    ("c_fusionner", "Merge down", "Fusionner avec celui du dessous"),
    ("c_monter", "Move up", "Monter"),
    ("c_descendre", "Move down", "Descendre"),
    ("c_supprimer", "Delete the layer", "Supprimer le calque"),
    ("c_masquer", "Hide", "Masquer"),
    ("c_montrer", "Show", "Montrer"),
    ("c_opacite", "Layer opacity", "Opacité du calque"),
    ("c_photo", "Below: the photo, which never changes.", "En dessous : la photo, qui ne change jamais."),
    ("papier", "Paper colour", "Couleur du papier"),
    ("melange", "Blending", "Mélange"),
    ("m_normal", "Normal", "Normal"),
    ("m_multiplier", "Multiply", "Multiplier"),
    ("m_eclaircir", "Screen", "Éclaircir"),
    ("m_incruster", "Overlay", "Incruster"),
    ("verrou", "Paint only what is already painted", "Ne peindre que sur le déjà peint"),
    ("aide_calques", "Sketch on one layer, ink on another above, colour in between. “Multiply” keeps the line visible under the colour.", "Croquis sur un calque, encre sur un autre au-dessus, couleur entre les deux. « Multiplier » laisse voir le trait sous la couleur."),
    ("mes_dessins", "My drawings", "Mes dessins"),
    ("mes_dessins_aide", "Kept automatically, on this tablet only. Uninstalling the app deletes them: use Save to keep a copy in your photos.", "Gardés tout seuls, sur cette tablette seulement. Désinstaller l'application les efface : « Enregistrer » met une copie dans vos photos."),
    ("aucun_dessin", "No drawing kept yet.", "Aucun dessin gardé pour l'instant."),
    ("pas_garde", "The drawing could not be kept: is the tablet full?", "Le dessin n'a pas pu être gardé : la tablette est-elle pleine ?"),
    ("supprimer", "Delete", "Supprimer"),
    ("supprimer_titre", "Delete this drawing?", "Supprimer ce dessin ?"),
    ("supprimer_texte", "It cannot be recovered.", "Il ne pourra pas être retrouvé."),
    ("png_sans_papier", "PNG without the paper (transparent)", "PNG sans le papier (transparent)"),
    ("plein", "Full screen", "Plein écran"),
    ("plein_sortir", "Leave full screen", "Quitter le plein écran"),
    ("deplacer_barre", "Move the bar", "Déplacer la barre"),
    ("crayons", "Pencils", "Crayons"),
    ("taille_opacite", "Size and opacity", "Taille et opacité"),
    ("main_dessine", "Drawing hand", "Main qui dessine"),
    ("gaucher", "Left", "Gauche"),
    ("droitier", "Right", "Droite"),
    ("e_gestes", "Finger gestures", "Gestes des doigts"),
    ("e_gestes_aide", "Two-finger tap: undo. Three-finger tap: redo.", "Toucher à deux doigts : annuler. À trois doigts : rétablir."),
    ("zoom", "Zoom in, zoom out", "Zoomer, dézoomer"),
    ("entrees", "Ways of working", "Façons de travailler"),
    ("e_doigt", "Drawing with a finger", "Dessiner au doigt"),
    ("e_doigt_aide", "Until a pen is used. Off: a finger only moves the image.", "Tant qu'aucun stylet n'a servi. Éteint : le doigt déplace seulement l'image."),
    ("e_souris", "Mouse", "Souris"),
    ("e_souris_aide", "Left: the tool. Right: erase. Middle: move. Wheel: zoom; with Shift: size.", "Gauche : l'outil. Droit : gommer. Milieu : déplacer. Molette : zoomer ; avec Maj : la taille."),
    ("e_pave", "Touchpad", "Pavé tactile"),
    ("e_pave_aide", "One finger: the tool. Two fingers: move. Pinch: zoom.", "Un doigt : l'outil. Deux doigts : déplacer. Pincer : zoomer."),
    ("e_clavier", "Keyboard shortcuts", "Raccourcis du clavier"),
    ("e_clavier_aide", "Typing text always works.", "Écrire un texte marche toujours."),
    ("aide_entrees", "Turned off, the mouse or the touchpad no longer acts on the image, but the buttons still work. The pen always works.", "Éteints, la souris ou le pavé n'agissent plus sur l'image, mais les boutons marchent toujours. Le stylet marche toujours."),
    ("raccourcis", "Shortcuts…", "Raccourcis…"),
    ("raccourcis_suite", "Space held: move the image with the mouse. Page Up, Page Down: size, like [ and ]. Esc: give up the current text or colour pick.", "Espace tenu : déplacer l'image à la souris. Page haut, Page bas : la taille, comme [ et ]. Échap : renoncer au texte ou à la pipette en cours."),
    ("onglet_photo", "Photo", "Photo"),
    ("onglet_dessin", "Drawing", "Dessin"),
    ("onglet_ia", "AI", "IA"),
    ("photo_titre", "PHOTO", "PHOTO"),
    ("aide_photo", "Open a photo: crop, light, filters, retouch and text are on the left. “Drawing” draws over it, “AI” erases an object or upscales.", "Ouvrez une photo : recadrer, lumière, filtres, retouche et texte sont à gauche. « Dessin » dessine par-dessus, « IA » efface un objet ou agrandit."),
    ("page_blanche", "Blank page", "Page blanche"),
    ("nouvelle_page", "New page…", "Nouvelle page…"),
    ("page_paysage", "Landscape", "Paysage"),
    ("page_portrait", "Portrait", "Portrait"),
    ("page_carree", "Square", "Carrée"),
    ("page_a4_debout", "A4 portrait", "A4 debout"),
    ("page_a4_couchee", "A4 landscape", "A4 couchée"),
    ("aide_page", "Open a photo or choose a blank page to draw.", "Ouvrez une photo ou choisissez une page blanche pour dessiner."),
    ("dessiner", "Draw", "Dessiner"),
    ("gomme", "Eraser", "Gomme"),
    ("pipette", "Pick colour", "Pipette"),
    ("opacite", "Opacity", "Opacité"),
    ("couleur_titre", "COLOUR", "COULEUR"),
    ("recentes", "Recent", "Récentes"),
    ("stable", "Steadier line", "Trait plus stable"),
    ("tout_effacer", "Empty this layer", "Vider ce calque"),
    ("aide_dessin", "The drawing stays above the photo, which never changes. Pen: press, tilt; its button or its eraser erases. Two fingers: move, zoom, turn the page; a short tap undoes.", "Le dessin reste par-dessus la photo, qui ne change jamais. Stylet : appuyez, inclinez ; son bouton ou sa gomme efface. Deux doigts : déplacer, zoomer, tourner la page ; un toucher bref annule."),
    ("aide_pipette", "Touch the image to pick its colour.", "Touchez l'image pour prendre sa couleur."),
    ("b_crayon", "Pencil", "Crayon"),
    ("b_stylo", "Pen", "Stylo"),
    ("b_plume", "Ink pen", "Plume"),
    ("b_calligraphie", "Calligraphy", "Calligraphie"),
    ("b_feutre", "Marker", "Feutre"),
    ("b_surligneur", "Highlighter", "Surligneur"),
    ("b_fusain", "Charcoal", "Fusain"),
    ("b_pastel", "Pastel", "Pastel"),
    ("b_gouache", "Gouache", "Gouache"),
    ("b_aquarelle", "Watercolour", "Aquarelle"),
    ("b_aerographe", "Airbrush", "Aérographe"),
]
ICONES = ("ouvrir", "enregistrer", "annuler", "retablir", "ajuster", "baguette", "lasso", "pinceau", "texte", "main", "effacer", "upscale")


def textes():
    for dossier, i in (("values", 1), ("values-fr", 2)):
        d = APP / "res" / dossier
        d.mkdir(parents=True, exist_ok=True)
        lignes = [f'    <string name="{t[0]}">' + t[i].replace("&", "&amp;").replace("'", "\\'") + "</string>" for t in TEXTES]
        (d / "strings.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + "\n".join(lignes) + "\n</resources>\n",
                                       encoding="utf-8", newline="\n")


def icones():
    """Les dessins de Pixane Photo (PC), chaque forme changée en chemin."""
    source = Path("D:/retouche-ia/pixane/icones.py").read_text(encoding="utf-8")
    r_ = lambda v: f"{v:g}"
    sortie = ["package pixane.app", "", "/** Icônes de Pixane Photo (24 × 24, au trait) ; fabriqué par outils/textes.py. Deuxième texte : en couleur d'accent. */",
              "object Traces {"]
    for nom in ICONES:
        m = re.search(r'^    "' + nom + r'": ((?:\s*\'[^\n]*\',?\n)+)', source, re.M)
        brut = "".join(re.findall(r"'([^'\n]*)'", m.group(1)))
        noir, accent = [], []
        for balise, a in re.findall(r"<(\w+)([^>]*?)/?>", brut):
            def n(k):
                v = re.search(r"(?<![\w-])" + k + r'="([^"]*)"', a)
                return float(v[1]) if v else 0.0
            if balise == "path":
                d = re.search(r'(?<![\w-])d="([^"]*)"', a)[1]
            elif balise == "circle":
                x, y, r = n("cx"), n("cy"), n("r")
                d = f"M{r_(x - r)} {r_(y)}a{r_(r)} {r_(r)} 0 1 0 {r_(2 * r)} 0a{r_(r)} {r_(r)} 0 1 0 {r_(-2 * r)} 0z"
            elif balise == "rect":
                x, y, r = n("x"), n("y"), n("rx")
                w, h = n("width") - 2 * r, n("height") - 2 * r
                q = f"a{r_(r)} {r_(r)} 0 0 1 "
                d = (f"M{r_(x + r)} {r_(y)}h{r_(w)}{q}{r_(r)} {r_(r)}v{r_(h)}{q}{r_(-r)} {r_(r)}h{r_(-w)}{q}{r_(-r)} {r_(-r)}"
                     f"v{r_(-h)}{q}{r_(r)} {r_(-r)}z")
            else:
                raise SystemExit(f"{nom} : {balise} pas prévu")
            (accent if 'stroke="A"' in a else noir).append(d)
        sortie.append(f'    val {nom} = "{" ".join(noir)}" to\n        "{" ".join(accent)}"')
    sortie.append('    val oeil = "M2.5 12C4.5 7.8 8 5.5 12 5.5s7.5 2.3 9.5 6.5c-2 4.2-5.5 6.5-9.5 6.5S4.5 16.2 2.5 12z" to\n'
                  '        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z"')
    sortie.append('    val envoi = "M12 15V4M8 7.8 12 4l4 3.8" to "M5 12.5V18a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-5.500"')
    sortie.append('    val tailles = "M3 18.5 8.5 5 14 18.5M5 14h7" to "M18 7v11M15.3 9.7 18 7l2.7 2.7M15.3 15.3 18 18l2.7-2.7"')
    sortie.append('    val montre = "M4 13a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z M9.5 2.5h5" to "M12 8.5V13l3 2"')
    sortie.append('    val photo = "M5 4.5h14a1.5 1.5 0 0 1 1.5 1.5v12a1.5 1.5 0 0 1-1.5 1.5H5A1.5 1.5 0 0 1 3.5 18V6A1.5 1.5 0 0 1 5 4.5z M3.5 16.5l5-5 4 4 2.5-2.5 5.5 5" to "M14 9a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z"')
    sortie.append('    val page = "M13.5 3.5H7A1.5 1.5 0 0 0 5.5 5v14A1.5 1.5 0 0 0 7 20.5h10a1.5 1.5 0 0 0 1.5-1.5V8.5z M13.5 3.5v5h5" to "M12 11.5v6M9 14.5h6"')
    sortie.append('    val crayon = "M4 20l1.2-4.7L16 4.5a1.8 1.8 0 0 1 2.5 0l1 1a1.8 1.8 0 0 1 0 2.5L8.700 18.800z M14 6.500l3.500 3.500" to "M12.500 20.500h7.500"')
    sortie.append('    val gomme = "M7.500 19.500 3.600 15.600a1.500 1.500 0 0 1 0-2.100l9.300-9.300a1.500 1.500 0 0 1 2.100 0l4.900 4.900a1.500 1.500 0 0 1 0 2.100L11.600 19.500z M8.500 8.600l7 7" to "M14.500 20h5.500"')
    sortie.append('    val pipette = "M4 20l1-4 8-8 3 3-8 8z M11.500 6.500l6 6 M14.500 7l2.300-2.300a1.800 1.800 0 0 1 2.500 2.500L17 9.500" to "M13 20h7"')
    sortie.append('    val plein = "M9 4H4v5M15 4h5v5M9 20H4v-5M15 20h5v-5" to "M4.500 4.500 9 9M19.500 4.500 15 9M4.500 19.500 9 15M19.500 19.500 15 15"')
    sortie.append('    val reduire = "M9.500 4.500v5h-5M14.500 4.500v5h5M9.500 19.500v-5h-5M14.500 19.500v-5h5" to ""')
    sortie.append('    val reglage = "M4 7h9M17 7h3M4 17h3M11 17h9" to "M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"')
    sortie.append('    val plus = "M12 5v14M5 12h14" to ""')
    sortie.append('    val copie = "M10 8.500h9a1.500 1.500 0 0 1 1.500 1.500v9a1.500 1.500 0 0 1-1.500 1.500h-9a1.500 1.500 0 0 1-1.500-1.500v-9a1.500 1.500 0 0 1 1.500-1.500z" to "M5.500 15.500H5A1.500 1.500 0 0 1 3.500 14V5A1.500 1.500 0 0 1 5 3.500h9A1.500 1.500 0 0 1 15.500 5v.5"')
    sortie.append('    val fusion = "M4 6h16M4 19h16" to "M12 8.500v7M9 12.500l3 3 3-3"')
    sortie.append('    val monter = "M12 19V6" to "M7 11l5-5 5 5"')
    sortie.append('    val descendre = "M12 5v13" to "M7 13l5 5 5-5"')
    sortie.append('    val poubelle = "M5.500 7l1 12a1.500 1.500 0 0 0 1.500 1.500h8a1.500 1.500 0 0 0 1.500-1.500l1-12M4 7h16M9 7V4.500h6V7" to "M10 11v5.500M14 11v5.500"')
    sortie.append('    val calques = "M12 4l8.500 4.500L12 13 3.500 8.500z" to "M3.500 12.500 12 17l8.500-4.500M3.500 16 12 20.500l8.500-4.500"')
    sortie.append('    val dessins = "M5 4h5v6H5zM14 4h5v6h-5zM5 14h5v6H5z" to "M14 14h5v6h-5z"')
    sortie.append('    val estompe = "M9 21v-5.500l-3-3.500V8.500a1.500 1.500 0 0 1 3 0V4.500a1.500 1.500 0 0 1 3 0V11l4.500 1.200a2 2 0 0 1 1.500 2V17l-1.500 4" to "M15 5c2-1.500 3.500.500 6-1M16 8.500c1.500-1 3 0 4.500-.5"')
    sortie.append('    val pot = "M11 4 4 11a1.500 1.500 0 0 0 0 2l5.500 5.500a1.500 1.500 0 0 0 2 0L18.500 11.500z M8.500 2.500 11 5" to "M20.500 14.500c1 1.600 1.500 2.400 1.500 3.200a1.500 1.500 0 0 1-3 0c0-.8.500-1.600 1.500-3.200z"')
    sortie.append('    val formes = "M4 4.500h9v9H4z" to "M10 15.500a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z"')
    sortie.append('    val boite = "M5 5h5v5H5zM14 5h5v5h-5zM5 14h5v5H5z" to "M16.500 13.500v6M13.500 16.500h6"')
    sortie.append('    val recadrer = "M6 2v14a2 2 0 0 0 2 2h14" to "M2 6h14a2 2 0 0 1 2 2v14"')
    sortie.append('    val soleil = "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z" to "M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.4 1.4M17 17l1.4 1.4M5.6 18.4l1.4 -1.4M17 7l1.4 -1.4"')
    sortie.append('    val filtres = "M7 9a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z" to "M3 15a5 5 0 1 0 10 0a5 5 0 1 0 -10 0zM11 15a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z"')
    sortie.append('    val tampon = "M9.5 16c0 -3 -1.5 -4 -1.5 -7a4 4 0 0 1 8 0c0 3 -1.5 4 -1.5 7M5 16h14v3H5z" to "M4 22h16"')
    sortie.append('    val tourner_g = "M4 12a8 8 0 1 0 2.5 -5.8" to "M4 3v4h4"')
    sortie.append('    val tourner_d = "M20 12a8 8 0 1 1 -2.5 -5.8" to "M20 3v4h-4"')
    sortie.append('    val miroir_h = "M12 3v18" to "M9 7L3 17h6zM15 7l6 10h-6z"')
    sortie.append('    val miroir_v = "M3 12h18" to "M7 9L17 3v6zM7 15l10 6v-6z"')
    (APP / "kotlin/pixane/app/Traces.kt").write_text("\n".join(sortie + ["}"]) + "\n", encoding="utf-8", newline="\n")


textes()
icones()
print(len(TEXTES), "textes,", len(ICONES) + 32, "icônes")
