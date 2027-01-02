<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · Türkçe · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

Dosyalarınızı, depolama alanı olarak özel bir Telegram kanalı kullanarak yedekleyin ve gözden geçirin.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#gereksinimler)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#gereksinimler)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#gereksinimler)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#gereksinimler)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## İçindekiler

- [Hakkında](#hakkında) · [Özellikler](#özellikler) · [Ekran görüntüleri](#ekran-görüntüleri)
- **Kurulum**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Gereksinimler](#gereksinimler) · [Başlarken](#başlarken) · [Masaüstü uygulamasını paketleme](#masaüstü-uygulamasını-paketleme)
- [Mevcut dosyaları aktarma](#mevcut-dosyaları-aktarma) · [Bilmekte fayda var](#bilmekte-fayda-var)
- [Mimari](#mimari) · [Güvenlik modeli](#güvenlik-modeli) · [Testler](#testler)
- [Katkıda bulunma](#katkıda-bulunma) · [Lisans](#lisans)

---

## Hakkında

TeleDrive dosyalarınızı kendi hesabınızdaki özel bir Telegram kanalında saklar.
TeleDrive sunucusu yoktur ve bizde hesap açmanız gerekmez. Uygulama yerel bir
dizin tutar, böylece göz atma ve arama hızlı kalır ve çevrimdışı da çalışır.

Tek bir Compose Multiplatform kod tabanı Android uygulamasını ve Windows, Linux
x86_64 ve macOS masaüstü uygulamalarını oluşturur. Hepsi depolama motorunu,
şifrelemeyi, aktarımları ve tüm arayüz katmanını paylaşır ve aynı sürücüye göz atar.

## Özellikler

- **Otomatik yedekleme**: seçilen klasörler kendiliğinden yüklenir; zamanlama ve hariç tutma desenleri, Android'de ayrıca Wi-Fi ve şarj kuralları vardır. Her klasör, değişen bir dosyanın her sürümünü tutabilir veya eskisini değiştirebilir
- **Dosya boyutu sınırı yok**: Telegram mesaj başına sınırı ne olursa olsun, 20 GB'lık bir video uygulamada tek bir dosyadır
- **Şifreleme**: dosya içerikleri, adlar, açıklamalar ve klasör ağacı için isteğe bağlı AES-256-GCM. Sürücü bazında açılır, yeni sürücülerin kendi anahtarı ve parolası olur
- **Dosya yönetimi**: klasörler, favoriler, gizli ve arşivlenmiş öğeler, çöp kutusu ve toplu işlemler
- **Akış**: video ve ses, şifreli dosyalar dahil, ileri sarma desteğiyle doğrudan Telegram'dan oynatılır
- **Önizlemeler**: görseller, metinler ve ZIP içerikleri uygulama içinde açılır, Android'de PDF'ler de
- **Birden fazla sürücü**: tek hesapta kişisel, iş veya fotoğraflar için ayrı kanallar; her biri kendi klasörlerini yedekler
- **Paylaşılan sürücüler**: kullanıcı adı, kullanıcı kimliği veya davet bağlantısıyla başkalarına bir sürücüye erişim verin; yalnızca görüntüleme ya da düzenleme izniyle
- **Paylaşım**: dosyalar Android paylaşım menüsünden gelir ve aynı içerik asla iki kez yüklenmez
- **Aktarımlar**: duraklatma ve sürdürme destekli, yeniden başlatmalardan etkilenmeyen paralel sıra
- **Kurtarma**: yeniden yükleyin, giriş yapın, parolanızı girin ve tüm sürücünüz geri gelsin
- **Cihaz güvenliği**: biyometrik uygulama kilidi, ekran görüntüsü engelleme ve şifreli yerel önbellek

## Ekran görüntüleri

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Ana sayfa"> <img src="../.github/screenshots/2.png" width="24%" alt="Dosyalar"> <img src="../.github/screenshots/3.png" width="24%" alt="Galeri"> <img src="../.github/screenshots/4.png" width="24%" alt="Ayarlar">
</div>

## Kurulum

### Windows

[Sürümler sayfasından](../../../releases) `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` dosyasını
indirip çalıştırın. Yönetici izni istemeden kullanıcı bazında kurulur, Başlat
menüsüne ve masaüstüne kısayol ekler ve Windows Ayarları'ndan kaldırılır.
Oturumunuz ve ayarlarınız `%APPDATA%\TeleDrive` içinde durur ve yeniden
kurulumlarda korunur.

### Linux (x86_64)

[Sürümler sayfasından](../../../releases) indirin. Her şey dahildir, başka bir
şey kurmanız gerekmez.

**AppImage** (2022 veya sonrasından çoğu dağıtım)

1. `TeleDrive-<version>-x86_64.AppImage` dosyasını indirin.
2. Çalıştırılabilir yapın: sağ tık → **Properties** → **Allow executing file as
   program** ya da `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Çift tıklayın.

**.deb** (Ubuntu 24.04, Debian 13 veya daha yenisi)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Ardından TeleDrive'ı uygulamalar menüsünden açın.

Oturumunuz ve ayarlarınız `~/.local/share/TeleDrive` içinde durur.

### macOS (Apple Silicon)

[Sürümler sayfasından](../../../releases) `TeleDrive-<version>.dmg` dosyasını
indirin, açın ve TeleDrive'ı Uygulamalar klasörüne sürükleyin. Derleme yalnızca
Apple Silicon içindir, çünkü TeleDrive'ın kullandığı yerel Telegram kitaplığının
Intel Mac derlemesi yoktur.

Uygulama bir Apple Developer ID ile imzalı değildir, bu yüzden Gatekeeper ilk
açılışta onu engeller. Karantina işaretini bir kez kaldırın, sonrasında normal
şekilde açılır:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Oturumunuz ve ayarlarınız `~/Library/Application Support/TeleDrive` içinde durur.

Medya önizlemesi kurulumdan hemen sonra çalışır. Windows derlemesinde olduğu
gibi uygulama kendi libVLC kopyasıyla gelir, başka bir şey kurmanız gerekmez.
Yüklenemezse `/Applications` içindeki VLC kullanılır. O da yoksa uygulama yine
açılır, göz atar, yükler ve indirir; önizleme yerine dosya varsayılan
uygulamanızda açılır.

### Android

[Sürümler sayfasından](../../../releases) bir APK indirin. Derlemeler işlemci
mimarisine göre ayrılmıştır, cihazınıza uyanı seçin:

| APK | Ne zaman kullanılır |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Son yıllardaki neredeyse tüm telefonlar |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Eski 32 bit cihazlar |
| `TeleDrive-<version>-x86_64-release.apk` | 64 bit emülatörler ve x86 Chromebook'lar |
| `TeleDrive-<version>-x86-release.apk` | 32 bit x86, eski emülatörler dışında nadir |
| `TeleDrive-<version>-universal-release.apk` | Emin değilseniz veya alışılmadık bir yere kuruyorsanız |

Evrensel derleme tüm mimarileri birlikte içerir, bu yüzden yedek seçeneğe
ihtiyacınız yoksa belirli bir derlemeyi tercih edin. Boyutun büyük kısmı,
uygulamanın üzerine kurulduğu resmi Telegram kitaplığı TDLib'dir.

## Gereksinimler

- Android 8.0 (API 26) veya daha yenisi, 64 bit Windows 10+, Linux x86_64 ya da
  Apple Silicon üzerinde macOS
- Bir Telegram hesabı
- Kendi Telegram API bilgileriniz; [my.telegram.org](https://my.telegram.org)
  adresinde *API development tools* altında ücretsiz alınır

Bilgileri almak için [my.telegram.org](https://my.telegram.org) adresinde giriş
yapın, *API development tools* bölümünü açın ve bir uygulama adı ile kısa ad
girin. Mantıklı herhangi bir şey olur, platform ve açıklama önemli değildir.
Sayfa ardından bir **api_id** ve bir **api_hash** gösterir; TeleDrive ilk
açılışta bunları ister.

API ID ve hash'i uygulama çalışırken girersiniz ve cihazda şifreli saklanır.
Uygulamaya asla gömülmez, günlüklere yazılmaz ve Telegram dışında hiçbir yere
gönderilmez. Paylaşılan değil size ait olduğu için kullanımınız başkalarınınkiyle
birleştirilmez ve başkasına uygulanan bir hız sınırı sizi etkilemez.

## Başlarken

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Ardından uygulamada:

1. API ID ve hash'inizi girin.
2. Telefon numarası ve giriş koduyla ya da **QR koduyla giriş yap** seçeneğiyle
   giriş yapın. Telegram aynı cihazda yüklüyse QR adımı bunun yerine
   **Telegram'da onayla** düğmesini sunar, böylece tarama gerekmez.
3. Yedeklenecek klasörleri seçin.
4. İsterseniz **Yüklemeleri şifrele** seçeneğini açın ve bir kurtarma parolası belirleyin.

TDLib yerel kitaplıkları her platformda önceden derlenmiş gelir: Android'de
JitPack üzerinden [`tdlibx/td`](https://github.com/tdlibx/td) AAR'ı, masaüstünde
(Windows, Linux ve Apple Silicon macOS)
[tdlight](https://github.com/tdlight-team/tdlight-java), bu yüzden yerel bir
derleme araç zinciri gerekmez. Derleme, ana makineye uyan yerel kitaplığı seçer;
böylece bir paket asla kullanılmayan bir set taşımaz.

### Masaüstü uygulamasını paketleme

Paketlemeyi jpackage yapar ve Android Studio çalışma ortamında bulunmaz. Genel
`~/.gradle/gradle.properties` dosyanızda bir `desktopJavaHome` özelliğiyle
derlemeyi tam bir JDK'ya yönlendirin, ardından:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser`, `desktop/build/deb/teledrive_<version>_amd64.deb` dosyasını
üretir. jlink ile bir JVM çalışma ortamı gömer ve Debian bağımlılıklarını
bildirir, böylece son kullanıcıların yalnızca
`sudo apt install ./teledrive_<version>_amd64.deb` çalıştırması yeterlidir.
libVLC Linux'ta pakete dahil edilmez, bunun yerine paket bağımlılığı olarak gelir.

`packageAppImage`, aynı uygulama klasöründen
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` dosyasını üretir ve
derleme makinesinde kurulu libVLC'yi eklentilerinin ihtiyaç duyduğu
kitaplıklarla birlikte paketler.
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh)
betiğini çalıştırır; bunun için `patchelf`, `desktop-file-utils`, `libvlc5`,
`libvlccore9`, `vlc-plugin-base` ve `vlc-plugin-video-output` paketleri,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) ve
[appimagetool](https://github.com/AppImage/appimagetool) gerekir. Son ikisini
`PATH` içine koyun ya da `-Plinuxdeploy=/path/to/linuxdeploy` ve
`-Pappimagetool=/path/to/appimagetool` verin. Desteklemek istediğiniz en eski
dağıtımda derleyin, çünkü paketlenen kitaplıklar en düşük glibc sürümünü
belirler; sürüm derlemeleri Ubuntu 22.04 kullanır.

## Mevcut dosyaları aktarma

Bir kanalda, grupta veya Kayıtlı Mesajlar'da zaten dosyalarınız mı var?
Onları TeleDrive'ın oluşturduğu sürücüye iletin; bir sonraki senkronizasyondan
sonra uygulamada görünürler. İletme Telegram sunucularında gerçekleşir, bu
yüzden hiçbir şey yeniden indirilmez veya yüklenmez ve her boyuttaki dosya
saniyeler içinde gelir.

Telegram uygulamasında mesajları seçin, TeleDrive kanalınıza iletin, ardından
TeleDrive'da yenilemek için aşağı çekin.

İletilen dosyalarda nelerle karşılaşırsınız:

- Yalnızca **dosya olarak** gönderilen mesajlar alınır. Normal şekilde
  gönderilen bir fotoğraf veya video Telegram tarafından sıkıştırılarak medya
  mesajına dönüşür ve bunlar atlanır. Bunun yerine dosyanın orijinal halini iletin.
- **Açıklamalar değiştirilir.** TeleDrive her dosyanın adını, klasörünü ve
  işaretlerini açıklamada saklar, bu yüzden ilk yeniden adlandırma, taşıma veya
  çöp kutusuna atma mesajdaki metnin üzerine yazar.
- **Sağlama toplamı kaydedilmez**, çünkü dosya hiç yerel olarak okunmaz. Yinelenen
  dosya tespiti iletilen dosyaları eşleştiremez, bu yüzden aynı dosyayı daha
  sonra yüklemek ikinci bir kopya oluşturur.
- Dosyalar sürücünün ana klasörüne düşer ve şifresiz kalır, çünkü zaten öyle
  saklanıyorlardı. Sonrasında uygulamada klasörlere taşıyın.

## Mimari

Clean Architecture ve MVVM ile Kotlin Multiplatform. Bağımlılık kuralı
`presentation -> domain <- data` şeklindedir; `core` iki tarafça paylaşılır.
Hiçbir TDLib türü `core/telegram` dışına çıkmaz. Neredeyse her şey ortak kodda
durur; her platform yalnızca diğerinin paylaşamadığı parçaları ekler: worker'lar,
Keystore, DPAPI veya masaüstü dosya anahtarı deposu ve uygulama kabukları gibi.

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

Teknolojiler: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib ve tdlight.

## Güvenlik modeli

| Katman | Ne korunur |
| --- | --- |
| Cihazda | TDLib veritabanı, Telegram kimlik bilgileri ve kayıtlı proxy kimlik bilgileri, platform tarafından sarmalanmış rastgele bir anahtarla şifrelenir (Android Keystore, Windows DPAPI veya Linux ve macOS'ta yerel bir dosya anahtarı). Küçük resimler varsayılan olarak AES-GCM ile şifrelenir. Room dizini (dosya adları, klasör yapısı, yerel yollar ve hash değerleri) düz metin SQLite'tır; Android uygulama sanal alanı veya masaüstü hesap izinlerinizle korunur, bu yüzden uygulama verilerini kopyalayan biri bu meta verileri okuyabilir. |
| Telegram'da | Şifreleme açıkken kanal yalnızca şifreli baytlar, rastgele dosya adları, şifreli açıklamalar ve şifreli bir klasör ağacı içerir. |
| Anahtar saklama | İçerik anahtarları rastgeledir, platform ana anahtarıyla sarmalanır ve sarmalanmamış halde cihazdan asla çıkmaz. |
| Kurtarma | İçerik anahtarı, parolanızla şifrelenerek (PBKDF2, 600 bin yineleme) kanalınıza yedeklenir. Yeni bir cihazda geri yüklemek her şeyin kilidini açar. |

Anahtarınız olmadan kanalı okuyan biri yalnızca dosya sayısını, boyutlarını ve
zaman damgalarını öğrenir. Parolanın sıfırlama yolu yoktur, amaç da budur; bu
yüzden oluştururken bir ipucu belirleyin ve parolayı ipucuna yazmayın.

## Bilmekte fayda var

- Bir sürücüyü Telegram'da değil TeleDrive'da yeniden adlandırın. Uygulama
  sürücülerinizi `TeleDrive` ile başlayan kanal adından ve açıklamadaki
  `#teledrive-storage` etiketinden bulur, bu yüzden ikisini de koruyun.
- Bir sürücüyü paylaştığınız kişiler gizli, arşivlenmiş ve çöpteki dosyalar
  dahil içindeki her şeyi görür. Şifreli dosyaları açmak için parolanıza
  ihtiyaçları olur.
- Telegram'ın dosya başına sınırını aşan bir dosya birden fazla mesaj olarak
  saklanır, bu yüzden Telegram uygulamasında açıldığında dosyanın tamamı yerine
  parçalar görünür. Onu yalnızca TeleDrive yeniden birleştirir.
- Akış, dosyanın tamamını değil oynattığı kareleri doğrular. İndirme her şeyi
  doğrular, bu yüzden bütünlük hızlı başlamaktan daha önemliyse onu kullanın.
- Telegram, gönderilmiş bir mesajdaki belgeyi yeniden adlandıramaz, bu yüzden
  yeniden adlandırma açıklama manifestini günceller; yeniden oluşturma da bunu okur.
- TDLib tek bir yüklemeyi sürdüremez, bu yüzden tek mesaja sığan bir yüklemeyi
  duraklatmak onu baştan başlatır. Bölünmüş bir yükleme son tamamlanan parçadan
  devam eder, indirmeler ise her zaman devam eder.

## Testler

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Katkıda bulunma

Hata bildirimleri ve pull request'ler memnuniyetle karşılanır. Bağımlılık
kuralını koruyun, çevredeki kod stiline uyun ve `shared/` içindeki domain veya
crypto paketlerindeki değişiklikler için test ekleyin.

## Lisans

[Apache License 2.0](../LICENSE).

TDLib BSL-1.0 lisanslıdır. Önceden derlenmiş Android sarmalayıcısı (`tdlibx/td`) Apache-2.0'dır.

---

<div align="center">
<sub>TeleDrive bağımsız bir projedir; Telegram ile bağlantılı değildir ve Telegram tarafından onaylanmamıştır.</sub>
</div>
