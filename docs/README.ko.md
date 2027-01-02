<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · 한국어</p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="TeleDrive 아이콘">

# TeleDrive

비공개 Telegram 채널을 저장소로 사용해 파일을 백업하고 탐색하세요.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#요구-사항)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#요구-사항)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#요구-사항)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#요구-사항)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## 목차

- [소개](#소개) · [기능](#기능) · [스크린샷](#스크린샷)
- **설치**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [요구 사항](#요구-사항) · [시작하기](#시작하기) · [데스크톱 앱 패키징](#데스크톱-앱-패키징)
- [기존 파일 가져오기](#기존-파일-가져오기) · [알아 두면 좋은 점](#알아-두면-좋은-점)
- [아키텍처](#아키텍처) · [보안 모델](#보안-모델) · [테스트](#테스트)
- [기여하기](#기여하기) · [라이선스](#라이선스)

---

## 소개

TeleDrive는 내 계정의 비공개 Telegram 채널에 파일을 저장합니다.
TeleDrive 서버도 없고, 따로 만들어야 하는 계정도 없습니다. 앱은 기기에 색인을
유지하므로 탐색과 검색이 빠르고 오프라인에서도 동작합니다.

하나의 Compose Multiplatform 코드베이스로 Android 앱과 Windows, Linux x86_64,
macOS 데스크톱 앱을 만듭니다. 모두 저장 엔진, 암호화, 전송, UI 계층 전체를
공유하며, 같은 드라이브를 탐색합니다.

## 기능

- **자동 백업**: 선택한 폴더가 일정과 제외 패턴에 따라 자동으로 업로드되며, Android에서는 Wi-Fi 및 충전 규칙도 적용됩니다. 폴더마다 변경된 파일의 모든 버전을 유지하거나 바꾸도록 설정할 수 있습니다
- **파일 크기 제한 없음**: Telegram의 메시지당 한도와 관계없이 20 GB 동영상도 앱에서는 하나의 파일입니다
- **암호화**: 파일 내용, 이름, 캡션, 폴더 트리에 선택적으로 AES-256-GCM을 적용합니다. 드라이브별로 켤 수 있고, 새 드라이브는 자체 키와 암호 문구를 가집니다
- **파일 관리**: 폴더, 즐겨찾기, 숨김 및 보관 항목, 휴지통, 일괄 작업
- **스트리밍**: 암호화된 파일을 포함해 동영상과 오디오를 Telegram에서 바로 재생하고 탐색할 수 있습니다
- **미리보기**: 이미지, 텍스트, ZIP 내용을 앱 안에서 열고, Android에서는 PDF도 열 수 있습니다
- **여러 드라이브**: 한 계정에서 개인, 업무, 사진용 채널을 따로 두고 각각 자체 폴더를 백업합니다
- **공유 드라이브**: 사용자 이름, 사용자 ID 또는 초대 링크로 다른 사람에게 드라이브 접근 권한을 줍니다. 보기 전용이나 편집 가능으로 설정할 수 있습니다
- **공유**: Android 공유 시트로 파일을 받으며, 같은 내용은 두 번 업로드하지 않습니다
- **전송**: 재부팅 후에도 유지되는 일시정지와 재개를 지원하는 병렬 대기열
- **복구**: 다시 설치하고 로그인한 뒤 암호 문구를 입력하면 드라이브 전체가 돌아옵니다
- **기기 보안**: 생체 인식 앱 잠금, 스크린샷 차단, 암호화된 기기 캐시

## 스크린샷

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="홈"> <img src="../.github/screenshots/2.png" width="24%" alt="파일"> <img src="../.github/screenshots/3.png" width="24%" alt="갤러리"> <img src="../.github/screenshots/4.png" width="24%" alt="설정">
</div>

## 설치

### Windows

[릴리스 페이지](../../../releases)에서 `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe`를 다운로드하여
실행하세요. 관리자 권한 요청 없이 사용자별로 설치되고, 시작 메뉴와 바탕 화면
바로가기를 추가하며, Windows 설정에서 제거할 수 있습니다. 세션과 설정은
`%APPDATA%\TeleDrive`에 저장되며 다시 설치해도 유지됩니다.

### Linux (x86_64)

[릴리스 페이지](../../../releases)에서 다운로드하세요. 필요한 것이 모두 포함되어
있어 따로 설치할 것이 없습니다.

**AppImage** (2022년 이후의 대부분 배포판)

1. `TeleDrive-<version>-x86_64.AppImage`를 다운로드합니다.
2. 실행 권한을 줍니다: 마우스 오른쪽 클릭 → **속성** → **프로그램으로 파일 실행
   허용**, 또는 `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. 더블 클릭합니다.

**.deb** (Ubuntu 24.04, Debian 13 이상)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

그런 다음 애플리케이션 메뉴에서 TeleDrive를 여세요.

세션과 설정은 `~/.local/share/TeleDrive`에 저장됩니다.

### macOS (Apple Silicon)

[릴리스 페이지](../../../releases)에서 `TeleDrive-<version>.dmg`를 다운로드하여
열고 TeleDrive를 응용 프로그램으로 드래그하세요. TeleDrive가 사용하는 Telegram
네이티브 라이브러리에 Intel Mac 빌드가 없어서 Apple Silicon 전용입니다.

앱이 Apple Developer ID로 서명되지 않아 처음 실행할 때 Gatekeeper가 차단합니다.
격리 플래그를 한 번 지우면 그 후로는 정상적으로 열립니다:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

세션과 설정은 `~/Library/Application Support/TeleDrive`에 저장됩니다.

미디어 미리보기는 바로 동작합니다. Windows 빌드처럼 앱에 자체 libVLC가 포함되어
있어 따로 설치할 것이 없습니다. 불러오기에 실패하면 `/Applications`의 VLC를
대신 사용하고, 그것도 없으면 앱은 그대로 열리고 탐색, 업로드, 다운로드가
가능하며 미리보기는 기본 애플리케이션으로 파일을 여는 방식으로 대체됩니다.

### Android

[릴리스 페이지](../../../releases)에서 APK를 받으세요. 빌드는 CPU 아키텍처별로
나뉘어 있으니 기기에 맞는 것을 고르세요:

| APK | 이럴 때 사용 |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | 최근 몇 년간 나온 거의 모든 휴대전화 |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | 오래된 32비트 기기 |
| `TeleDrive-<version>-x86_64-release.apk` | 64비트 에뮬레이터와 x86 크롬북 |
| `TeleDrive-<version>-x86-release.apk` | 32비트 x86, 오래된 에뮬레이터 외에는 드묾 |
| `TeleDrive-<version>-universal-release.apk` | 잘 모르겠거나 특이한 환경에 사이드로드할 때 |

universal 빌드는 모든 아키텍처를 한꺼번에 담고 있으므로, 대체용이 필요한 게
아니라면 특정 빌드를 고르세요. 용량의 대부분은 앱의 기반인 공식 Telegram
라이브러리 TDLib입니다.

## 요구 사항

- Android 8.0 (API 26) 이상, 64비트 Windows 10+, Linux x86_64, 또는 Apple
  Silicon의 macOS
- Telegram 계정
- 본인의 Telegram API 자격 증명 ([my.telegram.org](https://my.telegram.org)의
  *API development tools*에서 무료로 발급)

자격 증명 받는 방법: [my.telegram.org](https://my.telegram.org)에 로그인하고
*API development tools*를 연 뒤 앱 이름과 짧은 이름을 입력하세요. 적당한 이름이면
무엇이든 되고, 플랫폼과 설명은 상관없습니다. 그러면 페이지에 **api_id**와
**api_hash**가 표시되며, TeleDrive가 처음 실행할 때 이 값을 요청합니다.

API ID와 해시는 실행 중에 입력하며 기기에 암호화되어 저장됩니다. 앱에 포함되거나
로그에 기록되지 않으며, Telegram 외에는 어디로도 전송되지 않습니다. 공유된 값이
아니라 본인의 값이므로 다른 사람의 사용량과 합쳐지지 않고, 다른 사람에게 걸린
요청 한도가 영향을 주지 않습니다.

## 시작하기

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

그다음 앱에서:

1. API ID와 해시를 입력합니다.
2. 전화번호와 로그인 코드로 로그인하거나 **QR 코드로 로그인**을 선택합니다.
   같은 기기에 Telegram이 설치되어 있으면 QR 단계에서 **Telegram에서 확인**
   버튼이 대신 표시되어 스캔할 필요가 없습니다.
3. 백업할 폴더를 선택합니다.
4. 필요하면 **업로드 암호화**를 켜고 복구 암호 문구를 설정합니다.

TDLib 네이티브 라이브러리는 모든 플랫폼에서 미리 빌드되어 제공됩니다. Android는
JitPack을 통한 [`tdlibx/td`](https://github.com/tdlibx/td) AAR을, 데스크톱
(Windows, Linux, Apple Silicon macOS)은
[tdlight](https://github.com/tdlight-team/tdlight-java)를 사용하므로 네이티브
툴체인이 필요 없습니다. 빌드는 호스트에 맞는 네이티브만 고르므로 패키지에
사용하지 않는 라이브러리가 들어가지 않습니다.

### 데스크톱 앱 패키징

패키징은 jpackage가 담당하며, Android Studio 런타임에는 포함되어 있지 않습니다.
전역 `~/.gradle/gradle.properties`에 `desktopJavaHome` 속성으로 전체 JDK를
지정한 뒤 다음을 실행하세요:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser`는 `desktop/build/deb/teledrive_<version>_amd64.deb`를 만듭니다.
jlink로 JVM 런타임을 포함하고 Debian 의존성을 선언하므로, 최종 사용자는
`sudo apt install ./teledrive_<version>_amd64.deb`만 실행하면 됩니다. Linux에서는
libVLC가 포함되지 않고 대신 패키지 의존성으로 설치됩니다.

`packageAppImage`는 같은 앱 폴더에서
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage`를 만들고, 빌드
머신에 설치된 libVLC와 그 플러그인에 필요한 라이브러리를 함께 넣습니다.
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh)를
실행하며, 여기에는 `patchelf`, `desktop-file-utils`, `libvlc5`, `libvlccore9`,
`vlc-plugin-base`, `vlc-plugin-video-output` 패키지,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy),
[appimagetool](https://github.com/AppImage/appimagetool)이 필요합니다. 마지막 두
개는 `PATH`에 두거나 `-Plinuxdeploy=/path/to/linuxdeploy`와
`-Pappimagetool=/path/to/appimagetool`을 전달하세요. 포함된 라이브러리가 최소
glibc를 결정하므로 지원하려는 가장 오래된 배포판에서 빌드하세요. 릴리스 빌드는
Ubuntu 22.04를 사용합니다.

## 기존 파일 가져오기

이미 채널, 그룹, 저장된 메시지에 파일이 있나요? TeleDrive가 만든 드라이브로
전달하면 다음 동기화 후 앱에 표시됩니다. 전달은 Telegram 서버에서 이루어지므로
다시 다운로드하거나 업로드하지 않으며, 크기와 관계없이 몇 초 만에 옮겨집니다.

Telegram 앱에서 메시지를 선택해 TeleDrive 채널로 전달한 다음, TeleDrive에서
아래로 당겨 새로고침하세요.

전달된 파일에 대해 알아 둘 점:

- **문서로** 보낸 메시지만 가져옵니다. 일반 방식으로 보낸 사진이나 동영상은
  Telegram이 압축해 미디어 메시지로 만들었으므로 건너뜁니다. 대신 원본 파일
  버전을 전달하세요.
- **캡션이 바뀝니다.** TeleDrive는 각 파일의 이름, 폴더, 플래그를 캡션에
  저장하므로 처음 이름을 바꾸거나 이동하거나 휴지통으로 보낼 때 메시지에 있던
  텍스트를 덮어씁니다.
- 파일을 기기에서 읽지 않으므로 **체크섬이 기록되지 않습니다.** 중복 감지가
  전달된 파일과 일치시킬 수 없어, 나중에 같은 파일을 업로드하면 사본이 하나 더
  생깁니다.
- 파일은 드라이브의 최상위 폴더에 놓이고 원래 저장된 대로 암호화되지 않은 상태로
  남습니다. 이후 앱에서 폴더로 옮기세요.

## 아키텍처

Clean Architecture와 MVVM을 적용한 Kotlin Multiplatform입니다. 의존성 규칙은
`presentation -> domain <- data`이며 `core`는 양쪽이 공유합니다. TDLib 타입은
`core/telegram` 밖으로 나가지 않습니다. 거의 모든 코드가 공통 코드에 있고, 각
플랫폼은 워커, Keystore, DPAPI나 데스크톱 파일 키 저장소, 앱 셸처럼 서로 공유할
수 없는 부분만 담당합니다.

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

스택: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib, tdlight.

## 보안 모델

| 계층 | 보호 대상 |
| --- | --- |
| 기기 | TDLib 데이터베이스, Telegram 자격 증명, 저장된 프록시 자격 증명은 플랫폼이 보호하는 무작위 키(Android Keystore, Windows DPAPI, Linux와 macOS에서는 로컬 파일 키)로 봉인됩니다. 썸네일은 기본적으로 AES-GCM으로 암호화됩니다. Room 색인(파일 이름, 폴더 구조, 로컬 경로, 해시)은 평문 SQLite이며 Android 앱 샌드박스나 데스크톱 계정 권한으로 보호되므로, 앱 데이터를 복사한 사람은 이 메타데이터를 읽을 수 있습니다. |
| Telegram | 암호화를 켜면 채널에는 봉인된 바이트, 무작위 파일 이름, 암호화된 캡션, 암호화된 폴더 트리만 저장됩니다. |
| 키 보관 | 콘텐츠 키는 무작위로 생성되고 플랫폼 마스터 키로 보호되며, 보호되지 않은 상태로 기기를 떠나지 않습니다. |
| 복구 | 콘텐츠 키는 암호 문구(PBKDF2, 600k회 반복)로 봉인되어 채널에 백업됩니다. 새 기기에서 복원하면 모든 것의 잠금이 해제됩니다. |

키 없이 채널을 읽는 사람은 파일 개수, 크기, 타임스탬프만 알 수 있습니다. 암호
문구는 재설정할 방법이 없으며 그것이 핵심입니다. 따라서 만들 때 힌트를 설정하고,
힌트에 암호 문구를 넣지 마세요.

## 알아 두면 좋은 점

- 드라이브 이름은 Telegram이 아니라 TeleDrive에서 바꾸세요. 앱은 `TeleDrive`로 시작하는 채널 이름과 설명의
  `#teledrive-storage` 태그로 드라이브를 찾으므로 둘 다 그대로 두세요.
- 드라이브를 공유받은 사람은 숨김, 보관, 휴지통 파일을 포함해 그 안의 모든 항목을 볼 수 있습니다. 암호화된 파일을 열려면 내 암호 문구가
  필요합니다.
- Telegram의 파일당 한도를 넘는 파일은 여러 메시지로 저장되므로, Telegram 앱에서
  열면 전체 파일이 아니라 조각이 표시됩니다. TeleDrive만 이를 다시 합칩니다.
- 스트리밍은 재생하는 프레임만 인증하고 파일 전체는 인증하지 않습니다.
  다운로드는 전체를 검증하므로 빠른 시작보다 무결성이 중요할 때 사용하세요.
- Telegram은 보낸 메시지 안의 문서 이름을 바꿀 수 없으므로, 이름을 바꾸면
  색인을 다시 만들 때 읽는 캡션 매니페스트가 업데이트됩니다.
- TDLib은 단일 업로드를 재개할 수 없으므로, 메시지 하나에 들어가는 업로드를
  일시정지하면 처음부터 다시 시작합니다. 분할 업로드는 마지막으로 완료된
  조각부터 재개되며, 다운로드는 항상 재개됩니다.

## 테스트

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## 기여하기

이슈와 풀 리퀘스트를 환영합니다. 의존성 규칙을 지키고, 주변 코드 스타일에 맞추며,
`shared/`의 domain 또는 crypto 패키지를 변경할 때는 테스트를 추가하세요.

## 라이선스

[Apache License 2.0](../LICENSE).

TDLib은 BSL-1.0입니다. 미리 빌드된 Android 래퍼(`tdlibx/td`)는 Apache-2.0입니다.

---

<div align="center">
<sub>TeleDrive는 독립 프로젝트이며 Telegram과 제휴하거나 Telegram의 보증을 받지 않았습니다.</sub>
</div>
