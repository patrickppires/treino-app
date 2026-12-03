# Publicar e testar o Malhou

O `applicationId` é `br.com.malhou`. Ele vive numa linha só, em `gradle/libs.versions.toml`:

```toml
app-application-id = "br.com.malhou"
```

Esse identificador é permanente. Depois do primeiro envio à Play Console o pacote não pode ser renomeado. O build debug acrescenta `.debug` (`br.com.malhou.debug`) e instala ao lado da versão da loja. O nome na tela é `Malhou`, só em `strings.xml`.

Nenhum segredo entra no repositório. O Gradle e o GitHub Actions leem só variáveis de ambiente e GitHub Secrets.

## Segredos

| Secret | Uso |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Keystore de upload (`.jks`) em Base64, numa linha |
| `ANDROID_KEYSTORE_PASSWORD` | Senha do keystore |
| `ANDROID_KEY_ALIAS` | Alias da chave de upload |
| `ANDROID_KEY_PASSWORD` | Senha da chave |
| `PLAY_SERVICE_ACCOUNT_JSON` | JSON da conta de serviço da Play Developer API, texto puro |

Sem esses quatro de assinatura, `assembleRelease` e `bundleRelease` param com a mensagem `Build de release interrompido: segredos de assinatura ausentes.` O `assembleDebug` segue sem eles.

## Keystore de upload

Na sua máquina, fora do repositório:

```bash
keytool -genkeypair -v \
  -keystore upload-keystore.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -storetype PKCS12
```

O `keytool` atual gera PKCS12 e usa a mesma senha para o arquivo e para a chave. Grave esse valor nos dois secrets `ANDROID_KEYSTORE_PASSWORD` e `ANDROID_KEY_PASSWORD`. Guarde o `.jks` num cofre. Não commite o arquivo (`*.jks` está no `.gitignore`).

Codifique e copie o valor para o secret `ANDROID_KEYSTORE_BASE64`:

```bash
base64 -w 0 upload-keystore.jks
```

No macOS: `base64 -i upload-keystore.jks | tr -d '\n'`.

No GitHub: Settings → Secrets and variables → Actions → New repository secret. Crie os cinco nomes da tabela. O JSON da conta de serviço entra inteiro em `PLAY_SERVICE_ACCOUNT_JSON`.

## Versão

No GitHub Actions, `versionCode` é `GITHUB_RUN_NUMBER` mais o deslocamento `app-version-code-offset` (1000) do catálogo. `versionName` é a tag sem o `v` inicial, ou `git describe` quando o disparo não é uma tag. Na máquina local os valores ficam fixos: `versionCode` 1 e `versionName` `0.1.0-local`.

O `GITHUB_RUN_NUMBER` é por workflow. O que sobe para a Play é o número do workflow `Release internal`. Um re-run reutiliza o mesmo `versionCode`; se a Play já tiver esse código, dispare um run novo.

## APK de debug pelo Actions

Cada push e cada pull request roda `./gradlew check test assembleDebug` e publica o artefato **`app-debug`** (arquivo `app-debug.apk`, retenção de 7 dias).

1. Abra a aba Actions do repositório e o workflow **CI** do commit.
2. Baixe o artefato `app-debug` e descompacte.
3. Instale: `adb install -r app-debug.apk`.

O pacote é o `applicationId` com sufixo `.debug`. Ele não substitui a instalação da loja.

## Faixa internal da Play

O workflow `Release internal` (`.github/workflows/release-internal.yml`) dispara em tags `v*` e em `workflow_dispatch`. Ele gera o AAB assinado (`bundleRelease`) e publica o artefato **`app-release-aab`** (`app-release.aab`, retenção de 7 dias). Se `PLAY_SERVICE_ACCOUNT_JSON` existir, o mesmo AAB segue para a faixa `internal`, com as notas do commit em `pt-BR` e o `mapping.txt` do R8. Se o secret não existir, o passo da Play é pulado com um aviso e o workflow continua verde.

Antes da API aceitar um upload, faça **uma vez** o envio manual:

1. O `applicationId` definitivo já é `br.com.malhou` em `gradle/libs.versions.toml`. Não altere.
2. Crie o app na Play Console com o pacote `br.com.malhou`.
3. Ative a [Google Play Android Developer API](https://console.cloud.google.com/apis/library/androidpublisher.googleapis.com).
4. Crie uma conta de serviço no Google Cloud, sem papel amplo no projeto. Na Play Console, em Usuários e permissões, convide o e-mail da conta com acesso para publicar na faixa de teste internal.
5. Baixe a chave JSON e grave em `PLAY_SERVICE_ACCOUNT_JSON`.
6. Rode o workflow `Release internal` em Actions (Run workflow). Baixe o artefato `app-release-aab` e descompacte `app-release.aab`.
7. Envie esse AAB à mão em Teste interno. A primeira versão de um app novo a API recusa; as seguintes podem ir pelo workflow, depois que `PLAY_SERVICE_ACCOUNT_JSON` estiver no repositório.
8. Publique de novo com uma tag `v0.1.0` ou com Run workflow em Actions.

## minSdk e R8

`app-min-sdk` está em 26. Isso cobre o Credential Manager (`androidx.credentials` 1.6, API 23 ou superior) e o Play Age Signals (`com.google.android.play:age-signals:0.0.6`, cujo manifesto pede API 24). `compileSdk` e `targetSdk` estão em 36, o mínimo que a Play exige para um envio novo. O release liga o R8 (`minify` e `shrinkResources`) com `androidApp/proguard-rules.pro` e inclui símbolos nativos (`debugSymbolLevel` `SYMBOL_TABLE`) para a biblioteca gráfica do AndroidX.
