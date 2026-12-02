# sotaque-app

App mobile do Sotaque, o tutor de idiomas para brasileiros. Kotlin Multiplatform com Compose Multiplatform: as telas e a lógica ficam em `shared/` e rodam no Android e no iOS.

Estado: **protótipo**. Login, escolha de idioma e nível, Home com as lições do idioma e a tela da lição, tudo falando com o [sotaque-core-api](https://github.com/DaviAlcanfor/sotaque-core-api). Prática por voz e revisão vêm nas próximas entregas.

## Stack

| Parte | Escolha |
|---|---|
| Linguagem | Kotlin 2.4 |
| Interface | Compose Multiplatform 1.13 (Material 3) |
| Navegação | Navigation Compose (rotas tipadas) |
| Estado | ViewModel + StateFlow, `collectAsStateWithLifecycle` |
| Rede | Ktor (OkHttp no Android, Darwin no iOS) + kotlinx.serialization |
| Build | Gradle 9.9 (wrapper), AGP 9.5, catálogo de versões em `gradle/libs.versions.toml` |

## Rodar no Android

Pré-requisitos: Android Studio (traz o JDK) e o core-api rodando no computador.

1. Suba o core-api aceitando o endereço do emulador:

   ```sh
   cd sotaque-core-api
   export DJANGO_DEBUG=1 DJANGO_ALLOWED_HOSTS=localhost,127.0.0.1,10.0.2.2
   uv run python manage.py migrate && uv run python manage.py loaddata demo_fr
   uv run python manage.py runserver 0.0.0.0:8000
   ```
2. Abra esta pasta no Android Studio e rode a configuração `androidApp` num emulador.

Pela linha de comando:

```sh
./gradlew :androidApp:assembleDebug        # APK em androidApp/build/outputs/apk/debug/
./gradlew :androidApp:installDebug         # instala no emulador ou celular conectado
```

O endereço do core-api vem de `sotaque.apiBaseUrl` em `gradle.properties`. O padrão `http://10.0.2.2:8000/` é o seu computador visto de dentro do emulador. Num celular de verdade, use o IP do computador na rede: `./gradlew installDebug -Psotaque.apiBaseUrl=http://192.168.0.10:8000/`. Para esse IP funcionar sem HTTPS, ele também precisa entrar em `androidApp/src/main/res/xml/network_security_config.xml`.

## iOS

O código já tem o alvo iOS (`shared/src/iosMain`, `MainViewController`), mas ele só compila no macOS com Xcode. O projeto Xcode (`iosApp/`) será criado quando houver um Mac.

## Testes

```sh
./gradlew :shared:testAndroidHostTest
```

Rodam no computador, sem emulador: o core-api é simulado com o `MockEngine` do Ktor (`shared/src/commonTest`).

## Organização

```
androidApp/                 Activity, ícone, onde guardar a sessão, endereço do core-api
shared/src/commonMain/
  App.kt                    tema + navegação; recebe AppConfig da plataforma
  core/                     cliente do core-api, modelos, rotas, estado de carregamento
  designsystem/             cores, fontes, botões, Tico, pixel art, bandeiras
  feature/<nome>/           uma pasta por tela: ViewModel + Composable
shared/src/iosMain/         ponto de entrada do iOS
```

Regras de código em [AGENTS.md](AGENTS.md).
