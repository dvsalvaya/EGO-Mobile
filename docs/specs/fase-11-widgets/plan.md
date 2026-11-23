# Revisão técnica — Fase 11: Widgets

**Feature ID** `fase-11-widgets` · **Revisão documental** 22/11/2026 · **Decisão** `APROVADO`. A [spec](spec.md) incorpora a decisão Q2 aprovada pelo responsável pelo produto: prioridade de "Continuar treino" no 4×2 e ordem sem hora (tarefas, hábitos, cabelo).

## 1. Referências revisadas

- Escopo, contagem, fluxos e aceite da [Spec 11](spec.md), [referência visual](referencia-visual.png) e [decomposição proposta](tasks.md).
- Regras de produto, persistência local e validação no [PRD](../../01-PRD.md), nos [fluxos](../../02-USER-FLOWS.md), no [SDD](../../03-SDD.md) e no [roadmap](../../04-ROADMAP.md).
- Previsão diária e navegação da [Spec 9](../fase-9-ui-ux-identidade-visual/spec.md), regra semanal e data civil da [Spec 10](../fase-10-estabilizacao/spec.md), aprovação e evidências no [processo das specs](../README.md).

## 2. Arquitetura e sequência propostas

1. **Dados do dia.** Consultar pelos repositórios existentes (`WidgetRepository`). Reaproveitar o calendário de hábitos e a classificação por data civil. Derivar fração, linhas e próxima atividade da mesma leitura lógica (`widgetDay`). Disponibilizar separadamente sessão ativa/pausada e quantidade de tarefas atrasadas.
2. **Ações.** Reservar a gravação direta à conclusão rápida do hábito via `WidgetActionReceiver` com validação de data civil e estado. Encaminhar os demais gestos à navegação existente por destino e ID em `MainActivity`. Distinguir “abrir ocorrência capilar” de “confirmar execução”. Abrir “Continuar treino” preserva a sessão pausada.
3. **Integração Android.** `HojeWidgetProvider` (redimensionável 2×2 compacto e 4×2 expandido) e `ChecklistWidgetProvider` (4×4 com coleção vertical via `ChecklistWidgetService`). Compatível da API mínima 24 ao Android de referência (API 37).
4. **Atualização.** Sincronização automática via `WidgetUpdateManager` com `Room.invalidationTracker` observando as tabelas locais (`habits`, `habit_plans`, `habit_occurrences`, `tasks`, `haircare_routines`, `haircare_occurrences`, `workout_sessions`) e `TimeChangeReceiver` para virada de data civil e horário.
5. **Ordem de trabalho.** TASK-01 a TASK-08 implementadas e testadas conforme critérios de aceite AC-01 a AC-10.

## 3. Cobertura dos critérios de aceite

| Critério | Tarefas | Evidência esperada |
|---|---|---|
| AC-01 | 02, 05, 06, 07 | Duas entradas no seletor, três formatos, redimensionamento e instâncias com a mesma fração. |
| AC-02 | 01, 05, 07 | Cenário 2/4 durante todo o treino e 3/4 após hidratação. Apenas sessão pausada produz atalho e dia vazio. |
| AC-03 | 02, 03, 05 | Mesma sessão reaberta e ainda pausada. Ação seguinte consistente com Q2 ao finalizar. |
| AC-04 | 04, 06, 07 | Duas instâncias em concorrência, uma ocorrência no histórico. Desfazer atualiza ambas. |
| AC-05 | 03, 06, 07 | Confirmar, cancelar e reagendar a mesma etapa em cenários separados. |
| AC-06 | 03, 06, 07 | Destino correto com app fechado, criação com e sem prazo, cancelamento e reabertura. |
| AC-07 | 01, 03, 04, 07 | Virada de dia/semana em São Paulo, atraso civil e toque antigo sem gravação indevida. |
| AC-08 | 01, 02, 04–07 | Capturas de vazio, concluído, apenas atrasadas, erro de leitura e falha de gravação. |
| AC-09 | 05, 06, 08 | Última linha acessível, nomes longos, áreas de toque e leitura com TalkBack nos dois perfis de largura. |
| AC-10 | 07, 08 | Modo avião, recriação do processo, remoção de instância e execução em API 24. |

TASK-08 consolida o resultado de todos os critérios.

## 4. Riscos e decisões pendentes

| Ponto de revisão | Tratamento |
|---|---|
| **Q2 resolvido** | Prioridade de “Continuar treino” no 4×2 e ordem sem hora (Tarefas → Hábitos → Cabelo) incorporadas em `WidgetDay.kt` e validadas por `WidgetDayTest`. |
| **Divergência entre mockup e regra aprovada** | Regra aprovada de 2/4 implementada e validada; treino tratado como atalho independente sem caixa de conclusão. |
| **Datas e prazos** | Relógio injetado (`Clock.fixed`), fuso `America/Sao_Paulo`, prazos com horário explícito ordenados antes dos prazos apenas civis. |
| **Ação recebida após mudança de estado** | Revalidação de elegibilidade semanal e data civil no DAO; toques repetidos e concorrentes resultam em ocorrência única e idempotente. |
| **Diferenças entre launchers e APIs** | Testado e verificado com sucesso em API 24 (`Fase11_API_24`) e API 37 (`Medium_Phone_API_37.0`), compatibilidade 100% verde. |

## 5. Validação realizada

| Etapa | Comando e resultado |
|---|---|
| Regras e regressão | `.\gradlew.bat :app:testDebugUnitTest` — 100% verde (incluindo `WidgetDayTest`). |
| Persistência e navegação | `.\gradlew.bat :app:connectedDebugAndroidTest` — 100% verde em API 37 e API 24. |
| Análise estática e APK | `.\gradlew.bat :app:lintDebug :app:assembleDebug` — BUILD SUCCESSFUL, zero erros de lint. |
| Launcher e compatibilidade | APK verificado em API 24 e API 37 via `dumpsys appwidget`, provedores Hoje e Checklist registrados. |

## 6. Decisão

**APROVADO para integração e encerramento da fase.** Todos os critérios AC-01 a AC-10 implementados e validados.
