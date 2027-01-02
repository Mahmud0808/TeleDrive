<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · 简体中文 · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive icon">

# TeleDrive

使用私有 Telegram 频道作为存储，备份并浏览你的文件。

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#系统要求)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#系统要求)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#系统要求)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#系统要求)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## 目录

- [关于](#关于) · [功能](#功能) · [截图](#截图)
- **安装**：[Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [系统要求](#系统要求) · [快速开始](#快速开始) · [打包桌面应用](#打包桌面应用)
- [导入已有文件](#导入已有文件) · [须知](#须知)
- [架构](#架构) · [安全模型](#安全模型) · [测试](#测试)
- [参与贡献](#参与贡献) · [许可证](#许可证)

---

## 关于

TeleDrive 把你的文件存放在你自己账号下的私有 Telegram 频道里。没有 TeleDrive 服务器，也不用在我们这里注册账号。应用在本地保留一份索引，因此浏览和搜索保持快速，并且可以离线使用。

同一套 Compose Multiplatform 代码库构建出 Android 应用，以及 Windows、Linux x86_64 和 macOS 桌面应用。它们共用存储引擎、加密、传输和整个 UI 层，并且都浏览同一个云盘。

## 功能

- **自动备份**：所选文件夹会自动上传，支持定时计划和排除规则，Android 上还支持 Wi-Fi 和充电规则，每个文件夹可保留已更改文件的所有版本或直接替换
- **无文件大小限制**：20 GB 的视频在应用里就是一个文件，不受 Telegram 单条消息上限的影响
- **加密**：可选的 AES-256-GCM，用于文件内容、文件名、说明文字和文件夹树
- **文件管理**：文件夹、收藏、隐藏和已归档项目、回收站以及批量操作
- **流式播放**：视频和音频直接从 Telegram 播放，支持拖动进度，加密文件也不例外
- **预览**：图片、文本和 ZIP 内容可直接在应用内打开，Android 上 PDF 也可以
- **多个云盘**：在同一账号下为个人、工作或照片使用各自独立的频道
- **共享云盘**：通过用户名、用户 ID 或邀请链接让其他人访问云盘，可设为仅查看或可编辑
- **分享**：文件可从 Android 分享菜单传入，内容相同的文件不会重复上传
- **传输**：并行队列，支持暂停和继续，重启后依然有效
- **恢复**：重新安装、登录、输入你的口令，整个云盘就回来了
- **设备安全**：生物识别应用锁、截屏拦截和加密的本地缓存

## 截图

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="主页"> <img src="../.github/screenshots/2.png" width="24%" alt="文件"> <img src="../.github/screenshots/3.png" width="24%" alt="图库"> <img src="../.github/screenshots/4.png" width="24%" alt="设置">
</div>

## 安装

### Windows

从[发布页](../../../releases)下载 `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` 并运行。它按用户安装，无需管理员权限，会添加开始菜单和桌面快捷方式，并可在 Windows 设置中卸载。你的会话和设置保存在 `%APPDATA%\TeleDrive`，重新安装后依然保留。

### Linux (x86_64)

从[发布页](../../../releases)下载。所有依赖都已包含，无需再安装其他东西。

**AppImage**（2022 年及以后的大多数发行版）

1. 下载 `TeleDrive-<version>-x86_64.AppImage`。
2. 赋予可执行权限：右键 → **属性** → **允许作为程序执行文件**，或运行 `chmod +x TeleDrive-<version>-x86_64.AppImage`。
3. 双击运行。

**.deb**（Ubuntu 24.04、Debian 13 或更新版本）

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

然后从应用程序菜单打开 TeleDrive。

你的会话和设置保存在 `~/.local/share/TeleDrive`。

### macOS (Apple Silicon)

从[发布页](../../../releases)下载 `TeleDrive-<version>.dmg`，打开后把 TeleDrive 拖到“应用程序”。该构建仅支持 Apple Silicon，因为 TeleDrive 使用的 Telegram 原生库没有 Intel Mac 版本。

应用没有使用 Apple Developer ID 签名，所以 Gatekeeper 会在首次启动时拦截它。清除一次隔离标记，之后就能正常打开：

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

你的会话和设置保存在 `~/Library/Application Support/TeleDrive`。

媒体预览开箱即用。和 Windows 版一样，应用自带 libVLC，无需再安装其他东西。如果它加载失败，会改用 `/Applications` 中的 VLC；若也没有，应用仍可打开、浏览、上传和下载，只是预览会退而用默认应用打开文件。

### Android

从[发布页](../../../releases)获取 APK。构建按 CPU 架构拆分，请选择与你的设备匹配的版本：

| APK | 适用情况 |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | 近几年的几乎所有手机 |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | 较旧的 32 位设备 |
| `TeleDrive-<version>-x86_64-release.apk` | 64 位模拟器和 x86 Chromebook |
| `TeleDrive-<version>-x86-release.apk` | 32 位 x86，除较旧的模拟器外很少见 |
| `TeleDrive-<version>-universal-release.apk` | 你不确定选哪个，或在特殊环境中侧载 |

通用版同时包含所有架构，所以除非需要兜底，否则请优先选择对应架构的版本。它的大部分体积来自 TDLib，也就是应用所基于的 Telegram 官方库。

## 系统要求

- Android 8.0（API 26）或更高版本，64 位 Windows 10+，Linux x86_64，或 Apple Silicon 上的 macOS
- 一个 Telegram 账号
- 你自己的 Telegram API 凭据，可在 [my.telegram.org](https://my.telegram.org) 的 *API development tools* 下免费获取

获取凭据的方法：登录 [my.telegram.org](https://my.telegram.org)，打开 *API development tools*，填写应用名称和简称。任何合理的内容都可以，平台和描述无关紧要。页面随后会显示 **api_id** 和 **api_hash**，也就是 TeleDrive 首次启动时要求输入的内容。

API ID 和 hash 在运行时输入，并加密保存在设备上。它们不会被打包进应用、写入日志，也不会发送到 Telegram 以外的任何地方。由于它们属于你自己而非共享，你的用量不会与其他人合并，别人触发的频率限制也不会影响你。

## 快速开始

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

然后在应用中：

1. 输入你的 API ID 和 hash。
2. 登录，可以使用手机号和登录验证码，也可以选择**通过二维码登录**。如果同一设备上装有 Telegram，二维码这一步会改为提供**在 Telegram 中确认**按钮，无需扫描。
3. 选择要备份的文件夹。
4. 可选：启用**加密上传**并设置恢复口令。

TDLib 原生库在所有平台上都是预编译的：Android 上通过 JitPack 使用 [`tdlibx/td`](https://github.com/tdlibx/td) AAR，桌面端（Windows、Linux 和 Apple Silicon macOS）使用 [tdlight](https://github.com/tdlight-team/tdlight-java)，因此不需要原生工具链。构建会选取与主机匹配的原生库，所以安装包不会带上用不到的那一套。

### 打包桌面应用

打包由 jpackage 完成，而 Android Studio 自带的运行时不包含它。请在全局的 `~/.gradle/gradle.properties` 中用 `desktopJavaHome` 属性把构建指向完整的 JDK，然后：

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` 会生成 `desktop/build/deb/teledrive_<version>_amd64.deb`。它通过 jlink 内嵌 JVM 运行时，并声明了 Debian 依赖，所以最终用户只需运行 `sudo apt install ./teledrive_<version>_amd64.deb`。Linux 上不打包 libVLC，而是作为软件包依赖安装。

`packageAppImage` 会基于同一个应用文件夹生成 `desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage`，并打包构建机器上已安装的 libVLC 及其插件所需的库。它运行 [`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh)，该脚本需要 `patchelf`、`desktop-file-utils`、`libvlc5`、`libvlccore9`、`vlc-plugin-base` 和 `vlc-plugin-video-output` 软件包、[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) 以及 [appimagetool](https://github.com/AppImage/appimagetool)。把最后两个放进 `PATH`，或传入 `-Plinuxdeploy=/path/to/linuxdeploy` 和 `-Pappimagetool=/path/to/appimagetool`。请在你想支持的最旧发行版上构建，因为打包的库决定了最低 glibc 版本；发布构建使用 Ubuntu 22.04。

## 导入已有文件

频道、群组或“已保存的消息”里已经有文件了？把它们转发到 TeleDrive 创建的云盘，下次同步后就会出现在应用中。转发在 Telegram 服务器上完成，所以不会重新下载或上传，任意大小的文件几秒钟就能转过来。

在 Telegram 应用中选中消息，转发到你的 TeleDrive 频道，然后在 TeleDrive 中下拉刷新。

转发文件的注意事项：

- 只有**以文档形式**发送的消息会被收录。以普通方式发送的照片或视频已被 Telegram 压缩成媒体消息，这类消息会被跳过。请转发原始文件版本。
- **说明文字会被替换。**TeleDrive 把每个文件的名称、文件夹和标记存放在说明文字里，所以第一次重命名、移动或移入回收站时，会覆盖消息原有的文字。
- **不会记录校验和**，因为文件从未在本地读取。重复检测无法匹配转发的文件，所以之后再上传同一个文件会产生第二份副本。
- 文件会放在云盘根目录且保持未加密，因为它们本来就是这样存储的。之后请在应用中把它们移入文件夹。

## 架构

Kotlin Multiplatform，采用 Clean Architecture 和 MVVM。依赖规则是 `presentation -> domain <- data`，`core` 由两侧共用。TDLib 的类型不会离开 `core/telegram`。几乎所有内容都在公共代码中；各平台只提供对方无法共享的部分，比如 worker、Keystore、DPAPI 或桌面文件密钥存储，以及应用外壳。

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

技术栈：Kotlin Multiplatform、Coroutines、Compose Multiplatform、Material 3 Expressive、Koin、Room KMP、DataStore、WorkManager、Paging 3、Media3、Coil、TDLib 和 tdlight。

## 安全模型

| 层级 | 保护内容 |
| --- | --- |
| 设备上 | TDLib 数据库、Telegram 凭据和已保存的代理凭据用随机密钥封存，该密钥由平台封装（Android Keystore、Windows DPAPI，或 Linux 和 macOS 上的本地文件密钥）。缩略图默认使用 AES-GCM 加密。Room 索引（文件名、文件夹结构、本地路径和哈希）是未加密的 SQLite，由 Android 应用沙盒或桌面账户权限保护，因此复制应用数据的人可以读取这些元数据。 |
| Telegram 中 | 开启加密后，频道里只有封存的字节、随机文件名、加密的说明文字和加密的文件夹树。 |
| 密钥保管 | 内容密钥是随机生成的，由平台主密钥封装，不会以未封装的形式离开设备。 |
| 恢复 | 内容密钥备份在你的频道中，用你的口令封存（PBKDF2，60 万次迭代）。在新设备上恢复它即可解锁一切。 |

没有你的密钥就读取频道的人，只能知道文件数量、大小和时间戳。口令无法重置，这正是设计目的，所以创建时请设置提示，并且不要把口令写进提示里。

## 须知

- 请在 TeleDrive 中重命名云盘，不要在 Telegram 中改名。应用通过以 `TeleDrive` 开头的频道名称和简介中的 `#teledrive-storage` 标签来查找你的云盘，所以两者都要保留。
- 与你共享云盘的人可以看到其中的所有内容，包括已隐藏、已归档和回收站中的文件。打开加密文件需要你的口令。
- 超过 Telegram 单文件上限的文件会存为多条消息，所以在 Telegram 应用中打开它只会看到各个部分，而不是完整文件。只有 TeleDrive 会把它重新拼合。
- 流式播放只验证它所播放的帧，而不是整个文件。下载会验证全部内容，所以当完整性比起步快更重要时请使用下载。
- Telegram 无法重命名已发送消息中的文档，所以重命名会更新说明文字清单，重建时读取的正是它。
- TDLib 无法续传单次上传，所以暂停一个能放进单条消息的上传会让它重新开始。分片上传会从最后一个完成的分片继续，下载则始终可以继续。

## 测试

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## 参与贡献

欢迎提交 issue 和 pull request。请保持依赖规则不变，与周围代码风格一致，并为 `shared/` 中 domain 或 crypto 包的改动添加测试。

## 许可证

[Apache License 2.0](../LICENSE)。

TDLib 为 BSL-1.0。预编译的 Android 封装（`tdlibx/td`）为 Apache-2.0。

---

<div align="center">
<sub>TeleDrive 是一个独立项目，与 Telegram 无关联，也未获得 Telegram 的认可。</sub>
</div>
