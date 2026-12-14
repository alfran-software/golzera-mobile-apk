# GOLZERA MOBILE

Aplicativo Android de produção esportiva da ALFRAN SOFTWARE.

## Facebook Live

A transmissão pelo Facebook foi integrada à tela da partida. Durante a partida, abra os controles e toque em **TRANSMITIR AO VIVO NO FACEBOOK**. Informe a URL RTMPS e a chave fornecidas pelo Facebook Live Producer.

A saída é configurada em retrato 9:16 (720 × 1280), com áudio do microfone e placar atualizado aplicado ao vídeo pelo filtro OpenGL do RootEncoder. A câmera CameraX é liberada enquanto a câmera do motor RTMP está ativa e é vinculada novamente ao fechar o painel.

## Compilar

Abra a pasta raiz no Android Studio, aguarde a sincronização do Gradle e execute `app` em um dispositivo Android 8.0 (API 26) ou superior. Para gerar um APK de teste, use **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Dependências externas são resolvidas pelo Maven Central, Google Maven e JitPack.


## Correção de compilação 1.0.7

- Kotlin Gradle Plugin e Compose Compiler alinhados em 2.3.21 para evitar incompatibilidade com kotlin-stdlib 2.3.21 resolvida pelas dependências.
- Android Gradle Plugin mantido em 8.10.1 e Gradle CI em 8.11.1.


## Ajuste adicional de compilação

- Migração de `kotlinOptions.jvmTarget` para `kotlin.compilerOptions.jvmTarget` usando `JvmTarget.JVM_17`, conforme exigido pelo Kotlin Gradle Plugin 2.3.21.
- A configuração Java continua em Java 17; nenhuma funcionalidade do aplicativo foi alterada.


## Correção 1.0.8

- Corrigido o pacote do `TextFilterRender` para `com.pedro.encoder.input.gl.render.filters.object`, conforme a organização dos filtros de objetos do RootEncoder 2.8.2.
- Mantida a implementação do placar sobreposto no fluxo OpenGL da transmissão.


## Facebook Live (1.0.9)

O fluxo foi separado em duas etapas: configurar URL/chave e tocar em **Pronto**; depois, na tela da câmera, tocar em **Iniciar transmissão**. Durante a transmissão, o painel oferece **Encerrar transmissão**. A sobreposição RTMP é gerada pelo mesmo método de desenho e pela mesma geometria do `MotorGravacao`, em vez de usar um filtro de texto independente.
