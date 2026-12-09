# Car Launcher

Launcher Android para central multimídia de carro: painel de status, gauges, mídia, dock de apps, 6 temas e leitura OBD2 via adaptador ELM327 Bluetooth.

## Como gerar o APK

**Opção A – Android Studio (mais simples)**
1. Instale o Android Studio e abra a pasta `CarLauncher`.
2. Aguarde o *Gradle Sync* terminar (ele baixa tudo sozinho).
3. Menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. O arquivo fica em `app/build/outputs/apk/debug/app-debug.apk`.

**Opção B – GitHub Actions (sem instalar nada)**
1. Crie um repositório no GitHub e envie esta pasta (branch `main`).
2. Aba **Actions > Build APK > Run workflow**.
3. Baixe o `.apk` em *Artifacts* quando terminar.

## Primeiro uso

1. Instale o APK na central/celular (permita "fontes desconhecidas").
2. Aperte o botão **Home**: o Android pergunta qual launcher usar → escolha **Car Launcher** → *Sempre*.
3. Na aba **Mídia**, toque em *Liberar acesso à mídia* e ative o Car Launcher (é o que permite mostrar a música tocando).
4. Na aba **Ajustes**: escolha o tema, o nome do carro, cor ou foto do seu carro.
5. O app abre em **modo demonstração** (dados simulados). Para usar o carro de verdade:
   - Pareie o adaptador ELM327 em *Bluetooth* do Android (senha `1234` ou `0000`).
   - Ajustes > OBD2 > escolha o adaptador > **Conectar** e desligue o *Modo demonstração*.

## O que tem

- Tela **Veículo**: velocidade, rpm, marcha estimada, autonomia, bateria, combustível, água/óleo/carga/acelerador, player e carro no palco.
- **Navegação**: atalhos grandes para Waze / Google Maps (os que estiverem instalados).
- **Painel**: gauges de rpm, velocidade, água, combustível, bateria e carga do motor.
- **Mídia**: capa, título, controles e atalhos (Spotify, YouTube Music...).
- **Diagnóstico**: ler e apagar códigos de falha (DTC).
- Gaveta de apps com busca; segure um app para fixar no dock; botão **+** para escolher os fixados.
- Temas: Gelo (claro), Noite, Esporte, Neon, Eco, Âmbar.

## Limitações conhecidas

- Funciona com adaptadores **ELM327 Bluetooth clássico**. Modelos só BLE (Bluetooth Low Energy) não funcionam nesta versão.
- Pressão dos pneus (TPMS) **não vem pelo OBD2 padrão**, por isso não aparece. Precisaria de sensores TPMS Bluetooth.
- A **marcha** é estimada por rpm ÷ velocidade; ajuste as relações em Ajustes > Dados do veículo.
- Nível de combustível, temperatura do óleo e outros PIDs dependem de o seu carro responder a eles; o que não responder fica `--`.
- O mapa do fundo é só decorativo. A navegação real é feita pelo Waze / Google Maps.
- O carro mostrado é um desenho genérico; para ficar igual ao seu, use **Usar foto do meu carro**.
- Orientação travada em paisagem (central). Para mudar, edite `screenOrientation` no `AndroidManifest.xml`.

> Este projeto foi escrito sem acesso a um ambiente Android, então **não foi compilado nem testado em aparelho**. Se o build acusar algum erro, mande a mensagem que eu corrijo.

## Novidades
- **Abertura**: animação + voz "Bem-vindo ao Banguela" (Ajustes → Abertura; escolha sua logo e/ou áudio).
- **Aba Som**: equalizador integrado (presets, graves, loudness).
- **Aba OBD2**: Cockpit, Viagem, Análise, Saúde, Scanner, Telemetria e Conexão (substitui Painel/Diagnóstico).
- **Cor de destaque**: Ajustes → Cor de destaque; vale para o launcher e para a aba OBD2.
- **Tema Banguela** (preto e dourado, padrão), **tela Início** (mídia, navegação, atalhos) e **fonte** escolhível em Ajustes.
- **Carro 3D** (Celta preto) na tela Início: botão Foto/3D no painel do carro; arraste para girar; faróis e lanternas acendem.
- Atalhos da tela Início personalizáveis (segure para trocar); equalizador removido.

## Fúria Edition — atualização de interface

- A tela inicial foi redesenhada sem o painel/renderização 3D do Celta.
- Novo painel multimídia com capa, faixa, artista, progresso e controles de reprodução.
- Atalhos funcionais para Navegação, Aplicativos, OBD2 e Veículo.
- Indicadores compactos de áudio, veículo e conexão OBD2.
- Temas reduzidos a Noite, Banguela e Fúria.
- Fúria usa a textura de fibra de carbono já incluída no projeto.
- A preferência antiga de tema é normalizada para o intervalo dos três temas.
- O 3D fica desativado por padrão para reduzir uso de GPU e memória na central de 2 GB.

A compilação deve ser validada pelo workflow GitHub Actions do repositório.
