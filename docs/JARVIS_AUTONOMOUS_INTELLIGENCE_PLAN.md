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

**Progresso de implementacao:** read-only snapshot combines the existing modules; BTCUSDT price uses Binance mid; aggregate OI requires fresh OI_VENUES; CVD 1m, aggressor flow, price/OI, divergences, macro, ETF, liquidations, funding, depth and liquidity map are included. BTCUSDT/OI samples are now persisted in the existing SQLite database on Android and Windows, sampled every 5 seconds, restoring approximately 4 hours and retaining 30 days locally. The manual cross-market briefing and structured LLM prompt are integrated. Still missing: structured per-field metadata, public historical archive sync, backtesting/calibration, autonomous monitoring and the full insight UI.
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

### Fase 7 ? Memoria analitica e avaliacao
- [x] Sincronizar candles e OI p?blicos da OKX em janela hor?ria, com fontes e refer?ncias distintas do mid Binance.
- [x] Persistir arquivo p?blico no SQLite Android/Windows, com reten??o de 30 dias, estado de sincroniza??o e confirma??o da grava??o.
- [x] Exibir cobertura separada de pre?o/OI e lacunas no painel do J.A.R.V.I.S.
- [ ] Expandir e calibrar cobertura de longo prazo e registrar hip?teses/outcomes em livro-raz?o.
- [x] Persistir amostras de preco BTCUSDT e OI no SQLite existente (Android/Windows), restaurando a janela local apos reinicializacao.
- [ ] Integrar arquivo historico publico e registrar cobertura/lacunas; a serie local nao substitui historico publico.
- [ ] Persistir hipÃ³teses com timestamp, snapshot, evidÃªncias, horizonte e invalidaÃ§Ã£o.
- [ ] Definir resultados observÃ¡veis para avaliar cada hipÃ³tese.
- [ ] Evitar que o modelo reescreva o histÃ³rico.
- [ ] Medir taxa de confirmaÃ§Ã£o/invalidaÃ§Ã£o e falsos positivos por tipo de sinal.
- [ ] Garantir retenÃ§Ã£o e volume de armazenamento controlados.

**CritÃ©rio de aceite:** histÃ³rico auditÃ¡vel e avaliaÃ§Ã£o sem vazamento de dados futuros.

### Fase 8 ? Monitoramento e alertas
- [x] Agendar analise deterministica periodica (15 s) a partir dos snapshots existentes, sem chamar o LLM a cada ciclo.
- [ ] Implementar coordenador de alertas com cooldown, deduplicacao, severidade e preferencias.
- [ ] Agendar anÃ¡lises sem bloquear UI ou feeds.
- [ ] Reagir a mudanÃ§as relevantes e nÃ£o a cada atualizaÃ§Ã£o de tela.
- [ ] Implementar cooldown, deduplicaÃ§Ã£o, severidade e preferÃªncias.
- [ ] Recuperar de falhas e evitar loops de notificaÃ§Ãµes.
- [ ] Testar lifecycle Android e execuÃ§Ã£o Windows.

**CritÃ©rio de aceite:** alertas Ãºteis, limitados e resilientes.

### Fase 9 â€” Interface
- [x] Exibir status resumido da leitura autonoma ao vivo no painel do J.A.R.V.I.S.
- [x] Acionar briefing cruzado pelo botao "Gerar analise BTC" no chat atual.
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
| 2026-12-23 | Fase 2-6 (primeira camada) | Snapshot, sinais, cenarios e contexto ao LLM | PR #149; APK e Windows passaram em workflows individuais; validacao PR/V8 ainda em andamento | Parcial | Persistencia e revisao de qualidade |
| 2026-12-23 | Fase 7 (persistencia base) | Amostras BTCUSDT/OI gravadas e restauradas pelo SQLite Android/Windows; retencao local de 30 dias | Testes de cobertura/gaps e novas regressoes adicionados; CI ainda precisa validar | Parcial | Historico publico, hipoteses e outcomes |

## DecisÃµes tÃ©cnicas e riscos

- **Base de trabalho:** branch `feature/jarvis-autonomous-intelligence`, criada a partir de `main`.
- **Arquitetura:** Kotlin + Compose, mÃ³dulos Android/Windows; priorizar engine compartilhado e snapshots do Hub.
- **Regra de integraÃ§Ã£o:** nÃ£o reintroduzir conexÃµes prÃ³prias por painel ou por J.A.R.V.I.S.
- **Risco principal:** o repositÃ³rio contÃ©m mÃºltiplas linhas de evoluÃ§Ã£o do J.A.R.V.I.S.; verificar o cÃ³digo da branch-base e nÃ£o transplantar branches antigas sem comparaÃ§Ã£o.
- **ValidaÃ§Ã£o:** builds oficiais via GitHub Actions; nÃ£o declarar teste em dispositivo fÃ­sico sem executÃ¡-lo.

## Estado atual

- Fase 0: concluida - branch feature/jarvis-autonomous-intelligence e baseline registrados.
- Fase 1: concluida - auditoria estatica e inventario versionados.
- Fase 2: parcial - snapshot agregado e freshness basica implementados; faltam metadados estruturados por campo e testes completos de feeds parciais/obsoletos.
- Fases 3-5: primeira camada deterministica, confluencia por dominios e cenarios condicionais implementados; faltam mais classes de sinais, backtest e calibracao fora da amostra.
- Fase 6: contexto estruturado e prompt anti-alucinacao integrados; faltam testes adversariais e validacao completa de timeout/cancelamento.
- Fase 7: sincroniza??o inicial do arquivo p?blico OKX e persist?ncia SQLite adicionadas; ainda falta avaliar cobertura real em execu??o nos dois sistemas e construir o livro-raz?o de hip?teses/outcomes.
- Fase 8: monitoramento deterministico periodico a cada 15 s implementado; coordenador de alertas, cooldown e preferencias ainda pendentes.
- Fase 9: briefing manual e status resumido da leitura autonoma ao vivo implementados; painel completo de sinais, evidencias, cenarios e freshness ainda pendente.
- Fase 10: CI e revisao final ainda pendentes.
- Pull request: #149 (aberto, nao integrado).
