package com.cunhac.btcradar.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal data class GuideSection(val title: String, val body: String)
internal data class LearningGuide(val title: String, val subtitle: String, val sections: List<GuideSection>)

private fun guide(title: String, subtitle: String, what: String, how: String, read: String, use: String, example: String, errors: String, summary: String) =
    LearningGuide(title, subtitle, listOf(
        GuideSection("1 · O que é", what),
        GuideSection("2 · Como funciona", how),
        GuideSection("3 · Como interpretar", read),
        GuideSection("4 · Como utilizar na análise", use),
        GuideSection("5 · Exemplo didático", example),
        GuideSection("6 · Erros comuns e limitações", errors),
        GuideSection("7 · Resumo operacional", summary),
    ))

internal val LEARNING_GUIDES: Map<String, LearningGuide> = mapOf(
    "ORDERFLOW" to guide("Livro de ofertas", "Bids, asks, profundidade e liquidez exibida.",
        "O livro reúne ordens limitadas de compra (bids) e venda (asks) aguardando execução nas corretoras conectadas. Ele mostra intenção exibida, não negócios já realizados.",
        "Cada feed atualiza níveis, quantidades e sequência do livro. O consolidado agrupa preços de diferentes corretoras; filtros mudam o recorte exibido, não a origem dos dados.",
        "Compare profundidade BID e ASK, spread e desequilíbrio. Concentração grande pode ser uma região de atenção, mas a ordem pode ser alterada ou cancelada antes de executar.",
        "Observe uma concentração próxima ao preço, acompanhe se permanece e compare com o fluxo agressor. Se a concentração for consumida por negócios executados, a leitura é diferente de simplesmente desaparecer.",
        "Exemplo hipotético: uma parede de compra permanece no mesmo preço e recebe negócios vendedores, mas o preço não perde o nível. Verifique prints e reposição antes de chamar isso de absorção.",
        "Tratar parede como suporte/resistência garantidos; confundir ordem exibida com volume executado; ignorar corretora, validade, latência e cancelamentos; interpretar spoofing como intenção comprovada.",
        "Localize a liquidez, confira persistência e atualizações, compare com prints e reação do preço. Só considere execução quando houver evidência de negócios compatíveis."),
    "FOOTPRINT" to guide("Footprint", "Volume agressor por faixa de preço.",
        "O Footprint distribui negócios executados por preço e separa volume agressor comprador e vendedor dentro de cada faixa.",
        "Negócios são agrupados por nível de preço e janela. Delta é a diferença entre volume agressor comprador e vendedor no recorte escolhido.",
        "Delta positivo indica mais volume executado por compradores agressivos; negativo indica mais volume executado por vendedores agressivos. Compare o delta com o deslocamento real do preço.",
        "Use junto do livro e do histórico de paredes: agressão que não desloca preço pode sugerir absorção, mas precisa ser confirmada pela sequência de negócios e manutenção do nível.",
        "Exemplo hipotético: o delta vendedor fica negativo, mas o preço para de cair em uma faixa. Compare o volume executado nessa faixa e a permanência do nível no livro.",
        "Um candle com delta positivo não garante alta; janela curta pode distorcer leitura; volume de diferentes corretoras pode ter cobertura e classificação diferentes.",
        "Leia primeiro preço e volume, depois delta por nível, procure persistência e confirme com resposta do preço. Evite transformar uma única impressão em sinal."),
    "LIQUIDITY WALLS" to guide("Paredes de liquidez", "Concentrações e persistência das ordens no livro.",
        "Paredes são concentrações de ordens limitadas de tamanho relevante no livro observado.",
        "O módulo rastreia níveis e mudanças: novas paredes, aumento, redução, desaparecimento e possíveis absorções, de acordo com os dados disponíveis.",
        "Persistência e repetidas reposições podem merecer atenção. Desaparecer não prova execução; pode ser cancelamento, alteração de preço ou perda de visibilidade no feed.",
        "Observe o nível, tempo de permanência, tamanho relativo e distância do preço. Cruze com o agressor: negócios que atingem o nível e o preço não atravessa podem indicar absorção.",
        "Exemplo hipotético: uma parede de venda cresce, permanece e recebe compras agressoras sem o preço avançar. Confira se houve volume executado e se a parede continuou presente.",
        "Uma parede grande pode ser retirada antes do toque. Só classifique execução quando houver negócios compatíveis e confirmação no histórico; não infira intenção de um participante.",
        "Acompanhe tamanho, duração, alterações e prints executados. Separe ordem exibida, ordem retirada e absorção corroborada."),
    "LIQUIDITY HISTORY" to guide("Histórico de paredes", "Como as concentrações evoluíram ao longo do tempo.",
        "O histórico registra o ciclo de vida das paredes monitoradas, permitindo comparar aparecimento, persistência, alteração e desaparecimento.",
        "Os eventos são gravados pelo terminal a partir das mudanças observadas nos livros conectados. O histórico depende da cobertura e do período em que o aplicativo esteve ligado.",
        "Uma parede que persiste e é atingida repetidamente é diferente de uma que aparece por pouco tempo e some. O registro não garante que todas as ordens existentes no mercado foram capturadas.",
        "Compare o nível histórico com preço, fluxo agressor e volume executado no mesmo intervalo. Procure sequência temporal, não apenas coincidência de níveis.",
        "Exemplo hipotético: a parede aparece, aumenta, diminui e some. Consulte o registro de trades naquele horário para distinguir possível execução de cancelamento.",
        "Confundir desaparecimento com execução; comparar períodos sem considerar que o aplicativo pode ter ficado offline; supor que o histórico representa todo o mercado.",
        "Use o histórico para contextualizar o presente: quando surgiu, por quanto tempo permaneceu, como mudou e quais negócios ocorreram no nível."),
    "MAGNET ZONES" to guide("Zonas ímã", "Mapa estimado de regiões de interesse de liquidez.",
        "As zonas ímã são regiões estimadas pelo modelo a partir de dados observados. Não são ordens garantidas nem preços exatos de futuras liquidações.",
        "O mapa projeta áreas de interesse usando a lógica implementada no módulo e os dados recebidos. A estimativa muda quando preço, liquidez e sinais mudam.",
        "Intensidade e distância ajudam a priorizar observação. Uma zona estimada não significa que o preço será atraído até ela.",
        "Use a zona como contexto: acompanhe aproximação, mudança de intensidade, reação do livro e agressão. Confirme com negócios e comportamento do preço.",
        "Exemplo hipotético: o preço se aproxima de uma zona estimada, mas a agressão enfraquece e a zona muda de intensidade. Atualize a hipótese em vez de presumir que o preço precisa alcançá-la.",
        "Tratar a zona como alvo certo, assumir que ela representa uma posição identificada ou ignorar alterações e ausência de dados.",
        "Considere a zona uma hipótese visual. Observe aproximação e reação, valide com dados independentes e abandone a hipótese quando perder suporte observável."),
    "LONG & SHORT FLOW" to guide("Fluxo Long e Short", "Agressão, delta, CVD e desequilíbrio comprador/vendedor.",
        "O fluxo acompanha negócios executados e estima qual lado tomou a iniciativa: compradores agressivos ou vendedores agressivos.",
        "O motor classifica negócios recebidos, agrega volume por janela e calcula métricas como delta e CVD. Cobertura varia por corretora e mercado.",
        "Delta positivo sinaliza agressão compradora no período; negativo, agressão vendedora. CVD acumulado mostra o saldo das agressões, não posições líquidas de todos os participantes.",
        "Compare fluxo com preço, livro e liquidações. Agressão alta sem progresso do preço pode indicar contraparte absorvendo; divergências precisam de confirmação.",
        "Exemplo hipotético: delta comprador sobe por várias janelas, mas o preço permanece lateral. Procure oferta passiva sendo atingida e veja se o desequilíbrio persiste.",
        "Confundir agressão com abertura de Long/Short; inferir identidade de players; comparar volumes de fontes diferentes sem normalização; usar janela muito curta isoladamente.",
        "Observe volume e delta, compare com deslocamento do preço, cheque absorção e confirme se o comportamento persiste em mais de uma janela."),
    "MARKET FLOW CORRELATION" to guide("Correlação de fluxo", "Relação entre preço, CVD, open interest e liquidações.",
        "O painel compara séries de mercado para encontrar movimentos que ocorreram juntos no mesmo intervalo.",
        "As séries são alinhadas por horário e janela. Correlação só é calculada quando há observações suficientes e os ativos negociaram no recorte.",
        "Correlação positiva indica movimentos alinhados; negativa, movimentos opostos. Ela não explica causa, não prevê direção e pode mudar entre janelas.",
        "Use como contexto para formular hipóteses e volte aos módulos de preço, fluxo, OI e liquidações para conferir a sequência temporal.",
        "Exemplo hipotético: BTC e Nasdaq sobem juntos numa janela, mas se separam na seguinte. A correlação passada não explica a divergência; inspecione dados, horário e notícia relevante.",
        "Confundir correlação com causalidade; interpretar amostra pequena; comparar séries com horários desalinhados ou mercados fechados.",
        "Confira tamanho da amostra, janela e dados ausentes. Trate a correlação como descrição do passado, depois procure evidência independente."),
    "LARGE TRADES" to guide("Grandes negócios", "Execuções de tamanho elevado e sequências.",
        "O painel destaca negócios executados que atingem critérios de tamanho e organização definidos pelo motor.",
        "Trades recebidos dos feeds são filtrados e agregados por preço, horário, lado agressor e fonte. O limite de destaque depende dos parâmetros do módulo.",
        "Observe tamanho, sequência, concentração por preço e reação do mercado. Uma execução isolada não mostra a estratégia nem a identidade de quem negociou.",
        "Compare prints com mudança do preço, delta, livro e eventual absorção. Uma sequência que atravessa níveis difere de uma série absorvida sem avanço.",
        "Exemplo hipotético: várias execuções grandes de compra ocorrem no mesmo nível, mas a cotação não avança. Confira se existe oferta sendo absorvida antes de interpretar a sequência.",
        "Chamar todo negócio grande de baleia; somar eventos de fontes sem checar duplicidade; presumir que um único print representa posição líquida.",
        "Valide fonte, horário, lado e sequência. Procure impacto no preço e confirmação em outros módulos antes de tirar conclusões."),
    "LIQUIDATION RADAR" to guide("Radar de liquidações", "Eventos de encerramento forçado reportados pelas corretoras.",
        "O radar agrega eventos de liquidação informados pelas fontes conectadas. A cobertura é parcial e não representa todas as posições do mercado.",
        "Feeds de corretoras publicam eventos com preço, quantidade e lado quando disponíveis. O motor agrega os eventos e estima concentração por região e janela.",
        "Liquidações Long ocorrem quando posições compradas são encerradas; Short quando posições vendidas são encerradas. Picos podem acompanhar movimentos rápidos e cascatas.",
        "Cruze liquidações com preço, volume, agressão e OI. Procure se o evento acelerou o movimento ou ocorreu depois de uma ruptura; não suponha que liquidações isoladas iniciaram a tendência.",
        "Exemplo hipotético: o preço cai junto com pico de LONG liquidados. Verifique se o volume e a venda agressora aumentaram antes ou depois do evento.",
        "Achar que o ranking contém todas as corretoras; confundir estimativa de zona com evento real; assumir que o lado liquidado determina a próxima direção.",
        "Identifique lado e volume, confirme fonte e janela, compare com movimento do preço e fluxo. Trate o dado como parcial."),
    "ETFs" to guide("Fluxo de ETFs", "Entradas e saídas divulgadas pelos fundos negociados em bolsa.",
        "O módulo apresenta fluxos diários publicados por provedores de dados para ETFs spot de Bitcoin.",
        "Os valores são coletados por fundo e data de referência. A publicação pode ocorrer depois do pregão e não representa fluxo intradiário em tempo real.",
        "Entradas líquidas indicam criação líquida de exposição via os fundos; saídas, resgates líquidos no período. Revise data e unidade antes de comparar.",
        "Compare sequência de dias, tamanho relativo e reação do preço. Use junto de volume spot, derivativos e contexto macro; um dia isolado não explica o mercado.",
        "Exemplo hipotético: há entradas líquidas em ETFs por dois dias, mas o preço cai. Compare o período de referência, derivativos e condições macro antes de concluir que o fluxo foi ignorado.",
        "Confundir horário de publicação com horário de negociação; interpretar entradas como compra imediata no preço corrente; somar fontes com metodologias diferentes.",
        "Confira data, fundo e fluxo líquido, observe sequência e compare com preço e volume. Lembre que o dado é diário e pode ser defasado."),
    "ALERTAS" to guide("Alertas", "Condições monitoradas e notificações do terminal.",
        "Alertas avisam quando uma regra configurada ou evento detectado atinge determinada condição.",
        "O motor monitora atualizações de dados e dispara notificações de acordo com os limites e opções selecionados. Disponibilidade depende das fontes e permissões do aparelho.",
        "Leia sempre o texto do alerta, o horário, a fonte e a condição que foi atingida. O alerta é aviso para investigar, não ordem nem recomendação.",
        "Ao receber um alerta, abra o módulo correspondente, confirme a qualidade e atualidade dos dados e compare com outros sinais antes de agir.",
        "Exemplo hipotético: um alerta de liquidez dispara enquanto a corretora está ressincronizando. Confirme primeiro o estado do feed e a validade do livro.",
        "Operar automaticamente com base em notificação; ignorar alertas atrasados, duplicados ou sem fonte; configurar limites sem compreender a unidade.",
        "Use alertas como fila de atenção. Confirme os dados no painel e faça sua própria avaliação de risco; o app não envia ordens."),
    "STATUS" to guide("Status e conexões", "Saúde dos feeds, sincronização, latência e erros.",
        "A tela Status mostra como o terminal está recebendo e processando dados de cada fonte conectada.",
        "Cada feed possui estados de conexão, sincronização do livro, sequência, horário de atualização e mensagens de diagnóstico.",
        "Ao vivo indica fluxo ativo; conectando ou ressincronizando indica que o livro ainda pode não estar pronto; fora do ar indica ausência de conexão. Consulte o detalhe de cada fonte.",
        "Antes de confiar em uma leitura, confirme que as principais fontes estão ao vivo, os livros são válidos e a latência é aceitável para o uso pretendido.",
        "Exemplo hipotético: uma exchange aparece fora do ar e outra continua ao vivo. A leitura consolidada pode estar incompleta; confira quais fontes permanecem válidas.",
        "Confundir aplicativo aberto com dados atualizados; misturar latência da rede com horário do evento; tratar status amarelo/vermelho como movimento de mercado.",
        "Cheque estado, validade, última atualização e causa do erro. Se os dados estiverem incompletos, não use a leitura como confirmação."),
    "MACRO" to guide("Radar Macro", "Juros, inflação, dólar, liquidez, notícias, calendário e confluência.",
        "O Radar Macro reúne indicadores de economia global, principalmente dos EUA, e os relaciona com o ambiente de risco para o Bitcoin. O score é um resumo do modelo, não uma previsão de preço.",
        "Os indicadores vêm de fontes identificadas na página Fontes. Séries têm frequências diferentes: algumas intradiárias, outras diárias, semanais ou mensais. Confira sempre a data de referência.",
        "Observe juros nominais e reais, DXY, inflação, emprego, liquidez e volatilidade. Compare resultado divulgado com consenso e anterior; uma surpresa pode já estar precificada.",
        "Leia score e confiança, veja quais fatores têm dados válidos, confira o calendário e abra a fonte das notícias. Depois cruze cenário macro com fluxo, preço, liquidações e liquidez.",
        "Exemplo hipotético: o CPI sai abaixo do consenso, mas os yields sobem e o BTC cai. A reação mostra que o resultado isolado não basta; verifique revisões e o que já estava precificado.",
        "Confundir score com probabilidade, correlação com causalidade, manchete com matéria confirmada ou direção média com efeito garantido. RSS pode ter falso positivo e dados econômicos são defasados.",
        "Confira atualidade, confiança e fontes; identifique o fator que mudou; formule uma hipótese e procure confirmação no preço e fluxo. Se os sinais divergem, reduza a convicção."),
)

@Composable
internal fun LearningSheet(currentTab: String, onClose: () -> Unit) {
    val content = LEARNING_GUIDES[currentTab] ?: LEARNING_GUIDES["ORDERFLOW"]!!
    val stateKey = "guide.$currentTab"
    var chapter by remember(currentTab) { mutableIntStateOf(SettingsStore.i("$stateKey.chapter", 0).coerceIn(0, content.sections.lastIndex)) }
    var completed by remember(currentTab) { mutableStateOf(SettingsStore.b("$stateKey.done", false)) }
    val section = content.sections[chapter]
    Box(Modifier.fillMaxSize().background(Q.Bg.copy(alpha = 0.66f))
        .clickable(remember { MutableInteractionSource() }, null, onClick = onClose)) {
        Column(
            (if (compact) Modifier.fillMaxSize() else Modifier.width(520.dp).fillMaxHeight())
                .align(if (compact) Alignment.Center else Alignment.CenterEnd)
                .background(Q.Panel).border(1.dp, Q.Line)
                .clickable(remember { MutableInteractionSource() }, null) {}
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T("GUIA DO MÓDULO", Q.Accent, 10, bold = true)
                    T(content.title, Q.Text, 17, bold = true, wrap = true)
                }
                OutlineButton("Fechar", onClick = onClose)
            }
            T(content.subtitle, Q.Muted, 11, wrap = true, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                T("Capítulo ${chapter + 1} de ${content.sections.size}", Q.Muted, 11, modifier = Modifier.weight(1f))
                T(if (completed) "Concluído ✓" else "Em andamento", if (completed) Q.Buy else Q.Muted, 11)
            }
            Box(Modifier.fillMaxWidth().height(3.dp).background(Q.Line).padding(top = 0.dp)) {
                Box(Modifier.fillMaxWidth((chapter + 1f) / content.sections.size).height(3.dp).background(Q.Accent))
            }
            Column(Modifier.weight(1f, fill = true).fillMaxWidth().padding(top = 12.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T(section.title, Q.Text, 15, bold = true, wrap = true)
                T(section.body, Q.Text, 13, wrap = true)
                Spacer(Modifier.height(6.dp))
                T("Este conteúdo é educativo. As leituras dependem da cobertura, qualidade e atualização das fontes e não garantem movimentos de preço.", Q.Muted, 10, wrap = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlineButton("Anterior", enabled = chapter > 0) {
                    chapter = (chapter - 1).coerceAtLeast(0); SettingsStore.put("$stateKey.chapter", chapter)
                }
                OutlineButton(if (chapter == content.sections.lastIndex) "Revisar início" else "Próximo") {
                    chapter = if (chapter == content.sections.lastIndex) 0 else chapter + 1
                    SettingsStore.put("$stateKey.chapter", chapter)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
                OutlineButton(if (completed) "Desmarcar conclusão" else "Marcar como concluído") {
                    completed = !completed; SettingsStore.put("$stateKey.done", completed)
                }
            }
        }
    }
}

[executed on device: Mateus-Pedro (35582f1b-200c-4dc9-aaee-1ba0f976d1da)]