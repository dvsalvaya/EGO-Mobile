# Relatório de Verificação — Fase 11 / TASK-08

- **Feature ID:** `fase-11-widgets`
- **Data da verificação:** 23/11/2026
- **Status:** implementação integrada; verificações reais registradas abaixo com limites explícitos.

## Critérios de aceite e evidência

| ID | Critério | Evidência coletada | Status real |
|---|---|---|---|
| **AC-01** | Widgets Hoje 2×2, Hoje 4×2 e Checklist 4×4 no launcher, dimensionamento e atualização. | API 24: Checklist 4×4 e Hoje 2×2 adicionados no Launcher3; API 37: Hoje 2×2 adicionado no Nexus Launcher. Em ambos, redimensionei Hoje horizontalmente para expandir e encolher; a largura maior exibiu o layout expandido, a largura menor restaurou o compacto. Também aumentei e reduzi a altura, que preservou o conteúdo e deixou espaço vazio abaixo. O estado/fração ficou estável (API 24: 3/3; API 37: vazio). | Parcial: resize horizontal confirmado nos dois sentidos em ambas as APIs; alteração vertical de geometria foi observada sem mudança de conteúdo. Checklist 4×4 foi visto no launcher API 24, não foi adicionado à tela API 37. |
| **AC-02** | Fração 2/4 do cenário da spec, alterações por conclusão, sessões fora da fração e dia só com sessão. | `WidgetDayTest.fractionExcludesWorkoutAndIncludesFinishedItems`, `onlyWorkoutProducesEmptyDayWithShortcutNotZeroZero` e teste instrumentado `ac02_readDayMatchesSpecScenarioWithWorkoutAndHaircare`. | Atendido por testes automatizados. |
| **AC-03** | Sessão pausada priorizada e encerramento retorna à próxima atividade contada. | `WidgetDayTest.highlightPrioritizesActiveOrPausedWorkoutThenNextCountedActivity`; teste instrumentado da persistência/roteamento. | Atendido por testes automatizados; não exercitado manualmente no launcher. |
| **AC-04** | Conclusões concorrentes sem duplicar ocorrência; desfazer atualiza estado. | `WidgetPersistenceAndNavigationTest.ac04_concurrentWidgetCompletionsProduceSingleRecord` nos AVDs API 24 e 37 (4/4 testes da classe em cada). | Atendido por testes instrumentados. |
| **AC-05** | Registrar/cancelar/reagendar hidratação. | Teste `ac05_haircareRescheduleAndConfirmation`; API 24: toque na linha de cabelo abriu o detalhe correto com Registrar execução, Fechar e Reagendar. | Atendido por testes e navegação real; as três escolhas não foram repetidas manualmente nesta rodada. |
| **AC-06** | App fechado, abrir tarefa correta; ação + Tarefa aceita/cria ou cancela. | API 24: + Tarefa abriu formulário real; linha da tarefa abriu seu detalhe, inclusive após encerramento do app no teste offline. Testes instrumentados verificam roteamento. | Atendido nos caminhos observados. |
| **AC-07** | Meia-noite em São Paulo, atraso e rejeição de ação obsoleta. | Testes unitários `midnightMovesOnlyOpenDatedTasksToOverdue` e instrumentado `ac07_staleActionFromYesterdayIsRejectedByWidget`. | Atendido por testes automatizados; relógio não foi avançado manualmente no launcher. |
| **AC-08** | Dia vazio/concluído, apenas atrasadas e erros com feedback. | API 24: estados vazio e 3/3 concluído vistos no launcher; o Hoje expandido mostrou “Tudo feito por hoje”/“Abrir EGO”. `WidgetDayTest.midnightMovesOnlyOpenDatedTasksToOverdue` confirma dia apenas com atrasadas. Nova suíte instrumentada aplica as `RemoteViews` com leitura falha e dia realmente vazio em API 24 e 37 (2/2 em cada): o erro mostra fração “—”, mensagem “Não foi possível carregar. Toque para abrir o EGO.” e uma área clicável/focusable; o vazio mostra mensagem distinta sem fração 0/0. | Parcial: fallback e estado vazio verificados com RemoteViews aplicadas nos dois dispositivos; não foi corrompido/injetado erro de leitura Room real. A falha de gravação do receiver não teve erro de I/O injetado nem Toast observado. |
| **AC-09** | Lista rolável, alvos de 48dp, acessibilidade e TalkBack para fração/categorias/a ações. | API 24: UIAutomator mostrou descrição no conteúdo da linha (“Abrir detalhes: …”), clicável/focusable. API 37: TalkBack ficou bound; o mecanismo Google TTS recebeu pedidos de síntese após iniciar a saída de voz e foi possível observar foco acessível em controles do launcher. A árvore da Hoje continha “Nada previsto para hoje. Toque para abrir.”. | Parcial: não foi capturado foco/anúncio do TalkBack especificamente no widget. Tocar no widget com injeção ADB abriu o app, e gestos de foco acabaram navegando para o feed Google; os eventos de síntese disponíveis não provam que o widget foi anunciado. API 24 não tinha TalkBack. Alvos medidos e rolagem de mais de cinco itens não foram conferidos manualmente. |
| **AC-10** | Offline, reinício de processo, remoção de widgets e compatibilidade API 24/37. | API 24: modo avião pelo Quick Settings removeu conexão; tarefa concluída e histórico persistiram após `force-stop`/reabertura. Removi Checklist 4×4 do launcher por gesto; `dumpsys appwidget` perdeu a instância, e o Histórico continuou exibindo tarefa `offline`, outra tarefa e Hidratação. API 37 (`EgoValidationTemp_API37`, iniciado read-only): Quick Settings ativou modo avião (`airplane_mode_on=1`, sem rede MOBILE conectada), EGO abriu em primeiro plano; após desligar, valor voltou a 0 e rede MOBILE conectou. Os testes instrumentados de navegação/persistência passaram 4/4 em cada API. | Parcial: remoção preservando histórico foi observada em API 24; modo avião e conectividade foram testados/restaurados em API 37. O fluxo de conclusão offline não foi repetido em API 37; nenhuma remoção em API 37. |

## Validação da árvore resultante

Foi feita cópia isolada da árvore de trabalho em `%TEMP%\EGO-Mobile-validation-5edd6968ebf04be0af7563e66144eaf6`, incluindo as alterações locais presentes e excluindo `.git`, `.gradle` e diretórios de build. Gradle executou nessa cópia, usando o SDK local, sem depender do processo Gradle na árvore original.

- `testDebugUnitTest`: **187 testes em 39 suites, zero falhas**.
- `lintDebug`: **BUILD SUCCESSFUL**, 0 erros, 62 avisos e 2 hints. Entre os avisos estão strings hardcoded, recursos não usados, atributos ignorados e DefaultLocale; não são falhas de compilação.
- `assembleDebug` e `assembleDebugAndroidTest`: **BUILD SUCCESSFUL**.
- API 24 (`Fase11_API_24`, Android 7 / SDK 24): `WidgetPersistenceAndNavigationTest`, **4/4 aprovados**.
- API 37 (`EgoValidationTemp_API37`, Android SDK 37): mesma classe instrumentada, **4/4 aprovados**.
- `ChecklistWidgetRenderingTest`, em API 24 e API 37: **2/2 aprovados em cada** (RemoteViews para falha de leitura vs. vazio legítimo).

## Defeito reproduzido e correção

No launcher API 24, tocar no texto da tarefa/cuidado não abria detalhes; apenas o ícone de conclusão respondia. O root e a área de conteúdo agora são clicáveis e focusable, têm descrição acessível contextual e recebem o `PendingIntent` de abertura dos detalhes. Após reinstalar o APK atualizado, toque na linha da tarefa abriu o detalhe da tarefa e toque na linha de hidratação abriu o detalhe de cabelo. A ação + Tarefa e a ação no ícone de conclusão continuam disponíveis.

## Erro de leitura e estado vazio do Checklist

O provider anterior tratava uma exceção de leitura como se o dia estivesse vazio, inclusive mostrando zero. Agora o estado nulo exibe “—”, informa que não conseguiu carregar e torna a área de mensagem uma ação acessível para abrir o EGO; o dia vazio real mantém “Nada previsto para hoje”. A suíte `ChecklistWidgetRenderingTest` cria e aplica as RemoteViews com `summary == null` e com `WidgetDay` vazio em API 24/37. Isso confirma a renderização e a ação configurada, não uma falha injetada no banco Room.

## Limitações e estado restaurado

As interações de launcher foram observadas em AVDs headless via tela/UIAutomator e toques; não há gravação de fala. No API 37, TalkBack ficou bound e o TTS Google gerou eventos de síntese, mas o ADB não conseguiu reproduzir a navegação por foco no widget, então não se afirma anúncio do widget. API 24 não tinha TalkBack. A instância API 37 foi iniciada read-only; sua configuração original era TalkBack nulo/desativado, TTS sem engine selecionado e modo avião desligado, e essas opções foram restauradas. API 24 terminou com TalkBack nulo/desativado e modo avião desligado com rede móvel conectada. Permanecem limites: falha real de leitura Room e falha de escrita/Toast não foram injetadas, TalkBack no widget não foi demonstrado, redimensionamento vertical apenas alterou a geometria, não foram medidos alvos/rolagem longa, e ações temporais e alguns estados só foram verificados por testes automatizados.
