# J.A.R.V.I.S. Speed + Stop Loss Liquidity Map

## Implemented

### Ollama / J.A.R.V.I.S.
- Ollama remains the only local LLM backend (qwen3:4b); no paid token API or DeepSeek dependency.
- Chat requests use JSON mode for structured final answers, keep Qwen's think mode disabled, and set keep_alive=30m.
- Checks the local Ollama API before launching a server, avoiding duplicate ollama serve processes.
- Reduces final-answer token budget from 260 to 160, fact selection from 56 to 28, fact snippets from 600 to 360 characters, and conversational history from four to two messages.
- Keeps answer generation asynchronous and uses intent-based research routing.
- Adds J.A.R.V.I.S. indicators for Ollama/model status, inference duration, research status and memory status.
- Liquidity questions receive the latest shared Stop Loss snapshot from the desktop map. Snapshots older than 90 seconds are rejected as stale.

### Stop Loss Liquidity Map
- Implemented in both Windows desktop and Android map modules.
- Estimates BUY-SIDE and SELL-SIDE zones using Binance 15m/1h/4h candles, swing pivots, equal highs/lows, daily highs/lows and proximity of public Binance/Bybit/OKX order-book levels.
- Adds markers directly to the price ladder and controls for interval, price range, sensitivity, confidence, side visibility and sweep events.
- Binance kline base-asset volume is retained as volumeBtc. The sweep detector compares the latest candle with up to 20 previous candles and flags volume participation at 1.5x or greater when enough history exists.
- Volume-confirmed breakouts are distinguished from possible sweeps. A volume spike confirms participation only; it does not establish aggressor direction or prove a reversal.

## Data integrity / limitations
- Public exchange feeds do not expose individual Stop Loss orders. Every zone is an estimate, never a confirmed stop order.
- No BTC quantity is assigned to estimated stops.
- The current sweep detector uses candle structure and relative volume. It does not yet confirm events using aggressor trade flow; confirmedByFlow remains false.
- The map reuses Binance, Bybit and OKX data. Hyperliquid is not wired into this map module yet; no synthetic Hyperliquid data is shown.
- Confirmed liquidations, observable order-book liquidity and estimated Stop Loss zones remain separate categories.

## Ollama measurement (indicative, not a controlled A/B test)
- Ollama: 0.40.19; qwen3:4b Q4_K_M, approximately 3.0 GB.
- An earlier short JSON test took 58.7 s.
- A later short JSON test with keep-alive took 42.92 s, with 0.01 s reported model-load time, 61 prompt tokens, 24 output tokens and approximately 2.36 generated tokens/s.
- Prompts and token counts were not identical, so these wall-clock measurements are not a valid apples-to-apples speedup claim.
- The model remained visible in /api/ps after the keep-alive request with a future expiry. Inference throughput remains the main bottleneck on this hardware; keep-alive avoids unload/reload costs but does not increase tokens per second by itself.

## Validation
- Desktop tests: 108 total, 0 failures, 2 skipped.
- Android unit tests: 8 total, 0 failures, 0 skipped.
- Android debug APK compiled successfully (app/build/outputs/apk/debug/app-debug.apk, approximately 194.9 MiB).
- Windows desktop distributable and MSI compiled successfully (desktop/build/compose/binaries/main/msi/StomperBTC-1.0.0.msi, approximately 123.7 MiB).
- The MSI icon uses the existing Android launcher foreground artwork; a 128px ICO is included at desktop/src/main/resources/StomperBTC.ico.
- These are validation builds, not a production release. The stable release was not replaced.


## Auditoria de integração — 2026-11-30

- O mapa do terminal (Android e Windows) consome os livros USDT de Binance, Bybit e OKX do `Hub` central. Hyperliquid permanece no Hub/fluxo, mas seu livro BTC-USD não é agregado à escada USDT até haver conversão USD/USDT explícita e timestampada. Candles, histórico de open interest e estatísticas resumidas continuam sendo consultados por REST; o mapa não abre uma segunda consulta REST de Order Book.
- Um snapshot de livro só entra na estimativa quando o feed reporta `LIVE`, o livro está válido e o timestamp tem até 15 segundos. Ausência ou atraso de fonte reduz a evidência em vez de preencher com dados artificiais.
- O J.A.R.V.I.S. serializa as inferências do Ollama. A chegada de uma pergunta interativa cancela a chamada da curadoria em segundo plano; a curadoria também verifica a fila antes de iniciar.
- A escala de fundo das zonas é uma representação visual da intensidade heurística. Confiança e intensidade não são probabilidades calibradas nem quantidade de ordens Stop.
- Hyperliquid permanece como feed público do Hub e do fluxo agressor, mas o livro BTC-USD é excluído da agregação Stop Loss USDT enquanto não houver uma conversão USD/USDT explícita e timestampada. Não é atribuída liquidação confirmada a essa fonte.
- A confirmação do detector de Sweep continua limitada a candle + volume relativo (>= 1,5x a média disponível). Fluxo agressor não é usado como confirmação nesta versão; volume elevado indica participação, não direção nem reversão.

## Validações ainda necessárias

O relatório de latência anterior (58,70 s vs. 42,92 s) não é um benchmark controlado. Para publicar a melhoria como concluída, repetir as medições com hardware e prompts idênticos, recolher first-token e tokens/s, medir CPU/RAM/GPU e executar os jobs Windows e Android na branch final. A comparação com a versão estável deve usar os mesmos casos e várias repetições.


## Roteamento de intenção e prioridade local — 2026-11-30

- Perguntas gerais sem intenção de atualidade seguem para o Qwen local quando não há memória/fatos pertinentes; não disparam RSS apenas por estarem sem contexto.
- Perguntas sobre notícias ou marcadas como atuais ("hoje", "agora", "latest", "today" etc.) continuam forçando pesquisa pública. Perguntas de mercado coletam primeiro dados vivos do Hub e pesquisam quando esses fatos faltam.
- Perguntas sobre stop loss, stops, BUY-SIDE/SELL-SIDE e sweeps são roteadas para o contexto LIQ do StomperBTC.
- Consultas interativas ao Ollama têm prioridade sobre a curadoria e os resumos de fundo. As tarefas de fundo compartilham o mesmo mutex e podem ser canceladas/adiadas quando o chat chega.
- A resposta geral utiliza JSON final, sem expor raciocínio interno e sem alegar pesquisa que não aconteceu.

## Itens não implementados / fora da validação atual

- Streaming progressivo de tokens e botão de cancelar uma conversa já enviada ainda não foram implementados.
- O benchmark comparável de primeira resposta/primeiro token, CPU, RAM e GPU depende de execução no PC de destino com o mesmo hardware e prompts.
- A confirmação de Sweep por agressor comprador/vendedor permanece pendente. O sinal de volume relativo não identifica a direção do agressor.
- A integração de sessões específicas, padrões de consolidação e eventos históricos de sweep/ liquidação confirmada como evidências separadas no score de zona ainda precisa de evolução adicional. O estimador atual prioriza pivôs de candles, máximas/mínimas diárias e livro visível.
