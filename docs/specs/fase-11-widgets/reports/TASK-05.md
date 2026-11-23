# Verificação — Fase 11 / TASK-05

- **Tarefa:** Publicar Hoje nos tamanhos compacto e expandido
- **Status:** `VERIFIED`
- **Critérios de aceite:** AC-01, AC-02, AC-03, AC-08, AC-09

## Evidências

- **RED:** O launcher não possuía entrada para o widget Hoje nem suporte a redimensionamento com troca de layout.
- **GREEN:**
  - `HojeWidgetProvider`: provider registrado com metadados em `xml/widget_hoje_info.xml`.
  - Modo redimensionável horizontal e vertical (`resizeMode="horizontal|vertical"`).
  - Formato compacto (2×2): `widget_hoje_compact.xml`, renderiza anel com fração centralizada (`WidgetBitmapHelper`), nome da próxima atividade contada e toque que abre Início.
  - Formato expandido (4×2): `widget_hoje_expanded.xml`, exibe anel de progresso, tag de categoria ("TAREFA", "HÁBITO", "CABELO", "TREINO"), título da atividade em destaque e botão com verbo de ação específico ("Marcar como feito", "Abrir tarefa", "Registrar", "Continuar treino", "Abrir EGO").
  - Toque no cartão abre Início; toque no botão aciona a ação correspondente.
  - Acessibilidade: alvos de toque >= 48dp, descrições para leitores de tela (`contentDescription` dinâmico).
  - Compatibilidade com Android 12+ via mapeamento de tamanhos `RemoteViews(mapOf(SizeF to RemoteViews))` e fallback dinâmico em `onAppWidgetOptionsChanged` para API 24 a 30.
- **Validação:**
  - Registrado no sistema e launcher em API 37 e API 24 (`dumpsys appwidget`).
  - `WidgetDayTest` e `WidgetPersistenceAndNavigationTest` cobrindo os cenários 2/4, dia vazio e prioridade de treino.
