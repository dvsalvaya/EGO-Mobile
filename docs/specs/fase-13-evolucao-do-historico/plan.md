# Plano técnico — Fase 13 · Evolução do Histórico

## 1. Ponto de partida

Os caminhos Kotlin abaixo partem de `app/src/main/java/com/ego/mobile/`.

| Área | Uso na fase |
|---|---|
| `domain/usecase/GetConsolidatedHistoryUseCase.kt`, `HabitHistory.kt` e `domain/model/HistoryItem.kt` | Alimentam o Registro. `HabitPeriod` está em `HistoryItem.kt`. Uma linha pode representar uma semana inteira de hábito ou um dia perdido. Contar linhas da lista como conclusões distorceria os indicadores. |
| `domain/model/ConsistencyEvent.kt`, `WeeklyConsistency.kt` e `domain/usecase/WeeklyConsistencyAggregator.kt` | Reaproveitar identidade, categoria e data civil da conclusão quando compatíveis. O agregado semanal existente mede contagem e intensidade nos últimos sete dias. Preservar seu contrato para os consumidores existentes. |
| `domain/model/HabitCalendar.kt`, `Task.kt`, `WorkoutSession.kt`, `WorkoutTemplate.kt` e `HaircareOccurrence.kt` | Calendário de hábito, prazo de tarefa, sessão de treino e data agendada de cabelo fornecem insumos distintos. Um modelo de treino reutilizável não cria previsão por si só. |
| `feature/history/HistoryViewModel.kt`, `HistoryUiState.kt` e `HistoryScreen.kt` | Evoluir o estado que já observa registros, filtro, duração e correções. A tela já possui voltar, agrupamento e diálogo de hábito. |
| `feature/history/components/HistoryFilterChips.kt` e `HistoryTimelineItem.kt` | Manter filtros, apresentação dos itens e acesso à correção. |
| `core/ui/theme/Color.kt`, `Typography.kt` e `app/navigation/AppNavigation.kt` | Usar cores do tema e Inter, aplicar `FontFamily.Monospace` aos números e ligar o CTA ao destino Hábitos existente. |

## 2. Cálculos e dados

1. Construir a entrada diária a partir dos repositórios locais, incluindo pendências e datas planejadas. Para hábitos, usar vigência e frequência do calendário na data consultada. Para cabelo, observar a agenda efetiva. Para treinos, usar previsão somente quando houver uma ocorrência datada na fonte. Confirmar a associação entre o compromisso e sua conclusão pela identidade da ocorrência na origem. Evitar junções por título ou horário.
2. Implementar funções puras e independentes de Compose, Room e relógio global. A primeira recebe previsões e execuções e produz contagens por data e categoria, incluindo datas planejadas sem conclusão. A segunda percorre os dias em ordem com meta e hoje explícitos e devolve sequência e recorde. A terceira delimita janelas e agrupa pontos, incluindo blocos sem dados. A quarta calcula diferenças entre períodos comparáveis. Conservar a precisão até formatar o valor; comparar a meta com a fração original.
3. Usar `Clock` e `ZoneId` injetáveis no Histórico. O código atual usa `habitZone` fixo em São Paulo em partes do calendário e da apresentação. Preservar datas civis já gravadas e converter instantes de execução ou vencimento segundo a semântica da origem. Auditar particularmente vencimentos sem hora armazenados como instante e correções de dias passados. O adaptador do Histórico deve alimentar cálculos, rótulos e filtros com a mesma data civil e renovar hoje à meia-noite local e na retomada após mudança de fuso.
4. Somar a duração real de cada sessão finalizada por identidade, antes de formatar horas e minutos. O mapa atual por horário final serve à apresentação de linhas e descarta colisões ambíguas. Duas sessões que terminam no mesmo instante ainda contribuem para o card.
5. Calcular a comparação anual entre 1º de janeiro e a data equivalente do ano anterior, limitando o fim ao último dia válido daquele mês em ano não bissexto. Em cada intervalo agregar separadamente totais e médias. Uma base sem percentual permite exibir “—” no delta do gráfico. Em Tudo, omitir os comparativos.

## 3. Persistência, estado e interface

- Expor um fluxo da meta via Preferences DataStore com valor inicial 80 e gravação pelo controle do cabeçalho. Incluir a dependência AndroidX no catálogo e no módulo se necessária. Recalcular a partir dos fatos originais após cada mudança.
- Combinar período, data local, fontes do domínio e meta no ViewModel. Derivar a lista por intervalo antes de aplicar o chip. Preservar o agrupamento e a chave de abertura de `HabitPeriod`; os indicadores usam as ocorrências individuais. Diferenciar carregamento, erro, vazio global, ausência no intervalo e filtro sem resultados.
- Usar uma lista vertical com cabeçalho, seletor e blocos em ordem. Aplicar o recuo nos blocos e no cabeçalho interno do gráfico. O item que contém o Canvas ocupa a largura disponível da tela inteira.
- Mapear 0–100 à altura útil do Canvas. Desenhar grade de borda a borda, área uniforme e curva com `Path.cubicTo`, pontos, meta tracejada e rótulos. Reservar espaço para os textos sem encurtar a grade. Limitar os controles da curva ao intervalo dos pontos vizinhos. Bloco sem dias válidos conserva sua posição no eixo, sem ponto fictício ou interpolação pelo vazio. Com um único ponto, desenhar o marcador. Dar nome acessível à meta editável e expor período, valor e média em texto.
- Exibir cards e barras a partir do estado agregado. Reaproveitar o Registro atual e suas ações. Na variante vazia, usar o destino Hábitos da navegação existente.

## 4. Ordem e verificação

Seguir a ordem de `tasks.md`. Usar fixtures determinísticas para previsão, execução avulsa, atraso, duplicatas, virada do dia em fuso diferente de São Paulo, ano bissexto, meta exata, períodos parciais e sessão com horário final coincidente. Nos testes do ViewModel, verificar atualização por período, filtro, correção, gravação da meta e os três estados de ausência de dados.

Rodar `.\gradlew.bat :app:testDebugUnitTest`. Com dispositivo ou emulador, rodar `.\gradlew.bat :app:connectedDebugAndroidTest` para validar chips, correção, abertura de Hábitos e regressões de navegação. Comparar cinco previews de 390 dp com os PNGs de referência, incluindo contraste, limites laterais, rótulos, halo e CTA. A verificação visual usa previews; a fase dispensa infraestrutura nova de snapshots.
