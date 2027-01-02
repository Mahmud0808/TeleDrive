<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · العربية · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

انسخ ملفاتك احتياطيًا وتصفحها باستخدام قناة Telegram خاصة كمساحة تخزين.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#المتطلبات)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#المتطلبات)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#المتطلبات)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#المتطلبات)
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

## المحتويات

- [نبذة](#نبذة) · [الميزات](#الميزات) · [لقطات الشاشة](#لقطات-الشاشة)
- **التثبيت**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [المتطلبات](#المتطلبات) · [البدء](#البدء) · [تجميع تطبيق سطح المكتب](#تجميع-تطبيق-سطح-المكتب)
- [إحضار الملفات الموجودة](#إحضار-الملفات-الموجودة) · [معلومات مفيدة](#معلومات-مفيدة)
- [البنية](#البنية) · [نموذج الأمان](#نموذج-الأمان) · [الاختبار](#الاختبار)
- [المساهمة](#المساهمة) · [الترخيص](#الترخيص)

---

## نبذة

يحفظ TeleDrive ملفاتك في قناة Telegram خاصة على حسابك أنت.
لا يوجد خادم لـ TeleDrive ولا حساب تنشئه لدينا. يحتفظ التطبيق بفهرس
محلي ليبقى التصفح والبحث سريعين ويعملا بلا إنترنت.

قاعدة كود واحدة بـ Compose Multiplatform تُنتج تطبيق Android وتطبيقات سطح المكتب
لـ Windows وLinux x86_64 وmacOS. تتشارك محرك التخزين والتشفير وعمليات النقل
وطبقة الواجهة كاملة، وكلها تتصفح محرك الأقراص نفسه.

## الميزات

- **النسخ الاحتياطي التلقائي**: تُرفع المجلدات المختارة تلقائيًا، مع جداول زمنية وأنماط استثناء، إضافة إلى قواعد Wi-Fi والشحن على Android، ويمكن لكل مجلد الاحتفاظ بكل إصدار من الملف المعدّل أو استبداله
- **بلا حد لحجم الملف**: فيديو بحجم 20 GB هو ملف واحد في التطبيق، مهما كان حد Telegram للرسالة
- **التشفير**: AES-256-GCM اختياري لمحتوى الملفات وأسمائها والتعليقات وشجرة المجلدات، يُفعَّل لكل محرك أقراص على حدة، ولمحركات الأقراص الجديدة مفتاحها وعبارة مرورها الخاصة
- **إدارة الملفات**: مجلدات ومفضلة وعناصر مخفية ومؤرشفة وسلة مهملات وإجراءات جماعية
- **البث**: يُشغَّل الفيديو والصوت مباشرة من Telegram مع إمكانية التقديم والرجوع، بما في ذلك الملفات المشفرة
- **المعاينات**: تُفتح الصور والنصوص ومحتويات ZIP داخل التطبيق، وملفات PDF أيضًا على Android
- **محركات أقراص متعددة**: قنوات منفصلة للملفات الشخصية أو العمل أو الصور على حساب واحد، ولكل منها مجلدات نسخ احتياطي خاصة
- **محركات أقراص مشتركة**: امنح أشخاصًا آخرين الوصول إلى محرك أقراص باسم المستخدم أو المعرّف أو رابط دعوة، للعرض فقط أو للتعديل
- **المشاركة**: تصل الملفات من قائمة المشاركة في Android، ولا تُرفع البيانات المتطابقة مرتين أبدًا
- **عمليات النقل**: قائمة انتظار متوازية مع إيقاف مؤقت واستئناف تصمد بعد إعادة التشغيل
- **الاسترداد**: أعد التثبيت وسجّل الدخول وأدخل عبارة المرور، فيعود محرك الأقراص كاملًا
- **أمان الجهاز**: قفل التطبيق بالبصمة ومنع لقطات الشاشة وذاكرة تخزين مؤقت محلية مشفرة

## لقطات الشاشة

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="الرئيسية"> <img src="../.github/screenshots/2.png" width="24%" alt="الملفات"> <img src="../.github/screenshots/3.png" width="24%" alt="المعرض"> <img src="../.github/screenshots/4.png" width="24%" alt="الإعدادات">
</div>

## التثبيت

### Windows

نزّل `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` من [صفحة الإصدارات](../../../releases) وشغّله.
يُثبَّت لكل مستخدم دون طلب صلاحيات المسؤول، ويضيف اختصارات في قائمة Start وسطح المكتب،
ويمكن إلغاء تثبيته من إعدادات Windows. تُحفظ جلستك وإعداداتك
في `%APPDATA%\TeleDrive` وتبقى بعد إعادة التثبيت.

### Linux (x86_64)

نزّل من [صفحة الإصدارات](../../../releases). كل شيء مضمّن، فلا حاجة
لتثبيت أي شيء آخر.

**AppImage** (معظم التوزيعات من 2022 أو أحدث)

1. نزّل `TeleDrive-<version>-x86_64.AppImage`.
2. اجعله قابلًا للتنفيذ: انقر بزر الماوس الأيمن ← **Properties** ← **Allow executing file as
   program**، أو `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. انقر عليه نقرًا مزدوجًا.

**.deb** (Ubuntu 24.04 أو Debian 13 أو أحدث)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

ثم افتح TeleDrive من قائمة التطبيقات.

تُحفظ جلستك وإعداداتك في `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

نزّل `TeleDrive-<version>.dmg` من [صفحة الإصدارات](../../../releases)، وافتحه
واسحب TeleDrive إلى Applications. هذا الإصدار لـ Apple Silicon فقط، لأن
مكتبة Telegram الأصلية التي يستخدمها TeleDrive ليس لها إصدار لأجهزة Mac بمعالج Intel.

التطبيق غير موقّع بـ Apple Developer ID، لذا يحظره Gatekeeper عند
التشغيل الأول. امسح علامة الحجر مرة واحدة وسيفتح بشكل طبيعي بعد ذلك:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

تُحفظ جلستك وإعداداتك في `~/Library/Application Support/TeleDrive`.

تعمل معاينة الوسائط مباشرة. مثل إصدار Windows، يأتي التطبيق بنسخته
الخاصة من libVLC، فلا حاجة لتثبيت أي شيء آخر. إذا فشل تحميلها،
يُستخدم VLC الموجود في `/Applications` بدلًا منها، وإن فشل ذلك يظل التطبيق
يفتح ويتصفح ويرفع وينزّل، وتلجأ المعاينة إلى فتح الملف في تطبيقك الافتراضي.

### Android

احصل على ملف APK من [صفحة الإصدارات](../../../releases). الإصدارات مقسمة حسب
معمارية المعالج، فاختر ما يناسب جهازك:

| APK | استخدمه عندما |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | معظم الهواتف من السنوات الأخيرة |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | الأجهزة القديمة بمعمارية 32 بت |
| `TeleDrive-<version>-x86_64-release.apk` | المحاكيات بمعمارية 64 بت وأجهزة Chromebook بمعالج x86 |
| `TeleDrive-<version>-x86-release.apk` | x86 بمعمارية 32 بت، نادر خارج المحاكيات القديمة |
| `TeleDrive-<version>-universal-release.apk` | إذا لم تكن متأكدًا، أو تثبّت في مكان غير معتاد |

الإصدار الشامل يحمل كل المعماريات معًا، لذا فضّل إصدارًا محددًا
ما لم تحتج إلى البديل. معظم حجمه هو TDLib، مكتبة Telegram الرسمية
التي بُني عليها التطبيق.

## المتطلبات

- Android 8.0 (API 26) أو أحدث، أو Windows 10+ بنظام 64 بت، أو Linux x86_64، أو macOS على
  Apple Silicon
- حساب Telegram
- بيانات اعتماد Telegram API الخاصة بك، مجانًا من
  [my.telegram.org](https://my.telegram.org) ضمن *API development tools*

للحصول على بيانات الاعتماد: سجّل الدخول في [my.telegram.org](https://my.telegram.org)، وافتح
*API development tools*، واملأ اسم التطبيق والاسم المختصر. أي اسم معقول يفي
بالغرض، ولا تهم المنصة ولا الوصف. تعرض الصفحة بعدها **api_id** و**api_hash**،
وهما ما يطلبه TeleDrive عند التشغيل الأول.

تُدخل API ID وhash أثناء التشغيل، ويُحفظان مشفرين على
الجهاز. لا يُضمَّنان في التطبيق أبدًا، ولا يُكتبان في السجلات، ولا يُرسلان إلى أي مكان
سوى Telegram. ولأنهما لك وحدك وغير مشتركين، لا يُجمع استخدامك أبدًا
مع استخدام غيرك، ولا يمكن أن يؤثر عليك حد الطلبات المفروض على شخص آخر.

## البدء

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

ثم في التطبيق:

1. أدخل API ID وhash.
2. سجّل الدخول، إما برقم الهاتف ورمز الدخول، أو باختيار **تسجيل الدخول برمز
   QR**. إذا كان Telegram مثبتًا على الجهاز نفسه، تعرض خطوة QR زر
   **التأكيد في Telegram** بدلًا من ذلك، فلا حاجة لمسح أي شيء.
3. اختر المجلدات التي تريد نسخها احتياطيًا.
4. يمكنك تفعيل **تشفير الملفات المرفوعة** وتعيين عبارة مرور للاسترداد.

تأتي مكتبات TDLib الأصلية جاهزة على كل المنصات:
AAR من [`tdlibx/td`](https://github.com/tdlibx/td) عبر JitPack على Android و
[tdlight](https://github.com/tdlight-team/tdlight-java) على سطح المكتب (Windows
وLinux وmacOS على Apple Silicon)، فلا حاجة لأدوات بناء أصلية. يختار البناء
المكتبة الأصلية المطابقة للجهاز المضيف، فلا تحمل أي حزمة مجموعة غير مستخدمة.

### تجميع تطبيق سطح المكتب

يتولى jpackage التجميع، ولا تتضمنه بيئة تشغيل Android Studio.
وجّه البناء إلى JDK كامل عبر الخاصية `desktopJavaHome` في ملفك العام
`~/.gradle/gradle.properties`، ثم:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

يُنتج `packageDebUser` الملف `desktop/build/deb/teledrive_<version>_amd64.deb`.
يضمّن بيئة تشغيل JVM عبر jlink ويعلن اعتماديات Debian الخاصة به، فلا يحتاج
المستخدمون إلا إلى `sudo apt install ./teledrive_<version>_amd64.deb`. لا يُضمَّن libVLC
على Linux، بل يُجلب كاعتمادية للحزمة.

يُنتج `packageAppImage` الملف
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` من مجلد التطبيق نفسه
ويضمّن libVLC المثبت على جهاز البناء مع
المكتبات التي تحتاجها إضافاته. يشغّل
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh)،
الذي يحتاج إلى `patchelf` و`desktop-file-utils` وحزم `libvlc5` و`libvlccore9`
و`vlc-plugin-base` و`vlc-plugin-video-output`،
و[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) و
[appimagetool](https://github.com/AppImage/appimagetool). ضع الأخيرين في
`PATH`، أو مرّر `-Plinuxdeploy=/path/to/linuxdeploy` و
`-Pappimagetool=/path/to/appimagetool`. ابنِ على أقدم توزيعة تريد
دعمها، لأن المكتبات المضمّنة تحدد الحد الأدنى لإصدار glibc؛ تستخدم إصدارات النشر
Ubuntu 22.04.

## إحضار الملفات الموجودة

لديك ملفات بالفعل في قناة أو مجموعة أو في الرسائل المحفوظة؟ أعد توجيهها
إلى محرك الأقراص الذي أنشأه TeleDrive وستظهر في التطبيق بعد المزامنة
التالية. تتم إعادة التوجيه على خوادم Telegram، فلا يُنزَّل شيء ولا
يُرفع مجددًا، وتنتقل الملفات بأي حجم في ثوانٍ.

حدد الرسائل في تطبيق Telegram، وأعد توجيهها إلى قناة TeleDrive،
ثم اسحب للتحديث في TeleDrive.

ما يمكن توقعه للملفات المعاد توجيهها:

- تُلتقط فقط الرسائل المرسلة **كملفات**. الصورة أو الفيديو المرسل
  بالطريقة العادية ضغطه Telegram إلى رسالة وسائط، ويتم تخطي هذه الرسائل.
  أعد توجيه نسخة الملف الأصلية بدلًا من ذلك.
- **تُستبدل التعليقات.** يحفظ TeleDrive اسم كل ملف ومجلده
  وعلاماته في التعليق، لذا فإن أول إعادة تسمية أو نقل أو حذف إلى سلة المهملات يستبدل أي
  نص كانت تحمله الرسالة.
- **لا يُسجَّل مجموع تحقق**، لأن الملف لا يُقرأ محليًا أبدًا. لا يمكن لكشف التكرار
  مطابقة الملفات المعاد توجيهها، لذا فإن رفع الملف نفسه لاحقًا
  يُنشئ نسخة ثانية.
- تصل الملفات إلى جذر محرك الأقراص وتبقى دون تشفير، لأنها كانت
  محفوظة بهذا الشكل أصلًا. انقلها إلى مجلدات في التطبيق بعد ذلك.

## البنية

Kotlin Multiplatform مع Clean Architecture وMVVM. قاعدة الاعتمادية هي
`presentation -> domain <- data`، مع `core` مشترك بين الجانبين. لا يخرج أي نوع من TDLib
من `core/telegram`. يوجد كل شيء تقريبًا في الكود المشترك؛ ولا تضيف كل
منصة إلا ما لا يمكن للأخرى مشاركته، مثل workers وKeystore وDPAPI ومخزن مفاتيح الملفات
على سطح المكتب، وأغلفة التطبيقات.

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

التقنيات: Kotlin Multiplatform وCoroutines وCompose Multiplatform وMaterial 3
Expressive وKoin وRoom KMP وDataStore وWorkManager وPaging 3 وMedia3 وCoil
وTDLib وtdlight.

## نموذج الأمان

| الطبقة | ما الذي تتم حمايته |
| --- | --- |
| على الجهاز | قاعدة بيانات TDLib وبيانات اعتماد Telegram وبيانات اعتماد البروكسي المحفوظة مشفرة بمفتاح عشوائي يغلّفه النظام (Android Keystore أو Windows DPAPI أو مفتاح ملف محلي على Linux وmacOS). الصور المصغرة مشفرة بـ AES-GCM افتراضيًا. فهرس Room (أسماء الملفات وبنية المجلدات والمسارات المحلية والتجزئات) هو SQLite غير مشفر، تحميه بيئة Android المعزولة للتطبيق أو صلاحيات حسابك على سطح المكتب، لذا يمكن لمن ينسخ بيانات التطبيق قراءة هذه البيانات الوصفية. |
| في Telegram | عند تفعيل التشفير، لا تحتوي القناة إلا على بيانات مشفرة وأسماء ملفات عشوائية وتعليقات مشفرة وشجرة مجلدات مشفرة. |
| حفظ المفاتيح | مفاتيح المحتوى عشوائية، يغلّفها المفتاح الرئيسي للنظام، ولا تغادر الجهاز دون تغليف أبدًا. |
| الاسترداد | يُنسخ مفتاح المحتوى احتياطيًا إلى قناتك، مشفرًا بعبارة المرور (PBKDF2، 600 ألف تكرار). استعادته على جهاز جديد تفتح كل شيء. |

من يقرأ القناة دون مفتاحك لا يعرف إلا عدد الملفات وأحجامها
وتواريخها. لا توجد طريقة لإعادة تعيين عبارة المرور، وهذا هو المقصود، لذا
عيّن تلميحًا عند إنشائها ولا تضع عبارة المرور في التلميح.

## معلومات مفيدة

- أعد تسمية محرك الأقراص من TeleDrive لا من Telegram. يعثر التطبيق على محركات
  أقراصك من خلال اسم قناة يبدأ بـ `TeleDrive` والوسم `#teledrive-storage` في
  الوصف، لذا أبقِ على كليهما.
- من تشارك معهم محرك أقراص يرون كل ما فيه، بما في ذلك الملفات المخفية والمؤرشفة
  والموجودة في المهملات. ويحتاجون إلى عبارة المرور لفتح الملفات المشفرة.
- الملف الذي يتجاوز حد Telegram للملف الواحد يُحفظ في عدة رسائل، لذا فإن فتحه
  في تطبيق Telegram يعرض الأجزاء لا الملف كاملًا. TeleDrive وحده
  يعيد تجميعه.
- يتحقق البث من الإطارات التي يشغّلها، لا من الملف كله. التنزيل
  يتحقق من كل شيء، فاستخدمه عندما تكون السلامة أهم من سرعة البدء.
- لا يستطيع Telegram إعادة تسمية ملف داخل رسالة مرسلة، لذا تحدّث إعادة التسمية
  بيان التعليق، وهو ما تقرؤه إعادة البناء.
- لا تستطيع TDLib استئناف رفع واحد، لذا فإن الإيقاف المؤقت لرفع يتسع في رسالة واحدة
  يعيده من البداية. الرفع المقسّم يُستأنف من آخر جزء مكتمل، والتنزيلات
  تُستأنف دائمًا.

## الاختبار

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## المساهمة

البلاغات وطلبات الدمج مرحّب بها. حافظ على قاعدة الاعتمادية، والتزم بأسلوب
الكود المحيط، وأضف اختبارات للتغييرات في حزم domain أو crypto
ضمن `shared/`.

## الترخيص

[Apache License 2.0](../LICENSE).

TDLib مرخصة بـ BSL-1.0. غلاف Android الجاهز (`tdlibx/td`) مرخص بـ Apache-2.0.

---

<div align="center">
<sub>TeleDrive مشروع مستقل، غير تابع لـ Telegram ولا معتمد منه.</sub>
</div>

</div>
