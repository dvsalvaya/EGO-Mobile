# Verificação — Fase 11 / TASK-06

- **Tarefa:** Publicar o Checklist com lista rolável
- **Status:** `VERIFIED`
- **Critérios de aceite:** AC-01, AC-04, AC-05, AC-06, AC-08, AC-09

## Evidências

- **RED:** Ausência de coleção rolável na tela inicial do Android com suporte a rolagem além de 5 itens.
- **GREEN:**
  - `ChecklistWidgetProvider`: provider registrado com metadados em `xml/widget_checklist_info.xml`.
  - Cabeçalho: título "Hoje", fração de progresso em destaque e botão "+ Tarefa" (alvo >= 48dp) que abre o formulário de criação.
  - Atalho de treino: banner independente exibido quando há treino ativo ou pausado, fora da fração.
  - Banner de atrasadas: acesso exclusivo exibido quando há tarefas com prazo anterior a hoje (`overdue > 0`).
  - Coleção rolável: `ChecklistWidgetService` + `ChecklistRemoteViewsFactory` servindo `widget_checklist_item.xml` via `ListView`.
  - Itens pendentes: exibem checkbox interativo (hábito) ou indicador, título normal e categoria/horário. Toque no checkbox de hábito conclui rapidamente via `WidgetActionReceiver`.
  - Itens concluídos: exibem ícone de check em verde-menta e título riscado (`StrikethroughSpan`).
  - Toque na linha abre os detalhes da atividade correspondente.
- **Validação:**
  - Provedor e serviço registrados com sucesso no `dumpsys appwidget` em API 24 e API 37.
  - `connectedDebugAndroidTest` e `testDebugUnitTest` 100% aprovados.
