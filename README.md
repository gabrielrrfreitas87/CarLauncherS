# Banguela Launcher — Customization Edition

Projeto Android em Kotlin + Jetpack Compose para central multimídia em orientação paisagem.

## Personalização

- Temas prontos: Noite, Banguela, Fúria, Apex e Lounge.
- Três estruturas distintas de tela inicial: Orbit, Lounge e Apex.
- Cor principal RGB com controles independentes de vermelho, verde e azul.
- Cor secundária para combinações e gradientes.
- Gradientes ativáveis/desativáveis.
- Superfícies: tema, fibra de carbono, preto fosco e metal escovado.
- Fontes alternativas: padrão, moderna, serifada, digital e cursiva.
- Preferências persistidas localmente.

## Recursos mantidos

- Player Android MediaSession.
- Navegação entre abas e gaveta de aplicativos.
- Atalhos e dock de aplicativos.
- Integração Bluetooth ELM327 / OBD-II.
- Painéis de diagnóstico e informações do veículo.
- Vídeo de inicialização configurável.

## Desempenho

A tela inicial não renderiza o carro em 3D. O painel utiliza componentes Compose, formas vetoriais e uma textura estática comprimida. A atualização dos dados OBD e mídia continua limitada pelos serviços já existentes.

## Compilação

O workflow original `.github/workflows/build.yml` foi preservado. Ele utiliza JDK 17, Gradle 8.7 e executa `gradle assembleDebug`, publicando o APK como artifact `CarLauncher-debug-apk`.
