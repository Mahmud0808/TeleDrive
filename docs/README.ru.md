<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · Русский · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="Иконка TeleDrive">

# TeleDrive

Резервное копирование и просмотр файлов с приватным каналом Telegram в роли хранилища.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#требования)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#требования)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#требования)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#требования)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Содержание

- [О проекте](#о-проекте) · [Возможности](#возможности) · [Скриншоты](#скриншоты)
- **Установка**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Требования](#требования) · [Быстрый старт](#быстрый-старт) · [Сборка десктопного приложения](#сборка-десктопного-приложения)
- [Перенос существующих файлов](#перенос-существующих-файлов) · [Полезно знать](#полезно-знать)
- [Архитектура](#архитектура) · [Модель безопасности](#модель-безопасности) · [Тестирование](#тестирование)
- [Участие в разработке](#участие-в-разработке) · [Лицензия](#лицензия)

---

## О проекте

TeleDrive хранит ваши файлы в приватном канале Telegram в вашем собственном
аккаунте. Сервера TeleDrive нет, и создавать у нас аккаунт не нужно. Приложение
ведёт локальный индекс, поэтому просмотр и поиск остаются быстрыми и работают
офлайн.

Одна кодовая база на Compose Multiplatform даёт приложение для Android и
десктопные приложения для Windows, Linux x86_64 и macOS. У них общие движок
хранения, шифрование, передачи и весь слой интерфейса, и все они открывают один
и тот же диск.

## Возможности

- **Автоматический бэкап**: выбранные папки загружаются сами, с расписанием и шаблонами исключений, а на Android ещё и с правилами для Wi-Fi и зарядки, а для каждой папки можно хранить все версии изменённого файла или заменять его
- **Без ограничения размера файла**: видео на 20 ГБ в приложении это один файл, каким бы ни был лимит Telegram на сообщение
- **Шифрование**: необязательный AES-256-GCM для содержимого файлов, имён, подписей и дерева папок
- **Управление файлами**: папки, избранное, скрытые и архивные элементы, корзина и массовые действия
- **Стриминг**: видео и аудио воспроизводятся прямо из Telegram с перемоткой, в том числе зашифрованные файлы
- **Предпросмотр**: изображения, текст и содержимое ZIP открываются внутри приложения, а на Android ещё и PDF
- **Несколько дисков**: отдельные каналы для личного, рабочего или фото в одном аккаунте
- **Общие диски**: откройте другим людям доступ к диску по имени пользователя, ID или ссылке-приглашению, только для просмотра или с правом изменения
- **Отправка в приложение**: файлы приходят из меню «Поделиться» на Android, а одинаковые данные никогда не загружаются дважды
- **Передачи**: параллельная очередь с паузой и возобновлением, которая переживает перезагрузки
- **Восстановление**: переустановите приложение, войдите, введите кодовую фразу, и весь диск вернётся
- **Защита устройства**: блокировка приложения по биометрии, запрет скриншотов и зашифрованный локальный кэш

## Скриншоты

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Главная"> <img src="../.github/screenshots/2.png" width="24%" alt="Файлы"> <img src="../.github/screenshots/3.png" width="24%" alt="Галерея"> <img src="../.github/screenshots/4.png" width="24%" alt="Настройки">
</div>

## Установка

### Windows

Скачайте `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` со [страницы релизов](../../../releases) и
запустите его. Установка идёт для текущего пользователя без запроса прав
администратора, добавляет ярлыки в меню «Пуск» и на рабочий стол, а удаляется
через Параметры Windows. Ваша сессия и настройки хранятся в
`%APPDATA%\TeleDrive` и переживают переустановку.

### Linux (x86_64)

Скачайте со [страницы релизов](../../../releases). Всё необходимое уже внутри,
ничего больше ставить не нужно.

**AppImage** (большинство дистрибутивов 2022 года и новее)

1. Скачайте `TeleDrive-<version>-x86_64.AppImage`.
2. Сделайте файл исполняемым: правый клик → **Свойства** → **Разрешить
   выполнение файла как программы**, либо `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Запустите его двойным кликом.

**.deb** (Ubuntu 24.04, Debian 13 или новее)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Затем откройте TeleDrive из меню приложений.

Ваша сессия и настройки хранятся в `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Скачайте `TeleDrive-<version>.dmg` со [страницы релизов](../../../releases),
откройте его и перетащите TeleDrive в «Программы». Сборка только для Apple
Silicon, потому что у нативной библиотеки Telegram, которую использует
TeleDrive, нет сборки для Mac с Intel.

Приложение не подписано Apple Developer ID, поэтому при первом запуске
Gatekeeper его блокирует. Один раз снимите флаг карантина, и дальше оно будет
открываться как обычно:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Ваша сессия и настройки хранятся в `~/Library/Application Support/TeleDrive`.

Предпросмотр медиа работает сразу. Как и сборка для Windows, приложение
содержит собственную копию libVLC, так что ничего больше ставить не нужно.
Если она всё же не загрузится, будет использован VLC из `/Applications`, а если
его нет, приложение всё равно откроется, покажет файлы, загрузит и скачает их,
а предпросмотр заменится открытием файла в приложении по умолчанию.

### Android

Возьмите APK на [странице релизов](../../../releases). Сборки разделены по
архитектуре процессора, поэтому выберите ту, что подходит вашему устройству:

| APK | Когда использовать |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Почти любой телефон последних лет |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Старые 32-битные устройства |
| `TeleDrive-<version>-x86_64-release.apk` | 64-битные эмуляторы и Chromebook на x86 |
| `TeleDrive-<version>-x86-release.apk` | 32-битный x86, редко встречается вне старых эмуляторов |
| `TeleDrive-<version>-universal-release.apk` | Вы не уверены или устанавливаете на нетипичное устройство |

Универсальная сборка содержит сразу все архитектуры, поэтому лучше брать
конкретную, если запасной вариант не нужен. Основную часть размера занимает
TDLib, официальная библиотека Telegram, на которой построено приложение.

## Требования

- Android 8.0 (API 26) или новее, 64-битная Windows 10+, Linux x86_64 или macOS
  на Apple Silicon
- Аккаунт Telegram
- Собственные ключи Telegram API, бесплатно на
  [my.telegram.org](https://my.telegram.org) в разделе *API development tools*

Чтобы получить ключи, войдите на [my.telegram.org](https://my.telegram.org),
откройте *API development tools* и укажите название приложения и короткое имя.
Подойдёт любое разумное значение, а платформа и описание не важны. Затем
страница покажет **api_id** и **api_hash**, их TeleDrive запрашивает при
первом запуске.

API ID и hash вводятся во время работы и хранятся на устройстве в зашифрованном
виде. Они никогда не вшиваются в приложение, не пишутся в логи и не отправляются
никуда, кроме Telegram. Раз они ваши, а не общие, ваше использование никогда не
смешивается с чужим, и ограничение скорости у другого человека на вас не
влияет.

## Быстрый старт

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Затем в приложении:

1. Введите ваши API ID и hash.
2. Войдите по номеру телефона и коду либо выбрав **Вход по QR-коду**. Если
   Telegram установлен на этом же устройстве, на шаге с QR вместо кода будет
   кнопка **Подтвердить в Telegram**, так что сканировать ничего не нужно.
3. Выберите папки для резервного копирования.
4. При желании включите **Шифровать загружаемое** и задайте кодовую фразу
   восстановления.

Нативные библиотеки TDLib на всех платформах идут предсобранными: AAR
[`tdlibx/td`](https://github.com/tdlibx/td) через JitPack на Android и
[tdlight](https://github.com/tdlight-team/tdlight-java) на десктопе (Windows,
Linux и macOS на Apple Silicon), поэтому нативный тулчейн не нужен. Сборка
выбирает нативную часть под хост, так что пакет никогда не несёт лишний набор.

### Сборка десктопного приложения

Пакеты собирает jpackage, а в среде выполнения Android Studio его нет. Укажите
сборке полный JDK через свойство `desktopJavaHome` в глобальном файле
`~/.gradle/gradle.properties`, затем:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` создаёт `desktop/build/deb/teledrive_<version>_amd64.deb`. Он
встраивает среду выполнения JVM через jlink и объявляет свои зависимости Debian,
так что конечным пользователям достаточно
`sudo apt install ./teledrive_<version>_amd64.deb`. libVLC в Linux не
включается, она подтягивается как зависимость пакета.

`packageAppImage` создаёт
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` из той же папки
приложения и включает libVLC, установленную на машине сборки, вместе с
библиотеками, нужными её плагинам. Он запускает
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh),
которому нужны `patchelf`, `desktop-file-utils`, пакеты `libvlc5`,
`libvlccore9`, `vlc-plugin-base` и `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) и
[appimagetool](https://github.com/AppImage/appimagetool). Добавьте последние
два в `PATH` или передайте `-Plinuxdeploy=/path/to/linuxdeploy` и
`-Pappimagetool=/path/to/appimagetool`. Собирайте на самом старом
дистрибутиве, который хотите поддерживать, так как включённые библиотеки
задают минимальную версию glibc; релизные сборки используют Ubuntu 22.04.

## Перенос существующих файлов

Уже есть файлы в канале, группе или «Избранном»? Перешлите их на диск,
созданный TeleDrive, и они появятся в приложении после следующей
синхронизации. Пересылка выполняется на серверах Telegram, поэтому ничего не
скачивается и не загружается заново, а файлы любого размера переносятся за
секунды.

Выделите сообщения в приложении Telegram, перешлите их в ваш канал TeleDrive,
затем потяните вниз для обновления в TeleDrive.

Чего ожидать от пересланных файлов:

- Подхватываются только сообщения, отправленные **как документы**. Фото или
  видео, отправленное обычным способом, Telegram сжал в медиасообщение, и такие
  сообщения пропускаются. Пересылайте исходную версию файла.
- **Подписи заменяются.** TeleDrive хранит имя, папку и флаги каждого файла в
  подписи, поэтому первое переименование, перемещение или удаление в корзину
  перезапишет любой текст, который был в сообщении.
- **Контрольная сумма не записывается**, так как файл никогда не читается
  локально. Поиск дубликатов не может сопоставить пересланные файлы, поэтому
  повторная загрузка того же файла создаст вторую копию.
- Файлы попадают в корень диска и остаются незашифрованными, потому что уже
  хранились так. После этого переместите их в папки в приложении.

## Архитектура

Kotlin Multiplatform с Clean Architecture и MVVM. Правило зависимостей:
`presentation -> domain <- data`, а `core` общий для обеих сторон. Ни один тип
TDLib не выходит за пределы `core/telegram`. Почти всё находится в общем коде;
каждая платформа добавляет только то, чем другая поделиться не может, например
воркеры, Keystore, DPAPI или файловое хранилище ключей на десктопе, а также
оболочки приложений.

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

Стек: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib и tdlight.

## Модель безопасности

| Уровень | Что защищено |
| --- | --- |
| На устройстве | База TDLib, учётные данные Telegram и сохранённые данные прокси запечатаны случайным ключом, обёрнутым средствами платформы (Android Keystore, Windows DPAPI или локальный файловый ключ в Linux и macOS). Миниатюры по умолчанию зашифрованы AES-GCM. Индекс Room (имена файлов, структура папок, локальные пути и хеши) хранится в незашифрованной базе SQLite и защищён песочницей приложений Android или правами вашей учётной записи на компьютере, поэтому тот, кто скопирует данные приложения, сможет прочитать эти метаданные. |
| В Telegram | При включённом шифровании канал содержит только запечатанные байты, случайные имена файлов, зашифрованные подписи и зашифрованное дерево папок. |
| Хранение ключей | Ключи содержимого случайны, обёрнуты мастер-ключом платформы и никогда не покидают устройство в открытом виде. |
| Восстановление | Ключ содержимого сохраняется в ваш канал, запечатанный вашей кодовой фразой (PBKDF2, 600 тыс. итераций). Восстановление ключа на новом устройстве открывает всё. |

Тот, кто прочитает канал без вашего ключа, узнает только количество файлов,
их размеры и время. Сбросить кодовую фразу нельзя, в этом и смысл, поэтому
задайте подсказку при создании и не пишите в неё саму фразу.

## Полезно знать

- Переименовывайте диск в TeleDrive, а не в Telegram. Приложение находит ваши
  диски по названию канала, которое начинается с `TeleDrive`, и по тегу
  `#teledrive-storage` в описании, поэтому сохраняйте и то и другое.
- Люди, которым вы открыли доступ к диску, видят на нём всё, включая скрытые и
  архивные файлы и корзину. Для зашифрованных файлов им нужна ваша парольная
  фраза.
- Файл сверх лимита Telegram на один файл хранится как несколько сообщений,
  поэтому в приложении Telegram он покажется отдельными частями, а не целым
  файлом. Собирает его обратно только TeleDrive.
- Стриминг проверяет подлинность воспроизводимых кадров, а не всего файла.
  Скачивание проверяет всё, так что используйте его, когда целостность важнее
  быстрого старта.
- Telegram не может переименовать документ внутри отправленного сообщения,
  поэтому переименование обновляет манифест в подписи, а именно его читает
  перестроение индекса.
- TDLib не умеет возобновлять одну загрузку, поэтому пауза на загрузке,
  умещающейся в одно сообщение, запускает её заново. Разделённая загрузка
  продолжается с последней завершённой части, а скачивания возобновляются
  всегда.

## Тестирование

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Участие в разработке

Issues и pull request приветствуются. Соблюдайте правило зависимостей,
следуйте стилю окружающего кода и добавляйте тесты для изменений в пакетах
domain и crypto в `shared/`.

## Лицензия

[Apache License 2.0](../LICENSE).

TDLib распространяется под BSL-1.0. Предсобранная обёртка для Android
(`tdlibx/td`) под Apache-2.0.

---

<div align="center">
<sub>TeleDrive является независимым проектом и не связан с Telegram и не одобрен им.</sub>
</div>
