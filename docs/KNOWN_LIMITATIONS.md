# Limitações conhecidas

1. Binance REST (snapshot do livro e OI) bloqueado por geografia nos servidores do GitHub; precisa ser confirmado no Brasil.
2. Profundidade Bybit: livro completo (`orderbook.full` + REST de até 10.000 níveis por lado); níveis além de 10.000 só aparecem quando recebem atualização. Sem a foto REST, volta ao `orderbook.1000`.
3. Livro Binance: snapshot de 1.000 níveis; níveis além disso só aparecem quando recebem atualização.
4. Paredes: o livro público é agregado por preço; não identifica ordens individuais nem autores. “Sumiu” ≠ “executou”.
5. Sinais LONG/SHORT são inferências, nunca fatos.
6. Liquidações: feeds públicos não são completos (ver LIQUIDATION_VALIDATION).
7. Testes automatizados de clique na interface ainda precisam ser ampliados.
8. A saúde de um canal deve distinguir frames de transporte (ACK/pong/heartbeat) de payloads de mercado processados; canais de eventos raros, como liquidações, não podem ser marcados como stale apenas por ficarem silenciosos.
9. Windows sem assinatura de código: SmartScreen mostra aviso.
10. Coinbase spot: `market_trades.side` representa o lado do maker; o parser inverte para obter o lado agressor. Esse feed é spot BTC-USD, distinto dos feeds perpétuos usados em alguns cálculos de derivativos.
11. Hyperliquid (20 níveis) e Bitget (15 níveis) têm livro raso: entram no consolidado e no fluxo, mas não no rastreador de paredes.
