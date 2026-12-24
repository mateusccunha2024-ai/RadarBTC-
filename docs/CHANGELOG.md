## V8 — atualização 35 (2026-12-02) · Simulador de risco no Android
- Android recebe o simulador LONG/SHORT, alavancagem de 1x a 200x e margem isolada/cruzada, reutilizando o motor matemático compartilhado.
- Calcula exposição, quantidade BTC, margem, perda estimada, taxas, percentual do capital e relação risco/retorno; entrada e Stop Loss aparecem marcados na escada.
- Mantém o comportamento exclusivamente informativo, sem conexão de execução ou envio de ordens.

## V8 — atualização 34 (2026-12-02) · Faixa personalizada do Liquidity Map
- Android e Windows passam a oferecer ajuste contínuo da faixa de preço de ±2% até ±30%, em passos de 1%, ancorada no preço atual.
- A faixa selecionada alimenta a escada, os clusters e a estimativa de zonas Stop Loss; os filtros anteriores permanecem preservados.
- O controle é somente visual/analítico e não altera ordens ou posições.

## Correção de dados — semântica de trades Coinbase
- O canal Advanced Trade `market_trades` define `side` como lado do maker; o parser agora inverte esse lado para classificar corretamente o agressor/taker.
- Eventos com produto, lado, preço, quantidade ou timestamp inválidos são descartados em vez de receber direção/horário presumidos.
- Adicionados testes cobrindo maker BUY/SELL, produto não BTC, lado desconhecido e timestamp inválido.

# Changelog

## Em desenvolvimento — J.A.R.V.I.S. Autonomous Market Intelligence (2026-12-23)
- Hist?rico p?blico: sincroniza??o OKX BTC-USDT-SWAP 1h para candles/OI, armazenamento separado no SQLite Android/Windows, cobertura por s?rie e estado de sincroniza??o vis?vel no painel do J.A.R.V.I.S.
- Autonomia: AppContext atualiza a leitura deterministica do mercado a cada 15 s e o painel do J.A.R.V.I.S. exibe vi?s, quantidade de sinais e cobertura; o LLM continua sob demanda.
- Persistencia: amostras BTCUSDT/OI do J.A.R.V.I.S. sao gravadas no SQLite existente em Android e Windows e restauradas apos reinicializacao; retencao local de 30 dias.
- Confiabilidade: o viés direcional exige pelo menos dois domínios distintos; CVD e agressão pertencem ao mesmo domínio. Heurísticas iniciais estão explicitamente marcadas como não calibradas por backtest.
- Interface: botão "Gerar análise BTC" no painel do J.A.R.V.I.S. dispara um briefing cruzado com todos os módulos disponíveis.
- Plano e auditoria: checklist mestre e inventário das fontes reais do RadarBTC adicionados em docs/JARVIS_AUTONOMOUS_INTELLIGENCE_PLAN.md e docs/JARVIS_AUTONOMOUS_DATA_AUDIT.md.
- Snapshot transversal: primeira camada somente leitura reúne Hub, fluxo/CVD, derivativos, liquidações, mapa/Stop Loss, ETFs, macro e notícias sem abrir conexões duplicadas.
- Preço e histórico: série própria do mid Binance BTCUSDT e OI agregado recente é observada desde a criação do AppContext; não mistura pares USD/USDT e só exibe variações com 90% da janela coberta.
- Análise determinística: primeira versão cruza sinais e produz cenários condicionais, sem probabilidades artificiais ou envio de ordens.
- Validação: PR #149 aberto; CI inicial detectou artefatos textuais no fim de arquivos, removidos em 6df8124. Nesse commit, testes desktop + APK debug e build Windows passaram. A camada adicional de histórico BTCUSDT/OI e seus testes aguardam nova rodada de CI.


## V8 — atualização 34 (2026-12-05) · Terminal sem travadas ao ler o histórico
- **Desempenho:** as consultas ao banco local (SQLite) saíram da thread da interface. As abas Liquidity History, Status e o Heatmap de liquidações (marcas de liquidações reais) agora leem o histórico em segundo plano e mantêm o último resultado na tela enquanto atualizam, sem congelar o terminal quando o banco cresce.
- **Liquidity History:** o filtro por corretora, lado e pico mínimo deixou de ser refeito a cada redesenho da tela; só recalcula quando os dados ou os filtros mudam.
- **Validação:** compilação do módulo `:desktop` no CI; nenhuma mudança no motor, nos dados ou no formato do banco.

## V8 — atualização 33 (2026-12-01) · Liquidity Map Pro — simulação de risco
- **Motor de risco:** calcula quantidade em BTC, exposição, margem inicial estimada, distância do stop, perda bruta, taxas informadas, perda total, percentual do capital e relação risco/retorno.
- **Alavancagem:** seletor de 1x a 200x para simulação. O valor altera a margem estimada, não o PnL de uma exposição fixa. Não representa limite liberado pela exchange.
- **Stop no mapa:** entrada e Stop Loss definidos no simulador recebem marcações EN/SL na escada de preços.
- **Liquidação:** estimativa isolada somente quando a taxa e o valor de manutenção são informados; modo cruzado não exibe preço estimado sem dados completos da carteira.
- **Segurança:** recurso somente de simulação; nenhuma ordem é enviada e nenhuma posição da corretora é alterada.
- **Validação:** `:desktop:test` e compilação do terminal compartilhado concluídos com sucesso; build Android não executado localmente (Android SDK ausente).

## V8 — atualização 32 (2026-11-30) · Hub compartilhado e prioridade do J.A.R.V.I.S.
- **Order Book do mapa:** passa a consumir snapshots vivos do Hub compartilhado para Binance, Bybit e OKX; remove consultas REST duplicadas de livro a cada 30 s. Hyperliquid continua no Hub, mas BTC-USD não entra na escada USDT sem conversão explícita.
- **Validade dos feeds:** livros inválidos, desconectados ou com mais de 15 s são excluídos da evidência estimada.
- **J.A.R.V.I.S.:** conversas interativas podem interromper a curadoria de pesquisas em segundo plano; todas as inferências locais usam o mesmo limitador.
- **Mapa:** legenda distingue liquidações estimadas por OI, book observável e zonas Stop Loss estimadas; intensidade visual usa transparência, sem inventar BTC em stops.
- **Validação:** workflow de testes habilitado na branch de feature; resultados ficam condicionados à conclusão dos jobs.

## V8 — atualização 31 (2026-11-30) · identidade StomperBTC
- **Nome do aplicativo:** Radar BTC passa a se chamar **StomperBTC** no Windows e Android, sem alterar o pacote Android nem o identificador de atualização do instalador Windows.
- **Novo ícone oficial:** arte enviada pelo usuário aplicada ao ícone do instalador/atalho Windows e ao launcher Android, incluindo ícone adaptativo.
- **Builds:** instaladores, versão portátil e APK passam a usar StomperBTC nos nomes e títulos de release. Funcionalidades e dados do terminal permanecem preservados.


## V8 — atualização 30 (2026-11-29) · Professor local do J.A.R.V.I.S. via Ollama
- **J.A.R.V.I.S. continua sendo a única voz do usuário:** o Ollama não aparece no chat, não recebe perguntas nem devolve respostas.
  Ele atua somente como professor local de pesquisa: lê títulos já coletados pelo Jarvis e sugere, no máximo, três buscas futuras.
- **Privado e sem cobrança por token:** a integração usa exclusivamente `http://127.0.0.1:11434` do próprio PC. Sem Ollama rodando,
  o Jarvis segue normalmente; não há envio de texto a serviços externos nem chave/API embutida.
- **Barreira contra conteúdo malicioso:** manchetes são tratadas como dados não confiáveis, a saída do professor aceita apenas consultas
  curtas filtradas e essas consultas voltam à pesquisa normal, que mantém fonte, data e confirmação. Nada gerado pelo modelo vira fato
  ou resposta diretamente.
- **Controles em ⚙ › Inteligência:** liga/desliga, situação, modelo, última revisão e botão para testar a revisão. No aprendizado
  contínuo, a curadoria ocorre a cada seis rodadas para não pesar no PC.

## V8 — atualização 29 (2026-11-28) · Jarvis sem voz por enquanto + correções
- **Voz do Jarvis desligada por enquanto** (`VOICE_ENABLED = false` em `JarvisCore.kt`): a voz de mordomo levava ~1 min por frase
  num PC sem placa de vídeo e não roda no celular. Respostas só em texto; o microfone (fala → texto) continua. Botões de voz
  ("Voz: ligada", "ouvir", "Testar a voz") ficam escondidos. Visual HUD, comandos de tela e o resto do Jarvis seguem iguais.
- **Variação do preço** (Jarvis e telas): sem histórico cobrindo a janela não mostra mais "em 1 h"/"em 4 h" com o mesmo número;
  o Jarvis diz "desde que o app abriu (X min)" e cita a variação de 24 h.
- **Cérebro compartilhado**: a sincronização dava HTTP 400 (o "+" do fuso da data ia sem codificar na URL). Corrigido.

## V8 — atualização 28 (2026-11-28) · Jarvis mexe no app + HUD holográfico
- **Jarvis controla a tela** por texto ou voz, mesmo sem a IA local: "abre o livro da Binance agrupado em 100", "vai para ETFs",
  "tema claro", "aumenta o zoom", "fonte maior", "liga as notas", "grandes negócios acima de 5 BTC", "testa o alerta",
  "pausa os alertas por 1 hora" — vários pedidos na mesma frase com "e depois". Confirma o que fez e uma varredura holográfica
  passa pela tela. A IA local também pode pedir a ferramenta `tela`. Nunca envia ordens (`JarvisActions.kt`).
- **HUD holográfico do Jarvis** (ciano, só nele): núcleo animado que gira mais rápido quando pensa/ouve/fala, grade e cantos de
  mira no painel, painel que desliza ao abrir; nos painéis do app, cantos de mira dourados discretos; preço pisca verde/vermelho
  ao mudar; troca de aba com esmaecer curto. ⚙ › "Animações do HUD" › Movimento reduzido deixa tudo parado.
- **Atalhos**: Ctrl+1…9 abre as abas, Ctrl+Tab / Ctrl+Shift+Tab passam de aba, Ctrl+J abre/fecha o Jarvis.
- **Livro de ofertas**: opção "Colunas de todas as corretoras" (Bitget, Hyperliquid e Coinbase com coluna própria) e o spread
  real ao lado do spread agrupado.
- **Alertas**: botão "Testar alerta agora" e "Pausar 1 h" / "Retomar".
- **Voz**: junta a voz Jarvis pelo VoiceStudio da branch v8 (mordomo britânico calmo, voz grave; desenhada, não clonada).
- Testes novos: `JarvisActionsTest`, `VenueArraysTest` (toda lista por corretora tem posição para todas).
- **Correções da rodada de testes**: "OI somado" nunca aparecia (exigia open interest da Coinbase, que é à vista) — agora soma só
  os perpétuos (`OI_VENUES`); Jarvis abre a página pedida dentro da aba ("paredes de compra", "perfil de volume", "resumo");
  Grandes negócios ganhou "Mínimo automático (1% maiores da última hora)"; Zonas ímã sem painel "Como ler" vazio;
  textos com "3 corretoras"/"Binance, Bybit e OKX" e "contorno laranja" atualizados.
- **Relógio do aparelho**: o app mede a diferença para a hora da Bybit (ao abrir e a cada 10 min) e corrige a latência dos livros
  — num PC 58 s atrasado ela aparecia sempre 0 ms. Status › Desempenho mostra "Relógio do aparelho" e como acertar (`ExchangeClock`).
- Coinbase: latência usava a hora local; agora usa o `timestamp` da Coinbase. Bybit RPI vazia mostra "sem ordens RPI agora".
- Jarvis: "qual o open interest?" virava comando de tela ("open" em inglês) — inglês só com frase completa ("open the", "go to")
  e, se nada for reconhecido, a pergunta segue para os dados. Ctrl+Tab rápido não pula mais abas.
- Derivativos por corretora: só perpétuos (Coinbase é à vista).

## V8 — atualização 27 (2026-11-28) · novo visual "terminal noturno âmbar"
- **Paleta nova** (PC e celular): grafite quente no tema escuro e papel no claro, em vez de preto puro e cinza frio.
  Acento **dourado suave** e raro (marca, aba atual, título de painel, Jarvis); avisos em laranja; compra/venda verde/vermelho.
- **Fontes próprias embutidas**: Inter (textos) e JetBrains Mono (preços e tabelas), licença OFL (`resources/fonts`).
  Se faltarem, o app usa a fonte do sistema.
- **Topo limpo**: preço maior com a variação de 24 h ao lado; conexões viram bolinhas (detalhes na aba Status);
  botões em ícones (ⓘ notas, ☾/☀ tema, ⚙ visualização). Layout geral mais compacto (mais dados por tela).
- **Componentes**: painéis, filtros, botões, campos e etiquetas com cantos arredondados; opção escolhida agora é
  preenchida e em tinta forte (antes: contorno laranja em todo filtro ligado). Títulos de painel com traço do acento
  e espaçamento de letra; números com dígitos de largura fixa em todo o app.
- **Correções**: "Resumo do livro exibido" com faixa manual mostrava "Maior BID 0,0" (contava o livro inteiro, até
  ordens-isca perto de US$ 0); agora vale só para a faixa exibida. Juros do Fed mostravam "(-0 bp)".

## V8 — atualização 26 (2026-11-28) · correção: app Windows fechava ao abrir, contagem de livros e tela Status
- **Windows fechava sozinho ao abrir** (`Index 4 out of bounds for length 4`): o livro consolidado guardava só 4 posições,
  mas Bitget, Hyperliquid e Coinbase entraram nele. Agora tem uma posição por corretora + RPI da Bybit (`ConsRow.RPI`).
- **Trades da Hyperliquid e da Coinbase falhavam sempre** (`falha de parsing: Index 18 out of bounds`): o footprint
  usava a posição da corretora no enum em vez da posição entre as corretoras principais. Corrigido (`FootprintStore.SLOT`);
  fluxo, CVD e footprint voltam a receber essas duas corretoras.
- **Cores das corretoras**: a lista tinha 6 cores para 10 corretoras; gráficos com Hyperliquid/Coinbase podiam fechar o app.
- **"6/3 livros ao vivo"**: o total de livros estava fixo em 3 (cabeçalho, celular e Jarvis). Agora usa o nº real de corretoras.
- **Status › Livros**: a 4ª linha era sempre chamada de "Bybit RPI" (hoje é a Bitget); a RPI agora tem linha própria.
  A lista de conexões rola dentro do painel no PC, para "Livros" e o log não sumirem da tela. "Fontes" atualizado.
- **CVD por corretora**: o gráfico só desenhava Binance, Bybit e OKX; agora desenha as 6 da legenda.
- Testes novos: `footprint_acceptsEveryCoreVenue` e `consolidate_acceptsEveryCoreVenueAndRpi`; o teste que falhava no CI
  (`footprint_aggregatesBySideAndStep`) volta a passar.
## V8 — correção (2026-11-28) · corretoras novas não derrubam mais o app
- O Footprint, o livro consolidado e as cores dos gráficos de CVD tinham espaço só para as corretoras antigas: negócios e livros
  da Bitget, Hyperliquid e Coinbase podiam fechar o app. Corrigido e coberto pelo teste `NewVenuesTest` (verificação V8 #78:
  todas as corretoras LIVE, todos os testes passando).
## V8 — atualização 25 (2026-11-28) · Uma voz só, português por padrão e troca de idioma por pedido
- **Uma voz só:** saiu a lista de vozes e o seletor de motor. O Jarvis tem uma voz masculina e calma; em ⚙ › Voz aparece
  "Voz: Jarvis · português", a velocidade e o teste.
- **Português por padrão:** o Jarvis sempre começa falando e respondendo em português, mesmo com o app em outro idioma.
- **Outros idiomas quando pedir:** "fale em inglês", "responda em espanhol", "speak English", "parle français"… trocam o
  idioma das respostas, da voz e do microfone (Whisper) até pedir outro ou "volte para o português" (ou o botão
  "Voltar ao português"). Dá para perguntar junto: "fale em inglês: como está o funding?". Inglês, espanhol, francês,
  italiano, japonês e chinês têm voz no aparelho; alemão, russo e coreano ficam só na tela sem o VoiceStudio.
  A IA local responde direto no idioma pedido; respostas montadas pelo app são traduzidas na hora (precisa de internet).
- **VoiceStudio automático (Windows, opcional):** com o VoiceStudio (github.com/debpalash/voicestudio) aberto no mesmo PC,
  o Jarvis usa ele sozinho, com a mesma voz em todos os idiomas: mordomo britânico, calmo, de voz grave (etiquetas
  "male, middle-aged, low pitch, british accent" e semente fixa; não é cópia da voz do ator). Fechado, usa a voz do
  aparelho. Gera a próxima frase enquanto a atual toca. O VoiceStudio é instalado à parte (AGPL-3.0; modelo OmniVoice
  só para uso não comercial).

## V8 — atualização 24 (2026-11-28) · economia de bateria automática (Android)
- **Liga sozinha** com o app em segundo plano, bateria em 20% ou menos (fora da tomada) ou economia de energia do Android ligada:
  pausa Hyperliquid, Coinbase e o livro/fluxo da Bitget e atualiza a tela a cada 5 s. Binance, Bybit, OKX, liquidações e
  alertas continuam. Volta ao normal sozinha (`Economy.kt`, `Hub.setEconomy`).
- **Configurações › "Economia de bateria automática"** para desligar, se preferir tudo sempre ao vivo.

## V8 — atualização 23 (2026-11-28) · widget na tela inicial (Android)
- **Widget "Radar BTC"** (3×2, redimensionável): preço, funding, liquidações da última hora (longs × shorts) e a leitura do fluxo.
  Com o app aberto ou em segundo plano, atualiza a cada 30 s com os dados ao vivo; com o app fechado, o sistema atualiza a
  cada 30 min só preço e funding (uma consulta leve à Bybit). Toque abre o app.

## V8 — atualização 22 (2026-11-28) · livro completo da Bybit (até 10.000 níveis)
- **Bybit:** troca o livro de 1.000 níveis pelo livro completo (`orderbook.full.BTCUSDT` + foto REST `/v5/market/full_orderbook`,
  até 10.000 níveis por lado), seguindo o procedimento da Bybit: guarda os deltas, busca a foto, aplica só os posteriores e
  confere `u` a cada mensagem (quebra = nova foto). Paredes bem longe do preço passam a aparecer no livro, no consolidado e no
  rastreador de paredes.
- **Seguro:** se a foto REST falhar 3 vezes (ex.: bloqueio regional), volta sozinho ao livro de 1.000 níveis e registra no log.

## V8 — atualização 21 (2026-11-28) · mais corretoras: Hyperliquid, Coinbase e Bitget
- **Hyperliquid (perp on-chain):** livro (20 níveis), trades, open interest, funding e mark (`HyperliquidFeed`).
- **Coinbase (spot BTC-USD):** livro level2 com controle de sequência (quebra = nova inscrição) e trades (`CoinbaseFeed`).
  Primeiro fluxo spot do app: mostra quando o comprador americano está puxando.
- **Bitget:** além das liquidações, agora livro (15 níveis), trades, funding, mark e OI (`BitgetBookFeed`).
- As três aparecem em todos os filtros de corretora, no livro consolidado, no fluxo, no CVD e no OI somado. Livros de foto curta
  (Hyperliquid e Bitget) não entram no rastreador de paredes (`Venue.deep`), para não gerar falsos "parede sumiu".

## V8 — atualização 20 (2026-11-28) · cérebro compartilhado e aprendizado diário grátis
- **Sempre sincronizado:** o cérebro na nuvem sincroniza sozinho ao abrir o app e a cada 15 min (não há como desligar).
- **Compartilhado entre os aparelhos:** cada aparelho traz o que os outros aprenderam: conhecimentos (manchetes, conceitos, resumos),
  planos conferidos (entram no placar e na calibração do autoajuste) e respostas aprovadas com 👍. Precisa rodar uma vez
  `docs/supabase/cerebro-compartilhado.sql` no Supabase (libera a leitura entre aparelhos; a escrita continua só nas próprias linhas).
- **Aprendizado diário grátis (`JarvisExamples.kt`):** os 2 exemplos aprovados mais parecidos com a pergunta entram no prompt da IA
  como referência de estilo e assunto (os números continuam vindo só dos dados e passam pela checagem). Sem GPU e sem custo.
- **Painel › Cérebro na nuvem:** mostra quanto veio dos outros aparelhos e quantos exemplos aprovados estão em uso.

## V8 — atualização 19 (2026-11-28) · design para tablet e aviso de plano no alvo/stop
- **Tablet:** celular com tela de 760 dp ou mais usa menu lateral com os grupos de abas (toques de 48 dp, aba atual marcada),
  mais respiro no conteúdo e, deitado (1100 dp ou mais), o Jarvis abre ao lado em vez de cobrir a tela.
- **Alerta novo "Jarvis: plano no alvo ou no stop" (`PLAN_HIT`):** a cada minuto confere os planos de hoje (BTC pelo preço ao vivo,
  ações pelo Yahoo) e avisa uma vez quando o preço bate o alvo ou o stop depois da entrada. Já vem ligado.

## V8 — atualização 18 (2026-11-28) · Jarvis melhora sozinho todo dia
- **Autoajuste diário (`JarvisTune.kt`):** uma vez a cada 20 h, no próprio aparelho e sem custo: confere os planos encerrados,
  recalibra a chance de alvo do Time Machine pelo que aconteceu de verdade (a partir de 10 planos, com peso crescente),
  marca ativos em que os planos vêm batendo no stop (8+ planos, 70%+ no stop) e refaz a prova de roteamento guardando a evolução.
- **Respostas de trade** mostram a chance de alvo "ajustada pelo placar" e avisam nos ativos com muito stop.
- **Painel do Jarvis › Inteligência:** nova seção "Autoajuste diário" com o último ajuste, a calibração, a evolução do roteamento,
  as perguntas que ainda erra e o botão "Ajustar agora". Testes: `JarvisTuneTest`.
- **Projeto:** `CLAUDE.md` (mapa do projeto) e builds que ignoram mudanças só de documentação.

## V8 — atualização 17 (2026-11-28) · Jarvis no PC sem AVX2, aprender sem parar e mapa do cérebro
- **A IA roda em processador sem AVX2:** o teste no PC (Core i7 de 2ª/3ª geração) mostrou a biblioteca da IA morrendo por
  instrução que o processador não tem. O instalador do Windows agora traz duas versões compatíveis (só AVX e só SSE),
  compiladas no CI (workflow "IA compatível"). Se a padrão cair por instrução ilegal, o Jarvis tenta a próxima sozinho e
  guarda a que funcionou (⚙ › Cérebro mostra a biblioteca em uso).
- **Plano de trade honesto:** se depois da entrada o preço já bateu no stop (ou no alvo), o cartão mostra "setup encerrado",
  o risco BLOQUEIA (novas checagens "Preço atual acima do stop" e "Stop e alvo ainda não atingidos hoje") e não há boleta.
- **Conversa sem a IA:** responde cumprimentos ("oi, tudo bem?"), explica 23 conceitos de mercado com o valor ao vivo
  ("o que é funding?") e coloca primeiro os dados do assunto perguntado.
- **Microfone:** ignora silêncio e ruído (antes o Whisper inventava "Eu não sou de você." e enviava sozinho).
- **Voz:** lê só as 2 primeiras frases; o resto fica na tela.
- **Aprender sem parar:** um botão liga e o Jarvis aprende em rodadas de 20 minutos (manchetes + termos novos) até você
  desligar; continua ligado depois de reabrir o app. A curiosidade agora ignora músicas, filmes e esporte e apaga os
  conceitos desse tipo aprendidos antes.
- **Mapa do cérebro:** botão "Mapa" no Jarvis. Cada habilidade é uma região (raciocínio, visão = mercado ao vivo, memória,
  curiosidade, pesquisa, linguagem, instinto de trade, fala, audição, habilidades, autoavaliação, nuvem) com cor de estado;
  tocar abre a explicação, os números e os botões.
- **Painel:** o erro da IA aparece inteiro com "Tentar de novo" e "Usar a IA leve" sempre à vista; trocar de modelo apaga o
  erro antigo; rótulos do gráfico do Time Machine não se sobrepõem; legenda não corta; scanner diz "bolsa fechada" no fim de
  semana; GOOGL cabe na lista.
- **Windows:** abrir o app de novo traz a janela aberta para a frente (sem o aviso "já está aberto").

## V8 — atualização 16 (2026-11-28) · A IA do Jarvis não derruba mais o app
- **Causa encontrada (log do PC):** o app fechava ao falar com o Jarvis porque a IA local (llama.cpp) carregava o modelo dentro
  do próprio app. Um erro nativo ali (instrução que o processador não tem, modelo que a biblioteca não aguenta, falta de memória)
  matava o app inteiro na hora, sem passar pelo registro de erros. Por isso não aparecia nenhum motivo.
- **IA em processo separado:** no Windows o RadarBTC.exe abre a IA num segundo processo; no Android ela roda no processo
  ":jarvis". Se a IA cair, só ela morre: o app continua aberto, responde com os dados do app e o painel mostra o motivo
  (processador sem AVX2, falta de memória, erro na biblioteca nativa, demora). O modelo que caiu fica desligado até "Tentar de novo".
- **Teste automático da queda:** o CI testa a IA em processo separado no Linux, no RadarBTC.exe do Windows e no emulador Android,
  carrega a IA leve, responde, derruba a IA de propósito e confere que o app continua e se recupera.

## V8 — atualização 15 (2026-11-27) · Jarvis não fecha o app e aprende coisas novas sozinho
- **O app não fecha mais ao abrir o Jarvis:** ao abrir o painel nada pesado roda na hora (pesquisa e sincronização esperam o
  painel abrir); a IA só carrega se houver memória livre para ela (senão avisa e responde com os dados do app); o microfone carrega
  fora da tela principal (antes podia travar a tela e o sistema fechava o app); todo botão do painel virou à prova de erro.
- **Se o app fechar, ele lembra por quê:** guarda o motivo e, se estava com o Jarvis aberto, a próxima abertura é em modo seguro
  (nada roda sozinho) e mostra o motivo no painel. Quem fechar o app continua desligado até você tocar em "Tentar de novo".
- **Aprende coisas novas sozinho:** quando um nome ou termo novo aparece em 3+ manchetes de 2+ fontes nas pesquisas, o Jarvis lê o
  resumo na Wikipedia, guarda com o link (como "Conceito (Wikipedia)") e passa a pesquisar notícias sobre ele. Roda com a pesquisa
  diária e pelo botão "Aprender coisas novas agora" em ⚙ › Inteligência, que também mostra o que aprendeu recentemente.
- **Teste no celular de verdade:** cada mudança agora abre o Jarvis num emulador Android, baixa a IA, a voz e o microfone e usa tudo.

## V8 — atualização 14 (2026-11-27) · Jarvis aprende sozinho
- **Não inventa números:** cada número da resposta da IA é conferido contra os dados; se não bater, ela refaz ou a resposta sai direto dos dados.
- **Ferramentas:** a IA escolhe o que consultar antes de responder (dados do app, memória, comparar dois ativos, notícias, plano com outro stop/alvo). Pedidos como "plano da Tesla com stop de 1% e alvo 3R" funcionam.
- **Memória com pesquisa diária** na internet (Google News, sem chave; no celular só no Wi-Fi), com fonte, data e confirmação por 2 fontes.
- **Placar:** os planos do Time Machine são conferidos depois com o que aconteceu; mostra acerto previsto × real.
- **👍/👎** em cada resposta: viram exemplos de treino e pesquisa do dia seguinte.
- **Habilidades** propostas pelo uso (receitas de pesquisa, nunca código), ligadas só com sua aprovação.
- **Prova** de 40 perguntas com nota e histórico, para medir cada melhoria.
- **Cérebro na nuvem** (Supabase) para memória, placar e avaliações, e **IA forte 7B** opcional no PC. Detalhes em docs/JARVIS.md.

## V8 — atualização 13 (2026-11-27) · Jarvis, o assistente de IA dentro do app
- Botão **Jarvis · IA** no topo: abre um painel ao lado (no celular, tela cheia). Pergunte por texto ou pelo microfone; a resposta vem
  em texto e na voz do assistente.
- **IA no próprio aparelho:** Qwen2.5 Instruct (0,5B leve ou 1,5B padrão, GGUF, Apache 2.0) rodando com llama.cpp. Sem conta, sem
  nuvem. O app junta os dados que já mostra (preço, livro, paredes, fluxo/CVD, liquidações, zonas ímã, funding, OI, ETFs, macro,
  agenda, notícias) e a IA só pode usar esses dados ("Dados usados" mostra cada um com a fonte). Sem o modelo, o assistente responde
  direto com os dados do app.
- **Voz própria e microfone locais:** voz neural Kokoro-82M (português, inglês britânico estilo Jarvis, espanhol, francês, italiano,
  japonês, chinês) e transcrição Whisper, via sherpa-onnx. Nenhum serviço pago ou externo.
- **Fluxo de trade do day-trader-skill** (MIT, Jake Schincariol) para **BTC e ações dos EUA**: scanner da lista (rompimento da
  abertura de 15 min + máxima de 20 dias, média de 20, sobrevenda), notícias do ticker, gatilho de entrada (1º fechamento acima da
  máxima da abertura), stop no meio da abertura e alvo 2R, **Time Machine** (10.000 replays do resto do dia com os candles de 5 min do
  próprio ativo + a mesma regra em cada sessão passada, leque 5–95%), tamanho pelas suas regras (perda máx., teto, ordem máx., caixa),
  checagem de risco PASSA/BLOQUEADO e boleta bracket só para leitura.
- **Nenhuma ordem é enviada.** Só é possível registrar um *paper trade* depois de um "Sim, registrar" explícito; isso liga alertas de
  stop, alvo e hora de zerar e conta para os limites diários.
- Modelos baixados uma vez em ⚙ do painel (IA 0,5–1,1 GB, voz 126 MB, microfone 98–152 MB). IA local no Android exige Android 9+ e
  64 bits. Detalhes em docs/JARVIS.md.

## V8 — atualização pelo próprio app (2026-11-27)
- Faixa no topo "Nova versão disponível · Atualizar agora": o app consulta as versões publicadas (a cada 3 h e ao abrir),
  baixa o instalador e instala sem passar pelo GitHub.
- Windows: instala o .msi em modo silencioso (só barra de progresso), fecha e reabre o app sozinho.
- Android: entrega o APK ao instalador do sistema, que pede a confirmação. Na primeira vez o Android pede para liberar
  "Instalar apps desconhecidos" para o Radar BTC.
- Vale a partir desta versão: quem está numa versão anterior instala esta pelo GitHub uma última vez.

## V8 — atualização 12 (2026-11-27) · idiomas e mais dados no Radar macro
- **Idiomas:** português (Brasil), inglês, espanhol, francês, alemão, italiano, russo, chinês, japonês e coreano, no app inteiro
  (abas, menus, gráficos, alertas e notificações). Números e datas no formato do idioma. Em Visualização → "Idioma · Language · 语言".
- **Notícias traduzidas** para o idioma escolhido (inclusive português), com o título original ao abrir a notícia.
- **Radar macro, página nova "Mais dados":** probabilidades da próxima decisão do Fed (Kalshi), taxa implícita nos futuros de Fed funds,
  juro real de 10 anos e inflação implícita, SOFR, reverse repo, balanço semanal do Fed e reservas, liquidez líquida estimada,
  Fear & Greed, valor de mercado cripto e dominância, stablecoins, hashrate e taxas da rede, 23 mercados a mais (bolsas globais, moedas,
  commodities, Treasuries, MOVE, crédito, ETH, IBIT, MSTR, COIN), BCE e dívida pública dos EUA.
- **Mais notícias:** 22 veículos e órgãos oficiais por RSS (SEC, CFTC, BCE, CoinDesk, CNBC, WSJ, NYT, BBC, FT, Bloomberg e outros).
- **Score:** política monetária usa também os futuros de Fed funds; yields usam também o juro real; liquidez usa também o balanço do Fed
  e as stablecoins; volatilidade usa também o MOVE. Correlações com mais ativos (Russell, ETH, HYG, Nikkei).
- **Página "Fontes"** no fim da aba, com todas as fontes, link e situação de cada coleta. Detalhes em docs/MACRO.md e docs/I18N.md.

## V8 — atualização 11 (2026-11-27) · Radar macro-geopolítico do BTC
- Aba nova **Radar macro** (grupo Macro, junto com ETFs): mercado americano (S&P 500, Nasdaq 100, Dow, VIX, DXY, Treasury
  10 anos, ouro, petróleo), juros (meta e taxa efetiva do Fed, Treasuries 2 e 10 anos oficiais), inflação e emprego (CPI, núcleo,
  PCE, payroll, desemprego, salários, com mês de referência), liquidez (TGA) e correlação com o BTC em 24 h, 7 dias e 30 dias.
- **BTC Macro Sentiment** de −100 a +100 com 10 fatores, pesos configuráveis, contribuição de cada um, confiança e dados ausentes
  ou desatualizados. Não é previsão de preço.
- Calendário econômico dos EUA da semana (horário local, impacto, expectativa, anterior) e reuniões do FOMC. Resultado comparado
  com a expectativa só quando a série oficial do BLS/BEA traz o mês certo.
- Notícias geopolíticas, de comércio, energia, Fed, fiscal e regulação cripto, filtradas por ligação econômica, sem repetidas,
  com direção, intensidade, horizonte, cadeia de impacto e link para a matéria.
- Leitura integrada com o order flow do app (cenários A/B/C, confluência alta/média/baixa).
- 6 alertas novos na aba Alertas (evento chegando, dado fora do esperado, DXY/yields/VIX, geopolítica, divergência BTC × EUA,
  mudança do score), cada ocorrência avisada uma vez. Também aparecem no painel de alertas (filtro Macro).
- Cache em disco, intervalo próprio por fonte, espera após falha e situação de cada fonte na aba. Detalhes em docs/MACRO.md.

## V8 — atualização 10 (2026-11-27) · layout auto ajustável, páginas e tamanho da fonte
- Tamanho da fonte separado do zoom (Visualização → Tamanho da fonte: 85% a 150%), no PC e no celular. Só o texto muda; colunas de
  tabela, linhas dos níveis-chave e larguras mínimas dos painéis acompanham a fonte.
- Painéis lado a lado só enquanto cabem com a largura mínima de cada um. Quando não cabem (janela estreita, tablet, fonte grande),
  viram páginas com botões no topo ("Página: …"); cada página leva os painéis que cabem juntos. Nenhum painel é espremido.
- Celular: cada painel com título é uma página (ex.: Mapa | Níveis e visão geral; Top LONG | Top SHORT | Top geral | Alertas).
- Radar: com pouca altura (tablet deitado, fonte grande) ou no celular, "Mapa e níveis" e "Liquidações reais e alertas" viram duas páginas.
- Barra do topo e barra de abas do PC quebram linha em vez de cortar ou esconder abas fora da tela; títulos de painel e pares
  rótulo/valor também quebram linha.

## V8 — atualização 9 (2026-11-27) · gráfico de CVD com preço, horário e histórico
- Long/short: gráfico de CVD com períodos 5 min, 15 min, 1 h e 4 h (histórico desde que o app abriu; antes só 15 min).
- Preço do BTC sobreposto (linha laranja) com escala à direita (máximo, meio, mínimo e etiqueta do último preço); escala do CVD
  à esquerda; rodapé com data e hora.
- Mesmo modelo do mapa de liquidações: roda do mouse = zoom no tempo, arrastar = mover, duplo clique = voltar; passar o mouse
  (ou tocar) mostra pontos em cada linha, etiqueta de data/hora no rodapé e quadro com preço, CVD total e de cada corretora.

## V8 — atualização 8 (2026-11-27) · níveis de liquidação sem zerar e menos texto cortado
- Mapa estimado: a queda de open interest causada pelas próprias liquidações era descontada duas vezes (os níveis atravessados
  saíam do mapa e, de novo, a queda do OI encolhia o que sobrou). Em períodos longos (1–2 anos) com quedas fortes isso zerava
  Níveis-chave e Visão geral. Agora só a parte da queda que não veio de liquidações reduz os níveis restantes (teste novo).
- Tabelas: a última coluna quebra linha em vez de terminar em "…"; tabelas de liquidações reais mais compactas, cabem no painel do PC.
- Status do heatmap (carregando/erro) quebra linha em vez de cortar.

## V8 — atualização 7 (2026-11-26) · todos os níveis em aberto e mais corretoras no mapa
- Mapa de liquidações com 6 corretoras: além de Binance, Bybit e OKX, entram Gate (API guarda ~180 dias), HTX (últimos 200 pontos)
  e Kraken Futures (anos no diário) — as que publicam histórico de open interest. Bitget, Deribit e Hyperliquid só informam o OI atual.
- Radar: "Todos" mostra todos os níveis de liquidação em aberto (antes só os 6 maiores de cada lado e só os com ≥ 5% do maior);
  "Principais" volta ao resumo. As linhas do gráfico seguem a mesma escolha; níveis pequenos aparecem como linha fina, sem rótulo.
- Corrigido: com só "Em aberto" ligado em períodos longos (1 ano, 2 anos) o mapa ficava vazio (escala 0,0) quando o open interest
  de uma corretora caía mais do que o modelo acompanhava.

## V8 — atualização 6 (2026-11-23) · liquidações executadas × em aberto
- Radar: botões "Já executadas" e "Em aberto" para filtrar o mapa (os dois ligados = tudo). Níveis em aberto viram linhas
  do nascimento até a borda direita, nas cores e nos níveis das caixas "Níveis-chave" (short acima = vermelho, long abaixo = verde),
  com o tamanho em BTC; quando duas linhas ficam coladas, só o rótulo da maior aparece.
- Radar no PC com gráfico mais alto: "Mostrar" na mesma linha do período, legenda de cores numa linha só, mais espaço para o mapa
  que para as tabelas e botão "Ampliar gráfico", que esconde as tabelas de liquidações reais para o mapa ocupar a aba inteira.

## V8 — atualização 5 (2026-11-22) · redesenho visual
- Celular: filtros secundários (níveis, mín., intensidade, executado, centro; mapa e corretoras do heatmap; faixa e velas do footprint)
  ficam atrás de "Mais filtros ▾", com resumo do que está escolhido; os dados aparecem já na primeira tela.
- Texto mais legível: rótulos com no mínimo 12 sp, números e texto corrido com 13 sp; preço do topo maior (24 sp no PC, 20 sp no celular).
- Barra do topo do PC sem texto cortado: contadores de trades/liquidações saem (continuam na aba Status); aviso de livros cruzados quebra linha.
- Hierarquia: só o título de cada painel fica em caixa alta; abas, botões e cabeçalhos de tabela em caixa normal; sinal de fluxo em destaque (28 sp).
- Tudo em português: abas (Livro de ofertas, Paredes, Long/short, Radar, Zonas ímã…) e sinais (Pressão vendedora,
  Recompra de shorts…). Mantidos termos técnicos: Footprint, CVD, POC, OI, ETFs.
- Abas agrupadas por assunto: Livro, Fluxo, Liquidações e Mais (barra do PC com separadores; lista do celular com títulos de grupo).
- Livro de ofertas: célula vazia no lugar de "·"; valores abaixo de 0,001 BTC em cinza para os níveis relevantes se destacarem.
- Cores das corretoras nos gráficos (CVD) em tons frios; amarelo/laranja ficam só para aviso e acento.
- Heatmap de liquidações na escala de laranja do app (antes roxo/verde).
- Estados vazios mais baixos; a dica "deslize para o lado" aparece só no celular.
- Notas de rodapé escondidas por padrão; botão "Notas" na barra do topo do PC (e Visualização no celular) mostra/esconde.
- Heatmap navegável como gráfico de preço: roda do mouse = zoom no tempo (na escala de preço = zoom no preço), arrastar = mover,
  arrastar a escala = esticar o preço, duplo clique/toque duplo = período inteiro, pinça no celular; botões −, + e Ajustar.
- Marcações no heatmap: linha de preço, tendência, zona e texto; clicar numa marcação seleciona para apagar; ficam salvas entre aberturas.
- Painel de alertas (Radar): cada alerta em duas linhas — hora, tipo e lado (faixa na cor de compra/venda) e depois preço · corretora · números,
  sem cortar o texto; filtro Todos/Paredes/Liquidações/Execuções/Divergências; eventos repetidos no mesmo nível viram uma linha com "×N".

## V8 — atualização 4 (2026-11-22) · ajustes de celular
- Celular: a aba atual vira um botão "Abas ▾" que abre a lista das 12 abas, cada uma com uma linha explicando o que mostra.
- Celular: filtros, caixas de marcar e botões com área de toque de 48 dp (padrão do Android); campos de texto mais altos.
- LONG e SHORT usam as cores de compra e venda em todo o app (inclusive no modo daltonismo); pontos e escala do heatmap também.
- CVD com o zero e os extremos marcados em BTC; heatmap com legenda de cores (BTC por faixa) e dos pontos de liquidação.
- Footprint: preços do eixo inteiros, alinhados e sem sobrepor o preço atual.
- Tabelas largas avisam "deslize para o lado"; mensagens de tabela vazia ficam na área visível; textos que cortavam agora quebram linha.
- Status em português (Saiu, Executada (confirmada), Ao vivo…); números do motor sempre com vírgula decimal.
- Barra do topo do celular: "Livros 2/3" e corretoras em duas linhas; em telas estreitas o nome do app some para caber tudo.
- Corrige travamento do heatmap no celular com zoom de 125%.

## V8 — atualização 3 (2026-11-21) · terminal completo no Android
- O Android passa a rodar o mesmo terminal do Windows: todas as 12 abas (ORDERFLOW, FOOTPRINT, LIQUIDITY WALLS, LIQUIDITY HISTORY,
  MAGNET ZONES, LONG & SHORT FLOW, MARKET FLOW CORRELATION, LARGE TRADES, LIQUIDATION RADAR, ETFs, ALERTAS, STATUS),
  menu de visualização, tema claro/escuro e zoom. Código de tela único em `terminal/`, usado pelos dois apps.
- Layout de celular: painéis empilhados com rolagem, barra superior compacta, filtros que quebram linha, tabelas largas com rolagem lateral,
  medidas dos gráficos em dp; heatmap com toque (mesma leitura do mouse no PC).
- Aba ETFs (fluxo diário Farside, 5/20/60 pregões, por fundo) também no Windows.
- Android: histórico de paredes em SQLite, configurações salvas, notificações dos alertas no celular e opção
  "Continuar monitorando com o app fechado" (serviço em primeiro plano com notificação fixa; usa mais bateria).
- Telegram e e-mail funcionam também no celular.

## V8 — atualização 2 (2026-11-21)
- Liquidações reais de 6 corretoras: Binance, Bybit, OKX + Gate (`futures.public_liquidates`, size<0 = LONG, 1 contrato = 0,0001 BTC),
  Bitget (UTA v3 `liquidation`, valor em USDT, side = lado da posição) e Deribit (trades com campo `liquidation`, valor em USD).
  Formatos capturados ao vivo e conferidos contra o REST/movimento de preço.
- Nova aba FOOTPRINT: venda × compra agressora por faixa, desequilíbrio diagonal 3×, POC por vela, perfil de volume (POC/VAH/VAL), 24 h em memória.
- Paredes: ABSORÇÃO (execução ≥ 50% e tamanho mantido) e ICEBERG (execução reposta 2+ vezes), com painel e alerta.
- Heatmap: modos OI por preço de entrada e longs × shorts, faixa de delta dos níveis, filtro por alavancagem (10x/25x/50x/100x).
- CVD normalizado pelo OI somado; detecção de divergência preço × CVD em 5 min, 15 min e 1 h.
- Alertas externos por Telegram e e-mail (SMTP) com filtros, intervalo mínimo e limite de 20/min; nova aba ALERTAS.
- Novas abas MARKET FLOW CORRELATION (Pearson preço/CVD/OI/liquidações por minuto) e LIQUIDITY HISTORY (paredes encerradas do SQLite).
- Visual: tema claro/escuro, cores para daltonismo, densidade compacta, frequência de redesenho, abas visíveis, menu de visualização,
  zoom por botões/menu/atalhos; controles quebram linha em zoom alto.

## V8 — checkpoint 1 (2026-11-20)
- Novo motor compartilhado (Android + Windows): livros locais incrementais com sequência para Binance, Bybit e OKX; Bybit RPI separado.
- Livro consolidado com participação por corretora, agrupamento opcional e filtros.
- Liquidity Walls com estados NEW/INCREASED/REDUCED/DISAPPEARED/POSSIBLY_EXECUTED/EXECUTION_CORROBORATED.
- Fluxo agressor, delta, CVD, sinais LONG/SHORT inferenciais, grandes execuções.
- Liquidation Radar em BTC com rankings, classificação e heatmap.
- Windows: terminal Quant Orderflow com 7 abas, SQLite, logs com rotação, configurações salvas, instância única.
- Correções: rotas Binance `/public` e `/market`; OKX porta 443.

## 0.1 (2026-11-20)
- Primeira versão: mapa estimado, liquidações, ETFs.
- Briefing completo: solicitações de análise consolidada recebem headings LEITURA ATUAL, EVIDÊNCIAS, CENÁRIOS e INVALIDAÇÃO/LACUNAS, com orçamento de geração maior.
- Viés conservador: exige sinais em pelo menos dois domínios distintos; fluxo 5m e CVD 1m contam como uma mesma família. Limiares de 10% e 0,05% seguem explicitamente heurísticos, sem backtest.
