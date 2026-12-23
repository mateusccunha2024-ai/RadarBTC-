# Plano Mestre — Evolução do StomperBTC

> Documento vivo de execução. Atualizar este arquivo ao concluir cada etapa, registrar evidências e manter a sequência de trabalho. Não marcar uma etapa como concluída apenas porque compila.

- **Projeto:** StomperBTC (Android + Windows)
- **Repositório:** https://github.com/mateusccunha2024-ai/RadarBTC-
- **Branch de planejamento/execução:** `roadmap/stomperbtc-intelligence-evolution`
- **Base inicial auditada:** `1439db1f3369a3bdb36ded7eef22458892e32270`  
**Base atual após integração paralela:** `5ef068fbfa3f8ecb13baf578773fd1486daa82b1`
- **Data de início:** 2026-12-23
- **Objetivo:** evoluir o app para um terminal de inteligência de mercado BTC confiável, explicável, treinável e útil para estudo operacional, sem execução automática de ordens.

## 1. Regras permanentes de engenharia

1. **Não inventar dados, evidências, métricas, resultados de testes ou disponibilidade de feeds.**
2. Priorizar feeds diretos das corretoras. Não introduzir dependência obrigatória de agregadores como CoinGlass.
3. Toda métrica deve informar fonte, unidade, janela temporal, horário de atualização e limitações relevantes.
4. Distinguir rigorosamente dado observado, estimativa, inferência e hipótese.
5. Nenhum score, alerta ou texto do J.A.R.V.I.S. deve ser apresentado como probabilidade ou garantia de movimento futuro sem validação estatística adequada.
6. Não enviar ordens nem alterar posições. Os recursos de risco permanecem simulações até existir um projeto separado, explicitamente autorizado, auditado e protegido.
7. Não remover funcionalidades existentes para simplificar a interface.
8. Não fazer merge direto na `main`. Trabalhar em branches/PRs; merge apenas depois de testes, revisão de diff e checks verdes.
9. Preservar os checkouts locais do usuário. Não sobrescrever arquivos locais ou configurações.
10. Atualizar este documento no fim de cada etapa com commit, PR, testes, limitações e próximo passo.

## 2. Estado inicial conhecido

- O app possui motor compartilhado Kotlin para Android e Windows, Hub central, feeds de corretoras, livro local, consolidação, fluxo, paredes, footprint, grandes negócios, liquidações, ETFs, Radar Macro, J.A.R.V.I.S. e guias contextuais.
- O Hub publica snapshots do estado em intervalo configurável; os painéis devem consumir o estado compartilhado, sem abrir conexões próprias.
- Há limitações documentadas em `docs/KNOWN_LIMITATIONS.md`: acesso REST da Binance pode variar por geografia; lado agressor da Coinbase precisa de confirmação; feeds públicos de liquidação são incompletos; livro público não identifica autor individual de ordem; testes automatizados de clique ainda precisam ser ampliados; SmartScreen pode alertar sobre binário sem assinatura de código.
- `PR #142` foi integrado/fechado e introduziu leituras SQLite fora da thread de UI. Confirmar o estado final na base antes de alterar novamente.
- `PR #141` foi fechado sem merge; suas mudanças de faixa customizada e simulador Android devem ser auditadas e reaproveitadas seletivamente, nunca presumidas como presentes.
- O tutorial contextual de sete capítulos para os módulos existentes já existe; a evolução proposta é torná-lo interativo e vinculado a exemplos reais, sem perder o conteúdo atual.

### Trabalho paralelo identificado em 23/12/2026
- PR #149 — J.A.R.V.I.S. Autonomous Market Intelligence: aberto; base para a Fase 2. Revisar snapshot, proveniência, frescor e separação cálculo determinístico/LLM antes de integrar.
- PR #151 — Liquidity Map personalizado + simulador de risco Android: MERGED em `5ef068fbfa3f8ecb13baf578773fd1486daa82b1`; faixa personalizada e simulador Android já estão na main. A validação final do V8 deve permanecer registrada separadamente.
- PR #152 — resumo de saúde dos feeds: aberto; sobrepõe parte da Fase 1.1. Não duplicar; comparar a cobertura do resumo com o modelo de saúde por canal deste branch e integrar os pontos complementares.
- PR #153 — testes reais de clique do tutorial: aberto; builds APK/Windows passaram, validação desktop/V8 ainda em execução. Candidato para a Fase 1.4 e Fase 7.
- Este branch #154 adiciona uma camada mais granular: tipo do canal (BOOK/MIXED/MARKET/EVENTS), separação de frames de transporte e payload de mercado, idade do último dado, estado STALE e exigência de snapshot do livro recente para indicadores LIVE.
- Não integrar PRs sobrepostos em paralelo. Aguardar checks, comparar diffs e consolidar numa única implementação revisada.


## 3. Roadmap geral

| Fase | Nome | Resultado esperado | Prioridade |
|---|---|---|---|
| 0 | Auditoria e baseline | Inventário real da base, riscos, testes e PRs pendentes | Obrigatória |
| 1 | Confiabilidade e estabilidade | Dados observáveis, estado de saúde por feed, correções de semântica, testes de UI e performance | Crítica |
| 2 | Painel de confluência | Visão explicável que cruza fluxo, liquidez, OI, funding, liquidações e macro | Alta |
| 3 | Alertas compostos | Regras configuráveis, persistência, deduplicação, cooldown e explicação de disparo | Alta |
| 4 | Replay de mercado | Gravação versionada e reprodução sincronizada dos eventos | Alta |
| 5 | Gestão de risco avançada | Simulador consistente, taxas, funding, slippage e histórico de cenários | Alta |
| 6 | UX e personalização | Layouts Scalping/Day Trade/Macro, painéis reordenáveis e mobile otimizado | Média |
| 7 | Tutorial interativo | Guias com demonstrações, destaques e exercícios usando dados observados | Média |
| 8 | Hardening e lançamento | Regressão completa, documentação, compatibilidade, pacote e release verificados | Obrigatória |

---

## FASE 0 — Auditoria e baseline

### Objetivos
- [ ] Confirmar SHA atual da `main`, PRs abertos/fechados e workflows ativos.
- [ ] Comparar cada PR pendente com a base atual; identificar código útil, conflito e alterações já integradas.
- [ ] Ler `KNOWN_LIMITATIONS.md`, `DATA_SOURCES.md`, `FLOW_VALIDATION.md`, `ORDERBOOK_VALIDATION.md`, `LIQUIDATION_VALIDATION.md`, `API_CONNECTION_STATUS.md` e changelog.
- [ ] Mapear todas as fontes, campos, unidades, timestamps, frequência, fallback e consumidores.
- [ ] Executar a suíte de testes atual e guardar baseline.
- [ ] Registrar quais testes dependem de rede, ambiente regional, credenciais ou dispositivo físico.

### Critério de aceite
Relatório de baseline com SHA, inventário de feeds/módulos, resultados reproduzíveis e lista priorizada de riscos. Nenhuma funcionalidade nova deve ser construída antes de compreender a base atual.

## FASE 1 — Confiabilidade e estabilidade

### 1.1 Central de saúde dos dados
- [ ] Criar um modelo único de saúde por fonte/canal: estado de conexão, última mensagem, idade do dado, latência, sequência, validade, profundidade, tentativas de reconexão e último erro.
- [ ] Diferenciar conexão aberta de dados efetivamente recentes e válidos.
- [ ] Exibir cobertura do consolidado: corretoras incluídas/excluídas e motivo.
- [ ] Mostrar avisos de dado stale, snapshot incompleto, sequência quebrada, fallback e ausência de cobertura.
- [ ] Definir estados consistentes: CONNECTING, LIVE, STALE, DEGRADED, INVALID, DISCONNECTED.
- [ ] Garantir que um feed degradado não contamine cálculos que exigem dados válidos.

### 1.2 Semântica e qualidade por corretora
- [ ] Validar Binance REST/WebSocket no Brasil: snapshot, OI, rate limits, bloqueios regionais e recuperação.
- [ ] Confirmar lado agressor da Coinbase com documentação oficial e amostras reais comparadas com o book.
- [ ] Auditar unidade e conversão de quantidade/preço/contrato em todas as corretoras.
- [ ] Padronizar timestamp de evento, timestamp de recebimento e relógio corrigido; nunca confundir horário de detecção com publicação.
- [ ] Distinguir liquidação observada de liquidação estimada e exibir cobertura das fontes.
- [ ] Garantir que livro inválido, cruzado, stale ou com gap não entre no consolidado nem no rastreamento de paredes.
- [ ] Revisar profundidade máxima e fallback de cada book.

### 1.3 Performance, persistência e resiliência
- [ ] Perfil de CPU, memória, GC, uso de rede e tamanho do histórico em Android e Windows.
- [ ] Garantir leituras e gravações SQLite fora da thread de UI.
- [ ] Revisar retenção, índices, paginação e migrações do banco.
- [ ] Testar reconexão prolongada, perda de rede, suspensão/retorno, relógio incorreto e shutdown.
- [ ] Evitar conexões duplicadas e tarefas órfãs quando alternar modo econômico.

### 1.4 Testes e observabilidade
- [ ] Testes unitários para parsers, unidades, sequências, estados e agregações.
- [ ] Testes de integração com fixtures versionadas e amostras anonimizadas.
- [ ] Testes de UI automatizados para navegação, filtros, botões, diálogos e configurações.
- [ ] Testes de carga e longa duração; separar claramente testes sintéticos de testes com feeds reais.
- [ ] Relatório de diagnóstico exportável com versões, fontes, saúde, erros e métricas sem segredos.

### Critério de aceite
Nenhum dado inválido/stale é silenciosamente apresentado como live; cada valor relevante tem origem e timestamp rastreáveis; os testes críticos passam; a UI permanece responsiva sob carga; limitações regionais e de cobertura ficam explícitas.

## FASE 2 — Painel de confluência inteligente

### Objetivo
Criar um painel de contexto que reúna evidências, não um gerador de ordens ou sinais infalíveis.

### Entradas
- [ ] Preço e estrutura de mercado.
- [ ] Order Book consolidado e participação por corretora.
- [ ] Liquidity Walls e histórico/persistência das paredes.
- [ ] Trades, agressor, delta, CVD e Footprint.
- [ ] Open Interest, Funding e basis, com fonte e idade.
- [ ] Liquidações observadas e zonas estimadas, separadas visualmente.
- [ ] ETFs e Radar Macro, considerando horário e relevância.

### Saída explicável
- [ ] Resumo do contexto atual.
- [ ] Evidências favoráveis à hipótese compradora.
- [ ] Evidências favoráveis à hipótese vendedora.
- [ ] Evidências conflitantes/neutras.
- [ ] Dados ausentes, atrasados ou de baixa cobertura.
- [ ] Condições observáveis que fortaleceriam ou invalidariam cada hipótese.
- [ ] Janela temporal e fontes usadas.
- [ ] Grau de completude dos dados, sem chamar heurística de probabilidade.

### Critério de aceite
Toda conclusão é reproduzível a partir dos dados exibidos, aponta fontes e horário, declara incertezas e não recomenda entrada automática.

## FASE 3 — Alertas compostos

- [ ] Editor de regras com condições AND/OR, janelas temporais e limiares.
- [ ] Combinar persistência de parede, agressão, reação do preço, delta/CVD, OI, funding e liquidações.
- [ ] Permitir confirmação por mais de uma corretora e definir cobertura mínima.
- [ ] Adicionar cooldown, deduplicação, expiração, prioridade e silenciar/pausar.
- [ ] Explicar cada disparo: regra, valores, fontes, horário e condições que faltaram.
- [ ] Histórico de alertas e teste em modo replay/simulação.
- [ ] Não tratar alerta como ordem ou recomendação garantida.

### Critério de aceite
Regras determinísticas testadas com cenários positivos/negativos; sem duplicações em reconexão; usuário consegue auditar por que o alerta disparou.

## FASE 4 — Replay de mercado

- [ ] Definir esquema versionado para trades, deltas de book, snapshots, tickers, liquidações, alertas e eventos derivados.
- [ ] Criar gravador com buffer, backpressure, compressão, rotação e limites de armazenamento.
- [ ] Persistir timestamps de exchange e receive-time, fonte e sequência.
- [ ] Implementar snapshots periódicos para reconstrução eficiente do book.
- [ ] Criar relógio virtual: pausar, avançar, retroceder por segmento, 0.25x–20x e saltar para horário.
- [ ] Sincronizar book, footprint, fluxo, paredes, liquidações e preço na mesma linha temporal.
- [ ] Marcar lacunas de gravação; não interpolar dados ausentes como se fossem observados.
- [ ] Exportar sessão e permitir replay determinístico com versão do parser.
- [ ] Construir testes de reprodução e comparação entre estado reconstruído e estado original.

### Critério de aceite
Uma sessão gravada pode ser reproduzida repetidamente com resultados determinísticos; gaps são visíveis; o replay não mistura dados ao vivo com dados históricos sem indicação.

## FASE 5 — Gestão de risco avançada

- [ ] Auditar o simulador atual e reaproveitar apenas código validado.
- [ ] Calcular posição a partir do risco máximo em moeda e distância do stop.
- [ ] Incluir maker/taker fees, funding, slippage e regras de quantidade/tick size por corretora.
- [ ] Distinguir margem isolada/cruzada e deixar claro o que não pode ser estimado sem dados da conta.
- [ ] Simular entrada, stop, alvos parciais, break-even e cenários de gap.
- [ ] Mostrar perda bruta, custos, perda líquida estimada, R:R e risco percentual.
- [ ] Salvar cenários sem enviar ordens ou acessar credenciais de negociação.
- [ ] Adicionar testes de borda: valores inválidos, stop no lado errado, taxas ausentes e liquidação não calculável.

### Critério de aceite
Resultados matemáticos cobertos por testes; custos e premissas visíveis; nenhuma execução real ou alteração de conta.

## FASE 6 — UX e personalização

- [ ] Auditar consistência visual Android/Windows e densidade de informação.
- [ ] Criar layouts iniciais: Scalping, Day Trade e Macro.
- [ ] Permitir adicionar/remover/reordenar painéis sem apagar funcionalidades.
- [ ] Salvar múltiplos layouts e restaurar padrões.
- [ ] Melhorar mobile: hierarquia, rolagem, gráficos, áreas de toque e modo compacto.
- [ ] Exibir unidade, fonte, janela e idade dos dados em componentes relevantes.
- [ ] Acessibilidade: contraste, escala de fonte, foco, teclado e movimento reduzido.
- [ ] Medir desempenho de renderização com muitos níveis/eventos.

### Critério de aceite
Layouts preservam todas as capacidades; configurações persistem; navegação e controles passam em testes Android e Windows.

## FASE 7 — Tutorial interativo

- [ ] Preservar os guias atuais de sete capítulos por módulo.
- [ ] Criar modo demonstração que destaca componentes reais da tela.
- [ ] Inserir exemplos didáticos rotulados como exemplo, sem fabricar dado ao vivo.
- [ ] Criar exercícios: identificar agressor, diferenciar parede de execução, ler delta/CVD e reconhecer dado stale.
- [ ] Permitir abrir o capítulo relacionado diretamente de tooltips/indicadores.
- [ ] Registrar progresso por módulo e permitir reiniciar/revisar.
- [ ] Incluir limitações e erros comuns próximos do conceito ensinado.

### Critério de aceite
Cada módulo tem tutorial acessível, exemplo coerente com o módulo, navegação testada e distinção clara entre exemplo e mercado ao vivo.

## FASE 8 — Hardening e lançamento

- [ ] Executar testes completos Android e Windows em runners limpos.
- [ ] Executar smoke tests reais com duração definida, sem misturar com testes unitários.
- [ ] Validar instalação limpa, atualização sobre versão anterior e preservação de configurações/banco.
- [ ] Verificar assinatura Android e integridade dos artefatos.
- [ ] Avaliar assinatura Authenticode do Windows; se indisponível, documentar SmartScreen.
- [ ] Fazer revisão de segurança, privacidade, segredos, permissões e logs.
- [ ] Atualizar changelog, limitações, fontes, guias e instruções de instalação.
- [ ] Publicar Release com APK/MSI/ZIP e hashes SHA-256.
- [ ] Confirmar download e instalação dos artefatos publicados.

### Critério de aceite
Release pública reproduzível, artefatos conferidos, checks verdes, documentação atualizada e rollback possível.

---

## 4. Protocolo de execução por etapa

Para cada etapa, seguir sempre esta sequência:

1. **Inspecionar:** confirmar estado atual da base e ler código/testes relevantes.
2. **Especificar:** escrever escopo, arquivos prováveis, riscos e critérios de aceite.
3. **Implementar:** mudanças pequenas e isoladas em branch.
4. **Testar:** executar testes focados, suíte completa e build dos alvos afetados.
5. **Revisar:** examinar diff, segurança, regressões e compatibilidade Android/Windows.
6. **Documentar:** atualizar changelog, limitações, relatório e este roadmap.
7. **PR:** publicar branch e abrir PR com evidências.
8. **Integrar:** somente após checks aprovados e revisão do diff.
9. **Lançar:** gerar Release e verificar os artefatos.
10. **Atualizar checkpoint:** marcar status e registrar SHA/PR/links.

Se uma etapa falhar, corrigir antes de avançar. Não esconder falhas, testes ignorados ou dependências indisponíveis.

## 5. Checkpoint de execução

| Item | Estado | Evidência / observação |
|---|---|---|
| Documento mestre criado | Concluído | Commit `fe5b631e1a539866300791141e8a34f95c227e62` |
| Fase 0 — auditoria | Em andamento | Base `main` auditada; PR #142 integrado; PR #141 fechado sem merge; PRs paralelos #149/#151/#152/#153 inventariados; baseline CI deste branch pendente |
| Fase 1 — confiabilidade | Em andamento | #151 integrou a faixa e o simulador; #154 implementa saúde granular dos feeds e aguarda CI |
| Fase 2 — confluência | Pendente | Depende da Fase 1 |
| Fase 3 — alertas compostos | Pendente | Depende da Fase 1 e 2 |
| Fase 4 — Replay | Pendente | Depende do esquema e gravação confiável |
| Fase 5 — risco avançado | Pendente | Auditar PR #141/código atual |
| Fase 6 — UX | Pendente | Preservar todas as funções |
| Fase 7 — tutorial | Pendente | Evoluir guias existentes |
| Fase 8 — lançamento | Pendente | Gate final |

### Registro de decisões e mudanças

Adicionar entradas abaixo no formato:
- Data:
- Fase/etapa:
- Alterações:
- Testes e resultados:
- SHA/PR:
- Limitações:
- Próxima ação:

---

## 6. Próxima ação imediata

Executar a Fase 0 na base atual. Em seguida, implementar a Fase 1.1 (Central de saúde dos dados) como primeiro incremento funcional, após mapear os modelos existentes de conexão e status. Não iniciar Replay nem confluência antes de concluir os critérios críticos de confiabilidade.


### Registro de decisões e mudanças

- Data: 2026-12-23
- Fase/etapa: Fase 0 (baseline) + Fase 1.1 (primeiro incremento)
- Alterações: identificado que `SourceStatus.onMessage()` marcava o canal como LIVE para qualquer frame, inclusive ACK/pong; a saúde anterior não diferenciava idade de mensagem e idade de dado. PR #142 já está integrado; PR #141 está fechado sem merge.
- Implementação em andamento: estado STALE, contagem e idade de dados válidos, classificadores de payload por feed, exceção para canais de liquidação orientados a eventos e apresentação na aba Status.
- Testes e resultados: testes unitários adicionados; aguardando CI para resultado real.
- SHA/PR: branch `roadmap/stomperbtc-intelligence-evolution`.
- Limitações: validação de feeds reais no Brasil ainda depende de execução em ambiente do usuário; classificadores devem ser revisados com fixtures de cada protocolo.
- Próxima ação: compilar, corrigir erros, executar suíte e revisar a tela Status.


### Atualização de auditoria — 23/12/2026
- A Fase 0 identificou que o estado LIVE anterior era promovido por qualquer frame WebSocket; ACK/pong/heartbeat podiam contar como atividade sem dado de mercado.
- Também identificou que um canal de trades ao vivo podia manter a corretora visualmente LIVE mesmo com o snapshot do livro antigo. O novo modelo exige papel BOOK/MIXED e snapshot com idade máxima de 15 s.
- A implementação foi adicionada ao PR #154; ainda não foi aprovada por CI. Não marcar como concluída até testes e revisão.

- Atualização 23/12/2026: PR #151 integrado na main no commit `5ef068fbfa3f8ecb13baf578773fd1486daa82b1`. A branch #154 foi rebaseada sobre esse commit, preservando as alterações de faixa/simulador e reaplicando o filtro de SourceRole no modelo do Liquidity Map.
