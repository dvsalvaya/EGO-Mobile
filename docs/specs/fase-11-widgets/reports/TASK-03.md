# Verificação — Fase 11 / TASK-03

- **Tarefa:** Abrir o destino correto a partir do launcher
- **Status:** `VERIFIED`
- **Critérios de aceite:** AC-03, AC-05, AC-06, AC-07

## Evidências

- **RED:** O app abria apenas na tela inicial padrão sem processar rotas externas dos widgets ou perdia o destino em inicializações a frio.
- **GREEN:**
  - `WidgetRoute` e `WidgetRequest` mapeiam destinos: `HOME`, `HABIT`, `TASK`, `NEW_TASK`, `OVERDUE`, `HAIR`, `WORKOUT`.
  - `MainActivity` recebe e repassa `WidgetRequest` via `pendingState`, tratando tanto inicialização a frio (`onCreate`) quanto a quente (`onNewIntent`) com `launchMode="singleTask"`.
  - `AppNavigation` consome o evento de navegação uma única vez (`consumed()`).
  - `TasksScreen` abre o formulário de criação em `NEW_TASK`, foca nas atrasadas em `OVERDUE` e abre os detalhes da tarefa específica pelo ID validado.
  - `HabitsScreen` abre o detalhe do hábito pelo ID validado.
  - `HaircareScreen` abre a ocorrência de cuidado com opções "Registrar execução", "Reagendar" e "Fechar".
  - `WorkoutScreen` reabre a sessão mantendo o estado pausado.
- **Testes automatizados:**
  - `WidgetPersistenceAndNavigationTest.ac05_haircareRescheduleAndConfirmation`: valida reagendamento e confirmação de cuidado capilar.
  - Suíte de navegação existente `AppNavigationTest` e `NavigationRotationTest` mantida verde.
