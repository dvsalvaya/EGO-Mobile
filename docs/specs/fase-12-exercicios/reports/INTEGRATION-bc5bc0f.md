# Integração Fase 12 — validação final

- Data: 2026-11-23
- Branch: `main`
- Merge: `bc5bc0facc012d31067649cd575d96e5d304129d`
- Pais: `68d1a07e4e5d82f14ba458f17223bac5cf504de5` (main anterior), `443d4e219c4ba3482c70f0f013318d9ad87cb154` (validação fase 12)
- Alvo: `EgoValidationTemp_API37`, Android API 37, `emulator-5556`.

## Resultados

| Configuração | Execução | Resultado |
|---|---|---|
| Checkout limpo do merge | `connectedDebugAndroidTest` (suíte completa) | 66 testes, 0 falhas, 0 erros; BUILD SUCCESSFUL (3m29s) |
| Merge + diffs e arquivos não rastreados locais reaplicados em worktree isolado | `connectedDebugAndroidTest` | 70 testes, 18 falhas, 0 erros; falhou após 5m02s |
| Checkout limpo do merge | testes JVM completos, `lintDebug`, `assembleDebug` (execuções anteriores no ciclo de integração) | 187/187 JVM passaram; lint e assemble passaram |

Os relatórios XML e HTML da instrumentação foram gerados nos worktrees temporários:

- Limpo: `%TEMP%\EGO-Mobile-clean-head-20261123\app\build\outputs\androidTest-results\connected\debug\TEST-EgoValidationTemp_API37(AVD) - 17-_app-.xml`
- Com overlay local: `%TEMP%\EGO-Mobile-integration-validation-20261123\app\build\outputs\androidTest-results\connected\debug\TEST-EgoValidationTemp_API37(AVD) - 17-_app-.xml`

O checkout limpo comprova que o commit de merge compila/instala e que os testes de instrumentação existentes na árvore versionada passam. As 18 falhas aparecem apenas ao reaplicar o diff local não commitado; portanto, não reproduzem no merge limpo. Entre elas há expectativas de texto/semântica de UI divergentes (estados vazios, rótulos de formulário, rotinas/cabelo, histórico de treino e agrupamento de tarefas), além de timeouts em testes de hábitos. O teste local `TaskItemAccessibilityTest` passa tanto no checkout limpo quanto no overlay. A classe `HabitStabilizationTest` passa integralmente no checkout limpo; testes de criação/edição de hábitos do overlay falham por não encontrar nós de texto/ações esperados. Não foram alteradas as edições locais para contornar essas falhas.

As 18 falhas do overlay foram: `EmptyStateScreensTest.tasksScreenShowsEmptyStateAndCreationAction`, `EmptyStateScreensTest.haircareScreenShowsNoRoutineActions`, `EmptyStateScreensTest.habitsScreenShowsLoadErrorsInsteadOfAnEmptyState`, `HabitStabilizationTest.invalidHabitFormShowsFeedbackAndKeepsTheFormOpen`, `HabitStabilizationTest.habitCanBeCompletedUndonePausedResumedAndEdited`, `HabitStabilizationTest.weeklyGoalFormSavesPreferredDaysAccessibly`, `HabitStabilizationTest.changingPlanConfirmsHistoryPreservationAndKeepsTheOccurrence`, `HomeScreenTest.habitFormKeepsDialogOpenAndShowsInlineErrorsForInvalidInput`, `HomeScreenTest.createsHabitAndTaskFromTheHomeShortcuts`, `RoutinesScreenTest.routinesDestinationOffersHaircareTab`, quatro casos de `HaircareHistoryListTest` (gravação/histórico, limites semana/mês, detalhes da rotina e horário/notas), `HaircareHistoryListTest.pendingStepDetailsOfferRescheduling`, `WorkoutRegressionTest.workoutHistoryRendersSeveralCompletedRecordsInsideWorkoutScreen`, `WorkoutScreenTest.zeroOfZeroCanContinueOrDiscardWithoutHistory` e `TasksGroupingDetailsTest.rendersEachDeadlineGroupAndUndatedTasksAtEndOfUpcoming`.

## Preservação

A branch `main` aponta para o SHA acima, com os dois pais indicados. As alterações locais e os arquivos não rastreados foram restaurados após o merge e permanecem como diff local; os três stashes existentes foram mantidos. O backup patch anterior também permanece em `C:\Users\sal\orca\projects\EGO-Mobile-before-443d4e2-local.patch`. As validações foram isoladas em worktrees temporários e usaram o AVD temporário na porta 5556, sem acessar os emuladores reservados nas portas 5554/5558.

## Investigação direcionada dos dois casos de treinos

Revisão em 2026-11-23, com a UI local restaurada, isolando cada método em `EgoValidationTemp_API37` (API 37, `emulator-5556`):

| Teste | Reprodução e causa | Ajuste de validação | Repetição após ajuste |
|---|---|---|---|
| `WorkoutRegressionTest.workoutHistoryRendersSeveralCompletedRecordsInsideWorkoutScreen` | Reproduziu. O rastro falhava em `WorkoutRegressionTest.kt:108`: o exercício era esperado como visível depois de rolar somente até o título da sessão. Diagnóstico de `uiState.completedSessions` no processo instrumentado mostrou as três sessões completas, associadas aos três exercícios e às séries gravadas; os ids eram 3, 2 e 1 e o histórico os ordenava do mais recente para o mais antigo. Não houve perda nem associação incorreta de dados. | O teste agora rola até o texto do exercício dentro do marcador da sessão antes de exigir visibilidade. | 1/1 passou (`connectedDebugAndroidTest`, método isolado; BUILD SUCCESSFUL). |
| `WorkoutScreenTest.zeroOfZeroCanContinueOrDiscardWithoutHistory` | Reproduziu. O rastro falhava em `WorkoutScreenTest.kt:236`: `assertIsDisplayed()` encontrou dois textos “Iniciar treino”, o título do card e o rótulo do botão. O descarte zerava a sessão ativa, mantinha o histórico vazio e deixava a ação de iniciar disponível; não há regressão de fluxo. | O teste seleciona o nó com texto “Iniciar treino” que tem ação de clique, executa o clique e confirma que o diálogo “Novo Treino” abre. | 1/1 passou (`connectedDebugAndroidTest`, método isolado; BUILD SUCCESSFUL). |

As duas correções são apenas nas asserções/rolagem dos testes da UI local; não foi necessária alteração de produção ou correção da feature versionada. Não houve timeout intermitente nos casos; a primeira tentativa de execução foi abortada antes de iniciar testes porque o AVD temporário estava offline, e as execuções subsequentes terminaram normalmente. Os outros 16 casos do replay anterior não foram investigados nem alterados, conforme o escopo.

Os ajustes de teste permanecem no diff local, junto das mudanças locais de UI. O commit desta revisão contém somente este relatório.
