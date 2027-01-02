<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · Tiếng Việt · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="Biểu tượng TeleDrive">

# TeleDrive

Sao lưu và duyệt tệp của bạn, dùng một kênh Telegram riêng tư làm nơi lưu trữ.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#yêu-cầu)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#yêu-cầu)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#yêu-cầu)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#yêu-cầu)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Mục lục

- [Giới thiệu](#giới-thiệu) · [Tính năng](#tính-năng) · [Ảnh chụp màn hình](#ảnh-chụp-màn-hình)
- **Cài đặt**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Yêu cầu](#yêu-cầu) · [Bắt đầu](#bắt-đầu) · [Đóng gói ứng dụng máy tính](#đóng-gói-ứng-dụng-máy-tính)
- [Đưa tệp có sẵn vào](#đưa-tệp-có-sẵn-vào) · [Điều cần biết](#điều-cần-biết)
- [Kiến trúc](#kiến-trúc) · [Mô hình bảo mật](#mô-hình-bảo-mật) · [Kiểm thử](#kiểm-thử)
- [Đóng góp](#đóng-góp) · [Giấy phép](#giấy-phép)

---

## Giới thiệu

TeleDrive lưu tệp của bạn trong một kênh Telegram riêng tư trên chính tài khoản
của bạn. Không có máy chủ TeleDrive và không cần tạo tài khoản với chúng tôi. Ứng
dụng giữ một chỉ mục trên thiết bị nên việc duyệt và tìm kiếm luôn nhanh và hoạt động cả
khi không có mạng.

Một mã nguồn Compose Multiplatform duy nhất tạo ra ứng dụng Android và các ứng dụng
máy tính cho Windows, Linux x86_64 và macOS. Chúng dùng chung bộ máy lưu trữ, mã
hóa, truyền tải và toàn bộ lớp giao diện, và tất cả đều duyệt cùng một ổ đĩa.

## Tính năng

- **Sao lưu tự động**: các thư mục đã chọn tự tải lên theo lịch và mẫu loại trừ, cùng quy tắc Wi-Fi và sạc trên Android, và mỗi thư mục có thể giữ mọi phiên bản của tệp đã thay đổi hoặc thay thế nó
- **Không giới hạn kích thước tệp**: một video 20 GB vẫn là một tệp trong ứng dụng, bất kể giới hạn mỗi tin nhắn của Telegram
- **Mã hóa**: AES-256-GCM tùy chọn cho nội dung tệp, tên, chú thích và cây thư mục, bật theo từng ổ đĩa, ổ đĩa mới có khóa và cụm mật khẩu riêng
- **Quản lý tệp**: thư mục, mục yêu thích, mục ẩn và đã lưu trữ, thùng rác và thao tác hàng loạt
- **Phát trực tuyến**: video và âm thanh phát thẳng từ Telegram, có tua, kể cả tệp được mã hóa
- **Xem trước**: ảnh, văn bản và nội dung ZIP mở ngay trong ứng dụng, cả PDF trên Android
- **Nhiều ổ đĩa**: các kênh riêng cho cá nhân, công việc hay ảnh trên một tài khoản, mỗi kênh sao lưu thư mục riêng
- **Ổ đĩa chia sẻ**: cho người khác truy cập một ổ đĩa bằng tên người dùng, ID hoặc liên kết mời, chỉ xem hoặc được chỉnh sửa
- **Chia sẻ**: nhận tệp từ bảng chia sẻ của Android, và dữ liệu giống hệt nhau không bao giờ bị tải lên hai lần
- **Truyền tải**: hàng chờ song song có tạm dừng và tiếp tục, giữ nguyên sau khi khởi động lại
- **Khôi phục**: cài lại, đăng nhập, nhập cụm mật khẩu, và toàn bộ ổ đĩa trở lại
- **Bảo mật thiết bị**: khóa ứng dụng bằng sinh trắc học, chặn chụp màn hình và bộ nhớ đệm trên thiết bị được mã hóa

## Ảnh chụp màn hình

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Trang chủ"> <img src="../.github/screenshots/2.png" width="24%" alt="Tệp"> <img src="../.github/screenshots/3.png" width="24%" alt="Thư viện"> <img src="../.github/screenshots/4.png" width="24%" alt="Cài đặt">
</div>

## Cài đặt

### Windows

Tải `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` từ [trang phát hành](../../../releases) và chạy
nó. Ứng dụng được cài cho từng người dùng, không hỏi quyền quản trị, thêm lối tắt
vào menu Start và màn hình nền, và gỡ cài đặt được từ Windows Settings. Phiên và
cài đặt của bạn nằm trong `%APPDATA%\TeleDrive` và được giữ lại khi cài lại.

### Linux (x86_64)

Tải từ [trang phát hành](../../../releases). Mọi thứ đã được đóng gói sẵn, nên
không cần cài thêm gì.

**AppImage** (hầu hết các bản phân phối từ 2022 trở về sau)

1. Tải `TeleDrive-<version>-x86_64.AppImage`.
2. Cấp quyền thực thi: nhấp chuột phải → **Properties** → **Allow executing file as
   program**, hoặc `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Nhấp đúp vào tệp.

**.deb** (Ubuntu 24.04, Debian 13 trở lên)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Sau đó mở TeleDrive từ menu ứng dụng.

Phiên và cài đặt của bạn nằm trong `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Tải `TeleDrive-<version>.dmg` từ [trang phát hành](../../../releases), mở nó và
kéo TeleDrive vào Applications. Bản dựng chỉ dành cho Apple Silicon, vì thư viện
Telegram gốc mà TeleDrive dùng không có bản cho Mac Intel.

Ứng dụng không được ký bằng Apple Developer ID, nên Gatekeeper chặn nó ở lần mở
đầu tiên. Xóa cờ cách ly một lần và từ đó ứng dụng mở bình thường:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Phiên và cài đặt của bạn nằm trong `~/Library/Application Support/TeleDrive`.

Xem trước phương tiện hoạt động ngay. Giống bản Windows, ứng dụng kèm sẵn bản
libVLC riêng, nên không cần cài thêm gì. Nếu nó không tải được, VLC trong
`/Applications` sẽ được dùng thay thế, và nếu cũng không có thì ứng dụng vẫn mở,
duyệt, tải lên và tải xuống, còn xem trước sẽ chuyển sang mở tệp bằng ứng dụng
mặc định của bạn.

### Android

Lấy APK từ [trang phát hành](../../../releases). Các bản dựng được tách theo kiến
trúc CPU, nên hãy chọn bản phù hợp với thiết bị của bạn:

| APK | Dùng khi |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Gần như mọi điện thoại trong vài năm gần đây |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Thiết bị 32-bit đời cũ |
| `TeleDrive-<version>-x86_64-release.apk` | Trình giả lập 64-bit và Chromebook x86 |
| `TeleDrive-<version>-x86-release.apk` | x86 32-bit, hiếm gặp ngoài các trình giả lập cũ |
| `TeleDrive-<version>-universal-release.apk` | Bạn không chắc, hoặc cài thủ công ở nơi khác thường |

Bản universal chứa mọi kiến trúc cùng lúc, nên hãy ưu tiên bản cụ thể trừ khi bạn
cần phương án dự phòng. Phần lớn dung lượng đó là TDLib, thư viện Telegram chính
thức mà ứng dụng được xây dựng trên đó.

## Yêu cầu

- Android 8.0 (API 26) trở lên, Windows 10+ 64-bit, Linux x86_64, hoặc macOS trên
  Apple Silicon
- Một tài khoản Telegram
- Thông tin API Telegram của riêng bạn, miễn phí tại
  [my.telegram.org](https://my.telegram.org) trong mục *API development tools*

Cách lấy thông tin: đăng nhập tại [my.telegram.org](https://my.telegram.org), mở
*API development tools*, rồi điền tên ứng dụng và tên ngắn. Tên hợp lý nào cũng
được, nền tảng và mô tả không quan trọng. Trang sẽ hiển thị **api_id** và
**api_hash**, đó là những gì TeleDrive hỏi ở lần mở đầu tiên.

Bạn nhập ID và mã hash API khi chạy ứng dụng, và chúng được lưu mã hóa trên thiết
bị. Chúng không bao giờ được đóng gói vào ứng dụng, ghi vào nhật ký, hay gửi đi
đâu ngoài Telegram. Vì chúng là của riêng bạn chứ không dùng chung, mức sử dụng
của bạn không bao giờ bị gộp với người khác, và giới hạn tần suất của người khác
không thể ảnh hưởng đến bạn.

## Bắt đầu

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Sau đó trong ứng dụng:

1. Nhập ID và mã hash API.
2. Đăng nhập bằng số điện thoại và mã đăng nhập, hoặc chọn **Đăng nhập bằng mã
   QR**. Nếu Telegram được cài trên cùng thiết bị, bước QR sẽ có nút **Xác nhận
   trong Telegram** thay thế, nên không cần quét gì.
3. Chọn các thư mục cần sao lưu.
4. Tùy chọn bật **Mã hóa tệp tải lên** và đặt cụm mật khẩu khôi phục.

Thư viện gốc TDLib được dựng sẵn cho mọi nền tảng: AAR
[`tdlibx/td`](https://github.com/tdlibx/td) qua JitPack trên Android và
[tdlight](https://github.com/tdlight-team/tdlight-java) trên máy tính (Windows,
Linux và macOS Apple Silicon), nên không cần bộ công cụ biên dịch gốc. Bản dựng
chọn thư viện gốc khớp với máy chủ dựng, nên gói cài đặt không bao giờ chứa bộ
thư viện thừa.

### Đóng gói ứng dụng máy tính

jpackage thực hiện việc đóng gói, và runtime của Android Studio không có sẵn nó.
Trỏ bản dựng đến một JDK đầy đủ bằng thuộc tính `desktopJavaHome` trong tệp
`~/.gradle/gradle.properties` chung, rồi chạy:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` tạo ra `desktop/build/deb/teledrive_<version>_amd64.deb`. Gói
này nhúng một JVM runtime qua jlink và khai báo các phụ thuộc Debian, nên người
dùng cuối chỉ cần `sudo apt install ./teledrive_<version>_amd64.deb`. libVLC
không được đóng gói kèm trên Linux mà được cài như một phụ thuộc của gói.

`packageAppImage` tạo ra
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` từ cùng thư mục ứng
dụng và đóng gói libVLC đã cài trên máy dựng cùng các thư viện mà plugin của nó
cần. Lệnh này chạy
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh),
cần `patchelf`, `desktop-file-utils`, các gói `libvlc5`, `libvlccore9`,
`vlc-plugin-base` và `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) và
[appimagetool](https://github.com/AppImage/appimagetool). Đặt hai công cụ cuối
vào `PATH`, hoặc truyền `-Plinuxdeploy=/path/to/linuxdeploy` và
`-Pappimagetool=/path/to/appimagetool`. Hãy dựng trên bản phân phối cũ nhất bạn
muốn hỗ trợ, vì các thư viện đóng gói kèm quyết định phiên bản glibc tối thiểu;
bản phát hành dùng Ubuntu 22.04.

## Đưa tệp có sẵn vào

Bạn đã có tệp nằm trong một kênh, nhóm hoặc Tin nhắn đã lưu? Chuyển tiếp chúng vào
ổ đĩa mà TeleDrive đã tạo và chúng sẽ xuất hiện trong ứng dụng sau lần đồng bộ
tiếp theo. Việc chuyển tiếp diễn ra trên máy chủ Telegram, nên không có gì phải
tải xuống hay tải lên lại, và tệp ở mọi kích thước đều được chuyển trong vài giây.

Chọn tin nhắn trong ứng dụng Telegram, chuyển tiếp chúng vào kênh TeleDrive của
bạn, rồi kéo xuống để làm mới trong TeleDrive.

Những điều cần biết với tệp được chuyển tiếp:

- Chỉ những tin nhắn được gửi **dưới dạng tài liệu** mới được nhận. Ảnh hoặc video
  gửi theo cách thông thường đã bị Telegram nén thành tin nhắn phương tiện, và
  chúng sẽ bị bỏ qua. Hãy chuyển tiếp bản tệp gốc.
- **Chú thích bị thay thế.** TeleDrive lưu tên, thư mục và cờ của mỗi tệp trong
  chú thích, nên lần đổi tên, di chuyển hoặc chuyển vào thùng rác đầu tiên sẽ ghi
  đè mọi văn bản mà tin nhắn có.
- **Không có checksum được ghi lại**, vì tệp không bao giờ được đọc trên máy. Tính
  năng phát hiện trùng lặp không thể đối chiếu tệp được chuyển tiếp, nên tải lên
  cùng tệp đó sau này sẽ tạo bản sao thứ hai.
- Tệp nằm ở thư mục gốc của ổ đĩa và không được mã hóa, vì chúng vốn đã được lưu
  như vậy. Sau đó hãy di chuyển chúng vào thư mục trong ứng dụng.

## Kiến trúc

Kotlin Multiplatform với Clean Architecture và MVVM. Quy tắc phụ thuộc là
`presentation -> domain <- data`, với `core` được hai bên dùng chung. Không kiểu
TDLib nào ra khỏi `core/telegram`. Gần như mọi thứ nằm trong mã chung; mỗi nền
tảng chỉ đóng góp phần mà bên kia không thể dùng chung, như worker, Keystore,
DPAPI hay kho khóa tệp trên máy tính, và vỏ ứng dụng.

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

Công nghệ: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib và tdlight.

## Mô hình bảo mật

| Lớp | Những gì được bảo vệ |
| --- | --- |
| Trên thiết bị | Cơ sở dữ liệu TDLib, thông tin đăng nhập Telegram và thông tin proxy đã lưu được niêm phong bằng một khóa ngẫu nhiên do nền tảng bảo vệ (Android Keystore, Windows DPAPI, hoặc khóa tệp cục bộ trên Linux và macOS). Hình thu nhỏ được mã hóa AES-GCM theo mặc định. Chỉ mục Room (tên tệp, cấu trúc thư mục, đường dẫn cục bộ và mã hash) là SQLite dạng văn bản thuần, được bảo vệ bởi sandbox ứng dụng Android hoặc quyền tài khoản trên máy tính, nên ai sao chép dữ liệu ứng dụng có thể đọc siêu dữ liệu đó. |
| Trong Telegram | Khi bật mã hóa, kênh chỉ chứa dữ liệu đã niêm phong, tên tệp ngẫu nhiên, chú thích được mã hóa và cây thư mục được mã hóa. |
| Quản lý khóa | Khóa nội dung là ngẫu nhiên, được bảo vệ bằng khóa chính của nền tảng, và không bao giờ rời thiết bị ở dạng không được bảo vệ. |
| Khôi phục | Khóa nội dung được sao lưu vào kênh của bạn, niêm phong bằng cụm mật khẩu (PBKDF2, 600k vòng lặp). Khôi phục nó trên thiết bị mới sẽ mở khóa mọi thứ. |

Người đọc kênh mà không có khóa của bạn chỉ biết được số lượng tệp, kích thước và
dấu thời gian. Cụm mật khẩu không có cách đặt lại, và đó chính là mục đích, nên
hãy đặt gợi ý khi tạo và đừng ghi cụm mật khẩu vào gợi ý.

## Điều cần biết

- Hãy đổi tên ổ đĩa trong TeleDrive, không phải trong Telegram. Ứng dụng tìm ổ
  đĩa của bạn qua tên kênh bắt đầu bằng `TeleDrive` và thẻ `#teledrive-storage`
  trong phần mô tả, nên hãy giữ cả hai.
- Người được bạn chia sẻ ổ đĩa sẽ thấy mọi thứ trong đó, kể cả tệp ẩn, đã lưu
  trữ và trong thùng rác. Họ cần cụm mật khẩu của bạn để mở tệp được mã hóa.
- Tệp vượt giới hạn mỗi tệp của Telegram được lưu thành nhiều tin nhắn, nên mở nó
  trong ứng dụng Telegram sẽ thấy các phần thay vì toàn bộ tệp. Chỉ TeleDrive ghép
  chúng lại.
- Phát trực tuyến xác thực các khung hình đang phát, không phải toàn bộ tệp. Tải
  xuống thì xác minh mọi thứ, nên hãy dùng nó khi tính toàn vẹn quan trọng hơn bắt
  đầu nhanh.
- Telegram không thể đổi tên tài liệu bên trong tin nhắn đã gửi, nên đổi tên sẽ
  cập nhật bản kê trong chú thích, là thứ mà việc tạo lại chỉ mục đọc.
- TDLib không thể tiếp tục một lượt tải lên đơn lẻ, nên tạm dừng một tệp vừa trong
  một tin nhắn sẽ khiến nó bắt đầu lại. Tải lên được chia phần sẽ tiếp tục từ phần
  hoàn tất cuối cùng, và tải xuống luôn tiếp tục được.

## Kiểm thử

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Đóng góp

Chào đón issue và pull request. Giữ nguyên quy tắc phụ thuộc, theo đúng phong cách
mã xung quanh, và thêm kiểm thử cho các thay đổi trong gói domain hoặc crypto của
`shared/`.

## Giấy phép

[Apache License 2.0](../LICENSE).

TDLib dùng giấy phép BSL-1.0. Wrapper Android dựng sẵn (`tdlibx/td`) dùng Apache-2.0.

---

<div align="center">
<sub>TeleDrive là dự án độc lập, không liên kết với Telegram và không được Telegram bảo trợ.</sub>
</div>
