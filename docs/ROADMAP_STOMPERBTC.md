# Plano Mestre de Evolução — StomperBTC

**Documento vivo de planejamento e execução**  
Última atualização: 23/12/2026  
Base de referência inicial: main — e8f7fe03811dd55a1f72afbf77e0b83114834c1b

> Este documento é a fonte de verdade da sequência de trabalho. Toda mudança relevante deve atualizar status, critérios de aceite, testes e links de PR/Release. Nada será marcado como concluído apenas porque compila.

## 1. Objetivo

Evoluir o StomperBTC para um terminal independente de inteligência de mercado do Bitcoin, com feeds diretos de corretoras, evidências sincronizadas, histórico reproduzível, alertas explicáveis, gestão de risco informativa e interface que ajude a interpretar o mercado sem esconder limitações.

O app deve responder:
1. O que está acontecendo? Dados observados, atualizados e com fonte/qualidade visíveis.
2. Por que isso pode estar acontecendo? Relações entre fluxo, liquidez, derivativos, liquidações e macro, identificando inferências.
3. O que confirmaria ou invalidaria a hipótese? Condições observáveis, evidências contrárias e dados ausentes.

Manter independência de agregadores como CoinGlass, priorizando feeds diretos e documentados.

## 2. Princípios inegociáveis

- Não inventar nem preencher dados ausentes, atrasados, estimados ou inferidos.
- Mostrar fonte/corretora, horário do evento e recebimento, idade do dado e estado da conexão quando aplicável.
- Separar fato observado de interpretação. Agressão, absorção, intenção, zonas estimadas, sentimento e confluência não identificam posições ou participantes.
- Scores não são probabilidades de alta/queda nem recomendações.
- Alertas e simuladores são informativos; não enviar ordens nesta linha de trabalho.
- Simplificar sem remover funcionalidades.
- Uma corretora indisponível não pode contaminar silenciosamente as demais.
- Segredos fora do código; entradas externas tratadas como dados não confiáveis.
- Preservar identidade de pacote Android e identidade de atualização Windows.
- Registrar decisões, limitações, testes e evidências de cada entrega.

## 3. Estado inicial verificado

### Já entregue na base
- Radar Macro com score heurístico explicável, timestamp RSS distinto de detecção GDELT e resumo somente quando a fonte fornece.
- Interface mais limpa, filtros secundários recolhidos sem remover funções.
- Guias contextuais de sete capítulos para 13 módulos.
- Android build 85 publicado.
- Windows build 86 publicado (MSI e ZIP portátil).
- PR #144 integrado na main no commit 6f411418a4becf98a695d69e0a42f86a046a1425.

### Limitações documentadas
- Binance REST snapshot, OI atual/histórico e WebSockets de depth, aggTrade e markPrice foram validados no PC Windows no Brasil em 23/12/2026; runner dos EUA segue bloqueado por geografia. ForceOrder teve handshake, sem evento natural observado; reconexão longa e sincronização após gap ainda pendentes.
- Coinbase Advanced Trade: market_trades.side é lado do maker; o parser agora inverte para recuperar o agressor. Correção integrada em #147; validação local prolongada ainda pendente.
- Feeds públicos de liquidação têm cobertura parcial.
- Livro é agregado por preço; parede que desaparece não significa que executou e não revela autoria.
- Sinais Long/Short são inferências.
- Automação de interação/clique ainda está pendente; o novo resumo de saúde terá testes unitários.
- Hyperliquid e Bitget têm profundidade limitada para alguns módulos.

### PRs e integrações em andamento
- PR #142 — consultas SQLite fora da thread da interface: MERGED, commit 554338fb0751305069d7bdcf41c35f48235f7b08.
- PR #145 — este plano mestre: MERGED, commit e8f7fe03811dd55a1f72afbf77e0b83114834c1b.
- PR #147 — correção do lado agressor Coinbase: MERGED, commit 1439db1f3369a3bdb36ded7eef22458892e32270.
- PR #141/#146 — branches antigas fechadas após rebase; faixa personalizada e simulador reaplicados e integrados pelo PR #151, commit `5ef068fbfa3f8ecb13baf578773fd1486daa82b1`.
- PR #147 — correção maker/taker integrada na main (commit 1439db1).
- PR #148/#152 — resumo de saúde consolidado neste PR #156: resumo de saúde, documentação de feeds e validação feita no PC brasileiro.
- PR #153 — testes reais de clique no tutorial integrados na main (merge commit `81e5831`); desktop/Android, Windows, V8 e emulador aprovados.

## 4. Roadmap por fases

### Fase 0 — Linha de base
**Status: CONCLUÍDA**
- Fixar commit de referência, confirmar builds/releases e registrar módulos e limitações.
- Aceite: commit e artefatos identificáveis; nenhuma alteração pendente confundida com a versão lançada.

### Fase 1 — Confiabilidade, estabilidade e testes
**Status: EM ANDAMENTO — prioridade imediata**

1. PR #151 integrado: faixa de ±2% a ±30% e simulador Android; commits e testes registrados no log abaixo.
2. PR #142 está concluído: consultas SQLite em segundo plano nas telas de histórico, Status e heatmap.
3. Coinbase maker/taker foi corrigido e integrado na main no commit 1439db1; validar o fluxo em amostra prolongada no app continua pendente.
4. Resumo de saúde dos feeds e testes do tutorial reunidos no PR #156; detalhamento adicional (idade, profundidade e proveniência por cálculo) continua no escopo da Fase 1.
5. Binance snapshot/REST, OI, WebSockets e sincronização snapshot+deltas foram validados no PC brasileiro em 23/12/2026 (4 ciclos: 2 × 30 e 2 × 200 deltas sequenciais, incluindo reconexões; 45,1 s adicionais sem gap); concluir teste de estabilidade prolongada, aplicação dos níveis no app e comparação com tela Status.
6. Criar testes automatizados de interface: inicialização, navegação, guias, filtros, seletores e layouts, desktop e Android em diferentes dimensões; foco, teclado e ausência de congelamento.

**Aceite da Fase 1**
- PRs existentes revisados e integrados somente com CI verde.
- Dados incompletos/degradados claramente identificados.
- Testes cobrindo parser, sequência, agregação, fonte degradada e interação.
- Testes desktop, build Android e pacote Windows aprovados no CI.
- Testes que dependam do PC/localização do usuário permanecem explicitamente pendentes até serem executados lá.

### Fase 2 — Painel de Confluência explicável
**Status: PLANEJADA — depende da Fase 1**

Cruzar preço/volatilidade, Order Flow/delta/CVD, book/spread/paredes, OI/Funding, liquidações observadas, zonas estimadas e contexto macro/calendário.

Para cada leitura mostrar:
- evidências favoráveis e evidências contrárias;
- dados ausentes, atrasados ou com cobertura baixa;
- janela temporal e fontes;
- hipótese de transmissão, sem declarar causalidade automaticamente;
- o que confirmaria e invalidaria a hipótese.

Primeira versão descritiva, sem probabilidade de sucesso nem recomendação automática Long/Short.

**Aceite:** métricas no mesmo intervalo, fonte e timestamp visíveis, testes de concordância/divergência/fonte ausente/atraso, linguagem que não transforme inferência em fato.

### Fase 3 — Replay de mercado
**Status: PLANEJADA — depende de persistência confiável**

- Definir esquema versionado de eventos: trades, snapshots/deltas do book, liquidações, OI/Funding e eventos derivados.
- Gravar fonte, horário do evento e recebimento, sequência, unidade e validade.
- Persistir em segundo plano, em lotes, com índices, retenção configurável e limite de disco.
- Selecionar período; pausar, avançar, retroceder, mudar velocidade e sincronizar Book, Footprint, fluxo, paredes, liquidações e preço.
- Sinalizar lacunas de gravação e feeds desconectados; nunca reconstruir como conhecido o que não foi gravado.

**Aceite:** replay determinístico de amostra gravada, sem I/O pesado na UI, migrações testadas, consumo de CPU/memória/disco medido, lacunas visíveis.

### Fase 4 — Alertas compostos
**Status: PLANEJADA — depende da Fase 1; replay ajuda na validação**

- Construtor AND/OR com limites, persistência e janelas temporais.
- Exemplos: parede persistente + agressão contrária + preço sem avanço; divergência delta/OI; liquidação + mudança de fluxo.
- Validar atualidade e saúde dos feeds antes do disparo.
- Debounce, cooldown, deduplicação, pausa e histórico de alertas disparados/suprimidos/expirados.
- Mensagem explica condições, fontes, horários e dados ausentes.

**Aceite:** regras determinísticas, testes de borda, stale/inválido não dispara sem regra explícita; nenhuma ordem é enviada.

### Fase 5 — Gerenciador profissional de risco
**Status: PARCIAL — simulador Android e faixa personalizada integrados pelo PR #151; gestão avançada por exchange ainda planejada**

- Dimensionamento pelo risco monetário ou percentual do capital.
- Long/Short, entrada, stop e múltiplos alvos.
- Quantidade BTC, notional, margem, perda bruta, taxas, funding e slippage configuráveis.
- Parâmetros específicos por exchange/contrato, com fonte e data.
- Relação risco/retorno, cenários e sensibilidade.
- Preço de liquidação só quando regras de margem, tier, manutenção e carteira forem conhecidas; caso contrário, omitir ou rotular como estimativa.
- Histórico local de simulações; sem credenciais de execução.

**Aceite:** fórmulas testadas, unidades e premissas visíveis, nenhuma ordem/posição real modificada.

### Fase 6 — Dashboard personalizável
**Status: PLANEJADA**
- Layouts salvos por usuário/dispositivo.
- Presets Scalping, Day Trade e Macro como organização visual, não como recomendação.
- Mover, redimensionar, ocultar e restaurar painéis.
- Responsividade Android/Windows, atalhos, foco, acessibilidade e movimento reduzido.
- Exportar/importar preferências com versão e validação.

**Aceite:** nenhum módulo inacessível, restauração segura de layout inválido, preferências persistem, testes em telas pequenas e grandes.

### Fase 7 — Tutoriais interativos e onboarding
**Status: PARCIAL — guias contextuais já existem**
- Onboarding na primeira execução.
- Exemplos visuais ancorados em elementos reais da tela.
- Alternar entre exemplo didático e dados ao vivo.
- Glossário de unidades/siglas, limites e erros comuns.
- Progresso e reinício preservados.

**Aceite:** guia acompanha o módulo correto, não altera filtros/dados sem ação explícita, screenshots desktop/mobile aprovados.

### Fase 8 — QA, segurança e lançamento
**Status: CONTÍNUA em cada fase**
- Revisar arquitetura, concorrência, memória, banco, segredos, permissões, transporte e dependências.
- Testes prolongados com dados reais, reconexão e degradação.
- Build Android assinado e Windows MSI/portátil.
- Changelog, limitações e relatório de testes atualizados.
- Verificar integridade e links dos artefatos publicados.

**Aceite:** CI verde no commit lançado, artefatos publicados verificáveis, relatório e limitações anexados, nenhuma falha crítica escondida.

## 5. Dependências e ordem obrigatória

1. Qualidade dos feeds e persistência vêm antes de Confluência, Replay e Alertas.
2. Replay depende de eventos gravados com timestamps, unidades e lacunas explícitas.
3. Alertas compostos devem ser testados com replay/histórico e feeds stale.
4. Risco pode evoluir em paralelo após revisão do simulador, com premissas explícitas.
5. Layout e tutoriais interativos avançam quando as estruturas da UI estiverem estáveis.
6. Cada fase termina com PR, CI, revisão, atualização deste documento e Release quando os critérios forem atendidos.

## 6. Protocolo obrigatório de execução

1. Inspecionar código e limitações atuais.
2. Identificar causa raiz e dependências; não duplicar recursos.
3. Criar branch pequena por entrega.
4. Implementar sem remover funcionalidades.
5. Adicionar testes unitários, integração e UI aplicáveis.
6. Executar diff check, Gradle, Android e Windows conforme escopo.
7. Revisar logs/artefatos e corrigir falhas.
8. Abrir/atualizar PR e registrar SHA, testes, riscos e links.
9. Integrar somente após critérios de aceite.
10. Publicar artefatos e verificar a Release, não apenas o build.

Se uma validação depender do computador/localização do usuário e não puder ser executada aqui, deixar PENDENTE e registrar procedimento exato. Não declarar concluído por inferência.

## 7. Quadro de acompanhamento

| Fase | Status | Evidência para conclusão |
|---|---|---|
| 0. Linha de base | CONCLUÍDA | main e Releases Android/Windows |
| 1. Confiabilidade e testes | EM ANDAMENTO | PR #142/#147/#151/#153 merged; PR #156 (resumo de saúde + teste de navegação) em CI; validação longa e cobertura UI geral ainda pendentes |
| 2. Confluência explicável | PLANEJADA | painel com fontes, divergências e testes |
| 3. Replay de mercado | PLANEJADA | gravação/reprodução determinística |
| 4. Alertas compostos | PLANEJADA | regras verificáveis e testes com replay |
| 5. Gerenciador de risco | PARCIAL | simulador validado com premissas por exchange |
| 6. Dashboard personalizável | PLANEJADA | layouts persistentes e responsivos |
| 7. Tutoriais interativos | PARCIAL | guias existentes + onboarding e exemplos |
| 8. QA e lançamento | CONTÍNUA | releases validadas por fase |

## 8. Registro de execução

| Data | Fase/item | Alteração | Commit/PR | Testes | Estado |
|---|---|---|---|---|---|
| 23/12/2026 | Fase 0 | Macro, interface limpa e guias contextuais publicados | 6f411418a4becf98a695d69e0a42f86a046a1425, PR #144 | Workflows Android/Windows e Releases publicados | CONCLUÍDO |
| 23/12/2026 | Fase 1 | PR #142 integrado: consultas SQLite no histórico, Status e heatmap executadas fora da UI | PR #142, commit 554338f | CI Android/Windows/V8 aprovado antes do merge | CONCLUÍDO |
| 23/12/2026 | Fase 1 | PR #151: faixa personalizada e simulador Android integrados | PR #151, commit 5ef068f | Desktop/Android, Windows e V8 (incl. emulador, teste ao vivo, capturas) aprovados | CONCLUÍDO |
| 23/12/2026 | Fase 1 | PR #147: Coinbase maker side invertido para agressor e eventos sem lado/timestamp válidos descartados | PR #147, commit 1439db1 | Desktop/Android/Windows/V8 aprovados e merge concluído | CONCLUÍDO |
| 23/12/2026 | Fase 1 | PR #153: cliques reais no tutorial avançam capítulo persistido e fecham overlay; ambos os testes passaram | PR #153, merge commit 81e5831 | Desktop/Android, Windows e V8 aprovados | CONCLUÍDO |
| 23/12/2026 | Fase 1 | PR #148/#152/#156: resumo de saúde separa estado dos canais da validade dos livros; testes cobrem live/down/resync/pending e livros inválidos; teste de clique da navegação desktop adicionado | PR #156 | CI do HEAD atual em execução; aguarda desktop/Android, Windows e V8 | EM ANDAMENTO |
| 23/12/2026 | Fase 1 | Binance validada no PC Windows no Brasil: snapshot 1000/1000 bids/asks, OI atual/histórico REST HTTP 200, WebSockets depth/aggTrade/markPrice com eventos; 4 ciclos snapshot+deltas (2 × 30 e 2 × 200 sequências `pu` contínuas, incluindo reconexões) | docs/API_CONNECTION_STATUS.md | 460 deltas sequenciais aprovados; 45,1 s adicionais sem gap; teste prolongado, aplicação do livro e evento natural forceOrder pendentes | PARCIAL |

## 9. Manutenção do plano

- Mudar status somente com evidência verificável.
- Acrescentar PR, commit, testes e release no registro.
- Registrar por que itens foram adiados ou redesenhados.
- Atualizar limitações quando o comportamento mudar.
- Não apagar histórico de decisões; adicionar nova entrada.
