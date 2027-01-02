<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · Polski · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="Ikona TeleDrive">

# TeleDrive

Twórz kopie zapasowe plików i przeglądaj je, używając prywatnego kanału Telegram jako magazynu.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#wymagania)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#wymagania)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#wymagania)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#wymagania)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>


---

## Spis treści

- [O projekcie](#o-projekcie) · [Funkcje](#funkcje) · [Zrzuty ekranu](#zrzuty-ekranu)
- **Instalacja**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Wymagania](#wymagania) · [Pierwsze kroki](#pierwsze-kroki) · [Pakowanie aplikacji desktopowej](#pakowanie-aplikacji-desktopowej)
- [Przenoszenie istniejących plików](#przenoszenie-istniejących-plików) · [Warto wiedzieć](#warto-wiedzieć)
- [Architektura](#architektura) · [Model bezpieczeństwa](#model-bezpieczeństwa) · [Testy](#testy)
- [Współtworzenie](#współtworzenie) · [Licencja](#licencja)

---

## O projekcie

TeleDrive przechowuje Twoje pliki w prywatnym kanale Telegram na Twoim własnym
koncie. Nie ma serwera TeleDrive ani konta, które trzeba u nas zakładać. Aplikacja
prowadzi lokalny indeks, dzięki czemu przeglądanie i wyszukiwanie są szybkie
i działają offline.

Jeden kod Compose Multiplatform obsługuje aplikację na Androida oraz aplikacje
desktopowe na Windows, Linux x86_64 i macOS. Dzielą one silnik przechowywania,
szyfrowanie, transfery i całą warstwę UI, a wszystkie przeglądają ten sam dysk.

## Funkcje

- **Automatyczna kopia zapasowa**: wybrane foldery przesyłają się same, z harmonogramami i wzorcami wykluczeń, a na Androidzie także z regułami Wi-Fi i ładowania; każdy folder może zachowywać każdą wersję zmienionego pliku albo ją zastępować
- **Bez limitu rozmiaru pliku**: film 20 GB to w aplikacji jeden plik, niezależnie od limitu wiadomości w Telegramie
- **Szyfrowanie**: opcjonalne AES-256-GCM dla zawartości plików, nazw, podpisów i drzewa folderów, włączane dla każdego dysku osobno; nowe dyski mają własny klucz i hasło
- **Zarządzanie plikami**: foldery, ulubione, elementy ukryte i zarchiwizowane, kosz i działania zbiorcze
- **Strumieniowanie**: wideo i audio odtwarzają się prosto z Telegrama z przewijaniem, także zaszyfrowane pliki
- **Podglądy**: obrazy, tekst i zawartość ZIP otwierają się w aplikacji, a na Androidzie także PDF
- **Wiele dysków**: osobne kanały na sprawy prywatne, pracę czy zdjęcia na jednym koncie, każdy z kopią własnych folderów
- **Udostępnione dyski**: daj innym dostęp do dysku przez nazwę użytkownika, ID lub link z zaproszeniem, tylko do podglądu albo z możliwością edycji
- **Udostępnianie**: pliki trafiają z menu udostępniania Androida, a identyczne dane nigdy nie są przesyłane dwa razy
- **Transfery**: równoległa kolejka z wstrzymywaniem i wznawianiem, która przetrwa ponowne uruchomienie
- **Odzyskiwanie**: zainstaluj ponownie, zaloguj się, wpisz hasło i cały dysk wraca
- **Bezpieczeństwo urządzenia**: biometryczna blokada aplikacji, blokowanie zrzutów ekranu i zaszyfrowana lokalna pamięć podręczna

## Zrzuty ekranu

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Strona główna"> <img src="../.github/screenshots/2.png" width="24%" alt="Pliki"> <img src="../.github/screenshots/3.png" width="24%" alt="Galeria"> <img src="../.github/screenshots/4.png" width="24%" alt="Ustawienia">
</div>

## Instalacja

### Windows

Pobierz `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` ze [strony wydań](../../../releases) i
uruchom go. Instaluje się dla bieżącego użytkownika bez pytania o uprawnienia
administratora, dodaje skróty w menu Start i na pulpicie, a odinstalować go można
w Ustawieniach Windows. Sesja i ustawienia są w `%APPDATA%\TeleDrive` i przetrwają
ponowną instalację.

### Linux (x86_64)

Pobierz ze [strony wydań](../../../releases). Wszystko jest w zestawie, więc nie
trzeba niczego doinstalowywać.

**AppImage** (większość dystrybucji z 2022 roku lub nowszych)

1. Pobierz `TeleDrive-<version>-x86_64.AppImage`.
2. Nadaj mu prawo wykonywania: prawy przycisk → **Właściwości** → **Zezwól na
   uruchamianie pliku jako programu** albo `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Kliknij go dwukrotnie.

**.deb** (Ubuntu 24.04, Debian 13 lub nowszy)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Następnie otwórz TeleDrive z menu aplikacji.

Sesja i ustawienia są w `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Pobierz `TeleDrive-<version>.dmg` ze [strony wydań](../../../releases), otwórz
go i przeciągnij TeleDrive do Aplikacji. Wersja działa tylko na Apple Silicon,
bo natywna biblioteka Telegrama używana przez TeleDrive nie ma wersji na Maki
z procesorem Intel.

Aplikacja nie jest podpisana identyfikatorem Apple Developer ID, więc Gatekeeper
blokuje ją przy pierwszym uruchomieniu. Usuń raz flagę kwarantanny, a od tej pory
będzie otwierać się normalnie:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Sesja i ustawienia są w `~/Library/Application Support/TeleDrive`.

Podgląd multimediów działa od razu. Podobnie jak wersja na Windows, aplikacja ma
własną kopię libVLC, więc nie trzeba niczego doinstalowywać. Jeśli kiedyś nie
uda się jej załadować, użyty zostanie VLC z `/Applications`, a gdy i to zawiedzie,
aplikacja nadal się otwiera, przegląda, przesyła i pobiera, a podgląd otwiera
plik w domyślnej aplikacji.

### Android

Pobierz APK ze [strony wydań](../../../releases). Wersje są podzielone według
architektury procesora, więc wybierz tę pasującą do urządzenia:

| APK | Kiedy użyć |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Prawie każdy telefon z ostatnich lat |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Starsze urządzenia 32-bitowe |
| `TeleDrive-<version>-x86_64-release.apk` | 64-bitowe emulatory i Chromebooki x86 |
| `TeleDrive-<version>-x86-release.apk` | 32-bitowe x86, rzadkie poza starszymi emulatorami |
| `TeleDrive-<version>-universal-release.apk` | Nie masz pewności albo instalujesz w nietypowym miejscu |

Wersja uniwersalna zawiera wszystkie architektury naraz, więc wybierz konkretną
wersję, chyba że potrzebujesz rozwiązania awaryjnego. Większość tego rozmiaru
to TDLib, oficjalna biblioteka Telegrama, na której zbudowana jest aplikacja.

## Wymagania

- Android 8.0 (API 26) lub nowszy, 64-bitowy Windows 10+, Linux x86_64 albo macOS
  na Apple Silicon
- Konto Telegram
- Własne dane API Telegrama, dostępne za darmo na
  [my.telegram.org](https://my.telegram.org) w sekcji *API development tools*

Jak zdobyć dane: zaloguj się na [my.telegram.org](https://my.telegram.org),
otwórz *API development tools* i wpisz nazwę aplikacji oraz nazwę skróconą.
Wystarczy cokolwiek sensownego, a platforma i opis nie mają znaczenia. Strona
pokaże wtedy **api_id** i **api_hash**, o które TeleDrive poprosi przy pierwszym
uruchomieniu.

API ID i hash wpisujesz w działającej aplikacji, a są one przechowywane
zaszyfrowane na urządzeniu. Nigdy nie są wbudowane w aplikację, zapisywane w logach
ani wysyłane gdziekolwiek poza Telegram. Ponieważ są Twoje, a nie wspólne, Twoje
użycie nigdy nie jest łączone z cudzym, a limit nałożony na kogoś innego nie może
Cię dotknąć.

## Pierwsze kroki

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Następnie w aplikacji:

1. Wpisz API ID i hash.
2. Zaloguj się numerem telefonu i kodem logowania albo wybierz **Zaloguj się
   kodem QR**. Jeśli Telegram jest zainstalowany na tym samym urządzeniu, krok QR
   pokaże zamiast tego przycisk **Potwierdź w Telegramie**, więc nic nie trzeba
   skanować.
3. Wybierz foldery do kopii zapasowej.
4. Opcjonalnie włącz **Szyfruj przesyłane pliki** i ustaw hasło odzyskiwania.

Natywne biblioteki TDLib są gotowe na każdej platformie:
AAR [`tdlibx/td`](https://github.com/tdlibx/td) przez JitPack na Androidzie oraz
[tdlight](https://github.com/tdlight-team/tdlight-java) na desktopie (Windows,
Linux i macOS na Apple Silicon), więc nie potrzeba natywnego toolchaina. Build
wybiera bibliotekę pasującą do systemu, więc pakiet nigdy nie zawiera zbędnego zestawu.

### Pakowanie aplikacji desktopowej

Pakowaniem zajmuje się jpackage, którego nie ma w środowisku uruchomieniowym
Android Studio. Wskaż buildowi pełne JDK właściwością `desktopJavaHome` w globalnym
`~/.gradle/gradle.properties`, a następnie:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` tworzy `desktop/build/deb/teledrive_<version>_amd64.deb`.
Osadza środowisko JVM przez jlink i deklaruje zależności Debiana, więc
użytkownicy potrzebują tylko `sudo apt install ./teledrive_<version>_amd64.deb`.
libVLC nie jest dołączany na Linuksie, zamiast tego instaluje się jako zależność pakietu.

`packageAppImage` tworzy
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` z tego samego folderu
aplikacji i dołącza libVLC zainstalowany na maszynie budującej wraz z bibliotekami
potrzebnymi jego wtyczkom. Uruchamia
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh),
który wymaga `patchelf`, `desktop-file-utils`, pakietów `libvlc5`, `libvlccore9`,
`vlc-plugin-base` i `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) oraz
[appimagetool](https://github.com/AppImage/appimagetool). Dwa ostatnie umieść w
`PATH` albo przekaż `-Plinuxdeploy=/path/to/linuxdeploy` i
`-Pappimagetool=/path/to/appimagetool`. Buduj na najstarszej dystrybucji, którą
chcesz wspierać, bo dołączone biblioteki wyznaczają minimalną wersję glibc;
wydania są budowane na Ubuntu 22.04.

## Przenoszenie istniejących plików

Masz już pliki w kanale, grupie albo w Zapisanych wiadomościach? Przekaż je do
dysku utworzonego przez TeleDrive, a pojawią się w aplikacji po następnej
synchronizacji. Przekazywanie odbywa się na serwerach Telegrama, więc nic nie jest
ponownie pobierane ani przesyłane, a pliki dowolnego rozmiaru trafiają w kilka sekund.

Zaznacz wiadomości w aplikacji Telegram, przekaż je do kanału TeleDrive, a potem
pociągnij w dół w TeleDrive, aby odświeżyć.

Czego się spodziewać po przekazanych plikach:

- Uwzględniane są tylko wiadomości wysłane **jako dokumenty**. Zdjęcie lub film
  wysłane w zwykły sposób zostały skompresowane przez Telegram do wiadomości
  multimedialnej i są pomijane. Przekaż zamiast tego oryginalny plik.
- **Podpisy są zastępowane.** TeleDrive zapisuje nazwę, folder i flagi każdego
  pliku w podpisie, więc pierwsza zmiana nazwy, przeniesienie lub usunięcie do kosza
  nadpisuje tekst, który miała wiadomość.
- **Suma kontrolna nie jest zapisywana**, bo plik nigdy nie jest odczytywany
  lokalnie. Wykrywanie duplikatów nie dopasuje przekazanych plików, więc późniejsze
  przesłanie tego samego pliku utworzy drugą kopię.
- Pliki trafiają do katalogu głównego dysku i pozostają niezaszyfrowane, bo tak
  były już przechowywane. Później przenieś je do folderów w aplikacji.

## Architektura

Kotlin Multiplatform z Clean Architecture i MVVM. Reguła zależności to
`presentation -> domain <- data`, a `core` jest wspólny dla obu stron. Żaden typ
TDLib nie wychodzi poza `core/telegram`. Prawie wszystko jest we wspólnym kodzie;
każda platforma dodaje tylko to, czego druga nie może współdzielić, jak workery,
Keystore, DPAPI lub desktopowy magazyn kluczy plikowych oraz powłoki aplikacji.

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

Stos: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib i tdlight.

## Model bezpieczeństwa

| Warstwa | Co jest chronione |
| --- | --- |
| Na urządzeniu | Baza danych TDLib, dane logowania Telegrama i zapisane dane proxy są zabezpieczone losowym kluczem opakowanym przez platformę (Android Keystore, Windows DPAPI lub lokalny klucz w pliku na Linuksie i macOS). Miniatury są domyślnie szyfrowane AES-GCM. Indeks Room (nazwy plików, struktura folderów, ścieżki lokalne i hashe) to niezaszyfrowany SQLite, chroniony przez piaskownicę aplikacji na Androidzie lub uprawnienia konta na desktopie, więc ktoś, kto skopiuje dane aplikacji, może odczytać te metadane. |
| W Telegramie | Przy włączonym szyfrowaniu kanał zawiera tylko zaszyfrowane dane, losowe nazwy plików, zaszyfrowane podpisy i zaszyfrowane drzewo folderów. |
| Przechowywanie kluczy | Klucze treści są losowe, opakowane głównym kluczem platformy i nigdy nie opuszczają urządzenia w postaci nieopakowanej. |
| Odzyskiwanie | Klucz treści jest kopiowany do Twojego kanału, zabezpieczony Twoim hasłem (PBKDF2, 600 tys. iteracji). Przywrócenie go na nowym urządzeniu odblokowuje wszystko. |

Ktoś, kto czyta kanał bez Twojego klucza, pozna tylko liczbę plików, ich rozmiary
i znaczniki czasu. Hasła nie da się zresetować i właśnie o to chodzi, więc przy
tworzeniu ustaw podpowiedź i nie umieszczaj w niej hasła.

## Warto wiedzieć

- Zmieniaj nazwę dysku w TeleDrive, a nie w Telegramie. Aplikacja znajduje dyski
  po nazwie kanału zaczynającej się od `TeleDrive` i tagu `#teledrive-storage` w
  opisie, więc zachowaj jedno i drugie.
- Osoby, którym udostępnisz dysk, widzą wszystko, co na nim jest, także pliki
  ukryte, zarchiwizowane i w koszu. Do otwarcia zaszyfrowanych plików potrzebują
  Twojego hasła.
- Plik większy niż limit Telegrama na plik jest przechowywany jako kilka wiadomości,
  więc w aplikacji Telegram widać części, a nie cały plik. Tylko TeleDrive składa
  go z powrotem.
- Strumieniowanie weryfikuje odtwarzane ramki, a nie cały plik. Pobieranie sprawdza
  wszystko, więc używaj go, gdy integralność jest ważniejsza niż szybki start.
- Telegram nie potrafi zmienić nazwy dokumentu w wysłanej wiadomości, więc zmiana
  nazwy aktualizuje manifest w podpisie, który odczytuje odbudowa indeksu.
- TDLib nie potrafi wznowić pojedynczego przesyłania, więc wstrzymanie pliku
  mieszczącego się w jednej wiadomości zaczyna je od nowa. Przesyłanie podzielone
  wznawia się od ostatniej ukończonej części, a pobieranie zawsze się wznawia.

## Testy

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Współtworzenie

Zgłoszenia i pull requesty są mile widziane. Zachowaj regułę zależności, trzymaj
się stylu otaczającego kodu i dodawaj testy do zmian w pakietach domain lub crypto
w `shared/`.

## Licencja

[Apache License 2.0](../LICENSE).

TDLib jest na licencji BSL-1.0. Gotowy wrapper dla Androida (`tdlibx/td`) jest na licencji Apache-2.0.

---

<div align="center">
<sub>TeleDrive to niezależny projekt, niepowiązany z Telegramem ani przez niego nie wspierany.</sub>
</div>
