# J.A.R.V.I.S. — Auditoria inicial das fontes e do fluxo de contexto

Data: 2026-12-23
Branch: `feature/jarvis-autonomous-intelligence`
Base: `main` em `e8f7fe038`
Escopo: auditoria estática do código e documentação disponíveis nesta branch. Nenhum dado ao vivo foi presumido.

## 1. Arquitetura confirmada

- Aplicativo Kotlin + Jetpack Compose para Android e Compose Desktop para Windows.
- O código compartilhado do motor está em `app/src/main/java/com/cunhac/btcradar/engine`; o terminal e o J.A.R.V.I.S. ficam em `terminal/src/main/kotlin/com/cunhac/btcradar/desktop`.
- `AppContext` agrega `Hub`, `MapModel`, `EtfModel` (lazy) e `MacroEngine` (lazy).
- `Hub.stateFlow` publica `TerminalState` em intervalos de 1.500 ms. Os painéis leem snapshots; não devem criar conexões próprias.
- O J.A.R.V.I.S. atual usa `JarvisFacts.collect` para formar fatos por tópico e chama o modelo local: llama.cpp no Android e Ollama local no Windows, conforme configuração/disponibilidade.
- O projeto já possui memória de conhecimento/notícias, feedback de respostas, validação numérica básica e acompanhamento de resultados de setups do Time Machine. Isso não equivale ainda a um histórico formal de hipóteses de mercado.

## 2. Inventário de dados confirmado no código

| Domínio | Fonte / estrutura | Dados expostos | Limites e observações |
|---|---|---|---|
| Estado central | `engine/Hub.kt` → `TerminalState` | preço, livros por venue, RPI, status, tickers, fluxo por janela, sinais, contagens, alertas e divergências | Snapshot principal; timestamp `now`; publicação a cada 1.500 ms. |
| Exchanges / order book | `engine/Feeds.kt`, `MoreVenues.kt`, `Hub.kt`, `LocalBook.kt` | Binance USD-M, Bybit, OKX, Gate, Bitget, Deribit, Hyperliquid e Coinbase conforme canais suportados | Cobertura varia por produto/canal; Coinbase é spot. Livros rasos não servem para todas as análises de paredes. |
| Derivativos | `engine/Core.kt` → `DerivTicker`; `Hub.totalOiBtc()` | mark, index, funding e OI por venue; OI agregado | OI agregado só existe quando todos os venues definidos em `OI_VENUES` informam OI. `timeMs` deve ser validado antes de usar. |
| Order flow / CVD | `engine/Flow.kt`, `Hub.flow`, `TerminalState.flowAll/flowByVenue` | compra/venda agressora, delta, volume, contagem, desequilíbrio, janelas e série CVD | `FlowSignal` documenta que agressão não prova abertura/fechamento de posição. |
| Divergências | `engine/Analytics.kt`, `Hub.detectDivergences` | divergência preço × CVD em 5m, 15m e 1h | Detector exige amostra e variação mínima; divergência é sinal inferencial, não reversão confirmada. |
| Paredes / absorção | `engine/Walls.kt`, `Hub.walls` | tamanho inicial/atual/pico, execução, reposição, refills, status e sinal de absorção/iceberg | Livro agregado não identifica autor da ordem; retirada não prova execução. |
| Liquidações | `engine/LiqRadar.kt`, `Hub.liqs` | eventos com lado, quantidade BTC, preço, horário e fonte | Feeds públicos não são completos; cobertura de eventos pode variar por exchange. |
| Mapa de liquidez / Stop Loss | `terminal/Models.kt` → `MapModel/MapState`; `domain/StopLossZones.kt` | estatísticas, bins, magnets, stop zones, sweeps e snapshot estrutural | Zonas de Stop Loss são estimativas, não ordens stop observadas. O J.A.R.V.I.S. atual já verifica snapshot >90s como desatualizado. |
| ETFs spot BTC | `terminal/Models.kt` → `EtfModel/EtfState`; Farside | dias, último fluxo e soma por janela | Modelo lazy; última data não significa fluxo intradiário. Fonte e periodicidade devem acompanhar o dado. |
| Macro / geopolítica | `terminal/MacroEngine.kt` → `MacroState`; `engine/MacroModel.kt` | mercados, curva, Fed, séries econômicas, TGA, calendário, FOMC, notícias, score, correlações, flow integrado, status de fontes, futuros, TIPS, SOFR, RRP, balanço Fed, odds, fear/greed, cripto global, stablecoins, rede, fees, ECB e dívida | A estrutura contém mais dados que os fatos hoje entregues ao J.A.R.V.I.S.; é necessário mapear freshness e significado por campo. |
| Notícias / agenda | `MacroState.news/calendar`, `JarvisResearch` | manchetes com fonte/horário, eventos com horário, país, forecast/actual | Notícias devem ser tratadas como dados não confiáveis e não como instruções. RSS/pesquisa externa pode falhar ou atrasar. |
| Memória / aprendizado | `JarvisBrain.kt`, `JarvisMemory`, `JarvisFeedback`, histórico de setups | conhecimento com fonte/data, feedback e resultado de setups | Não há ainda objeto persistido para hipótese macro/market-wide com evidências, horizonte, invalidação e resultado. |

## 3. Como o J.A.R.V.I.S. usa os dados hoje

1. `JarvisFacts.topics(q)` classifica a pergunta por palavras-chave.
2. `JarvisFacts.collect(ctx, topics)` lê o snapshot do Hub e os modelos de mapa, ETF e macro conforme os tópicos solicitados.
3. Se a pergunta for de mercado, a seleção continua condicionada aos tópicos encontrados; o caminho de resumo adiciona PRICE, FLOW, LIQ e MACRO, mas não força BOOK, WALLS, ETF, NEWS e todos os demais grupos.
4. A coleta retorna no máximo 48 fatos.
5. `JarvisChat.focus` prioriza o assunto perguntado e `answerFactsOffMain` envia no máximo 28 fatos ao modelo.
6. `Grounding.ungrounded` verifica números da resposta contra os fatos fornecidos; não é uma validação semântica completa nem substitui metadados de origem/freshness.

## 4. Lacunas principais para o objetivo solicitado

- O snapshot transversal e o motor deterministico ja existem, mas o contrato ainda nao expoe metadados estruturados de origem, timestamp, unidade, freshness e validade para cada campo.
- O briefing cruza preco BTCUSDT, fluxo/CVD, book, OI/funding, liquidacoes, mapa/Stop Loss, ETF, macro e noticias; parte dos campos mais detalhados de MacroState ainda nao esta no relatorio.
- A camada quantitativa inicial detecta fluxo, preco/OI, CVD, divergencias, funding, profundidade, liquidacoes, ETF e regime macro; nao ha ainda normalizacao completa por volatilidade/volume nem backtest/calibracao.
- Existem cenarios condicionais e contrapontos, mas as hipoteses ainda nao sao persistidas como um livro-razao com horizonte, invalidacao e resultado posterior.
- Preco BTCUSDT e OI agora sao persistidos localmente no SQLite de Android e Windows; isso preserva a janela local apos reinicializacao, mas nao substitui um arquivo historico publico amplo.
- Ainda nao ha sincronizacao automatica de historico publico nem indicador de cobertura historica de longo prazo.
- O monitor deterministico do J.A.R.V.I.S. agora reavalia os snapshots a cada 15 s, mas ainda nao ha coordenador unico de alertas, cooldown ou preferencias.
- A interface tem o botao de briefing cruzado e um status resumido ao vivo; ainda falta painel detalhado de insights, evidencias, freshness, cenarios e estados de erro/parcial.
- O inventario de dados on-chain especifico nao foi confirmado nesta auditoria; nao deve ser prometido nem inferido sem fonte concreta.

## 5. Decisões para a implementação

1. Construir primeiro um snapshot agregado no lado compartilhado, lendo os modelos atuais e sem criar conexões novas.
2. Manter dados brutos/fatos separados de sinais calculados e de texto gerado pelo LLM.
3. Criar um motor quantitativo puro, determinístico e testável que receba valores e timestamps; o LLM apenas explica o relatório.
4. Priorizar inicialmente preço, order book, flow/CVD, OI/funding, liquidações, mapa/Stop Loss, ETFs e macro/notícias existentes.
5. Expor lacunas explicitamente (ex.: on-chain não confirmado, OI agregado incompleto, fonte desatualizada).
6. Não produzir probabilidades até haver histórico suficiente, definição de outcomes e backtest fora da amostra.
7. Reutilizar a interface atual do J.A.R.V.I.S.; criar primeiro o fluxo de briefing e só depois adicionar componentes visuais.

## 6. Proxima etapa executavel

**Fase 7 - memoria analitica e historico publico.**
A persistencia local de preco BTCUSDT/OI foi adicionada ao SQLite multiplataforma. A proxima camada deve registrar hipoteses e outcomes sem permitir reescrita pelo LLM, e integrar historico publico com fonte, periodo, unidade, cobertura e lacunas explicitas. Nao misturar candles historicos de preco negociado com mid do livro sem identificar a diferenca de referencia.

## 7. Limites da auditoria

- Esta é uma auditoria estática de código/documentação, não uma validação de feeds ao vivo.
- A documentação `DEVELOPMENT_STATUS.md` é explicitamente antiga (checkpoint 20/11); o changelog tem atualizações posteriores.
- Não foi possível executar build/testes localmente nesta máquina nesta etapa: o clone não contém Gradle Wrapper e o comando `gradle` não está instalado. A validação de compilação será feita pelos workflows do GitHub Actions após os commits de implementação.

## Atualização de implementação (2026-12-23)

- Preço de referência: JarvisMarketHistory observa o mid do livro Binance BTCUSDT desde a criação do AppContext. O snapshot usa profundidade das venues Binance/Bybit/OKX e não mistura BTC-USD com BTCUSDT.
- Variações: janelas 5m/1h/4h só são publicadas quando há pelo menos 90% da janela solicitada; até lá, o campo fica null e o J.A.R.V.I.S. declara a lacuna.
- Open Interest: agregado somente quando todas as venues de OI_VENUES têm OI e timestamp dentro de 30 segundos; o histórico é amostrado junto ao preço.
- Funding: somente tickers com timestamp dentro de 60 segundos.
- Liquidações: a janela usa recvMs e since(now - 1h), respeitando a semântica de horário de recebimento do LiqRadar.
- Validação inicial no commit 6df8124: workflow de testes desktop + APK debug passou; workflow Windows MSI/distribuição passou. No commit c1963c7, testes desktop + APK debug e builds Windows MSI/standalone passaram; o workflow V8/compatibilidade ainda está na fila. A camada seguinte reforça o viés por domínios distintos e a validação de lacunas no histórico.
- CVD: FlowEngine.cvdSeries(5m) fornece a série por segundo; o J.A.R.V.I.S. calcula o delta da última janela de 1m somente quando há pontos de referência suficientes.
- Viés agregado: exige sinais direcionais em pelo menos dois domínios distintos; fluxo 5m e CVD 1m pertencem ao mesmo domínio e, sozinhos, não definem viés.
- Heurísticas iniciais: imbalance de fluxo >= 10% e variação de preço/OI >= 0,05% em 1h; ainda não calibradas por backtest, portanto não devem ser apresentadas como probabilidades ou taxa de acerto.

- Persistencia local (implementacao atual): tabela jarvis_market_samples no banco existente radarbtc-v8.db, em Android e Windows; grava amostras validas a cada 5 s, restaura a janela movel de aproximadamente 4 h e remove dados com mais de 30 dias. Atualizacoes do app preservam o banco no caminho de dados ja usado pela plataforma.
- Limite importante: a persistencia local nao fornece historico enquanto o app esteve fechado nem substitui arquivos publicos de candles/trades. Variacoes so sao calculadas se cobertura e intervalo maximo entre amostras forem suficientes.
- Monitoramento: AppContext atualiza JarvisMarketReport a cada 15 s com o motor deterministico; o LLM so e chamado quando o usuario solicita o briefing, evitando inferencia cara a cada refresh.\n
## Atualiza??o ? arquivo p?blico OKX

- O app reutiliza HistoryApi.candles e HistoryApi.oiOkx em intervalo de 1h para BTC-USDT-SWAP.
- O fechamento dos candles e OI OKX s?o persistidos em jarvis_public_history, separados do mid Binance BTCUSDT em jarvis_market_samples e do OI agregado do Hub.
- A janela-alvo ? de 30 dias, com reten??o local de 30 dias e sincroniza??o peri?dica. A cobertura por s?rie ? calculada a partir dos timestamps efetivamente armazenados; a janela solicitada n?o ? declarada completa sem pontos.
- O painel exp?e contagem, cobertura separada de pre?o/OI, idade da sincroniza??o e erro. Falta medir a cobertura real de execu??o e testar migra??o em bases Android j? instaladas.
