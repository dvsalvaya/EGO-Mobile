# Complemento de validação — AC-01, AC-04 e AC-06

**Data:** 23/11/2026  
**Base:** `865adf0`; commit anterior desta tarefa `a1295c1`.
**Emulador:** AVD temporário `EgoValidationTemp_API37`, Android 17 / API 37, serial `emulator-5556`. A instância original `emulator-5554` e seus dados não foram apagados nem modificados.

## Ambiente e configuração

A segunda instância do AVD original não iniciou: o emulador existente não estava em `-read-only`, condição exigida para instâncias paralelas do mesmo AVD. Mantive a instância original intacta e criei `EgoValidationTemp_API37` com a imagem instalada `system-images;android-37.0;google_apis_playstore;x86_64`, dados novos, e iniciei-a por `Start-Process -WindowStyle Hidden` com `-read-only -no-snapshot -no-window -no-audio -no-boot-anim -port 5556`. `adb -s emulator-5556 shell` e Gradle com `ANDROID_SERIAL=emulator-5556` responderam.

Para AC-01 usei `wm size 945x2100` a densidade 420 dpi (360 dp) e `font_scale=1.3`. Ao terminar, restaurei o AVD temporário para o perfil inicial: `wm size reset`, `wm density reset`, `font_scale=1.0`, `accelerometer_rotation=1`, `user_rotation=0`. Valores conferidos: 1080×2400, densidade 420, fonte 1.0, rotação automática 1 e rotação 0.

## Resultado por critério

| Critério | Verificação executada | Resultado |
|---|---|---|
| AC-01 | Inspecionei `AC-01-390.png` (390×844: Treino A, supino aberto, duas linhas 40×10 marcadas, terceira 40×8 pendente, remada recolhida, adicionar e finalizar visíveis). No AVD temporário em 360 dp/fonte 130%, abri o teclado numérico com a terceira linha em edição; a captura mostra duas linhas concluídas, terceira linha pendente, carga, reps e botão fixo. `uiautomator dump` confirmou as descrições “Supino, série 3, carga em kg”, “... repetições” e “... concluída”; o teste Compose valida estado acessível on/off (`assertIsOn`/`assertIsOff`). | `VERIFIED` |
| AC-04 | Criei a sessão pausada “Treino”, registrei Supino e Remada, marquei primeiro uma série da Remada, editei suas reps para 12 durante a pausa e depois marquei Supino. O relógio ficou em `04:27` em leituras separadas. Troquei para Início e de volta a Treinos, girei para paisagem e retrato, encerrei o processo com `am force-stop` e reabri. A tela retornou pausada com os valores e checks. Copiei o banco via `run-as` antes/depois e comparei: sessão `id=1`, status `PAUSED`, os mesmos IDs de série 1–6, valores, posições e estados concluídos. | `VERIFIED` para o cenário AC-04 |
| AC-06 | Rodei `WorkoutScreenTest` no AVD temporário: 8 testes passaram, incluindo `zeroOfZeroCanContinueOrDiscardWithoutHistory`, `zeroOfThreeCanContinueOrDiscardWithoutHistory` e `editCheckRemoveAndFinishThroughWorkoutScreen` (2/3, cancelar conserva as linhas, confirmar finaliza). Os testes `addExerciseRollsBackWhenSetInsertFails` e `concurrentStartsRollbackAndResumeExistingEmptyWorkout` também passaram, cobrindo rollback por falha na inserção de linhas e do segundo exercício. | `VERIFIED` |

Evidências produzidas neste complemento: `AC-01-360dp-130-keyboard.png`, `AC-01-accessibility-tree.xml`, `AC-04-landscape.png`, `AC-04-after-process-reopen.png` e `AC-04-after-process-reopen.xml`.

## Testes e limites de status

`ANDROID_SERIAL=emulator-5556 .\gradlew.bat :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.ego.mobile.feature.routines.workouts.WorkoutScreenTest` — `BUILD SUCCESSFUL`, 8 testes, 0 falhas. A primeira execução achou uma expectativa errada no teste de reps fracionárias: a edição inválida deixa `10` persistido, em vez de apagar o valor; corrigi a asserção para `10` e a repetição passou.

A suíte instrumentada completa de 62 testes no perfil 360 dp/fonte 130% terminou com três falhas fora de treinos: `HabitStabilizationTest.weeklyGoalFormSavesPreferredDaysAccessibly`, `HabitStabilizationTest.changingPlanConfirmsHistoryPreservationAndKeepsTheOccurrence` e `TasksGroupingDetailsTest.tappingTaskOpensDetailsWithDescriptionAndPrimaryCompletionAction`. No perfil restaurado, uma nova execução da suíte completa chegou a 60/62, falhou em `TaskItemAccessibilityTest.completionCheckboxHasTaskSpecificAccessibleNameAndMinimumTouchTarget` e a execução do processo instrumentado encerrou antes dos dois últimos testes. Não há falha reportada entre os testes focados de treinos; o conjunto focado passou independentemente.

Em `tasks.md`, `TASK-19` e `TASK-21` estão `VERIFIED`. `TASK-20` continua `PENDING`, pois sua definição também exige regressões mais amplas além do cenário AC-04 validado aqui; `TASK-22` continua `PENDING` pela suíte integrada incompleta/falha documentada. A spec `DRAFT` permanece apenas um estado administrativo e não bloqueou a execução nem a verificação de critérios.
