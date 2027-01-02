<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · Français · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

Sauvegardez et parcourez vos fichiers en utilisant un canal Telegram privé comme stockage.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#prérequis)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#prérequis)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#prérequis)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#prérequis)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Sommaire

- [À propos](#à-propos) · [Fonctionnalités](#fonctionnalités) · [Captures d'écran](#captures-décran)
- **Installation** : [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Prérequis](#prérequis) · [Premiers pas](#premiers-pas) · [Empaqueter l'application de bureau](#empaqueter-lapplication-de-bureau)
- [Importer des fichiers existants](#importer-des-fichiers-existants) · [Bon à savoir](#bon-à-savoir)
- [Architecture](#architecture) · [Modèle de sécurité](#modèle-de-sécurité) · [Tests](#tests)
- [Contribuer](#contribuer) · [Licence](#licence)

---

## À propos

TeleDrive stocke vos fichiers dans un canal Telegram privé de votre propre compte.
Il n'y a pas de serveur TeleDrive ni de compte à créer chez nous. L'application
conserve un index local pour que la navigation et la recherche restent rapides et
fonctionnent hors connexion.

Une seule base de code Compose Multiplatform produit l'application Android et les
applications de bureau Windows, Linux x86_64 et macOS. Elles partagent le moteur
de stockage, le chiffrement, les transferts et toute la couche d'interface, et
toutes parcourent le même Drive.

## Fonctionnalités

- **Sauvegarde automatique** : les dossiers choisis s'importent tout seuls, avec planification et motifs d'exclusion, plus des règles Wi-Fi et de charge sur Android, et chaque dossier peut conserver chaque version d'un fichier modifié ou la remplacer
- **Aucune limite de taille** : une vidéo de 20 Go est un seul fichier dans l'application, quelle que soit la limite de Telegram par message
- **Chiffrement** : AES-256-GCM facultatif pour le contenu des fichiers, les noms, les légendes et l'arborescence des dossiers, activé par Drive, les nouveaux Drives ayant leur propre clé et phrase secrète
- **Gestion des fichiers** : dossiers, favoris, éléments masqués et archivés, corbeille et actions groupées
- **Streaming** : vidéo et audio lus directement depuis Telegram avec navigation dans la lecture, fichiers chiffrés compris
- **Aperçus** : images, texte et contenu des ZIP s'ouvrent directement, ainsi que les PDF sur Android
- **Plusieurs Drives** : des canaux distincts pour le perso, le travail ou les photos sur un même compte, chacun sauvegardant ses propres dossiers
- **Drives partagés** : donnez à d'autres personnes l'accès à un Drive par nom d'utilisateur, ID ou lien d'invitation, en lecture seule ou en modification
- **Partage** : les fichiers arrivent depuis le menu de partage d'Android, et des octets identiques ne sont jamais importés deux fois
- **Transferts** : file parallèle avec pause et reprise, qui survit aux redémarrages
- **Récupération** : réinstallez, connectez-vous, saisissez votre phrase secrète, et tout le Drive revient
- **Sécurité de l'appareil** : verrouillage biométrique, blocage des captures d'écran et cache local chiffré

## Captures d'écran

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Accueil"> <img src="../.github/screenshots/2.png" width="24%" alt="Fichiers"> <img src="../.github/screenshots/3.png" width="24%" alt="Galerie"> <img src="../.github/screenshots/4.png" width="24%" alt="Paramètres">
</div>

## Installation

### Windows

Téléchargez `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` depuis la [page des releases](../../../releases)
et lancez-le. Il s'installe pour l'utilisateur sans demande d'administrateur, ajoute
des raccourcis au menu Démarrer et au bureau, et se désinstalle depuis les
Paramètres de Windows. Votre session et vos paramètres sont dans
`%APPDATA%\TeleDrive` et survivent aux réinstallations.

### Linux (x86_64)

Téléchargez depuis la [page des releases](../../../releases). Tout est inclus, il
n'y a donc rien d'autre à installer.

**AppImage** (la plupart des distributions de 2022 ou plus récentes)

1. Téléchargez `TeleDrive-<version>-x86_64.AppImage`.
2. Rendez-le exécutable : clic droit → **Propriétés** → **Autoriser l'exécution
   du fichier comme un programme**, ou `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Double-cliquez dessus.

**.deb** (Ubuntu 24.04, Debian 13 ou plus récent)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Ouvrez ensuite TeleDrive depuis le menu des applications.

Votre session et vos paramètres sont dans `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Téléchargez `TeleDrive-<version>.dmg` depuis la [page des releases](../../../releases),
ouvrez-le et faites glisser TeleDrive dans Applications. La version est réservée
à Apple Silicon, car la bibliothèque native Telegram utilisée par TeleDrive n'existe
pas pour les Mac Intel.

L'application n'est pas signée avec un Apple Developer ID, Gatekeeper la bloque
donc au premier lancement. Retirez une fois l'attribut de quarantaine et elle
s'ouvrira normalement ensuite :

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Votre session et vos paramètres sont dans `~/Library/Application Support/TeleDrive`.

L'aperçu des médias fonctionne d'emblée. Comme la version Windows, l'application
embarque sa propre copie de libVLC, il n'y a donc rien d'autre à installer. Si
son chargement échoue, un VLC présent dans `/Applications` est utilisé à la place ;
à défaut, l'application s'ouvre, parcourt, importe et télécharge quand même, et
l'aperçu se rabat sur l'ouverture du fichier dans votre application par défaut.

### Android

Récupérez un APK sur la [page des releases](../../../releases). Les versions sont
séparées par architecture de processeur, choisissez donc celle qui correspond à
votre appareil :

| APK | À utiliser quand |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Presque tous les téléphones de ces dernières années |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Anciens appareils 32 bits |
| `TeleDrive-<version>-x86_64-release.apk` | Émulateurs 64 bits et Chromebooks x86 |
| `TeleDrive-<version>-x86-release.apk` | x86 32 bits, rare hors des anciens émulateurs |
| `TeleDrive-<version>-universal-release.apk` | Vous n'êtes pas sûr, ou vous installez sur un appareil inhabituel |

La version universelle contient toutes les architectures à la fois, préférez donc
une version spécifique sauf si vous avez besoin de cette solution de secours.
L'essentiel de sa taille vient de TDLib, la bibliothèque officielle de Telegram
sur laquelle repose l'application.

## Prérequis

- Android 8.0 (API 26) ou plus récent, Windows 10+ 64 bits, Linux x86_64, ou macOS
  sur Apple Silicon
- Un compte Telegram
- Vos propres identifiants API Telegram, gratuits sur
  [my.telegram.org](https://my.telegram.org) dans *API development tools*

Pour obtenir les identifiants : connectez-vous sur [my.telegram.org](https://my.telegram.org),
ouvrez *API development tools* et renseignez un nom d'application et un nom court.
N'importe quelle valeur raisonnable convient, et la plateforme et la description
n'ont pas d'importance. La page affiche ensuite un **api_id** et un **api_hash**,
que TeleDrive demande au premier lancement.

Vous saisissez l'API ID et le hash dans l'application, et ils sont stockés chiffrés
sur l'appareil. Ils ne sont jamais intégrés à l'application, écrits dans les
journaux ni envoyés ailleurs qu'à Telegram. Comme ils vous appartiennent au lieu
d'être partagés, votre utilisation n'est jamais mutualisée avec celle d'autres
personnes, et une limite de débit imposée à quelqu'un d'autre ne peut pas vous
affecter.

## Premiers pas

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Ensuite, dans l'application :

1. Saisissez votre API ID et votre hash.
2. Connectez-vous, soit avec votre numéro de téléphone et le code de connexion,
   soit en choisissant **Se connecter par QR code**. Si Telegram est installé sur
   le même appareil, l'étape QR propose à la place un bouton **Confirmer dans
   Telegram**, sans rien à scanner.
3. Choisissez les dossiers à sauvegarder.
4. Si vous le souhaitez, activez **Chiffrer les importations** et définissez une phrase
   secrète de récupération.

Les bibliothèques natives TDLib sont fournies précompilées sur toutes les
plateformes : l'AAR [`tdlibx/td`](https://github.com/tdlibx/td) via JitPack sur
Android et [tdlight](https://github.com/tdlight-team/tdlight-java) sur ordinateur
(Windows, Linux et macOS Apple Silicon), aucune chaîne d'outils native n'est donc
nécessaire. La compilation choisit la version native correspondant à la machine
hôte, un paquet n'embarque donc jamais de jeu inutilisé.

### Empaqueter l'application de bureau

L'empaquetage est fait par jpackage, que le runtime d'Android Studio ne fournit
pas. Faites pointer la compilation vers un JDK complet avec une propriété
`desktopJavaHome` dans votre `~/.gradle/gradle.properties` global, puis :

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` produit `desktop/build/deb/teledrive_<version>_amd64.deb`. Il
intègre un runtime JVM via jlink et déclare ses dépendances Debian, les
utilisateurs n'ont donc besoin que de `sudo apt install ./teledrive_<version>_amd64.deb`.
libVLC n'est pas inclus sous Linux, il est installé comme dépendance du paquet.

`packageAppImage` produit
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` à partir du même
dossier d'application et y intègre le libVLC installé sur la machine de
compilation, avec les bibliothèques dont ses plugins ont besoin. Il exécute
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh),
qui nécessite `patchelf`, `desktop-file-utils`, les paquets `libvlc5`, `libvlccore9`,
`vlc-plugin-base` et `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) et
[appimagetool](https://github.com/AppImage/appimagetool). Placez ces deux derniers
dans le `PATH`, ou passez `-Plinuxdeploy=/path/to/linuxdeploy` et
`-Pappimagetool=/path/to/appimagetool`. Compilez sur la plus ancienne distribution
que vous voulez prendre en charge, car les bibliothèques intégrées fixent la glibc
minimale ; les versions publiées utilisent Ubuntu 22.04.

## Importer des fichiers existants

Vous avez déjà des fichiers dans un canal, un groupe ou vos Messages enregistrés ?
Transférez-les dans le Drive créé par TeleDrive et ils apparaîtront dans
l'application après la prochaine synchronisation. Le transfert se fait sur les
serveurs de Telegram, rien n'est donc téléchargé ni importé à nouveau, et les
fichiers de toute taille arrivent en quelques secondes.

Sélectionnez les messages dans l'application Telegram, transférez-les vers votre
canal TeleDrive, puis tirez pour actualiser dans TeleDrive.

À quoi s'attendre pour les fichiers transférés :

- Seuls les messages envoyés **en tant que fichiers** sont pris en compte. Une
  photo ou une vidéo envoyée normalement a été compressée par Telegram en message
  média, et ces messages sont ignorés. Transférez plutôt la version fichier
  d'origine.
- **Les légendes sont remplacées.** TeleDrive stocke le nom, le dossier et les
  indicateurs de chaque fichier dans la légende, donc le premier renommage,
  déplacement ou passage à la corbeille écrase le texte du message.
- **Aucune somme de contrôle n'est enregistrée**, car le fichier n'est jamais lu
  localement. La détection des doublons ne peut pas reconnaître les fichiers
  transférés, donc importer plus tard le même fichier crée une seconde copie.
- Les fichiers arrivent à la racine du Drive et restent non chiffrés, car ils
  étaient déjà stockés ainsi. Déplacez-les ensuite dans des dossiers depuis
  l'application.

## Architecture

Kotlin Multiplatform avec Clean Architecture et MVVM. La règle de dépendance est
`presentation -> domain <- data`, avec `core` partagé par les deux côtés. Aucun
type TDLib ne sort de `core/telegram`. Presque tout se trouve dans le code commun ;
chaque plateforme n'apporte que ce que l'autre ne peut pas partager, comme les
workers, le Keystore, DPAPI ou le stockage de clés par fichier du bureau, et les
coques de l'application.

```text
shared/               # KMP: storage engine, crypto, sync, transfers
├── commonMain/           # core, data, domain
├── jvmCommonMain/        # JVM pieces both apps use
├── androidMain/          # Android logging, MIME types, delete consent, APK icons
└── desktopMain/          # tdlight client and desktop counterparts
ui/                   # KMP: every screen, theme and string resource
├── commonMain/           # compose resources
├── jvmCommonMain/        # screens, view models, components
├── androidMain/          # Android scrollbars, glass, theme colors, insets
└── desktopMain/          # desktop scrollbars, glass, theme colors, file drop
android/              # Android shell: Keystore, MediaStore, workers, media3 player
desktop/              # Desktop shell: window, tray, ciphers, schedulers, packaging
```

Stack : Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib et tdlight.

## Modèle de sécurité

| Couche | Ce qui est protégé |
| --- | --- |
| Sur l'appareil | Base de données TDLib, identifiants Telegram et identifiants de proxy enregistrés, scellés avec une clé aléatoire protégée par la plateforme (Android Keystore, Windows DPAPI, ou une clé dans un fichier local sous Linux et macOS). Miniatures chiffrées en AES-GCM par défaut. L'index Room (noms de fichiers, arborescence, chemins locaux et hashs) est une base SQLite en clair, protégée par le bac à sable de l'application Android ou par les permissions de votre compte sur ordinateur ; quelqu'un qui copie les données de l'application peut donc lire ces métadonnées. |
| Dans Telegram | Avec le chiffrement activé, le canal ne contient que des octets scellés, des noms de fichiers aléatoires, des légendes chiffrées et une arborescence chiffrée. |
| Garde des clés | Les clés de contenu sont aléatoires, protégées par la clé maîtresse de la plateforme, et ne quittent jamais l'appareil en clair. |
| Récupération | La clé de contenu est sauvegardée dans votre canal, scellée avec votre phrase secrète (PBKDF2, 600k itérations). La restaurer sur un nouvel appareil déverrouille tout. |

Quelqu'un qui lit le canal sans votre clé n'apprend que le nombre de fichiers,
leurs tailles et leurs horodatages. La phrase secrète ne peut pas être
réinitialisée, c'est le principe ; définissez donc un indice en la créant, sans
y mettre la phrase secrète.

## Bon à savoir

- Renommez un Drive dans TeleDrive, pas dans Telegram. L'application retrouve
  vos Drives grâce à un nom de canal qui commence par `TeleDrive` et au tag
  `#teledrive-storage` dans la description ; gardez les deux.
- Les personnes avec qui vous partagez un Drive voient tout son contenu, y
  compris les fichiers masqués, archivés et dans la corbeille. Elles ont besoin
  de votre phrase secrète pour ouvrir les fichiers chiffrés.
- Un fichier qui dépasse la limite de Telegram par fichier est stocké en plusieurs
  messages ; l'ouvrir dans l'application Telegram affiche donc les parties et non
  le fichier entier. Seul TeleDrive le reconstitue.
- Le streaming authentifie les trames qu'il lit, pas le fichier entier. Le
  téléchargement vérifie tout ; utilisez-le quand l'intégrité compte plus qu'un
  démarrage rapide.
- Telegram ne peut pas renommer un fichier dans un message déjà envoyé ; un
  renommage met donc à jour le manifeste de la légende, que lit une reconstruction.
- TDLib ne peut pas reprendre une importation unique ; mettre en pause une importation qui tient
  dans un seul message le redémarre. Une importation découpée reprend à la dernière partie
  terminée, et les téléchargements reprennent toujours.

## Tests

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Contribuer

Les issues et pull requests sont les bienvenues. Respectez la règle de dépendance,
suivez le style du code environnant et ajoutez des tests pour les changements dans
les paquets domain ou crypto de `shared/`.

## Licence

[Apache License 2.0](../LICENSE).

TDLib est sous BSL-1.0. Le wrapper Android précompilé (`tdlibx/td`) est sous Apache-2.0.

---

<div align="center">
<sub>TeleDrive est un projet indépendant, ni affilié à Telegram ni approuvé par Telegram.</sub>
</div>
