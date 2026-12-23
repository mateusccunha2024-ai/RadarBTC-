# J.A.R.V.I.S. â€” Plano de Desenvolvimento de InteligÃªncia AutÃ´noma

> Documento mestre do projeto. Atualizar este arquivo ao concluir cada etapa, registrar decisÃµes, testes, evidÃªncias e pendÃªncias. NÃ£o avanÃ§ar ignorando bloqueios.

## Objetivo

Evoluir o J.A.R.V.I.S. do RadarBTC para um analista de mercado capaz de consolidar dados reais de todos os mÃ³dulos disponÃ­veis, calcular sinais de forma determinÃ­stica, cruzar evidÃªncias, formular hipÃ³teses explicÃ¡veis, acompanhar cenÃ¡rios e comunicar incertezas. A IA nÃ£o executa ordens nem substitui controles de risco.

## Regras inviolÃ¡veis

1. Trabalhar em branch de feature; nunca alterar `main` diretamente.
2. Preservar o app existente, package ID, assinatura, arquitetura Kotlin/Compose e compatibilidade Android/Windows.
3. NÃ£o criar conexÃµes duplicadas: consumir snapshots/eventos jÃ¡ publicados pelo motor compartilhado (Hub e contratos existentes).
4. NÃ£o inventar fontes, mÃ©tricas, dados, timestamps, correlaÃ§Ãµes ou probabilidades.
5. Separar cÃ¡lculo quantitativo determinÃ­stico da interpretaÃ§Ã£o em linguagem natural pelo LLM.
6. Toda evidÃªncia deve carregar origem, timestamp, unidade, validade/freshness e estado de disponibilidade quando possÃ­vel.
7. AusÃªncia de dado nÃ£o equivale a zero; dado obsoleto nÃ£o pode ser apresentado como atual.
8. Nenhuma recomendaÃ§Ã£o deve ser apresentada como certeza ou promessa de resultado. J.A.R.V.I.S. Ã© somente leitura.
9. MudanÃ§as pequenas, revisÃ¡veis e cobertas por testes. NÃ£o reescrever mÃ³dulos inteiros sem necessidade.
10. Atualizar este documento e o changelog do projeto a cada marco relevante.

## Escopo funcional

- VisÃ£o consolidada de mercado a partir dos mÃ³dulos realmente existentes.
- Order flow, book, CVD/delta, agressÃ£o, liquidez, liquidaÃ§Ãµes, OI/funding/long-short se existirem.
- PreÃ§o, volume, volatilidade e estrutura tÃ©cnica disponÃ­veis.
- ETF/on-chain apenas quando houver integraÃ§Ã£o real e dado vÃ¡lido.
- NotÃ­cias e macro apenas quando as fontes e timestamps estiverem disponÃ­veis.
- DetecÃ§Ã£o de divergÃªncias, absorÃ§Ã£o/anomalias e confluÃªncias com regras explicÃ¡veis.
- CenÃ¡rios altista, baixista e neutro, com condiÃ§Ãµes de confirmaÃ§Ã£o e invalidaÃ§Ã£o.
- Briefing autÃ´nomo, histÃ³rico de hipÃ³teses e alertas com deduplicaÃ§Ã£o.
- UI com evidÃªncias, fontes, atualizaÃ§Ã£o, lacunas e limitaÃ§Ãµes explÃ­citas.

## Arquitetura-alvo (adaptar ao que jÃ¡ existe; nÃ£o duplicar)

1. **Market Data Snapshot / Adapter:** adaptadores finos para snapshots existentes.
2. **Data Quality & Freshness:** validaÃ§Ã£o, timestamps, unidades, disponibilidade e cobertura.
3. **Feature/Signal Engine:** mÃ©tricas determinÃ­sticas e regras testÃ¡veis.
4. **Cross-Market Reasoning:** relaÃ§Ãµes e divergÃªncias entre sinais, sem inferir causalidade.
5. **Scenario Engine:** cenÃ¡rios condicionais; percentuais somente apÃ³s validaÃ§Ã£o estatÃ­stica.
6. **LLM Narrator:** explica somente o contexto estruturado fornecido; nÃ£o inventa nem recalcula fatos.
7. **Analysis History:** registra snapshot resumido, hipÃ³tese, evidÃªncias, invalidaÃ§Ã£o e resultado posterior.
8. **Alert Coordinator:** monitoramento com limites, cooldown e deduplicaÃ§Ã£o.
9. **Presentation:** briefing e insights integrados Ã  interface atual.

## Plano passo a passo

### Fase 0 â€” SeguranÃ§a do trabalho e baseline
- [x] Identificar repositÃ³rio oficial e branch base.
- [x] Criar branch isolada para esta iniciativa.
- [x] Confirmar estado do checkout local e ausÃªncia de alteraÃ§Ãµes nÃ£o relacionadas.
- [x] Registrar commit-base e workflows de validaÃ§Ã£o.

**SaÃ­da:** branch isolada, baseline registrado e plano versionado.

### Fase 1 â€” Auditoria tÃ©cnica e inventÃ¡rio de dados
- [x] Ler docs curtos: arquitetura, status, fontes e limitações.
- [x] Mapear fluxo do Hub/snapshots e contratos compartilhados.
- [x] Mapear J.A.R.V.I.S.: Brain, Core, Actions, Models, Safety, LocalTeacher e UI.
- [x] Inventariar cada mÃ³dulo/fonte: campo, unidade, origem, timestamp, frequÃªncia, disponibilidade e consumidor.
- [x] Distinguir dados realmente disponÃ­veis de ideias/integraÃ§Ãµes ausentes.
- [x] Identificar duplicaÃ§Ãµes, chamadas bloqueantes e limites de contexto/tokens.
- [x] Criar matriz de cobertura e riscos.

**CritÃ©rio de aceite:** inventÃ¡rio baseado no cÃ³digo, com referÃªncias a arquivos e sem presumir dados inexistentes.

### Fase 2 â€” Contrato unificado de contexto de mercado
- [x] Definir modelo imutÃ¡vel de snapshot agregado.
- [ ] Incluir metadados de origem, timestamp, freshness e disponibilidade.
- [x] Adaptar fontes existentes sem abrir conexÃµes paralelas.
- [x] Definir limites de tamanho e seleÃ§Ã£o por relevÃ¢ncia/recÃªncia.
- [ ] Garantir compatibilidade Android/Windows.
- [ ] Testar campos ausentes, obsoletos, invÃ¡lidos e feeds parciais.

**CritÃ©rio de aceite:** snapshot consistente e testado, sem alterar os produtores atuais de dados.

**Progresso de implementação:** snapshot somente leitura integrado aos módulos existentes; preço BTCUSDT usa mid Binance e histórico local desde AppContext; OI agregado exige OI_VENUES recentes; CVD 1m, fluxo agressor, preço/OI, divergências, macro, ETF, liquidações, funding, profundidade e mapa entram na leitura. A ação "Gerar análise BTC" foi adicionada ao painel do J.A.R.V.I.S.; briefings completos usam seções estruturadas e orçamento de tokens maior. O viés agregado exige pelo menos dois domínios distintos; heurísticas de 10%/0,05% ainda precisam de backtest. O commit 6df8124 passou em testes desktop + APK debug e build Windows; o commit 647d722 (histórico) e a camada atual de CVD/UI aguardam validação CI.
### Fase 3 â€” Motor quantitativo determinÃ­stico
- [ ] Implementar/organizar features calculadas a partir de dados disponÃ­veis.
- [ ] Detectar divergÃªncias preÃ§o-volume/CVD quando houver sÃ©ries suficientes.
- [ ] Avaliar book imbalance, liquidez e liquidaÃ§Ãµes quando disponÃ­veis.
- [ ] Definir janelas temporais e normalizaÃ§Ã£o por volatilidade/volume quando aplicÃ¡vel.
- [ ] Cada sinal deve retornar valor, regra, evidÃªncias, severidade e limitaÃ§Ãµes.
- [ ] Testes unitÃ¡rios com fixtures histÃ³ricas e casos-limite.

**CritÃ©rio de aceite:** resultados reproduzÃ­veis; nenhum sinal depende de texto livre do LLM.

### Fase 4 â€” RaciocÃ­nio multidimensional
- [ ] Cruzar sinais independentes e detectar confluÃªncias/conflitos.
- [ ] Distinguir observaÃ§Ã£o, inferÃªncia e hipÃ³tese.
- [ ] Evitar dupla contagem de indicadores correlacionados.
- [ ] Explicar quais evidÃªncias sustentam e contradizem cada leitura.
- [ ] Medir cobertura/qualidade dos dados antes de concluir.
- [ ] Testar combinaÃ§Ãµes e cenÃ¡rios contraditÃ³rios.

**CritÃ©rio de aceite:** toda conclusÃ£o rastreÃ¡vel a evidÃªncias e regras identificÃ¡veis.

### Fase 5 â€” CenÃ¡rios condicionais
- [ ] Construir cenÃ¡rios bullish, bearish e neutral.
- [ ] Para cada cenÃ¡rio: evidÃªncias, gatilhos, confirmaÃ§Ã£o, invalidaÃ§Ã£o e horizonte.
- [ ] NÃ£o gerar percentuais sem backtest e calibraÃ§Ã£o fora da amostra.
- [ ] Exibir â€œdados insuficientesâ€ quando cobertura for baixa.
- [ ] Validar contra perÃ­odos histÃ³ricos sem look-ahead bias.

**CritÃ©rio de aceite:** cenÃ¡rios condicionais, transparentes e sem falsa precisÃ£o.

### Fase 6 â€” IntegraÃ§Ã£o do LLM/J.A.R.V.I.S.
- [ ] Fornecer snapshot compacto e estruturado ao modelo jÃ¡ suportado pelo app.
- [ ] Atualizar instruÃ§Ãµes para proibir nÃºmeros/fatos nÃ£o presentes no contexto.
- [ ] Exigir citaÃ§Ãµes internas de evidÃªncia (mÃ³dulo, campo e horÃ¡rio).
- [ ] Preservar provedores, configuraÃ§Ãµes e fallback atuais.
- [ ] Controlar timeout, cancelamento, tamanho de contexto e custo.
- [ ] Testar alucinaÃ§Ã£o induzida por dados ausentes e prompts adversariais.

**CritÃ©rio de aceite:** o LLM interpreta evidÃªncias calculadas; nÃ£o fabrica nem substitui o motor quantitativo.

### Fase 7 â€” MemÃ³ria analÃ­tica e avaliaÃ§Ã£o
- [ ] Persistir hipÃ³teses com timestamp, snapshot, evidÃªncias, horizonte e invalidaÃ§Ã£o.
- [ ] Definir resultados observÃ¡veis para avaliar cada hipÃ³tese.
- [ ] Evitar que o modelo reescreva o histÃ³rico.
- [ ] Medir taxa de confirmaÃ§Ã£o/invalidaÃ§Ã£o e falsos positivos por tipo de sinal.
- [ ] Garantir retenÃ§Ã£o e volume de armazenamento controlados.

**CritÃ©rio de aceite:** histÃ³rico auditÃ¡vel e avaliaÃ§Ã£o sem vazamento de dados futuros.

### Fase 8 â€” Monitoramento e alertas
- [ ] Agendar anÃ¡lises sem bloquear UI ou feeds.
- [ ] Reagir a mudanÃ§as relevantes e nÃ£o a cada atualizaÃ§Ã£o de tela.
- [ ] Implementar cooldown, deduplicaÃ§Ã£o, severidade e preferÃªncias.
- [ ] Recuperar de falhas e evitar loops de notificaÃ§Ãµes.
- [ ] Testar lifecycle Android e execuÃ§Ã£o Windows.

**CritÃ©rio de aceite:** alertas Ãºteis, limitados e resilientes.

### Fase 9 â€” Interface
- [ ] Intelligence Briefing.
- [ ] Autonomous Market Insights.
- [ ] CenÃ¡rios e fatores de invalidaÃ§Ã£o.
- [ ] EvidÃªncias, fontes, horÃ¡rios, freshness e cobertura.
- [ ] Estados loading, vazio, parcial, erro e dados obsoletos.
- [ ] Layout consistente Android e Windows, respeitando design atual.

**CritÃ©rio de aceite:** nenhuma informaÃ§Ã£o visual contradiz a qualidade real dos dados.

### Fase 10 â€” ValidaÃ§Ã£o, release e documentaÃ§Ã£o
- [ ] Rodar testes unitÃ¡rios e integraÃ§Ã£o.
- [ ] Executar build Android e Windows via GitHub Actions.
- [ ] Revisar seguranÃ§a, privacidade, consumo, logs e permissÃµes.
- [ ] Revisar diff completo e changelog.
- [ ] Abrir PR com resumo, riscos e evidÃªncias.
- [ ] SÃ³ fazer merge/publicaÃ§Ã£o apÃ³s validaÃ§Ã£o e autorizaÃ§Ã£o/fluxo definido.

**CritÃ©rio de aceite:** CI verde, testes documentados, regressÃµes verificadas e PR revisÃ¡vel.

## Matriz de dados (preencher na Fase 1)

| DomÃ­nio | Fonte/arquivo real | Campos | Timestamp/freshness | Plataforma | Status |
|---|---|---|---|---|---|
| Hub / snapshot | engine/Hub.kt; terminal/JarvisMarketIntelligence.kt; JarvisMarketHistory.kt | TerminalState, preço BTCUSDT, OI, timestamps e freshness | Hub 1,5 s; livro 15 s; OI 30 s | Android + Windows | Parcial |
| Order flow / CVD | engine/Flow.kt; engine/Analytics.kt; Hub.kt | buy/sell, delta, volume, imbalance, divergências | janelas 5m/15m/1h; sinais até 15 min | Android + Windows | Parcial |
| Order book / liquidez | engine/LocalBook.kt; Walls.kt; terminal/Models.kt | bids/asks, paredes, magnets, stop zones | livros 15 s; Stop Loss com updatedAt | Android + Windows | Parcial |
| LiquidaÃ§Ãµes | A mapear | A mapear | A mapear | Android + Windows | Pendente |
| Macro / notÃ­cias | A mapear | A mapear | A mapear | Android + Windows | Pendente |
| ETF / on-chain | terminal/Models.kt (EtfModel/Farside); on-chain específico não confirmado | dias, último fluxo, soma 5 sessões; on-chain: sem fonte validada | data diária do ETF; on-chain não disponível | Android + Windows | Parcial / lacuna |
| HistÃ³rico | A mapear | A mapear | A mapear | Android + Windows | Pendente |

## Registro de execuÃ§Ã£o

| Data | Etapa | AlteraÃ§Ãµes | Testes/evidÃªncias | Resultado | PrÃ³ximo passo |
|---|---|---|---|---|---|
| 2026-12-23 | Fase 0 | Branch e plano inicial | Base main e workflows identificados | Concluída | Auditoria |
| 2026-12-23 | Fase 1 | Auditoria e inventário | docs/JARVIS_AUTONOMOUS_DATA_AUDIT.md | Concluída | Snapshot unificado |
| 2026-12-23 | Fase 2–6 (primeira camada) | Snapshot, sinais, cenários e contexto ao LLM | PR #149; commit 6df8124: desktop tests, APK debug e Windows build verdes | Em andamento | Histórico BTCUSDT/OI e nova validação CI |

## DecisÃµes tÃ©cnicas e riscos

- **Base de trabalho:** branch `feature/jarvis-autonomous-intelligence`, criada a partir de `main`.
- **Arquitetura:** Kotlin + Compose, mÃ³dulos Android/Windows; priorizar engine compartilhado e snapshots do Hub.
- **Regra de integraÃ§Ã£o:** nÃ£o reintroduzir conexÃµes prÃ³prias por painel ou por J.A.R.V.I.S.
- **Risco principal:** o repositÃ³rio contÃ©m mÃºltiplas linhas de evoluÃ§Ã£o do J.A.R.V.I.S.; verificar o cÃ³digo da branch-base e nÃ£o transplantar branches antigas sem comparaÃ§Ã£o.
- **ValidaÃ§Ã£o:** builds oficiais via GitHub Actions; nÃ£o declarar teste em dispositivo fÃ­sico sem executÃ¡-lo.

## Estado atual

- Fase 0: concluída — branch feature/jarvis-autonomous-intelligence, base e8f7fe03811dd55a1f72afbf77e0b83114834c1b.
- Fase 1: concluída — auditoria estática e inventário versionados.
- Fase 2: em andamento — snapshot e histórico local BTCUSDT/OI integrados; testes desktop/APK e builds Windows passaram no commit c1963c7; V8/compatibilidade pendente.
- Fases 3–6: primeira camada implementada; viés exige dois domínios distintos; calibrar heurísticas com backtest e ampliar memória analítica.
- Fases 7–10: não iniciadas.
- Pull request: #149 (aberto, não integrado).

> Regra de continuidade: ao retomar o trabalho, ler este documento primeiro, verificar o branch/commit real, atualizar o estado e continuar do primeiro item não concluído.
