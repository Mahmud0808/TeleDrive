<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · فارسی · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

از فایل‌هایتان پشتیبان بگیرید و آن‌ها را مرور کنید، با یک کانال خصوصی Telegram به‌عنوان فضای ذخیره‌سازی.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#الزامات)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#الزامات)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#الزامات)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#الزامات)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>


<div dir="rtl">

---

## فهرست

- [درباره](#درباره) · [امکانات](#امکانات) · [تصاویر برنامه](#تصاویر-برنامه)
- **نصب**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [الزامات](#الزامات) · [شروع کار](#شروع-کار) · [ساخت بسته برنامه دسکتاپ](#ساخت-بسته-برنامه-دسکتاپ)
- [وارد کردن فایل موجود](#وارد-کردن-فایل-موجود) · [نکات مفید](#نکات-مفید)
- [معماری](#معماری) · [مدل امنیتی](#مدل-امنیتی) · [تست](#تست)
- [مشارکت](#مشارکت) · [مجوز](#مجوز)

---

## درباره

TeleDrive فایل‌های شما را در یک کانال خصوصی Telegram در حساب خودتان ذخیره می‌کند.
هیچ سرور TeleDrive وجود ندارد و لازم نیست نزد ما حسابی بسازید. برنامه یک
فهرست محلی نگه می‌دارد تا مرور و جستجو سریع بمانند و به‌صورت آفلاین هم کار کنند.

یک کد واحد با Compose Multiplatform برنامه Android و برنامه‌های دسکتاپ
Windows، Linux x86_64 و macOS را می‌سازد. همه آن‌ها موتور ذخیره‌سازی، رمزگذاری،
انتقال‌ها و کل لایه رابط کاربری را مشترک دارند و همه یک درایو را مرور می‌کنند.

## امکانات

- **پشتیبان‌گیری خودکار**: پوشه‌های انتخاب‌شده خودکار بارگذاری می‌شوند، با زمان‌بندی و الگوهای استثنا، به‌علاوه قوانین Wi-Fi و شارژ در Android، و هر پوشه می‌تواند همه نسخه‌های فایل تغییرکرده را نگه دارد یا آن را جایگزین کند
- **بدون محدودیت حجم فایل**: یک ویدیوی ۲۰ گیگابایتی در برنامه یک فایل است، هر قدر هم سقف Telegram برای یک پیام باشد
- **رمزگذاری**: AES-256-GCM اختیاری برای محتوای فایل‌ها، نام‌ها، کپشن‌ها و درخت پوشه‌ها، که برای هر درایو جداگانه روشن می‌شود، و درایوهای جدید کلید و عبارت عبور خودشان را دارند
- **مدیریت فایل**: پوشه‌ها، علاقه‌مندی‌ها، موارد پنهان و بایگانی‌شده، سطل زباله و کارهای گروهی
- **پخش آنلاین**: ویدیو و صدا مستقیماً از Telegram پخش می‌شوند و می‌توان جلو و عقب رفت، حتی برای فایل‌های رمزگذاری‌شده
- **پیش‌نمایش**: تصاویر، متن و محتوای ZIP درون برنامه باز می‌شوند، و در Android فایل‌های PDF هم
- **چند درایو**: کانال‌های جدا برای کارهای شخصی، کاری یا عکس‌ها در یک حساب، که هر کدام از پوشه‌های خودش پشتیبان می‌گیرد
- **درایوهای اشتراکی**: با نام کاربری، شناسه یا پیوند دعوت به دیگران دسترسی به یک درایو بدهید، فقط برای مشاهده یا برای ویرایش
- **اشتراک‌گذاری**: فایل‌ها از منوی اشتراک‌گذاری Android می‌رسند و داده تکراری هرگز دو بار بارگذاری نمی‌شود
- **انتقال‌ها**: صف هم‌زمان با توقف و ادامه که پس از راه‌اندازی دوباره هم باقی می‌ماند
- **بازیابی**: دوباره نصب کنید، وارد شوید، عبارت عبور را بزنید، و کل درایو برمی‌گردد
- **امنیت دستگاه**: قفل برنامه با اثر انگشت، جلوگیری از اسکرین‌شات و حافظه پنهان محلی رمزگذاری‌شده

## تصاویر برنامه

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="خانه"> <img src="../.github/screenshots/2.png" width="24%" alt="فایل‌ها"> <img src="../.github/screenshots/3.png" width="24%" alt="گالری"> <img src="../.github/screenshots/4.png" width="24%" alt="تنظیمات">
</div>

## نصب

### Windows

فایل `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` را از [صفحه انتشارها](../../../releases) بارگیری و
اجرا کنید. برای هر کاربر جداگانه و بدون درخواست دسترسی مدیر نصب می‌شود، میانبرهای منوی Start و دسکتاپ
را اضافه می‌کند و از تنظیمات Windows حذف می‌شود. نشست و تنظیمات شما
در `%APPDATA%\TeleDrive` ذخیره می‌شوند و پس از نصب دوباره باقی می‌مانند.

### Linux (x86_64)

از [صفحه انتشارها](../../../releases) بارگیری کنید. همه چیز همراهش هست، پس
چیز دیگری لازم نیست نصب کنید.

**AppImage** (بیشتر توزیع‌ها از ۲۰۲۲ به بعد)

1. فایل `TeleDrive-<version>-x86_64.AppImage` را بارگیری کنید.
2. آن را اجرایی کنید: کلیک راست ← **Properties** ← **Allow executing file as
   program**، یا `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. روی آن دوبار کلیک کنید.

**.deb** (Ubuntu 24.04، Debian 13 یا جدیدتر)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

سپس TeleDrive را از منوی برنامه‌ها باز کنید.

نشست و تنظیمات شما در `~/.local/share/TeleDrive` ذخیره می‌شوند.

### macOS (Apple Silicon)

فایل `TeleDrive-<version>.dmg` را از [صفحه انتشارها](../../../releases) بارگیری کنید، بازش
کنید و TeleDrive را به Applications بکشید. این نسخه فقط برای Apple Silicon است، چون
کتابخانه بومی Telegram که TeleDrive از آن استفاده می‌کند نسخه‌ای برای Mac با پردازنده Intel ندارد.

برنامه با Apple Developer ID امضا نشده، پس Gatekeeper در اولین اجرا
جلوی آن را می‌گیرد. یک بار پرچم قرنطینه را پاک کنید تا از آن به بعد عادی باز شود:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

نشست و تنظیمات شما در `~/Library/Application Support/TeleDrive` ذخیره می‌شوند.

پیش‌نمایش رسانه بدون تنظیم کار می‌کند. مثل نسخه Windows، برنامه نسخه
خودش از libVLC را همراه دارد، پس چیز دیگری لازم نیست نصب کنید. اگر بار نشود،
از VLC موجود در `/Applications` استفاده می‌شود، و اگر آن هم نشد برنامه باز هم
باز می‌شود، مرور می‌کند، بارگذاری و بارگیری می‌کند و پیش‌نمایش با باز کردن
فایل در برنامه پیش‌فرض شما انجام می‌شود.

### Android

یک APK از [صفحه انتشارها](../../../releases) بگیرید. نسخه‌ها بر اساس
معماری پردازنده جدا شده‌اند، پس نسخه‌ای را انتخاب کنید که با دستگاه شما سازگار است:

| APK | زمان استفاده |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | تقریباً همه گوشی‌های چند سال اخیر |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | دستگاه‌های قدیمی‌تر ۳۲ بیتی |
| `TeleDrive-<version>-x86_64-release.apk` | شبیه‌سازهای ۶۴ بیتی و Chromebookهای x86 |
| `TeleDrive-<version>-x86-release.apk` | x86 با ۳۲ بیت، که جز در شبیه‌سازهای قدیمی کمیاب است |
| `TeleDrive-<version>-universal-release.apk` | مطمئن نیستید، یا در جای غیرمعمولی نصب می‌کنید |

نسخه universal همه معماری‌ها را با هم دارد، پس نسخه مشخص را ترجیح دهید
مگر اینکه به این جایگزین نیاز داشته باشید. بیشتر حجم آن مربوط به TDLib است، کتابخانه رسمی Telegram
که برنامه بر پایه آن ساخته شده.

## الزامات

- Android 8.0 (API 26) یا جدیدتر، Windows 10+ نسخه ۶۴ بیتی، Linux x86_64، یا macOS روی
  Apple Silicon
- یک حساب Telegram
- اطلاعات Telegram API مخصوص خودتان، به‌رایگان از
  [my.telegram.org](https://my.telegram.org) در بخش *API development tools*

برای گرفتن این اطلاعات: در [my.telegram.org](https://my.telegram.org) وارد شوید،
*API development tools* را باز کنید و نام برنامه و نام کوتاه را پر کنید. هر نام معقولی
کار می‌کند و پلتفرم و توضیحات اهمیتی ندارند. سپس صفحه یک **api_id** و یک **api_hash**
نشان می‌دهد، که همان چیزی است که TeleDrive در اولین اجرا می‌خواهد.

API ID و hash را هنگام اجرا وارد می‌کنید و رمزگذاری‌شده روی دستگاه
ذخیره می‌شوند. هرگز درون برنامه قرار نمی‌گیرند، در گزارش‌ها نوشته نمی‌شوند و به جایی
جز Telegram فرستاده نمی‌شوند. چون مال خودتان هستند و مشترک نیستند، مصرف شما هرگز
با دیگران یکی نمی‌شود و محدودیت درخواستِ شخص دیگری روی شما اثری ندارد.

## شروع کار

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

سپس در برنامه:

1. API ID و hash را وارد کنید.
2. وارد شوید، یا با شماره تلفن و کد ورود، یا با انتخاب **ورود با کد
   QR**. اگر Telegram روی همان دستگاه نصب باشد، مرحله QR به‌جای آن دکمه
   **تأیید در Telegram** را نشان می‌دهد و نیازی به اسکن نیست.
3. پوشه‌هایی را که می‌خواهید پشتیبان بگیرید انتخاب کنید.
4. در صورت تمایل **رمزگذاری بارگذاری‌ها** را روشن کنید و عبارت عبور بازیابی بگذارید.

کتابخانه‌های بومی TDLib روی همه پلتفرم‌ها آماده ارائه می‌شوند:
AAR از [`tdlibx/td`](https://github.com/tdlibx/td) از طریق JitPack در Android و
[tdlight](https://github.com/tdlight-team/tdlight-java) در دسکتاپ (Windows،
Linux و macOS روی Apple Silicon)، پس به ابزار ساخت بومی نیازی نیست. ساخت،
کتابخانه بومی مطابق با سیستم میزبان را انتخاب می‌کند، پس هیچ بسته‌ای مجموعه بی‌استفاده ندارد.

### ساخت بسته برنامه دسکتاپ

بسته‌سازی را jpackage انجام می‌دهد و محیط اجرای Android Studio آن را ندارد.
با ویژگی `desktopJavaHome` در فایل سراسری
`~/.gradle/gradle.properties` ساخت را به یک JDK کامل هدایت کنید، سپس:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` فایل `desktop/build/deb/teledrive_<version>_amd64.deb` را می‌سازد.
یک محیط اجرای JVM را با jlink درون خود دارد و وابستگی‌های Debian را اعلام می‌کند، پس
کاربران فقط به `sudo apt install ./teledrive_<version>_amd64.deb` نیاز دارند. libVLC
در Linux همراه بسته نیست و به‌جای آن به‌عنوان وابستگی بسته نصب می‌شود.

`packageAppImage` فایل
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` را از همان پوشه برنامه
می‌سازد و libVLC نصب‌شده روی سیستم ساخت را همراه کتابخانه‌هایی که افزونه‌هایش
نیاز دارند درون خود قرار می‌دهد. این کار
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh)
را اجرا می‌کند که به `patchelf`، `desktop-file-utils`، بسته‌های `libvlc5`، `libvlccore9`،
`vlc-plugin-base` و `vlc-plugin-video-output`،
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) و
[appimagetool](https://github.com/AppImage/appimagetool) نیاز دارد. دو مورد آخر را در
`PATH` بگذارید، یا `-Plinuxdeploy=/path/to/linuxdeploy` و
`-Pappimagetool=/path/to/appimagetool` را بدهید. روی قدیمی‌ترین توزیعی که می‌خواهید
پشتیبانی کنید بسازید، چون کتابخانه‌های همراه حداقل نسخه glibc را تعیین می‌کنند؛ نسخه‌های انتشار
از Ubuntu 22.04 استفاده می‌کنند.

## وارد کردن فایل موجود

فایل‌هایی در یک کانال، گروه یا Saved Messages دارید؟ آن‌ها را به
درایوی که TeleDrive ساخته هدایت (Forward) کنید تا پس از همگام‌سازی بعدی در برنامه
نمایش داده شوند. هدایت روی سرورهای Telegram انجام می‌شود، پس چیزی دوباره بارگیری یا
بارگذاری نمی‌شود و فایل‌ها با هر حجمی در چند ثانیه منتقل می‌شوند.

پیام‌ها را در برنامه Telegram انتخاب کنید، آن‌ها را به کانال TeleDrive هدایت کنید،
سپس در TeleDrive برای بازخوانی صفحه را به پایین بکشید.

درباره فایل‌های هدایت‌شده بدانید:

- فقط پیام‌هایی که **به‌صورت فایل** فرستاده شده‌اند خوانده می‌شوند. عکس یا ویدیویی که
  به روش عادی فرستاده شده، توسط Telegram به پیام رسانه‌ای فشرده شده و نادیده گرفته می‌شود.
  به‌جای آن نسخه فایل اصلی را هدایت کنید.
- **کپشن‌ها جایگزین می‌شوند.** TeleDrive نام، پوشه و
  نشانه‌های هر فایل را در کپشن ذخیره می‌کند، پس اولین تغییر نام، انتقال یا حذف به سطل زباله
  هر متنی را که پیام داشت بازنویسی می‌کند.
- **هیچ checksum ثبت نمی‌شود**، چون فایل هرگز به‌صورت محلی خوانده نمی‌شود. تشخیص تکراری‌ها
  نمی‌تواند فایل‌های هدایت‌شده را تطبیق دهد، پس بارگذاری همان فایل در آینده
  یک نسخه دوم می‌سازد.
- فایل‌ها در ریشه درایو قرار می‌گیرند و رمزگذاری‌نشده می‌مانند، چون از قبل
  همین‌طور ذخیره شده بودند. بعداً آن‌ها را در برنامه به پوشه‌ها منتقل کنید.

## معماری

Kotlin Multiplatform با Clean Architecture و MVVM. قانون وابستگی
`presentation -> domain <- data` است و `core` بین هر دو طرف مشترک است. هیچ نوعی از TDLib
از `core/telegram` بیرون نمی‌رود. تقریباً همه چیز در کد مشترک است؛ هر
پلتفرم فقط چیزی را اضافه می‌کند که دیگری نمی‌تواند مشترک کند، مثل workerها، Keystore،
DPAPI یا انبار کلید فایل دسکتاپ، و پوسته‌های برنامه.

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

فناوری‌ها: Kotlin Multiplatform، Coroutines، Compose Multiplatform، Material 3
Expressive، Koin، Room KMP، DataStore، WorkManager، Paging 3، Media3، Coil،
TDLib و tdlight.

## مدل امنیتی

| لایه | چه چیزی محافظت می‌شود |
| --- | --- |
| روی دستگاه | پایگاه داده TDLib، اطلاعات ورود Telegram و اطلاعات پروکسی ذخیره‌شده با یک کلید تصادفی که سیستم آن را محافظت می‌کند رمزگذاری می‌شوند (Android Keystore، Windows DPAPI، یا کلید فایل محلی در Linux و macOS). تصاویر کوچک به‌طور پیش‌فرض با AES-GCM رمزگذاری می‌شوند. فهرست Room (نام فایل‌ها، ساختار پوشه‌ها، مسیرهای محلی و هش‌ها) یک SQLite بدون رمزگذاری است که با محیط ایزوله برنامه در Android یا مجوزهای حساب کاربری دسکتاپ شما محافظت می‌شود، پس کسی که داده‌های برنامه را کپی کند می‌تواند این فراداده را بخواند. |
| در Telegram | با رمزگذاری روشن، کانال فقط داده رمزگذاری‌شده، نام‌های فایل تصادفی، کپشن‌های رمزگذاری‌شده و درخت پوشه رمزگذاری‌شده دارد. |
| نگهداری کلید | کلیدهای محتوا تصادفی‌اند، با کلید اصلی سیستم محافظت می‌شوند و هرگز بدون محافظت از دستگاه خارج نمی‌شوند. |
| بازیابی | از کلید محتوا در کانال شما پشتیبان گرفته می‌شود و با عبارت عبور شما رمزگذاری می‌شود (PBKDF2، ۶۰۰ هزار تکرار). بازیابی آن روی دستگاه جدید همه چیز را باز می‌کند. |

کسی که بدون کلید شما کانال را بخواند فقط تعداد فایل‌ها، حجم‌ها
و زمان‌ها را می‌فهمد. عبارت عبور راه بازنشانی ندارد و هدف همین است، پس
هنگام ساختن آن یک راهنما بگذارید و عبارت عبور را در راهنما ننویسید.

## نکات مفید

- نام درایو را در TeleDrive تغییر دهید، نه در Telegram. برنامه درایوهای شما را
  از روی نام کانالی که با `TeleDrive` شروع می‌شود و برچسب `#teledrive-storage`
  در توضیحات پیدا می‌کند، پس هر دو را نگه دارید.
- کسانی که درایوی را با آن‌ها به اشتراک می‌گذارید همه چیز آن را می‌بینند، از
  جمله فایل‌های پنهان، بایگانی‌شده و سطل زباله. برای باز کردن فایل‌های
  رمزگذاری‌شده به عبارت عبور شما نیاز دارند.
- فایلی که از سقف حجم هر فایل در Telegram بزرگ‌تر باشد در چند پیام ذخیره می‌شود، پس باز کردن
  آن در برنامه Telegram بخش‌ها را نشان می‌دهد نه کل فایل را. فقط
  TeleDrive آن را دوباره سرهم می‌کند.
- پخش آنلاین فریم‌هایی را که پخش می‌کند بررسی می‌کند، نه کل فایل را. بارگیری
  همه چیز را بررسی می‌کند، پس وقتی سالم بودن مهم‌تر از شروع سریع است از آن استفاده کنید.
- Telegram نمی‌تواند نام فایلی را درون پیام فرستاده‌شده تغییر دهد، پس تغییر نام
  مانیفست کپشن را به‌روز می‌کند، که همان چیزی است که بازسازی می‌خواند.
- TDLib نمی‌تواند یک بارگذاری تکی را ادامه دهد، پس توقف بارگذاری‌ای که در یک پیام جا می‌شود
  آن را از اول شروع می‌کند. بارگذاری چندبخشی از آخرین بخش کامل‌شده ادامه می‌یابد و بارگیری‌ها
  همیشه ادامه پیدا می‌کنند.

## تست

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## مشارکت

گزارش مشکل و pull request پذیرفته می‌شود. قانون وابستگی را حفظ کنید، با سبک
کد اطراف هماهنگ باشید و برای تغییرات در بسته‌های domain یا crypto
در `shared/` تست اضافه کنید.

## مجوز

[Apache License 2.0](../LICENSE).

مجوز TDLib، BSL-1.0 است. پوشش آماده Android (`tdlibx/td`) با Apache-2.0 منتشر شده است.

---

<div align="center">
<sub>TeleDrive یک پروژه مستقل است و وابسته به Telegram یا تأییدشده توسط آن نیست.</sub>
</div>

</div>
