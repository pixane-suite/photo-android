# Pixane Photo pour tablette Android

Version allégée de Pixane Photo (Suite Pixane) : choisir un objet d'un toucher, l'entourer ou le peindre au stylet, l'effacer, agrandir la photo. L'IA tourne sur la tablette, l'application n'a pas accès à Internet.

En cours, pas publiée. Licence Pixane 1.3 (voir LICENSE).

- `coeur` : les calculs, sans Android ; `banc` : essai des calculs sur PC ; `app` : l'application.
- Provisoire, version d'essai seulement (`app/src/debug`) : banc d'essai et captures annotées.
- Composants : ONNX Runtime (MIT), Jetpack Compose et Kotlin (Apache 2.0) ; modèles SAM 2.1 tiny (Apache 2.0), LaMa (Apache 2.0), Real-ESRGAN (BSD-3).

Affichage (bouton « A » en haut à droite) : 7 couleurs au choix (bordeaux d'office), toute l'interface de 75 à 200 %, texte de 80 à 150 %, quatre tailles d'icônes.
