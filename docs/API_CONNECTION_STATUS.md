# Estado das conexões — CI internacional e validação no PC brasileiro (23/12/2026)

A execução de GitHub Actions ocorre em servidor nos EUA. As validações abaixo separam explicitamente o resultado desse ambiente do teste feito no PC Windows conectado no Brasil.

| Fonte | GitHub Actions (EUA) | PC Windows no Brasil (23/12/2026) | Evidência |
|---|---|---|---|
| Bybit livro 1000 | LIVE | Não testado nesta rodada | CI anterior: 1000/1000 níveis, 50–98 ms, 0 reconstruções |
| Bybit RPI | LIVE | Não testado nesta rodada | sequência ok; 0 níveis RPI no momento |
| Bybit trades/tickers/liquidações | LIVE | Não testado nesta rodada | CI anterior: OI ≈ 69.060 BTC |
| OKX livro 400 | LIVE | Não testado nesta rodada | CI anterior: 400/400 níveis, 50–79 ms, 0 reconstruções |
| OKX trades/OI/funding/mark/liquidações | LIVE | Não testado nesta rodada | CI anterior: OI ≈ 33.180 BTC; ctVal por metadados |
| Binance /public depth WebSocket | LIVE | **PASS** | socket recebeu `btcusdt@depth@100ms` (10.388 bytes) |
| Binance /market aggTrade WebSocket | LIVE | **PASS** | socket recebeu `btcusdt@aggTrade` (205 bytes) |
| Binance /market markPrice WebSocket | LIVE | **PASS** | socket recebeu `btcusdt@markPrice@1s` (223 bytes) |
| Binance /market forceOrder WebSocket | LIVE no CI; sem evento reportado | **Handshake PASS** | socket permaneceu OPEN por 4 s; nenhuma liquidação natural observada na janela |
| Binance depth REST snapshot | HTTP 451 no CI (EUA) | **HTTP 200** | snapshot BTCUSDT limit=1000; 1.000 bids, 1.000 asks; lastUpdateId recebido |
| Binance Open Interest REST | HTTP 451 no CI (EUA) | **HTTP 200** | `/fapi/v1/openInterest` retornou openInterest e timestamp |
| Binance Open Interest history REST | Restrito no CI (EUA) | **HTTP 200** | `/futures/data/openInterestHist` retornou 5 pontos de 5 min |

## Procedimento de validação local

- Requisições GET públicas para snapshot, OI atual e histórico; sem autenticação e sem alterar estado.
- WebSockets públicos de depth, market trades/markPrice e forceOrder.
- Nenhuma chave, credencial ou ordem privada foi utilizada.

## Limites desta evidência

- É uma amostra do PC Windows no Brasil em 23/12/2026; não garante disponibilidade contínua em outras redes, regiões ou horários.
- O canal forceOrder permaneceu conectado, mas nenhum evento real apareceu durante a janela. Isso não valida o parsing de um evento de liquidação natural nesta execução.
- Ainda faltam testes longos de reconexão e sincronização após perda de sequência, além da validação da tela Status no próprio aplicativo.
- A resposta de REST 200 confirma acesso ao endpoint, não substitui testes de estabilidade ou comparação contínua com a UI.
