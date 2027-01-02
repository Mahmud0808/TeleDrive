<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · Italiano · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

Esegui il backup e sfoglia i tuoi file usando un canale Telegram privato come archivio.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#requisiti)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#requisiti)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#requisiti)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#requisiti)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Indice

- [Informazioni](#informazioni) · [Funzionalità](#funzionalità) · [Screenshot](#screenshot)
- **Installazione**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Requisiti](#requisiti) · [Per iniziare](#per-iniziare) · [Creare il pacchetto dell'app desktop](#creare-il-pacchetto-dellapp-desktop)
- [Importare file esistenti](#importare-file-esistenti) · [Da sapere](#da-sapere)
- [Architettura](#architettura) · [Modello di sicurezza](#modello-di-sicurezza) · [Test](#test)
- [Contribuire](#contribuire) · [Licenza](#licenza)

---

## Informazioni

TeleDrive salva i tuoi file in un canale Telegram privato sul tuo account.
Non esiste un server TeleDrive e non devi creare alcun account con noi. L'app
mantiene un indice locale, così sfogliare e cercare restano veloci e funzionano
anche offline.

Un'unica base di codice Compose Multiplatform produce l'app Android e le app
desktop per Windows, Linux x86_64 e macOS. Condividono il motore di archiviazione,
la crittografia, i trasferimenti e l'intero livello UI, e tutte sfogliano lo
stesso drive.

## Funzionalità

- **Backup automatico**: le cartelle scelte vengono caricate da sole, con pianificazioni e pattern di esclusione, più regole per Wi-Fi e ricarica su Android, e ogni cartella può mantenere tutte le versioni di un file modificato o sostituirlo
- **Nessun limite alla dimensione dei file**: un video da 20 GB è un solo file nell'app, qualunque sia il limite di Telegram per un messaggio
- **Crittografia**: AES-256-GCM opzionale per il contenuto dei file, i nomi, le didascalie e l'albero delle cartelle
- **Gestione dei file**: cartelle, preferiti, elementi nascosti e archiviati, cestino e azioni di gruppo
- **Streaming**: video e audio si riproducono direttamente da Telegram con ricerca nel brano, inclusi i file crittografati
- **Anteprime**: immagini, testo e contenuto degli ZIP si aprono direttamente nell'app, e su Android anche i PDF
- **Più drive**: canali separati per personale, lavoro o foto su un solo account
- **Drive condivisi**: dai ad altre persone l'accesso a un drive con nome utente, ID o link di invito, in sola visualizzazione o anche in modifica
- **Condivisione**: i file arrivano dal menu di condivisione di Android, e byte identici non vengono mai caricati due volte
- **Trasferimenti**: coda parallela con pausa e ripresa che sopravvive ai riavvii
- **Ripristino**: reinstalli, accedi, inserisci la tua passphrase e l'intero drive è di nuovo lì
- **Sicurezza del dispositivo**: blocco dell'app con biometria, blocco degli screenshot e una cache locale crittografata

## Screenshot

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Home"> <img src="../.github/screenshots/2.png" width="24%" alt="File"> <img src="../.github/screenshots/3.png" width="24%" alt="Galleria"> <img src="../.github/screenshots/4.png" width="24%" alt="Impostazioni">
</div>

## Installazione

### Windows

Scarica `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` dalla [pagina delle release](../../../releases) ed
eseguilo. Si installa per utente senza richiedere i permessi di amministratore,
aggiunge collegamenti al menu Start e sul desktop e si disinstalla da
Impostazioni di Windows. La tua sessione e le impostazioni si trovano in
`%APPDATA%\TeleDrive` e sopravvivono alle reinstallazioni.

### Linux (x86_64)

Scarica dalla [pagina delle release](../../../releases). C'è tutto incluso, quindi
non devi installare nient'altro.

**AppImage** (la maggior parte delle distro dal 2022 in poi)

1. Scarica `TeleDrive-<version>-x86_64.AppImage`.
2. Rendilo eseguibile: clic destro → **Proprietà** → **Consenti l'esecuzione del
   file come programma**, oppure `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Fai doppio clic.

**.deb** (Ubuntu 24.04, Debian 13 o successivi)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Poi apri TeleDrive dal menu delle applicazioni.

La tua sessione e le impostazioni si trovano in `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Scarica `TeleDrive-<version>.dmg` dalla [pagina delle release](../../../releases),
aprilo e trascina TeleDrive in Applicazioni. La build è solo per Apple Silicon,
perché la libreria nativa di Telegram usata da TeleDrive non ha una build per i
Mac Intel.

L'app non è firmata con un Apple Developer ID, quindi Gatekeeper la blocca al
primo avvio. Rimuovi una volta il flag di quarantena e da quel momento si apre
normalmente:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

La tua sessione e le impostazioni si trovano in `~/Library/Application Support/TeleDrive`.

L'anteprima dei contenuti multimediali funziona subito. Come la build per
Windows, l'app include la propria copia di libVLC, quindi non devi installare
nient'altro. Se non dovesse caricarsi, viene usato un VLC presente in
`/Applications`; in mancanza anche di quello, l'app si apre, sfoglia, carica e
scarica comunque, e l'anteprima ripiega sull'apertura del file con
l'applicazione predefinita.

### Android

Scarica un APK dalla [pagina delle release](../../../releases). Le build sono
divise per architettura della CPU, quindi scegli quella adatta al tuo dispositivo:

| APK | Usalo quando |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Quasi tutti i telefoni degli ultimi anni |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Dispositivi a 32 bit più vecchi |
| `TeleDrive-<version>-x86_64-release.apk` | Emulatori a 64 bit e Chromebook x86 |
| `TeleDrive-<version>-x86-release.apk` | x86 a 32 bit, raro al di fuori dei vecchi emulatori |
| `TeleDrive-<version>-universal-release.apk` | Non sei sicuro, o fai sideload in un contesto insolito |

Quello universale contiene tutte le architetture insieme, quindi preferisci una
build specifica a meno che ti serva la soluzione di ripiego. Gran parte di quelle
dimensioni è TDLib, la libreria ufficiale di Telegram su cui si basa l'app.

## Requisiti

- Android 8.0 (API 26) o successivo, Windows 10+ a 64 bit, Linux x86_64 oppure
  macOS su Apple Silicon
- Un account Telegram
- Le tue credenziali API di Telegram, gratuite su
  [my.telegram.org](https://my.telegram.org) in *API development tools*

Per ottenere le credenziali: accedi a [my.telegram.org](https://my.telegram.org),
apri *API development tools* e inserisci il nome di un'app e un nome breve.
Qualsiasi nome sensato va bene, e la piattaforma e la descrizione non contano. La
pagina mostra poi un **api_id** e un **api_hash**, che sono ciò che TeleDrive
chiede al primo avvio.

Inserisci l'API ID e l'hash al momento dell'uso e vengono archiviati crittografati
sul dispositivo. Non vengono mai inclusi nell'app, scritti nei log o inviati
altrove se non a Telegram. Poiché sono tuoi e non condivisi, il tuo utilizzo non
viene mai unito a quello di nessun altro, e un limite di frequenza applicato a
qualcun altro non può riguardarti.

## Per iniziare

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Poi nell'app:

1. Inserisci il tuo API ID e l'hash.
2. Accedi, con numero di telefono e codice di accesso, oppure scegliendo
   **Accedi tramite codice QR**. Se Telegram è installato sullo stesso
   dispositivo, il passaggio del QR offre invece un pulsante **Conferma tramite
   Telegram**, così non serve scansionare nulla.
3. Scegli le cartelle di cui eseguire il backup.
4. Facoltativamente, attiva **Crittografa caricamenti** e imposta una passphrase
   di ripristino.

Le librerie native di TDLib sono precompilate su ogni piattaforma: l'AAR
[`tdlibx/td`](https://github.com/tdlibx/td) tramite JitPack su Android e
[tdlight](https://github.com/tdlight-team/tdlight-java) su desktop (Windows,
Linux e macOS Apple Silicon), quindi non serve alcuna toolchain nativa. La build
sceglie la versione nativa adatta all'host, così un pacchetto non contiene mai
un insieme inutilizzato.

### Creare il pacchetto dell'app desktop

Il pacchetto lo crea jpackage, e il runtime di Android Studio non lo include.
Indica alla build un JDK completo con una proprietà `desktopJavaHome` nel tuo
`~/.gradle/gradle.properties` globale, poi:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` produce `desktop/build/deb/teledrive_<version>_amd64.deb`.
Incorpora un runtime JVM tramite jlink e dichiara le sue dipendenze Debian,
quindi agli utenti finali basta `sudo apt install ./teledrive_<version>_amd64.deb`.
libVLC non è incluso su Linux, viene invece installato come dipendenza del
pacchetto.

`packageAppImage` produce
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` dalla stessa
cartella dell'app e include il libVLC installato sulla macchina di build insieme
alle librerie necessarie ai suoi plugin. Esegue
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh),
che richiede `patchelf`, `desktop-file-utils`, i pacchetti `libvlc5`,
`libvlccore9`, `vlc-plugin-base` e `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) e
[appimagetool](https://github.com/AppImage/appimagetool). Metti gli ultimi due
nel `PATH`, oppure passa `-Plinuxdeploy=/path/to/linuxdeploy` e
`-Pappimagetool=/path/to/appimagetool`. Esegui la build sulla distro più vecchia
che vuoi supportare, perché le librerie incluse stabiliscono la glibc minima; le
build di release usano Ubuntu 22.04.

## Importare file esistenti

Hai già dei file in un canale, in un gruppo o nei Messaggi salvati? Inoltrali nel
drive creato da TeleDrive e compariranno nell'app dopo la sincronizzazione
successiva. L'inoltro avviene sui server di Telegram, quindi non viene scaricato
né caricato di nuovo nulla, e i file di qualsiasi dimensione arrivano in pochi
secondi.

Seleziona i messaggi nell'app Telegram, inoltrali al tuo canale TeleDrive, poi
scorri verso il basso per aggiornare in TeleDrive.

Cosa aspettarsi dai file inoltrati:

- Vengono presi solo i messaggi inviati **come documenti**. Una foto o un video
  inviati nel modo normale sono stati compressi da Telegram in un messaggio
  multimediale, e questi vengono saltati. Inoltra invece la versione originale
  del file.
- **Le didascalie vengono sostituite.** TeleDrive salva nome, cartella e
  contrassegni di ogni file nella didascalia, quindi la prima rinomina, il primo
  spostamento o la prima eliminazione nel cestino sovrascrive qualunque testo
  contenesse il messaggio.
- **Non viene registrato alcun checksum**, perché il file non viene mai letto in
  locale. Il rilevamento dei duplicati non riesce a riconoscere i file inoltrati,
  quindi caricare lo stesso file in seguito crea una seconda copia.
- I file finiscono nella radice del drive e restano non crittografati, perché
  erano già archiviati così. Spostali poi in cartelle dall'app.

## Architettura

Kotlin Multiplatform con Clean Architecture e MVVM. La regola delle dipendenze è
`presentation -> domain <- data`, con `core` condiviso da entrambi i lati.
Nessun tipo di TDLib esce da `core/telegram`. Quasi tutto vive nel codice comune;
ogni piattaforma contribuisce solo ciò che l'altra non può condividere, come i
worker, il Keystore, DPAPI o l'archivio delle chiavi dei file su desktop, e le
shell delle app.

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

Stack: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib e tdlight.

## Modello di sicurezza

| Livello | Cosa è protetto |
| --- | --- |
| Sul dispositivo | Database TDLib, credenziali Telegram e credenziali proxy salvate sigillati con una chiave casuale, incapsulata dalla piattaforma (Android Keystore, Windows DPAPI o una chiave su file locale su Linux e macOS). Miniature crittografate con AES-GCM per impostazione predefinita. L'indice Room (nomi dei file, struttura delle cartelle, percorsi locali e hash) è un database SQLite in chiaro, protetto dalla sandbox delle app Android o dai permessi del tuo account desktop, quindi chi copia i dati dell'app può leggere quei metadati. |
| In Telegram | Con la crittografia attiva, il canale contiene solo byte sigillati, nomi di file casuali, didascalie crittografate e un albero delle cartelle crittografato. |
| Custodia delle chiavi | Le chiavi dei contenuti sono casuali, incapsulate dalla chiave master della piattaforma e non lasciano mai il dispositivo in chiaro. |
| Ripristino | La chiave dei contenuti ha un backup nel tuo canale, sigillata con la tua passphrase (PBKDF2, 600k iterazioni). Ripristinarla su un nuovo dispositivo sblocca tutto. |

Chi legge il canale senza la tua chiave scopre solo il numero di file, le
dimensioni e i timestamp. La passphrase non ha alcun modo di essere reimpostata,
ed è proprio questo lo scopo, quindi imposta un suggerimento quando la crei e
non scrivere la passphrase nel suggerimento.

## Da sapere

- Rinomina un drive in TeleDrive, non in Telegram. L'app trova i tuoi drive
  grazie a un nome del canale che inizia con `TeleDrive` e al tag
  `#teledrive-storage` nella descrizione, quindi mantieni entrambi.
- Le persone con cui condividi un drive vedono tutto il contenuto, compresi i
  file nascosti, archiviati e nel cestino. Per aprire quelli crittografati serve
  la tua passphrase.
- Un file che supera il limite di Telegram per singolo file viene archiviato come
  più messaggi, quindi aprirlo nell'app Telegram mostra le parti anziché il file
  intero. Solo TeleDrive lo ricompone.
- Lo streaming autentica i frame che riproduce, non l'intero file. Il download
  verifica tutto, quindi usalo quando l'integrità conta più di una partenza
  rapida.
- Telegram non può rinominare un documento all'interno di un messaggio già
  inviato, quindi una rinomina aggiorna il manifest nella didascalia, che è ciò
  che legge una ricostruzione.
- TDLib non può riprendere un singolo caricamento, quindi mettere in pausa uno
  che sta in un solo messaggio lo fa ripartire da capo. Un caricamento diviso
  riprende dall'ultima parte completata, e i download riprendono sempre.

## Test

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Contribuire

Issue e pull request sono benvenuti. Mantieni intatta la regola delle
dipendenze, adegua lo stile al codice circostante e aggiungi test per le
modifiche ai package domain o crypto di `shared/`.

## Licenza

[Apache License 2.0](../LICENSE).

TDLib è BSL-1.0. Il wrapper Android precompilato (`tdlibx/td`) è Apache-2.0.

---

<div align="center">
<sub>TeleDrive è un progetto indipendente, non affiliato a Telegram né approvato da Telegram.</sub>
</div>
