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

## Como o app funciona

- 4 horários e dias da semana, salvos em SharedPreferences (`dados/Preferencias.kt`).
- `alarme/`: AlarmManager exato, um alarme por horário; reagenda ao disparar e no boot.
- `lembrete/ServicoLembrete.kt`: serviço em primeiro plano enquanto o ponto está pendente.
  Deixa a tela inteira amarela (overlay), vibra a cada 5 s como alarme, sem som. Some só depois de
  15 s seguidos dentro do app de ponto (Sólides), detectado pelo acesso ao uso.
  Dentro do Sólides mostra uma faixa no alto com a contagem "Pode sair em N s".
- `lembrete/TelaAmarelaActivity.kt`: aberta pela notificação de tela cheia, acende a tela
  e mostra o amarelo por cima do bloqueio.
- `dados/Atualizador.kt`: botão "Atualizar" lê o último Release pela API pública do GitHub
  (o repositório é público), baixa o APK e abre o instalador do Android.
- Celular do Fernando: Motorola Edge 60 Pro.
