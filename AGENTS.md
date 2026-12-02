# AGENTS.md

## Projeto
App mobile do Sotaque (tutor de idiomas A1–B2 para brasileiros). Kotlin Multiplatform + Compose Multiplatform; Android primeiro, iOS quando houver Mac. Toda regra de produto (conta, progresso, revisão) mora no sotaque-core-api; o app mostra e envia. Nunca chame o serviço de agentes direto do app.

## Regras
- Código novo vai em `shared/src/commonMain`. Só use `androidMain`/`iosMain` para o que é da plataforma (armazenamento, áudio), atrás de uma interface pequena em `core/`.
- Uma pasta por funcionalidade em `feature/`: ViewModel com estado imutável (`data class` ou `Loadable`) exposto como `StateFlow`, e o Composable que só desenha e repassa ações. Sem lógica de negócio em Composable.
- Navegação só por `Route` (`core/Routes.kt`), rotas tipadas.
- Rede só por `CoreApi`. Os modelos em `core/Models.kt` espelham o contrato `/api/v1` do core-api: mudou lá, muda aqui no mesmo dia.
- Cores, fontes e componentes vêm de `designsystem/` (espelho do sotaque-design-system). Pixel art sempre com `PixelImage`/`CircleArt` (sem suavização).
- Textos para o aluno em português do Brasil, "você", frases curtas, sentence case.
- Sem DI framework, sem camadas extras: o `App` monta o `CoreApi` e passa para os ViewModels. Adicione uma camada só quando houver um problema concreto.
- Dependência nova entra no `gradle/libs.versions.toml`, estável, com o motivo no PR.
- Nunca guarde segredo no código. Nunca logue o token de sessão.

## Comandos
- Build: `./gradlew :androidApp:assembleDebug`
- Testes: `./gradlew :shared:testAndroidHostTest`
- Java: use o JDK do Android Studio (`JAVA_HOME` = `.../Android Studio/jbr`).

## Antes de terminar uma mudança
Build e testes rodando de verdade, sem avisos novos do compilador.
