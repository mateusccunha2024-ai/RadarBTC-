# StomperBTC

Aplicativo Android (Kotlin + Jetpack Compose) e Windows (Compose Desktop): terminal de inteligência de mercado do Bitcoin, com mapa de liquidez, liquidações ao vivo (Binance, Bybit, OKX), order flow, book consolidado e fluxo dos ETFs spot de BTC nos EUA.

## Baixar
- **Windows 10/11 x64:** abra **Releases** e baixe o instalador MSI ou a versão portátil mais recente.
- **Android:** abra **Releases** e baixe o APK mais recente. Cada commit na `main` gera um build novo automaticamente.

## Módulos
- **Mapa de liquidez:** preço, funding, OI, zonas de atração e escada de preço com liquidações estimadas + paredes do book.
- **Liquidações:** feed ao vivo, totais da última hora e por corretora.
- **Order flow:** fluxo agressor, pressão compradora/vendedora e leitura do book.
- **ETFs:** fluxo do último pregão, 5 e 20 dias, gráfico de 30 pregões e quebra por fundo (fonte: Farside).

## Observações
- O mapa de liquidações é uma estimativa (como no CoinGlass): usa variação do open interest + alavancagens típicas.
- Ordens ocultas (icebergs) não aparecem em dados públicos; o app mostra as paredes visíveis do book.
- A identidade de pacote Android e o identificador de atualização do Windows são preservados para manter a atualização das instalações existentes.

## Configuração remota (sem reinstalar)

O Android e o Windows consultam `remote-config/radarbtc.json` no branch `main` a cada 5 minutos.
Os valores aceitos são validados antes de serem aplicados e a última configuração válida fica em cache
para uso offline. O app não executa código recebido pela rede.

Campos suportados no schema 1:
- `version`: inteiro crescente da configuração.
- `announcement`: aviso curto exibido no topo do terminal (até 180 caracteres).
- `refreshMs`: frequência de redesenho da interface, entre 250 e 5000 ms.

Para publicar uma alteração, edite o JSON no GitHub e faça merge na `main`. Os apps instalados
recebem a mudança em até cerca de 5 minutos, sem baixar APK/MSI. A atualização tradicional continua
disponível para mudanças de código, bibliotecas, telas novas ou alterações estruturais.
