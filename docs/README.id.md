<p align="right"><a href="../README.md">English</a> · Bahasa Indonesia · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

Cadangkan dan jelajahi file Anda dengan channel Telegram privat sebagai penyimpanan.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#persyaratan)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#persyaratan)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#persyaratan)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#persyaratan)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Daftar isi

- [Tentang](#tentang) · [Fitur](#fitur) · [Tangkapan layar](#tangkapan-layar)
- **Instal**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Persyaratan](#persyaratan) · [Memulai](#memulai) · [Mengemas aplikasi desktop](#mengemas-aplikasi-desktop)
- [Memasukkan file yang sudah ada](#memasukkan-file-yang-sudah-ada) · [Perlu diketahui](#perlu-diketahui)
- [Arsitektur](#arsitektur) · [Model keamanan](#model-keamanan) · [Pengujian](#pengujian)
- [Kontribusi](#kontribusi) · [Lisensi](#lisensi)

---

## Tentang

TeleDrive menyimpan file Anda di channel Telegram privat pada akun Anda sendiri.
Tidak ada server TeleDrive dan tidak perlu membuat akun dengan kami. Aplikasi
menyimpan indeks lokal agar penelusuran dan pencarian tetap cepat dan bisa
dipakai secara offline.

Satu basis kode Compose Multiplatform menghasilkan aplikasi Android serta
aplikasi desktop Windows, Linux x86_64 dan macOS. Semuanya memakai bersama mesin
penyimpanan, enkripsi, transfer dan seluruh lapisan UI, dan semuanya menjelajahi
drive yang sama.

## Fitur

- **Pencadangan otomatis**: folder pilihan diunggah sendiri, dengan jadwal dan pola pengecualian, serta aturan Wi-Fi dan pengisian daya di Android, dan setiap folder bisa menyimpan semua versi file yang berubah atau menggantinya
- **Tanpa batas ukuran file**: video 20 GB tetap satu file di aplikasi, berapa pun batas satu pesan di Telegram
- **Enkripsi**: AES-256-GCM opsional untuk isi file, nama, keterangan dan struktur folder
- **Pengelolaan file**: folder, favorit, item tersembunyi dan diarsipkan, tempat sampah, dan aksi massal
- **Streaming**: video dan audio diputar langsung dari Telegram dengan seek, termasuk file terenkripsi
- **Pratinjau**: gambar, teks dan isi ZIP terbuka langsung di dalam aplikasi, begitu juga PDF di Android
- **Banyak drive**: channel terpisah untuk pribadi, kerja atau foto dalam satu akun
- **Drive bersama**: beri orang lain akses ke sebuah drive lewat nama pengguna, ID atau tautan undangan, hanya untuk melihat atau juga mengedit
- **Berbagi**: file masuk dari menu bagikan Android, dan byte yang identik tidak pernah diunggah dua kali
- **Transfer**: antrean paralel dengan jeda dan lanjutkan yang tetap bertahan setelah perangkat dimulai ulang
- **Pemulihan**: instal ulang, masuk, isi frasa sandi, dan seluruh drive kembali
- **Keamanan perangkat**: kunci aplikasi biometrik, pemblokiran tangkapan layar dan cache lokal terenkripsi

## Tangkapan layar

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Beranda"> <img src="../.github/screenshots/2.png" width="24%" alt="File"> <img src="../.github/screenshots/3.png" width="24%" alt="Galeri"> <img src="../.github/screenshots/4.png" width="24%" alt="Pengaturan">
</div>

## Instal

### Windows

Unduh `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` dari [halaman rilis](../../../releases) lalu
jalankan. Instalasi per pengguna tanpa permintaan admin, menambahkan pintasan di
menu Start dan desktop, dan bisa dihapus dari Pengaturan Windows. Sesi dan
pengaturan Anda disimpan di `%APPDATA%\TeleDrive` dan tetap ada setelah instal
ulang.

### Linux (x86_64)

Unduh dari [halaman rilis](../../../releases). Semuanya sudah disertakan, jadi
tidak ada lagi yang perlu diinstal.

**AppImage** (sebagian besar distro 2022 atau lebih baru)

1. Unduh `TeleDrive-<version>-x86_64.AppImage`.
2. Jadikan dapat dieksekusi: klik kanan → **Properties** → **Allow executing
   file as program**, atau `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Klik dua kali.

**.deb** (Ubuntu 24.04, Debian 13 atau lebih baru)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Lalu buka TeleDrive dari menu aplikasi.

Sesi dan pengaturan Anda disimpan di `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Unduh `TeleDrive-<version>.dmg` dari [halaman rilis](../../../releases), buka lalu
seret TeleDrive ke Applications. Build ini hanya untuk Apple Silicon, karena
library native Telegram yang dipakai TeleDrive tidak punya build untuk Mac
Intel.

Aplikasi ini tidak ditandatangani dengan Apple Developer ID, jadi Gatekeeper
memblokirnya saat pertama dibuka. Hapus flag karantina sekali saja dan aplikasi
akan terbuka seperti biasa setelahnya:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Sesi dan pengaturan Anda disimpan di `~/Library/Application Support/TeleDrive`.

Pratinjau media langsung berfungsi. Seperti build Windows, aplikasi membawa
libVLC sendiri, jadi tidak ada lagi yang perlu diinstal. Jika gagal dimuat, VLC
di `/Applications` dipakai sebagai gantinya, dan jika itu pun tidak ada,
aplikasi tetap bisa dibuka, menjelajah, mengunggah dan mengunduh, dengan
pratinjau beralih ke membuka file di aplikasi bawaan Anda.

### Android

Ambil APK dari [halaman rilis](../../../releases). Build dipisah per arsitektur
CPU, jadi pilih yang cocok dengan perangkat Anda:

| APK | Gunakan saat |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Hampir semua ponsel dalam beberapa tahun terakhir |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Perangkat 32-bit yang lebih lama |
| `TeleDrive-<version>-x86_64-release.apk` | Emulator 64-bit dan Chromebook x86 |
| `TeleDrive-<version>-x86-release.apk` | x86 32-bit, jarang selain di emulator lama |
| `TeleDrive-<version>-universal-release.apk` | Anda tidak yakin, atau memasang manual di perangkat yang tidak lazim |

Versi universal membawa semua arsitektur sekaligus, jadi pilih build spesifik
kecuali Anda butuh cadangan ini. Sebagian besar ukurannya berasal dari TDLib,
library resmi Telegram yang menjadi dasar aplikasi.

## Persyaratan

- Android 8.0 (API 26) atau lebih baru, Windows 10+ 64-bit, Linux x86_64, atau
  macOS pada Apple Silicon
- Akun Telegram
- Kredensial API Telegram milik Anda sendiri, gratis dari
  [my.telegram.org](https://my.telegram.org) di bawah *API development tools*

Untuk mendapatkan kredensial: masuk di [my.telegram.org](https://my.telegram.org),
buka *API development tools*, lalu isi nama aplikasi dan nama pendek. Apa pun
yang masuk akal boleh, dan platform serta deskripsi tidak berpengaruh. Halaman
tersebut kemudian menampilkan **api_id** dan **api_hash**, yang diminta
TeleDrive saat pertama dibuka.

Anda memasukkan API ID dan hash saat aplikasi berjalan dan keduanya disimpan
terenkripsi di perangkat. Keduanya tidak pernah disertakan dalam aplikasi,
ditulis ke log, atau dikirim ke mana pun selain Telegram. Karena milik Anda
sendiri dan tidak dibagikan, penggunaan Anda tidak pernah digabung dengan milik
orang lain, dan pembatasan laju pada orang lain tidak akan memengaruhi Anda.

## Memulai

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Lalu di aplikasi:

1. Masukkan API ID dan hash Anda.
2. Masuk, baik dengan nomor telepon dan kode login, maupun dengan memilih
   **Masuk dengan kode QR**. Jika Telegram terinstal di perangkat yang sama,
   langkah QR menawarkan tombol **Konfirmasi di Telegram**, jadi tidak perlu
   memindai apa pun.
3. Pilih folder yang akan dicadangkan.
4. Jika mau, aktifkan **Enkripsi unggahan** dan atur frasa sandi pemulihan.

Library native TDLib sudah tersedia dalam bentuk jadi di semua platform:
AAR [`tdlibx/td`](https://github.com/tdlibx/td) lewat JitPack di Android dan
[tdlight](https://github.com/tdlight-team/tdlight-java) di desktop (Windows,
Linux dan macOS Apple Silicon), jadi toolchain native tidak diperlukan. Build
memilih native yang sesuai dengan host, sehingga paket tidak pernah membawa
set yang tidak terpakai.

### Mengemas aplikasi desktop

jpackage yang melakukan pengemasan, dan runtime Android Studio tidak
menyertakannya. Arahkan build ke JDK lengkap dengan properti `desktopJavaHome`
di `~/.gradle/gradle.properties` global Anda, lalu:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` menghasilkan `desktop/build/deb/teledrive_<version>_amd64.deb`.
Paket ini menyematkan runtime JVM lewat jlink dan mendeklarasikan dependensi
Debian-nya, jadi pengguna akhir cukup menjalankan
`sudo apt install ./teledrive_<version>_amd64.deb`. libVLC tidak dibundel di
Linux, melainkan ditarik sebagai dependensi paket.

`packageAppImage` menghasilkan
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` dari folder
aplikasi yang sama dan membundel libVLC yang terinstal di mesin build beserta
library yang dibutuhkan plugin-nya. Perintah ini menjalankan
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh),
yang membutuhkan `patchelf`, `desktop-file-utils`, paket `libvlc5`,
`libvlccore9`, `vlc-plugin-base` dan `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) dan
[appimagetool](https://github.com/AppImage/appimagetool). Letakkan dua yang
terakhir di `PATH`, atau berikan `-Plinuxdeploy=/path/to/linuxdeploy` dan
`-Pappimagetool=/path/to/appimagetool`. Build di distro tertua yang ingin Anda
dukung, karena library yang dibundel menentukan glibc minimum; build rilis
memakai Ubuntu 22.04.

## Memasukkan file yang sudah ada

Sudah punya file di sebuah channel, grup, atau Saved Messages? Teruskan ke drive
yang dibuat TeleDrive dan file tersebut muncul di aplikasi setelah sinkronisasi
berikutnya. Penerusan terjadi di server Telegram, jadi tidak ada yang diunduh
atau diunggah ulang, dan file berukuran berapa pun masuk dalam hitungan detik.

Pilih pesan di aplikasi Telegram, teruskan ke channel TeleDrive Anda, lalu tarik
untuk menyegarkan di TeleDrive.

Yang perlu diperhatikan untuk file yang diteruskan:

- Hanya pesan yang dikirim **sebagai dokumen** yang diambil. Foto atau video
  yang dikirim dengan cara biasa sudah dikompresi Telegram menjadi pesan media,
  dan itu dilewati. Teruskan versi file aslinya.
- **Keterangan diganti.** TeleDrive menyimpan nama, folder dan flag setiap file
  di keterangan, jadi penggantian nama, pemindahan atau pembuangan ke sampah
  yang pertama menimpa teks apa pun yang dibawa pesan.
- **Tidak ada checksum yang dicatat**, karena file tidak pernah dibaca secara
  lokal. Deteksi duplikat tidak bisa mencocokkan file yang diteruskan, jadi
  mengunggah file yang sama nanti membuat salinan kedua.
- File masuk di root drive dan tetap tidak terenkripsi, karena memang sudah
  tersimpan seperti itu. Pindahkan ke folder di aplikasi setelahnya.

## Arsitektur

Kotlin Multiplatform dengan Clean Architecture dan MVVM. Aturan dependensinya
adalah `presentation -> domain <- data`, dengan `core` dipakai bersama kedua
sisi. Tidak ada tipe TDLib yang keluar dari `core/telegram`. Hampir semuanya ada
di kode bersama; setiap platform hanya menyumbang apa yang tidak bisa dibagi
platform lain, seperti worker, Keystore, DPAPI atau penyimpanan kunci file
desktop, dan shell aplikasi.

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
TDLib dan tdlight.

## Model keamanan

| Lapisan | Yang dilindungi |
| --- | --- |
| Di perangkat | Database TDLib, kredensial Telegram dan kredensial proxy tersimpan disegel dengan kunci acak yang dibungkus platform (Android Keystore, Windows DPAPI, atau kunci file lokal di Linux dan macOS). Thumbnail terenkripsi AES-GCM secara default. Indeks Room (nama file, struktur folder, path lokal dan hash) adalah SQLite plaintext, dilindungi sandbox aplikasi Android atau izin akun desktop Anda, jadi siapa pun yang menyalin data aplikasi dapat membaca metadata tersebut. |
| Di Telegram | Dengan enkripsi aktif, channel hanya berisi byte tersegel, nama file acak, keterangan terenkripsi dan struktur folder terenkripsi. |
| Penjagaan kunci | Kunci konten bersifat acak, dibungkus dengan kunci utama platform, dan tidak pernah meninggalkan perangkat dalam keadaan tidak terbungkus. |
| Pemulihan | Kunci konten dicadangkan ke channel Anda, disegel dengan frasa sandi Anda (PBKDF2, 600 ribu iterasi). Memulihkannya di perangkat baru membuka semuanya. |

Orang yang membaca channel tanpa kunci Anda hanya tahu jumlah file, ukuran dan
stempel waktu. Frasa sandi tidak punya jalur reset, dan memang itu tujuannya,
jadi atur petunjuk saat membuatnya dan jangan taruh frasa sandi di dalam
petunjuk.

## Perlu diketahui

- Ganti nama drive di TeleDrive, bukan di Telegram. Aplikasi menemukan drive
  Anda dari nama channel yang diawali `TeleDrive` dan tag `#teledrive-storage`
  di deskripsinya, jadi pertahankan keduanya.
- Orang yang Anda beri akses ke sebuah drive melihat semua isinya, termasuk file
  tersembunyi, diarsipkan, dan di tempat sampah. Mereka memerlukan frasa sandi
  Anda untuk membuka file terenkripsi.
- File yang melewati batas per file Telegram disimpan sebagai beberapa pesan,
  jadi membukanya di aplikasi Telegram menampilkan bagian-bagiannya, bukan file
  utuh. Hanya TeleDrive yang menyatukannya kembali.
- Streaming mengautentikasi frame yang diputar, bukan seluruh file. Mengunduh
  memverifikasi semuanya, jadi gunakan itu saat integritas lebih penting
  daripada mulai cepat.
- Telegram tidak bisa mengganti nama dokumen di dalam pesan yang sudah dikirim,
  jadi penggantian nama memperbarui manifes keterangan, yang dibaca saat
  pembangunan ulang.
- TDLib tidak bisa melanjutkan satu unggahan, jadi menjeda unggahan yang muat
  dalam satu pesan akan mengulanginya dari awal. Unggahan terpisah dilanjutkan
  dari bagian terakhir yang selesai, dan unduhan selalu bisa dilanjutkan.

## Pengujian

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Kontribusi

Issue dan pull request sangat diterima. Jaga aturan dependensi tetap utuh,
sesuaikan dengan gaya kode di sekitarnya, dan tambahkan pengujian untuk
perubahan di paket domain atau crypto pada `shared/`.

## Lisensi

[Apache License 2.0](../LICENSE).

TDLib berlisensi BSL-1.0. Wrapper Android prebuilt (`tdlibx/td`) berlisensi
Apache-2.0.

---

<div align="center">
<sub>TeleDrive adalah proyek independen, tidak berafiliasi atau didukung oleh Telegram.</sub>
</div>
