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
| AC-01 | `reports/AC-01-390.png` mostra Treino A, supino aberto com 2 séries marcadas e a terceira pendente, remada recolhida, inclusão e finalização acima da navegação. Testes instrumentados exercitam campos e acessibilidade semântica. | Parcial: não foi feita verificação manual a 360 dp, fonte 130%, teclado aberto ou TalkBack. |
| AC-02 | `WorkoutScreenTest` cobre meta fixa e faixa, reps fora da faixa, adição e idempotência; migração também inicia modelo preservado com faixa. | Verificado por testes. |
| AC-03 | Teste instrumentado edita reps/carga, marca/desmarca, confirma correção marcada, impede reps vazias/zero e carga negativa; check requer reps válidas. | Verificado por testes. |
| AC-04 | Testes exercitam pausa, edição pausada e duração congelada. | Parcial: não foi executada manualmente a rotação e a morte/reabertura do processo mantendo sessão ativa. |
| AC-05 | `editCheckRemoveAndFinishThroughWorkoutScreen` cobre cancelamento da remoção concluída, remoção confirmada, inclusão de série e preservação da linha restante. | Verificado por testes. |
| AC-06 | Teste de tela cobre continuar com 0/3, cancelamento e confirmação com 2/3; repositório impede finalizar sem check e permite repetição idempotente. | Parcial: descarte de 0/3 e cenário de 0/0 não foram exercitados no emulador. |
| AC-07 | `pausedOutOfOrderExecutionRestoresAndProjectsHistory` cobre apenas execuções concluídas no histórico, série acrescentada e estatística pela maior carga concluída; a pendente de 60 kg é excluída. | Verificado por teste instrumentado. |
| AC-08 | `migrateEightPreservesEveryOtherTableAndStartsModel` migra fixture v8 com sessão ativa, pausada, concluída e cancelada; verifica tabelas de outras áreas por conteúdo/ID, integridade de FK e início de modelo preservado. | Verificado por teste instrumentado. |

## Lacunas e status documental

A evidência não cobre todos os testes manuais de acessibilidade, dimensões/fonte, rotação/process death e descarte sem séries. Por isso a spec permanece em `DRAFT`, o plano mantém revisão pendente e as tarefas não foram marcadas `VERIFIED`; a aprovação formal exigida pelo processo do repositório não está registrada. A fase ainda não pode ser declarada integralmente verificada até essas lacunas e o portão documental serem resolvidos.
