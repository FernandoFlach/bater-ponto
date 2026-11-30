# Notas para o Claude

## Como trabalhar com o Fernando

- Responder sempre em português, de forma curta.
- Nunca usar travessão (traço longo ou médio) em lugar nenhum: respostas, textos do app, código, commits.
- Regra fixa: toda mudança pedida é compilada e juntada na main (PR + squash merge),
  a menos que ele diga para não compilar.
- Nunca escrever senha nem keystore no chat nem em arquivo commitado.

## Projeto

- App Android em Kotlin, Jetpack Compose e Material3. Versões no `gradle/libs.versions.toml`.
- minSdk 26, targetSdk 35. Código em `app/src/main/kotlin`.
- `.github/workflows/build.yml`: todo push na main compila o APK de release assinado.
  Se o `versionCode` do `app/build.gradle.kts` subiu, publica uma Release no GitHub
  com o APK e a mensagem do commit como notas. Para publicar versão nova, suba o
  `versionCode` (e o `versionName`) no mesmo commit.
- Assinatura: Secrets `BATER_PONTO_KEYSTORE_B64` (keystore PKCS12 em base64) e
  `BATER_PONTO_KEYSTORE_SENHA` (senha da keystore e da chave). Alias fixo `bater-ponto`.
  A chave nunca pode mudar, senão o Android recusa instalar por cima.
