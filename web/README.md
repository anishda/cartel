# Cartel web (prototype)

Version web installable (PWA) de Cartel, pour l'utiliser sur iPhone sans recompiler ni signer l'app. C'est un **prototype de faisabilité** : un seul écran, sans favoris, réglages ni traduction. Les apps Android et iOS ne changent pas.

Le code de `:core` est compilé en Kotlin/Wasm **sans modification**. Seuls les accès au navigateur sont propres au web :

| Besoin | Solution | Où |
|---|---|---|
| Packs SQLite | sqlite-wasm, pack chargé en mémoire | `androidx/sqlite`, `bridge.js` |
| Stockage des packs | Cache Storage | `bridge.js` |
| Voix | Web Speech API (voix du système) | `WebSpeechSynthesizer.kt` |
| OCR | Tesseract, français et anglais | `TesseractTextRecognizer.kt` |
| Hors ligne | service worker | `sw.js` |

`androidx.sqlite` propose des cibles web, mais avec une API `suspend` et sans `sqlite-bundled`. Le prototype fournit donc sa propre petite couche bloquante, de même API.

## Compiler et essayer

Build Gradle autonome, à lancer depuis la racine du dépôt :

```bash
./gradlew -p web wasmJsNodeTest   # les tests communs de :core, en WebAssembly
./gradlew -p web site             # le site complet dans web/build/site
web/deploy/fetch-packs.sh web/build/site
python3 -m http.server 8080 --directory web/build/site
```

En local, `http://localhost:8080` suffit. Sur un téléphone, le service worker et la caméra exigent **HTTPS**.

## Déployer

1. Copier `web/build/site/` dans le dossier servi, sans effacer `packs/` (`rsync -a --delete --exclude packs/`).
2. Facultatif : inclure [`deploy/nginx.conf`](deploy/nginx.conf) dans la configuration du site (compression et mise à jour).
3. Lancer [`deploy/fetch-packs.sh`](deploy/fetch-packs.sh) une fois, puis chaque semaine par cron. Les packs doivent venir du même site : GitHub n'envoie pas d'en-tête CORS sur les fichiers de release.
4. Sur iPhone : ouvrir l'adresse dans Safari, puis Partager, « Sur l'écran d'accueil ».

Le site fonctionne aussi dans un sous-dossier (`https://exemple.org/cartel/`).
