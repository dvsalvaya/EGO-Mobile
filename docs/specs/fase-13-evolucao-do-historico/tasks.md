# Decomposição de tarefas — Fase 13 · Evolução do Histórico

Executar em ordem após autorização de implementação. Marcar cada tarefa ao atender sua verificação.

## Cálculos de domínio e testes

- [x] **TASK-01 · Consolidar previsões e conclusões por dia e categoria** (RF-02, RF-03, RF-04). Adaptar calendários e fontes locais às datas civis e calcular o total diário. Provar 2/3 com avulso, 1/1 só com avulso, 0/1 planejado, dia sem base, hábito flexível, tarefa atrasada, duplicatas e conversão de fuso.
- [x] **TASK-02 · Calcular sequência e recorde** (RF-04, RF-05). Testar dias intercalados sem base, dia encerrado abaixo da meta, hoje em aberto, igualdade exata com a meta e recálculo retroativo.
- [x] **TASK-03 · Montar séries, médias e comparativos** (RF-06, RF-07). Cobrir os quatro intervalos, data inicial de Tudo, denominadores diários diferentes, blocos vazios ou parciais, janela anterior e 29 de fevereiro.
- [x] **TASK-04 · Calcular cards e percentuais por categoria** (RF-10, RF-11). Verificar dias na meta, totais de conclusões e duração, diferenças nas respectivas unidades, sessões com horário final coincidente e as quatro barras com base zero, execução zero e avulsas.

## Preferência, ViewModel e estado

- [x] **TASK-05 · Persistir a meta local** (RF-05). Integrar DataStore. Verificar valor inicial de 80%, escrita, leitura após recriar o consumidor e emissão do valor atualizado.
- [x] **TASK-06 · Compor o estado reativo do Histórico** (RF-01, RF-04–RF-07, RF-10–RF-13). Integrar data, preferência, intervalo, agregados e Registro. Testar abertura em Semana, virada local, troca de período, filtro restrito à lista, correção de hábito e distinção entre carregamento, erro e vazios.

## Componentes de UI

- [x] **TASK-07 · Construir cabeçalho, seletor e gráfico** (RF-01, RF-05–RF-09). Ligar voltar e edição da meta. Conferir a 390 dp largura integral, cabeçalho a 16 dp, onze linhas, rótulos a 6 dp, curva limitada, preenchimento plano, meta fora de uma dezena e destaque acessível do ponto atual.
- [x] **TASK-08 · Montar os cards e as barras** (RF-10, RF-11). Renderizar quatro cards e quatro categorias nos períodos com dados. Conferir unidades, recorde, variações, ausência de base e leitura dos valores com fonte mono.
- [x] **TASK-09 · Integrar o Registro como último bloco** (RF-01, RF-12). Reaproveitar chips, grupos e diálogo. Verificar por teste de UI que filtrar mantém as métricas e que abrir e corrigir uma ocorrência atualiza a lista e os indicadores.

## Estado vazio e aceite

- [x] **TASK-10 · Entregar o vazio e validar as cinco telas** (RF-01, RF-08, RF-09, RF-12, RF-13). Verificar grade e meta sem curva, mensagem e navegação para Hábitos. Exercitar intervalo vazio e filtro sem resultados. Comparar as cinco previews a 390 dp com as referências e executar as suítes do plano. Conferir AC-01 a AC-05 antes de encerrar a implementação.
