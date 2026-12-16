# RegionWatcher

App Android nativo (Kotlin + Jetpack Compose) que monitora uma região retangular da tela e
dispara um alerta (vibração e/ou notificação sonora) quando o conteúdo dela muda. Caso de uso
original: perceber quando algo novo aparece em uma área específica da tela durante uma sessão
de Pokémon GO, sem precisar ficar olhando o app o tempo todo.

## Como funciona

1. Você concede as permissões necessárias (overlay, notificações, exceção de bateria).
2. Toca em **Selecionar região**: aparece um retângulo sobre a tela que pode ser arrastado
   (mover) e redimensionado (pelos cantos). Confirma com o botão flutuante.
3. Toca em **Iniciar monitoramento**: o Android pede confirmação de captura de tela
   (obrigatório a cada sessão, especialmente no Android 14+) e o serviço em primeiro plano
   começa a capturar frames periodicamente.
4. A cada frame, o app recorta a região selecionada, calcula um hash perceptual (dHash) do
   recorte e compara com o hash de referência. Se a distância de Hamming entre os hashes
   ultrapassar o limiar definido pela sensibilidade, um alerta é disparado e o frame vira a
   nova referência — com um período de debounce configurável antes de poder alertar de novo.

## Estrutura do projeto

```
app/src/main/java/com/example/regionwatcher/
├── MainActivity.kt              # Fluxos de permissão e navegação
├── RegionWatcherApp.kt          # Application: cria os canais de notificação
├── alert/AlertManager.kt        # Vibração e notificação de alerta
├── capture/DHash.kt             # Hash perceptual (dHash) implementado manualmente
├── data/AppSettingsRepository.kt# Persistência via DataStore (região + configurações)
├── model/                       # Region, AlertType, AppSettings
├── overlay/                     # Overlay de seleção de região (View + WindowManager)
├── service/MediaProjectionService.kt # Foreground service: captura + detecção
├── ui/                          # Telas em Jetpack Compose (principal e configurações)
├── util/                        # ScreenMetrics, BitmapUtils, PermissionUtils, canais
└── viewmodel/MainViewModel.kt   # StateFlow de região, configurações e status
```

Arquitetura MVVM simples: `MainViewModel` expõe `StateFlow`s lidos pela UI Compose;
`AppSettingsRepository` é a única fonte de verdade persistida (DataStore Preferences).

## Requisitos para compilar

- Android Studio (Koala ou mais recente) ou o Gradle standalone com **JDK 17**.
- SDK do Android instalado com `compileSdk = 35` / `targetSdk = 35` (Android 15), `minSdk = 23`.

## Compilando

### Opção A — Android Studio (recomendado)

1. Abra a pasta `RegionWatcher/` no Android Studio via **File > Open**.
2. O Android Studio detecta que falta o JAR do Gradle Wrapper e oferece para gerá-lo
   automaticamente (ou baixa a versão do Gradle declarada em
   `gradle/wrapper/gradle-wrapper.properties`, Gradle 8.7). Aceite e aguarde o sync.
3. Rode o app em um dispositivo/emulador com Android 6.0 (API 23) ou superior — para testar
   a captura de tela é necessário um dispositivo real ou emulador com suporte a MediaProjection.

### Opção B — linha de comando

O Gradle Wrapper (`gradlew`, `gradlew.bat` e `gradle/wrapper/gradle-wrapper.jar`) já está
incluído no repositório, então não é preciso ter Gradle instalado — só um JDK 17.

```bash
cd RegionWatcher
export JAVA_HOME=/caminho/para/jdk-17          # no Windows: set JAVA_HOME=C:\...\jdk-17
echo "sdk.dir=/caminho/para/Android/Sdk" > local.properties   # crie o arquivo local.properties
./gradlew assembleDebug                        # compila o APK de debug
./gradlew testDebugUnitTest                    # testes unitários do dHash
```

No Windows (PowerShell/cmd), use `gradlew.bat` no lugar de `./gradlew`.

O `local.properties` não é versionado (está no `.gitignore`) porque aponta para o caminho do
SDK na sua máquina — crie o seu apontando para onde o Android SDK está instalado
(ex: `sdk.dir=C:\\Users\\SEU_USUARIO\\AppData\\Local\\Android\\Sdk` no Windows, ou
`sdk.dir=/home/SEU_USUARIO/Android/Sdk` no Linux).

O APK gerado fica em `app/build/outputs/apk/debug/app-debug.apk`.

> Este projeto foi compilado e testado com sucesso (`assembleDebug`) usando JDK 17,
> Gradle 8.7, Android Gradle Plugin 8.5.2 e SDK compileSdk/targetSdk 35.

## Permissões usadas

| Permissão | Motivo |
|---|---|
| `SYSTEM_ALERT_WINDOW` | Desenhar o overlay de seleção de região sobre outros apps |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PROJECTION` | Rodar a captura de tela em primeiro plano (obrigatório desde o Android 10/14) |
| `POST_NOTIFICATIONS` | Mostrar a notificação persistente do serviço e os alertas (Android 13+) |
| `VIBRATE` | Alertar por vibração |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Pedir para o sistema não suspender o serviço em segundo plano |

A permissão de captura de tela (MediaProjection) não aparece no manifesto: ela é concedida
via diálogo do sistema (`MediaProjectionManager.createScreenCaptureIntent()`) e, a partir do
Android 14, precisa ser reconfirmada a cada nova sessão de monitoramento — o app já lida com
isso automaticamente, solicitando o diálogo toda vez que "Iniciar monitoramento" é tocado.

## Configurações disponíveis

- **Intervalo de captura**: 0,2s a 5s por frame (padrão: 1s).
- **Sensibilidade**: 0-100%. Quanto maior, menor a mudança necessária no recorte para
  disparar um alerta (internamente é convertida no limiar de distância de Hamming do dHash,
  que varia de 0 a 64).
- **Debounce**: 1 a 60 segundos de espera após um alerta antes de poder disparar outro
  (padrão: 10s). O frame de referência é atualizado no momento do alerta.
- **Tipo de alerta**: só vibrar, só som, ou ambos.

## Limitações conhecidas

- As coordenadas da região são salvas em pixels de tela; se o dispositivo girar ou a
  resolução mudar entre a seleção e o monitoramento, a região pode ficar desalinhada —
  refaça a seleção nesse caso.
- Alguns fabricantes (Xiaomi, Samsung, etc.) têm políticas agressivas de economia de bateria
  que podem encerrar o serviço mesmo com a exceção concedida; pode ser necessário liberar o
  app manualmente nas configurações específicas do fabricante.
- O overlay de seleção usa Views tradicionais (não Compose) por simplicidade e robustez ao
  rodar como uma janela do sistema (`TYPE_APPLICATION_OVERLAY`); a UI principal do app usa
  Jetpack Compose normalmente.
