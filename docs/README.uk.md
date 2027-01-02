<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · Українська · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

Створюйте резервні копії файлів і переглядайте їх, використовуючи приватний канал Telegram як сховище.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#вимоги)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#вимоги)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#вимоги)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#вимоги)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Зміст

- [Про проєкт](#про-проєкт) · [Можливості](#можливості) · [Знімки екрана](#знімки-екрана)
- **Встановлення**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Вимоги](#вимоги) · [Початок роботи](#початок-роботи) · [Пакування застосунку для ПК](#пакування-застосунку-для-пк)
- [Перенесення наявних файлів](#перенесення-наявних-файлів) · [Корисно знати](#корисно-знати)
- [Архітектура](#архітектура) · [Модель безпеки](#модель-безпеки) · [Тестування](#тестування)
- [Як долучитися](#як-долучитися) · [Ліцензія](#ліцензія)

---

## Про проєкт

TeleDrive зберігає ваші файли в приватному каналі Telegram у вашому власному
акаунті. Немає ні сервера TeleDrive, ні акаунта, який треба створювати
в нас. Застосунок веде локальний індекс, тож перегляд і пошук лишаються швидкими
та працюють офлайн.

Одна кодова база на Compose Multiplatform дає застосунок для Android і
застосунки для ПК на Windows, Linux x86_64 та macOS. Вони мають спільні рушій
сховища, шифрування, передавання й увесь шар інтерфейсу, і всі працюють з одним
і тим самим диском.

## Можливості

- **Автоматичне резервне копіювання**: вибрані папки вивантажуються самі, з розкладом і шаблонами винятків, а на Android ще й з правилами для Wi-Fi та заряджання; для кожної папки можна зберігати всі версії зміненого файлу або замінювати його
- **Без обмеження розміру файлу**: відео на 20 ГБ у застосунку — це один файл, хоч би який ліміт Telegram мав на повідомлення
- **Шифрування**: необов'язкове AES-256-GCM для вмісту файлів, назв, підписів і дерева папок, вмикається для кожного диска окремо, а нові диски мають власний ключ і парольну фразу
- **Керування файлами**: папки, обране, приховані й архівовані елементи, кошик і групові дії
- **Потокове відтворення**: відео й аудіо відтворюються просто з Telegram з перемотуванням, зокрема зашифровані файли
- **Попередній перегляд**: зображення, текст і вміст ZIP відкриваються одразу, а на Android ще й PDF
- **Кілька дисків**: окремі канали для особистого, роботи чи фото в одному акаунті, і кожен копіює власні папки
- **Спільні диски**: надавайте іншим людям доступ до диска за ім'ям користувача, ID або посиланням-запрошенням, лише для перегляду або з правом редагування
- **Обмін**: файли надходять через меню «Поділитися» в Android, а однакові дані ніколи не вивантажуються двічі
- **Передавання**: паралельна черга з паузою та відновленням, що переживає перезавантаження
- **Відновлення**: перевстановіть, увійдіть, введіть парольну фразу, і весь диск повернеться
- **Безпека пристрою**: біометричне блокування застосунку, заборона знімків екрана й зашифрований локальний кеш

## Знімки екрана

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Головна"> <img src="../.github/screenshots/2.png" width="24%" alt="Файли"> <img src="../.github/screenshots/3.png" width="24%" alt="Галерея"> <img src="../.github/screenshots/4.png" width="24%" alt="Налаштування">
</div>

## Встановлення

### Windows

Завантажте `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` зі [сторінки релізів](../../../releases) і
запустіть його. Він встановлюється для поточного користувача без запиту прав
адміністратора, додає ярлики в меню «Пуск» і на робочий стіл, а видаляється через
Параметри Windows. Ваш сеанс і налаштування зберігаються в `%APPDATA%\TeleDrive`
і не зникають після перевстановлення.

### Linux (x86_64)

Завантажте зі [сторінки релізів](../../../releases). Усе вже включено, тож нічого
більше встановлювати не треба.

**AppImage** (більшість дистрибутивів 2022 року й новіших)

1. Завантажте `TeleDrive-<version>-x86_64.AppImage`.
2. Зробіть його виконуваним: правий клік → **Властивості** → **Дозволити виконання
   файлу як програми**, або `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Двічі клацніть по ньому.

**.deb** (Ubuntu 24.04, Debian 13 або новіші)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Потім відкрийте TeleDrive з меню застосунків.

Ваш сеанс і налаштування зберігаються в `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Завантажте `TeleDrive-<version>.dmg` зі [сторінки релізів](../../../releases),
відкрийте його й перетягніть TeleDrive у «Програми». Збірка лише для Apple Silicon,
бо нативна бібліотека Telegram, яку використовує TeleDrive, не має збірки для
Mac на Intel.

Застосунок не підписаний Apple Developer ID, тож Gatekeeper блокує його під час
першого запуску. Один раз зніміть позначку карантину, і далі він відкриватиметься
звичайно:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Ваш сеанс і налаштування зберігаються в `~/Library/Application Support/TeleDrive`.

Попередній перегляд медіа працює одразу. Як і збірка для Windows, застосунок
містить власну копію libVLC, тож більше нічого встановлювати не треба. Якщо вона
не завантажиться, використовується VLC з `/Applications`, а якщо й його немає,
застосунок однаково відкривається, показує файли, вивантажує й завантажує, а
попередній перегляд відкриває файл у застосунку за замовчуванням.

### Android

Візьміть APK зі [сторінки релізів](../../../releases). Збірки розділено за
архітектурою процесора, тож виберіть ту, що підходить вашому пристрою:

| APK | Коли використовувати |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Майже будь-який телефон останніх років |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Старіші 32-бітні пристрої |
| `TeleDrive-<version>-x86_64-release.apk` | 64-бітні емулятори та Chromebook на x86 |
| `TeleDrive-<version>-x86-release.apk` | 32-бітний x86, рідко трапляється поза старими емуляторами |
| `TeleDrive-<version>-universal-release.apk` | Ви не впевнені або встановлюєте на незвичний пристрій |

Універсальна збірка містить усі архітектури одразу, тож краще брати конкретну,
якщо запасний варіант не потрібен. Більшу частину розміру займає TDLib, офіційна
бібліотека Telegram, на якій побудовано застосунок.

## Вимоги

- Android 8.0 (API 26) або новіший, 64-бітний Windows 10+, Linux x86_64 або macOS
  на Apple Silicon
- Акаунт Telegram
- Власні облікові дані Telegram API, безкоштовні на
  [my.telegram.org](https://my.telegram.org) у розділі *API development tools*

Щоб отримати облікові дані, увійдіть на [my.telegram.org](https://my.telegram.org),
відкрийте *API development tools* і вкажіть назву застосунку та коротку назву.
Підійде будь-що осмислене, а платформа й опис не мають значення. Після цього
сторінка покаже **api_id** та **api_hash** — саме їх TeleDrive запитує під час
першого запуску.

API ID і hash ви вводите в застосунку, і вони зберігаються на пристрої в
зашифрованому вигляді. Їх ніколи не вбудовано в застосунок, вони не потрапляють
у журнали й не надсилаються нікуди, крім Telegram. Оскільки вони ваші, а не
спільні, ваше використання ніколи не об'єднується з чужим, і ліміт запитів
іншої людини не може на вас вплинути.

## Початок роботи

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Потім у застосунку:

1. Введіть API ID і hash.
2. Увійдіть за номером телефону й кодом входу або виберіть **Увійти за
   QR-кодом**. Якщо Telegram встановлено на тому самому пристрої, на кроці з
   QR-кодом з'явиться кнопка **Підтвердити в Telegram**, тож нічого сканувати
   не доведеться.
3. Виберіть папки для резервного копіювання.
4. За бажанням увімкніть **Шифрувати вивантаження** й задайте парольну фразу
   відновлення.

Нативні бібліотеки TDLib постачаються вже зібраними для всіх платформ: AAR
[`tdlibx/td`](https://github.com/tdlibx/td) через JitPack на Android і
[tdlight](https://github.com/tdlight-team/tdlight-java) на ПК (Windows, Linux і
macOS на Apple Silicon), тож нативний тулчейн не потрібен. Збірка бере нативну
бібліотеку для поточної системи, тому пакет ніколи не містить зайвого набору.

### Пакування застосунку для ПК

Пакуванням займається jpackage, якого немає в середовищі виконання Android Studio.
Вкажіть збірці повний JDK через властивість `desktopJavaHome` у глобальному
`~/.gradle/gradle.properties`, а потім:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` створює `desktop/build/deb/teledrive_<version>_amd64.deb`. Він
вбудовує середовище JVM через jlink і оголошує свої залежності Debian, тож
користувачам потрібно лише `sudo apt install ./teledrive_<version>_amd64.deb`.
libVLC на Linux не вбудовується, він встановлюється як залежність пакета.

`packageAppImage` створює
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` з тієї самої папки
застосунку й додає libVLC, встановлений на машині збирання, разом із
бібліотеками, потрібними його плагінам. Він запускає
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh),
якому потрібні `patchelf`, `desktop-file-utils`, пакети `libvlc5`, `libvlccore9`,
`vlc-plugin-base` і `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) та
[appimagetool](https://github.com/AppImage/appimagetool). Додайте останні два в
`PATH` або передайте `-Plinuxdeploy=/path/to/linuxdeploy` і
`-Pappimagetool=/path/to/appimagetool`. Збирайте на найстарішому дистрибутиві,
який хочете підтримувати, бо вбудовані бібліотеки визначають мінімальну версію
glibc; релізні збірки використовують Ubuntu 22.04.

## Перенесення наявних файлів

Уже маєте файли в каналі, групі чи «Збереженому»? Перешліть їх на диск, який
створив TeleDrive, і вони з'являться в застосунку після наступної синхронізації.
Пересилання відбувається на серверах Telegram, тож нічого не завантажується й не
вивантажується повторно, а файли будь-якого розміру переносяться за секунди.

Виберіть повідомлення в застосунку Telegram, перешліть їх у свій канал TeleDrive,
а потім потягніть униз для оновлення в TeleDrive.

Чого чекати від пересланих файлів:

- Враховуються лише повідомлення, надіслані **як файли**. Фото чи відео,
  надіслане звичайним способом, Telegram стиснув у медіаповідомлення, і такі
  пропускаються. Пересилайте натомість оригінальний файл.
- **Підписи замінюються.** TeleDrive зберігає назву, папку й позначки кожного
  файлу в підписі, тож перше перейменування, переміщення чи видалення в кошик
  перезапише текст, який мало повідомлення.
- **Контрольна сума не записується**, бо файл ніколи не читається локально.
  Виявлення дублікатів не розпізнає переслані файли, тож якщо згодом вивантажити
  той самий файл, з'явиться друга копія.
- Файли потрапляють у корінь диска й лишаються незашифрованими, бо вже
  зберігалися так. Потім перемістіть їх у папки в застосунку.

## Архітектура

Kotlin Multiplatform із Clean Architecture та MVVM. Правило залежностей —
`presentation -> domain <- data`, а `core` спільний для обох боків. Жоден тип
TDLib не виходить за межі `core/telegram`. Майже все міститься в спільному коді;
кожна платформа додає лише те, що не можна розділити з іншою, як-от воркери,
Keystore, DPAPI чи сховище файлових ключів на ПК, а також оболонки застосунку.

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
TDLib і tdlight.

## Модель безпеки

| Рівень | Що захищено |
| --- | --- |
| На пристрої | База даних TDLib, облікові дані Telegram і збережені облікові дані проксі запечатано випадковим ключем, захищеним платформою (Android Keystore, Windows DPAPI або локальний файловий ключ на Linux і macOS). Мініатюри за замовчуванням зашифровано AES-GCM. Індекс Room (назви файлів, структура папок, локальні шляхи й хеші) — це незашифрована SQLite, яку захищає пісочниця застосунку на Android або права вашого облікового запису на ПК, тож той, хто скопіює дані застосунку, зможе прочитати ці метадані. |
| У Telegram | З увімкненим шифруванням канал містить лише запечатані байти, випадкові назви файлів, зашифровані підписи й зашифроване дерево папок. |
| Зберігання ключів | Ключі вмісту випадкові, захищені головним ключем платформи й ніколи не залишають пристрій у відкритому вигляді. |
| Відновлення | Резервна копія ключа вмісту зберігається у вашому каналі, запечатана вашою парольною фразою (PBKDF2, 600k ітерацій). Відновлення ключа на новому пристрої розблоковує все. |

Той, хто читає канал без вашого ключа, дізнається лише кількість файлів, їхні
розміри й часові позначки. Парольну фразу не можна скинути, і в цьому вся суть,
тож задайте підказку під час створення й не вписуйте в неї саму фразу.

## Корисно знати

- Перейменовуйте диск у TeleDrive, а не в Telegram. Застосунок знаходить ваші
  диски за назвою каналу, що починається з `TeleDrive`, і тегом
  `#teledrive-storage` в описі, тож зберігайте і те, і те.
- Люди, яким ви надали доступ до диска, бачать на ньому все, зокрема приховані й
  архівовані файли та кошик. Для зашифрованих файлів їм потрібна ваша парольна
  фраза.
- Файл, більший за ліміт Telegram на один файл, зберігається як кілька
  повідомлень, тож у застосунку Telegram видно частини, а не цілий файл. Зібрати
  його назад може лише TeleDrive.
- Потокове відтворення перевіряє автентичність кадрів, які відтворює, а не всього файлу.
  Завантаження перевіряє все, тож користуйтеся ним, коли цілісність важливіша за
  швидкий старт.
- Telegram не може перейменувати файл у вже надісланому повідомленні, тому
  перейменування оновлює маніфест у підписі, який і зчитується під час перебудови.
- TDLib не вміє відновлювати окреме вивантаження, тож пауза вивантаження, що
  вміщується в одне повідомлення, перезапускає його. Розділене вивантаження
  продовжується з останньої завершеної частини, а завантаження відновлюються
  завжди.

## Тестування

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Як долучитися

Issues і pull requests вітаються. Не порушуйте правило залежностей, дотримуйтеся
стилю навколишнього коду й додавайте тести до змін у пакетах domain або crypto
в `shared/`.

## Ліцензія

[Apache License 2.0](../LICENSE).

TDLib поширюється за BSL-1.0. Готова обгортка для Android (`tdlibx/td`) — за Apache-2.0.

---

<div align="center">
<sub>TeleDrive — незалежний проєкт, не пов'язаний з Telegram і не схвалений Telegram.</sub>
</div>
