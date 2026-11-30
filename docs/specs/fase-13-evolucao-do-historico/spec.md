# Fase 13 — Evolução do Histórico

**Status** Implementada e verificada em 30/11/2026.

## 1. Problema e objetivo

O Registro permite consultar atividades e corrigir hábitos. A nova tela deve também responder quanto do dia a pessoa cumpriu, como sua consistência evoluiu e em quais categorias atingiu o que se propôs a fazer. O Registro continua acessível no fim da mesma tela.

## 2. Escopo e referências

Referências locais em `dev/exemples/` — `EGO Mobile — Histórico versões.html` e `EGO Mobile — Histórico versões-png.zip`. O ZIP contém Semana, Mês, Ano, Tudo e Estado vazio, desenhados para 390 dp. Os valores são ilustrativos. Os quatro períodos seguem os mesmos indicadores definidos abaixo, inclusive quando o mockup troca o primeiro card por melhor mês ou recorde.

A fase cobre o Histórico, a preferência de meta e a navegação do estado vazio. Agendamento novo de treinos, alterações na Home ou nos widgets e uma biblioteca de gráficos ficam fora do escopo.

## 3. Requisitos funcionais

| ID | Comportamento |
|---|---|
| RF-01 | Abrir em Semana. Exibir voltar e “Histórico”, seletor Semana/Mês/Ano/Tudo e, nesta ordem, “01 · Evolução”, “02 · Resumo”, “03 · Categorias” e “04 · Registro”. O período seleciona os dados de toda a tela. |
| RF-02 | Para cada dia civil até hoje, contar compromissos previstos e conclusões únicas. O total do dia é o número de previstos mais as conclusões sem previsão correspondente naquele dia. O percentual é 100 × conclusões ÷ total. Total zero produz ausência de dado. Um compromisso sem execução produz 0% quando é o único do dia. |
| RF-03 | Considerar hábitos agendados, tarefas com vencimento e ocorrências de treino ou cabelo com planejamento datado. Hábitos com meta semanal flexível não geram obrigação nos dias preferidos. Execuções flexíveis, tarefas sem prazo e sessões ou cuidados avulsos entram quando realizados. Uma conclusão atrasada preserva o compromisso no dia do prazo e conta como execução avulsa no dia em que ocorreu. |
| RF-04 | Usar o dia civil do aparelho, com virada à meia-noite local. Um dia válido que atinge a meta soma um à sequência. Um dia encerrado abaixo da meta quebra a sequência. Hoje abaixo da meta conserva a sequência até encerrar. Um dia sem previsão nem execução mantém a sequência sem incrementá-la. O recorde é a maior sequência de todo o histórico. |
| RF-05 | Meta inicial de 80%. Tocar no valor da meta no cabeçalho permite ajustar e salvar o percentual em DataStore. A meta escolhida vale retroativamente para dias na meta, sequência, recorde e linha do gráfico. |
| RF-06 | Semana cobre hoje e os seis dias anteriores, um ponto por dia válido. Mês cobre 28 dias até hoje, em quatro blocos consecutivos de sete dias. Ano começa em 1º de janeiro e Tudo começa na primeira previsão ou execução conhecida até hoje. Ano e Tudo têm um ponto por mês civil. Cada ponto agregado é a média aritmética dos percentuais diários válidos do bloco. |
| RF-07 | O número grande mostra o ponto atual, inclusive se o bloco estiver incompleto. Sem dado para o ponto atual, mostrar “—”. A média do cabeçalho atribui peso igual a cada dia válido do período. O comparativo do gráfico é a diferença em pontos percentuais entre as médias. Semana e Mês comparam com a janela imediatamente anterior, de igual duração. Ano compara com o mesmo trecho do ano anterior. Tudo omite a variação. Uma base sem dias válidos não gera variação percentual. |
| RF-08 | Cartão do gráfico com 100% da largura da tela, margens e padding laterais externos de 0 dp, cantos retos e bordas finas apenas no topo e na base. Cabeçalho com recuo lateral de 16 dp. Fundo plano, menta como único acento, números mono e textos em Inter. Linha Bézier suave com pontos e área menta translúcida uniforme. O ponto de hoje ou do bloco atual é maior, preenchido e com halo discreto. Sem gradientes nem brilho. |
| RF-09 | Eixo Y de 0 a 100, com onze linhas horizontais de largura integral, discretas, e base de 0 um pouco mais firme. Rótulos à direita, a 6 dp da borda, com contraste mínimo de 4,5:1 (referência #8A8A91 sobre #141416). Sobrepor linha tracejada e rótulo menta no percentual exato da meta, inclusive entre marcas. Evitar sobreposição de rótulos. |
| RF-10 | Quatro cards em todos os períodos. Sequência atual com recorde histórico; dias na meta sobre dias válidos; atividades concluídas; tempo total de treino concluído. Sequência e recorde independem do seletor. Nos três indicadores de período, apresentar diferenças em dias, atividades e duração conforme RF-07. |
| RF-11 | Exibir barras finas de Hábitos, Tarefas, Treinos e Cabelo. Cada percentual é a soma de conclusões da categoria dividida pela soma do total dessa categoria no período, segundo RF-02. Categoria com compromissos e nenhuma conclusão mostra 0%; categoria sem base mostra “—”. |
| RF-12 | Manter os chips existentes, a lista em ordem decrescente agrupada por dia e a consulta e correção de períodos de hábitos. O chip afeta somente o Registro. Corrigir uma ocorrência atualiza também os indicadores correspondentes. |
| RF-13 | No vazio global, manter seletor e gráfico com grade e meta, sem pontos nem área. Seguir o mockup vazio para o resumo reduzido, exibir “Sua sequência começa com a primeira atividade” e o botão “Ir para hábitos”, que abre Hábitos. Se houver previsão passada ou de hoje, a tela já tem dados de consistência mesmo sem conclusões. Um intervalo vazio com histórico fora dele recebe mensagem contextual. Um chip sem resultados permite limpar o filtro no Registro. |

## 4. Critérios de aceite

- **AC-01 · Contagem** Dois hábitos previstos, um cumprido e um treino avulso resultam em 2/3 (67% na tela), duas atividades concluídas e a duração do treino. Somente um avulso produz 1/1. Um item previsto e cumprido conta uma vez. Uma tarefa de segunda feita terça produz 0/1 na segunda e 1/1 na terça, com uma única conclusão no Registro.
- **AC-02 · Sequência e meta** Segunda e quarta na meta com terça sem dados formam dois dias. Hoje abaixo da meta preserva essa sequência até a virada local. Alterar 80% para 70% inclui historicamente um dia de 75% e o ajuste persiste ao reabrir o app.
- **AC-03 · Agregações** Conferir limites e comparação dos quatro períodos, incluindo bloco parcial, ausência de base e média geral calculada pelos dias individuais. Um dia com 1/1 e outro com 1/3 têm média de aproximadamente 67%, mesmo que o total das duas frações seja 2/4.
- **AC-04 · Apresentação** Conferir as cinco telas a 390 dp, ordem das seções, largura integral do cartão, grade, meta ajustável, destaque do ponto atual, cards, barras e legibilidade dos rótulos. Os valores exibidos devem corresponder aos dados da verificação.
- **AC-05 · Registro e navegação** Trocar período atualiza registro e métricas. Trocar chip preserva as métricas. Abrir e corrigir um hábito atualiza o registro e os totais. Verificar separadamente vazio global com navegação para Hábitos, intervalo vazio e filtro sem resultados.
