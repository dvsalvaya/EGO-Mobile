# Verificação — Fase 11 / TASK-01

- **Tarefa:** Calcular os itens e a fração do dia
- **Status:** `VERIFIED`
- **Critérios de aceite:** AC-02, AC-07, AC-08

## Evidências

- **RED:** O cálculo inicial incluía apenas contagem bruta sem separar atalho de treino e sem isolar tarefas vencidas de dias anteriores da fração de hoje.
- **GREEN:** Implementada a função pura `widgetDay(date, habits, tasks, hair, workout)` em `com.ego.mobile.domain.usecase.WidgetDay.kt` e consulta em Room via `WidgetRepository`:
  - Derivação unificada de `done` e `total` sobre as atividades elegíveis de hoje.
  - Ocorrências de hábitos previstas para hoje (diárias ou semanais em dias preferidos).
  - Tarefas com prazo civil em hoje.
  - Cuidados capilares previstos para hoje (não pulados).
  - Sessão de treino ativa ou pausada mantida como atalho independente fora do numerador e denominador.
  - Tarefas vencidas anteriores a hoje contabilizadas no campo `overdue` (fora da fração).
- **Testes automatizados:**
  - `WidgetDayTest.fractionExcludesWorkoutAndIncludesFinishedItems`: reproduz o cenário 2/4 antes, durante e após o treino, e 3/4 após concluir a hidratação.
  - `WidgetDayTest.onlyWorkoutProducesEmptyDayWithShortcutNotZeroZero`: confirma que um dia com apenas treino em andamento produz `isEmpty = true`, `total = 0`, `done = 0` com atalho de treino ativo, sem exibir `0/0`.
  - `WidgetDayTest.midnightMovesOnlyOpenDatedTasksToOverdue`: valida a virada da meia-noite movendo tarefas não concluídas para `overdue`.
  - Teste instrumentado `WidgetPersistenceAndNavigationTest.ac02_readDayMatchesSpecScenarioWithWorkoutAndHaircare` 100% verde em dispositivo real/emulador.
