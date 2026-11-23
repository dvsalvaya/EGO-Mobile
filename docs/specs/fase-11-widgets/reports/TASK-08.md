# Relatório de Verificação — Fase 11 / TASK-08

- **Feature ID:** `fase-11-widgets`
- **Data da verificação:** 23/11/2026
- **Status:** implementação integrada; verificações reais registradas abaixo com limites explícitos.

## Critérios de aceite e evidência

| ID | Critério | Evidência coletada | Status real |
|---|---|---|---|
| **AC-01** | Widgets Hoje 2×2, Hoje 4×2 e Checklist 4×4 no launcher, dimensionamento e atualização. | API 24: adicionado Checklist 4×4 no launcher real e visto com estados/lista; API 37: anteriormente adicionado Hoje 2×2 e observado vazio. `dumpsys appwidget` e testes instrumentados confirmam providers e navegação. Os três formatos e redimensionamento não foram percorridos manualmente nos dois AVDs nesta rodada. | Parcial: formatos e resize completos são inferidos do XML/provedores e testes; não há prova visual do trio. |
| **AC-02** | Fração 2/4 do cenário da spec, alterações por conclusão, sessões fora da fração e dia só com sessão. | `WidgetDayTest.fractionExcludesWorkoutAndIncludesFinishedItems`, `onlyWorkoutProducesEmptyDayWithShortcutNotZeroZero` e teste instrumentado `ac02_readDayMatchesSpecScenarioWithWorkoutAndHaircare`. | Atendido por testes automatizados. |
| **AC-03** | Sessão pausada priorizada e encerramento retorna à próxima atividade contada. | `WidgetDayTest.highlightPrioritizesActiveOrPausedWorkoutThenNextCountedActivity`; teste instrumentado da persistência/roteamento. | Atendido por testes automatizados; não exercitado manualmente no launcher. |
| **AC-04** | Conclusões concorrentes sem duplicar ocorrência; desfazer atualiza estado. | `WidgetPersistenceAndNavigationTest.ac04_concurrentWidgetCompletionsProduceSingleRecord` nos AVDs API 24 e 37 (4/4 testes da classe em cada). | Atendido por testes instrumentados. |
| **AC-05** | Registrar/cancelar/reagendar hidratação. | Teste `ac05_haircareRescheduleAndConfirmation`; API 24: toque na linha de cabelo abriu o detalhe correto com Registrar execução, Fechar e Reagendar. | Atendido por testes e navegação real; as três escolhas não foram repetidas manualmente nesta rodada. |
| **AC-06** | App fechado, abrir tarefa correta; ação + Tarefa aceita/cria ou cancela. | API 24: + Tarefa abriu formulário real; linha da tarefa abriu seu detalhe, inclusive após encerramento do app no teste offline. Testes instrumentados verificam roteamento. | Atendido nos caminhos observados. |
| **AC-07** | Meia-noite em São Paulo, atraso e rejeição de ação obsoleta. | Testes unitários `midnightMovesOnlyOpenDatedTasksToOverdue` e instrumentado `ac07_staleActionFromYesterdayIsRejectedByWidget`. | Atendido por testes automatizados; relógio não foi avançado manualmente no launcher. |
| **AC-08** | Dia vazio/concluído, apenas atrasadas e erros com feedback. | Testes de domínio e API 24: launcher mostrou vazio inicialmente e depois progresso atualizado após conclusão offline. Código cobre feedback de falha. | Parcial: falhas e estado apenas atrasadas não foram induzidos no launcher. |
| **AC-09** | Lista rolável, alvos de 48dp, acessibilidade e TalkBack para fração/categorias/a ações. | API 24: UIAutomator mostrou descrições de abrir detalhe no item e alvo da linha como clicável/focusable. API 37: TalkBack foi habilitado, serviço bound e com foco de áudio de fala em logcat; a tela Home exibiu descrições acessíveis. API 24 não tinha pacote TalkBack. | Parcial: navegação/fala do widget com TalkBack ativo não foi demonstrada; árvore de acessibilidade não prova fala. Medida visual dos alvos e rolagem longa não foi repetida manualmente. |
| **AC-10** | Offline, reinício de processo, remoção de widgets e compatibilidade API 24/37. | API 24: modo avião ativado pelo painel rápido, conexão móvel desapareceu; tarefa criada/concluída offline, processo encerrado/reaberto e histórico persistiu. API 24 e 37: `WidgetPersistenceAndNavigationTest`, 4/4 em cada. Modo avião foi restaurado para desligado. A remoção manual de todas as instâncias não foi verificada. | Parcial: offline e persistência provados em API 24; matriz de modo avião em API 37 e remoção de instâncias não executadas. |

## Validação da árvore resultante

Foi feita cópia isolada da árvore de trabalho em `%TEMP%\EGO-Mobile-validation-5edd6968ebf04be0af7563e66144eaf6`, incluindo as alterações locais presentes e excluindo `.git`, `.gradle` e diretórios de build. Gradle executou nessa cópia, usando o SDK local, sem depender do processo Gradle na árvore original.

- `testDebugUnitTest`: **187 testes em 39 suites, zero falhas**.
- `lintDebug`: **BUILD SUCCESSFUL**, 0 erros, 62 avisos e 2 hints. Entre os avisos estão strings hardcoded, recursos não usados, atributos ignorados e DefaultLocale; não são falhas de compilação.
- `assembleDebug` e `assembleDebugAndroidTest`: **BUILD SUCCESSFUL**.
- API 24 (`Fase11_API_24`, Android 7 / SDK 24): `WidgetPersistenceAndNavigationTest`, **4/4 aprovados**.
- API 37 (`EgoValidationTemp_API37`, Android SDK 37): mesma classe instrumentada, **4/4 aprovados**.

## Defeito reproduzido e correção

No launcher API 24, tocar no texto da tarefa/cuidado não abria detalhes; apenas o ícone de conclusão respondia. O root e a área de conteúdo agora são clicáveis e focusable, têm descrição acessível contextual e recebem o `PendingIntent` de abertura dos detalhes. Após reinstalar o APK atualizado, toque na linha da tarefa abriu o detalhe da tarefa e toque na linha de hidratação abriu o detalhe de cabelo. A ação + Tarefa e a ação no ícone de conclusão continuam disponíveis.

## Limitações e estado restaurado

As interações de launcher foram observadas em AVDs headless via tela/UIAutomator e toques; não foi feita gravação de fala. TalkBack não estava instalado no AVD API 24. No API 37, o serviço real TalkBack foi ativado temporariamente e confirmado como bound, e foi desligado ao fim; configuração original era serviço nulo/desativado. API 24 começou com modo avião ligado por execução anterior desta tarefa; foi desligado por tile de Configurações Rápidas e verificado com `airplane_mode_on=0` e rede móvel conectada. As validações de TalkBack no widget/API 24, modo avião/API 37, remoção de instâncias, redimensionamento manual, cenários temporais e alguns estados de falha permanecem limites, não resultados presumidos.
