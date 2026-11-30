# Honoka Bot

Application Android de conversation, dans l’esprit de ChatGPT, qui parle à Grok via l’API xAI. L’interface est en français. Vous fournissez votre propre clé API : elle reste chiffrée sur le téléphone et n’est jamais incluse dans le code source.

Le dépôt est public. N’y commitez ni clé API, ni keystore, ni mot de passe.

## Fonctions

- Bulles utilisateur et assistante, champ de saisie, bouton d’envoi
- Réponses en direct (flux SSE de l’API Chat Completions)
- Rendu Markdown des réponses (gras, listes, code, tableaux, liens)
- Nouvelle conversation et tiroir des conversations précédentes (Room, sur l’appareil)
- Thème sombre Material 3
- Écran Paramètres : clé API xAI et choix du modèle
- Messages d’erreur en français (clé absente, réseau, refus de la clé, quota, erreur du service)

Point de terminaison : `POST https://api.x.ai/v1/chat/completions` (compatible OpenAI, `"stream": true`). Les modèles proposés suivent la documentation xAI de novembre 2026 : **grok-4.7** (par défaut), grok-4.6, grok-4.5, grok-4.3, grok-4.20-0309-non-reasoning et grok-4.20-0309-reasoning. Un champ permet d’indiquer un autre identifiant quand xAI en publie un nouveau.

## Obtenir une clé API xAI

1. Créez un compte sur [console.x.ai](https://console.x.ai).
2. Ouvrez la page **API Keys** et créez une clé. Elle commence en général par `xai-`.
3. Ajoutez des crédits sur la console si nécessaire : sans crédits, l’API refuse les requêtes.
4. Dans l’application : menu → **Paramètres** → collez la clé → choisissez le modèle → **Enregistrer**.

La clé est stockée avec EncryptedSharedPreferences (Android Keystore). Elle n’est envoyée qu’à `api.x.ai`. La sauvegarde cloud de l’application est désactivée.

## Compiler l’APK debug

Prérequis : JDK 17 ou 21, Android SDK 35 (Build-Tools 35.0.0).

```bash
export ANDROID_HOME="$HOME/android-sdk"   # le dossier qui contient platforms/ et build-tools/
./gradlew assembleDebug
```

L’APK est ici :

```text
app/build/outputs/apk/debug/app-debug.apk
```

Installation sur un appareil (débogage USB activé) :

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Vous pouvez aussi copier l’APK sur le téléphone et l’ouvrir. Autorisez l’installation depuis cette source si Android le demande. Android 8.0 (API 26) minimum. Cet APK debug est signé avec le certificat de debug automatique d’Android Studio : il convient à un usage personnel, pas à une publication sur le Play Store.

Tests unitaires (parseur SSE, historique, client HTTP simulé) :

```bash
./gradlew testDebugUnitTest
```

## Télécharger l’APK sans Android Studio

Le workflow GitHub Actions **Build APKs** lance `assembleDebug` à chaque push sur `main`, sur chaque pull request, et à la demande (**Run workflow**). Aucun secret n’est nécessaire pour cette étape.

1. Ouvrez l’onglet **Actions**.
2. Cliquez sur l’exécution voulue.
3. Téléchargez l’artefact **honoka-bot-debug**.
4. Installez l’APK comme ci-dessus.

## Signer l’APK release

La signature release lit quatre valeurs, jamais écrites dans le dépôt :

| Nom | Rôle |
| --- | --- |
| `KEYSTORE_PATH` | Chemin du fichier keystore |
| `KEYSTORE_PASSWORD` | Mot de passe du keystore |
| `KEY_ALIAS` | Alias de la clé |
| `KEY_PASSWORD` | Mot de passe de la clé |

Gradle les cherche dans cet ordre : propriété Gradle (`-P` ou `~/.gradle/gradle.properties`), variable d’environnement, puis fichier `keystore.properties` à la racine du dépôt. Si une valeur manque, ou si le fichier n’existe pas, `assembleRelease` réussit quand même et produit un APK **non signé** (`app-release-unsigned.apk`), que le téléphone refusera d’installer. Le build debug ne dépend pas de ces valeurs.

`*.jks`, `*.keystore` et `keystore.properties` sont dans `.gitignore`. Ne les retirez pas.

### 1. Générer un keystore avec keytool

`keytool` est fourni avec le JDK. Choisissez un mot de passe long et un alias stable : vous en aurez besoin pour toutes les mises à jour de l’application. Placez le fichier **en dehors du dépôt** (ou dans un chemin déjà ignoré).

```bash
keytool -genkeypair -v \
  -keystore "$HOME/honoka-release.keystore" \
  -alias honoka \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

La commande demande le mot de passe du keystore, celui de la clé et le nom distinctif (`CN=Honoka Bot, O=Personnel, C=FR` suffit). Avec le format PKCS12, utilisé par défaut sur les JDK récents, les deux mots de passe sont les mêmes : si vous en tapez un second, `keytool` l’ignore. Le plugin Android accepte ce keystore. `KEY_PASSWORD` doit alors reprendre exactement `KEYSTORE_PASSWORD`. Pour deux mots de passe distincts, ajoutez `-storetype JKS` à la commande.

Vérifiez le contenu, sans afficher les mots de passe dans un fichier suivi par git :

```bash
keytool -list -keystore "$HOME/honoka-release.keystore"
```

Pour compiler en local :

```bash
export KEYSTORE_PATH="$HOME/honoka-release.keystore"
export KEYSTORE_PASSWORD="le-mot-de-passe-du-keystore"
export KEY_ALIAS="honoka"
export KEY_PASSWORD="le-mot-de-passe-de-la-cle"
./gradlew assembleRelease
```

Variante équivalente, fichier ignoré par git à la racine du clone (ne le commitez pas) :

```properties
KEYSTORE_PATH=/home/vous/honoka-release.keystore
KEYSTORE_PASSWORD=le-mot-de-passe-du-keystore
KEY_ALIAS=honoka
KEY_PASSWORD=le-mot-de-passe-de-la-cle
```

Enregistrez ce bloc sous le nom `keystore.properties`, puis lancez `./gradlew assembleRelease`. L’APK signé est :

```text
app/build/outputs/apk/release/app-release.apk
```

Conservez le keystore et les mots de passe ailleurs (gestionnaire de mots de passe). Sans eux, vous ne pourrez plus publier de mise à jour sous la même signature.

### 2. Encoder le keystore en base64

GitHub Actions ne reçoit pas le fichier : seulement un secret texte. Encodez-le sur une seule ligne.

Linux :

```bash
base64 -w 0 "$HOME/honoka-release.keystore" > /tmp/honoka-keystore.b64
```

macOS :

```bash
base64 -i "$HOME/honoka-release.keystore" | tr -d '\n' > /tmp/honoka-keystore.b64
```

Le fichier `/tmp/honoka-keystore.b64` contient le keystore. Ne le commitez pas, ne le collez pas dans une issue. Vous pouvez le copier dans le presse-papiers (`xclip` / `pbcopy`) uniquement pour l’étape suivante, puis le supprimer (`rm /tmp/honoka-keystore.b64`).

### 3. Ajouter les secrets dans GitHub

Dépôt GitHub → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**. Créez ces quatre secrets (le cinquième n’existe pas : le chemin du fichier est reconstruit par le workflow) :

| Secret | Valeur |
| --- | --- |
| `KEYSTORE_BASE64` | le contenu de `honoka-keystore.b64` |
| `KEYSTORE_PASSWORD` | mot de passe du keystore |
| `KEY_ALIAS` | `honoka` (ou l’alias choisi avec keytool) |
| `KEY_PASSWORD` | mot de passe de la clé (souvent identique au mot de passe du keystore) |

Les secrets d’un dépôt public ne sont pas visibles par les lecteurs, mais ils sont utilisables par les workflows de ce dépôt. Ne les mettez pas dans le README, les logs, ni `gradle.properties` versionné.

Avec GitHub CLI, à la place du formulaire :

```bash
gh secret set KEYSTORE_BASE64 < /tmp/honoka-keystore.b64
gh secret set KEYSTORE_PASSWORD
gh secret set KEY_ALIAS
gh secret set KEY_PASSWORD
```

`gh secret set` sans redirection demande la valeur sans l’afficher.

### 4. Lancer le workflow

Le workflow **Build APKs** construit toujours l’APK debug. Si les quatre secrets sont présents, il décode `KEYSTORE_BASE64` dans un fichier temporaire du runner (hors du dépôt), lance `assembleRelease`, vérifie la signature avec `apksigner`, et publie l’artefact **honoka-bot-release**. Si un secret manque, cette étape est ignorée et le debug reste disponible.

Relancez le workflow depuis **Actions** → **Build APKs** → **Run workflow**, ou poussez un commit sur `main`. Téléchargez **honoka-bot-release** comme l’APK debug. Installez-le avec `adb install -r` ou en ouvrant le fichier sur le téléphone.

## Essayer l’application

1. Installez l’APK debug ou release.
2. Ouvrez Honoka Bot.
3. Menu → Paramètres → collez la clé API → Grok 4.7 → Enregistrer.
4. Revenez au chat et envoyez un message. La réponse s’affiche au fil de l’eau.
5. Le menu liste les conversations enregistrées sur l’appareil. **Nouvelle conversation** en commence une autre.

## Vie privée

- Clé API chiffrée sur l’appareil, conversations dans une base Room locale.
- Aucune clé API et aucun keystore dans le dépôt.
- Sauvegarde Android et transfert d’appareil exclus pour les préférences et la base.
- Les messages partent vers `https://api.x.ai` avec votre clé, et sont facturés sur votre compte xAI.

## Organisation du code

- `data/api` : client OkHttp, flux SSE, modèles Grok
- `data/local` : Room (conversations et messages)
- `data/settings` : clé chiffrée et modèle (DataStore)
- `ui` : Jetpack Compose, Material 3
- `app/build.gradle.kts` : signature release conditionnelle
