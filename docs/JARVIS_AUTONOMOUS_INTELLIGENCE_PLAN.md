# J.A.R.V.I.S. — Plano de Desenvolvimento de Inteligência Autônoma

> Documento mestre do projeto. Atualizar este arquivo ao concluir cada etapa, registrar decisões, testes, evidências e pendências. Não avançar ignorando bloqueios.

## Objetivo

Evoluir o J.A.R.V.I.S. do RadarBTC para um analista de mercado capaz de consolidar dados reais de todos os módulos disponíveis, calcular sinais de forma determinística, cruzar evidências, formular hipóteses explicáveis, acompanhar cenários e comunicar incertezas. A IA não executa ordens nem substitui controles de risco.

## Regras invioláveis

1. Trabalhar em branch de feature; nunca alterar `main` diretamente.
2. Preservar o app existente, package ID, assinatura, arquitetura Kotlin/Compose e compatibilidade Android/Windows.
3. Não criar conexões duplicadas: consumir snapshots/eventos já publicados pelo motor compartilhado (Hub e contratos existentes).
4. Não inventar fontes, métricas, dados, timestamps, correlações ou probabilidades.
5. Separar cálculo quantitativo determinístico da interpretação em linguagem natural pelo LLM.
6. Toda evidência deve carregar origem, timestamp, unidade, validade/freshness e estado de disponibilidade quando possível.
7. Ausência de dado não equivale a zero; dado obsoleto não pode ser apresentado como atual.
8. Nenhuma recomendação deve ser apresentada como certeza ou promessa de resultado. J.A.R.V.I.S. é somente leitura.
9. Mudanças pequenas, revisáveis e cobertas por testes. Não reescrever módulos inteiros sem necessidade.
10. Atualizar este documento e o changelog do projeto a cada marco relevante.

## Escopo funcional

- Visão consolidada de mercado a partir dos módulos realmente existentes.
- Order flow, book, CVD/delta, agressão, liquidez, liquidações, OI/funding/long-short se existirem.
- Preço, volume, volatilidade e estrutura técnica disponíveis.
- ETF/on-chain apenas quando houver integração real e dado válido.
- Notícias e macro apenas quando as fontes e timestamps estiverem disponíveis.
- Detecção de divergências, absorção/anomalias e confluências com regras explicáveis.
- Cenários altista, baixista e neutro, com condições de confirmação e invalidação.
- Briefing autônomo, histórico de hipóteses e alertas com deduplicação.
- UI com evidências, fontes, atualização, lacunas e limitações explícitas.

## Arquitetura-alvo (adaptar ao que já existe; não duplicar)

1. **Market Data Snapshot / Adapter:** adaptadores finos para snapshots existentes.
2. **Data Quality & Freshness:** validação, timestamps, unidades, disponibilidade e cobertura.
3. **Feature/Signal Engine:** métricas determinísticas e regras testáveis.
4. **Cross-Market Reasoning:** relações e divergências entre sinais, sem inferir causalidade.
5. **Scenario Engine:** cenários condicionais; percentuais somente após validação estatística.
6. **LLM Narrator:** explica somente o contexto estruturado fornecido; não inventa nem recalcula fatos.
7. **Analysis History:** registra snapshot resumido, hipótese, evidências, invalidação e resultado posterior.
8. **Alert Coordinator:** monitoramento com limites, cooldown e deduplicação.
9. **Presentation:** briefing e insights integrados à interface atual.

## Plano passo a passo

### Fase 0 — Segurança do trabalho e baseline
- [x] Identificar repositório oficial e branch base.
- [x] Criar branch isolada para esta iniciativa.
- [ ] Confirmar estado do checkout local e ausência de alterações não relacionadas.
- [ ] Registrar commit-base e workflows de validação.

**Saída:** branch isolada, baseline registrado e plano versionado.

### Fase 1 — Auditoria técnica e inventário de dados
- [ ] Ler docs curtos: arquitetura, status, fontes e limitações.
- [ ] Mapear fluxo do Hub/snapshots e contratos compartilhados.
- [ ] Mapear J.A.R.V.I.S.: Brain, Core, Actions, Models, Safety, LocalTeacher e UI.
- [ ] Inventariar cada módulo/fonte: campo, unidade, origem, timestamp, frequência, disponibilidade e consumidor.
- [ ] Distinguir dados realmente disponíveis de ideias/integrações ausentes.
- [ ] Identificar duplicações, chamadas bloqueantes e limites de contexto/tokens.
- [ ] Criar matriz de cobertura e riscos.

**Critério de aceite:** inventário baseado no código, com referências a arquivos e sem presumir dados inexistentes.

### Fase 2 — Contrato unificado de contexto de mercado
- [ ] Definir modelo imutável de snapshot agregado.
- [ ] Incluir metadados de origem, timestamp, freshness e disponibilidade.
- [ ] Adaptar fontes existentes sem abrir conexões paralelas.
- [ ] Definir limites de tamanho e seleção por relevância/recência.
- [ ] Garantir compatibilidade Android/Windows.
- [ ] Testar campos ausentes, obsoletos, inválidos e feeds parciais.

**Critério de aceite:** snapshot consistente e testado, sem alterar os produtores atuais de dados.

### Fase 3 — Motor quantitativo determinístico
- [ ] Implementar/organizar features calculadas a partir de dados disponíveis.
- [ ] Detectar divergências preço-volume/CVD quando houver séries suficientes.
- [ ] Avaliar book imbalance, liquidez e liquidações quando disponíveis.
- [ ] Definir janelas temporais e normalização por volatilidade/volume quando aplicável.
- [ ] Cada sinal deve retornar valor, regra, evidências, severidade e limitações.
- [ ] Testes unitários com fixtures históricas e casos-limite.

**Critério de aceite:** resultados reproduzíveis; nenhum sinal depende de texto livre do LLM.

### Fase 4 — Raciocínio multidimensional
- [ ] Cruzar sinais independentes e detectar confluências/conflitos.
- [ ] Distinguir observação, inferência e hipótese.
- [ ] Evitar dupla contagem de indicadores correlacionados.
- [ ] Explicar quais evidências sustentam e contradizem cada leitura.
- [ ] Medir cobertura/qualidade dos dados antes de concluir.
- [ ] Testar combinações e cenários contraditórios.

**Critério de aceite:** toda conclusão rastreável a evidências e regras identificáveis.

### Fase 5 — Cenários condicionais
- [ ] Construir cenários bullish, bearish e neutral.
- [ ] Para cada cenário: evidências, gatilhos, confirmação, invalidação e horizonte.
- [ ] Não gerar percentuais sem backtest e calibração fora da amostra.
- [ ] Exibir “dados insuficientes” quando cobertura for baixa.
- [ ] Validar contra períodos históricos sem look-ahead bias.

**Critério de aceite:** cenários condicionais, transparentes e sem falsa precisão.

### Fase 6 — Integração do LLM/J.A.R.V.I.S.
- [ ] Fornecer snapshot compacto e estruturado ao modelo já suportado pelo app.
- [ ] Atualizar instruções para proibir números/fatos não presentes no contexto.
- [ ] Exigir citações internas de evidência (módulo, campo e horário).
- [ ] Preservar provedores, configurações e fallback atuais.
- [ ] Controlar timeout, cancelamento, tamanho de contexto e custo.
- [ ] Testar alucinação induzida por dados ausentes e prompts adversariais.

**Critério de aceite:** o LLM interpreta evidências calculadas; não fabrica nem substitui o motor quantitativo.

### Fase 7 — Memória analítica e avaliação
- [ ] Persistir hipóteses com timestamp, snapshot, evidências, horizonte e invalidação.
- [ ] Definir resultados observáveis para avaliar cada hipótese.
- [ ] Evitar que o modelo reescreva o histórico.
- [ ] Medir taxa de confirmação/invalidação e falsos positivos por tipo de sinal.
- [ ] Garantir retenção e volume de armazenamento controlados.

**Critério de aceite:** histórico auditável e avaliação sem vazamento de dados futuros.

### Fase 8 — Monitoramento e alertas
- [ ] Agendar análises sem bloquear UI ou feeds.
- [ ] Reagir a mudanças relevantes e não a cada atualização de tela.
- [ ] Implementar cooldown, deduplicação, severidade e preferências.
- [ ] Recuperar de falhas e evitar loops de notificações.
- [ ] Testar lifecycle Android e execução Windows.

**Critério de aceite:** alertas úteis, limitados e resilientes.

### Fase 9 — Interface
- [ ] Intelligence Briefing.
- [ ] Autonomous Market Insights.
- [ ] Cenários e fatores de invalidação.
- [ ] Evidências, fontes, horários, freshness e cobertura.
- [ ] Estados loading, vazio, parcial, erro e dados obsoletos.
- [ ] Layout consistente Android e Windows, respeitando design atual.

**Critério de aceite:** nenhuma informação visual contradiz a qualidade real dos dados.

### Fase 10 — Validação, release e documentação
- [ ] Rodar testes unitários e integração.
- [ ] Executar build Android e Windows via GitHub Actions.
- [ ] Revisar segurança, privacidade, consumo, logs e permissões.
- [ ] Revisar diff completo e changelog.
- [ ] Abrir PR com resumo, riscos e evidências.
- [ ] Só fazer merge/publicação após validação e autorização/fluxo definido.

**Critério de aceite:** CI verde, testes documentados, regressões verificadas e PR revisável.

## Matriz de dados (preencher na Fase 1)

| Domínio | Fonte/arquivo real | Campos | Timestamp/freshness | Plataforma | Status |
|---|---|---|---|---|---|
| Hub / snapshot | A mapear | A mapear | A mapear | Android + Windows | Pendente |
| Order flow / CVD | A mapear | A mapear | A mapear | Android + Windows | Pendente |
| Order book / liquidez | A mapear | A mapear | A mapear | Android + Windows | Pendente |
| Liquidações | A mapear | A mapear | A mapear | Android + Windows | Pendente |
| Macro / notícias | A mapear | A mapear | A mapear | Android + Windows | Pendente |
| ETF / on-chain | A mapear | A mapear | A mapear | Android + Windows | Pendente |
| Histórico | A mapear | A mapear | A mapear | Android + Windows | Pendente |

## Registro de execução

| Data | Etapa | Alterações | Testes/evidências | Resultado | Próximo passo |
|---|---|---|---|---|---|
| 2026-12-23 | Fase 0 | Branch e plano inicial | Repo e branches consultados | Em andamento | Baseline e auditoria |

## Decisões técnicas e riscos

- **Base de trabalho:** branch `feature/jarvis-autonomous-intelligence`, criada a partir de `main`.
- **Arquitetura:** Kotlin + Compose, módulos Android/Windows; priorizar engine compartilhado e snapshots do Hub.
- **Regra de integração:** não reintroduzir conexões próprias por painel ou por J.A.R.V.I.S.
- **Risco principal:** o repositório contém múltiplas linhas de evolução do J.A.R.V.I.S.; verificar o código da branch-base e não transplantar branches antigas sem comparação.
- **Validação:** builds oficiais via GitHub Actions; não declarar teste em dispositivo físico sem executá-lo.

## Estado atual

- Fase 0: branch e plano versionado — em andamento.
- Fase 1: não iniciada.
- Implementação funcional: não iniciada.
- Release: não iniciada.

> Regra de continuidade: ao retomar o trabalho, ler este documento primeiro, verificar o branch/commit real, atualizar o estado e continuar do primeiro item não concluído.
