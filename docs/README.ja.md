<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · 日本語 · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive アイコン">

# TeleDrive

非公開の Telegram チャンネルをストレージとして使い、ファイルをバックアップして閲覧できます。

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#動作要件)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#動作要件)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#動作要件)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#動作要件)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>


---

## 目次

- [概要](#概要) · [機能](#機能) · [スクリーンショット](#スクリーンショット)
- **インストール**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [動作要件](#動作要件) · [はじめに](#はじめに) · [デスクトップアプリのパッケージング](#デスクトップアプリのパッケージング)
- [既存ファイルの取り込み](#既存ファイルの取り込み) · [知っておきたいこと](#知っておきたいこと)
- [アーキテクチャ](#アーキテクチャ) · [セキュリティモデル](#セキュリティモデル) · [テスト](#テスト)
- [コントリビュート](#コントリビュート) · [ライセンス](#ライセンス)

---

## 概要

TeleDrive は、あなた自身のアカウント上の非公開 Telegram チャンネルにファイルを保存します。
TeleDrive のサーバーはなく、私たちのサービスでアカウントを作る必要もありません。
アプリはローカルにインデックスを保持するため、閲覧や検索は高速で、オフラインでも動作します。

Android アプリと、Windows、Linux x86_64、macOS のデスクトップアプリは、1 つの
Compose Multiplatform のコードベースから提供されます。ストレージエンジン、暗号化、
転送、UI 層全体を共有し、どれも同じドライブを閲覧できます。

## 機能

- **自動バックアップ**: 選んだフォルダを自動でアップロードします。スケジュールや除外パターンを設定でき、Android では Wi-Fi と充電の条件も指定できます。フォルダごとに、変更されたファイルの全バージョンを保持するか置き換えるかを選べます
- **ファイルサイズ無制限**: Telegram のメッセージ上限に関係なく、20 GB の動画もアプリでは 1 つのファイルです
- **暗号化**: ファイル本体、名前、キャプション、フォルダツリーを AES-256-GCM で暗号化 (任意)。ドライブごとにオンにでき、新しいドライブには専用のキーとパスフレーズがあります
- **ファイル管理**: フォルダ、お気に入り、非表示とアーカイブ、ゴミ箱、一括操作
- **ストリーミング**: 動画や音声を Telegram から直接、シークしながら再生できます。暗号化されたファイルも対応
- **プレビュー**: 画像、テキスト、ZIP の中身をアプリ内で開けます。Android では PDF も対応
- **複数のドライブ**: 1 つのアカウントで、個人用、仕事用、写真用などのチャンネルを分けて使え、それぞれが自分のフォルダをバックアップします
- **共有ドライブ**: ユーザー名、ユーザー ID、招待リンクで、ほかの人にドライブへのアクセスを許可できます。閲覧のみか編集可能かを選べます
- **共有**: Android の共有メニューからファイルを受け取れます。同じデータが 2 回アップロードされることはありません
- **転送**: 一時停止と再開ができる並列キューで、再起動後も続きから処理します
- **復元**: 再インストールしてログインし、パスフレーズを入力すれば、ドライブ全体が戻ります
- **デバイスのセキュリティ**: 生体認証によるアプリのロック、スクリーンショットのブロック、暗号化されたローカルキャッシュ

## スクリーンショット

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="ホーム"> <img src="../.github/screenshots/2.png" width="24%" alt="ファイル"> <img src="../.github/screenshots/3.png" width="24%" alt="ギャラリー"> <img src="../.github/screenshots/4.png" width="24%" alt="設定">
</div>

## インストール

### Windows

[リリースページ](../../../releases)から `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` をダウンロードして
実行します。管理者の確認なしでユーザーごとにインストールされ、スタートメニューと
デスクトップにショートカットが追加されます。アンインストールは Windows の設定から行えます。
セッションと設定は `%APPDATA%\TeleDrive` に保存され、再インストール後も残ります。

### Linux (x86_64)

[リリースページ](../../../releases)からダウンロードします。必要なものはすべて含まれて
いるため、ほかにインストールするものはありません。

**AppImage** (2022 年以降のほとんどのディストリビューション)

1. `TeleDrive-<version>-x86_64.AppImage` をダウンロードします。
2. 実行可能にします: 右クリック → **プロパティ** → **プログラムとして実行可能**
   にするか、`chmod +x TeleDrive-<version>-x86_64.AppImage` を実行します。
3. ダブルクリックします。

**.deb** (Ubuntu 24.04、Debian 13 以降)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

その後、アプリケーションメニューから TeleDrive を開きます。

セッションと設定は `~/.local/share/TeleDrive` に保存されます。

### macOS (Apple Silicon)

[リリースページ](../../../releases)から `TeleDrive-<version>.dmg` をダウンロードして開き、
TeleDrive をアプリケーションフォルダにドラッグします。TeleDrive が使う Telegram の
ネイティブライブラリに Intel Mac 版がないため、Apple Silicon 専用です。

アプリは Apple Developer ID で署名されていないため、初回起動時に Gatekeeper に
ブロックされます。隔離フラグを一度消去すれば、以後は通常どおり開けます:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

セッションと設定は `~/Library/Application Support/TeleDrive` に保存されます。

メディアのプレビューは追加設定なしで使えます。Windows 版と同様に libVLC を同梱して
いるため、ほかにインストールするものはありません。万一読み込めない場合は
`/Applications` の VLC を使い、それも失敗した場合でもアプリは起動し、閲覧、
アップロード、ダウンロードができます。プレビューは既定のアプリでファイルを開く
方法に切り替わります。

### Android

[リリースページ](../../../releases)から APK を入手します。ビルドは CPU アーキテクチャ
ごとに分かれているため、デバイスに合うものを選んでください:

| APK | 使う場面 |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | ここ数年のほぼすべてのスマートフォン |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | 古い 32 ビットデバイス |
| `TeleDrive-<version>-x86_64-release.apk` | 64 ビットエミュレーターと x86 Chromebook |
| `TeleDrive-<version>-x86-release.apk` | 32 ビット x86 (古いエミュレーター以外ではまれ) |
| `TeleDrive-<version>-universal-release.apk` | どれか分からない場合や、特殊な環境にインストールする場合 |

ユニバーサル版はすべてのアーキテクチャを含むため、予備として必要な場合を除き、
特定のビルドを選んでください。サイズの大半は、アプリの基盤である Telegram 公式
ライブラリ TDLib です。

## 動作要件

- Android 8.0 (API 26) 以降、64 ビット版 Windows 10 以降、Linux x86_64、または
  Apple Silicon の macOS
- Telegram アカウント
- 自分の Telegram API 認証情報 ([my.telegram.org](https://my.telegram.org) の
  *API development tools* で無料で取得できます)

認証情報の取得方法: [my.telegram.org](https://my.telegram.org) にログインし、
*API development tools* を開いて、アプリ名と短い名前を入力します。妥当な名前なら
何でもよく、プラットフォームと説明は関係ありません。すると **api_id** と
**api_hash** が表示されます。TeleDrive の初回起動時に求められるのはこの 2 つです。

API ID とハッシュは実行時に入力し、デバイス上に暗号化して保存されます。アプリに
同梱されたり、ログに書き込まれたり、Telegram 以外に送信されたりすることはありません。
共有ではなくあなた専用の認証情報なので、利用状況がほかの人と合算されることはなく、
ほかの人の利用制限があなたに影響することもありません。

## はじめに

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

その後、アプリで次の操作を行います:

1. API ID とハッシュを入力します。
2. 電話番号とログインコードでログインするか、**QR コードでログイン** を選びます。
   同じデバイスに Telegram がインストールされている場合は、QR の代わりに
   **Telegram で確認** ボタンが表示されるため、スキャンは不要です。
3. バックアップするフォルダを選びます。
4. 必要に応じて **アップロードを暗号化** をオンにし、復元用パスフレーズを設定します。

TDLib のネイティブライブラリはすべてのプラットフォームでビルド済みのものを使います:
Android では JitPack 経由の [`tdlibx/td`](https://github.com/tdlibx/td) AAR、
デスクトップ (Windows、Linux、Apple Silicon の macOS) では
[tdlight](https://github.com/tdlight-team/tdlight-java) を使うため、ネイティブの
ツールチェーンは不要です。ビルドはホストに合うネイティブライブラリを選ぶので、
パッケージに不要なセットが含まれることはありません。

### デスクトップアプリのパッケージング

パッケージングには jpackage を使いますが、Android Studio のランタイムには含まれて
いません。グローバルの `~/.gradle/gradle.properties` に `desktopJavaHome` プロパティを
設定して完全な JDK を指定し、次を実行します:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` は `desktop/build/deb/teledrive_<version>_amd64.deb` を生成します。
jlink で JVM ランタイムを組み込み、Debian の依存関係を宣言するため、エンド
ユーザーは `sudo apt install ./teledrive_<version>_amd64.deb` を実行するだけです。
Linux では libVLC は同梱されず、パッケージの依存関係としてインストールされます。

`packageAppImage` は同じアプリフォルダから
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` を生成し、ビルドマシンに
インストールされた libVLC と、そのプラグインに必要なライブラリを同梱します。
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh)
を実行するため、`patchelf`、`desktop-file-utils`、`libvlc5`、`libvlccore9`、
`vlc-plugin-base`、`vlc-plugin-video-output` の各パッケージ、
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy)、
[appimagetool](https://github.com/AppImage/appimagetool) が必要です。最後の 2 つは
`PATH` に置くか、`-Plinuxdeploy=/path/to/linuxdeploy` と
`-Pappimagetool=/path/to/appimagetool` を渡してください。同梱ライブラリが必要な
glibc の最小バージョンを決めるため、サポートしたい最も古いディストリビューションで
ビルドしてください。リリースビルドは Ubuntu 22.04 を使っています。

## 既存ファイルの取り込み

チャンネル、グループ、保存済みメッセージにすでにファイルがありますか？ TeleDrive が
作成したドライブに転送すれば、次の同期後にアプリに表示されます。転送は Telegram の
サーバー上で行われるため、再ダウンロードや再アップロードは発生せず、どんなサイズの
ファイルも数秒で移せます。

Telegram アプリでメッセージを選択して TeleDrive のチャンネルに転送し、TeleDrive で
下にスワイプして更新します。

転送したファイルについての注意点:

- 取り込まれるのは **ファイルとして** 送信されたメッセージだけです。通常の方法で
  送信した写真や動画は Telegram によって圧縮されたメディアメッセージになっており、
  スキップされます。代わりに元のファイル版を転送してください。
- **キャプションは置き換えられます。** TeleDrive は各ファイルの名前、フォルダ、
  フラグをキャプションに保存するため、最初の名前変更、移動、ゴミ箱への移動で
  メッセージの元のテキストは上書きされます。
- ファイルをローカルで読み取らないため、**チェックサムは記録されません**。重複の
  検出は転送したファイルに一致しないので、後で同じファイルをアップロードすると
  2 つ目のコピーが作成されます。
- ファイルはドライブのルートに置かれ、暗号化されないままです。もともとその状態で
  保存されていたためです。後でアプリからフォルダに移動してください。

## アーキテクチャ

Clean Architecture と MVVM を採用した Kotlin Multiplatform です。依存関係のルールは
`presentation -> domain <- data` で、`core` は両側で共有されます。TDLib の型が
`core/telegram` の外に出ることはありません。ほぼすべてが共通コードにあり、各
プラットフォームは、ワーカー、Keystore、DPAPI やデスクトップのファイルキーストア、
アプリのシェルなど、相手と共有できない部分だけを提供します。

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

技術スタック: Kotlin Multiplatform、Coroutines、Compose Multiplatform、Material 3
Expressive、Koin、Room KMP、DataStore、WorkManager、Paging 3、Media3、Coil、
TDLib、tdlight。

## セキュリティモデル

| 層 | 保護される内容 |
| --- | --- |
| デバイス上 | TDLib データベース、Telegram の認証情報、保存したプロキシの認証情報は、プラットフォームで保護されたランダムなキー (Android Keystore、Windows DPAPI、Linux と macOS ではローカルのファイルキー) で暗号化されます。サムネイルは既定で AES-GCM で暗号化されます。Room のインデックス (ファイル名、フォルダ構成、ローカルパス、ハッシュ) は暗号化されていない SQLite で、Android のアプリサンドボックスまたはデスクトップのアカウント権限で保護されます。そのため、アプリのデータをコピーした人はこのメタデータを読み取れます。 |
| Telegram 上 | 暗号化がオンの場合、チャンネルには暗号化されたデータ、ランダムなファイル名、暗号化されたキャプション、暗号化されたフォルダツリーのみが保存されます。 |
| キーの管理 | コンテンツキーはランダムで、プラットフォームのマスターキーで保護され、保護されていない状態でデバイスの外に出ることはありません。 |
| 復元 | コンテンツキーはパスフレーズで暗号化されて (PBKDF2、60 万回の反復) チャンネルにバックアップされます。新しいデバイスで復元すれば、すべてのロックが解除されます。 |

キーを持たずにチャンネルを読んだ人にわかるのは、ファイル数、サイズ、タイムスタンプ
だけです。パスフレーズはリセットできません。それが狙いなので、作成時にヒントを
設定し、ヒントにはパスフレーズを含めないでください。

## 知っておきたいこと

- ドライブ名は Telegram ではなく TeleDrive で変更してください。アプリは
  `TeleDrive` で始まるチャンネル名と、説明欄の `#teledrive-storage` タグで
  ドライブを見つけるため、両方とも残しておいてください。
- ドライブを共有した相手は、非表示、アーカイブ済み、ゴミ箱のファイルを含め、
  その中のすべてを見られます。暗号化されたファイルを開くにはあなたの
  パスフレーズが必要です。
- Telegram のファイルごとの上限を超えるファイルは複数のメッセージとして保存される
  ため、Telegram アプリで開くとファイル全体ではなく各パーツが表示されます。元に
  戻せるのは TeleDrive だけです。
- ストリーミングでは、ファイル全体ではなく再生するフレームを検証します。ダウンロード
  ではすべてを検証するため、すぐに再生を始めるより完全性が重要な場合はダウンロードを
  使ってください。
- Telegram では送信済みメッセージ内のファイル名を変更できないため、名前を変更すると
  キャプションのマニフェストが更新されます。インデックスの再構築はこれを読み取ります。
- TDLib は単一のアップロードを再開できないため、1 つのメッセージに収まるアップロードを
  一時停止すると最初からやり直しになります。分割アップロードは最後に完了したパーツから
  再開し、ダウンロードは常に再開できます。

## テスト

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## コントリビュート

Issue やプルリクエストを歓迎します。依存関係のルールを守り、周囲のコードスタイルに
合わせ、`shared/` の domain または crypto パッケージを変更する場合はテストを追加して
ください。

## ライセンス

[Apache License 2.0](../LICENSE)。

TDLib は BSL-1.0 です。ビルド済みの Android ラッパー (`tdlibx/td`) は Apache-2.0 です。

---

<div align="center">
<sub>TeleDrive は独立したプロジェクトであり、Telegram との提携や承認を受けたものではありません。</sub>
</div>
