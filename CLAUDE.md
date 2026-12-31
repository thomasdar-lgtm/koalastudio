# Koalastudio — reprise
- APK Android (Kotlin/Compose), S25 de Thomas. Réponses en français, courtes ; maquette à valider avant tout changement visuel. Rester simple : deux onglets, pas de statistiques ni de calendrier.
- Stockage 100 % local et privé : `filesDir/videos` (vidéos, .zip de sources, `koalastudio.json`), pour qu'aucun nettoyage du téléphone n'y touche. L'ancien dossier public `Movies/Koalastudio` (1.0.x) y est déménagé au lancement. Aucune vidéo dans ce dépôt.
- Nom des vidéos : `Episode_N_Titre_vX.mp4`. Même numéro d'épisode = l'appli propose de remplacer l'ancienne version.
- Titre, description et vignette préremplis : ajouter à la fin du .mp4 une boîte `free` contenant `KOALASTUDIO1` + JSON `{"titre","description","vignette"(ms)}` (voir `outils/fiche.py`).
- `essai/` + workflow « Essai » : vrai essai sur téléphone virtuel (branche `essai-logs`).
- À chaque version : monter `versionCode` et `versionName` ; un push sur `main` compile et publie. Comptes rendus et captures : branche `build-logs`.
