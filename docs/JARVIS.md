# Jarvis — assistente de IA do Radar BTC

Painel aberto pelo botão **Jarvis · IA** no topo (PC: ao lado das abas; celular: tela cheia).

## Como responde
1. A pergunta é classificada por palavras-chave (português, inglês, espanhol e outras) em assuntos: preço, livro, paredes, fluxo,
   liquidações, derivativos, ETFs, macro, notícias, agenda, horário da bolsa, status, trade e scanner. Tickers são reconhecidos
   por `$TSLA`, `TSLA` ou pelo nome ("Tesla", "Nvidia"…).
2. O app junta os **fatos** daquele assunto a partir do estado ao vivo (Hub, mapa de liquidez, ETFs, Radar macro). Cada fato tem a fonte.
3. Com a IA local pronta, os fatos vão num prompt que proíbe inventar números, notícias ou fontes e pede 2–5 frases no idioma do app.
   Sem a IA (não baixada, desligada ou aparelho sem suporte), a resposta é montada direto com os fatos.
4. Pedidos de trade e scanner não passam pela IA: os números vêm do cálculo do app.

## Fluxo de trade (porta do day-trader-skill, MIT)
| Etapa | O que o app faz |
| --- | --- |
| Scanner | Lista editável (até 25 ações): rompimento da abertura de 15 min hoje; no diário, máxima de fechamento de 20 dias, volta acima da média de 20, RSI14 < 30 e repique |
| Notícias | Manchetes do Yahoo Finance do ticker (BTC: BTC-USD) |
| Entrada | Abertura de 15 min; 1º candle de 5 min **completo** que fecha acima da máxima, dentro da janela (ações 9h45–15h30 NY; BTC até 23h UTC). Só compra |
| Saída | Stop no meio da abertura (arredondado para longe da entrada), alvo 2R; recusa stop acima da entrada ou apertado demais |
| Time Machine | Pool com cada candle das sessões completas anteriores (até 59) como razão ao fechamento anterior; 10.000 replays sorteando o mesmo horário ±2 candles, semente 19; stop e alvo no mesmo candle contam como stop. Leque com 2.000 caminhos. Histórico: a mesma regra em cada sessão passada |
| Veredito | Participação do alvo entre os replays que tocaram um lado, contra o equilíbrio 1/(1+R): < 5 pp "cara ou coroa", < 15 pp "pende", senão "forte" |
| Tamanho | Menor entre perda máx./risco, teto da posição, ordem máx. e caixa menos a reserva (ações inteiras; BTC em passos de 0,0001) |
| Risco | Stop, perda ≤ máx., R:R ≥ mínimo, risco do dia, trades do dia, ordem máx., bloqueados, bolsa aberta e janela, plano de hoje |
| Boleta | JSON bracket no formato do `place_stock_order` da Alpaca (paper). **Nunca enviada** |
| Alertas | Depois de "Sim, registrar" (paper trade): notificação de stop, alvo e hora de zerar, uma vez cada |

BTC não tem pregão: cada dia UTC (0h–24h, 288 candles) é tratado como uma sessão, zerando às 23h55 UTC. Dados: Binance
(candles de 5 min, 30 dias). Ações: Yahoo Finance (5 min, 60 dias; não oficial, pode atrasar). Calendário da NYSE 2026–2027 com
feriados e fechamentos às 13h. O sorteio usa o mesmo método e a mesma semente da skill, mas o gerador aleatório do Java: os
percentuais não batem casa a casa com o Python.

## Modelos (baixados uma vez, ficam no aparelho)
| Item | Modelo | Tamanho | Licença |
| --- | --- | --- | --- |
| IA leve | Qwen2.5-0.5B-Instruct Q4_K_M (GGUF) | 468 MB | Apache 2.0 |
| IA padrão | Qwen2.5-1.5B-Instruct Q4_K_M (GGUF) | 1,1 GB | Apache 2.0 |
| Voz | Kokoro-82M multi-idioma int8 (sherpa-onnx) | 126 MB | Apache 2.0 |
| Microfone | Whisper tiny / base int8 (sherpa-onnx) | 98 / 152 MB | MIT |

Motores: llama.cpp (`de.kherud:llama` no Windows, `net.ladenthin:llama-android` no Android) e sherpa-onnx 2.0.3.
Pasta: Windows `%USERPROFILE%\.radarbtc\jarvis`; Android, pasta interna do app. A IA local no Android exige Android 9+ e 64 bits;
abaixo disso, voz e microfone continuam funcionando e as respostas vêm dos dados do app.

## Voz
Kokoro com vozes por idioma (português: Alex, Dora, Santa; inglês britânico: George, Lewis; e outras). Alemão, russo e coreano usam a
voz inglesa (o Kokoro não tem esses idiomas). Nenhuma API paga ou serviço de terceiros é usado; não usamos acessos não oficiais a
serviços comerciais de voz.

**Uma voz e idioma da fala (atualização 25):** `JarvisVoices.jarvis(código)` dá a voz única do Jarvis por idioma
(pt Alex, en George, es Alex, fr Siwis, it Nicola, ja Kumo, zh Yunxi; de/ru/ko sem voz no aparelho). `Jarvis.replyLang` começa
em "pt" a cada abertura; `JarvisLanguage.detect` reconhece "fale/responda/speak/habla/parle… em <idioma>" (sem confundir
"como se diz X em inglês" ou "mercado chinês") e devolve a pergunta que veio junto. A IA local recebe o idioma no prompt;
respostas do app passam por `I18n.translateNow`; o Whisper carrega no idioma da fala.

**VoiceStudio (Windows, opcional, automático):** `JarvisVoiceStudio.ready()` procura `GET /.well-known/voicestudio-speech`
(ou `/v1/audio/voices`) no máximo a cada 60 s; aberto, o Jarvis fala com `POST /v1/audio/speech` (`model: omnivoice`,
`voice: default`, `instruct: "male, middle-aged, low pitch, british accent"`, `seed: 3000`, `response_format: pcm` =
24 kHz 16 bits mono, `language` = idioma da fala, `speed`), frase por frase (`JarvisNative.playPcm`). Falhou → voz do aparelho.
AGPL-3.0, roda à parte (não é embutido); pesos OmniVoice CC-BY-NC. Só http/https sem usuário/senha; avisa endereço fora do PC.

## Inteligência que cresce (atualização 14)
| Peça | Como funciona |
| --- | --- |
| Checagem de números | Todo número da resposta da IA tem de existir nos dados usados (aceita formatos pt/en e arredondamento). Se não existir, a IA tenta de novo copiando os números; se insistir, a resposta volta a ser montada direto com os dados. |
| Ferramentas | Com a IA pronta, ela escolhe até 3 ferramentas antes de responder: `dados <assunto>`, `memoria <consulta>`, `comparar <A> <B>` (5 e 20 pregões + correlação de 60 dias), `noticias <ativo>`, `plano <ativo> [stop%] [alvoR]`. Linhas fora desse formato são ignoradas. |
| Memória | Pesquisa diária (1 vez a cada 20 h, só no Wi-Fi no celular): manchetes das últimas 48 h no Google News sobre BTC, Fed, a lista do scanner, perguntas sem resposta e habilidades ligadas. Guarda texto, fonte, data e quantas fontes confirmaram; mantém 30 dias. Com a IA pronta, faz um resumo por tema (também conferido número a número). |
| Placar | Cada plano de trade é guardado e conferido depois do fim da sessão: alvo, stop, nenhum ou sem gatilho. Mostra alvo previsto × real e a calibração (Brier). Entra nas respostas sobre o ativo. |
| Avaliações | 👍 vira exemplo de treino (Exportar exemplos de treino → `treino-jarvis.jsonl`, formato de conversa); 👎 vira pesquisa do dia seguinte. |
| Habilidades | Receitas de dados (palavras + buscas no Google News), nunca código. Uma palavra que aparece em 3 perguntas sem resposta vira proposta; o catálogo da nuvem também chega desligado. Só funcionam depois de "Aprovar". |
| Prova | 40 perguntas fixas: roteamento (assunto e ativo), perguntas com dados e respostas da IA com números conferidos. Nota 0–100 com histórico. O teste automático exige pelo menos 38/40 no roteamento. |
| Cérebro na nuvem | Supabase: login anônimo por aparelho, tabelas `jv_knowledge`, `jv_scores`, `jv_feedback` (cada aparelho só lê e grava as próprias linhas, RLS) e `jv_skills` (catálogo só leitura). Endereço e chave pública vêm dos segredos do GitHub no build (`JARVIS_CLOUD_URL`, `JARVIS_CLOUD_KEY`); a chave secreta nunca sai do servidor. |
| IA forte no PC | Qwen2.5 7B Instruct Q4_K_M (4,4 GB, Apache 2.0), para PCs com 16 GB de RAM. |

O ajuste fino semanal do modelo com os exemplos aprovados ainda é manual (precisa de GPU); os exemplos já saem prontos no formato certo.


## Aprende coisas novas e não fecha o app (atualização 15)
- **Curiosidade (`JarvisCuriosity`):** depois da pesquisa diária, lê as manchetes dos últimos 3 dias, acha nomes de 1 a 3 palavras
  com inicial maiúscula que aparecem em 3+ manchetes de 2+ fontes e que ainda não conhece, procura cada um na Wikipedia (no idioma
  do app, senão em inglês; só aceita página com o mesmo título, nunca desambiguação) e guarda as 2 primeiras frases com o link como
  conhecimento `conceito` (vale 1 ano). O termo entra na fila de pesquisa de notícias. Sem página, o termo é ignorado e não volta.
- **Proteção (`JarvisCrash`):** marca enquanto o painel está aberto e guarda o motivo de qualquer erro que derrube o app
  (`jarvis/ultimo-fechamento.txt`). Se o app morreu com o painel aberto, a próxima abertura é em modo seguro. Os modelos nativos
  continuam com as marcas "carregando/falhou" (quem fechou o app fica desligado até "Tentar de novo"). A IA só carrega com memória
  livre suficiente.
- **Teste no emulador:** o CI instala o APK de teste num Android 11 com 4 GB, abre o Jarvis, roda o autoteste (`jarvisSelfTest`,
  só na versão de teste: baixa IA leve, voz e microfone leve, faz 3 perguntas, fala e carrega o microfone) e guarda capturas e log
  no ramo `android-smoke`.

## IA em processo separado (atualização 16)
- A IA local não roda mais dentro do app. Windows: `JarvisLlmWorker.kt` (o próprio `RadarBTC.exe --jarvis-llm <porta> <token>`,
  conversa por um socket local 127.0.0.1). Android: `JarvisLlmService` no processo `:jarvis` (Messenger).
- Se o processo da IA cair, `JarvisNative.takeCrash()` devolve o motivo e o Jarvis desliga aquele modelo (`falhou-llm-*`, com o
  motivo), mostra no painel e responde com os dados. Windows: o motivo sai do relatório do Java (`jarvis/hs_err_pid*.log`) e de
  `jarvis/ia-processo.log`; Android 11+: do registro de saída do processo (`ApplicationExitInfo`).
- Testes: `JarvisLlmProcessTest` (Linux, com a IA leve se `JARVIS_TEST_MODEL` existir), job `windows-ia` (`RadarBTC.exe
  --jarvis-llm-test <modelo> <saída>`) e o autoteste do emulador (queda simulada + "Tentar de novo").

## Atualização 17
- **Bibliotecas compatíveis (Windows):** `.github/workflows/llama-compat.yml` compila java-llama.cpp 4.2.0 (llama.cpp b4916)
  sem AVX2/FMA/F16C/BMI2 em duas versões (`avx`, `sse`) e publica na release `llama-compat-b4916-v2`; `fetch-llama-compat.sh` coloca em
  `desktop/appResources/windows/jarvis-compat/{avx,sse}/jllama.dll` (Compose `appResourcesRootDir`). O processo da IA recebe a
  versão como 4º argumento e aponta `de.kherud.llama.lib.path` para a pasta. `JarvisNative.loadLlm` tenta padrão → avx → sse
  quando a queda é por instrução ilegal e guarda a que funcionou em `jarvis/ia-biblioteca.txt`.
- **Conversa (`JarvisChat.kt`):** `smallTalk`, `GLOSSARY` (23 conceitos) + `concept`/`conceptAnswer`, `focus`/`ruleAnswer`
  (assunto perguntado primeiro), `forSpeech` (2 frases), `hasSpeech` (energia por janela de 30 ms contra o ruído de fundo) e
  `suspicious` (frases típicas de alucinação do Whisper).
- **Plano:** `TraderSkill.progress` (stop/alvo já atingidos depois da entrada) e as checagens novas em `TraderSkill.risk`.
- **Aprender sem parar (`JarvisLearn.kt`):** `JarvisLearner` com estado guardado (`jv.learn.on`), rodada = pesquisa (resumos da IA a
  cada 6 rodadas) + curiosidade (até 4 termos), intervalo de 20 min, só Wi-Fi no celular, retomado na abertura do app.
  `JarvisCuriosity.relevant` filtra páginas fora do mercado; `purgeIrrelevant` limpa uma vez as antigas.
- **Mapa (`JarvisBrainMap.kt`):** `JarvisBrainModel.regions` monta as regiões com o estado atual; `BrainCanvas` desenha.

## Autoajuste diário (atualização 18)
- `JarvisTune` roda 1 vez a cada 20 h (na abertura do app e a cada rodada do "aprender sem parar"): `ScoreBook.resolve()`,
  `fit()` (mínimos quadrados de alvo 0/1 × `pTarget`, misturado com a identidade pelo peso n/(n+20), só com 10+ planos),
  `weak()` (ativos com 8+ planos disparados e 70%+ no stop) e `JarvisEval.routing()` (histórico `jv.tune.rhist`, erros `jv.tune.miss`).
- Uso: `JarvisTune.adjust(p)` nas respostas do Time Machine e aviso de `isWeak(symbol)`. Botão "Ajustar agora" no painel.

## Cérebro compartilhado e aprendizado diário (atualização 20)
- `CloudBrain.startAuto()` (chamado na abertura): `sync()` a cada 15 min, sempre ligado. `pullShared()` traz de outros aparelhos
  `jv_knowledge` (incremental por `seen_at`, marca em `jv.cloud.pull`), `jv_scores` com resultado (`ScoreBook.mergeShared`) e
  `jv_feedback` com ok=true (`JarvisExamples.setShared`). SQL de leitura compartilhada: `docs/supabase/cerebro-compartilhado.sql`.
- `JarvisExamples.promptBlock(q)`: até 2 exemplos aprovados (locais + compartilhados) com 2+ palavras em comum entram no system prompt.
- Treino de pesos (LoRA) continua fora: não há GPU grátis automatizável sem conta extra (ex.: Kaggle).


## Professor local com Ollama (atualização 30)
- **Escopo:** o professor não atende conversas nem fornece sinais de trade. Ele lê somente manchetes que o Jarvis já guardou e pode sugerir até 3 consultas complementares, que voltam para a fila normal de pesquisa. Os resultados continuam precisando de fonte, data e validação do Jarvis.
- **Privacidade:** a chamada usa exclusivamente `http://127.0.0.1:11434/api/chat`; títulos e pedidos não são enviados a um serviço remoto pelo professor. Sem Ollama local disponível, a pesquisa normal continua funcionando sem ele.
- **Economia e estabilidade:** envia no máximo 12 manchetes recentes; usa saída JSON restrita, `think=false`, limite de 128 tokens e temperatura baixa. O cliente exclusivo do Ollama tem leitura de até 180 s e chamada total de até 210 s; os timeouts compartilhados das corretoras permanecem em 30 s.
- **Validação:** somente strings curtas dentro da chave JSON `searches`, sem URLs, comandos ou duplicatas, são aceitas; no máximo 3 entram na fila. Texto livre, JSON inválido ou campos inesperados geram zero sugestões.
- **Cadência:** no modo “Aprender sem parar”, o professor é chamado a cada 6 rodadas (aproximadamente 2 h, com o intervalo atual de 20 min), além do botão “Revisar pesquisas agora”.
- **Limite do termo “treinar”:** isto é curadoria e ampliação da fila/memória de pesquisa. Não altera automaticamente os pesos do Qwen3 nem faz fine-tuning/LoRA; o ajuste fino continua sendo uma tarefa separada.
## Provedor DeepSeek opcional

- O chat pode usar `deepseek-flash` pela API oficial OpenAI-compatible (`https://api.deepseek.com/chat/completions`). O modo thinking fica desativado por padrao para reduzir latencia e custo.
- A chave e lida exclusivamente da variavel de ambiente `DEEPSEEK_API_KEY`. Nao e armazenada em Preferences, logs, arquivos do repositorio ou no Git.
- No painel de configuracoes, `Usar DeepSeek quando houver chave` habilita o provedor remoto. Sem chave detectada, o Jarvis continua usando o modelo local; desligar o controle tambem forca o modo local.
- Para responder, a API recebe a pergunta, ate quatro mensagens recentes e os fatos ja selecionados pelo RadarBTC. O app continua responsavel pela coleta dos dados, ferramentas, calculos e validacao numerica. Respostas com numeros nao sustentados pelos fatos sao descartadas e o app responde com os dados disponiveis.
- O planejador de ferramentas tambem pode usar DeepSeek. A pesquisa autonoma e o professor Ollama permanecem locais.
- O uso da API e cobrado por token e exige saldo na conta DeepSeek. Nao ha chamadas remotas enquanto a chave nao estiver configurada ou o controle estiver desligado.
- Nao inclua a chave em commits, prints, arquivos `.env` versionados ou logs. Configure-a como variavel de ambiente do usuario no Windows e reinicie o RadarBTC para que o processo herde a variavel.

## Limpeza das configuracoes do Jarvis

A tela de configuracoes nao exibe mais o painel de prova, seletor de modelo do microfone, formulario de regras de risco, lista editavel do scanner, botao de limpar conversa nem creditos do rodape. O microfone da barra de conversa, os modelos de voz, as regras internas de risco e o scanner em si nao sao removidos do codigo funcional.

[executed on device: Mateus-Pedro (35582f1b-200c-4dc9-aaee-1ba0f976d1da)]
## StomperBTC desktop: aprendizado local + DeepSeek de fallback

- O Jarvis desktop tenta primeiro os fatos em tempo real, a memória local e o modelo local (llama.cpp). O Ollama em `127.0.0.1:11434` atua como professor local: revisa manchetes já coletadas e sugere consultas; os resultados pesquisados, com fonte e data, é que entram na memória.
- A DeepSeek API só é acionada quando o modelo local não está disponível ou não consegue produzir uma resposta suficiente. Quando há fatos do app, a resposta externa passa pela mesma checagem de fundamentação numérica; sem fatos, somente perguntas educacionais gerais podem receber conhecimento externo, sempre marcado como não verificado. Perguntas sobre dados atuais sem fonte local devem ser recusadas.
- Respostas externas sem fonte local são guardadas como conhecimento provisório, identificadas como não verificadas e nunca contadas como conhecimento confirmado.
- A chave é inserida no campo mascarado abaixo da conversa do Jarvis. No Windows, é cifrada com DPAPI para o usuário atual antes de ser persistida nas Preferences do perfil. Não usar variável de ambiente, não registrar a chave em logs e não incluir segredos no Git.
- O painel não possui mais aba de configurações do Jarvis. Permanecem a conversa e o mapa; a chave DeepSeek é o único campo de credencial visível no chat.
- O Jarvis desktop não inicia sincronização automática com o cérebro Supabase; memória, pesquisas e feedback permanecem locais. A chamada à DeepSeek é a única saída de IA externa e só ocorre como fallback.

[executed on device: Mateus-Pedro (35582f1b-200c-4dc9-aaee-1ba0f976d1da)]