# CLAUDE.md — StomperBTC (leia isto antes de qualquer coisa)

App do Mateus: StomperBTC — Android (Kotlin + Compose) + Windows (Compose Desktop) estilo CoinGlass.
Liquidações, mapa de liquidez, order book, fluxo LONG/SHORT, ETFs spot de BTC, macro e assistente Jarvis.
Responda sempre em português do Brasil, curto e direto.

## Regras do projeto
- Toda mudança é ATUALIZAÇÃO deste mesmo app StomperBTC (mesmo pacote `com.cunhac.btcradar`, mesma assinatura). Nunca criar app novo.
- Dados só de fontes públicas (Binance, Bybit, OKX, Farside etc.). Segredos só via GitHub Secrets, nunca no código.
- Interface simples, minimalista e direta.
- Registrar cada atualização no topo de `docs/CHANGELOG.md` (formato: `## V8 — atualização N (data) · título`).

## Mapa do código (não explore o repo inteiro; vá direto ao arquivo)
- `app/src/main/java/com/cunhac/btcradar/`
  - `engine/` — motor de dados COMPARTILHADO Android + Windows: `WsConn` (conexões), `Feeds`/`ExtraFeeds` (corretoras),
    `Parsers`, `LocalBook`, `Hub` (estado central, publica a cada 1.500 ms), `Consolidate`, `Walls`, `Flow` (delta/CVD/sinais),
    `LiqRadar`, `Footprint`, `HeatmapModel`, `Macro*`, `HistoryApi`, `Trader*`.
  - `domain/LiquidityMap.kt` — zonas estimadas (Magnet Zones). Teste: `app/src/test/.../LiquidityMapTest.kt`.
  - `ui/` — telas Android: `map/`, `liquidations/`, `etf/`, `theme/`, `components/` (theme e components também vão pro desktop).
  - `desktop/` (dentro de app) — ponte Android do terminal: `RadarCore`, `RadarService`, `Jarvis*`, `AndroidPlatform`.
- `terminal/src/main/kotlin/` — UI do terminal (abas) usada pelo Windows: `Terminal.kt`, `*Tab.kt`, `Jarvis*.kt`, `I18n.kt`.
  Traduções em `terminal/src/main/resources/i18n/*.tsv`.
- `desktop/` — módulo Windows (`desktop/build.gradle.kts` junta engine + domain + ui/theme + ui/components + terminal).
- Regra de arquitetura: eventos processados na chegada; a UI só lê fotos do Hub; nenhum painel abre conexão própria.

## Docs (abra só o que a tarefa pedir)
- Curtos e úteis: `docs/PROJECT_ARCHITECTURE.md`, `docs/DEVELOPMENT_STATUS.md`, `docs/DATA_SOURCES.md`, `docs/KNOWN_LIMITATIONS.md`.
- GRANDES — não ler inteiros: `docs/CHANGELOG.md` (leia só as primeiras ~20 linhas para saber o nº da última atualização),
  `docs/JARVIS.md` e `docs/MACRO.md` (só se a tarefa for do Jarvis/Macro; use grep).

## Build (feito pelo GitHub Actions, não compile localmente sem necessidade)
- Push na `main` → `build-apk.yml` (APK assinado em Releases, versão 0.1.<run>) e `build-windows.yml` (instalador).
- Branch `v8` → `v8-check.yml`. `llama-compat.yml` compila as bibliotecas da IA para PC sem AVX2.
- Mudanças só em `docs/**`, `*.md` não disparam build.
- Falha de build abre uma issue "Falha no build N" com o trecho do erro: leia a ISSUE, não o log inteiro do Actions.

## Como trabalhar gastando pouco
1. Leia este arquivo; abra só os arquivos que a tarefa toca (use grep/find, não leia pastas inteiras).
2. Edite com mudanças pequenas e precisas; não reescreva arquivos inteiros.
3. Agrupe tudo num commit só por atualização (branch + PR + merge, como nas atualizações anteriores).
4. Depois do push, verifique só se apareceu issue de falha; não fique acompanhando o Actions.
5. Sem navegador, screenshots ou subagentes, a menos que seja indispensável.
