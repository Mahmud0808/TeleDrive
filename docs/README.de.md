<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · Deutsch · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

Sichern und durchsuchen Sie Ihre Dateien mit einem privaten Telegram-Kanal als Speicher.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#voraussetzungen)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#voraussetzungen)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#voraussetzungen)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#voraussetzungen)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Inhalt

- [Über TeleDrive](#über-teledrive) · [Funktionen](#funktionen) · [Screenshots](#screenshots)
- **Installation**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Voraussetzungen](#voraussetzungen) · [Erste Schritte](#erste-schritte) · [Desktop-App paketieren](#desktop-app-paketieren)
- [Vorhandene Dateien übernehmen](#vorhandene-dateien-übernehmen) · [Gut zu wissen](#gut-zu-wissen)
- [Architektur](#architektur) · [Sicherheitsmodell](#sicherheitsmodell) · [Tests](#tests)
- [Mitwirken](#mitwirken) · [Lizenz](#lizenz)

---

## Über TeleDrive

TeleDrive speichert Ihre Dateien in einem privaten Telegram-Kanal in Ihrem eigenen
Konto. Es gibt keinen TeleDrive-Server und kein Konto, das Sie bei uns anlegen
müssen. Die App führt einen lokalen Index, damit Durchsuchen und Suche schnell
bleiben und auch offline funktionieren.

Eine einzige Compose-Multiplatform-Codebasis liefert die Android-App und die
Desktop-Apps für Windows, Linux x86_64 und macOS. Sie teilen sich Speicher-Engine,
Verschlüsselung, Übertragungen und die gesamte UI-Schicht und zeigen alle dasselbe
Laufwerk.

## Funktionen

- **Automatische Sicherung**: ausgewählte Ordner werden selbstständig hochgeladen, mit Zeitplänen und Ausschlussmustern, auf Android zusätzlich mit WLAN- und Laderegeln. Jeder Ordner kann jede Version einer geänderten Datei behalten oder sie ersetzen
- **Keine Dateigrößenbegrenzung**: ein 20-GB-Video ist in der App eine einzige Datei, egal wie groß eine Telegram-Nachricht sein darf
- **Verschlüsselung**: optional AES-256-GCM für Dateiinhalte, Namen, Beschriftungen und den Ordnerbaum, pro Laufwerk einschaltbar; neue Laufwerke erhalten eigenen Schlüssel und eigene Passphrase
- **Dateiverwaltung**: Ordner, Favoriten, ausgeblendete und archivierte Elemente, Papierkorb und Mehrfachaktionen
- **Streaming**: Video und Audio laufen direkt aus Telegram, mit Spulen, auch verschlüsselte Dateien
- **Vorschauen**: Bilder, Texte und ZIP-Inhalte öffnen sich direkt in der App, auf Android auch PDFs
- **Mehrere Laufwerke**: getrennte Kanäle für Privates, Arbeit oder Fotos in einem Konto, jeder sichert seine eigenen Ordner
- **Geteilte Laufwerke**: anderen per Benutzername, Nutzer-ID oder Einladungslink Zugriff auf ein Laufwerk geben, nur zum Ansehen oder auch zum Bearbeiten
- **Teilen**: Dateien kommen über das Android-Teilen-Menü, und identische Inhalte werden nie zweimal hochgeladen
- **Übertragungen**: parallele Warteschlange mit Pausieren und Fortsetzen, die Neustarts übersteht
- **Wiederherstellung**: neu installieren, anmelden, Passphrase eingeben, und das ganze Laufwerk ist wieder da
- **Gerätesicherheit**: biometrische App-Sperre, Screenshot-Sperre und ein verschlüsselter lokaler Cache

## Screenshots

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Start"> <img src="../.github/screenshots/2.png" width="24%" alt="Dateien"> <img src="../.github/screenshots/3.png" width="24%" alt="Galerie"> <img src="../.github/screenshots/4.png" width="24%" alt="Einstellungen">
</div>

## Installation

### Windows

Laden Sie `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` von der [Release-Seite](../../../releases)
herunter und führen Sie die Datei aus. Die Installation erfolgt pro Benutzer ohne
Administratorabfrage, legt Verknüpfungen im Startmenü und auf dem Desktop an und
lässt sich über die Windows-Einstellungen deinstallieren. Sitzung und
Einstellungen liegen in `%APPDATA%\TeleDrive` und bleiben bei einer
Neuinstallation erhalten.

### Linux (x86_64)

Laden Sie die App von der [Release-Seite](../../../releases) herunter. Alles ist
enthalten, Sie müssen nichts weiter installieren.

**AppImage** (die meisten Distributionen ab 2022)

1. Laden Sie `TeleDrive-<version>-x86_64.AppImage` herunter.
2. Machen Sie die Datei ausführbar: Rechtsklick → **Properties** → **Allow executing file as
   program** oder `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Doppelklicken Sie darauf.

**.deb** (Ubuntu 24.04, Debian 13 oder neuer)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Öffnen Sie TeleDrive dann über das Anwendungsmenü.

Sitzung und Einstellungen liegen in `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Laden Sie `TeleDrive-<version>.dmg` von der [Release-Seite](../../../releases)
herunter, öffnen Sie die Datei und ziehen Sie TeleDrive in den Ordner Programme.
Der Build läuft nur auf Apple Silicon, weil es die native Telegram-Bibliothek,
die TeleDrive nutzt, nicht für Intel-Macs gibt.

Die App ist nicht mit einer Apple Developer ID signiert, daher blockiert
Gatekeeper sie beim ersten Start. Entfernen Sie einmal das Quarantäne-Flag, danach
öffnet sie sich normal:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Sitzung und Einstellungen liegen in `~/Library/Application Support/TeleDrive`.

Die Medienvorschau funktioniert sofort. Wie beim Windows-Build bringt die App eine
eigene Kopie von libVLC mit, Sie müssen also nichts weiter installieren. Falls sie
nicht lädt, wird ein VLC in `/Applications` verwendet. Fehlt auch das, öffnet sich
die App trotzdem, zeigt Dateien an, lädt hoch und herunter, und die Vorschau
öffnet die Datei stattdessen in Ihrer Standard-App.

### Android

Laden Sie eine APK von der [Release-Seite](../../../releases) herunter. Die Builds
sind nach CPU-Architektur getrennt, wählen Sie also den passenden für Ihr Gerät:

| APK | Verwenden, wenn |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Fast jedes Smartphone der letzten Jahre |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Ältere 32-Bit-Geräte |
| `TeleDrive-<version>-x86_64-release.apk` | 64-Bit-Emulatoren und x86-Chromebooks |
| `TeleDrive-<version>-x86-release.apk` | 32-Bit-x86, selten außer bei älteren Emulatoren |
| `TeleDrive-<version>-universal-release.apk` | Sie sind unsicher oder installieren an einem ungewöhnlichen Ort |

Die universelle APK enthält alle Architekturen auf einmal. Nehmen Sie daher lieber
einen spezifischen Build, sofern Sie die Ausweichlösung nicht brauchen. Den
größten Teil der Größe macht TDLib aus, die offizielle Telegram-Bibliothek, auf
der die App aufbaut.

## Voraussetzungen

- Android 8.0 (API 26) oder neuer, 64-Bit-Windows 10+, Linux x86_64 oder macOS auf
  Apple Silicon
- Ein Telegram-Konto
- Eigene Telegram-API-Zugangsdaten, kostenlos unter
  [my.telegram.org](https://my.telegram.org) bei *API development tools*

So erhalten Sie die Zugangsdaten: Melden Sie sich bei
[my.telegram.org](https://my.telegram.org) an, öffnen Sie *API development tools*
und geben Sie einen App-Namen und einen Kurznamen ein. Alles Sinnvolle
funktioniert, Plattform und Beschreibung spielen keine Rolle. Die Seite zeigt dann
eine **api_id** und einen **api_hash** an. Genau danach fragt TeleDrive beim
ersten Start.

Sie geben API-ID und Hash zur Laufzeit ein, und sie werden verschlüsselt auf dem
Gerät gespeichert. Sie werden nie in die App eingebaut, nie protokolliert und nur
an Telegram gesendet. Weil es Ihre eigenen und keine geteilten Daten sind, wird
Ihre Nutzung nie mit der anderer gebündelt, und ein Ratenlimit bei jemand anderem
betrifft Sie nicht.

## Erste Schritte

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Dann in der App:

1. Geben Sie API-ID und Hash ein.
2. Melden Sie sich mit Telefonnummer und Anmeldecode an oder wählen Sie **Per
   QR-Code anmelden**. Ist Telegram auf demselben Gerät installiert, bietet der
   QR-Schritt stattdessen die Schaltfläche **In Telegram bestätigen** an, sodass
   nichts gescannt werden muss.
3. Wählen Sie die Ordner aus, die gesichert werden sollen.
4. Schalten Sie optional **Uploads verschlüsseln** ein und legen Sie eine
   Wiederherstellungs-Passphrase fest.

Die nativen TDLib-Bibliotheken kommen auf jeder Plattform vorkompiliert: das
[`tdlibx/td`](https://github.com/tdlibx/td)-AAR über JitPack auf Android und
[tdlight](https://github.com/tdlight-team/tdlight-java) auf dem Desktop (Windows,
Linux und macOS auf Apple Silicon), daher ist keine native Toolchain nötig. Der
Build wählt die native Bibliothek passend zum Host, sodass ein Paket nie einen
ungenutzten Satz mitbringt.

### Desktop-App paketieren

Das Paketieren übernimmt jpackage, und die Laufzeitumgebung von Android Studio
enthält es nicht. Verweisen Sie den Build mit einer Eigenschaft `desktopJavaHome`
in Ihrer globalen `~/.gradle/gradle.properties` auf ein vollständiges JDK, dann:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` erzeugt `desktop/build/deb/teledrive_<version>_amd64.deb`. Es
bettet per jlink eine JVM-Laufzeit ein und deklariert seine Debian-Abhängigkeiten,
sodass Endnutzer nur `sudo apt install ./teledrive_<version>_amd64.deb` brauchen.
libVLC ist unter Linux nicht enthalten, sondern wird als Paketabhängigkeit
nachinstalliert.

`packageAppImage` erzeugt
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` aus demselben
App-Ordner und bündelt das auf dem Build-Rechner installierte libVLC samt den
Bibliotheken, die seine Plugins brauchen. Es führt
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh)
aus, das `patchelf`, `desktop-file-utils`, die Pakete `libvlc5`, `libvlccore9`,
`vlc-plugin-base` und `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) und
[appimagetool](https://github.com/AppImage/appimagetool) benötigt. Legen Sie die
letzten beiden in den `PATH` oder übergeben Sie `-Plinuxdeploy=/path/to/linuxdeploy`
und `-Pappimagetool=/path/to/appimagetool`. Bauen Sie auf der ältesten Distribution,
die Sie unterstützen möchten, denn die gebündelten Bibliotheken bestimmen die
minimale glibc-Version; Release-Builds verwenden Ubuntu 22.04.

## Vorhandene Dateien übernehmen

Sie haben schon Dateien in einem Kanal, einer Gruppe oder in Gespeicherte
Nachrichten? Leiten Sie sie an das Laufwerk weiter, das TeleDrive erstellt hat,
und sie erscheinen nach der nächsten Synchronisierung in der App. Das Weiterleiten
passiert auf den Servern von Telegram, daher wird nichts erneut herunter- oder
hochgeladen, und Dateien jeder Größe sind in Sekunden da.

Wählen Sie die Nachrichten in der Telegram-App aus, leiten Sie sie an Ihren
TeleDrive-Kanal weiter und ziehen Sie in TeleDrive zum Aktualisieren nach unten.

Was Sie bei weitergeleiteten Dateien erwartet:

- Nur Nachrichten, die **als Datei** gesendet wurden, werden übernommen. Ein Foto
  oder Video, das normal gesendet wurde, hat Telegram zu einer Mediennachricht
  komprimiert, und diese werden übersprungen. Leiten Sie stattdessen die
  Originaldatei weiter.
- **Beschriftungen werden ersetzt.** TeleDrive speichert Name, Ordner und
  Markierungen jeder Datei in der Beschriftung, daher überschreibt das erste
  Umbenennen, Verschieben oder Löschen den Text der Nachricht.
- **Es wird keine Prüfsumme gespeichert**, da die Datei nie lokal gelesen wird.
  Die Duplikaterkennung kann weitergeleitete Dateien nicht zuordnen, daher erzeugt
  ein späteres Hochladen derselben Datei eine zweite Kopie.
- Dateien landen im Stammordner des Laufwerks und bleiben unverschlüsselt, weil
  sie schon so gespeichert waren. Verschieben Sie sie danach in der App in Ordner.

## Architektur

Kotlin Multiplatform mit Clean Architecture und MVVM. Die Abhängigkeitsregel lautet
`presentation -> domain <- data`, wobei `core` von beiden Seiten genutzt wird. Kein
TDLib-Typ verlässt `core/telegram`. Fast alles liegt im gemeinsamen Code; jede
Plattform steuert nur bei, was die andere nicht teilen kann, etwa Worker, den
Keystore, DPAPI oder den Desktop-Dateischlüsselspeicher sowie die App-Hüllen.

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
TDLib und tdlight.

## Sicherheitsmodell

| Ebene | Was geschützt ist |
| --- | --- |
| Auf dem Gerät | TDLib-Datenbank, Telegram-Zugangsdaten und gespeicherte Proxy-Zugangsdaten, verschlüsselt mit einem zufälligen, plattformgeschützten Schlüssel (Android Keystore, Windows DPAPI oder ein lokaler Dateischlüssel unter Linux und macOS). Miniaturansichten standardmäßig mit AES-GCM verschlüsselt. Der Room-Index (Dateinamen, Ordnerstruktur, lokale Pfade und Hashes) ist unverschlüsseltes SQLite, geschützt durch die Android-App-Sandbox oder die Rechte Ihres Desktop-Kontos; wer die App-Daten kopiert, kann diese Metadaten also lesen. |
| In Telegram | Bei aktiver Verschlüsselung enthält der Kanal nur verschlüsselte Bytes, zufällige Dateinamen, verschlüsselte Beschriftungen und einen verschlüsselten Ordnerbaum. |
| Schlüsselverwahrung | Inhaltsschlüssel sind zufällig, mit dem Hauptschlüssel der Plattform geschützt und verlassen das Gerät nie ungeschützt. |
| Wiederherstellung | Der Inhaltsschlüssel wird in Ihrem Kanal gesichert, verschlüsselt mit Ihrer Passphrase (PBKDF2, 600.000 Iterationen). Wird er auf einem neuen Gerät wiederhergestellt, ist alles entsperrt. |

Wer den Kanal ohne Ihren Schlüssel liest, erfährt nur Anzahl, Größe und
Zeitstempel der Dateien. Die Passphrase lässt sich nicht zurücksetzen, und genau
das ist gewollt. Legen Sie daher beim Erstellen einen Hinweis fest und schreiben
Sie die Passphrase nicht in den Hinweis.

## Gut zu wissen

- Benennen Sie ein Laufwerk in TeleDrive um, nicht in Telegram. Die App findet
  Ihre Laufwerke über einen Kanalnamen, der mit `TeleDrive` beginnt, und das Tag
  `#teledrive-storage` in der Beschreibung. Behalten Sie beides bei.
- Personen, mit denen Sie ein Laufwerk teilen, sehen alles darin, auch
  ausgeblendete und archivierte Dateien und den Papierkorb. Für verschlüsselte
  Dateien brauchen sie Ihre Passphrase.
- Eine Datei über Telegrams Größenlimit pro Datei wird als mehrere Nachrichten
  gespeichert. In der Telegram-App sehen Sie daher die Teile statt der ganzen
  Datei. Nur TeleDrive setzt sie wieder zusammen.
- Streaming prüft die abgespielten Frames, nicht die ganze Datei. Beim
  Herunterladen wird alles geprüft; nutzen Sie es, wenn Integrität wichtiger ist
  als ein schneller Start.
- Telegram kann ein Dokument in einer gesendeten Nachricht nicht umbenennen, daher
  aktualisiert ein Umbenennen das Beschriftungs-Manifest, das beim Neuaufbau
  gelesen wird.
- TDLib kann einen einzelnen Upload nicht fortsetzen. Ein pausierter Upload, der
  in eine Nachricht passt, beginnt daher von vorn. Ein geteilter Upload wird ab
  dem letzten fertigen Teil fortgesetzt, und Downloads werden immer fortgesetzt.

## Tests

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Mitwirken

Issues und Pull Requests sind willkommen. Halten Sie die Abhängigkeitsregel ein,
passen Sie sich dem umgebenden Codestil an und fügen Sie Tests für Änderungen in
den Domain- oder Crypto-Paketen von `shared/` hinzu.

## Lizenz

[Apache License 2.0](../LICENSE).

TDLib steht unter BSL-1.0. Der vorkompilierte Android-Wrapper (`tdlibx/td`) steht unter Apache-2.0.

---

<div align="center">
<sub>TeleDrive ist ein unabhängiges Projekt und steht in keiner Verbindung zu Telegram und wird nicht von Telegram unterstützt.</sub>
</div>
