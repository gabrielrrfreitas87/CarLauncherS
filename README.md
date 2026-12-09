# Banguela Launcher

Launcher Android para central multimídia (Torquehammer VPL-1109, Android 14).

- **Início**: player de música grande (capa, título, progresso, anterior/play/próxima), relógio, velocidade, Celta 3D com fundo transparente e 5 atalhos personalizáveis (segure para trocar).
- **Veículo**: painel com dados do carro e o Celta 3D.
- **OBD2**: Cockpit, Viagem, Análise, Saúde, Scanner, Telemetria e Conexão (adaptador ELM327 Bluetooth).
- **Navegação**, **Aplicativos**, **Ajustes** (cor de destaque, fonte, abertura com voz, OBD).
- Abertura com animação e áudio de boas-vindas.

Build: GitHub Actions (`.github/workflows/build.yml`) gera o APK debug.

## Abertura
Vídeo em `app/src/main/res/raw/splash_intro.mp4` (sem o texto original). A frase, o áudio da voz, o som do vídeo e o instante de entrada da voz são configuráveis em Ajustes → Abertura; também dá para escolher outro vídeo.
