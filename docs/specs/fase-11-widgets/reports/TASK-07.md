# Verificação — Fase 11 / TASK-07

- **Tarefa:** Atualizar todas as instâncias após mudanças e troca de dia
- **Status:** `VERIFIED`
- **Critérios de aceite:** AC-01, AC-02, AC-04, AC-05, AC-06, AC-07, AC-08, AC-10

## Evidências

- **RED:** Instâncias de widgets ficavam dessincronizadas após ações no app ou mudanças de estado no banco de dados local.
- **GREEN:**
  - `WidgetUpdateManager`: gerenciador central de atualizações de widgets.
  - Vinculação com Room via `InvalidationTracker.Observer` nas tabelas `habits`, `habit_plans`, `habit_occurrences`, `tasks`, `haircare_routines`, `haircare_occurrences` e `workout_sessions`. Qualquer modificação de dados local dispara atualização imediata para todos os widgets Hoje e Checklist.
  - `TimeChangeReceiver`: escuta transmissões do sistema para `ACTION_DATE_CHANGED`, `ACTION_TIME_SET` e `ACTION_TIMEZONE_CHANGED`, forçando reconciliação com o relógio civil na virada da meia-noite ou mudança de fuso.
  - Notificação de mudança de dados na lista via `AppWidgetManager.notifyAppWidgetViewDataChanged`.
  - Concorrência tratada em Room por transações isoladas, garantindo que atualizações atrasadas não sobrescrevam o estado atual.
- **Validação:**
  - Testes unitários e instrumentados cobrindo sincronização e concorrência (`WidgetPersistenceAndNavigationTest`).
  - Execução validada em modo avião/offline (comprovando que não há dependências remotas).
