<div align="center">

<a href="https://davialcanfor.github.io/sotaque-site/">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/DaviAlcanfor/sotaque-design-system/main/brand/sotaque-logo-reverse.svg">
    <img src="https://raw.githubusercontent.com/DaviAlcanfor/sotaque-design-system/main/brand/sotaque-logo.svg" alt="Sotaque" width="260">
  </picture>
</a>

# sotaque-app

**App mobile em Kotlin Multiplatform.**

![Kotlin 2.4](https://img.shields.io/badge/Kotlin_2.4-12372F?logo=kotlin&logoColor=white) ![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-12372F?logo=jetpackcompose&logoColor=white) ![Android](https://img.shields.io/badge/Android-12372F?logo=android&logoColor=white) [![License MIT](https://img.shields.io/badge/License_MIT-F4B331)](LICENSE)

Parte do Sotaque, tutor de idiomas para brasileiros:<br>
[core-api](https://github.com/DaviAlcanfor/sotaque-core-api) · [agents](https://github.com/DaviAlcanfor/sotaque-agents) · [channels](https://github.com/DaviAlcanfor/sotaque-channels) · **app** · [database](https://github.com/DaviAlcanfor/sotaque-database) · [design-system](https://github.com/DaviAlcanfor/sotaque-design-system) · [site](https://github.com/DaviAlcanfor/sotaque-site)

</div>

---

## Sobre

O app do Sotaque em Kotlin Multiplatform com Compose Multiplatform: telas e lógica ficam em `shared/` e rodam no Android e no iOS. Fala só com o [sotaque-core-api](https://github.com/DaviAlcanfor/sotaque-core-api); toda regra de produto (conta, progresso, revisão) mora lá.

Estado: **protótipo**, Android primeiro. O iOS já está no código comum, mas só compila no macOS.

### Telas

"Visual" quer dizer que a tela está pronta mas ainda não salva nada no core-api. As telas de referência estão no [sotaque-design-system](https://github.com/DaviAlcanfor/sotaque-design-system/tree/main/screens); o que falta para o app bater com elas está em `docs/plans/alinhamento-telas.md`.

| Tela | Referência | No app |
|---|---|---|
| Login e cadastro | | Pronta |
| Escolha de idioma e nível | `Language.dc.html` | Pronta |
| Home com os tópicos e a barra inferior (Conversar, Revisar, Progresso, Perfil) | `Main.dc.html` | Pronta, com streak e nome; sem missão do dia ainda |
| Lição com as expressões | | Pronta, com árabe da direita para a esquerda |
| Conversa com correção | `Chat.dc.html` | Pronta, com o core-api: texto e áudio gravado (Android; iOS ainda não grava) |
| Modo ao vivo (ligação com o tutor) | `Voice.dc.html` | Pronta, com o OpenAI Realtime: microfone aberto, interrupção, legenda e mudo (Android; iOS ainda não) |
| Revisão (flashcard) | `Review.dc.html` | Pronta, com o core-api: cartões das lições e das correções |
| Quiz | `Quiz.dc.html` | Pronta, com o core-api: perguntas dos cartões do aluno |
| Trilha e lição do alfabeto | `AlphabetTrack.dc.html`, `AlphabetLesson.dc.html` | Pronta, com o core-api: 28 letras do árabe e 24 caracteres do chinês, traçado com nota, lição concluída vira cartões |
| Progresso | `Progress.dc.html` | Pronta, com o core-api: sequência, cartões, acerto, semana e erros |
| Lembretes (ajustes das notificações) | `Notifications.dc.html`, `NotificationPlan.dc.html` | Salva os ajustes no core-api; o push sai no Android (precisa do `google-services.json`) |

## Começando

Pré-requisitos: Android Studio (traz o JDK) e o core-api rodando.

Para o push, baixe o `google-services.json` do Firebase e coloque em `androidApp/` (sem ele o build falha; o arquivo fica fora do Git). O app aponta para o core-api em produção.

Para rodar contra um core-api local:

1. Suba o core-api aceitando o endereço do emulador:

   ```sh
   cd sotaque-core-api
   export DJANGO_DEBUG=1 DJANGO_ALLOWED_HOSTS=localhost,127.0.0.1,10.0.2.2
   uv run python manage.py migrate
   uv run python manage.py runserver 0.0.0.0:8000
   ```

2. Abra esta pasta no Android Studio e rode `androidApp` num emulador.

Pela linha de comando:

```sh
./gradlew :androidApp:assembleDebug     # APK em androidApp/build/outputs/apk/debug/
./gradlew :androidApp:installDebug      # instala no emulador ou celular conectado
```

## Configuração

O endereço do core-api vem de `sotaque.apiBaseUrl` em `gradle.properties`. O padrão é o core-api em produção; `http://10.0.2.2:8000/` é o seu computador visto de dentro do emulador. Num celular de verdade, use o IP do computador na rede (`-Psotaque.apiBaseUrl=http://192.168.0.10:8000/`) e acrescente esse IP em `androidApp/src/main/res/xml/network_security_config.xml`.

## Testes e qualidade

```sh
./gradlew :shared:testAndroidHostTest
```

Rodam no computador, sem emulador: o core-api é simulado com o `MockEngine` do Ktor.

## Estrutura

| Pasta | Responsabilidade |
|---|---|
| `androidApp/` | Activity, ícone, onde guardar a sessão, endereço do core-api |
| `shared/src/commonMain/.../App.kt` | Tema e navegação; recebe `AppConfig` da plataforma |
| `shared/src/commonMain/.../core/` | Cliente do core-api, modelos, rotas e estado de carregamento |
| `shared/src/commonMain/.../designsystem/` | Cores, fontes, botões, Tico, pixel art e bandeiras |
| `shared/src/commonMain/.../feature/<nome>/` | Uma pasta por tela: ViewModel e Composable |
| `shared/src/commonMain/.../feature/chat/` e `feature/review/` | Conversa e revisão, com ViewModel e core-api |
| `shared/src/commonMain/.../feature/alphabet/` | Trilha de escrita, lição e traçado das letras |
| `shared/src/commonMain/.../feature/practice/` | Lembretes (salvos no core-api, que manda o push) |
| `shared/src/iosMain/` | Ponto de entrada do iOS |

## Documentação

| Documento | Conteúdo |
|---|---|
| [AGENTS.md](AGENTS.md) | Regras de código do app |
| [NOTICE.md](NOTICE.md) | Fontes de terceiros e licença da marca |
| [Plano do app](https://github.com/DaviAlcanfor/sotaque-core-api/blob/main/docs/app-mobile.md) | Fases, arquitetura e notificações |

## Licença

Código sob a licença MIT ([LICENSE](LICENSE)). Avisos de terceiros em [NOTICE.md](NOTICE.md).

<div align="center">

Feito por [Davi Alcanfor](https://github.com/DaviAlcanfor)

</div>
