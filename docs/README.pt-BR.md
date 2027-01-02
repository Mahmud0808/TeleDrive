<p align="right"><a href="../README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.it.md">Italiano</a> · <a href="README.pl.md">Polski</a> · Português (Brasil) · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.tr.md">Türkçe</a> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.he.md">עברית</a> · <a href="README.ar.md">العربية</a> · <a href="README.fa.md">فارسی</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ko.md">한국어</a></p>

<div align="center">

<img src="../android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="Ícone do TeleDrive">

# TeleDrive

Faça backup e navegue pelos seus arquivos usando um canal privado do Telegram como armazenamento.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#requisitos)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#requisitos)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#requisitos)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#requisitos)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/Mahmud0808/TeleDrive?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/Mahmud0808/TeleDrive/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mahmud0808/TeleDrive/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/Mahmud0808/TeleDrive/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](../LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Conteúdo

- [Sobre](#sobre) · [Recursos](#recursos) · [Capturas de tela](#capturas-de-tela)
- **Instalação**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Requisitos](#requisitos) · [Primeiros passos](#primeiros-passos) · [Empacotando o app para desktop](#empacotando-o-app-para-desktop)
- [Trazendo arquivos existentes](#trazendo-arquivos-existentes) · [Bom saber](#bom-saber)
- [Arquitetura](#arquitetura) · [Modelo de segurança](#modelo-de-segurança) · [Testes](#testes)
- [Contribuindo](#contribuindo) · [Licença](#licença)

---

## Sobre

O TeleDrive guarda seus arquivos em um canal privado do Telegram na sua própria
conta. Não há servidor do TeleDrive nem conta para criar conosco. O app mantém
um índice local para que a navegação e a busca continuem rápidas e funcionem
offline.

Uma única base de código com Compose Multiplatform gera o app Android e os apps
desktop para Windows, Linux x86_64 e macOS. Eles compartilham o mecanismo de
armazenamento, a criptografia, as transferências e toda a camada de UI, e todos
navegam pelo mesmo drive.

## Recursos

- **Backup automático**: as pastas escolhidas são enviadas sozinhas, com agendamentos e padrões de exclusão, além de regras de Wi-Fi e de carregamento no Android, e cada pasta pode manter todas as versões de um arquivo alterado ou substituí-lo
- **Sem limite de tamanho de arquivo**: um vídeo de 20 GB é um único arquivo no app, seja qual for o limite do Telegram por mensagem
- **Criptografia**: AES-256-GCM opcional para o conteúdo dos arquivos, nomes, legendas e a árvore de pastas
- **Gerenciamento de arquivos**: pastas, favoritos, itens ocultos e arquivados, lixeira e ações em massa
- **Streaming**: vídeo e áudio tocam direto do Telegram com busca por posição, inclusive arquivos criptografados
- **Pré-visualizações**: imagens, texto e conteúdo de ZIP abrem na hora, e PDFs também no Android
- **Vários drives**: canais separados para pessoal, trabalho ou fotos em uma só conta
- **Drives compartilhados**: dê a outras pessoas acesso a um drive por nome de usuário, ID ou link de convite, só para ver ou também para editar
- **Compartilhamento**: os arquivos chegam pela folha de compartilhamento do Android, e bytes idênticos nunca são enviados duas vezes
- **Transferências**: fila paralela com pausa e retomada que sobrevive a reinicializações
- **Recuperação**: reinstale, entre, digite sua frase de recuperação e o drive inteiro volta
- **Segurança do dispositivo**: bloqueio do app por biometria, bloqueio de capturas de tela e um cache local criptografado

## Capturas de tela

<div align="center">
<img src="../.github/screenshots/1.png" width="24%" alt="Início"> <img src="../.github/screenshots/2.png" width="24%" alt="Arquivos"> <img src="../.github/screenshots/3.png" width="24%" alt="Galeria"> <img src="../.github/screenshots/4.png" width="24%" alt="Configurações">
</div>

## Instalação

### Windows

Baixe `TeleDrive-<version>.msi` / `TeleDrive-<version>.exe` na [página de releases](../../../releases) e
execute-o. Ele instala por usuário, sem pedir permissão de administrador, adiciona
atalhos no menu Iniciar e na área de trabalho, e é desinstalado pelas
Configurações do Windows. Sua sessão e suas configurações ficam em
`%APPDATA%\TeleDrive` e sobrevivem a reinstalações.

### Linux (x86_64)

Baixe na [página de releases](../../../releases). Tudo já vem incluído, então não
há mais nada para instalar.

**AppImage** (a maioria das distros de 2022 em diante)

1. Baixe `TeleDrive-<version>-x86_64.AppImage`.
2. Torne-o executável: clique com o botão direito → **Propriedades** → **Permitir
   execução do arquivo como programa**, ou `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Dê um clique duplo nele.

**.deb** (Ubuntu 24.04, Debian 13 ou mais recentes)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

**.rpm** (Fedora)

```bash
sudo dnf install ./teledrive-<version>.x86_64.rpm
```

Depois, abra o TeleDrive pelo menu de aplicativos.

Sua sessão e suas configurações ficam em `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Baixe `TeleDrive-<version>.dmg` na [página de releases](../../../releases), abra-o
e arraste o TeleDrive para Aplicativos. A build é só para Apple Silicon, porque
a biblioteca nativa do Telegram que o TeleDrive usa não tem versão para Mac
Intel.

O app não é assinado com um Apple Developer ID, então o Gatekeeper o bloqueia na
primeira execução. Remova a marca de quarentena uma vez e, a partir daí, ele abre
normalmente:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Sua sessão e suas configurações ficam em `~/Library/Application Support/TeleDrive`.

A pré-visualização de mídia funciona de fábrica. Assim como na build do Windows,
o app traz sua própria cópia do libVLC, então não há mais nada para instalar. Se
ela algum dia falhar ao carregar, um VLC em `/Applications` é usado no lugar e,
se também não houver, o app ainda abre, navega, envia e baixa, e a
pré-visualização passa a abrir o arquivo no seu aplicativo padrão.

### Android

Pegue um APK na [página de releases](../../../releases). As builds são divididas por
arquitetura de CPU, então escolha a que corresponde ao seu dispositivo:

| APK | Use quando |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Quase todo celular dos últimos anos |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Dispositivos de 32 bits mais antigos |
| `TeleDrive-<version>-x86_64-release.apk` | Emuladores de 64 bits e Chromebooks x86 |
| `TeleDrive-<version>-x86-release.apk` | x86 de 32 bits, raro fora de emuladores antigos |
| `TeleDrive-<version>-universal-release.apk` | Você não tem certeza, ou vai instalar manualmente em algo incomum |

O universal traz todas as arquiteturas de uma vez, então prefira uma build
específica, a menos que precise da alternativa. A maior parte desse tamanho é o
TDLib, a biblioteca oficial do Telegram na qual o app é construído.

## Requisitos

- Android 8.0 (API 26) ou mais recente, Windows 10+ de 64 bits, Linux x86_64, ou
  macOS em Apple Silicon
- Uma conta do Telegram
- Suas próprias credenciais da API do Telegram, gratuitas em
  [my.telegram.org](https://my.telegram.org) em *API development tools*

Para obter as credenciais: entre em [my.telegram.org](https://my.telegram.org),
abra *API development tools* e preencha um nome de app e um nome curto. Qualquer
coisa razoável serve, e a plataforma e a descrição não importam. A página então
mostra um **api_id** e um **api_hash**, que é o que o TeleDrive pede na primeira
execução.

Você digita o ID e o hash da API na hora e eles ficam armazenados criptografados
no dispositivo. Nunca são embutidos no app, gravados em logs ou enviados a lugar
nenhum além do Telegram. Como são seus e não compartilhados, seu uso nunca é
agrupado com o de mais ninguém, e um limite de requisições aplicado a outra
pessoa não afeta você.

## Primeiros passos

```bash
git clone https://github.com/Mahmud0808/TeleDrive.git
cd TeleDrive
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Depois, no app:

1. Digite seu ID e hash da API.
2. Entre, pelo número de telefone e código de login, ou escolhendo **Entrar com
   código QR**. Se o Telegram estiver instalado no mesmo dispositivo, a etapa do
   QR oferece o botão **Confirmar no Telegram**, então não é preciso escanear
   nada.
3. Escolha as pastas para backup.
4. Se quiser, ative **Criptografar envios** e defina uma frase de recuperação.

As bibliotecas nativas do TDLib vêm pré-compiladas em todas as plataformas: o
AAR de [`tdlibx/td`](https://github.com/tdlibx/td) via JitPack no Android e o
[tdlight](https://github.com/tdlight-team/tdlight-java) no desktop (Windows,
Linux e macOS Apple Silicon), então nenhuma toolchain nativa é necessária. A
build escolhe a nativa que corresponde ao host, então um pacote nunca carrega um
conjunto sem uso.

### Empacotando o app para desktop

O jpackage faz o empacotamento, e o runtime do Android Studio não o inclui.
Aponte a build para um JDK completo com uma propriedade `desktopJavaHome` no seu
`~/.gradle/gradle.properties` global e, então:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageExe           # Windows installer (.exe)
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageRpmUser       # Linux .rpm with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` gera `desktop/build/deb/teledrive_<version>_amd64.deb`. Ele
embute um runtime JVM via jlink e declara suas dependências do Debian, então os
usuários finais só precisam de `sudo apt install ./teledrive_<version>_amd64.deb`.
O libVLC não vai incluído no Linux, ele é puxado como dependência do pacote.

`packageAppImage` gera
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` a partir da mesma
pasta do app e empacota o libVLC instalado na máquina de build junto com as
bibliotecas que seus plugins precisam. Ele executa
[`desktop/packaging/linux/build-appimage.sh`](../desktop/packaging/linux/build-appimage.sh),
que precisa de `patchelf`, `desktop-file-utils`, dos pacotes `libvlc5`,
`libvlccore9`, `vlc-plugin-base` e `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) e
[appimagetool](https://github.com/AppImage/appimagetool). Coloque os dois
últimos no `PATH`, ou passe `-Plinuxdeploy=/path/to/linuxdeploy` e
`-Pappimagetool=/path/to/appimagetool`. Faça a build na distro mais antiga que
você quer suportar, já que as bibliotecas incluídas definem a glibc mínima; as
builds de release usam Ubuntu 22.04.

## Trazendo arquivos existentes

Já tem arquivos em um canal, um grupo ou nas Mensagens salvas? Encaminhe-os para
o drive que o TeleDrive criou e eles aparecem no app após a próxima
sincronização. O encaminhamento acontece nos servidores do Telegram, então nada
é baixado nem enviado de novo, e arquivos de qualquer tamanho chegam em
segundos.

Selecione as mensagens no app do Telegram, encaminhe-as para o seu canal do
TeleDrive e depois puxe para atualizar no TeleDrive.

O que esperar dos arquivos encaminhados:

- Só as mensagens enviadas **como documentos** são aproveitadas. Uma foto ou
  vídeo enviado do jeito normal foi comprimido pelo Telegram em uma mensagem de
  mídia, e essas são ignoradas. Encaminhe a versão original do arquivo.
- **As legendas são substituídas.** O TeleDrive guarda o nome, a pasta e os
  marcadores de cada arquivo na legenda, então a primeira renomeação, movimentação
  ou ida para a lixeira sobrescreve o texto que a mensagem tinha.
- **Nenhum checksum é registrado**, já que o arquivo nunca é lido localmente. A
  detecção de duplicatas não consegue casar arquivos encaminhados, então enviar o
  mesmo arquivo depois cria uma segunda cópia.
- Os arquivos caem na raiz do drive e ficam sem criptografia, porque já estavam
  armazenados assim. Depois, mova-os para pastas no app.

## Arquitetura

Kotlin Multiplatform com Clean Architecture e MVVM. A regra de dependência é
`presentation -> domain <- data`, com `core` compartilhado pelos dois lados.
Nenhum tipo do TDLib sai de `core/telegram`. Quase tudo fica no código comum;
cada plataforma contribui apenas com o que a outra não pode compartilhar, como
workers, o Keystore, o DPAPI ou o armazenamento de chaves de arquivo do desktop,
e os shells do app.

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
TDLib e tdlight.

## Modelo de segurança

| Camada | O que é protegido |
| --- | --- |
| No dispositivo | Banco de dados do TDLib, credenciais do Telegram e credenciais de proxy salvas selados com uma chave aleatória encapsulada pela plataforma (Android Keystore, Windows DPAPI ou uma chave em arquivo local no Linux e no macOS). Miniaturas criptografadas com AES-GCM por padrão. O índice do Room (nomes de arquivos, estrutura de pastas, caminhos locais e hashes) é um SQLite sem criptografia, protegido pelo sandbox de apps do Android ou pelas permissões da sua conta no desktop, então quem copiar os dados do app consegue ler esses metadados. |
| No Telegram | Com a criptografia ativada, o canal guarda apenas bytes selados, nomes de arquivo aleatórios, legendas criptografadas e uma árvore de pastas criptografada. |
| Custódia das chaves | As chaves de conteúdo são aleatórias, encapsuladas pela chave mestra da plataforma e nunca saem do dispositivo sem encapsulamento. |
| Recuperação | A chave de conteúdo tem backup no seu canal, selada com sua frase de recuperação (PBKDF2, 600 mil iterações). Restaurá-la em um novo dispositivo desbloqueia tudo. |

Quem lê o canal sem a sua chave descobre apenas a quantidade de arquivos, os
tamanhos e os horários. A frase de recuperação não tem como ser redefinida, e é
esse o objetivo, então defina uma dica ao criá-la e não coloque a frase dentro
da dica.

## Bom saber

- Renomeie um drive no TeleDrive, não no Telegram. O app encontra seus drives
  por um nome de canal que começa com `TeleDrive` e pela tag
  `#teledrive-storage` na descrição, então mantenha os dois.
- As pessoas com quem você compartilha um drive veem tudo o que há nele,
  inclusive arquivos ocultos, arquivados e na lixeira. Elas precisam da sua
  senha para abrir os criptografados.
- Um arquivo acima do limite por arquivo do Telegram é guardado como várias
  mensagens, então abri-lo no app do Telegram mostra as partes em vez do arquivo
  inteiro. Só o TeleDrive o junta de novo.
- O streaming autentica os quadros que toca, não o arquivo inteiro. O download
  verifica tudo, então use-o quando a integridade importar mais do que começar
  rápido.
- O Telegram não consegue renomear um documento dentro de uma mensagem enviada,
  então uma renomeação atualiza o manifesto na legenda, que é o que uma
  reconstrução lê.
- O TDLib não consegue retomar um envio único, então pausar um que cabe em uma
  mensagem o reinicia. Um envio dividido retoma na última parte concluída, e os
  downloads sempre retomam.

## Testes

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Contribuindo

Issues e pull requests são bem-vindos. Mantenha a regra de dependência intacta,
siga o estilo do código ao redor e adicione testes para mudanças nos pacotes
domain ou crypto de `shared/`.

## Licença

[Apache License 2.0](../LICENSE).

O TDLib é BSL-1.0. O wrapper Android pré-compilado (`tdlibx/td`) é Apache-2.0.

---

<div align="center">
<sub>O TeleDrive é um projeto independente, sem afiliação ou endosso do Telegram.</sub>
</div>
