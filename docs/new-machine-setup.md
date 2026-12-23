# Trabalhar no IronFlow em outra máquina

Guia para configurar um computador Windows novo e continuar o projeto nele. A primeira parte é do dono do projeto;
a segunda é para o Claude Code terminar a configuração.

## 1. O que você faz

1. Instale os programas (PowerShell):

   ```powershell
   winget install --exact --id Anthropic.Claude
   winget install --exact --id Git.Git
   winget install --exact --id GitHub.cli
   winget install --exact --id Google.AndroidStudio
   ```

2. Abra o Android Studio uma vez e conclua o assistente inicial (ele baixa o Android SDK).
3. Feche e abra o PowerShell, entre no GitHub e baixe o projeto:

   ```powershell
   gh auth login --hostname github.com --git-protocol https --web
   gh auth setup-git
   git clone https://github.com/Mateiki/IronFlow.git C:\dev\IronFlow
   ```

   Use `C:\dev\IronFlow`, fora do OneDrive e sem acentos no caminho: o AGP recusa o build em caminhos como
   "Área de Trabalho".
4. Extraia o `ironflow-notebook-kit.zip` em `C:\dev\ironflow-kit` (não está no repositório, ver §3).
5. Entre no app do Claude com a mesma conta, abra `C:\dev\IronFlow` na aba Code e peça:

   > Leia docs/new-machine-setup.md e termine a configuração desta máquina.

## 2. O que o Claude faz

1. **Identidade do git:** se `git config user.name` e `user.email` estiverem vazios, peça os dados ao dono.
2. **Chave de debug, antes do primeiro build:** compare `%USERPROFILE%\.android\debug.keystore` com a do kit. Se for
   outra, guarde a atual com outro nome e copie a do kit (ver §3).
3. **SDK:** `ANDROID_HOME` deve apontar para `%LOCALAPPDATA%\Android\Sdk`, ou crie `local.properties` com `sdk.dir`
   (já ignorado pelo git). Pacotes: `platforms;android-37.0`, `build-tools;36.0.0`, `platform-tools`, `emulator`.
4. **JDK:** `JAVA_HOME` pode ser o JBR do Android Studio (`C:\Program Files\Android\Android Studio\jbr`). O Gradle
   baixa sozinho o JDK 17 do toolchain, se faltar.
5. **Conferência:** `.\gradlew.bat assembleDebug testDebugUnitTest lintDebug` precisa passar.
6. **Aparelho de teste:** o celular do dono por USB ou um emulador criado no Device Manager do Android Studio: perfil
   Small Phone, nome `Small_Phone`, API 37.1, imagem Google Play de 16 KB, x86_64. Idioma do app:
   `adb shell cmd locale set-app-locales com.example.ironflow --locales pt-BR`.

## 3. O kit fora do repositório

O repositório é público, então estes itens vão à parte:

| Arquivo | Para quê |
|---|---|
| `debug.keystore` | Assina os APKs de debug. Com outra chave, o Android recusa atualizar o app já instalado no celular, e desinstalar apaga os treinos. |
| `ironflow-data.tar` | Cópia dos dados do app no emulador (banco e preferências). |
| `scripts/` | Atalhos de `adb` para tocar na tela, ler a interface e tirar capturas. |

A chave de **release** ainda não existe. Quem cria é o dono, com `keytool`, e as senhas ficam só no
`~/.gradle/gradle.properties` dele. Ela precisa de uma cópia segura fora do computador: sem ela, não há como assinar
atualizações com a mesma chave.

## 4. Emulador: não perder os dados do dono

O dono testa o app à mão no mesmo emulador. `connectedDebugAndroidTest` **desinstala o app no fim** e apaga os
dados e o idioma pt-BR. Em volta de cada execução:

1. Antes, faça a cópia:
   `adb exec-out run-as com.example.ironflow tar -cf - databases files/datastore > backup.tar`
2. Depois, reinstale o APK de debug e aplique o pt-BR.
3. Restaure com o app parado: `adb push backup.tar /data/local/tmp/` e, em um único argumento,
   `adb shell "run-as com.example.ironflow sh -c 'cd /data/data/com.example.ironflow && rm -rf databases files/datastore && tar -xf /data/local/tmp/backup.tar'"`.

Para rodar uma classe só, sem desinstalar o app, instale o APK de testes com `adb install -r` e use
`adb shell am instrument`.

Outros cuidados:
- Se o emulador fechar ao carregar o snapshot, inicie com `-no-snapshot-load`.
- No Git Bash, use `MSYS_NO_PATHCONV=1` com o `adb` e `tar --force-local` com caminhos `C:/`.
- Não faça a cópia por `>` no Windows PowerShell: ele corrompe o arquivo binário. Use o Git Bash.

## 5. Combinados

- Commit, push e PR só quando o dono pedir. Nada de force-push nem merge automático.
- (proposta) Abra os PRs direto para a `main`. PRs empilhados já foram mesclados em outras branches e ficaram fora dela.
- Nunca envie ao GitHub chaves de assinatura, senhas ou dados do app.

## 6. Trabalho em andamento (2026-12-23)

**Build de release:** branch `build/release`, sem PR. Tem o `applicationId` `io.github.mateiki.ironflow`, o sufixo
`.debug` no debug, R8, assinatura lida do `~/.gradle/gradle.properties` e todos os idiomas no AAB. Falta:

- [ ] Testar o APK de release no aparelho (R8 com Room, Hilt e o código de compartilhamento).
- [ ] Confirmar no APK final a assinatura e a ausência da permissão INTERNET.
- [ ] Rodar os testes instrumentados.
- [ ] Levar os dados do app atual para o novo ID: para o Android é outro app, e os treinos não passam sozinhos.
- [ ] Registrar as decisões e os comandos de release no `CLAUDE.md` e incluir `assembleRelease` no CI.

**Play Store:** falta a política de privacidade (página pública e link no app), o AAB assinado, os textos e imagens da
loja, as declarações do Play Console e o teste fechado com 12 pessoas por 14 dias (contas pessoais novas).
