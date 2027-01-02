<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · हिन्दी · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive आइकन">

# TeleDrive

एक प्राइवेट Telegram चैनल को स्टोरेज बनाकर अपनी फ़ाइलों का बैकअप लें और उन्हें ब्राउज़ करें।

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#ज़रूरतें)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#ज़रूरतें)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#ज़रूरतें)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#ज़रूरतें)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## सामग्री

- [परिचय](#परिचय) · [फ़ीचर](#फ़ीचर) · [स्क्रीनशॉट](#स्क्रीनशॉट)
- **इंस्टॉल करें**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [ज़रूरतें](#ज़रूरतें) · [शुरुआत करें](#शुरुआत-करें) · [डेस्कटॉप ऐप पैकेज करना](#डेस्कटॉप-ऐप-पैकेज-करना)
- [मौजूदा फ़ाइलें लाना](#मौजूदा-फ़ाइलें-लाना) · [जानने लायक बातें](#जानने-लायक-बातें)
- [आर्किटेक्चर](#आर्किटेक्चर) · [सुरक्षा मॉडल](#सुरक्षा-मॉडल) · [टेस्टिंग](#टेस्टिंग)
- [योगदान](#योगदान) · [लाइसेंस](#लाइसेंस)

---

## परिचय

TeleDrive आपकी फ़ाइलें आपके अपने अकाउंट के एक प्राइवेट Telegram चैनल में रखता है।
कोई TeleDrive सर्वर नहीं है और हमारे पास कोई अकाउंट बनाने की ज़रूरत नहीं है। ऐप एक
लोकल इंडेक्स रखता है, ताकि ब्राउज़िंग और खोज तेज़ रहें और ऑफ़लाइन भी काम करें।

एक ही Compose Multiplatform कोडबेस से Android ऐप और Windows, Linux x86_64 और
macOS डेस्कटॉप ऐप बनते हैं। इनमें स्टोरेज इंजन, एन्क्रिप्शन, ट्रांसफ़र और पूरी UI
लेयर साझा है, और ये सभी एक ही ड्राइव ब्राउज़ करते हैं।

## फ़ीचर

- **ऑटोमैटिक बैकअप**: चुने गए फ़ोल्डर अपने-आप अपलोड होते हैं, शेड्यूल और बाहर रखने के पैटर्न के साथ, Android पर Wi-Fi और चार्जिंग के नियमों के साथ भी, और हर फ़ोल्डर बदली गई फ़ाइल का हर वर्शन रख सकता है या उसे बदल सकता है
- **फ़ाइल साइज़ की कोई सीमा नहीं**: 20 GB का वीडियो ऐप में एक ही फ़ाइल है, Telegram की प्रति मैसेज सीमा चाहे जो हो
- **एन्क्रिप्शन**: फ़ाइल के कंटेंट, नाम, कैप्शन और फ़ोल्डर ट्री के लिए AES-256-GCM, जिसे हर ड्राइव के लिए अलग से चालू कर सकते हैं, नई ड्राइव की अपनी की और पासफ़्रेज़ के साथ
- **फ़ाइल मैनेजमेंट**: फ़ोल्डर, पसंदीदा, छिपे और आर्काइव किए गए आइटम, ट्रैश और कई आइटम पर एक साथ काम
- **स्ट्रीमिंग**: वीडियो और ऑडियो सीधे Telegram से चलते हैं, आगे-पीछे भी कर सकते हैं, एन्क्रिप्टेड फ़ाइलें भी
- **प्रीव्यू**: इमेज, टेक्स्ट और ZIP की सामग्री ऐप में ही खुलती है, और Android पर PDF भी
- **कई ड्राइव**: एक ही अकाउंट पर निजी, काम या फ़ोटो के लिए अलग चैनल, हर एक अपने फ़ोल्डरों का बैकअप लेता है
- **शेयर की गई ड्राइव**: यूज़रनेम, यूज़र ID या आमंत्रण लिंक से दूसरों को किसी ड्राइव का ऐक्सेस दें, सिर्फ़ देखने के लिए या एडिट करने के लिए
- **शेयरिंग**: फ़ाइलें Android के शेयर मेन्यू से आती हैं, और एक जैसे बाइट कभी दो बार अपलोड नहीं होते
- **ट्रांसफ़र**: रोकने और फिर शुरू करने वाली पैरेलल कतार, जो रीबूट के बाद भी बनी रहती है
- **रिकवरी**: दोबारा इंस्टॉल करें, साइन इन करें, अपना पासफ़्रेज़ डालें, और पूरी ड्राइव वापस आ जाती है
- **डिवाइस सुरक्षा**: बायोमेट्रिक ऐप लॉक, स्क्रीनशॉट ब्लॉकिंग और एन्क्रिप्टेड लोकल कैश

## स्क्रीनशॉट

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="होम"> <img src="../.github/screenshots/2.png" width="24%" alt="फ़ाइलें"> <img src="../.github/screenshots/3.png" width="24%" alt="गैलरी"> <img src="../.github/screenshots/4.png" width="24%" alt="सेटिंग्स">
</div>

## इंस्टॉल करें

### Windows

[रिलीज़ पेज](../../../releases) से `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` डाउनलोड करें और उसे
चलाएं। यह एडमिन प्रॉम्प्ट के बिना मौजूदा यूज़र के लिए इंस्टॉल होता है, Start मेन्यू और
डेस्कटॉप पर शॉर्टकट जोड़ता है, और Windows Settings से अनइंस्टॉल होता है। आपका सेशन
और सेटिंग्स `%APPDATA%\TeleDrive` में रहती हैं और दोबारा इंस्टॉल करने पर भी बनी
रहती हैं।

### Linux (x86_64)

[रिलीज़ पेज](../../../releases) से डाउनलोड करें। सब कुछ शामिल है, इसलिए और कुछ
इंस्टॉल करने की ज़रूरत नहीं है।

**AppImage** (2022 या उसके बाद के ज़्यादातर डिस्ट्रो)

1. `TeleDrive-<version>-x86_64.AppImage` डाउनलोड करें।
2. इसे एक्ज़ीक्यूटेबल बनाएं: राइट-क्लिक → **Properties** → **Allow executing file as
   program**, या `chmod +x TeleDrive-<version>-x86_64.AppImage`।
3. इस पर डबल-क्लिक करें।

**.deb** (Ubuntu 24.04, Debian 13 या नया)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

फिर ऐप्लिकेशन मेन्यू से TeleDrive खोलें।

आपका सेशन और सेटिंग्स `~/.local/share/TeleDrive` में रहती हैं।

### macOS (Apple Silicon)

[रिलीज़ पेज](../../../releases) से `TeleDrive-<version>.dmg` डाउनलोड करें, उसे
खोलें और TeleDrive को Applications में खींचें। यह बिल्ड सिर्फ़ Apple Silicon के लिए है,
क्योंकि TeleDrive जिस Telegram नेटिव लाइब्रेरी का इस्तेमाल करता है उसका Intel Mac
बिल्ड नहीं है।

ऐप Apple Developer ID से साइन नहीं है, इसलिए पहली बार खोलने पर Gatekeeper इसे
ब्लॉक कर देता है। एक बार क्वारंटीन फ़्लैग हटा दें, उसके बाद यह सामान्य रूप से खुलेगा:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

आपका सेशन और सेटिंग्स `~/Library/Application Support/TeleDrive` में रहती हैं।

मीडिया प्रीव्यू बिना किसी सेटअप के काम करता है। Windows बिल्ड की तरह, ऐप libVLC
की अपनी कॉपी साथ लाता है, इसलिए और कुछ इंस्टॉल करने की ज़रूरत नहीं है। अगर यह कभी
लोड नहीं होता, तो `/Applications` में मौजूद VLC इस्तेमाल होता है, और वह भी न हो तो
ऐप फिर भी खुलता है, ब्राउज़ करता है, अपलोड और डाउनलोड करता है, और प्रीव्यू की जगह
फ़ाइल आपके डिफ़ॉल्ट ऐप्लिकेशन में खुलती है।

### Android

[रिलीज़ पेज](../../../releases) से APK लें। बिल्ड CPU आर्किटेक्चर के हिसाब से
अलग-अलग हैं, इसलिए अपने डिवाइस से मेल खाने वाला चुनें:

| APK | कब इस्तेमाल करें |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | पिछले कई सालों के लगभग हर फ़ोन के लिए |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | पुराने 32-बिट डिवाइस |
| `TeleDrive-<version>-x86_64-release.apk` | 64-बिट एमुलेटर और x86 Chromebook |
| `TeleDrive-<version>-x86-release.apk` | 32-बिट x86, पुराने एमुलेटर के अलावा बहुत कम |
| `TeleDrive-<version>-universal-release.apk` | जब आपको पक्का न पता हो, या किसी असामान्य जगह साइडलोड कर रहे हों |

यूनिवर्सल बिल्ड में सभी आर्किटेक्चर एक साथ होते हैं, इसलिए जब तक फ़ॉलबैक की ज़रूरत न
हो, खास बिल्ड ही चुनें। उस साइज़ का ज़्यादातर हिस्सा TDLib है, वह ऑफ़िशियल Telegram
लाइब्रेरी जिस पर ऐप बना है।

## ज़रूरतें

- Android 8.0 (API 26) या नया, 64-बिट Windows 10+, Linux x86_64, या Apple Silicon
  वाला macOS
- एक Telegram अकाउंट
- आपके अपने Telegram API क्रेडेंशियल, जो [my.telegram.org](https://my.telegram.org)
  पर *API development tools* में मुफ़्त मिलते हैं

क्रेडेंशियल पाने के लिए: [my.telegram.org](https://my.telegram.org) पर साइन इन करें,
*API development tools* खोलें, और ऐप का नाम और छोटा नाम भरें। कुछ भी समझदार नाम
चलेगा, और प्लेटफ़ॉर्म और विवरण से फ़र्क नहीं पड़ता। फिर पेज पर एक **api_id** और एक
**api_hash** दिखता है, और पहली बार खोलने पर TeleDrive यही मांगता है।

API ID और hash आप ऐप चलाते समय डालते हैं, और ये डिवाइस पर एन्क्रिप्ट होकर सेव
होते हैं। इन्हें कभी ऐप में शामिल नहीं किया जाता, लॉग में नहीं लिखा जाता, और Telegram
के अलावा कहीं नहीं भेजा जाता। ये साझा नहीं बल्कि आपके अपने हैं, इसलिए आपका इस्तेमाल
कभी किसी और के साथ नहीं जुड़ता, और किसी और पर लगी रेट लिमिट आप पर असर नहीं डाल
सकती।

## शुरुआत करें

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

फिर ऐप में:

1. अपना API ID और hash डालें।
2. साइन इन करें, या तो फ़ोन नंबर और लॉगिन कोड से, या **QR कोड से साइन इन करें**
   चुनकर। अगर उसी डिवाइस पर Telegram इंस्टॉल है, तो QR चरण में इसकी जगह **Telegram
   में पुष्टि करें** बटन मिलता है, इसलिए कुछ स्कैन करने की ज़रूरत नहीं होती।
3. बैकअप के लिए फ़ोल्डर चुनें।
4. चाहें तो **अपलोड एन्क्रिप्ट करें** चालू करें और रिकवरी पासफ़्रेज़ सेट करें।

TDLib नेटिव लाइब्रेरी हर प्लेटफ़ॉर्म के लिए पहले से बनी आती हैं: Android पर JitPack
के ज़रिए [`tdlibx/td`](https://github.com/tdlibx/td) AAR और डेस्कटॉप (Windows,
Linux और Apple Silicon macOS) पर [tdlight](https://github.com/tdlight-team/tdlight-java),
इसलिए किसी नेटिव टूलचेन की ज़रूरत नहीं है। बिल्ड होस्ट से मेल खाने वाली नेटिव लाइब्रेरी
चुनता है, इसलिए किसी पैकेज में बेकार सेट नहीं जाता।

### डेस्कटॉप ऐप पैकेज करना

पैकेजिंग jpackage करता है, और Android Studio रनटाइम में यह शामिल नहीं होता। अपनी
ग्लोबल `~/.gradle/gradle.properties` में `desktopJavaHome` प्रॉपर्टी से बिल्ड को
पूरे JDK की ओर पॉइंट करें, फिर:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` से `desktop/build/deb/teledrive_<version>_amd64.deb` बनता है। यह
jlink के ज़रिए JVM रनटाइम शामिल करता है और अपनी Debian डिपेंडेंसी घोषित करता है,
इसलिए यूज़र्स को सिर्फ़ `sudo apt install ./teledrive_<version>_amd64.deb` चलाना होता
है। Linux पर libVLC बंडल नहीं होता, इसकी जगह यह पैकेज डिपेंडेंसी के रूप में आता है।

`packageAppImage` उसी ऐप फ़ोल्डर से
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` बनाता है और बिल्ड
मशीन पर इंस्टॉल libVLC को उसके प्लगइन की ज़रूरी लाइब्रेरी के साथ बंडल करता है। यह
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh)
चलाता है, जिसके लिए `patchelf`, `desktop-file-utils`, `libvlc5`, `libvlccore9`,
`vlc-plugin-base` और `vlc-plugin-video-output` पैकेज,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) और
[appimagetool](https://github.com/AppImage/appimagetool) चाहिए। आखिरी दोनों को
`PATH` पर रखें, या `-Plinuxdeploy=/path/to/linuxdeploy` और
`-Pappimagetool=/path/to/appimagetool` पास करें। उस सबसे पुराने डिस्ट्रो पर बिल्ड
करें जिसे आप सपोर्ट करना चाहते हैं, क्योंकि बंडल की गई लाइब्रेरी न्यूनतम glibc तय करती
हैं; रिलीज़ बिल्ड Ubuntu 22.04 इस्तेमाल करते हैं।

## मौजूदा फ़ाइलें लाना

क्या आपकी फ़ाइलें पहले से किसी चैनल, ग्रुप या Saved Messages में हैं? उन्हें TeleDrive
की बनाई ड्राइव में फ़ॉरवर्ड करें, और अगले सिंक के बाद वे ऐप में दिखेंगी। फ़ॉरवर्डिंग
Telegram के सर्वर पर होती है, इसलिए कुछ भी दोबारा डाउनलोड या अपलोड नहीं होता, और
किसी भी साइज़ की फ़ाइलें कुछ सेकंड में आ जाती हैं।

Telegram ऐप में मैसेज चुनें, उन्हें अपने TeleDrive चैनल में फ़ॉरवर्ड करें, फिर
TeleDrive में रीफ़्रेश करने के लिए नीचे खींचें।

फ़ॉरवर्ड की गई फ़ाइलों के बारे में क्या जानें:

- सिर्फ़ **डॉक्यूमेंट के रूप में** भेजे गए मैसेज लिए जाते हैं। सामान्य तरीके से भेजी गई
  फ़ोटो या वीडियो को Telegram ने मीडिया मैसेज में कंप्रेस कर दिया होता है, और उन्हें
  छोड़ दिया जाता है। इसकी जगह मूल फ़ाइल वाला वर्शन फ़ॉरवर्ड करें।
- **कैप्शन बदल दिए जाते हैं।** TeleDrive हर फ़ाइल का नाम, फ़ोल्डर और फ़्लैग कैप्शन में
  सेव करता है, इसलिए पहली बार नाम बदलने, मूव करने या ट्रैश में ले जाने पर मैसेज का
  पुराना टेक्स्ट मिट जाता है।
- **कोई चेकसम सेव नहीं होता**, क्योंकि फ़ाइल कभी लोकल रूप से पढ़ी नहीं जाती। डुप्लिकेट
  पहचान फ़ॉरवर्ड की गई फ़ाइलों से मेल नहीं खा सकती, इसलिए बाद में वही फ़ाइल अपलोड
  करने पर दूसरी कॉपी बनती है।
- फ़ाइलें ड्राइव रूट में आती हैं और बिना एन्क्रिप्शन के रहती हैं, क्योंकि वे पहले से
  ऐसे ही सेव थीं। बाद में ऐप में उन्हें फ़ोल्डरों में मूव करें।

## आर्किटेक्चर

Clean Architecture और MVVM के साथ Kotlin Multiplatform। डिपेंडेंसी नियम
`presentation -> domain <- data` है, और `core` दोनों तरफ़ साझा है। कोई भी TDLib
टाइप `core/telegram` से बाहर नहीं जाता। लगभग सब कुछ कॉमन कोड में है; हर प्लेटफ़ॉर्म
सिर्फ़ वही जोड़ता है जो दूसरा साझा नहीं कर सकता, जैसे वर्कर, Keystore, DPAPI या
डेस्कटॉप फ़ाइल-की स्टोर, और ऐप शेल।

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

स्टैक: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib और tdlight।

## सुरक्षा मॉडल

| लेयर | क्या सुरक्षित है |
| --- | --- |
| डिवाइस पर | TDLib डेटाबेस, Telegram क्रेडेंशियल और सेव किए गए प्रॉक्सी क्रेडेंशियल एक रैंडम, प्लेटफ़ॉर्म से रैप की गई की से सील होते हैं (Android Keystore, Windows DPAPI, या Linux और macOS पर लोकल फ़ाइल की)। थंबनेल डिफ़ॉल्ट रूप से AES-GCM से एन्क्रिप्टेड होते हैं। Room इंडेक्स (फ़ाइल नाम, फ़ोल्डर स्ट्रक्चर, लोकल पाथ और हैश) सादा SQLite है, जो Android ऐप सैंडबॉक्स या आपके डेस्कटॉप अकाउंट की अनुमतियों से सुरक्षित है, इसलिए ऐप डेटा कॉपी करने वाला कोई भी व्यक्ति यह मेटाडेटा पढ़ सकता है। |
| Telegram में | एन्क्रिप्शन चालू होने पर चैनल में सिर्फ़ सील किए गए बाइट, रैंडम फ़ाइल नाम, एन्क्रिप्टेड कैप्शन और एन्क्रिप्टेड फ़ोल्डर ट्री होते हैं। |
| की की सुरक्षा | कंटेंट की रैंडम होती हैं, प्लेटफ़ॉर्म मास्टर की से रैप होती हैं, और बिना रैप किए कभी डिवाइस से बाहर नहीं जातीं। |
| रिकवरी | कंटेंट की का बैकअप आपके चैनल में आपके पासफ़्रेज़ से सील होकर रखा जाता है (PBKDF2, 600k इटरेशन)। नए डिवाइस पर इसे रीस्टोर करने से सब कुछ अनलॉक हो जाता है। |

आपकी की के बिना चैनल पढ़ने वाला व्यक्ति सिर्फ़ फ़ाइलों की संख्या, साइज़ और टाइमस्टैम्प
जान सकता है। पासफ़्रेज़ को रीसेट करने का कोई तरीका नहीं है, और यही इसका मकसद है,
इसलिए इसे बनाते समय एक संकेत सेट करें और पासफ़्रेज़ को संकेत में न लिखें।

## जानने लायक बातें

- ड्राइव का नाम TeleDrive में बदलें, Telegram में नहीं। ऐप आपकी ड्राइव को
  `TeleDrive` से शुरू होने वाले चैनल के नाम और विवरण में मौजूद
  `#teledrive-storage` टैग से ढूँढता है, इसलिए दोनों को रहने दें।
- जिनके साथ आप ड्राइव शेयर करते हैं, वे उसमें सब कुछ देख सकते हैं, छिपी, आर्काइव
  की गई और ट्रैश की फ़ाइलें भी। एन्क्रिप्टेड फ़ाइलें खोलने के लिए उन्हें आपका
  पासफ़्रेज़ चाहिए।
- Telegram की प्रति फ़ाइल सीमा से बड़ी फ़ाइल कई मैसेज के रूप में सेव होती है, इसलिए
  Telegram ऐप में खोलने पर पूरी फ़ाइल नहीं बल्कि उसके हिस्से दिखते हैं। सिर्फ़ TeleDrive
  उन्हें फिर से जोड़ता है।
- स्ट्रीमिंग सिर्फ़ उन फ़्रेम को वेरिफ़ाई करती है जो वह चलाती है, पूरी फ़ाइल को नहीं।
  डाउनलोड सब कुछ वेरिफ़ाई करता है, इसलिए जब तेज़ शुरुआत से ज़्यादा सही डेटा मायने रखे,
  तब डाउनलोड करें।
- Telegram भेजे गए मैसेज के अंदर डॉक्यूमेंट का नाम नहीं बदल सकता, इसलिए नाम बदलने पर
  कैप्शन मैनिफ़ेस्ट अपडेट होता है, और इंडेक्स फिर से बनाते समय वही पढ़ा जाता है।
- TDLib किसी एक अपलोड को फिर से शुरू नहीं कर सकता, इसलिए एक मैसेज में आने वाले
  अपलोड को रोकने पर वह शुरू से चलता है। हिस्सों में बंटा अपलोड आखिरी पूरे हुए हिस्से से
  आगे चलता है, और डाउनलोड हमेशा वहीं से आगे चलते हैं।

## टेस्टिंग

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## योगदान

Issue और pull request का स्वागत है। डिपेंडेंसी नियम को बनाए रखें, आसपास के कोड की
स्टाइल से मेल रखें, और `shared/` के domain या crypto पैकेज में बदलाव के लिए टेस्ट
जोड़ें।

## लाइसेंस

[Apache License 2.0](../LICENSE)।

TDLib BSL-1.0 के तहत है। पहले से बना Android रैपर (`tdlibx/td`) Apache-2.0 के तहत है।

---

<div align="center">
<sub>TeleDrive एक स्वतंत्र प्रोजेक्ट है, जो Telegram से जुड़ा हुआ या उसके द्वारा समर्थित नहीं है।</sub>
</div>
