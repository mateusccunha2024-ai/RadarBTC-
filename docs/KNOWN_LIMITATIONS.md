# Limitações conhecidas

1. Binance REST (snapshot do livro e OI) retorna HTTP 451 nos runners dos GitHub Actions nos EUA; no PC Windows no Brasil respondeu HTTP 200 para snapshot, OI atual e histórico em 23/12/2026. Quatro ciclos snapshot+deltas passaram, incluindo duas reconexões com 200 deltas sequenciais cada (45,1 s adicionais, sem gap de `pu`). Ainda pendentes: estabilidade de longa duração, aplicação do livro completo no app e comparação contínua com a tela Status.
2. Profundidade Bybit: livro completo (`orderbook.full` + REST de até 10.000 níveis por lado); níveis além de 10.000 só aparecem quando recebem atualização. Sem a foto REST, volta ao `orderbook.1000`.
3. Livro Binance: snapshot de 1.000 níveis; níveis além disso só aparecem quando recebem atualização.
4. Paredes: o livro público é agregado por preço; não identifica ordens individuais nem autores. “Sumiu” ≠ “executou”.
5. Sinais LONG/SHORT são inferências, nunca fatos.
6. Liquidações: feeds públicos não são completos (ver LIQUIDATION_VALIDATION).
7. Testes de interação ainda são parciais: o tutorial cobre avançar capítulo e fechar overlay; o PR #156 adiciona clique no botão de aba desktop; filtros/seletores adicionais, layouts e interações Android ainda precisam de testes.
9. Windows sem assinatura de código: SmartScreen mostra aviso.
10. Coinbase spot: `market_trades.side` representa o lado do maker; o parser inverte para obter o lado agressor. Esse feed é spot BTC-USD, distinto dos feeds perpétuos usados em alguns cálculos de derivativos.
11. Hyperliquid (20 níveis) e Bitget (15 níveis) têm livro raso: entram no consolidado e no fluxo, mas não no rastreador de paredes.
