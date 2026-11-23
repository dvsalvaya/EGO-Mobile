# Verificação — Fase 11 / TASK-02

- **Tarefa:** Ordenar a lista e selecionar a próxima atividade
- **Status:** `VERIFIED`
- **Critérios de aceite:** AC-01, AC-03, AC-08

## Evidências

- **RED:** Itens eram adicionados na ordem de iteração sem priorizar horários explícitos ou a decisão de produto Q2.
- **GREEN:** Ordenação estrita implementada em `WidgetDay.kt`:
  1. Pendentes antes de concluídos (`completed == false` antes de `completed == true`).
  2. Pendentes com horário explícito ordenados do mais cedo ao mais tarde (`time` ascendente).
  3. Pendentes sem horário agrupados e desempatados pela ordem Q2:
     - Grupo 1: Tarefas
     - Grupo 2: Hábitos
     - Grupo 3: Cuidados capilares
     - Dentro de cada grupo, ordem estável da origem (`orderIndex`).
  4. Concluídos posicionados ao final, mantendo a mesma ordem relativa.
  5. `next`: seleciona o primeiro item pendente da lista ordenada.
  6. `highlight`: no widget 4×2, prioriza "Continuar treino" durante sessão ativa ou pausada; retorna para `next` imediatamente após o término do treino.
- **Testes automatizados:**
  - `WidgetDayTest.sortingOrderFollowsQ2Decision`: valida tarefas com horário explícito (09:00 e 14:00) vindo antes dos itens sem hora, seguidos por Tarefas, Hábitos e Cabelo.
  - `WidgetDayTest.highlightPrioritizesActiveOrPausedWorkoutThenNextCountedActivity`: confirma "Continuar treino" com prioridade enquanto ativo/pausado, e retorno ao próximo item contado após encerramento da sessão.
  - `WidgetDayTest.completedItemsPlacedAfterPendingInSameOrder`: valida posicionamento dos concluídos ao final com a mesma ordem relativa.
