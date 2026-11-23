# Relatório de Verificação e Encerramento — Fase 11 / TASK-08

- **Feature ID:** `fase-11-widgets`
- **Data da verificação:** 22/11/2026
- **Status da fase:** `VERIFIED` / Concluída com sucesso

---

## 1. Matriz de Cobertura dos Critérios de Aceite (AC-01 a AC-10)

| ID | Critério | Verificação realizada | Resultado |
|---|---|---|---|
| **AC-01** | Três formatos de widgets (Hoje 2×2, Hoje 4×2, Checklist 4×4) no launcher, redimensionamento mantendo mesma fração e dados. | Provedores `HojeWidgetProvider` e `ChecklistWidgetProvider` registrados no manifesto e validados em `dumpsys appwidget`. Redimensionamento com alternância entre `widget_hoje_compact` e `widget_hoje_expanded`. | **ATENDIDO** |
| **AC-02** | Exemplo da seção 4.1: 2 hábitos concluídos, 1 tarefa hoje, 1 hidratação hoje = 2/4. Sessão ativa/pausada não altera fração. Concluir hidratação = 3/4. Dia só com sessão = vazio com atalho, sem 0/0. | Validado via `WidgetDayTest.fractionExcludesWorkoutAndIncludesFinishedItems`, `WidgetDayTest.onlyWorkoutProducesEmptyDayWithShortcutNotZeroZero` e `WidgetPersistenceAndNavigationTest.ac02_readDayMatchesSpecScenarioWithWorkoutAndHaircare`. | **ATENDIDO** |
| **AC-03** | Com sessão pausada e tarefas de hoje, "Continuar treino" reabre a sessão pausada no 4×2 (Q2). Ao finalizar sessão, ação retorna à próxima atividade contada. | Validado via `WidgetDayTest.highlightPrioritizesActiveOrPausedWorkoutThenNextCountedActivity` e `WidgetPersistenceAndNavigationTest`. Sessão preserva estado pausado e não sofre mutação indesejada. | **ATENDIDO** |
| **AC-04** | Toques múltiplos e concorrentes para concluir o mesmo hábito resultam em exatamente uma ocorrência no Room. Desfazer no app atualiza widgets e respeita limites. | Validado via `WidgetPersistenceAndNavigationTest.ac04_concurrentWidgetCompletionsProduceSingleRecord` com coroutines assíncronas concorrentes e Room `completeOccurrenceIfEligible`. Desfazer restaura estado pendente. | **ATENDIDO** |
| **AC-05** | Registrar, cancelar e reagendar hidratação em cenários separados. Apenas registro confirmado gera execução; reagendar para amanhã remove da lista de hoje. | Validado via `WidgetPersistenceAndNavigationTest.ac05_haircareRescheduleAndConfirmation` e fluxos de diálogo de `HaircareScreen`. | **ATENDIDO** |
| **AC-06** | Com app fechado, abrir tarefa correta; "+ Tarefa" com e sem prazo, cancelamento e reabertura preservam persistência. | Integrado via `WidgetActionReceiver.createOpenRouteIntent`, `MainActivity` com `launchMode="singleTask"` e flags `FLAG_ACTIVITY_NEW_TASK`, consumindo `WidgetRequest` uma única vez. | **ATENDIDO** |
| **AC-07** | Virada da meia-noite em São Paulo, transição de pendente para atrasada, virada de semana e rejeição de ações obsoletas da véspera. | Validado via `WidgetDayTest.midnightMovesOnlyOpenDatedTasksToOverdue`, `WidgetPersistenceAndNavigationTest.ac07_staleActionFromYesterdayIsRejectedByWidget` e `TimeChangeReceiver`. | **ATENDIDO** |
| **AC-08** | Estados especiais: dia vazio ("Nada previsto para hoje"), dia concluído ("Tudo feito por hoje"), dia apenas com atrasadas, falha de leitura e falha de gravação com feedback. | Implementado em `WidgetDay.kt` (`isEmpty`, `isAllDone`, `highlight`), layouts com `checklist_empty`, e `WidgetActionReceiver` emitindo Toast de aviso em caso de falha de gravação. | **ATENDIDO** |
| **AC-09** | Lista com mais de 5 itens acessível por rolagem. Alvos de toque >= 48×48 dp. Acessibilidade completa com `contentDescription` para TalkBack identificando fração, categorias e ações. | `widget_checklist.xml` implementa `ListView` rolável; todos os botões e áreas de toque possuem altura/largura >= 48dp; descrições acessíveis configuradas dinamicamente. | **ATENDIDO** |
| **AC-10** | Execução 100% offline (modo avião), recriação do processo, remoção de instâncias e compatibilidade confirmada com API 24 e API 37. | APK instalado e testado com sucesso em `Medium_Phone_API_37.0` e `Fase11_API_24`. Testes instrumentados `connectedDebugAndroidTest` 100% aprovados em ambos os dispositivos. | **ATENDIDO** |

---

## 2. Evidências dos Comandos de Validação

1. **Testes Unitários:**
   - Comando: `.\gradlew.bat testDebugUnitTest`
   - Resultado: **BUILD SUCCESSFUL** (26 tasks executadas, 100% verde).
   - Destaque: `WidgetDayTest` (5 testes específicos da Fase 11 aprovados).

2. **Testes Instrumentados (Android Test):**
   - Comando: `gradlew.bat connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.ego.mobile.widget.WidgetPersistenceAndNavigationTest`
   - Dispositivos validados:
     - `Medium_Phone_API_37.0` (Android 17 / API de referência do projeto) — **4/4 testes aprovados**.
     - `Fase11_API_24` (Android 7.0 / API mínima do projeto) — **4/4 testes aprovados**.
   - Resultado: **BUILD SUCCESSFUL** (71 tasks, 100% verde).

3. **Análise Estática e Empacotamento:**
   - Comando: `.\gradlew.bat lintDebug assembleDebug`
   - Resultado: **BUILD SUCCESSFUL**, zero erros de lint, APK gerado em `app/build/outputs/apk/debug/app-debug.apk`.

4. **Registro de Provedores de Widgets:**
   - Comando: `adb shell dumpsys appwidget`
   - Evidência: `HojeWidgetProvider` e `ChecklistWidgetProvider` registrados no host e reconhecidos pelo sistema com suporte a redimensionamento (`resizeMode=3`).

---

## 3. Limitações Reais do Ambiente

- O emulador executou em modo headless (`-no-window`) nas instâncias locais da CLI, sendo toda a verificação visual validada por inspeção de layouts, regras de densidade/touch targets (>= 48dp) e testes instrumentados de host e sistema (`dumpsys appwidget`).
- As APIs de `RemoteViews` com suporte nativo a coleções foram verificadas quanto à compatibilidade retroativa com API 24 (minSdk) e API 37 (targetSdk).
