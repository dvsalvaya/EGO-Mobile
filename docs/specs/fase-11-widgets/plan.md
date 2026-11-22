# Revisão técnica — Fase 11: Widgets

**Feature ID** `fase-11-widgets` · **Revisão documental** 20/11/2026 · **Decisão preliminar** `PRECISA DE CORREÇÕES`. A [spec](spec.md) está em `DRAFT`. A decisão Q2 ainda afeta a ordem das atividades e a ação principal do widget Hoje.

## 1. Referências revisadas

- Escopo, contagem, fluxos e aceite da [Spec 11](spec.md), [referência visual](referencia-visual.png) e [decomposição proposta](tasks.md).
- Regras de produto, persistência local e validação no [PRD](../../01-PRD.md), nos [fluxos](../../02-USER-FLOWS.md), no [SDD](../../03-SDD.md) e no [roadmap](../../04-ROADMAP.md).
- Previsão diária e navegação da [Spec 9](../fase-9-ui-ux-identidade-visual/spec.md), regra semanal e data civil da [Spec 10](../fase-10-estabilizacao/spec.md), aprovação e evidências no [processo das specs](../README.md).

## 2. Arquitetura e sequência propostas

1. **Dados do dia.** Consultar pelos repositórios existentes. Reaproveitar o calendário de hábitos e a classificação por data civil. Avaliar o que já está disponível em `GetHomeSummaryUseCase` antes de compor a lista completa. Um resumo da Home que omita concluídos ou limite linhas não serve de base para calcular o denominador. Derivar fração, linhas e próxima atividade da mesma leitura lógica. Disponibilizar separadamente sessão ativa/pausada e quantidade de tarefas atrasadas.
2. **Ações.** Reservar a gravação direta à conclusão rápida do hábito. Usar ID e data da ocorrência para revalidar a ação e gravar com a garantia de unicidade do domínio. Encaminhar os demais gestos à navegação existente por destino e ID. Distinguir “abrir ocorrência capilar” de “confirmar execução”. Abrir “Continuar treino” deve preservar a sessão pausada.
3. **Integração Android.** Propõe-se usar `AppWidgetProvider` e `RemoteViews` do SDK, com uma entrada redimensionável Hoje e uma entrada Checklist. O primeiro escolhe o layout pela área disponível. O segundo usa coleção vertical com identidade estável por item, cabeçalho e ações independentes. Na implementação, validar a coleção e seus toques tanto no caminho compatível com API 24 quanto no Android de referência. [Coleções em widgets Android](https://developer.android.com/develop/ui/views/appwidgets/collections)
4. **Atualização.** Após gravação confirmada, solicitar atualização para as instâncias presentes dos dois providers, inclusive quando a mudança vier de um formulário do app. Consultar novamente o banco ao adicionar, redimensionar e recriar. Prever atualização na troca de data por agendamento local inexato enquanto houver widgets e reconciliar o dia na primeira entrega após suspensão. Serializar ou descartar resultados antigos se atualizações competirem. [Atualizações de widgets Android](https://developer.android.com/develop/ui/views/appwidgets/advanced)
5. **Ordem de trabalho.** O cálculo (TASK-01) e a navegação (TASK-03) têm entradas independentes. A ordenação (TASK-02) e a conclusão rápida (TASK-04) usam o contrato de dados. Os dois layouts (TASK-05 e TASK-06) compartilham ações e regras. A atualização integrada (TASK-07) precisa de ambos para verificar a convergência. A rodada de launcher e acessibilidade encerra a sequência (TASK-08).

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
| **Q2 em aberto** | Confirmar a prioridade de “Continuar treino” no 4×2 e a ordem entre itens sem hora. Atualizar os cenários de TASK-02, TASK-05 e TASK-06 conforme a decisão de produto. |
| **Divergência entre mockup e regra aprovada** | A imagem mostra 2/5. Usar o cenário corrigido de 2/4 e conferir o treino como atalho independente no checklist. |
| **Datas e prazos** | Injetar o relógio nos testes. Cobrir a passagem de domingo para segunda e horários explícitos. Um prazo armazenado apenas como data deve aparecer sem hora. |
| **Ação recebida após mudança de estado** | Revalidar a ocorrência persistida, inclusive com Activity já aberta. Testar ID removido, toque do dia anterior e dois toques no último registro elegível da semana. |
| **Diferenças entre launchers e APIs** | Comparar capturas e leitura com TalkBack no launcher. Verificar rolagem, foco, precisão do anel e clique da linha após reordenar a coleção. Registrar limitações por dispositivo. |

## 5. Validação planejada

| Etapa | Como verificar |
|---|---|
| Regras e regressão | `.\gradlew.bat :app:testDebugUnitTest` com relógio controlado e dados de hábitos, prazos, ocorrências e sessões. |
| Persistência e navegação | `.\gradlew.bat :app:connectedDebugAndroidTest` com dispositivo disponível. Usar Room para concorrência e testes instrumentados para abertura a frio e a quente. |
| Análise estática e APK | `.\gradlew.bat :app:lintDebug :app:assembleDebug`. Conferir compatibilidade das chamadas com API 24. |
| Launcher e acessibilidade | Instalar o APK em API 24 e no Android de referência do projeto (API 37). Adicionar os widgets pelo seletor, testar os três tamanhos, modo avião, recriação e remoção. Conferir 360 e 412 dp com fonte a 130%, foco, ordem de leitura e alvos de toque. |

Esta revisão cobre documentação. A disponibilidade dos dispositivos, do launcher e do TalkBack será confirmada na validação. Registrar comando, ambiente, resultado observado e evidência no relatório correspondente.

## 6. Decisão

**PRECISA DE CORREÇÕES para aprovação técnica.** A cobertura proposta alcança AC-01 a AC-10. Para aprovar a execução, registrar Q2 e a aprovação de produto na especificação, reconciliar as tarefas afetadas e concluir a revisão técnica conforme o processo do projeto.
