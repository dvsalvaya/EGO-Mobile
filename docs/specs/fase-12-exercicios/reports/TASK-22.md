# Verificação integrada — fase 12

**Data:** 22/11/2026  
**Branch:** `dvsalvaya/spec-12-exercicios`  
**Ambiente:** Windows; Gradle 9.5.0; daemon Java 25; Android SDK local; emulador `Medium_Phone_API_37.0` (Android 17 / API 37).

## Resultados executados

| Comando | Resultado observado |
|---|---|
| `./gradlew :app:testDebugUnitTest` | BUILD SUCCESSFUL; 179 testes, 0 falhas, 0 erros. |
| `./gradlew :app:connectedDebugAndroidTest` | BUILD SUCCESSFUL no emulador; 58 testes, 0 falhas, 0 ignorados. |
| `./gradlew :app:lintDebug` | BUILD SUCCESSFUL. |
| `./gradlew :app:assembleDebug` | BUILD SUCCESSFUL. |

A primeira execução instrumentada achou duas falhas: duração pausada com timestamps de teste anteriores ao `pausedAt`, e sincronização do teste de inclusão de série antes de abrir o diálogo. `WorkoutSession.durationMillis` foi corrigido para usar `pausedAt` como fim efetivo quando pausado; o teste de tela agora aguarda a gravação da série e a contagem final. A repetição da suíte completa passou. Houve também uma tentativa inicial sem dispositivo conectado; o AVD local foi iniciado e a execução final usou esse emulador.

## Evidência por critério

| Critério | Evidência observada | Estado |
|---|---|---|
| AC-01 | `reports/AC-01-390.png`, `reports/AC-01-360dp-130-keyboard.png`, `reports/AC-01-accessibility-tree.xml` e teste instrumentado confirmam layout 390×844, edição da terceira linha com teclado a 360 dp/fonte 130% e semântica acessível de campos/check. | Verificado; detalhes no `reports/AC-01-04-06-followup.md`. |
| AC-02 | `WorkoutScreenTest` cobre meta fixa e faixa, reps fora da faixa, adição e idempotência; migração também inicia modelo preservado com faixa. | Verificado por testes. |
| AC-03 | Teste instrumentado edita reps/carga, marca/desmarca, confirma correção marcada, impede reps vazias/zero e carga negativa; check requer reps válidas. | Verificado por testes. |
| AC-04 | `reports/AC-04-landscape.png`, `reports/AC-04-after-process-reopen.png` e XML: pausa, alternância de aba, rotação, force-stop/reabertura; banco conserva sessão ID 1, séries/valores/checks e relógio pausado. | Verificado; detalhes no `reports/AC-01-04-06-followup.md`. |
| AC-05 | `editCheckRemoveAndFinishThroughWorkoutScreen` cobre cancelamento da remoção concluída, remoção confirmada, inclusão de série e preservação da linha restante. | Verificado por testes. |
| AC-06 | `WorkoutScreenTest`: continuar/descartar em 0/0 e 0/3; 2/3 cancelar conserva linhas e confirmar finaliza uma vez. Rollback de inclusão de séries e modelo também exercitado. | Verificado; 8 testes focados passaram no AVD temporário. |
| AC-07 | `pausedOutOfOrderExecutionRestoresAndProjectsHistory` cobre apenas execuções concluídas no histórico, série acrescentada e estatística pela maior carga concluída; a pendente de 60 kg é excluída. | Verificado por teste instrumentado. |
| AC-08 | `migrateEightPreservesEveryOtherTableAndStartsModel` migra fixture v8 com sessão ativa, pausada, concluída e cancelada; verifica tabelas de outras áreas por conteúdo/ID, integridade de FK e início de modelo preservado. | Verificado por teste instrumentado. |

## Lacunas e status documental

O complemento `reports/AC-01-04-06-followup.md` registra a execução em AVD temporário, restauração da configuração, evidências e comandos. A spec `DRAFT` é um estado administrativo e não bloqueou os testes; `TASK-19` e `TASK-21` foram marcadas `VERIFIED`, enquanto `TASK-20` e `TASK-22` permanecem `PENDING` pelas regressões mais amplas e pela suíte instrumentada completa que não terminou sem falhas (detalhes no complemento).
