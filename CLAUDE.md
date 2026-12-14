# Notas para o Claude

## Como trabalhar com o Fernando

- Responder sempre em português, de forma curta.
- Nunca usar travessão (traço longo ou médio) em lugar nenhum: respostas, textos do app, código, commits.
- Regra fixa: toda mudança pedida é compilada e juntada na main (PR + squash merge),
  a menos que ele diga para não compilar.
- "Compilar" é só o app do celular. A versão de PC nunca é compilada nem empacotada sem ele
  pedir explicitamente (o job `pc` só roda pelo "Run workflow").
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

- Visual: sempre escuro, IBM Plex (fontes em `res/font`), amarelo #FFD600 de destaque, mesma linha
  do app alemao (`ui/theme/Tema.kt`). Ícone: post-it redondo que é um relógio (`drawable/ic_relogio_postit*`).
- Capa (`ui/TelaCapa.kt`): relógio de 24 h com meio-dia no alto (`ui/Relogio.kt`), avisos do dia
  como bolinhas (amarelo ponto, verde-água lembrete), próximo aviso no centro, "Ordem do dia"
  (`dados/Dia.kt`, tocar num item abre a edição) e botões Ponto e Lembretes. Navegação simples por estado em `MainActivity`.
- Ponto: 4 horários e dias da semana, salvos em SharedPreferences (`dados/Preferencias.kt`).
- Lembretes (`dados/Lembrete.kt`, JSON no SharedPreferences): texto, horário, dias da semana
  ou data única, vibrar, som, acender a tela ou só aparecer ao ligar a tela, e como fecha
  (digitando o texto, ignorando maiúsculas e acentos, ou 15 s num app ou link no navegador).
  Lembrete de uma vez só é apagado da lista quando resolvido (`Aviso.resolver`). Data com atalhos
  Hoje, Amanhã e Outra data.
- Entrada pelo Wi-Fi da empresa (`alarme/EsperaWifi.kt`, janela em `dados/JanelaEntrada.kt`): com a
  opção ligada, o Android avisa a cada Wi-Fi conectado (registerNetworkCallback com PendingIntent,
  sempre registrado). No Wi-Fi da empresa, em dia de ponto, de 3 h antes da entrada até a saída
  para o almoço, a entrada toca na hora, uma vez por dia (`Preferencias.ultimaEntrada`). No horário
  da entrada sem Wi-Fi: notificação de espera com "Tocar agora" e reserva que toca 10 min depois.
  Precisa de localização "o tempo todo" para ler o nome do Wi-Fi.
- `alarme/`: AlarmManager exato. Ponto usa códigos 0 a 3, lembretes 1000 + id. Reagenda ao
  disparar, no boot, ao atualizar o app e ao mudar a hora.
- Fila de avisos pendentes em `Preferencias.fila()` ("ponto" ou "l<id>"), um por vez.
- `lembrete/ServicoLembrete.kt`: serviço em primeiro plano enquanto houver fila. Tela inteira
  amarela (overlay), vibração a cada 5 s como alarme, som de alarme em repetição se pedido.
  Dentro do app do aviso mostra uma faixa no alto, sem pegar toque, com o texto e "Pode sair em N s".
- `lembrete/TelaAmarelaActivity.kt`: aberta pela notificação de tela cheia, acende a tela
  e mostra o amarelo por cima do bloqueio.
- `dados/Atualizador.kt`: botão "Atualizar" lê o último Release pela API pública do GitHub
  (o repositório é público), baixa o APK e abre o instalador do Android.
- Versão de PC (`desktop/`, Compose Desktop, pacote `br.fernando.baterponto.pc`): só lembretes,
  separados do celular, em `%APPDATA%\BaterPonto\dados.json`. Fica na bandeja do Windows, abre com
  o Windows (.vbs na pasta Inicializar), tela inteira amarela sempre por cima. Fecha digitando o
  texto ou ficando 15 s num site: a extensão do Chrome (`extensao-chrome/`) manda a URL da aba ativa
  para `127.0.0.1:47823/aba` (cabeçalho X-Bater-Ponto). Comparação de link em `app/src/comum`
  (`Links.kt`), que o app e o PC compilam juntos. O job `pc` do workflow só roda pelo "Run workflow"
  (quando o Fernando pede) e anexa `bater-ponto-pc-windows.zip` ao Release. Próxima etapa combinada: criar lembrete do PC pelo celular (precisa de um servidor).
- Celular do Fernando: Motorola Edge 60 Pro.
