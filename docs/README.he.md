<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · עברית · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

גיבוי ועיון בקבצים שלך, עם ערוץ Telegram פרטי בתור אחסון.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#דרישות)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#דרישות)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#דרישות)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#דרישות)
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

## תוכן

- [אודות](#אודות) · [תכונות](#תכונות) · [צילומי מסך](#צילומי-מסך)
- **התקנה**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [דרישות](#דרישות) · [תחילת עבודה](#תחילת-עבודה) · [אריזת אפליקציית המחשב](#אריזת-אפליקציית-המחשב)
- [הוספת קבצים קיימים](#הוספת-קבצים-קיימים) · [כדאי לדעת](#כדאי-לדעת)
- [ארכיטקטורה](#ארכיטקטורה) · [מודל אבטחה](#מודל-אבטחה) · [בדיקות](#בדיקות)
- [תרומה לפרויקט](#תרומה-לפרויקט) · [רישיון](#רישיון)

---

## אודות

TeleDrive שומר את הקבצים שלך בערוץ Telegram פרטי בחשבון שלך.
אין שרת TeleDrive ואין צורך ליצור אצלנו חשבון. האפליקציה שומרת
אינדקס מקומי, כך שהעיון והחיפוש נשארים מהירים ועובדים גם במצב לא מקוון.

בסיס קוד אחד של Compose Multiplatform מפיק את אפליקציית Android ואת אפליקציות
המחשב ל-Windows, ל-Linux x86_64 ול-macOS. כולן חולקות את מנוע האחסון, ההצפנה,
ההעברות וכל שכבת הממשק, וכולן מציגות את אותו כונן.

## תכונות

- **גיבוי אוטומטי**: התיקיות שנבחרו עולות מעצמן, עם תזמונים ותבניות החרגה, ועם כללי Wi-Fi וטעינה ב-Android, וכל תיקייה יכולה לשמור כל גרסה של קובץ שהשתנה או להחליף אותו
- **ללא מגבלת גודל קובץ**: סרטון של 20 GB הוא קובץ אחד באפליקציה, לא משנה מה המגבלה של Telegram להודעה
- **הצפנה**: AES-256-GCM אופציונלי לתוכן הקבצים, לשמות, לכיתובים ולעץ התיקיות, מופעל לכל כונן בנפרד, ולכוננים חדשים יש מפתח וביטוי סיסמה משלהם
- **ניהול קבצים**: תיקיות, מועדפים, פריטים מוסתרים ופריטים בארכיון, אשפה ופעולות על כמה פריטים יחד
- **הזרמה**: וידאו ושמע מתנגנים ישירות מ-Telegram עם אפשרות לדלג, כולל קבצים מוצפנים
- **תצוגה מקדימה**: תמונות, טקסט ותוכן של קובצי ZIP נפתחים בתוך האפליקציה, וב-Android גם קובצי PDF
- **כמה כוננים**: ערוצים נפרדים לשימוש אישי, לעבודה או לתמונות בחשבון אחד, וכל אחד מגבה את התיקיות שלו
- **כוננים משותפים**: אפשר לתת לאנשים אחרים גישה לכונן לפי שם משתמש, מזהה או קישור הזמנה, לצפייה בלבד או לעריכה
- **שיתוף**: קבצים מגיעים מתפריט השיתוף של Android, ותוכן זהה אף פעם לא עולה פעמיים
- **העברות**: תור מקבילי עם השהיה והמשך ששורד הפעלה מחדש
- **שחזור**: מתקינים מחדש, מתחברים, מזינים את ביטוי הסיסמה, וכל הכונן חוזר
- **אבטחת המכשיר**: נעילת אפליקציה ביומטרית, חסימת צילומי מסך ומטמון מקומי מוצפן

## צילומי מסך

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="בית"> <img src="../.github/screenshots/2.png" width="24%" alt="קבצים"> <img src="../.github/screenshots/3.png" width="24%" alt="גלריה"> <img src="../.github/screenshots/4.png" width="24%" alt="הגדרות">
</div>

## התקנה

### Windows

הורד את `TeleDrive-<version>.msi` (או `TeleDrive-<version>.exe`) מ[דף
הגרסאות](../../../releases) והפעל אותו. ההתקנה היא למשתמש הנוכחי בלבד ולא דורשת
הרשאות מנהל, מוסיפה קיצורי דרך לתפריט התחל ולשולחן העבודה, וההסרה נעשית מהגדרות
Windows. ההתחברות וההגדרות שלך נמצאות ב-`%APPDATA%\TeleDrive` ונשמרות גם אחרי
התקנה מחדש.

### Linux (x86_64)

הורד מ[דף הגרסאות](../../../releases). הכול כלול, כך שאין צורך להתקין
שום דבר נוסף.

**AppImage** (רוב ההפצות מ-2022 ואילך)

1. הורד את `TeleDrive-<version>-x86_64.AppImage`.
2. הפוך אותו לקובץ הפעלה: לחיצה ימנית, **Properties**, ואז **Allow executing file as
   program**, או `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. לחץ עליו לחיצה כפולה.

**.deb** (Ubuntu 24.04, Debian 13 ואילך)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

אחר כך פתח את TeleDrive מתפריט האפליקציות.

ההתחברות וההגדרות שלך נמצאות ב-`~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

הורד את `TeleDrive-<version>.dmg` מ[דף הגרסאות](../../../releases), פתח אותו
וגרור את TeleDrive אל Applications. הגרסה מיועדת ל-Apple Silicon בלבד, כי לספרייה
המקורית של Telegram שבה TeleDrive משתמש אין גרסה למחשבי Mac עם Intel.

האפליקציה לא חתומה ב-Apple Developer ID, ולכן Gatekeeper חוסם אותה בהפעלה
הראשונה. הסר את סימון ההסגר פעם אחת, ומאז היא תיפתח כרגיל:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

ההתחברות וההגדרות שלך נמצאות ב-`~/Library/Application Support/TeleDrive`.

התצוגה המקדימה של מדיה עובדת מיד. כמו בגרסת Windows, האפליקציה מגיעה עם
עותק משלה של libVLC, כך שאין צורך להתקין שום דבר נוסף. אם הוא לא נטען, נעשה
שימוש ב-VLC שנמצא ב-`/Applications`, ואם גם זה לא אפשרי, האפליקציה עדיין נפתחת,
מציגה, מעלה ומורידה קבצים, והתצוגה המקדימה פותחת את הקובץ באפליקציית ברירת
המחדל שלך.

### Android

הורד קובץ APK מ[דף הגרסאות](../../../releases). הגרסאות מחולקות לפי
ארכיטקטורת המעבד, אז בחר את זו שמתאימה למכשיר שלך:

| APK | מתי להשתמש |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | כמעט כל טלפון מהשנים האחרונות |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | מכשירי 32 ביט ישנים יותר |
| `TeleDrive-<version>-x86_64-release.apk` | אמולטורים של 64 ביט ומכשירי Chromebook עם x86 |
| `TeleDrive-<version>-x86-release.apk` | x86 של 32 ביט, נדיר מחוץ לאמולטורים ישנים |
| `TeleDrive-<version>-universal-release.apk` | כשלא בטוחים, או בהתקנה על מכשיר לא שגרתי |

גרסת universal כוללת את כל הארכיטקטורות יחד, אז עדיף לבחור גרסה ספציפית
אלא אם צריך את האפשרות הכללית. רוב הנפח הוא TDLib, הספרייה הרשמית של Telegram
שעליה האפליקציה בנויה.

## דרישות

- Android 8.0 (API 26) ואילך, Windows 10+ בגרסת 64 ביט, Linux x86_64, או macOS על
  Apple Silicon
- חשבון Telegram
- פרטי Telegram API משלך, בחינם מ-[my.telegram.org](https://my.telegram.org)
  תחת *API development tools*

כדי לקבל את הפרטים: התחבר ב-[my.telegram.org](https://my.telegram.org), פתח את
*API development tools*, ומלא שם אפליקציה ושם קצר. כל שם סביר מתאים, והפלטפורמה
והתיאור לא משנים. הדף יציג **api_id** ו-**api_hash**, ואלה הפרטים ש-TeleDrive
מבקש בהפעלה הראשונה.

את ה-API ID ואת ה-hash מזינים בזמן ההפעלה, והם נשמרים מוצפנים במכשיר. הם אף פעם
לא נכללים באפליקציה, לא נכתבים ליומנים ולא נשלחים לשום מקום מלבד Telegram. מכיוון
שהם שלך ולא משותפים, השימוש שלך לא מתערבב עם זה של אחרים, והגבלת קצב של מישהו
אחר לא יכולה להשפיע עליך.

## תחילת עבודה

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

ואז באפליקציה:

1. הזן את ה-API ID ואת ה-hash.
2. התחבר עם מספר טלפון וקוד התחברות, או בחר **התחברות עם קוד QR**. אם Telegram
   מותקן באותו מכשיר, בשלב ה-QR מופיע במקום זאת הכפתור **אשר ב־Telegram**,
   כך שאין צורך לסרוק.
3. בחר את התיקיות לגיבוי.
4. אם רוצים, הפעל **הצפנת העלאות** והגדר סיסמת שחזור.

הספריות המקוריות של TDLib מגיעות מוכנות לכל פלטפורמה: ה-AAR של
[`tdlibx/td`](https://github.com/tdlibx/td) דרך JitPack ב-Android,
ו-[tdlight](https://github.com/tdlight-team/tdlight-java) במחשב (Windows, Linux
ו-macOS על Apple Silicon), כך שאין צורך בכלי בנייה לקוד מקורי. הבנייה בוחרת את
הספרייה שמתאימה למחשב, ולכן חבילה אף פעם לא כוללת ספריות מיותרות.

### אריזת אפליקציית המחשב

האריזה נעשית עם jpackage, וסביבת הריצה של Android Studio לא כוללת אותו.
הפנה את הבנייה אל JDK מלא עם המאפיין `desktopJavaHome` בקובץ הגלובלי
`~/.gradle/gradle.properties`, ואז:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer as .exe
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` יוצר את `desktop/build/deb/teledrive_<version>_amd64.deb`. הוא
כולל סביבת JVM דרך jlink ומצהיר על התלויות שלו ב-Debian, כך שמשתמשי הקצה צריכים
רק `sudo apt install ./teledrive_<version>_amd64.deb`. ב-Linux הספרייה libVLC לא
נכללת בחבילה, אלא מותקנת כתלות של החבילה.

`packageAppImage` יוצר את
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` מאותה תיקיית אפליקציה,
וכולל את libVLC שמותקן במחשב הבנייה יחד עם הספריות שהתוספים שלו צריכים. הוא מריץ את
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh),
שדורש את `patchelf`, את `desktop-file-utils`, את החבילות `libvlc5`, `libvlccore9`,
`vlc-plugin-base` ו-`vlc-plugin-video-output`, את
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) ואת
[appimagetool](https://github.com/AppImage/appimagetool). הוסף את שני האחרונים
ל-`PATH`, או העבר `-Plinuxdeploy=/path/to/linuxdeploy`
ו-`-Pappimagetool=/path/to/appimagetool`. כדאי לבנות על ההפצה הישנה ביותר שרוצים
לתמוך בה, כי הספריות הכלולות קובעות את גרסת glibc המינימלית. גרסאות ההפצה נבנות
על Ubuntu 22.04.

## הוספת קבצים קיימים

כבר יש לך קבצים בערוץ, בקבוצה או ב-Saved Messages? העבר אותם לכונן
ש-TeleDrive יצר, והם יופיעו באפליקציה אחרי הסנכרון הבא. ההעברה מתבצעת בשרתים
של Telegram, כך ששום דבר לא יורד או עולה מחדש, וקבצים בכל גודל עוברים תוך שניות.

בחר את ההודעות באפליקציית Telegram, העבר אותן לערוץ TeleDrive שלך, ואז משוך
לרענון ב-TeleDrive.

מה קורה עם קבצים שהועברו:

- רק הודעות שנשלחו **כמסמכים** נקלטות. תמונה או סרטון שנשלחו בדרך הרגילה נדחסו
  על ידי Telegram להודעת מדיה, ועליהם מדלגים. העבר במקום זאת את הקובץ המקורי.
- **הכיתובים מוחלפים.** TeleDrive שומר בכיתוב את השם, התיקייה והסימונים של כל
  קובץ, ולכן שינוי השם, ההעברה או המחיקה לאשפה הראשונים מחליפים כל טקסט שהיה
  בהודעה.
- **לא נשמר סכום ביקורת**, כי הקובץ אף פעם לא נקרא במכשיר. זיהוי הכפילויות לא
  יכול להתאים קבצים שהועברו, ולכן העלאה של אותו קובץ בהמשך יוצרת עותק שני.
- הקבצים מגיעים לתיקיית השורש של הכונן ונשארים לא מוצפנים, כי כך הם כבר נשמרו.
  אפשר להעביר אותם לתיקיות באפליקציה אחר כך.

## ארכיטקטורה

Kotlin Multiplatform עם Clean Architecture ו-MVVM. כלל התלויות הוא
`presentation -> domain <- data`, ו-`core` משותף לשני הצדדים. אף טיפוס של TDLib
לא יוצא מ-`core/telegram`. כמעט הכול נמצא בקוד המשותף, וכל פלטפורמה מוסיפה רק מה
שאי אפשר לשתף, כמו workers, ה-Keystore, DPAPI או מאגר קובץ המפתח במחשב, ומעטפת
האפליקציה.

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

טכנולוגיות: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib ו-tdlight.

## מודל אבטחה

| שכבה | מה מוגן |
| --- | --- |
| במכשיר | מסד הנתונים של TDLib, פרטי ההתחברות של Telegram ופרטי הפרוקסי השמורים נחתמים במפתח אקראי שעטוף על ידי הפלטפורמה (Android Keystore, Windows DPAPI, או קובץ מפתח מקומי ב-Linux וב-macOS). תמונות ממוזערות מוצפנות ב-AES-GCM כברירת מחדל. האינדקס של Room (שמות קבצים, מבנה תיקיות, נתיבים מקומיים וגיבובים) הוא SQLite לא מוצפן, שמוגן על ידי ארגז החול של Android או הרשאות החשבון שלך במחשב, ולכן מי שמעתיק את נתוני האפליקציה יכול לקרוא את המידע הזה. |
| ב-Telegram | כשההצפנה פועלת, הערוץ מכיל רק תוכן חתום, שמות קבצים אקראיים, כיתובים מוצפנים ועץ תיקיות מוצפן. |
| שמירת המפתחות | מפתחות התוכן אקראיים, עטופים במפתח הראשי של הפלטפורמה, ואף פעם לא יוצאים מהמכשיר ללא עטיפה. |
| שחזור | מפתח התוכן מגובה בערוץ שלך, חתום בביטוי הסיסמה שלך (PBKDF2, 600 אלף איטרציות). שחזור שלו במכשיר חדש פותח הכול. |

מי שקורא את הערוץ בלי המפתח שלך מגלה רק את מספר הקבצים, הגדלים והזמנים.
אין דרך לאפס את ביטוי הסיסמה, וזו בדיוק המטרה, אז הגדר רמז כשאתה יוצר אותו ואל
תכתוב את ביטוי הסיסמה בתוך הרמז.

## כדאי לדעת

- את שם הכונן כדאי לשנות ב-TeleDrive ולא ב-Telegram. האפליקציה מוצאת את הכוננים
  לפי שם ערוץ שמתחיל ב-`TeleDrive` ולפי התג `#teledrive-storage` בתיאור, ולכן
  צריך להשאיר את שניהם.
- אנשים ששיתפת איתם כונן רואים את כל מה שיש בו, כולל קבצים מוסתרים, קבצים
  בארכיון וקבצים באשפה. כדי לפתוח קבצים מוצפנים הם צריכים את ביטוי הסיסמה שלך.
- קובץ שעובר את המגבלה של Telegram לקובץ נשמר בכמה הודעות, ולכן פתיחה שלו
  באפליקציית Telegram מציגה את החלקים ולא את הקובץ השלם. רק TeleDrive מחבר אותו
  בחזרה.
- הזרמה מאמתת את הקטעים שהיא מנגנת, לא את כל הקובץ. הורדה מאמתת הכול, אז כדאי
  להשתמש בה כשהשלמות חשובה יותר מהתחלה מהירה.
- Telegram לא יכול לשנות שם של מסמך בתוך הודעה שנשלחה, ולכן שינוי שם מעדכן את
  המניפסט שבכיתוב, וממנו קוראת הבנייה מחדש.
- TDLib לא יכול להמשיך העלאה בודדת, ולכן השהיה של העלאה שנכנסת בהודעה אחת מתחילה
  אותה מחדש. העלאה מפוצלת ממשיכה מהחלק האחרון שהושלם, והורדות תמיד ממשיכות.

## בדיקות

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## תרומה לפרויקט

דיווחים על בעיות ו-pull requests יתקבלו בברכה. שמור על כלל התלויות, התאם לסגנון
הקוד שמסביב, והוסף בדיקות לשינויים בחבילות domain או crypto של `shared/`.

## רישיון

[Apache License 2.0](../LICENSE).

TDLib מופץ ברישיון BSL-1.0. העטיפה המוכנה ל-Android (`tdlibx/td`) מופצת ברישיון Apache-2.0.

---

<div align="center">
<sub>TeleDrive הוא פרויקט עצמאי, שאינו קשור ל-Telegram ואינו מאושר על ידה.</sub>
</div>

</div>
